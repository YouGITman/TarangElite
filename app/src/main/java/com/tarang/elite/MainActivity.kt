package com.tarang.elite

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.tarang.elite.ui.components.FeedbackHost
import com.tarang.elite.ui.navigation.RootScaffold
import com.tarang.elite.ui.welcome.EliteSplash
import com.tarang.elite.ui.welcome.WelcomeOverlay
import com.tarang.elite.ui.theme.TarangTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TarangTheme {
                Box(Modifier.fillMaxSize()) {
                    FeedbackHost { RootScaffold() }
                    WelcomeOverlay()
                    EliteSplash()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val container = (application as TarangApp).container
        lifecycleScope.launch { container.healthRepo.safeSync() }
    }

    override fun onStop() {
        super.onStop()
        // Leaving the app: back up shortly after, if signed in and anything changed.
        if ((application as TarangApp).container.cloudSession.account.value != null) {
            com.tarang.elite.data.cloud.CloudSyncWorker.soon(this)
        }
    }
}
