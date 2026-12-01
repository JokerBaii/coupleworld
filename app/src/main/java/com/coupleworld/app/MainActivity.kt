package com.coupleworld.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.coupleworld.app.core.ui.LittleWorldTheme
import com.coupleworld.app.data.cloud.CloudRepository
import com.coupleworld.app.feature.account.CloudAccountRoute
import com.coupleworld.app.feature.account.CloudConfigurationMissing

class MainActivity : ComponentActivity() {
    private var pendingInteraction by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingInteraction = interactionId(intent)
        enableEdgeToEdge()
        setContent {
            LittleWorldTheme {
                val cloud = CloudRepository.configured
                when {
                    cloud != null -> CloudAccountRoute(cloud, pendingInteraction, ::consumeInteraction)
                    BuildConfig.DEBUG -> LittleWorldApp()
                    else -> CloudConfigurationMissing()
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingInteraction = interactionId(intent)
    }

    private fun consumeInteraction(id: String) {
        if (pendingInteraction != id) return
        pendingInteraction = null
        intent.data = null
    }

    private fun interactionId(intent: Intent): String? {
        if (intent.action != Intent.ACTION_VIEW) return null
        val uri = intent.data ?: return null
        if (uri.scheme != "coupleworld" || uri.encodedAuthority != "interaction") return null
        val id = uri.pathSegments.singleOrNull() ?: return null
        return id.takeIf { interactionUuid.matches(it) }
    }

    private companion object {
        val interactionUuid = Regex("[a-f0-9]{8}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{12}")
    }
}
