package com.eldershield.ai.ui.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SupervisorAccount
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

private data class OnboardingSlide(
    val icon: ImageVector,
    val title: String,
    val body: String,
)

private val SLIDES = listOf(
    OnboardingSlide(
        icon = Icons.Outlined.Shield,
        title = "A calm digital guardian",
        body = "ElderShield checks suspicious messages and links so you don't have to guess if something is safe.",
    ),
    OnboardingSlide(
        icon = Icons.Outlined.Link,
        title = "Check anything in seconds",
        body = "Paste a text, a forwarded message, or a web link. We'll tell you in plain language whether it's safe, suspicious, or dangerous.",
    ),
    OnboardingSlide(
        icon = Icons.Outlined.SupervisorAccount,
        title = "Your family has your back",
        body = "Link trusted family members as guardians. If a dangerous scam reaches you, they're notified right away so they can help.",
    ),
)

@Composable
fun OnboardingPagerScreen(
    onFinish: () -> Unit,
) {
    val pagerState = rememberPagerState(initialPage = 0) { SLIDES.size }
    val scope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == SLIDES.lastIndex

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 24.dp, vertical = 24.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            if (!isLastPage) {
                TextButton(onClick = onFinish) {
                    Text("Skip", style = MaterialTheme.typography.labelLarge)
                }
            } else {
                Spacer(Modifier.heightIn(min = 36.dp))
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 0.dp),
        ) { page ->
            SlideContent(SLIDES[page])
        }

        PageIndicator(pageCount = SLIDES.size, currentPage = pagerState.currentPage)

        Spacer(Modifier.heightIn(min = 20.dp))

        AnimatedContent(
            targetState = isLastPage,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "cta",
        ) { last ->
            Button(
                onClick = {
                    if (last) onFinish()
                    else scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text(
                    text = if (last) "Get started" else "Next",
                    style = MaterialTheme.typography.titleLarge,
                )
            }
        }
        Spacer(Modifier.heightIn(min = 8.dp))
    }
}

@Composable
private fun SlideContent(slide: OnboardingSlide) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(160.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(40.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = slide.icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(80.dp),
            )
        }
        Spacer(Modifier.heightIn(min = 32.dp))
        Text(
            text = slide.title,
            style = MaterialTheme.typography.headlineLarge,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.heightIn(min = 12.dp))
        Text(
            text = slide.body,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
    }
}

@Composable
private fun PageIndicator(pageCount: Int, currentPage: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
    ) {
        repeat(pageCount) { i ->
            val active = i == currentPage
            Box(
                modifier = Modifier
                    .padding(horizontal = 5.dp)
                    .size(if (active) 12.dp else 8.dp)
                    .background(
                        color = if (active) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant,
                        shape = CircleShape,
                    ),
            )
        }
    }
}
