package com.coupleworld.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.coupleworld.app.core.ui.LittleWorldTheme
import com.coupleworld.app.data.cloud.CloudRepository
import com.coupleworld.app.feature.account.CloudAccountRoute
import com.coupleworld.app.feature.account.CloudConfigurationMissing

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LittleWorldTheme {
                val cloud = CloudRepository.configured
                when {
                    cloud != null -> CloudAccountRoute(cloud)
                    BuildConfig.DEBUG -> LittleWorldApp()
                    else -> CloudConfigurationMissing()
                }
            }
        }
    }
}
