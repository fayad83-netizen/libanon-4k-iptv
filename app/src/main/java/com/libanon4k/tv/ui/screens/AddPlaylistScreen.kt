package com.libanon4k.tv.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.libanon4k.tv.data.model.Playlist
import com.libanon4k.tv.data.model.PlaylistType
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import com.libanon4k.tv.data.network.XtreamApi
import com.libanon4k.tv.data.phone.PhoneEntryServer
import com.libanon4k.tv.ui.components.LibanonBackground
import com.libanon4k.tv.ui.components.initialTvFocus

/**
 * إضافة قائمة تشغيل — 3 طرق:
 * 1) M3U URL  2) استيراد ملف M3U من التخزين (SAF)  3) Xtream Codes (سيرفر + مستخدم + كلمة مرور)
 * ملاحظة: لا توجد أي قناة مدمجة — المستخدم يوفّر رابط قائمته الخاصة.
 */
@Composable
fun AddPlaylistScreen(
    onSave: (Playlist) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var mode by remember { mutableStateOf("m3u_url") } // "m3u_url" | "m3u_file" | "xtream" — يبدأ بـ M3U لأنها الخطوة المطلوبة أولاً
    var name by remember { mutableStateOf("") }
    var m3uUrl by remember { mutableStateOf("") }
    var epgUrl by remember { mutableStateOf("") }
    var server by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var fileName by remember { mutableStateOf("") }
    var fileContent by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            fileName = uri.lastPathSegment ?: "playlist.m3u"
            fileContent = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText() ?: ""
            }.getOrDefault("")
            if (fileContent.isBlank()) error = "Could not read this file"
        }
    }

    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
        LibanonBackground(Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().padding(64.dp)) {
            Text("Add Playlist", color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(16.dp))
            RowButtons(mode) { mode = it }
            Spacer(Modifier.height(16.dp))
            if (mode != "phone") {
                OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Playlist name") })
                Spacer(Modifier.height(12.dp))
            }
            when (mode) {
                "m3u_url" -> {
                    // شاشة إرشاد عربية لخطوة M3U — تظهر عند اختيار ADD PLAYLIST ثم M3U URL
                    Box(
                        Modifier.fillMaxWidth()
                            .background(Color.White.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
                            .padding(20.dp)
                    ) {
                        Column {
                            Text("إرشاد — إضافة رابط M3U", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(10.dp))
                            Text("١. الصق رابط M3U كاملاً، يبدأ بـ https://…", color = Color.White, fontSize = 18.sp)
                            Text("٢. اترك حقل EPG فارغاً إن لم يكن عندك رابط EPG", color = Color.White, fontSize = 18.sp)
                            Text("٣. اضغط Save & Load Playlist، ثم ارجع واضغط LIVE TV", color = Color.White, fontSize = 18.sp)
                            Spacer(Modifier.height(10.dp))
                            Text("رابط M3U يعطيك القنوات المباشرة فقط. الأفلام والمسلسلات تحتاج Xtream Codes.", color = Color.White.copy(alpha = 0.85f), fontSize = 17.sp)
                            Spacer(Modifier.height(8.dp))
                            Text("تاريخ Expire مع رابط M3U هو فترة تجريبية فقط، وليس تاريخ اشتراك. تاريخ الاشتراك من الخادم يظهر فقط بعد تسجيل دخول Xtream.", color = Color(0xFFFFF176), fontSize = 17.sp)
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(m3uUrl, { m3uUrl = it }, Modifier.fillMaxWidth(), label = { Text("M3U URL (https://…)") })
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(epgUrl, { epgUrl = it }, Modifier.fillMaxWidth(), label = { Text("EPG XMLTV URL (optional)") })
                }
                "phone" -> PhoneEntryPanel(onSave)
                "m3u_file" -> {
                    Button(onClick = { filePicker.launch("audio/x-mpegurl") }) { Text("Choose M3U file") }
                    if (fileName.isNotBlank()) Text("Selected: $fileName (${fileContent.length} chars)", color = Color.White)
                }
                else -> {
                    OutlinedTextField(server, { server = it }, Modifier.fillMaxWidth(), label = { Text("Server URL (http://server:port)") })
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(username, { username = it }, Modifier.fillMaxWidth(), label = { Text("Username") })
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(password, { password = it }, Modifier.fillMaxWidth(),
                        label = { Text("Password") }, visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
                }
            }
            error?.let { Text(it, color = Color.Red, fontSize = 18.sp) }
            Spacer(Modifier.height(24.dp))
            if (mode != "phone") Button(onClick = {
                val playlistName = name.ifBlank { "My Playlist" }
                when (mode) {
                    "m3u_url" -> {
                        if (m3uUrl.isBlank()) { error = "Enter an M3U URL"; return@Button }
                        onSave(Playlist(name = playlistName, type = PlaylistType.M3U_URL, url = m3uUrl, epgUrl = epgUrl))
                    }
                    "m3u_file" -> {
                        if (fileContent.isBlank()) { error = "Choose an M3U file first"; return@Button }
                        // نحفظ محتوى الملف كرابط داخلي: نكتبه في التخزين الداخلي ونمرر مساره
                        val file = context.filesDir.resolve("playlist_${System.currentTimeMillis()}.m3u")
                        file.writeText(fileContent)
                        onSave(Playlist(name = playlistName, type = PlaylistType.M3U_FILE, url = file.absolutePath))
                    }
                    else -> {
                        if (!XtreamApi.isValidServerUrl(server)) { error = "Enter a valid server URL (http/https)"; return@Button }
                        if (username.isBlank() || password.isBlank()) { error = "Enter username and password"; return@Button }
                        onSave(Playlist(name = playlistName, type = PlaylistType.XTREAM, url = server.trimEnd('/'), username = username, password = password))
                    }
                }
            }) { Text("Save & Load Playlist") }
            Spacer(Modifier.height(12.dp))
            Button(onClick = onBack) { Text("Back") }
        }
    }
}

@Composable
private fun RowButtons(mode: String, onMode: (String) -> Unit) {
    androidx.compose.foundation.layout.Row {
        Button(onClick = { onMode("xtream") }) { Text(if (mode == "xtream") "● Xtream Codes" else "Xtream Codes") }
        Spacer(Modifier.width(8.dp))
        Button(onClick = { onMode("m3u_url") }, modifier = Modifier.initialTvFocus()) { Text(if (mode == "m3u_url") "● M3U URL" else "M3U URL") }
        Spacer(Modifier.width(8.dp))
        Button(onClick = { onMode("m3u_file") }) { Text(if (mode == "m3u_file") "● M3U File" else "M3U File") }
        Spacer(Modifier.width(8.dp))
        Button(onClick = { onMode("phone") }) { Text(if (mode == "phone") "● 📱 From Phone" else "📱 From Phone") }
    }
}


/**
 * إدخال السيرفر من الهاتف: يعرض رمز QR ورابطاً محلياً؛ الهاتف على نفس
 * Wi-Fi يفتح الصفحة ويُدخل البيانات، فتصل هنا وتُحفظ كأي قائمة أخرى.
 */
@Composable
private fun PhoneEntryPanel(onSave: (Playlist) -> Unit) {
    var url by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf("بانتظار إدخال البيانات من الهاتف…") }
    DisposableEffect(Unit) {
        val server = PhoneEntryServer { playlist ->
            val valid = playlist.type != PlaylistType.XTREAM || XtreamApi.isValidServerUrl(playlist.url)
            if (valid) {
                Handler(Looper.getMainLooper()).post {
                    status = "تم الاستلام ✅ جارٍ الحفظ والتحميل…"
                    onSave(playlist)
                }
            }
            valid
        }
        url = server.start()
        if (url == null) status = "تعذّر بدء خادم الهاتف — تأكد أن التلفاز متصل بـ Wi-Fi."
        onDispose { server.stop() }
    }
    androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
        url?.let { QrCode(it, Modifier.width(280.dp).height(280.dp)) }
        Spacer(Modifier.width(36.dp))
        Column {
            Text("📱 إدخال السيرفر من الهاتف", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Text("١. وصّل الهاتف بنفس شبكة Wi-Fi الخاصة بالتلفاز", color = Color.White, fontSize = 19.sp)
            Text("٢. امسح رمز QR بكاميرا الهاتف، أو افتح الرابط التالي في المتصفح:", color = Color.White, fontSize = 19.sp)
            Spacer(Modifier.height(8.dp))
            Text(url ?: "—", color = Color(0xFF9DB4FF), fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Text("٣. أدخل بيانات Xtream أو رابط M3U في الهاتف واضغط «إرسال إلى التلفاز»", color = Color.White, fontSize = 19.sp)
            Spacer(Modifier.height(16.dp))
            Text(status, color = Color(0xFFFFF176), fontSize = 19.sp)
        }
    }
}

/** رمز QR مرسوم بـ Canvas من مصفوفة ZXing */
@Composable
private fun QrCode(content: String, modifier: Modifier = Modifier) {
    val matrix = remember(content) {
        runCatching { MultiFormatWriter().encode(content, BarcodeFormat.QR_CODE, 0, 0) }.getOrNull()
    }
    Canvas(modifier.background(Color.White, RoundedCornerShape(12.dp)).padding(12.dp)) {
        val m = matrix ?: return@Canvas
        val cellW = size.width / m.width
        val cellH = size.height / m.height
        for (x in 0 until m.width) for (y in 0 until m.height) {
            if (m[x, y]) drawRect(
                Color.Black,
                Offset(x * cellW, y * cellH),
                Size(cellW + 1f, cellH + 1f)
            )
        }
    }
}
