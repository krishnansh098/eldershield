package com.eldershield.ai.data.ml

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.exp
import kotlin.math.sqrt

/**
 * Offline scam classifier. Same math as the server's `TfidfVectorizer + MultinomialNB`,
 * just ported to pure Kotlin. The vocabulary, IDF, and class log-probabilities live in
 * `assets/model/classifier.json`, produced by `backend/scripts/export_classifier.py`.
 *
 * Preprocessing mirrors the server: lowercase, drop non-letters, drop NLTK stopwords,
 * tokenize as 2+ letter words, generate unigrams + bigrams. Scoring is L2-normalized
 * TF-IDF dotted with the class log-prob matrix, then softmax for confidence.
 */
@Singleton
class OnDeviceClassifier @Inject constructor(
    @ApplicationContext private val context: Context,
    private val json: Json,
) {

    private val initMutex = Mutex()
    @Volatile private var model: ClassifierModel? = null

    suspend fun isReady(): Boolean = model != null || loadIfNeeded()

    suspend fun classify(text: String): OnDeviceVerdict? = withContext(Dispatchers.Default) {
        if (!loadIfNeeded()) return@withContext null
        val m = model ?: return@withContext null
        scoreText(text, m)
    }

    private suspend fun loadIfNeeded(): Boolean {
        if (model != null) return true
        return initMutex.withLock {
            if (model != null) return@withLock true
            try {
                withContext(Dispatchers.IO) {
                    val raw = context.assets.open("model/classifier.json").bufferedReader().use { it.readText() }
                    val dto = json.decodeFromString(SerializedModel.serializer(), raw)
                    model = ClassifierModel(
                        vocab = dto.vocab,
                        idf = dto.idf,
                        featureLogProb = dto.featureLogProb,
                        classLogPrior = dto.classLogPrior,
                        classes = dto.classes,
                    )
                }
                Timber.d("OnDeviceClassifier loaded: vocab=%d, classes=%s",
                    model?.vocab?.size, model?.classes)
                true
            } catch (t: Throwable) {
                Timber.e(t, "Failed to load on-device classifier")
                false
            }
        }
    }

    private fun scoreText(text: String, m: ClassifierModel): OnDeviceVerdict {
        val tokens = preprocess(text).split(WHITESPACE).filter { it.length >= 2 }
        if (tokens.isEmpty()) return priorOnly(m)

        // Count vocab-matching unigrams and bigrams.
        val tf = HashMap<Int, Int>()
        fun bump(ngram: String) {
            val idx = m.vocab[ngram] ?: return
            tf.merge(idx, 1, Int::plus)
        }
        for (t in tokens) bump(t)
        for (i in 0 until tokens.size - 1) bump(tokens[i] + " " + tokens[i + 1])

        if (tf.isEmpty()) return priorOnly(m)

        // TF * IDF, then L2 normalize (sklearn TfidfVectorizer defaults).
        var sqSum = 0.0
        val tfidf = HashMap<Int, Double>(tf.size)
        tf.forEach { (idx, count) ->
            val v = count.toDouble() * m.idf[idx]
            tfidf[idx] = v
            sqSum += v * v
        }
        val norm = sqrt(sqSum)
        if (norm > 0) tfidf.replaceAll { _, v -> v / norm }

        // score[c] = log_prior[c] + Σ feature_log_prob[c][i] * tfidf[i]
        val scores = DoubleArray(m.classes.size) { c -> m.classLogPrior[c] }
        for ((idx, value) in tfidf) {
            for (c in scores.indices) scores[c] += m.featureLogProb[c][idx] * value
        }
        val probs = softmax(scores)
        val winner = probs.indices.maxBy { probs[it] }
        return OnDeviceVerdict(label = m.classes[winner], confidence = probs[winner])
    }

    private fun priorOnly(m: ClassifierModel): OnDeviceVerdict {
        val probs = softmax(m.classLogPrior)
        val winner = probs.indices.maxBy { probs[it] }
        return OnDeviceVerdict(label = m.classes[winner], confidence = probs[winner])
    }

    private fun preprocess(text: String): String {
        val lower = text.lowercase()
        val onlyAlpha = NON_ALPHA.replace(lower, " ")
        val words = onlyAlpha.split(WHITESPACE).filter { it.isNotEmpty() && it !in NLTK_STOPWORDS }
        return words.joinToString(" ")
    }

    private fun softmax(scores: DoubleArray): DoubleArray {
        val max = scores.max()
        val exps = DoubleArray(scores.size) { exp(scores[it] - max) }
        val sum = exps.sum()
        return DoubleArray(scores.size) { exps[it] / sum }
    }

    private fun softmax(scores: List<Double>): DoubleArray = softmax(scores.toDoubleArray())

    private data class ClassifierModel(
        val vocab: Map<String, Int>,
        val idf: List<Double>,
        val featureLogProb: List<List<Double>>,
        val classLogPrior: List<Double>,
        val classes: List<String>,
    )

    @Serializable
    private data class SerializedModel(
        val vocab: Map<String, Int>,
        val idf: List<Double>,
        @kotlinx.serialization.SerialName("feature_log_prob")
        val featureLogProb: List<List<Double>>,
        @kotlinx.serialization.SerialName("class_log_prior")
        val classLogPrior: List<Double>,
        val classes: List<String>,
    )

    private companion object {
        val WHITESPACE = Regex("\\s+")
        val NON_ALPHA = Regex("[^a-z\\s]")

        // Hardcoded NLTK English stopwords so we don't pull NLTK onto Android.
        val NLTK_STOPWORDS: Set<String> = setOf(
            "i","me","my","myself","we","our","ours","ourselves","you","your","yours",
            "yourself","yourselves","he","him","his","himself","she","her","hers","herself",
            "it","its","itself","they","them","their","theirs","themselves","what","which",
            "who","whom","this","that","these","those","am","is","are","was","were","be",
            "been","being","have","has","had","having","do","does","did","doing","a","an",
            "the","and","but","if","or","because","as","until","while","of","at","by","for",
            "with","about","against","between","into","through","during","before","after",
            "above","below","to","from","up","down","in","out","on","off","over","under",
            "again","further","then","once","here","there","when","where","why","how","all",
            "any","both","each","few","more","most","other","some","such","no","nor","not",
            "only","own","same","so","than","too","very","s","t","can","will","just","don",
            "should","now","d","ll","m","o","re","ve","y","ain","aren","couldn","didn",
            "doesn","hadn","hasn","haven","isn","ma","mightn","mustn","needn","shan",
            "shouldn","wasn","weren","won","wouldn",
        )
    }
}

data class OnDeviceVerdict(
    val label: String,        // "SAFE" | "SCAM"
    val confidence: Double,   // 0.0 .. 1.0
)
