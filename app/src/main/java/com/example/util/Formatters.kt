package com.example.util

import android.media.AudioManager
import android.media.ToneGenerator
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.random.Random

object DearConstants {
    const val MAX_UPLOAD_BYTES: Long = 20L * 1024L * 1024L
    val AVATAR_COLORS = listOf(
        "#2E7D5B", "#3A5A78", "#7A4E2D", "#6B4C7A",
        "#8C4356", "#3B6E6C", "#5C6B3C", "#24523A"
    )
    val QUICK_EMOJIS = listOf("😊", "❤️", "😂", "🤞", "🌿", "☕️", "✨", "👍", "🥳", "🫶", "🙏", "🔥")
    val REACTION_EMOJIS = listOf("❤️", "👍", "😂", "😮", "😢", "🙏")
    val USERNAME_REGEX = Regex("^[a-z0-9._]{3,24}$")
}

fun generateUid(prefix: String = "id"): String {
    val ts = System.currentTimeMillis().toString(36)
    val rand = Random.nextInt(100000, 999999).toString(36)
    return "${prefix}_${ts}_$rand"
}

fun getInitials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (parts.isEmpty()) return "?"
    if (parts.size == 1) return parts[0].take(2).uppercase()
    return "${parts.first()[0]}${parts.last()[0]}".uppercase()
}

fun formatBytes(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    if (bytes < 1024L * 1024L) return String.format(Locale.US, "%.1f KB", bytes / 1024.0)
    return String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
}

fun formatTime(ts: Long?): String {
    if (ts == null || ts <= 0L) return ""
    return SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(ts))
}

private fun isSameDay(a: Calendar, b: Calendar): Boolean {
    return a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
        a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
}

fun formatListTime(ts: Long?): String {
    if (ts == null || ts <= 0L) return ""
    if (System.currentTimeMillis() - ts < 120_000L) return "Just Now"
    val cal = Calendar.getInstance().apply { timeInMillis = ts }
    val now = Calendar.getInstance()
    if (isSameDay(cal, now)) return formatTime(ts)
    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    if (isSameDay(cal, yesterday)) return "Yesterday"
    return SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(ts))
}

fun formatDateLabel(ts: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = ts }
    val now = Calendar.getInstance()
    if (isSameDay(cal, now)) return "TODAY"
    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    if (isSameDay(cal, yesterday)) return "YESTERDAY"
    return SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(ts)).uppercase()
}

fun formatLastSeen(ts: Long?): String {
    if (ts == null || ts <= 0L) return "recently"
    val diffMins = ((System.currentTimeMillis() - ts) / 60_000L).toInt()
    if (diffMins < 1) return "just now"
    if (diffMins < 60) return "${diffMins}m ago"
    val hrs = diffMins / 60
    if (hrs < 24) return "${hrs}h ago"
    return formatListTime(ts)
}

fun formatExpiryRemaining(expiresAt: Long): String {
    val diffMs = (expiresAt - System.currentTimeMillis()).coerceAtLeast(0L)
    val hrs = (diffMs / 3_600_000L).toInt()
    val mins = ((diffMs % 3_600_000L) / 60_000L).toInt()
    return if (hrs > 0) "Expires in ${hrs}h ${mins}m" else "Expires in ${mins.coerceAtLeast(1)}m"
}

fun buildSimulatedReply(currentUsername: String, incomingText: String, hasAttachments: Boolean): String {
    if (hasAttachments && incomingText.isBlank()) return "Got your attachment! Checking it out now."
    val lower = incomingText.lowercase()
    if (Regex("\\b(hi|hello|hey|morning|evening)\\b").containsMatchIn(lower)) {
        return "Hey @$currentUsername! So lovely to hear from you."
    }
    if (Regex("\\b(dinner|food|eat|lunch|coffee|tea|sunday|bake)\\b").containsMatchIn(lower)) {
        return "That sounds wonderful! Let me know what I can bring along."
    }
    if (Regex("\\b(when|time|today|tomorrow|weekend|meet)\\b").containsMatchIn(lower)) {
        return "Works well on my end! Let’s lock it in soon."
    }
    if (lower.contains("?")) {
        return "Good question—I’m leaning toward yes!"
    }
    val warm = listOf(
        "Perfect! I'll look into that today.",
        "That makes me smile! Thanks for sharing.",
        "Got it—keeping that in mind!"
    )
    return warm.random()
}

fun playGentleChime() {
    try {
        val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 45)
        tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 160)
    } catch (_: Throwable) {
    }
}
