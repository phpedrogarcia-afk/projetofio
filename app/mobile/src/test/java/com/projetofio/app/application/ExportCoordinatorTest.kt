package com.projetofio.app.application

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ExportCoordinatorTest {
    private val coordinator = ExportCoordinator()

    @Test
    fun cancellationDoesNotBuildOrWritePlaintext() = runBlocking {
        var built = false
        var written = false

        val result = coordinator.export<String>(
            destination = null,
            format = ExportFormat.MARKDOWN,
            buildDocument = {
                built = true
                "private synthetic text"
            },
            writeDocument = { _, _ -> written = true },
        )

        assertEquals(ExportOutcome.CANCELLED, result)
        assertFalse(built)
        assertFalse(written)
    }

    @Test
    fun providerFailureReturnsClosedFailureWithoutRetainedCopy() = runBlocking {
        var observedDocument: String? = null

        val result = coordinator.export(
            destination = "synthetic-provider",
            format = ExportFormat.PLAIN_TEXT,
            buildDocument = { "conteúdo sintético" },
            writeDocument = { _, document ->
                observedDocument = document
                error("synthetic provider failure")
            },
        )

        assertEquals(ExportOutcome.FAILED, result)
        assertEquals("conteúdo sintético", observedDocument)
    }

    @Test
    fun largeUnicodeDocumentReachesDestinationExactly() = runBlocking {
        val source = buildString {
            repeat(20_000) { append("linha $it — çã ☕  \n") }
        }
        var written = ""

        val result = coordinator.export(
            destination = "synthetic-provider",
            format = ExportFormat.MARKDOWN,
            buildDocument = { source },
            writeDocument = { _, document -> written = document },
        )

        assertEquals(ExportOutcome.SUCCESS, result)
        assertTrue(written.length > 400_000)
        assertEquals(source, written)
    }

    @Test
    fun buildDocumentFailureReturnsClosedFailureWithoutCallingWriteDocument() = runBlocking {
        var written = false

        val result = coordinator.export(
            destination = "synthetic-provider",
            format = ExportFormat.MARKDOWN,
            buildDocument = { throw java.io.IOException("disk read failure during snapshot") },
            writeDocument = { _, _ -> written = true },
        )

        assertEquals(ExportOutcome.FAILED, result)
        assertFalse("writeDocument must not be invoked if building fails", written)
    }

    @Test
    fun cancellationExceptionDuringWritePropagatesDirectly() {
        val cancellation = CancellationException("User cancelled export file picker")
        val thrown = runCatching {
            runBlocking {
                coordinator.export(
                    destination = "synthetic-provider",
                    format = ExportFormat.MARKDOWN,
                    buildDocument = { "content" },
                    writeDocument = { _, _ -> throw cancellation },
                )
            }
        }.exceptionOrNull()

        assertSame(cancellation, thrown)
    }

    @Test
    fun cancellationExceptionDuringBuildPropagatesDirectly() {
        val cancellation = CancellationException("Coroutine scope cancelled")
        val thrown = runCatching {
            runBlocking {
                coordinator.export(
                    destination = "synthetic-provider",
                    format = ExportFormat.MARKDOWN,
                    buildDocument = { throw cancellation },
                    writeDocument = { _, _ -> Unit },
                )
            }
        }.exceptionOrNull()

        assertSame(cancellation, thrown)
    }

    @Test
    fun formatArgumentIsPassedFaithfullyToBuildDocument() = runBlocking {
        var receivedFormat: ExportFormat? = null

        coordinator.export(
            destination = "synthetic-provider",
            format = ExportFormat.PLAIN_TEXT,
            buildDocument = { format ->
                receivedFormat = format
                "synthetic document"
            },
            writeDocument = { _, _ -> Unit },
        )

        assertEquals(ExportFormat.PLAIN_TEXT, receivedFormat)
    }
}

