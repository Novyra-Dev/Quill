@file:OptIn(ExperimentalMaterial3Api::class)

package dev.quill.app

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import java.time.LocalDate

private val KINDS = listOf("Book", "Movie", "Series", "Other")

@Composable
fun App(vm: QuillVm) {
    val ctx = LocalContext.current
    val quotes by vm.quotes.collectAsState()
    val screen = vm.screen

    vm.message?.let { m ->
        LaunchedEffect(m) {
            Toast.makeText(ctx, m, Toast.LENGTH_LONG).show()
            vm.message = null
        }
    }
    BackHandler(enabled = screen != Screen.Home) { vm.back() }

    key(screen) {
        when (screen) {
            Screen.Home -> HomeScreen(vm, quotes)
            is Screen.Detail -> {
                val q = quotes?.firstOrNull { it.id == screen.id }
                if (q != null) {
                    DetailScreen(vm, q)
                } else if (quotes != null) {
                    LaunchedEffect(Unit) { vm.screen = Screen.Home }
                }
            }
            is Screen.Edit -> EditScreen(vm, screen, quotes ?: emptyList())
            Screen.Settings -> SettingsScreen(vm, quotes ?: emptyList())
        }
        Unit
    }
}

@Composable
private fun BackButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
}

// ---------------------------------------------------------------- Home

@Composable
fun HomeScreen(vm: QuillVm, all: List<Quote>?) {
    val list = all ?: emptyList()
    val tags = remember(list) { list.flatMap { parseTags(it.tags) }.distinct().sorted() }
    val query = vm.query
    val filter = vm.filter
    val sort = vm.sort
    val shown = remember(list, query, filter, sort) {
        sortQuotes(
            list.filter { q ->
                matches(q, query) && when (filter) {
                    "" -> true
                    FAVORITES -> q.favorite
                    else -> parseTags(q.tags).contains(filter)
                }
            },
            sort,
        )
    }
    val qotd = remember(list) { quoteOfTheDay(list, LocalDate.now().toEpochDay()) }
    var sortMenu by remember { mutableStateOf(false) }
    // A tag filter whose quotes were all deleted would show an empty list forever.
    LaunchedEffect(tags, all) {
        if (all != null && filter != "" && filter != FAVORITES && filter !in tags) vm.filter = ""
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Quill", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = { vm.screen = Screen.Settings }) { Icon(Icons.Default.Settings, "Settings") }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { vm.screen = Screen.Edit(null) }) { Icon(Icons.Default.Add, "Add quote") }
        },
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            OutlinedTextField(
                value = query,
                onValueChange = { vm.query = it },
                singleLine = true,
                placeholder = { Text("Search quotes, authors, tags") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = if (query.isNotEmpty()) {
                    { IconButton(onClick = { vm.query = "" }) { Icon(Icons.Default.Close, "Clear") } }
                } else null,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item { FilterChip(selected = filter == "", onClick = { vm.filter = "" }, label = { Text("All") }) }
                item {
                    FilterChip(
                        selected = filter == FAVORITES,
                        onClick = { vm.filter = FAVORITES },
                        label = { Text("$FAVORITES Favorites") },
                    )
                }
                items(tags) { t ->
                    FilterChip(selected = filter == t, onClick = { vm.filter = t }, label = { Text("#$t") })
                }
            }
            if (list.isNotEmpty()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${shown.size} of ${list.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = {
                        val pick = shown.randomOrNull()
                        if (pick != null) vm.screen = Screen.Detail(pick.id)
                    }) { Text("Random") }
                    Box {
                        TextButton(onClick = { sortMenu = true }) { Text(sort.label) }
                        DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                            SortMode.entries.forEach { m ->
                                DropdownMenuItem(
                                    text = { Text(m.label) },
                                    onClick = { vm.updateSort(m); sortMenu = false },
                                )
                            }
                        }
                    }
                }
            }
            when {
                all == null -> Unit
                list.isEmpty() -> Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("No quotes yet", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Tap + to add one. You can also share text from any app to Quill, or select text and choose Quill.",
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                shown.isEmpty() -> Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text("Nothing matches.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (qotd != null && query.isEmpty() && filter == "") {
                        item(key = "qotd") { QotdCard(qotd) { vm.screen = Screen.Detail(qotd.id) } }
                    }
                    items(shown, key = { it.id }) { q -> QuoteCard(q) { vm.screen = Screen.Detail(q.id) } }
                }
            }
        }
    }
}

