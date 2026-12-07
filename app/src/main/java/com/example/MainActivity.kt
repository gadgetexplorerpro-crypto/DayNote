package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.fragment.app.FragmentActivity
import com.example.ui.DayNoteApp
import com.example.ui.DayNoteViewModel

class MainActivity : FragmentActivity() {

    private val viewModel: DayNoteViewModel by viewModels {
        DayNoteViewModel.Factory(application as DayNoteApplication)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DayNoteApp(viewModel = viewModel)
        }
    }

    override fun onStop() {
        super.onStop()
        viewModel.onAppBackgrounded()
    }

    override fun onStart() {
        super.onStart()
        viewModel.onAppForegrounded()
    }
}
