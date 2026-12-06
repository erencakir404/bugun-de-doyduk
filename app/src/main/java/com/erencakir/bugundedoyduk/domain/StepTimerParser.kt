package com.erencakir.bugundedoyduk.domain

data class DetectedTimer(
    val seconds: Int,
    val label: String
)

object StepTimerParser {
    private val SECOND_REGEX = Regex("(\\d+)(?:\\s*[–\\-]\\s*(\\d+))?\\s*(?:saniye|sn)\\b", RegexOption.IGNORE_CASE)
    private val MINUTE_REGEX = Regex("(\\d+)(?:\\s*[–\\-]\\s*(\\d+))?\\s*(?:dakika|dk)\\b", RegexOption.IGNORE_CASE)
    private val HOUR_REGEX = Regex("(\\d+)(?:\\s*[–\\-]\\s*(\\d+))?\\s*(?:saat|sa)\\b", RegexOption.IGNORE_CASE)

    fun extract(stepText: String): DetectedTimer? {
        SECOND_REGEX.find(stepText)?.let { m ->
            val first = m.groupValues[1].toIntOrNull() ?: return@let
            val second = m.groupValues[2].toIntOrNull()
            val secs = (second ?: first).coerceIn(5, 3600)
            return DetectedTimer(secs, formatDuration(secs))
        }
        MINUTE_REGEX.find(stepText)?.let { m ->
            val first = m.groupValues[1].toIntOrNull() ?: return@let
            val second = m.groupValues[2].toIntOrNull()
            val mins = (second ?: first).coerceIn(1, 180)
            val secs = mins * 60
            return DetectedTimer(secs, formatDuration(secs))
        }
        HOUR_REGEX.find(stepText)?.let { m ->
            val first = m.groupValues[1].toIntOrNull() ?: return@let
            val second = m.groupValues[2].toIntOrNull()
            val hrs = (second ?: first).coerceIn(1, 12)
            val secs = hrs * 3600
            return DetectedTimer(secs, formatDuration(secs))
        }
        return null
    }

    fun formatDuration(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val hours = safe / 3600
        val mins = (safe % 3600) / 60
        val secs = safe % 60
        return when {
            hours > 0 && mins > 0 -> "$hours sa $mins dk"
            hours > 0 -> "$hours sa"
            mins > 0 && secs > 0 -> "$mins dk $secs sn"
            mins > 0 -> "$mins dk"
            else -> "$secs sn"
        }
    }

    fun formatClock(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val hours = safe / 3600
        val mins = (safe % 3600) / 60
        val secs = safe % 60
        return if (hours > 0) {
            String.format("%d:%02d:%02d", hours, mins, secs)
        } else {
            String.format("%02d:%02d", mins, secs)
        }
    }
}
