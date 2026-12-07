package com.example.kotlinlabs

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

class FileActivity : BaseActivity(R.layout.activity_file) {
    private val fileName = "example.txt"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val input = findViewById<EditText>(R.id.editText)
        val result = findViewById<TextView>(R.id.fileResult)

        findViewById<Button>(R.id.buttonSave).setOnClickListener {
            val text = input.text.toString()
            lifecycleScope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        openFileOutput(fileName, MODE_PRIVATE).use {
                            it.write(text.toByteArray(Charsets.UTF_8))
                        }
                    }
                    message("Файл записан")
                } catch (e: IOException) {
                    message("Ошибка записи")
                }
            }
        }

        findViewById<Button>(R.id.buttonRead).setOnClickListener {
            lifecycleScope.launch {
                try {
                    result.text = withContext(Dispatchers.IO) {
                        openFileInput(fileName).bufferedReader(Charsets.UTF_8).use { it.readText() }
                    }
                } catch (e: IOException) {
                    result.text = "Файл не найден или недоступен"
                }
            }
        }
    }
}
