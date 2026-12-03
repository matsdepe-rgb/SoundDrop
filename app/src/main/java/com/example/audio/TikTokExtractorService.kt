package com.example.audio

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Resolves shared TikTok URLs and extracts the audio stream, cover artwork,
 * sound title, and creator/artist metadata.
 */
class TikTokExtractorService(private val context: Context) {

  data class ExtractedTikTokAudio(
    val sourceUrl: String,
    val canonicalUrl: String,
    val title: String,
    val creatorDisplayName: String,
    val creatorHandle: String,
    val album: String,
    val durationMs: Long,
    val audioBytes: ByteArray,
    val isMp3: Boolean,
    val coverArtBytes: ByteArray?,
    val coverPreviewUrl: String?,
  )

  private val client: OkHttpClient = OkHttpClient.Builder()
    .followRedirects(true)
    .followSslRedirects(true)
    .connectTimeout(20, TimeUnit.SECONDS)
    .readTimeout(45, TimeUnit.SECONDS)
    .build()

  suspend fun extractFromUrl(
    rawInput: String,
    preferHandleAsArtist: Boolean,
    defaultAlbum: String,
    onStageUpdate: (String) -> Unit,
  ): ExtractedTikTokAudio = withContext(Dispatchers.IO) {
    val cleanUrl = TikTokUrlParser.extractTikTokUrl(rawInput)
      ?: throw IllegalArgumentException("Please enter or share a valid TikTok link.")

    onStageUpdate("Resolving TikTok link…")
    val canonicalUrl = resolveRedirects(cleanUrl)

    onStageUpdate("Fetching sound & creator metadata…")
    val resolved = fetchViaTikWm(canonicalUrl)
      ?: fetchViaTikTokPageAndOembed(canonicalUrl)
      ?: throw IllegalStateException(
        "Could not extract audio from this TikTok post. It may be private or region-restricted."
      )

    onStageUpdate("Downloading audio stream…")
    val downloadedAudio = downloadBytes(resolved.audioDownloadUrl)
    val isDirectMp3 = Id3TagWriter.isLikelyMp3(downloadedAudio)

    val (finalAudioBytes, isMp3) = if (isDirectMp3) {
      downloadedAudio to true
    } else {
      val tempVideo = File.createTempFile("tik_dl_", ".mp4", context.cacheDir)
      try {
        tempVideo.writeBytes(downloadedAudio)
        LocalVideoAudioExtractor.extractFromFile(context, tempVideo)
      } finally {
        tempVideo.delete()
      }
    }

    onStageUpdate("Downloading cover artwork…")
    val rawCover = resolved.coverUrl?.let { url ->
      runCatching { downloadBytes(url) }.getOrNull()
    }
    val coverJpeg = rawCover?.let { CoverArtProcessor.normalizeToSquareJpeg(it) }

    val cleanTitle = cleanTrackTitle(
      rawSoundTitle = resolved.soundTitle,
      fallbackCaption = resolved.caption,
    )
    val artistName = chooseArtistName(
      preferHandle = preferHandleAsArtist,
      displayName = resolved.creatorDisplayName,
      handle = resolved.creatorHandle,
      soundAuthor = resolved.soundAuthor,
    )

    ExtractedTikTokAudio(
      sourceUrl = cleanUrl,
      canonicalUrl = canonicalUrl,
      title = cleanTitle,
      creatorDisplayName = resolved.creatorDisplayName,
      creatorHandle = resolved.creatorHandle,
      album = defaultAlbum.ifBlank { "TikTok Sounds" },
      durationMs = resolved.durationSeconds * 1000L,
      audioBytes = finalAudioBytes,
      isMp3 = isMp3,
      coverArtBytes = coverJpeg,
      coverPreviewUrl = resolved.coverUrl,
    )
  }

  private data class ResolvedMedia(
    val soundTitle: String,
    val soundAuthor: String,
    val caption: String,
    val creatorDisplayName: String,
    val creatorHandle: String,
    val durationSeconds: Long,
    val audioDownloadUrl: String,
    val coverUrl: String?,
  )

