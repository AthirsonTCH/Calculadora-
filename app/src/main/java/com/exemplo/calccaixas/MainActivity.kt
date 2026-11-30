package com.exemplo.calccaixas

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.exemplo.calccaixas.ui.CalculatorScreen
import com.exemplo.calccaixas.ui.theme.CalcTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CalcTheme {
                val vm: CalculatorViewModel = viewModel()
                CalculatorScreen(vm)
            }
        }
    }
}
