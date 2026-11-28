package com.onhandrecipes.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.onhandrecipes.mobile.ui.AppNav
import com.onhandrecipes.mobile.ui.theme.OnHandTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            OnHandTheme {
                AppNav()
            }
        }
    }
}