  private fun resolveRedirects(url: String): String {
    val request = Request.Builder()
      .url(url)
      .header("User-Agent", DESKTOP_UA)
      .get()
      .build()
    return runCatching {
      client.newCall(request).execute().use { resp ->
        resp.request.url.toString()
      }
    }.getOrDefault(url)
  }

  private fun fetchViaTikWm(canonicalUrl: String): ResolvedMedia? {
    val encoded = URLEncoder.encode(canonicalUrl, "UTF-8")
    val apiUrl = "https://www.tikwm.com/api/?url=$encoded"
    val request = Request.Builder()
      .url(apiUrl)
      .header("User-Agent", DESKTOP_UA)
      .header("Accept", "application/json")
      .get()
      .build()

    return runCatching {
      client.newCall(request).execute().use { resp ->
        if (!resp.isSuccessful) return@use null
        val body = resp.body?.string() ?: return@use null
        val root = JSONObject(body)
        if (root.optInt("code", -1) != 0) return@use null
        val data = root.optJSONObject("data") ?: return@use null
        val musicInfo = data.optJSONObject("music_info")
        val authorInfo = data.optJSONObject("author")

        val audioUrl = data.optString("music")
          .ifBlank { musicInfo?.optString("play").orEmpty() }
          .ifBlank { data.optString("play") }
        if (audioUrl.isBlank()) return@use null

        val coverUrl = musicInfo?.optString("cover")?.takeIf { it.isNotBlank() }
          ?: data.optString("origin_cover").takeIf { it.isNotBlank() }
          ?: data.optString("cover").takeIf { it.isNotBlank() }
          ?: authorInfo?.optString("avatar")?.takeIf { it.isNotBlank() }

        val nickname = authorInfo?.optString("nickname").orEmpty()
        val uniqueId = authorInfo?.optString("unique_id").orEmpty()
        val soundTitle = musicInfo?.optString("title").orEmpty()
        val soundAuthor = musicInfo?.optString("author").orEmpty()
        val caption = data.optString("title").orEmpty()
        val duration = data.optLong("duration", 0L)

        ResolvedMedia(
          soundTitle = soundTitle,
          soundAuthor = soundAuthor,
          caption = caption,
          creatorDisplayName = nickname.ifBlank { uniqueId.ifBlank { soundAuthor } },
          creatorHandle = if (uniqueId.isNotBlank()) "@$uniqueId" else nickname,
          durationSeconds = duration,
          audioDownloadUrl = audioUrl,
          coverUrl = coverUrl,
        )
      }
    }.getOrNull()
  }

