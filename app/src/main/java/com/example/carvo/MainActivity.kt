package com.example.carvo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.example.carvo.ui.navigation.CarvoNavGraph
import com.example.carvo.ui.theme.CarvoBackground
import com.example.carvo.ui.theme.CarvoTheme
import com.example.carvo.ui.viewmodel.CarvoViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: CarvoViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            CarvoTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = CarvoBackground
                ) {
                    val navController = rememberNavController()
                    CarvoNavGraph(
                        navController = navController,
                        viewModel = viewModel
                    )
                }
            }
        }
    }
}
