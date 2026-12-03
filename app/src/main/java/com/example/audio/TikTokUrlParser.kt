package com.example.audio

import java.util.regex.Pattern

/**
 * Extracts and validates TikTok URLs from raw shared text or clipboard strings.
 */
object TikTokUrlParser {

  private val URL_PATTERN: Pattern =
    Pattern.compile("https?://[^\\s\"'<>]+", Pattern.CASE_INSENSITIVE)

  private val ALLOWED_HOSTS = setOf(
    "tiktok.com",
    "www.tiktok.com",
    "m.tiktok.com",
    "vm.tiktok.com",
    "vt.tiktok.com",
    "tiktokv.com",
  )

  fun extractTikTokUrl(rawText: String?): String? {
    if (rawText.isNullOrBlank()) return null
    val matcher = URL_PATTERN.matcher(rawText)
    while (matcher.find()) {
      val candidate = matcher.group().trimEnd('.', ',', ')', ']', '!', '?')
      if (isValidTikTokUrl(candidate)) {
        return candidate
      }
    }
    return null
  }

  fun isValidTikTokUrl(url: String): Boolean {
    val lower = url.lowercase()
    if (!lower.startsWith("http://") && !lower.startsWith("https://")) return false
    val host = lower
      .substringAfter("://")
      .substringBefore('/')
      .substringBefore('?')
      .substringBefore(':')
    return ALLOWED_HOSTS.any { allowed -> host == allowed || host.endsWith(".$allowed") }
  }

  fun sanitizeFileName(raw: String): String {
    val cleaned = raw
      .replace(Regex("[\\\\/:*?\"<>|]"), "_")
      .replace(Regex("\\s+"), " ")
      .trim()
      .take(72)
    return cleaned.ifBlank { "tiktok_sound_${System.currentTimeMillis()}" }
  }
}
