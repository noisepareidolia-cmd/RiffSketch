package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.graphics.toArgb
import com.example.ui.screens.RiffStudioScreen
import com.example.ui.theme.PaperBackground
import com.example.ui.theme.RiffSketchTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                PaperBackground.toArgb(),
                PaperBackground.toArgb()
            ),
            navigationBarStyle = SystemBarStyle.light(
                PaperBackground.toArgb(),
                PaperBackground.toArgb()
            )
        )
        setContent {
            RiffSketchTheme {
                RiffStudioScreen()
            }
        }
    }
}
