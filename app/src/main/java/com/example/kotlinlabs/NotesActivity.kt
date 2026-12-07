package com.example.kotlinlabs

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch

class NotesActivity : BaseActivity(R.layout.activity_notes) {
    private val dao by lazy { AppDatabase.getInstance(this).appDao() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        findViewById<Button>(R.id.addNote).setOnClickListener {
            askText("Новая заметка") { dao.addNote(it) }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                dao.getNotes().collect { showNotes(it) }
            }
        }
    }

    private fun showNotes(notes: List<NoteWithDetails>) {
        val list = findViewById<LinearLayout>(R.id.noteList)
        list.removeAllViews()
        if (notes.isEmpty()) {
            list.addView(TextView(this).apply { text = "Пока нет заметок" })
        }
        for (item in notes) {
            val row = layoutInflater.inflate(R.layout.item_note, list, false)
            row.findViewById<TextView>(R.id.noteTitle).text = item.note.title
            row.findViewById<TextView>(R.id.noteComments).text = "Комментарии:\n" +
                item.comments.sortedBy { it.commentId }.joinToString("\n") { "• ${it.text}" }.ifEmpty { "Нет" }
            row.findViewById<TextView>(R.id.noteTags).text = "Теги: " +
                item.tags.sortedBy { it.name }.joinToString(", ") { it.name }.ifEmpty { "Нет" }
            row.findViewById<Button>(R.id.addComment).setOnClickListener {
                askText("Новый комментарий") { dao.addComment(item.note.noteId, it) }
            }
            row.findViewById<Button>(R.id.addTag).setOnClickListener {
                showTagPicker(item.note.noteId, item.tags.map { it.tagId }.toSet())
            }
            list.addView(row)
        }
    }

    private fun showTagPicker(noteId: Int, attached: Set<Int>) {
        lifecycleScope.launch {
            val tags = dao.getTags().filter { it.tagId !in attached }
            val builder = AlertDialog.Builder(this@NotesActivity)
                .setTitle("Добавить тег")
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Новый тег") { _, _ ->
                    askText("Название тега") { dao.addTagToNote(noteId, it) }
                }
            if (tags.isEmpty()) {
                builder.setMessage("Нет других существующих тегов")
            } else {
                builder.setItems(tags.map { it.name }.toTypedArray()) { _, index ->
                    lifecycleScope.launch {
                        dao.insertCrossRef(NoteTagCrossRef(noteId, tags[index].tagId))
                    }
                }
            }
            builder.show()
        }
    }

    private fun askText(title: String, save: suspend (String) -> Unit) {
        val input = EditText(this).apply { hint = "Введите текст"; setSingleLine(true) }
        val dialog = AlertDialog.Builder(this)
            .setTitle(title)
            .setView(input)
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Сохранить", null)
            .create()
        dialog.show()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val value = input.text.toString().trim()
            if (value.isEmpty()) {
                input.error = "Введите текст"
            } else {
                dialog.dismiss()
                lifecycleScope.launch { save(value) }
            }
        }
    }
}
