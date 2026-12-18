package com.projetofio.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.projetofio.app.application.FioService
import com.projetofio.app.crypto.AesGcmContentCipher
import com.projetofio.app.crypto.ContentKeyProvider
import com.projetofio.app.crypto.CryptoFailure
import com.projetofio.app.crypto.RecordKind
import com.projetofio.app.domain.IdGenerator
import com.projetofio.app.persistence.DraftEntity
import com.projetofio.app.persistence.FioDatabase
import com.projetofio.app.persistence.RoomFioRepository
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EncryptedPersistenceTest {
    private lateinit var database: FioDatabase
    private lateinit var repository: RoomFioRepository
    private lateinit var cipher: AesGcmContentCipher
    private lateinit var service: FioService

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, FioDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val generator = KeyGenerator.getInstance("AES").apply { init(256) }
        cipher = AesGcmContentCipher(FixedProvider(generator.generateKey()))
        repository = RoomFioRepository(database.fioDao(), cipher, Clock.systemUTC())
        service = FioService(
            repository,
            Clock.fixed(Instant.parse("2026-08-10T12:30:00Z"), ZoneOffset.UTC),
            IdGenerator { "synthetic-entry-id" },
        )
    }

    @After
    fun close() = database.close()

    @Test
    fun persistentPayloadIsCiphertextAndExactContentReopens() = runBlocking {
        val source = "Amostra sintética — çã ☕\nlinha dois"
        val saved = service.saveEntry(source)
        val row = database.fioDao().findEntry(saved.id)!!
        assertFalse(row.contentEnvelope.toString(Charsets.UTF_8).contains(source))
        assertEquals(source, service.observeActiveEntries().first().single().content)
    }

    @Test
    fun draftPersistenceIsCiphertextAndExactContentReopens() = runBlocking {
        val draftText = "Rascunho secreto — çã ☕"
        service.autosaveDraft(draftText)
        val row = database.fioDao().loadDraft()!!
        assertFalse(row.contentEnvelope.toString(Charsets.UTF_8).contains(draftText))
        assertEquals(draftText, service.loadDraft()?.content)
    }

    @Test
    fun observationPersistenceIsCiphertextAndExactContentReopens() = runBlocking {
        val source = "Memória com observação"
        val saved = service.saveEntry(source)
        val obsText = "Observação confidencial posterior — ✦"
        service.addObservation(saved.id, obsText)

        val rawObservations = database.fioDao().loadObservations(saved.id)
        assertEquals(1, rawObservations.size)
        assertFalse(rawObservations.single().contentEnvelope.toString(Charsets.UTF_8).contains(obsText))

        val decrypted = service.loadObservations(saved.id)
        assertEquals(1, decrypted.size)
        assertEquals(obsText, decrypted.single().content)
    }

    @Test
    fun distinctEntriesUseUniqueRandomIvEvenWithIdenticalPlaintext() = runBlocking {
        val identicalContent = "Mesmíssimo texto guardado duas vezes"
        var counter = 0
        val repo = RoomFioRepository(
            database.fioDao(),
            AesGcmContentCipher(FixedProvider(KeyGenerator.getInstance("AES").apply { init(256) }.generateKey())),
            Clock.systemUTC(),
        )
        val serviceWithUniqueIds = FioService(
            repo,
            Clock.systemUTC(),
            IdGenerator { "entry-${++counter}" },
        )

        val entry1 = serviceWithUniqueIds.saveEntry(identicalContent)
        val entry2 = serviceWithUniqueIds.saveEntry(identicalContent)

        val row1 = database.fioDao().findEntry(entry1.id)!!
        val row2 = database.fioDao().findEntry(entry2.id)!!

        // Ciphertexts must differ due to unique 12-byte random IVs per record (Invariant I-12)
        assertFalse(row1.contentEnvelope.contentEquals(row2.contentEnvelope))
        assertEquals(identicalContent, repo.findEntry(entry1.id)?.content)
        assertEquals(identicalContent, repo.findEntry(entry2.id)?.content)
        assertEquals(2, serviceWithUniqueIds.observeActiveEntries().first().size)
    }

    @Test
    fun tamperedCiphertextEnvelopeInDatabaseFailsClosedOnRead(): Unit = runBlocking {
        val source = "Memória com dados íntegros — çã"
        val saved = service.saveEntry(source)
        val originalRow = database.fioDao().findEntry(saved.id)!!
        val tamperedEnvelope = originalRow.contentEnvelope.copyOf()
        // Corrupt the ciphertext / GCM authentication tag byte (Invariant I-14)
        tamperedEnvelope[tamperedEnvelope.lastIndex] = (tamperedEnvelope.last().toInt() xor 0x01).toByte()

        database.fioDao().updateEntry(originalRow.copy(contentEnvelope = tamperedEnvelope))

        assertThrows(CryptoFailure.AuthenticationFailed::class.java) {
            runBlocking { repository.findEntry(saved.id) }
        }
    }

    @Test
    fun crossKindSubstitutionInDatabaseFailsClosed(): Unit = runBlocking {
        // Seal content as an ENTRY
        val source = "Conteúdo de uma nota confidencial"
        val saved = service.saveEntry(source)
        val entryRow = database.fioDao().findEntry(saved.id)!!

        // In SQLite, copy the ENTRY envelope into the DRAFT table
        database.fioDao().upsertDraft(
            DraftEntity(
                id = "single",
                updatedAt = System.currentTimeMillis(),
                contentEnvelope = entryRow.contentEnvelope,
                contentFormat = "PLAIN_TEXT",
                schemaVersion = entryRow.schemaVersion,
            ),
        )

        // Loading the draft must fail authentication because AAD specifies DRAFT, but ciphertext was sealed as ENTRY (Invariant I-13)
        assertThrows(CryptoFailure.AuthenticationFailed::class.java) {
            runBlocking { service.loadDraft() }
        }
    }

    @Test
    fun schemaVersionTamperInDatabaseFailsClosed(): Unit = runBlocking {
        val source = "Memória com versão 1"
        val saved = service.saveEntry(source)
        val entryRow = database.fioDao().findEntry(saved.id)!!

        // Modify the schema_version column in the database to 2
        val modifiedVersionRow = entryRow.copy(schemaVersion = 2)
        database.fioDao().updateEntry(modifiedVersionRow)

        // Reading must fail-closed because AAD schemaVersion in envelope (1) != database row schemaVersion (2)
        assertThrows(CryptoFailure.AuthenticationFailed::class.java) {
            runBlocking { repository.findEntry(saved.id) }
        }
    }

    @Test
    fun tamperedObservationEnvelopeInDatabaseFailsClosed(): Unit = runBlocking {
        val saved = service.saveEntry("Memória base com observação")
        service.addObservation(saved.id, "Observação confidencial posterior")
        val obsList = database.fioDao().loadObservations(saved.id)
        assertEquals(1, obsList.size)

        val rawObs = obsList.single()
        val corruptedEnvelope = rawObs.contentEnvelope.copyOf()
        corruptedEnvelope[corruptedEnvelope.lastIndex] = (corruptedEnvelope.last().toInt() xor 0x55).toByte()

        // Replace observation row with corrupted envelope
        database.fioDao().deleteObservation(rawObs.id)
        database.fioDao().insertObservation(rawObs.copy(contentEnvelope = corruptedEnvelope))

        assertThrows(CryptoFailure.AuthenticationFailed::class.java) {
            runBlocking { repository.loadObservations(saved.id) }
        }
    }

    @Test
    fun corruptedEnvelopeHeaderInDatabaseFailsClosedWithInvalidEnvelope(): Unit = runBlocking {
        val saved = service.saveEntry("Memória com header corrompido")
        val entryRow = database.fioDao().findEntry(saved.id)!!

        val corruptedHeader = entryRow.contentEnvelope.copyOf()
        // Corrupt magic bytes from 'FIO1' to 'BAD1'
        corruptedHeader[0] = 'B'.code.toByte()
        corruptedHeader[1] = 'A'.code.toByte()
        corruptedHeader[2] = 'D'.code.toByte()

        database.fioDao().updateEntry(entryRow.copy(contentEnvelope = corruptedHeader))

        assertThrows(CryptoFailure.InvalidEnvelope::class.java) {
            runBlocking { repository.findEntry(saved.id) }
        }
    }

    @Test
    fun corruptedEnvelopeVersionInDatabaseFailsClosedWithUnsupportedVersion(): Unit = runBlocking {
        val saved = service.saveEntry("Memória com versão de envelope incompatível")
        val entryRow = database.fioDao().findEntry(saved.id)!!

        val corruptedVersion = entryRow.contentEnvelope.copyOf()
        // Byte 4 is the envelope version byte (expected: 1)
        corruptedVersion[4] = 99.toByte()

        database.fioDao().updateEntry(entryRow.copy(contentEnvelope = corruptedVersion))

        assertThrows(CryptoFailure.UnsupportedVersion::class.java) {
            runBlocking { repository.findEntry(saved.id) }
        }
    }

    private class FixedProvider(private val key: SecretKey) : ContentKeyProvider {
        override fun keyForEncryption(): SecretKey = key
        override fun keyForDecryption(): SecretKey = key
    }
}
