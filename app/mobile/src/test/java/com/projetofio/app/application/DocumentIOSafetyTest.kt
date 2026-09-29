package com.projetofio.app.application

import android.content.Context
import android.net.Uri
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class DocumentIOSafetyTest {
    private val context: Context get() = RuntimeEnvironment.getApplication()

    @Test
    fun writeToStreamEncodesUtf8Faithfully() {
        val sample = "Fio: registro confidencial — áéíóú, ãõ, ç, \nlinhas múltiplas e caracteres especiais: § © ®"
        val out = ByteArrayOutputStream()

        writeToStream(out, sample)

        val writtenString = out.toString(StandardCharsets.UTF_8.name())
        assertEquals("Written output must exactly match source string in UTF-8", sample, writtenString)
    }

    @Test
    fun readStreamSafelyReadsNormalPayloadExactly() {
        val sample = "Linha de teste para leitura resiliente de documento local."
        val sampleBytes = sample.toByteArray(StandardCharsets.UTF_8)
        val input = ByteArrayInputStream(sampleBytes)

        val resultBytes = readStreamSafely(input)

        assertArrayEquals(sampleBytes, resultBytes)
        assertEquals(sample, String(resultBytes, StandardCharsets.UTF_8))
    }

    @Test
    fun readStreamSafelyHandlesEmptyStream() {
        val input = ByteArrayInputStream(ByteArray(0))
        val resultBytes = readStreamSafely(input)

        assertEquals(0, resultBytes.size)
    }

    @Test
    fun readStreamSafelyEnforcesMaxBytesCapToPreventOOM() {
        // Create an oversized stream of 50,000 bytes
        val largeData = ByteArray(50_000) { (it % 128).toByte() }
        val input = ByteArrayInputStream(largeData)

        // Read with a strict cap of 1,000 bytes
        val maxCap = 1_000
        val result = readStreamSafely(input, maxBytes = maxCap)

        // The read loop must break as soon as total exceeds maxBytes
        assertTrue("Result length (${result.size}) must be constrained near maxBytes cap ($maxCap)", result.size <= maxCap + DEFAULT_BUFFER_SIZE)
        assertTrue("Result length (${result.size}) must stop well short of 50,000 bytes", result.size < largeData.size)
    }

    @Test
    fun androidDocumentWriterFailsClosedWhenStreamCannotBeOpened() {
        val writer = AndroidDocumentWriter(context.contentResolver)
        val invalidUri = Uri.parse("content://nonexistent.authority.projetofio/file.txt")

        try {
            kotlinx.coroutines.runBlocking {
                writer.write(invalidUri, "document")
            }
            fail("Expected exception when writing to unresolvable URI")
        } catch (_: Exception) {
            // Success: fails closed without crashing silently
        }
    }

    @Test
    fun androidImportDocumentReaderFailsClosedWhenStreamCannotBeOpened() {
        val reader = AndroidImportDocumentReader(context.contentResolver)
        val invalidUri = Uri.parse("content://nonexistent.authority.projetofio/file.txt")

        try {
            reader.read(invalidUri)
            fail("Expected exception when reading unresolvable URI")
        } catch (_: Exception) {
            // Success: fails closed without reading corrupt bytes
        }
    }

    @Test
    fun writeToStreamWritesEmptyDocumentSafely() {
        val out = ByteArrayOutputStream()
        writeToStream(out, "")
        assertEquals(0, out.size())
    }

    @Test
    fun writeToStreamPreservesVeryLargeDocumentWithoutTruncation() {
        val large = buildString {
            repeat(10_000) { append("Linha $it: o tempo não é inimigo; é o guardião do que importa. ☕ \n") }
        }
        val out = ByteArrayOutputStream()
        writeToStream(out, large)

        val written = out.toString(StandardCharsets.UTF_8.name())
        assertEquals(large.length, written.length)
        assertEquals(large, written)
    }

    @Test
    fun readStreamSafelyReadsExactLimitWithoutExceedingMaxBytesPrematurely() {
        val exactSize = 4096
        val data = ByteArray(exactSize) { (it % 127).toByte() }
        val input = ByteArrayInputStream(data)

        val result = readStreamSafely(input, maxBytes = exactSize)
        assertEquals(exactSize, result.size)
        assertArrayEquals(data, result)
    }

    @Test
    fun writeToStreamPreservesSpecialUnicodeAndSurrogatePairs() {
        val specialPayload = "\uD83D\uDCA0 - símbolo astral com marcação \u200B zero-width e quebras \r\n"
        val out = ByteArrayOutputStream()
        writeToStream(out, specialPayload)

        val written = out.toString(StandardCharsets.UTF_8.name())
        assertEquals(specialPayload, written)
    }
}

