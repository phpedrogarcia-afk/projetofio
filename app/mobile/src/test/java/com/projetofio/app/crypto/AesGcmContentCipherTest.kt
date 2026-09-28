package com.projetofio.app.crypto

import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test

class AesGcmContentCipherTest {
    private val key = SecretKeySpec(ByteArray(32) { (it * 7 + 3).toByte() }, "AES")
    private val cipher = AesGcmContentCipher(FixedProvider(key))

    @Test
    fun exactUnicodeRoundTrip() {
        val source = "Chuva — café ☕\n  espaço preservado  "
        val envelope = cipher.seal(source, RecordKind.ENTRY, "entry-a", 1)
        assertEquals(source, cipher.open(envelope, RecordKind.ENTRY, "entry-a", 1))
    }

    @Test
    fun everySealUsesDifferentIv() {
        val first = cipher.seal("texto sintético", RecordKind.ENTRY, "entry-a", 1)
        val second = cipher.seal("texto sintético", RecordKind.ENTRY, "entry-a", 1)
        assertFalse(first.contentEquals(second))
        assertFalse(EnvelopeCodec.decode(first).iv.contentEquals(EnvelopeCodec.decode(second).iv))
    }

    @Test
    fun associatedDataIsStableAndLengthDelimited() {
        val first = cipher.associatedData(RecordKind.ENTRY, "ab", 1)
        val second = cipher.associatedData(RecordKind.ENTRY, "a", 1)
        assertFalse(first.contentEquals(second))
        assertArrayEquals(first, cipher.associatedData(RecordKind.ENTRY, "ab", 1))
    }

    @Test
    fun wrongAssociatedDataStopsSafely() {
        val envelope = cipher.seal("texto sintético", RecordKind.ENTRY, "entry-a", 1)
        assertThrows(CryptoFailure.AuthenticationFailed::class.java) {
            cipher.open(envelope, RecordKind.ENTRY, "entry-b", 1)
        }
    }

    @Test
    fun tamperStopsSafely() {
        val envelope = cipher.seal("texto sintético", RecordKind.DRAFT, "draft-a", 1)
        envelope[envelope.lastIndex] = (envelope.last().toInt() xor 1).toByte()
        assertThrows(CryptoFailure.AuthenticationFailed::class.java) {
            cipher.open(envelope, RecordKind.DRAFT, "draft-a", 1)
        }
    }

    @Test
    fun truncationIsRejected() {
        val envelope = cipher.seal("texto sintético", RecordKind.ENTRY, "entry-a", 1)
        assertThrows(CryptoFailure.InvalidEnvelope::class.java) {
            cipher.open(envelope.copyOf(envelope.size - 3), RecordKind.ENTRY, "entry-a", 1)
        }
    }

    @Test
    fun unsupportedEnvelopeVersionIsRejected() {
        val envelope = cipher.seal("texto sintético", RecordKind.ENTRY, "entry-a", 1)
        envelope[4] = 99
        assertThrows(CryptoFailure.UnsupportedVersion::class.java) {
            cipher.open(envelope, RecordKind.ENTRY, "entry-a", 1)
        }
    }

    @Test
    fun missingKeyDoesNotBecomeEmptyContent() {
        val missing = AesGcmContentCipher(object : ContentKeyProvider {
            override fun keyForEncryption(): SecretKey = throw CryptoFailure.MissingKey()
            override fun keyForDecryption(): SecretKey = throw CryptoFailure.MissingKey()
        })
        val envelope = cipher.seal("texto sintético", RecordKind.ENTRY, "entry-a", 1)
        assertThrows(CryptoFailure.MissingKey::class.java) {
            missing.open(envelope, RecordKind.ENTRY, "entry-a", 1)
        }
    }

    @Test
    fun crossKindAadIsolationStopsConfusedRecordSubstitution() {
        val plaintext = "Texto estritamente confidencial de entrada"
        val entryEnvelope = cipher.seal(plaintext, RecordKind.ENTRY, "shared-id-1", 5)

        // Attempting to open an ENTRY ciphertext as an OBSERVATION, DRAFT or IMPORT_FINGERPRINT must fail
        for (wrongKind in listOf(RecordKind.OBSERVATION, RecordKind.DRAFT, RecordKind.IMPORT_FINGERPRINT, RecordKind.IMPORT_SOURCE_FILE)) {
            assertThrows(CryptoFailure.AuthenticationFailed::class.java) {
                cipher.open(entryEnvelope, wrongKind, "shared-id-1", 5)
            }
        }
    }

    @Test
    fun schemaVersionMismatchAadIsolationStopsVersionDowngrade() {
        val plaintext = "Nota migrada para schema 5"
        val envelopeV5 = cipher.seal(plaintext, RecordKind.ENTRY, "entry-v5", 5)

        // Attempting to open a schema 5 envelope claiming schema 4 must fail authentication
        assertThrows(CryptoFailure.AuthenticationFailed::class.java) {
            cipher.open(envelopeV5, RecordKind.ENTRY, "entry-v5", 4)
        }
        // And vice-versa
        val envelopeV4 = cipher.seal(plaintext, RecordKind.ENTRY, "entry-v4", 4)
        assertThrows(CryptoFailure.AuthenticationFailed::class.java) {
            cipher.open(envelopeV4, RecordKind.ENTRY, "entry-v4", 5)
        }
    }

    @Test
    fun observationAndImportKindRoundTrip() {
        val observationText = "Reflexão posterior anexada à nota: o tempo amadurece as palavras."
        val obsEnvelope = cipher.seal(observationText, RecordKind.OBSERVATION, "obs-101", 5)
        assertEquals(observationText, cipher.open(obsEnvelope, RecordKind.OBSERVATION, "obs-101", 5))

        val fingerprint = "sha256-abc123def456-synthetic-fp"
        val fpEnvelope = cipher.seal(fingerprint, RecordKind.IMPORT_FINGERPRINT, "fp-101", 5)
        assertEquals(fingerprint, cipher.open(fpEnvelope, RecordKind.IMPORT_FINGERPRINT, "fp-101", 5))

        val sourceFileName = "diario_2026_pessoal.md"
        val fileEnvelope = cipher.seal(sourceFileName, RecordKind.IMPORT_SOURCE_FILE, "batch-101", 5)
        assertEquals(sourceFileName, cipher.open(fileEnvelope, RecordKind.IMPORT_SOURCE_FILE, "batch-101", 5))
    }

    @Test
    fun unpairedSurrogatesRejectedInPlaintextBeforeEncryption() {
        // High surrogate without low surrogate
        val malformedHigh = "Texto com surrogate órfão \uD800 no meio"
        assertThrows(CryptoFailure.InvalidPlaintext::class.java) {
            cipher.seal(malformedHigh, RecordKind.ENTRY, "entry-bad", 5)
        }

        // Low surrogate without high surrogate
        val malformedLow = "Texto com surrogate órfão \uDC00 no final"
        assertThrows(CryptoFailure.InvalidPlaintext::class.java) {
            cipher.seal(malformedLow, RecordKind.ENTRY, "entry-bad", 5)
        }
    }

    private class FixedProvider(private val key: SecretKey) : ContentKeyProvider {
        override fun keyForEncryption(): SecretKey = key
        override fun keyForDecryption(): SecretKey = key
    }
}
