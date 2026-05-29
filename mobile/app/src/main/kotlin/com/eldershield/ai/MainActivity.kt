package com.eldershield.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import com.eldershield.ai.ui.RootViewModel
import com.eldershield.ai.ui.navigation.EldershieldNavGraph
import com.eldershield.ai.ui.theme.EldershieldTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { EldershieldRoot() }
    }
}

@Composable
private fun EldershieldRoot(rootViewModel: RootViewModel = hiltViewModel()) {
    val elderMode by rootViewModel.elderMode.collectAsStateWithLifecycle()
    EldershieldTheme(elderMode = elderMode) {
        Surface(modifier = Modifier.fillMaxSize()) {
            val navController = rememberNavController()
            EldershieldNavGraph(
                navController = navController,
                rootViewModel = rootViewModel,
            )
        }
    }
}
