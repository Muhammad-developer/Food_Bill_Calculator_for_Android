package com.example.foobillcalculator

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.foobillcalculator.ui.BillCalculatorRoute
import com.example.foobillcalculator.ui.theme.FooBillCalculatorTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FooBillCalculatorTheme {
                BillCalculatorRoute()
            }
        }
    }
}
