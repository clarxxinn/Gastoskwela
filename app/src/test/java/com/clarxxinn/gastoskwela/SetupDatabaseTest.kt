package com.clarxxinn.gastoskwela

import androidx.room.Room
import com.clarxxinn.gastoskwela.data.Allowance
import com.clarxxinn.gastoskwela.data.GastoskwelaDatabase
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class SetupDatabaseTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val first = Allowance(
        amountCentavos = 20000, source = "Allowance", date = "2026-12-01",
        notes = "Initial Daily allowance"
    )

    @Test
    fun concurrentRetriesAndDeletionDoNotRepeatSetup() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, GastoskwelaDatabase::class.java).build()
        try {
            val dao = db.allowanceDao()
            val results = List(5) { async { dao.completeSetup(first, "Daily") } }.awaitAll()
            assertEquals(List(5) { "Daily" }, results)
            val saved = dao.getAllAllowances().first().single()
            assertEquals("Daily", dao.completeSetup(first, "Monthly"))
            dao.deleteAllowance(saved)
            dao.completeSetup(first, "Weekly")
            assertTrue(dao.getAllAllowances().first().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun failedInsertRollsBackSetupMarker() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, GastoskwelaDatabase::class.java).build()
        try {
            val dao = db.allowanceDao()
            val duplicate = first.copy(id = 42)
            dao.insertAllowance(duplicate)
            assertTrue(runCatching { dao.completeSetup(duplicate, "Daily") }.isFailure)
            assertNull(dao.setupFrequency())
            assertEquals("Weekly", dao.completeSetup(first, "Weekly"))
            assertEquals(2, dao.getAllAllowances().first().size)
        } finally {
            db.close()
        }
    }

    @Test
    fun migrationRecoversInterruptedSetupWithoutChangingExistingRecords() = runBlocking {
        val name = "setup-migration.db"
        val old = Room.databaseBuilder(context, GastoskwelaDatabase::class.java, name).build()
        try {
            old.allowanceDao().insertAllowance(first)
            old.allowanceDao().insertAllowance(first.copy(notes = "Lunch"))
            // v4 has the same ledger tables and no setup marker.
            old.openHelper.writableDatabase.apply {
                execSQL("DROP TABLE allowance_setup")
                version = 4
            }
        } finally {
            old.close()
        }
        val upgraded = Room.databaseBuilder(context, GastoskwelaDatabase::class.java, name)
            .addMigrations(GastoskwelaDatabase.MIGRATION_4_5).build()
        try {
            val dao = upgraded.allowanceDao()
            assertEquals("Daily", dao.setupFrequency())
            assertEquals("Daily", dao.completeSetup(first, "Weekly"))
            assertEquals(listOf("Lunch", first.notes), dao.getAllAllowances().first().map { it.notes })
        } finally {
            upgraded.close()
            context.deleteDatabase(name)
        }
    }
}
