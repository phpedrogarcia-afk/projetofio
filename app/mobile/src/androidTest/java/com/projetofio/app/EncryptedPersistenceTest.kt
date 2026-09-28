package com.projetofio.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.projetofio.app.application.FioService
import com.projetofio.app.crypto.AesGcmContentCipher
import com.projetofio.app.crypto.ContentKeyProvider
import com.projetofio.app.domain.IdGenerator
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
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EncryptedPersistenceTest {
    private lateinit var database: FioDatabase
    private lateinit var service: FioService

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, FioDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val generator = KeyGenerator.getInstance("AES").apply { init(256) }
        val cipher = AesGcmContentCipher(FixedProvider(generator.generateKey()))
        val repository = RoomFioRepository(database.fioDao(), cipher, Clock.systemUTC())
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

    private class FixedProvider(private val key: SecretKey) : ContentKeyProvider {
        override fun keyForEncryption(): SecretKey = key
        override fun keyForDecryption(): SecretKey = key
    }
}
