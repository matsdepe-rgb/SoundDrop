package com.example.audio

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets

/**
 * Pure-Kotlin spec-compliant ID3v2.3 binary tag writer.
 *
 * Strips any existing ID3v2 header at the start of an MP3 byte array and any trailing ID3v1 tag,
 * then prepends a clean ID3v2.3 tag containing UTF-16 encoded TIT2 (Title), TPE1 (Artist/Creator),
 * TALB (Album), TCON (Genre), COMM (Source URL), and APIC (Front Cover JPEG/PNG).
 */
object Id3TagWriter {

  data class Metadata(
    val title: String,
    val artist: String,
    val album: String = "TikTok Sounds",
    val genre: String = "TikTok",
    val comment: String = "",
    val coverArtBytes: ByteArray? = null,
    val coverMimeType: String = "image/jpeg",
  )

  fun writeId3v23(mp3Bytes: ByteArray, metadata: Metadata): ByteArray {
    val audioPayload = stripExistingTags(mp3Bytes)
    val framesStream = ByteArrayOutputStream()

    if (metadata.title.isNotBlank()) {
      framesStream.write(buildTextFrame("TIT2", metadata.title.trim()))
    }
    if (metadata.artist.isNotBlank()) {
      framesStream.write(buildTextFrame("TPE1", metadata.artist.trim()))
    }
    if (metadata.album.isNotBlank()) {
      framesStream.write(buildTextFrame("TALB", metadata.album.trim()))
    }
    if (metadata.genre.isNotBlank()) {
      framesStream.write(buildTextFrame("TCON", metadata.genre.trim()))
    }
    if (metadata.comment.isNotBlank()) {
      framesStream.write(buildCommentFrame(metadata.comment.trim()))
    }
    val coverBytes = metadata.coverArtBytes
    if (coverBytes != null && coverBytes.isNotEmpty()) {
      framesStream.write(buildApicFrame(coverBytes, metadata.coverMimeType))
    }

    val framesBytes = framesStream.toByteArray()
    val header = buildId3Header(framesBytes.size)

    return ByteArrayOutputStream(header.size + framesBytes.size + audioPayload.size).apply {
      write(header)
      write(framesBytes)
      write(audioPayload)
    }.toByteArray()
  }

  /**
   * Checks whether [bytes] begins with an ID3v2 header or an MPEG audio frame sync word.
   */
  fun isLikelyMp3(bytes: ByteArray): Boolean {
    if (bytes.size < 10) return false
    if (bytes[0] == 'I'.code.toByte() &&
      bytes[1] == 'D'.code.toByte() &&
      bytes[2] == '3'.code.toByte()
    ) {
      return true
    }
    val b0 = bytes[0].toInt() and 0xFF
    val b1 = bytes[1].toInt() and 0xFF
    // MPEG audio frame sync: 11 set bits (0xFF followed by 0xE0..0xFF) and valid layer != 00
    return b0 == 0xFF && (b1 and 0xE0) == 0xE0 && (b1 and 0x06) != 0x00
  }

  internal fun stripExistingTags(bytes: ByteArray): ByteArray {
    var startOffset = 0
    if (bytes.size >= 10 &&
      bytes[0] == 'I'.code.toByte() &&
      bytes[1] == 'D'.code.toByte() &&
      bytes[2] == '3'.code.toByte()
    ) {
      val flags = bytes[5].toInt() and 0xFF
      val hasFooter = (flags and 0x10) != 0
      val tagBodySize = decodeSynchsafe(bytes, 6)
      val candidateEnd = 10 + tagBodySize + if (hasFooter) 10 else 0
      if (candidateEnd in 10..bytes.size) {
        startOffset = candidateEnd
      }
    }

    var endOffset = bytes.size
    if (endOffset - startOffset >= 128) {
      val tagPos = endOffset - 128
      if (bytes[tagPos] == 'T'.code.toByte() &&
        bytes[tagPos + 1] == 'A'.code.toByte() &&
        bytes[tagPos + 2] == 'G'.code.toByte()
      ) {
        endOffset = tagPos
      }
    }

    return if (startOffset == 0 && endOffset == bytes.size) {
      bytes
    } else {
      bytes.copyOfRange(startOffset, endOffset)
    }
  }