@Composable
private fun QuoteCard(q: Quote, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                q.text,
                fontFamily = FontFamily.Serif,
                fontSize = 17.sp,
                lineHeight = 25.sp,
                maxLines = 6,
                overflow = TextOverflow.Ellipsis,
            )
            val who = attribution(q)
            if (who.isNotEmpty() || q.favorite) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (who.isEmpty()) "" else "— $who",
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (q.favorite) {
                        Icon(Icons.Default.Favorite, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun QotdCard(q: Quote, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("Quote of the day", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            Text(
                q.text,
                fontFamily = FontFamily.Serif,
                fontSize = 19.sp,
                lineHeight = 28.sp,
                maxLines = 5,
                overflow = TextOverflow.Ellipsis,
            )
            val who = attribution(q)
            if (who.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text("— $who", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

// ---------------------------------------------------------------- Detail

@Composable
fun DetailScreen(vm: QuillVm, q: Quote) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var confirmDelete by remember { mutableStateOf(false) }
    var showCard by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = { BackButton { vm.back() } },
                actions = {
                    IconButton(onClick = { vm.toggleFavorite(q) }) {
                        Icon(
                            Icons.Default.Favorite,
                            "Favorite",
                            tint = if (q.favorite) Color(0xFFE5484D) else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { vm.screen = Screen.Edit(q) }) { Icon(Icons.Default.Edit, "Edit") }
                    IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Default.Delete, "Delete") }
                },
            )
        },
    ) { pad ->
        Column(
            Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp),
        ) {
            Text("“", fontFamily = FontFamily.Serif, fontSize = 72.sp, lineHeight = 60.sp, color = MaterialTheme.colorScheme.primary)
            Text(q.text, fontFamily = FontFamily.Serif, fontSize = 24.sp, lineHeight = 36.sp)
            Spacer(Modifier.height(16.dp))
            if (q.author.isNotBlank()) {
                Text("— ${q.author}", color = MaterialTheme.colorScheme.primary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            }
            if (q.source.isNotBlank()) {
                Text("${q.kind} · ${q.source}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            val tags = parseTags(q.tags)
            if (tags.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Text(tags.joinToString("   ") { "#$it" }, color = MaterialTheme.colorScheme.primary)
            }
            if (q.note.isNotBlank()) {
                Spacer(Modifier.height(20.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("My reflection", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        Text(q.note, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText(q))
                        }
                        ctx.startActivity(Intent.createChooser(send, null))
                    },
                    modifier = Modifier.weight(1f),
                ) { Text("Share text") }
                OutlinedButton(onClick = { showCard = true }, modifier = Modifier.weight(1f)) { Text("Share image") }
            }
            TextButton(
                onClick = {
                    val cm = ctx.getSystemService(ClipboardManager::class.java)
                    cm.setPrimaryClip(ClipData.newPlainText("Quill", shareText(q)))
                    Toast.makeText(ctx, "Copied", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Copy to clipboard") }
            Spacer(Modifier.height(32.dp))
        }
    }

    if (showCard) {
        CardDialog(
            q = q,
            onDismiss = { showCard = false },
            onShare = { style ->
                showCard = false
                scope.launch {
                    try {
                        CardImage.share(ctx, q, style)
                    } catch (e: Exception) {
                        Toast.makeText(ctx, "Could not create the image", Toast.LENGTH_LONG).show()
                    }
                }
            },
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this quote?") },
            text = { Text("This cannot be undone.") },
            confirmButton = { TextButton(onClick = { confirmDelete = false; vm.delete(q.id) }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun CardDialog(q: Quote, onDismiss: () -> Unit, onShare: (CardStyle) -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    var style by remember { mutableStateOf(CardStyle.fromName(prefs.cardStyle)) }
    val preview = remember(q, style) { CardImage.render(q, style).asImageBitmap() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Quote card") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CardStyle.entries.forEach { st ->
                        FilterChip(
                            selected = style == st,
                            onClick = { style = st; prefs.cardStyle = st.name },
                            label = { Text(st.label) },
                        )
                    }
                }
                Image(
                    bitmap = preview,
                    contentDescription = "Card preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().aspectRatio(0.8f),
                )
            }
        },
        confirmButton = { TextButton(onClick = { onShare(style) }) { Text("Share") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

// ---------------------------------------------------------------- Edit

@Composable
fun EditScreen(vm: QuillVm, s: Screen.Edit, all: List<Quote>) {
    val q = s.quote
    var text by rememberSaveable { mutableStateOf(q?.text ?: s.prefillText) }
    var author by rememberSaveable { mutableStateOf(q?.author ?: s.prefillAuthor) }
    var source by rememberSaveable { mutableStateOf(q?.source ?: "") }
    var kind by rememberSaveable { mutableStateOf(q?.kind ?: "Book") }
    var note by rememberSaveable { mutableStateOf(q?.note ?: "") }
    var tags by rememberSaveable { mutableStateOf(q?.tags ?: "") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (q == null) "New quote" else "Edit quote") },
                navigationIcon = { BackButton { vm.back() } },
                actions = {
                    TextButton(
                        enabled = text.isNotBlank(),
                        onClick = {
                            vm.save(
                                Quote(
                                    id = q?.id ?: 0,
                                    text = text.trim(),
                                    author = author.trim(),
                                    source = source.trim(),
                                    kind = kind,
                                    note = note.trim(),
                                    tags = joinTags(parseTags(tags)),
                                    favorite = q?.favorite ?: false,
                                    createdAt = q?.createdAt ?: System.currentTimeMillis(),
                                )
                            )
                        },
                    ) { Text("Save") }
                },
            )
        },
    ) { pad ->
        Column(
            Modifier.padding(pad).fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = text, onValueChange = { text = it }, label = { Text("Quote") },
                minLines = 3, modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = author, onValueChange = { author = it }, label = { Text("Author (who said it)") },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            val suggestions = authorSuggestions(all, author)
            if (suggestions.isNotEmpty()) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    suggestions.forEach { a -> SuggestionChip(onClick = { author = a }, label = { Text(a) }) }
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KINDS.forEach { k ->
                    FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(k) })
                }
            }
            OutlinedTextField(
                value = source, onValueChange = { source = it }, label = { Text("Source (title of the $kind)") },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = note, onValueChange = { note = it }, label = { Text("My reflection") },
                minLines = 2, modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = tags, onValueChange = { tags = it }, label = { Text("Tags (separate with commas)") },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

// ---------------------------------------------------------------- Settings

@Composable
fun SettingsScreen(vm: QuillVm, all: List<Quote>) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    var on by remember { mutableStateOf(prefs.dailyOn) }
    var hour by remember { mutableStateOf(prefs.hour) }

    fun enable() {
        on = true
        prefs.dailyOn = true
        Daily.schedule(ctx, hour)
    }

    fun setHour(h: Int) {
        hour = ((h % 24) + 24) % 24
        prefs.hour = hour
        if (on) Daily.schedule(ctx, hour)
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) {
            Toast.makeText(ctx, "Notifications are blocked. Allow them in the phone settings to see the daily quote.", Toast.LENGTH_LONG).show()
        }
        enable()
    }
    val exportFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) vm.exportBackup(uri)
    }
    val importFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importBackup(uri)
    }
    val exportMd = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/markdown")) { uri ->
        if (uri != null) vm.exportMarkdown(uri)
    }
    val version = remember {
        try { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName.orEmpty() } catch (e: Exception) { "" }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Settings") }, navigationIcon = { BackButton { vm.back() } })
        },
    ) { pad ->
        Column(
            Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionTitle("Library")
            Text(
                "${all.size} quotes · " +
                    "${all.map { it.author.trim().lowercase() }.filter { it.isNotEmpty() }.distinct().size} authors · " +
                    "${all.count { it.favorite }} favorites",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            SectionTitle("Daily quote")
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Quote of the day")
                            Text(
                                "A random quote from your library, once a day.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = on,
                            onCheckedChange = { want ->
                                if (want) {
                                    val needsAsk = Build.VERSION.SDK_INT >= 33 &&
                                        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) !=
                                        PackageManager.PERMISSION_GRANTED
                                    if (needsAsk) permission.launch(Manifest.permission.POST_NOTIFICATIONS) else enable()
                                } else {
                                    on = false
                                    prefs.dailyOn = false
                                    Daily.cancel(ctx)
                                }
                            },
                        )
                    }
                    if (on) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Time", modifier = Modifier.weight(1f))
                            OutlinedButton(onClick = { setHour(hour - 1) }) { Text("−") }
                            Text("%02d:00".format(hour), modifier = Modifier.padding(horizontal = 12.dp))
                            OutlinedButton(onClick = { setHour(hour + 1) }) { Text("+") }
                        }
                    }
                }
            }

            SectionTitle("Backup")
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Saves all your quotes to one JSON file. Importing adds new quotes and skips the ones you already have.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(onClick = { exportFile.launch("quill-backup.json") }, modifier = Modifier.fillMaxWidth()) {
                        Text("Export backup")
                    }
                    OutlinedButton(onClick = { importFile.launch(arrayOf("*/*")) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Import backup")
                    }
                    OutlinedButton(onClick = { exportMd.launch("quill-quotes.md") }, modifier = Modifier.fillMaxWidth()) {
                        Text("Export as Markdown (readable)")
                    }
                }
            }

            SectionTitle("About")
            Text("Quill $version", fontWeight = FontWeight.SemiBold)
            Text(
                "Offline quotes library. No account, no ads, no internet permission.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text("From Novyra", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SectionTitle(t: String) {
    Text(t, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
}
