package com.dhakamart.sareeapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.dhakamart.sareeapp.ui.navigation.AppNavigation
import com.dhakamart.sareeapp.ui.theme.DhakaMartTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            DhakaMartTheme {
                AppNavigation()
            }
        }
    }
}
