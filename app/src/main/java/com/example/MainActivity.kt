package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.data.WhatsDualDatabase
import com.example.ui.WhatsDualMainScreen
import com.example.ui.WhatsDualViewModel
import com.example.ui.WhatsDualViewModelFactory
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    
    // Bootstrap Local Database and ViewModel
    val database = WhatsDualDatabase.getDatabase(applicationContext)
    val viewModel = ViewModelProvider(
      this, 
      WhatsDualViewModelFactory(database)
    )[WhatsDualViewModel::class.java]

    setContent {
      MyApplicationTheme {
        WhatsDualMainScreen(viewModel = viewModel)
      }
    }
  }
}

