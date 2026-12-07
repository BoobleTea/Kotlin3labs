package com.example.kotlinlabs

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity
data class Note(@PrimaryKey val noteId: Int, val title: String)

@Entity(
    foreignKeys = [ForeignKey(entity = Note::class, parentColumns = ["noteId"],
        childColumns = ["noteId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("noteId")]
)
data class Comment(@PrimaryKey val commentId: Int, val noteId: Int, val text: String)

@Entity
data class Tag(@PrimaryKey val tagId: Int, val name: String)

@Entity(
    primaryKeys = ["noteId", "tagId"],
    foreignKeys = [
        ForeignKey(entity = Note::class, parentColumns = ["noteId"],
            childColumns = ["noteId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Tag::class, parentColumns = ["tagId"],
            childColumns = ["tagId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("tagId")]
)
data class NoteTagCrossRef(val noteId: Int, val tagId: Int)

data class NoteWithDetails(
    @Embedded val note: Note,
    @Relation(parentColumn = "noteId", entityColumn = "noteId")
    val comments: List<Comment>,
    @Relation(parentColumn = "noteId", entityColumn = "tagId",
        associateBy = Junction(NoteTagCrossRef::class))
    val tags: List<Tag>
)

@Dao
abstract class AppDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertNote(note: Note)
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertComment(comment: Comment)
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertTag(tag: Tag)
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertCrossRef(ref: NoteTagCrossRef)

    @Transaction
    @Query("SELECT * FROM Note ORDER BY noteId")
    abstract fun getNotes(): Flow<List<NoteWithDetails>>

    @Query("SELECT COALESCE(MAX(noteId), 0) + 1 FROM Note")
    abstract suspend fun nextNoteId(): Int
    @Query("SELECT COALESCE(MAX(commentId), 0) + 1 FROM Comment")
    abstract suspend fun nextCommentId(): Int
    @Query("SELECT COALESCE(MAX(tagId), 0) + 1 FROM Tag")
    abstract suspend fun nextTagId(): Int
    @Query("SELECT * FROM Tag WHERE name = :name LIMIT 1")
    abstract suspend fun findTag(name: String): Tag?
    @Query("SELECT * FROM Tag ORDER BY name")
    abstract suspend fun getTags(): List<Tag>

    @Transaction
    open suspend fun addNote(title: String) {
        insertNote(Note(nextNoteId(), title))
    }

    @Transaction
    open suspend fun addComment(noteId: Int, text: String) {
        insertComment(Comment(nextCommentId(), noteId, text))
    }

    @Transaction
    open suspend fun addTagToNote(noteId: Int, name: String) {
        // Повторно используем существующий тег, а не создаём его копию.
        val tag = findTag(name) ?: Tag(nextTagId(), name).also { insertTag(it) }
        insertCrossRef(NoteTagCrossRef(noteId, tag.tagId))
    }
}

@Database(entities = [Note::class, Comment::class, Tag::class, NoteTagCrossRef::class],
    version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun appDao(): AppDao

    companion object {
        @Volatile private var instance: AppDatabase? = null
        fun getInstance(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java,
                "notes_database").build().also { instance = it }
        }
    }
}
