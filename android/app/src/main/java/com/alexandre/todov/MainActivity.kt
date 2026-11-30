package com.alexandre.todov

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.viewModels
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alexandre.todov.ui.TodoApp
import com.alexandre.todov.ui.theme.ToDoVTheme
import com.alexandre.todov.viewmodel.TodoViewModel

class MainActivity : ComponentActivity() {
    // Mesma instância que o viewModel() do Compose devolve (ambos com escopo nesta Activity)
    private val viewModel: TodoViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppRoot()
        }
    }

    override fun onStart() {
        super.onStart()
        // O Dropsync pode ter baixado uma versão nova enquanto o app estava em segundo plano
        viewModel.refreshFromFile()
    }
}

@Composable
private fun AppRoot() {
    val viewModel: TodoViewModel = viewModel()
    ToDoVTheme {
        Surface {
            TodoApp(viewModel = viewModel)
        }
    }
}
