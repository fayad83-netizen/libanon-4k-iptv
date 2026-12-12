package com.libanon4k.tv.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.libanon4k.tv.data.model.CategoryType
import com.libanon4k.tv.data.model.Episode
import com.libanon4k.tv.data.model.VodItem
import com.libanon4k.tv.ui.components.LibanonBackground
import com.libanon4k.tv.ui.components.initialTvFocus

/** شبكة أفلام / مسلسلات مع بحث — بوسترات، عنوان، سنة وتقييم */
@Composable
fun VodGridScreen(
    title: String,
    items: List<VodItem>,
    onItemClick: (VodItem) -> Unit,
    onBack: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(items, query) {
        if (query.isBlank()) items else items.filter { it.title.contains(query, ignoreCase = true) }
    }
    Box(Modifier.fillMaxSize()) {
        LibanonBackground(Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().padding(48.dp)) {
            Text(title, color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(query, { query = it }, Modifier.width(480.dp).initialTvFocus(), label = { Text("Search…") })
            Spacer(Modifier.height(16.dp))
            if (filtered.isEmpty()) {
                Text("No items yet — add an Xtream playlist to see movies & series.", color = Color.White, fontSize = 20.sp)
            } else {
                LazyVerticalGrid(GridCells.Fixed(6), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    items(filtered) { item ->
                        var focused by remember { mutableStateOf(false) }
                        Column(
                            Modifier.onFocusChanged { focused = it.isFocused }
                                .clickable { onItemClick(item) }
                                .background(if (focused) Color(0xFF2A3FBB) else Color(0xAA0E1B6B), androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                                .padding(8.dp)
                        ) {
                            AsyncImage(item.posterUrl, contentDescription = item.title,
                                modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f), contentScale = ContentScale.Crop)
                            Spacer(Modifier.height(8.dp))
                            Text(item.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 2)
                            Text(listOfNotNull(item.year.ifBlank { null }, item.rating.ifBlank { null }).joinToString(" • "),
                                color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp)
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Button(onClick = onBack) { Text("Back") }
        }
    }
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