  private fun fetchViaTikTokPageAndOembed(canonicalUrl: String): ResolvedMedia? {
    val encoded = URLEncoder.encode(canonicalUrl, "UTF-8")
    var oembedTitle = ""
    var oembedAuthor = ""
    var oembedThumb: String? = null

    runCatching {
      val oembedReq = Request.Builder()
        .url("https://www.tiktok.com/oembed?url=$encoded")
        .header("User-Agent", DESKTOP_UA)
        .get()
        .build()
      client.newCall(oembedReq).execute().use { resp ->
        if (resp.isSuccessful) {
          val json = JSONObject(resp.body?.string().orEmpty())
          oembedTitle = json.optString("title")
          oembedAuthor = json.optString("author_name")
          oembedThumb = json.optString("thumbnail_url").takeIf { it.isNotBlank() }
        }
      }
    }

    val htmlReq = Request.Builder()
      .url(canonicalUrl)
      .header("User-Agent", DESKTOP_UA)
      .header("Accept-Language", "en-US,en;q=0.9")
      .get()
      .build()

    val html = runCatching {
      client.newCall(htmlReq).execute().use { resp ->
        if (resp.isSuccessful) resp.body?.string() else null
      }
    }.getOrNull() ?: return null

    val rehydrationMatch = Regex(
      """<script[^>]*id="__UNIVERSAL_DATA_FOR_REHYDRATION__"[^>]*>(.*?)</script>""",
      RegexOption.DOT_MATCHES_ALL,
    ).find(html)?.groupValues?.getOrNull(1) ?: return null

    return runCatching {
      val root = JSONObject(rehydrationMatch)
      val defaultScope = root.optJSONObject("__DEFAULT_SCOPE__") ?: return@runCatching null
      val videoDetail = defaultScope.optJSONObject("webapp.video-detail")
      val itemStruct = videoDetail
        ?.optJSONObject("itemInfo")
        ?.optJSONObject("itemStruct") ?: return@runCatching null

      val music = itemStruct.optJSONObject("music")
      val author = itemStruct.optJSONObject("author")
      val video = itemStruct.optJSONObject("video")

      val audioUrl = music?.optString("playUrl")?.takeIf { it.isNotBlank() }
        ?: video?.optString("playAddr")?.takeIf { it.isNotBlank() }
        ?: return@runCatching null

      val coverUrl = music?.optString("coverLarge")?.takeIf { it.isNotBlank() }
        ?: video?.optString("cover")?.takeIf { it.isNotBlank() }
        ?: oembedThumb

      val nickname = author?.optString("nickname").orEmpty().ifBlank { oembedAuthor }
      val uniqueId = author?.optString("uniqueId").orEmpty()

      ResolvedMedia(
        soundTitle = music?.optString("title").orEmpty(),
        soundAuthor = music?.optString("authorName").orEmpty(),
        caption = itemStruct.optString("desc").ifBlank { oembedTitle },
        creatorDisplayName = nickname.ifBlank { "TikTok Creator" },
        creatorHandle = if (uniqueId.isNotBlank()) "@$uniqueId" else nickname,
        durationSeconds = music?.optLong("duration", 0L) ?: 0L,
        audioDownloadUrl = audioUrl,
        coverUrl = coverUrl,
      )
    }.getOrNull()
  }

  private fun downloadBytes(url: String): ByteArray {
    val request = Request.Builder()
      .url(url)
      .header("User-Agent", DESKTOP_UA)
      .header("Referer", "https://www.tiktok.com/")
      .get()
      .build()
    client.newCall(request).execute().use { resp ->
      if (!resp.isSuccessful) {
        throw IllegalStateException("Download failed with HTTP ${resp.code}")
      }
      return resp.body?.bytes()
        ?: throw IllegalStateException("Empty response body while downloading media.")
    }
  }

  private fun cleanTrackTitle(rawSoundTitle: String, fallbackCaption: String): String {
    val trimmedSound = rawSoundTitle.trim()
    if (trimmedSound.isNotBlank()) {
      // Turn "original sound - creator" into a cleaner title if there is no distinct sound name,
      // while preserving genuine sound names.
      val lower = trimmedSound.lowercase()
      if ((lower.startsWith("original sound - ") || lower.startsWith("sonido original - ")) &&
        fallbackCaption.isNotBlank()
      ) {
        val shortCaption = fallbackCaption
          .replace(Regex("#\\S+"), "")
          .replace(Regex("\\s+"), " ")
          .trim()
          .take(56)
        if (shortCaption.length >= 4) return shortCaption
      }
      return trimmedSound
    }

    val cleanedCaption = fallbackCaption
      .replace(Regex("#\\S+"), "")
      .replace(Regex("\\s+"), " ")
      .trim()
      .take(56)
    return cleanedCaption.ifBlank { "TikTok Sound" }
  }

  private fun chooseArtistName(
    preferHandle: Boolean,
    displayName: String,
    handle: String,
    soundAuthor: String,
  ): String {
    val primary = if (preferHandle) handle else displayName
    return primary.ifBlank { soundAuthor.ifBlank { "TikTok Creator" } }
  }

  companion object {
    private const val DESKTOP_UA =
      "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
  }
}
