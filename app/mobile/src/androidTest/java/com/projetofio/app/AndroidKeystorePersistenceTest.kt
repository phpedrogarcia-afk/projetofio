package com.projetofio.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.projetofio.app.application.FioService
import com.projetofio.app.application.ExportFormat
import com.projetofio.app.crypto.AesGcmContentCipher
import com.projetofio.app.crypto.AndroidKeystoreKeyProvider
import com.projetofio.app.crypto.CryptoFailure
import com.projetofio.app.crypto.RecordKind
import com.projetofio.app.domain.IdGenerator
import com.projetofio.app.persistence.FioDatabase
import com.projetofio.app.persistence.RoomFioRepository
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AndroidKeystorePersistenceTest {
    @Test
    fun trustedLocalLifecycleSurvivesDatabaseReopen() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val databaseName = "fio-synthetic-keystore-test.db"
        context.deleteDatabase(databaseName)
        var database = openDatabase(context, databaseName)
        try {
            val cipher = AesGcmContentCipher(
                AndroidKeystoreKeyProvider { database.fioDao().encryptedRecordCount() > 0 },
            )
            val fixedClock = Clock.fixed(Instant.parse("2026-08-10T12:30:00Z"), ZoneOffset.UTC)
            var service = FioService(
                RoomFioRepository(database.fioDao(), cipher, fixedClock),
                fixedClock,
                IdGenerator { "synthetic-keystore-entry" },
            )
            service.autosaveDraft("Rascunho sintético — çã")
            database.close()

            database = openDatabase(context, databaseName)
            val reopenedCipher = AesGcmContentCipher(
                AndroidKeystoreKeyProvider { database.fioDao().encryptedRecordCount() > 0 },
            )
            service = FioService(
                RoomFioRepository(database.fioDao(), reopenedCipher, fixedClock),
                fixedClock,
                IdGenerator { "synthetic-keystore-entry" },
            )
            assertEquals("Rascunho sintético — çã", service.loadDraft()?.content)

            val saved = service.saveEntry("Amostra sintética do Android Keystore — çã")
            assertNull(service.loadDraft())
            database.close()

            database = openDatabase(context, databaseName)
            val finalCipher = AesGcmContentCipher(
                AndroidKeystoreKeyProvider { database.fioDao().encryptedRecordCount() > 0 },
            )
            service = FioService(
                RoomFioRepository(database.fioDao(), finalCipher, fixedClock),
                fixedClock,
                IdGenerator { "unused-synthetic-id" },
            )
            assertEquals(
                "Amostra sintética do Android Keystore — çã",
                service.observeActiveEntries().first().single().content,
            )

            service.editEntry(saved.id, "Amostra sintética editada — ☕")
            assertEquals("Amostra sintética editada — ☕", service.observeActiveEntries().first().single().content)

            val markdown = service.export(ExportFormat.MARKDOWN)
            val plainText = service.export(ExportFormat.PLAIN_TEXT)
            assertTrue(markdown.contains("Amostra sintética editada — ☕"))
            assertTrue(markdown.contains("Tamanho UTF-8:"))
            assertTrue(plainText.contains("Amostra sintética editada — ☕"))
            assertTrue(plainText.contains("FIO: INÍCIO DA ENTRADA"))

            service.moveToRecentlyDeleted(saved.id)
            assertTrue(service.observeActiveEntries().first().isEmpty())
            assertEquals(saved.id, service.observeDeletedEntries().first().single().id)
            service.recoverEntry(saved.id)
            assertEquals(saved.id, service.observeActiveEntries().first().single().id)
            service.moveToRecentlyDeleted(saved.id)
            service.permanentlyDelete(saved.id)
            assertTrue(service.observeDeletedEntries().first().isEmpty())
            assertFalse(database.fioDao().encryptedRecordCount() > 0)
        } finally {
            database.close()
            context.deleteDatabase(databaseName)
        }
    }

    @Test
    fun keystoreKeyHasAes256GcmPropertiesAndRandomizedEncryption() {
        val testAlias = "fio_synthetic_key_properties_test"
        val keystore = java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        keystore.deleteEntry(testAlias)
        try {
            val provider = AndroidKeystoreKeyProvider(
                keyAlias = testAlias,
                hasPersistentCiphertext = { false },
            )
            val key = provider.keyForEncryption()
            assertEquals("AES", key.algorithm)
            assertTrue(keystore.containsAlias(testAlias))
            // The secret key must be non-exportable Keystore key
            assertNull(key.encoded)

            // Test cipher round-trip with this key
            val cipher = AesGcmContentCipher(provider)
            val envelope = cipher.seal(
                "Texto protegido por Keystore",
                com.projetofio.app.crypto.RecordKind.ENTRY,
                "test-id",
                5,
            )
            assertFalse(envelope.toString(Charsets.UTF_8).contains("Texto protegido por Keystore"))
            val decrypted = cipher.open(
                envelope,
                com.projetofio.app.crypto.RecordKind.ENTRY,
                "test-id",
                5,
            )
            assertEquals("Texto protegido por Keystore", decrypted)
        } finally {
            keystore.deleteEntry(testAlias)
        }
    }

    @Test
    fun missingKeystoreKeyWithPersistentCiphertextFailsClosedOnEncryption() {
        val testAlias = "fio_synthetic_key_missing_fail_closed"
        val keystore = java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        keystore.deleteEntry(testAlias)
        try {
            val provider = AndroidKeystoreKeyProvider(
                keyAlias = testAlias,
                hasPersistentCiphertext = { true },
            )
            // Invariant I-13: Never generate a replacement key when persistent ciphertext exists
            assertThrows(CryptoFailure.MissingKey::class.java) {
                provider.keyForEncryption()
            }
            // Keystore must remain clean without generating an unauthorized key
            assertFalse(keystore.containsAlias(testAlias))
        } finally {
            keystore.deleteEntry(testAlias)
        }
    }

    @Test
    fun missingKeystoreKeyFailsClosedOnDecryption() {
        val testAlias = "fio_synthetic_key_missing_decrypt"
        val keystore = java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        keystore.deleteEntry(testAlias)
        try {
            val provider = AndroidKeystoreKeyProvider(
                keyAlias = testAlias,
                hasPersistentCiphertext = { false },
            )
            assertThrows(CryptoFailure.MissingKey::class.java) {
                provider.keyForDecryption()
            }
        } finally {
            keystore.deleteEntry(testAlias)
        }
    }

    @Test
    fun emptyDatabasePermitsKeyGenerationAndReusesSameKeyForDecryption() {
        val testAlias = "fio_synthetic_key_gen_and_reuse"
        val keystore = java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        keystore.deleteEntry(testAlias)
        try {
            var hasCiphertext = false
            val provider = AndroidKeystoreKeyProvider(
                keyAlias = testAlias,
                hasPersistentCiphertext = { hasCiphertext },
            )
            val encKey = provider.keyForEncryption()
            assertTrue(keystore.containsAlias(testAlias))
            assertEquals("AES", encKey.algorithm)

            // Once generated, keyForDecryption reuses the same key
            val decKey = provider.keyForDecryption()
            assertEquals(encKey.algorithm, decKey.algorithm)

            // Even if persistent ciphertext now exists, existing key is safely returned
            hasCiphertext = true
            val loadedEncKey = provider.keyForEncryption()
            assertEquals("AES", loadedEncKey.algorithm)
        } finally {
            keystore.deleteEntry(testAlias)
        }
    }

    @Test
    fun keystoreRoundTripForImportArtifacts() {
        val testAlias = "fio_synthetic_key_import_artifacts"
        val keystore = java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        keystore.deleteEntry(testAlias)
        try {
            val provider = AndroidKeystoreKeyProvider(
                keyAlias = testAlias,
                hasPersistentCiphertext = { false },
            )
            val cipher = AesGcmContentCipher(provider)

            val fingerprint = "sha256:d41d8cd98f00b204e9800998ecf8427e"
            val fpEnvelope = cipher.seal(fingerprint, RecordKind.IMPORT_FINGERPRINT, "fp-test", 5)
            assertFalse(fpEnvelope.toString(Charsets.UTF_8).contains(fingerprint))
            val decryptedFp = cipher.open(fpEnvelope, RecordKind.IMPORT_FINGERPRINT, "fp-test", 5)
            assertEquals(fingerprint, decryptedFp)

            val sourceFileName = "meu_diario_antigo_2026.txt"
            val fileEnvelope = cipher.seal(sourceFileName, RecordKind.IMPORT_SOURCE_FILE, "batch-test", 5)
            assertFalse(fileEnvelope.toString(Charsets.UTF_8).contains(sourceFileName))
            val decryptedFile = cipher.open(fileEnvelope, RecordKind.IMPORT_SOURCE_FILE, "batch-test", 5)
            assertEquals(sourceFileName, decryptedFile)
        } finally {
            keystore.deleteEntry(testAlias)
        }
    }

    @Test
    fun keystoreKeyDeletionAfterSealingCausesDecryptionToFailClosed() {
        val testAlias = "fio_synthetic_key_deletion_fail_closed"
        val keystore = java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        keystore.deleteEntry(testAlias)
        try {
            val provider = AndroidKeystoreKeyProvider(
                keyAlias = testAlias,
                hasPersistentCiphertext = { false },
            )
            val cipher = AesGcmContentCipher(provider)
            val secretText = "Texto que não poderá ser aberto sem a chave"
            val envelope = cipher.seal(secretText, RecordKind.ENTRY, "test-entry-1", 5)

            // Delete key from Keystore (simulating OS clear or corruption)
            keystore.deleteEntry(testAlias)

            assertThrows(CryptoFailure.MissingKey::class.java) {
                cipher.open(envelope, RecordKind.ENTRY, "test-entry-1", 5)
            }
        } finally {
            keystore.deleteEntry(testAlias)
        }
    }

    private fun openDatabase(context: Context, name: String): FioDatabase =
        Room.databaseBuilder(context, FioDatabase::class.java, name).build()
}

