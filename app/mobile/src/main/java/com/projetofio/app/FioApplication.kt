package com.projetofio.app

import android.app.Application
import androidx.room.Room
import com.projetofio.app.application.FioService
import com.projetofio.app.application.ReturnsService
import com.projetofio.app.crypto.AesGcmContentCipher
import com.projetofio.app.crypto.AndroidKeystoreKeyProvider
import com.projetofio.app.domain.IdGenerator
import com.projetofio.app.domain.RandomSource
import com.projetofio.app.domain.ReturnRepository
import com.projetofio.app.domain.TimeReturnsEngine
import com.projetofio.app.persistence.FioDatabase
import com.projetofio.app.persistence.DatabasePreflight
import com.projetofio.app.persistence.FioMigrations
import com.projetofio.app.persistence.RoomFioRepository
import com.projetofio.app.notifications.AndroidReturnScheduler
import java.time.Clock
import java.util.UUID
import kotlin.random.Random

class FioApplication : Application() {
    val graph: FioGraph by lazy(LazyThreadSafetyMode.SYNCHRONIZED) { FioGraph(this) }
}

class FioGraph(application: Application) {
    private val clock: Clock = Clock.systemDefaultZone()
    private val databaseName = "fio-v1.db"

    val database: FioDatabase = run {
        DatabasePreflight.verifyExistingDatabase(application, databaseName)
        Room.databaseBuilder(
            application,
            FioDatabase::class.java,
            databaseName,
        ).setJournalMode(androidx.room.RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
            .addMigrations(FioMigrations.M1_TO_M2)
            .build()
    }

    private val keyProvider = AndroidKeystoreKeyProvider {
        database.fioDao().encryptedRecordCount() > 0
    }

    private val repository = RoomFioRepository(
        dao = database.fioDao(),
        cipher = AesGcmContentCipher(keyProvider),
        clock = clock,
    )

    val returnsService = ReturnsService(
        repository = repository,
        returnRepository = repository as ReturnRepository,
        clock = clock,
        engine = TimeReturnsEngine(RandomSource { bound -> Random.Default.nextInt(bound) }),
        scheduler = AndroidReturnScheduler(application),
    )

    val service = FioService(
        repository = repository,
        clock = clock,
        ids = IdGenerator { UUID.randomUUID().toString() },
    )
}
