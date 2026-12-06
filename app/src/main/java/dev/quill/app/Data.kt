package dev.quill.app

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** One saved quote. [tags] is a comma separated string (see parseTags). */
@Entity(tableName = "quotes")
data class Quote(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val author: String = "",
    val source: String = "",
    val kind: String = "Book",
    val note: String = "",
    val tags: String = "",
    val favorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Dao
interface QuoteDao {
    @Query("SELECT * FROM quotes ORDER BY createdAt DESC, id DESC")
    fun all(): Flow<List<Quote>>

    @Query("SELECT * FROM quotes")
    suspend fun allOnce(): List<Quote>

    @Query("SELECT * FROM quotes ORDER BY RANDOM() LIMIT 1")
    suspend fun random(): Quote?

    @Insert
    suspend fun insert(q: Quote): Long

    @Update
    suspend fun update(q: Quote)

    @Query("DELETE FROM quotes WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Database(entities = [Quote::class], version = 1, exportSchema = true)
abstract class QuillDb : RoomDatabase() {
    abstract fun dao(): QuoteDao

    companion object {
        @Volatile private var inst: QuillDb? = null

        fun get(ctx: Context): QuillDb = inst ?: synchronized(this) {
            inst ?: Room.databaseBuilder(ctx.applicationContext, QuillDb::class.java, "quill.db")
                .build().also { inst = it }
        }
    }
}
