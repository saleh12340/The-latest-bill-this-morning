package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.ui.InvoiceApp
import com.example.ui.theme.FayezInvoiceTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.parseColor("#0E2AA8")),
            navigationBarStyle = SystemBarStyle.light(Color.WHITE, Color.LTGRAY)
        )
        setContent {
            FayezInvoiceTheme {
                InvoiceApp()
            }
        }
    }
}
