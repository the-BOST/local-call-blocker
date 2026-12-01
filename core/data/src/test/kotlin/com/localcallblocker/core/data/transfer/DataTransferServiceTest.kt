package com.localcallblocker.core.data.transfer

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.localcallblocker.core.data.db.BlockerDatabase
import com.localcallblocker.core.data.db.toModel
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DataTransferServiceTest {

    private lateinit var db: BlockerDatabase
    private lateinit var service: DataTransferService

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            BlockerDatabase::class.java,
        ).allowMainThreadQueries().build()
        service = DataTransferService(db)
    }

    @After
    fun tearDown() = db.close()

    private fun ruleDto(label: String, pattern: String, priority: Int = 100) = RuleDto(
        label = label, matchType = "PREFIX", pattern = pattern, action = "REJECT",
        channel = "CALL", priority = priority, enabled = true,
    )

    private suspend fun seed(vararg rules: RuleDto) {
        service.apply(ExportDocument(exportedAt = "x", rules = rules.toList()), ImportStrategy.MERGE)
    }

    @Test
    fun `export then import round-trips through the database`() = runTest {
        seed(ruleDto("A", "+33162"), ruleDto("B", "+33270", priority = 101))
        val exported = service.exportAll()
        assertEquals(2, exported.rules.size)

        // Wipe and re-import.
        db.ruleDao().clear()
        service.apply(exported, ImportStrategy.REPLACE)
        assertEquals(2, db.ruleDao().count())
    }

    @Test
    fun `preview reports conflicts against existing rules`() = runTest {
        seed(ruleDto("A", "+33162"))
        val incoming = ExportDocument(
            exportedAt = "x",
            rules = listOf(ruleDto("A-dup", "+33162"), ruleDto("New", "+33270")),
        )
        val preview = service.preview(incoming)
        assertEquals(1, preview.rulesInConflict) // same key +33162
        assertEquals(1, preview.rulesToAdd)
    }

    @Test
    fun `SKIP_CONFLICTS keeps existing and adds only new`() = runTest {
        seed(ruleDto("Original", "+33162"))
        val incoming = ExportDocument(
            exportedAt = "x",
            rules = listOf(ruleDto("Dup", "+33162"), ruleDto("New", "+33270")),
        )
        service.apply(incoming, ImportStrategy.SKIP_CONFLICTS)
        val all = db.ruleDao().getAll().map { it.toModel() }
        assertEquals(2, all.size)
        // The conflicting +33162 keeps its original label.
        assertEquals("Original", all.first { it.pattern == "+33162" }.label)
    }

    @Test
    fun `MERGE overwrites conflicting rule`() = runTest {
        seed(ruleDto("Original", "+33162"))
        service.apply(
            ExportDocument(exportedAt = "x", rules = listOf(ruleDto("Updated", "+33162"))),
            ImportStrategy.MERGE,
        )
        val all = db.ruleDao().getAll().map { it.toModel() }
        assertEquals(1, all.size)
        assertEquals("Updated", all.first().label)
    }

    @Test
    fun `REPLACE wipes previous rules`() = runTest {
        seed(ruleDto("Old1", "+33162"), ruleDto("Old2", "+33270"))
        service.apply(
            ExportDocument(exportedAt = "x", rules = listOf(ruleDto("Fresh", "+33377"))),
            ImportStrategy.REPLACE,
        )
        val all = db.ruleDao().getAll().map { it.toModel() }
        assertEquals(1, all.size)
        assertEquals("Fresh", all.first().label)
    }
}
