package com.neontv.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

val Bg = Color(0xFF07070C)
val Card = Color(0xFF14141F)
val Neon = Color(0xFF7C5CFF)
val Neon2 = Color(0xFF00E0FF)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Neon, background = Bg, surface = Card)) {
                Home(this)
            }
        }
    }
}

@Composable
fun Home(ctx: Context) {
    val prefs = remember { ctx.getSharedPreferences("neontv", Context.MODE_PRIVATE) }
    var url by remember { mutableStateOf(prefs.getString("url", "") ?: "") }
    var channels by remember { mutableStateOf<List<Channel>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var group by remember { mutableStateOf("Todos") }
    val scope = rememberCoroutineScope()

    fun load() {
        if (url.isBlank()) return
        prefs.edit().putString("url", url).apply()
        loading = true; error = null
        scope.launch {
            try { channels = withContext(Dispatchers.IO) { M3uParser.load(url.trim()) } }
            catch (e: Exception) { error = "Não foi possível carregar a lista: ${e.message}" }
            loading = false
        }
    }
    LaunchedEffect(Unit) { if (url.isNotBlank()) load() }

    val groups = remember(channels) { listOf("Todos") + channels.map { it.group }.distinct() }
    val shown = remember(channels, query, group) {
        channels.filter { (group == "Todos" || it.group == group) && it.name.contains(query, true) }
    }

    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF15102E), Bg, Bg))).padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Brush.linearGradient(listOf(Neon, Neon2))),
                contentAlignment = Alignment.Center) { Icon(Icons.Default.LiveTv, null, tint = Color.White) }
            Spacer(Modifier.width(12.dp))
            Text("NeonTV", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.weight(1f))
            Text("${channels.size} canais", color = Color(0xFF8A8AA3))
        }
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(url, { url = it }, Modifier.weight(1f), singleLine = true,
                placeholder = { Text("URL da lista M3U") }, shape = RoundedCornerShape(14.dp))
            Spacer(Modifier.width(10.dp))
            Button(::load, shape = RoundedCornerShape(14.dp), modifier = Modifier.height(56.dp)) { Text("Carregar") }
        }
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
            leadingIcon = { Icon(Icons.Default.Search, null) }, placeholder = { Text("Procurar canal") },
            shape = RoundedCornerShape(14.dp))
        Spacer(Modifier.height(12.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(groups) { g ->
                FilterChip(selected = g == group, onClick = { group = g }, label = { Text(g) })
            }
        }
        Spacer(Modifier.height(12.dp))
        when {
            loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Neon2) }
            error != null -> Text(error!!, color = Color(0xFFFF6B81))
            channels.isEmpty() -> Text("Cola o link da tua lista M3U para começar.", color = Color(0xFF8A8AA3))
            else -> LazyVerticalGrid(GridCells.Adaptive(150.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(shown, key = { it.url + it.name }) { ch -> ChannelCard(ch) {
                    val list = shown
                    PlayerActivity.playlist = list
                    ctx.startActivity(Intent(ctx, PlayerActivity::class.java).putExtra("index", list.indexOf(ch)))
                } }
            }
        }
    }
}

@Composable
fun ChannelCard(ch: Channel, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Column(
        Modifier.clip(RoundedCornerShape(18.dp)).background(Card)
            .border(2.dp, if (focused) Neon2 else Color(0x22FFFFFF), RoundedCornerShape(18.dp))
            .onFocusChanged { focused = it.isFocused }
            .clickable(onClick = onClick).padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 10f).clip(RoundedCornerShape(12.dp)).background(Color(0xFF1E1E2E)),
            contentAlignment = Alignment.Center) {
            if (ch.logo != null) AsyncImage(ch.logo, ch.name, Modifier.fillMaxSize().padding(10.dp), contentScale = ContentScale.Fit)
            else Icon(Icons.Default.Tv, null, tint = Neon)
        }
        Spacer(Modifier.height(8.dp))
        Text(ch.name, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
        Text(ch.group, color = Color(0xFF8A8AA3), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
