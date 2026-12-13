package com.libanon4k.tv.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.libanon4k.tv.data.model.CategoryType
import com.libanon4k.tv.data.model.Episode
import com.libanon4k.tv.data.model.VodItem
import com.libanon4k.tv.ui.components.LibanonBackground
import com.libanon4k.tv.ui.components.initialTvFocus

/**
 * أفلام / مسلسلات بأسلوب IBO: تصنيفات يساراً، شبكة بوسترات يميناً،
 * وخلفية تتغير مع العنصر المركّز، وبحث وعدّاد في الأعلى.
 */
@Composable
fun VodGridScreen(
    title: String,
    items: List<VodItem>,
    favoriteIds: Set<String> = emptySet(),
    onItemClick: (VodItem) -> Unit,
    onBack: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var focusedItem by remember { mutableStateOf<VodItem?>(null) }
    val categories = remember(items) { items.map { it.categoryName }.filter { it.isNotBlank() }.distinct() }
    val byCategory = remember(items) { items.groupBy { it.categoryName } }
    val filtered = remember(items, byCategory, query, selectedCategory, favoriteIds) {
        val base = when (selectedCategory) {
            null -> items
            "★ Favourite" -> items.filter { it.id in favoriteIds }
            else -> byCategory[selectedCategory].orEmpty()
        }
        if (query.isBlank()) base else base.filter { it.title.contains(query, ignoreCase = true) }
    }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        val backdrop = focusedItem?.backdropUrl?.ifBlank { focusedItem?.posterUrl } ?: ""
        if (backdrop.isNotBlank()) {
            AsyncImage(backdrop, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alpha = 0.35f)
            Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.85f), Color.Transparent))))
        }
        Row(Modifier.fillMaxSize()) {
            Column(Modifier.width(320.dp).fillMaxHeight().background(Color.Black.copy(alpha = 0.55f)).padding(18.dp)) {
                Text(title, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    item { VodCategoryRow("All", selectedCategory == null) { selectedCategory = null } }
                    item { VodCategoryRow("★ Favourite", selectedCategory == "★ Favourite") { selectedCategory = "★ Favourite" } }
                    items(categories) { cat ->
                        VodCategoryRow(cat, selectedCategory == cat) { selectedCategory = cat }
                    }
                }
            }
            Column(Modifier.weight(1f).fillMaxHeight().padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(query, { query = it }, Modifier.width(420.dp).initialTvFocus(),
                        label = { Text("Search…") }, singleLine = true)
                    Spacer(Modifier.weight(1f))
                    Text("${filtered.size} / ${items.size}", color = Color.White.copy(alpha = 0.75f), fontSize = 17.sp)
                }
                Spacer(Modifier.height(16.dp))
                if (filtered.isEmpty()) {
                    Text("No items yet — add an Xtream playlist to see movies & series.", color = Color.White, fontSize = 20.sp)
                } else {
                    LazyVerticalGrid(
                        GridCells.Fixed(7),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        itemsIndexed(filtered, key = { _, item -> item.id + item.title }) { _, item ->
                            var focused by remember(item.id) { mutableStateOf(false) }
                            Box(
                                Modifier.aspectRatio(2f / 3f)
                                    .background(Color(0xFF3A0D16), RoundedCornerShape(10.dp))
                                    .onFocusChanged { focused = it.isFocused; if (it.isFocused) focusedItem = item }
                                    .clickable { onItemClick(item) }
                            ) {
                                if (item.posterUrl.isNotBlank()) {
                                    AsyncImage(item.posterUrl, contentDescription = item.title,
                                        modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                } else {
                                    Column(Modifier.fillMaxSize().padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center) {
                                        Text("🎬", fontSize = 34.sp)
                                        Text(item.title, color = Color.White, fontSize = 14.sp, maxLines = 3,
                                            overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                if (focused) {
                                    Box(Modifier.fillMaxSize().background(Color.Transparent, RoundedCornerShape(10.dp))
                                        .padding(0.dp))
                                    Text(item.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth()
                                            .background(Color.Black.copy(alpha = 0.75f)).padding(8.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VodCategoryRow(name: String, selected: Boolean, onSelect: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Text(
        text = name,
        color = if (focused) Color.Black else Color.White,
        fontSize = 19.sp,
        fontWeight = if (selected || focused) FontWeight.Bold else FontWeight.Normal,
        maxLines = 1, overflow = TextOverflow.Ellipsis,
        modifier = Modifier.fillMaxWidth()
            .background(if (focused) Color.White else Color.Transparent, RoundedCornerShape(8.dp))
            .onFocusChanged { focused = it.isFocused }
            .clickable { onSelect() }
            .padding(horizontal = 12.dp, vertical = 10.dp)
    )
}

/** تفاصيل فيلم / مسلسل: بوستر، وصف، مواسم وحلقات */
@Composable
fun VodDetailsScreen(
    item: VodItem,
    episodes: List<Episode>,
    isFavorite: Boolean,
    onPlayMovie: (VodItem) -> Unit,
    onPlayEpisode: (Episode) -> Unit,
    onToggleFavorite: () -> Unit,
    onLoadEpisodes: () -> Unit,
    onBack: () -> Unit,
) {
    androidx.compose.runtime.LaunchedEffect(item.id) { if (item.type == CategoryType.SERIES) onLoadEpisodes() }
    Box(Modifier.fillMaxSize()) {
        LibanonBackground(Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().padding(48.dp)) {
            Text(item.title, color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Bold)
            Text(listOfNotNull(item.year.ifBlank { null }, item.genre.ifBlank { null }, item.rating.ifBlank { null }).joinToString(" • "),
                color = Color.White.copy(alpha = 0.8f), fontSize = 18.sp)
            Spacer(Modifier.height(12.dp))
            Text(item.plot.ifBlank { "No description available." }, color = Color.White, fontSize = 18.sp)
            Spacer(Modifier.height(20.dp))
            androidx.compose.foundation.layout.Row {
                if (item.type == CategoryType.MOVIE) {
                    Button(onClick = { onPlayMovie(item) }, modifier = Modifier.initialTvFocus()) { Text("▶ Play") }
                }
                Spacer(Modifier.width(12.dp))
                Button(onClick = onToggleFavorite, modifier = if (item.type == CategoryType.SERIES) Modifier.initialTvFocus() else Modifier) { Text(if (isFavorite) "★ Remove from Favorites" else "☆ Add to Favorites") }
                Spacer(Modifier.width(12.dp))
                Button(onClick = onBack) { Text("Back") }
            }
            if (item.type == CategoryType.SERIES) {
                Spacer(Modifier.height(20.dp))
                Text("Episodes", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                val bySeason = episodes.groupBy { it.season }
                bySeason.forEach { (season, eps) ->
                    Text("Season $season", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    eps.forEach { ep ->
                        Text("E${ep.episodeNum} — ${ep.title}", color = Color.White, fontSize = 18.sp,
                            modifier = Modifier.fillMaxWidth().clickable { onPlayEpisode(ep) }.padding(vertical = 6.dp))
                    }
                }
                if (episodes.isEmpty()) Text("Loading episodes…", color = Color.White)
            }
        }
    }
}
