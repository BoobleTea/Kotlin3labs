package com.example.kotlinlabs

import android.content.Intent
import android.os.Bundle
import android.widget.Button

class MainActivity : BaseActivity(R.layout.activity_main) {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        findViewById<Button>(R.id.openFile).setOnClickListener {
            startActivity(Intent(this, FileActivity::class.java))
        }
        findViewById<Button>(R.id.openCamera).setOnClickListener {
            startActivity(Intent(this, CameraActivity::class.java))
        }
        findViewById<Button>(R.id.openNotes).setOnClickListener {
            startActivity(Intent(this, NotesActivity::class.java))
        }
    }
}
