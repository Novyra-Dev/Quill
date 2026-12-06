package dev.quill.app

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface Screen {
    data object Home : Screen
    data class Detail(val id: Long) : Screen
    /** [quote] null = new quote; the prefill values come from a share or text selection. */
    data class Edit(val quote: Quote?, val prefillText: String = "", val prefillAuthor: String = "") : Screen
    data object Settings : Screen
}

const val FAVORITES = "\u2605"

class QuillVm(private val app: Application) : AndroidViewModel(app) {
    private val dao = QuillDb.get(app).dao()
    private val prefs = Prefs(app)

    /** null while the first load is running. */
    val quotes: StateFlow<List<Quote>?> = dao.all().stateIn(viewModelScope, SharingStarted.Eagerly, null)

    var screen by mutableStateOf<Screen>(Screen.Home)
    var query by mutableStateOf("")
    /** "" = all, FAVORITES = favourites only, anything else = a tag. */
    var filter by mutableStateOf("")
    var message by mutableStateOf<String?>(null)
    var sort by mutableStateOf(SortMode.entries.firstOrNull { it.name == prefs.sortName } ?: SortMode.NEWEST)

    fun updateSort(m: SortMode) {
        sort = m
        prefs.sortName = m.name
    }

    fun back() {
        val s = screen
        screen = if (s is Screen.Edit && s.quote != null) Screen.Detail(s.quote.id) else Screen.Home
    }

    fun handleIntent(i: Intent?) {
        i ?: return
        when {
            i.action == Intent.ACTION_SEND && i.type?.startsWith("text/") == true -> {
                val raw = i.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
                if (raw.isNotBlank()) {
                    val (t, a) = splitAttribution(raw)
                    screen = Screen.Edit(null, t, a)
                }
            }
            i.action == Intent.ACTION_PROCESS_TEXT -> {
                val raw = i.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString().orEmpty()
                if (raw.isNotBlank()) {
                    val (t, a) = splitAttribution(raw)
                    screen = Screen.Edit(null, t, a)
                }
            }
            else -> {
                val id = i.getLongExtra("quote_id", -1L)
                if (id > 0) screen = Screen.Detail(id)
            }
        }
    }

    fun save(q: Quote) {
        viewModelScope.launch {
            val id = if (q.id == 0L) dao.insert(q) else { dao.update(q); q.id }
            screen = Screen.Detail(id)
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch {
            dao.deleteById(id)
            screen = Screen.Home
        }
    }

    fun toggleFavorite(q: Quote) {
        viewModelScope.launch { dao.update(q.copy(favorite = !q.favorite)) }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val msg = try {
                val list = dao.allOnce()
                app.contentResolver.openOutputStream(uri, "wt")?.use { it.write(Backup.toJson(list).toByteArray()) }
                "Exported ${list.size} quotes"
            } catch (e: Exception) {
                "Export failed: ${e.message}"
            }
            withContext(Dispatchers.Main) { message = msg }
        }
    }

    fun exportMarkdown(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val msg = try {
                val list = sortQuotes(dao.allOnce(), SortMode.NEWEST)
                app.contentResolver.openOutputStream(uri, "wt")?.use { it.write(toMarkdown(list).toByteArray()) }
                "Exported ${list.size} quotes as Markdown"
            } catch (e: Exception) {
                "Export failed: ${e.message}"
            }
            withContext(Dispatchers.Main) { message = msg }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val msg = try {
                val json = app.contentResolver.openInputStream(uri)?.use { String(it.readBytes()) }.orEmpty()
                val incoming = Backup.fromJson(json)
                val have = dao.allOnce().map { Backup.key(it) }.toHashSet()
                var added = 0
                for (q in incoming) {
                    if (have.add(Backup.key(q))) { dao.insert(q); added++ }
                }
                "Added $added new quotes (${incoming.size - added} already there)"
            } catch (e: Exception) {
                "Import failed: not a Quill backup file"
            }
            withContext(Dispatchers.Main) { message = msg }
        }
    }
}
