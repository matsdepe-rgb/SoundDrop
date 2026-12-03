package com.example

import com.example.audio.Id3TagWriter
import com.example.audio.TikTokUrlParser
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.StandardCharsets

class Id3AndParserTest {

  @Test
  fun writeId3v23_embedsTitleArtistAlbumAndCoverAndPreservesMp3Payload() {
    val fakeMp3Frame = byteArrayOf(0xFF.toByte(), 0xFB.toByte(), 0x90.toByte(), 0x00, 0x11, 0x22, 0x33)
    val fakeJpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 0x01, 0x02)

    val tagged = Id3TagWriter.writeId3v23(
      mp3Bytes = fakeMp3Frame,
      metadata = Id3TagWriter.Metadata(
        title = "Midnight Groove",
        artist = "@dj_tiktok",
        album = "TikTok Sounds",
        coverArtBytes = fakeJpeg,
      ),
    )

    // Verify ID3v2.3 header
    assertEquals('I'.code.toByte(), tagged[0])
    assertEquals('D'.code.toByte(), tagged[1])
    assertEquals('3'.code.toByte(), tagged[2])
    assertEquals(0x03.toByte(), tagged[3])
    assertEquals(0x00.toByte(), tagged[4])

    val bodySize = Id3TagWriter.decodeSynchsafe(tagged, 6)
    assertEquals(tagged.size - fakeMp3Frame.size, 10 + bodySize)

    // Verify original MP3 frames appear intact after the ID3v2.3 tag
    val payloadSlice = tagged.copyOfRange(10 + bodySize, tagged.size)
    assertArrayEquals(fakeMp3Frame, payloadSlice)

    // Verify frame markers are present inside the tag block
    val tagAscii = String(tagged.copyOfRange(0, 10 + bodySize), StandardCharsets.ISO_8859_1)
    assertTrue(tagAscii.contains("TIT2"))
    assertTrue(tagAscii.contains("TPE1"))
    assertTrue(tagAscii.contains("TALB"))
    assertTrue(tagAscii.contains("APIC"))
    assertTrue(tagAscii.contains("image/jpeg"))
  }

  @Test
  fun writeId3v23_stripsExistingId3v2AndId3v1Tags() {
    val rawFrame = byteArrayOf(0xFF.toByte(), 0xFB.toByte(), 0x50, 0x00, 0x44, 0x55)
    val firstPass = Id3TagWriter.writeId3v23(
      mp3Bytes = rawFrame,
      metadata = Id3TagWriter.Metadata(title = "Old Title", artist = "Old Artist"),
    )
    // Append a 128-byte ID3v1 footer
    val id3v1 = ByteArray(128).apply {
      this[0] = 'T'.code.toByte()
      this[1] = 'A'.code.toByte()
      this[2] = 'G'.code.toByte()
    }
    val secondPass = Id3TagWriter.writeId3v23(
      mp3Bytes = firstPass + id3v1,
      metadata = Id3TagWriter.Metadata(title = "New Title", artist = "New Artist"),
    )

    val bodySize = Id3TagWriter.decodeSynchsafe(secondPass, 6)
    val audioAfterTag = secondPass.copyOfRange(10 + bodySize, secondPass.size)
    assertArrayEquals(rawFrame, audioAfterTag)
    assertTrue(Id3TagWriter.isLikelyMp3(secondPass))
  }

  @Test
  fun extractTikTokUrl_handlesSharedTextAndRejectsOtherUrls() {
    val shared = "Check out this sound! https://vm.tiktok.com/ZGe987654/ #fyp"
    assertEquals("https://vm.tiktok.com/ZGe987654/", TikTokUrlParser.extractTikTokUrl(shared))

    val full = "https://www.tiktok.com/@musicmaker/video/7345678901234567890?is_from_webapp=1"
    assertEquals(full, TikTokUrlParser.extractTikTokUrl(full))

    assertNull(TikTokUrlParser.extractTikTokUrl("https://example.com/video/123"))
    assertFalse(TikTokUrlParser.isValidTikTokUrl("https://not-tiktok.com/abc"))
  }

  @Test
  fun sanitizeFileName_replacesIllegalPathCharacters() {
    val cleaned = TikTokUrlParser.sanitizeFileName("DJ / Cool: \"Beat\" <2026>?")
    assertFalse(cleaned.contains("/"))
    assertFalse(cleaned.contains(":"))
    assertFalse(cleaned.contains("\""))
    assertFalse(cleaned.contains("<"))
    assertFalse(cleaned.contains(">"))
    assertFalse(cleaned.contains("?"))
  }
}
