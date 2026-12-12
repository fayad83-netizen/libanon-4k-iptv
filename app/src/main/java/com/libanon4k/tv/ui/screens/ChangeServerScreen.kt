package com.libanon4k.tv.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.libanon4k.tv.data.db.PlaylistEntity
import com.libanon4k.tv.data.model.Playlist
import com.libanon4k.tv.data.model.PlaylistType
import com.libanon4k.tv.data.network.XtreamApi
import com.libanon4k.tv.ui.components.LibanonBackground
import com.libanon4k.tv.ui.components.initialTvFocus

/**
 * CHANGE SERVER — تغيير سيرفر Xtream: يعرض قوائم Xtream المحفوظة،
 * ويسمح بتعديل السيرفر / المستخدم / كلمة المرور وحفظه كقائمة جديدة.
 */
@Composable
fun ChangeServerScreen(
    playlists: List<PlaylistEntity>,
    onSave: (Playlist) -> Unit,
    onLoad: (PlaylistEntity) -> Unit,
    onDelete: (Long) -> Unit,
    onBack: () -> Unit,
) {
    var server by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
        LibanonBackground(Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().padding(64.dp)) {
            Text("Change Server", color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(16.dp))
            Text("Saved playlists:", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            playlists.forEach { p ->
                androidx.compose.foundation.layout.Row {
                    Text("${p.name} — ${p.type} — ${p.url}", color = Color.White, fontSize = 18.sp, modifier = Modifier.weight(1f))
                    Button(onClick = { onLoad(p) }) { Text("Load") }
                    Button(onClick = { onDelete(p.id) }) { Text("Delete") }
                }
                Spacer(Modifier.height(8.dp))
            }
            Spacer(Modifier.height(16.dp))
            Text("New Xtream server:", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            OutlinedTextField(server, { server = it }, Modifier.fillMaxWidth().initialTvFocus(), label = { Text("Server URL") })
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(username, { username = it }, Modifier.fillMaxWidth(), label = { Text("Username") })
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(password, { password = it }, Modifier.fillMaxWidth(), label = { Text("Password") })
            error?.let { Text(it, color = Color.Red) }
            Spacer(Modifier.height(16.dp))
            Button(onClick = {
                if (!XtreamApi.isValidServerUrl(server)) { error = "Enter a valid server URL"; return@Button }
                onSave(Playlist(name = "Xtream — $server", type = PlaylistType.XTREAM, url = server.trimEnd('/'), username = username, password = password))
            }) { Text("Save & Switch Server") }
            Spacer(Modifier.height(12.dp))
            Button(onClick = onBack) { Text("Back") }
        }
    }
}
