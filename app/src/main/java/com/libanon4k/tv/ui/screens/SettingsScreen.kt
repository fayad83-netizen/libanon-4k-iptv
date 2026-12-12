package com.libanon4k.tv.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import com.libanon4k.tv.data.model.AppTheme
import com.libanon4k.tv.ui.components.LibanonBackground
import com.libanon4k.tv.ui.components.initialTvFocus

/**
 * الإعدادات: 3 سمات، رمز PIN الأبوي وتفعيل القفل، قفل تصنيفات،
 * المفضلة ومتابعة المشاهدة (تُعرض من Room عبر MainActivity إن وُجدت).
 */
@Composable
fun SettingsScreen(
    currentTheme: AppTheme,
    parentalLockEnabled: Boolean,
    parentalPin: String,
    lockedCategories: List<String>,
    onThemeChange: (AppTheme) -> Unit,
    onLockEnabledChange: (Boolean) -> Unit,
    onPinChange: (String) -> Unit,
    onUnlockCategory: (String) -> Unit,
    onDeviceInfo: () -> Unit,
    onBack: () -> Unit,
) {
    var pinInput by remember { mutableStateOf(parentalPin) }
    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
        LibanonBackground(Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().padding(64.dp)) {
            Text("Settings", color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(20.dp))
            Text("Theme", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            androidx.compose.foundation.layout.Row {
                AppTheme.entries.forEachIndexed { index, t ->
                    Button(onClick = { onThemeChange(t) }, modifier = if (index == 0) Modifier.initialTvFocus() else Modifier) { Text(if (t == currentTheme) "● ${t.label}" else t.label) }
                    Spacer(Modifier.padding(6.dp))
                }
            }
            Spacer(Modifier.height(20.dp))
            Text("Parental Control", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Button(onClick = { onLockEnabledChange(!parentalLockEnabled) }) {
                Text(if (parentalLockEnabled) "Parental lock: ON (tap to disable)" else "Parental lock: OFF (tap to enable)")
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(pinInput, { if (it.length <= 4 && it.all { c -> c.isDigit() }) pinInput = it },
                label = { Text("Parental PIN (4 digits)") })
            Button(onClick = { onPinChange(pinInput) }) { Text("Save PIN") }
            Spacer(Modifier.height(12.dp))
            Text("Locked categories:", color = Color.White, fontSize = 18.sp)
            lockedCategories.forEach { cat ->
                androidx.compose.foundation.layout.Row {
                    Text("🔒 $cat", color = Color.White, fontSize = 18.sp, modifier = Modifier.weight(1f))
                    Button(onClick = { onUnlockCategory(cat) }) { Text("Unlock") }
                }
            }
            Spacer(Modifier.height(20.dp))
            Button(onClick = onDeviceInfo) { Text("Device Information & Activation") }
            Spacer(Modifier.height(12.dp))
            Button(onClick = onBack) { Text("Back") }
        }
    }
}
