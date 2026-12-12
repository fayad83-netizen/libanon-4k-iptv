package com.libanon4k.tv.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.libanon4k.tv.data.model.EpgProgramme
import com.libanon4k.tv.ui.components.LibanonBackground
import com.libanon4k.tv.ui.components.initialTvFocus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Catch Up: برامج انتهت خلال آخر 24 ساعة (من EPG).
 * ملاحظة: إعادة تشغيل برنامج قديم تتطلب دعم Catch-up من سيرفر Xtream
 * (رابط archive) — هذه الشاشة تعرض البرامج، والتشغيل يعمل عندما
 * يوفّر السيرفر رابط catch-up؛ وإلا تظهر رسالة توضيحية.
 */
@Composable
fun CatchUpScreen(
    programmes: List<EpgProgramme>,
    onProgrammeClick: (EpgProgramme) -> Unit,
    onBack: () -> Unit,
) {
    val fmt = SimpleDateFormat("dd/MM HH:mm", Locale.ENGLISH)
    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
        LibanonBackground(Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().padding(48.dp)) {
            Text("Catch Up", color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Bold)
            Text("Programmes from the last 24 hours (from EPG).", color = Color.White.copy(alpha = 0.8f), fontSize = 18.sp)
            Spacer(Modifier.height(16.dp))
            if (programmes.isEmpty()) {
                Text("No catch-up programmes yet — load a playlist with EPG first.", color = Color.White, fontSize = 20.sp)
            } else {
                LazyColumn(Modifier.weight(1f)) {
                    items(programmes) { p ->
                        Text("${fmt.format(Date(p.startEpochMs))} — ${p.title}",
                            color = Color.White, fontSize = 20.sp,
                            modifier = Modifier.fillMaxWidth().clickable { onProgrammeClick(p) }.padding(vertical = 8.dp))
                    }
                }
            }
            Button(onClick = onBack, modifier = Modifier.initialTvFocus()) { Text("Back") }
        }
    }
}
