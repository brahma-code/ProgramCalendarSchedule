package com.example.programcalendar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.programcalendar.data.AndroidStorageContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AndroidStorageContext.init(applicationContext)
        enableEdgeToEdge()
        setContent {
            App()
        }
    }
}
