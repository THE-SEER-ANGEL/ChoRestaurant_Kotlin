package com.chillrestaurant.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.chillrestaurant.app.ui.navigation.ChillNavGraph
import com.chillrestaurant.app.ui.theme.ChillRestaurantTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ChillRestaurantTheme {
                ChillNavGraph()
            }
        }
    }
}
