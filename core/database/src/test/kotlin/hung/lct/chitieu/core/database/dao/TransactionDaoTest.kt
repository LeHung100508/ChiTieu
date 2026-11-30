package hung.lct.chitieu.core.database.dao

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import hung.lct.chitieu.core.database.ChiTieuDatabase
import hung.lct.chitieu.core.database.model.TransactionEntity
import hung.lct.chitieu.core.database.model.TransactionUpdate
import hung.lct.chitieu.core.database.model.WalletEntity
import hung.lct.chitieu.core.model.TransactionSource
import hung.lct.chitieu.core.model.TransactionType
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TransactionDaoTest {

    private lateinit var db: ChiTieuDatabase
    private lateinit var walletDao: WalletDao
    private lateinit var transactionDao: TransactionDao
    private var walletId: Long = 0L

    @Before
    fun setup() = runTest {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            ChiTieuDatabase::class.java,
        ).allowMainThreadQueries().build()
        walletDao = db.walletDao()
        transactionDao = db.transactionDao()
        walletId = walletDao.upsert(
            WalletEntity(name = "Ví chính", initialBalance = 0L, icon = "w", color = 1L),
        )
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun observeByDateRange_usesHalfOpenInterval() = runTest {
        val start = Instant.parse("2026-11-01T00:00:00Z")
        val middle = Instant.parse("2026-11-15T12:00:00Z")
        val end = Instant.parse("2026-12-01T00:00:00Z")
        val idStart = transactionDao.insert(sampleTx(occurredAt = start, amount = 10_000L))
        val idMiddle = transactionDao.insert(sampleTx(occurredAt = middle, amount = 20_000L))
        transactionDao.insert(sampleTx(occurredAt = end, amount = 30_000L))

        transactionDao.observeByDateRange(start, end).test {
            val items = awaitItem()
            assertEquals(listOf(idMiddle, idStart), items.map { it.id })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun softDelete_restore_and_purge_lifecycle() = runTest {
        val t1 = Instant.parse("2026-11-26T10:00:00Z")
        val cutoff = Instant.parse("2026-11-26T10:00:05Z")
        val t2 = Instant.parse("2026-11-26T10:00:10Z")
        val id1 = transactionDao.insert(sampleTx(occurredAt = t1))
        val id2 = transactionDao.insert(sampleTx(occurredAt = t2))
        val id3 = transactionDao.insert(sampleTx(occurredAt = cutoff))

        transactionDao.markDeleted(id1, t1)
        transactionDao.observeById(id1).test {
            assertNull(awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        transactionDao.restore(id1)
        transactionDao.observeById(id1).test {
            assertNotNull(awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        transactionDao.markDeleted(id1, t1)
        transactionDao.markDeleted(id2, t2)
        transactionDao.purgeDeletedBefore(cutoff)

        transactionDao.restore(id1)
        transactionDao.restore(id2)
        transactionDao.observeRecent(limit = 10).test {
            val ids = awaitItem().map { it.id }.toSet()
            assertEquals(setOf(id2, id3), ids)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun update_doesNotResurrectSoftDeletedTransaction() = runTest {
        val now = Instant.parse("2026-11-26T10:00:00Z")
        val id = transactionDao.insert(sampleTx(occurredAt = now, amount = 50_000L))
        transactionDao.markDeleted(id, now)

        transactionDao.update(
            TransactionUpdate(
                id = id,
                type = TransactionType.EXPENSE,
                amount = 99_000L,
                occurredAt = now,
                note = "Đã sửa",
                categoryId = null,
                walletId = walletId,
                toWalletId = null,
                updatedAt = now,
            ),
        )

        transactionDao.observeById(id).test {
            assertNull(awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
        transactionDao.restore(id)
        transactionDao.observeById(id).test {
            val item = awaitItem()
            assertEquals(99_000L, item?.amount)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun fts4_syncsAutomaticallyWithTriggers() = runTest {
        val now = Instant.parse("2026-11-26T10:00:00Z")
        transactionDao.insert(sampleTx(occurredAt = now, note = "Ăn phở bò"))
        val sql = "SELECT t.id FROM transactions t " +
            "JOIN transactions_fts fts ON t.id = fts.docid " +
            "WHERE transactions_fts MATCH 'phở'"
        db.openHelper.writableDatabase.query(sql).use { cursor ->
            assertEquals(1, cursor.count)
        }
    }

    private fun sampleTx(
        occurredAt: Instant,
        amount: Long = 50_000L,
        note: String? = null,
    ) = TransactionEntity(
        type = TransactionType.EXPENSE,
        amount = amount,
        occurredAt = occurredAt,
        note = note,
        walletId = walletId,
        source = TransactionSource.MANUAL,
        createdAt = occurredAt,
        updatedAt = occurredAt,
    )
}
