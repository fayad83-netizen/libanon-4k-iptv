package com.libanon4k.tv.data.prefs

import android.content.Context
import android.content.SharedPreferences
import android.provider.Settings
import com.libanon4k.tv.data.model.ActivationState
import com.libanon4k.tv.data.model.AppTheme
import java.util.UUID

/**
 * إعدادات محلية بسيطة عبر SharedPreferences (لا حاجة لـ DataStore في MVP):
 * - معرّف الجهاز / MAC — يُعرض في شاشة الجهاز مثل IBO Player
 * - بداية الفترة التجريبية (7 أيام) وحالة التفعيل (placeholder)
 * - السمة (3 سمات)، رمز PIN الأبوي، آخر قائمة تشغيل
 */
class SettingsStore(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("libanon4k_prefs", Context.MODE_PRIVATE)
    private val appContext = context.applicationContext

    // ---- Device ID / MAC ----
    val deviceId: String
        get() {
            var id = prefs.getString(KEY_DEVICE_ID, null)
            if (id.isNullOrBlank()) {
                // Android ID ثابت نسبياً لكل جهاز؛ ندمجه مع UUID محفوظ ليبقى ثابتاً بعد إعادة التثبيت الجزئي
                val androidId = Settings.Secure.getString(appContext.contentResolver, Settings.Secure.ANDROID_ID)
                id = (androidId ?: UUID.randomUUID().toString()).take(16).uppercase()
                prefs.edit().putString(KEY_DEVICE_ID, id).apply()
            }
            return id!!
        }

    /** MAC الحقيقي غير متاح في Android 6+ بدون صلاحيات خاصة؛ نعرض MAC افتراضياً مشتقاً من Device ID */
    val macAddress: String
        get() {
            val id = deviceId
            // صيغة MAC وهمية ثابتة مشتقة من المعرّف — للعرض فقط، وليست MAC الشبكة الفعلي
            val hex = id.filter { it.isDigit() || it in 'A'..'F' }.padEnd(12, '0').take(12)
            return hex.chunked(2).joinToString(":")
        }

    // ---- Trial / activation (placeholder — لا دفع حقيقي) ----
    fun activationState(): ActivationState {
        var start = prefs.getLong(KEY_TRIAL_START, 0L)
        if (start == 0L) {
            start = System.currentTimeMillis()
            prefs.edit().putLong(KEY_TRIAL_START, start).apply()
        }
        return ActivationState(
            deviceId = deviceId,
            macAddress = macAddress,
            trialStartEpochMs = start,
            activated = prefs.getBoolean(KEY_ACTIVATED, false),
        )
    }

    /** Placeholder: في النسخة الحقيقية يُستبدل بتحقق من خادم التفعيل بعد الدفع */
    fun setActivated(activated: Boolean) {
        prefs.edit().putBoolean(KEY_ACTIVATED, activated).apply()
    }

    // ---- Theme (3 themes) ----
    var theme: AppTheme
        get() = runCatching { AppTheme.valueOf(prefs.getString(KEY_THEME, AppTheme.DARK.name)!!) }
            .getOrDefault(AppTheme.DARK)
        set(value) { prefs.edit().putString(KEY_THEME, value.name).apply() }

    // ---- Parental PIN (4 أرقام، افتراضي 0000 — يُغيّر من الإعدادات) ----
    var parentalPin: String
        get() = prefs.getString(KEY_PIN, "0000") ?: "0000"
        set(value) { prefs.edit().putString(KEY_PIN, value).apply() }

    var parentalLockEnabled: Boolean
        get() = prefs.getBoolean(KEY_LOCK_ENABLED, false)
        set(value) { prefs.edit().putBoolean(KEY_LOCK_ENABLED, value).apply() }

    var lastPlaylistId: Long
        get() = prefs.getLong(KEY_LAST_PLAYLIST, -1L)
        set(value) { prefs.edit().putLong(KEY_LAST_PLAYLIST, value).apply() }

    // ---- Playback ----
    /** حجم البفر بالثواني (10 / 30 / 60) — أكبر يعني تقطيعاً أقل وبداية أبطأ */
    var bufferSeconds: Int
        get() = prefs.getInt(KEY_BUFFER_SECONDS, 30)
        set(value) { prefs.edit().putInt(KEY_BUFFER_SECONDS, value).apply() }

    var subtitlesDefault: Boolean
        get() = prefs.getBoolean(KEY_SUBTITLES_DEFAULT, true)
        set(value) { prefs.edit().putBoolean(KEY_SUBTITLES_DEFAULT, value).apply() }

    // ---- Appearance / startup ----
    var clock24h: Boolean
        get() = prefs.getBoolean(KEY_CLOCK_24H, true)
        set(value) { prefs.edit().putBoolean(KEY_CLOCK_24H, value).apply() }

    /** شاشة البداية: HOME أو LIVE */
    var startScreen: String
        get() = prefs.getString(KEY_START_SCREEN, "HOME") ?: "HOME"
        set(value) { prefs.edit().putString(KEY_START_SCREEN, value).apply() }

    var autoLoadLastPlaylist: Boolean
        get() = prefs.getBoolean(KEY_AUTO_LOAD_LAST, true)
        set(value) { prefs.edit().putBoolean(KEY_AUTO_LOAD_LAST, value).apply() }

    companion object {
        private const val KEY_DEVICE_ID = "device_id"
        private const val KEY_TRIAL_START = "trial_start"
        private const val KEY_ACTIVATED = "activated"
        private const val KEY_THEME = "theme"
        private const val KEY_PIN = "parental_pin"
        private const val KEY_LOCK_ENABLED = "parental_lock_enabled"
        private const val KEY_LAST_PLAYLIST = "last_playlist_id"
        private const val KEY_BUFFER_SECONDS = "buffer_seconds"
        private const val KEY_SUBTITLES_DEFAULT = "subtitles_default"
        private const val KEY_CLOCK_24H = "clock_24h"
        private const val KEY_START_SCREEN = "start_screen"
        private const val KEY_AUTO_LOAD_LAST = "auto_load_last"
    }
}
