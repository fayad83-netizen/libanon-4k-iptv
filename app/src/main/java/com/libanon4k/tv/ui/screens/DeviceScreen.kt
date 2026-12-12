package com.libanon4k.tv.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.libanon4k.tv.data.model.ActivationState
import com.libanon4k.tv.ui.components.LibanonBackground
import com.libanon4k.tv.ui.components.initialTvFocus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * شاشة الجهاز — مثل IBO Player: تعرض Device ID و MAC ليضيف المستخدم
 * قائمته من الموقع، مع حالة الفترة التجريبية (7 أيام) والتفعيل.
 * التفعيل هنا Placeholder فقط — لا يوجد دفع حقيقي في هذا الإصدار.
 */
@Composable
fun DeviceScreen(state: ActivationState, onActivatePlaceholder: () -> Unit, onBack: () -> Unit) {
    val fmt = SimpleDateFormat("dd/MM/yyyy", Locale.ENGLISH)
    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
        LibanonBackground(Modifier.fillMaxSize())
    Column(Modifier.fillMaxSize().padding(64.dp), verticalArrangement = Arrangement.Top) {
        Text("Device Information", color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(24.dp))
        Text("Device ID: ${state.deviceId}", color = Color.White, fontSize = 22.sp)
        Text("MAC Address: ${state.macAddress}", color = Color.White, fontSize = 22.sp)
        Spacer(Modifier.height(16.dp))
        Text(
            when {
                state.activated -> "Status: Activated ✓"
                state.trialActive -> "Trial: ${state.trialDaysLeft} days left (ends ${fmt.format(Date(state.trialEndsEpochMs))})"
                else -> "Trial expired — activation required"
            }, color = Color.White, fontSize = 22.sp
        )
        if (!state.activated) {
            Spacer(Modifier.height(8.dp))
            Text("مع رابط M3U: هذا التاريخ فترة تجريبية فقط، وليس تاريخ اشتراك. تاريخ الاشتراك يظهر بعد تسجيل دخول Xtream.",
                color = Color(0xFFFFF176), fontSize = 18.sp)
        }
        Spacer(Modifier.height(32.dp))
        Text("Add your playlist from the website using the Device ID above, like IBO Player.",
            color = Color.White.copy(alpha = 0.8f), fontSize = 18.sp)
        Spacer(Modifier.height(24.dp))
        Button(onClick = onActivatePlaceholder) { Text("Activate (placeholder — no payment)") }
        Spacer(Modifier.height(16.dp))
        Button(onClick = onBack, modifier = Modifier.initialTvFocus()) { Text("Back") }
    }
    }
}