  private fun buildId3Header(bodySize: Int): ByteArray {
    val header = ByteArray(10)
    header[0] = 'I'.code.toByte()
    header[1] = 'D'.code.toByte()
    header[2] = '3'.code.toByte()
    header[3] = 0x03 // ID3v2.3
    header[4] = 0x00
    header[5] = 0x00 // Flags
    val encoded = encodeSynchsafe(bodySize)
    System.arraycopy(encoded, 0, header, 6, 4)
    return header
  }

  private fun buildTextFrame(frameId: String, value: String): ByteArray {
    // Encoding 0x01 = UTF-16 with BOM (FE FF for UTF-16BE)
    val utf16Bytes = value.toByteArray(StandardCharsets.UTF_16)
    val payload = ByteArray(1 + utf16Bytes.size)
    payload[0] = 0x01
    System.arraycopy(utf16Bytes, 0, payload, 1, utf16Bytes.size)
    return wrapFrame(frameId, payload)
  }

  private fun buildCommentFrame(comment: String): ByteArray {
    // COMM: [encoding=0x01][lang="eng"][0x00, 0x00 empty short desc UTF-16][comment UTF-16 w/ BOM]
    val textBytes = comment.toByteArray(StandardCharsets.UTF_16)
    val out = ByteArrayOutputStream(1 + 3 + 2 + textBytes.size)
    out.write(0x01)
    out.write('e'.code)
    out.write('n'.code)
    out.write('g'.code)
    out.write(0x00)
    out.write(0x00)
    out.write(textBytes)
    return wrapFrame("COMM", out.toByteArray())
  }

  private fun buildApicFrame(imageBytes: ByteArray, mimeType: String): ByteArray {
    val mimeAscii = mimeType.toByteArray(StandardCharsets.ISO_8859_1)
    val out = ByteArrayOutputStream(1 + mimeAscii.size + 1 + 1 + 1 + imageBytes.size)
    out.write(0x00) // ISO-8859-1 encoding for mime + description
    out.write(mimeAscii)
    out.write(0x00) // Null terminator for mime
    out.write(0x03) // Picture type 0x03 = Front cover
    out.write(0x00) // Empty description null terminator
    out.write(imageBytes)
    return wrapFrame("APIC", out.toByteArray())
  }

  private fun wrapFrame(frameId: String, payload: ByteArray): ByteArray {
    val idBytes = frameId.toByteArray(StandardCharsets.ISO_8859_1)
    require(idBytes.size == 4) { "ID3 frame ID must be 4 ASCII chars: $frameId" }
    val sizeBytes = ByteBuffer.allocate(4).order(ByteOrder.BIG_ENDIAN).putInt(payload.size).array()
    return ByteArrayOutputStream(10 + payload.size).apply {
      write(idBytes)
      write(sizeBytes)
      write(0x00) // Frame flags byte 1
      write(0x00) // Frame flags byte 2
      write(payload)
    }.toByteArray()
  }

  internal fun encodeSynchsafe(value: Int): ByteArray {
    return byteArrayOf(
      ((value shr 21) and 0x7F).toByte(),
      ((value shr 14) and 0x7F).toByte(),
      ((value shr 7) and 0x7F).toByte(),
      (value and 0x7F).toByte(),
    )
  }

  internal fun decodeSynchsafe(bytes: ByteArray, offset: Int): Int {
    return ((bytes[offset].toInt() and 0x7F) shl 21) or
      ((bytes[offset + 1].toInt() and 0x7F) shl 14) or
      ((bytes[offset + 2].toInt() and 0x7F) shl 7) or
      (bytes[offset + 3].toInt() and 0x7F)
  }
}
