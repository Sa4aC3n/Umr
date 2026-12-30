package com.sa4ac3n.umr

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.sa4ac3n.umr.ui.ManasekApp
import com.sa4ac3n.umr.ui.theme.ManasekTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ManasekTheme {
                ManasekApp()
            }
        }
    }
}
