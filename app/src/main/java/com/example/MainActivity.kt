package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.presentation.AppViewModel
import com.example.presentation.AppViewModelFactory
import com.example.presentation.BlueCallApp
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        val app = application as BlueCallApplication
        val viewModel = ViewModelProvider(this, AppViewModelFactory(app.container))[AppViewModel::class.java]
        
        setContent {
            MyApplicationTheme {
                BlueCallApp(viewModel)
            }
        }
    }
}
