package hung.lct.chitieu.core.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import hung.lct.chitieu.core.database.ChiTieuDatabase
import hung.lct.chitieu.core.database.dao.WalletDao
import hung.lct.chitieu.core.database.model.WalletEntity
import hung.lct.chitieu.core.model.Money
import hung.lct.chitieu.core.model.Transaction
import hung.lct.chitieu.core.model.TransactionSource
import hung.lct.chitieu.core.model.TransactionType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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

private const val INITIAL_AMOUNT = 45_000L
private const val UPDATED_AMOUNT = 60_000L

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class OfflineFirstTransactionRepositoryTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var db: ChiTieuDatabase
    private lateinit var walletDao: WalletDao
    private lateinit var repository: OfflineFirstTransactionRepository
    private var walletId = 0L

    @Before
    fun setup() = runTest(testDispatcher) {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            ChiTieuDatabase::class.java,
        ).allowMainThreadQueries().build()
        walletDao = db.walletDao()
        repository = OfflineFirstTransactionRepository(
            transactionDao = db.transactionDao(),
            ioDispatcher = testDispatcher,
        )
        walletId = walletDao.upsert(
            WalletEntity(name = "Tiền mặt", initialBalance = 0L, icon = "w", color = 1L),
        )
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun update_preservesCreatedAt_andSoftDeleteRestoreWorks() = runTest(testDispatcher) {
        val createdAt = Instant.parse("2026-11-10T08:00:00Z")
        val updatedAt = Instant.parse("2026-11-11T09:00:00Z")
        val id = repository.insert(
            Transaction(
                type = TransactionType.EXPENSE,
                amount = Money(INITIAL_AMOUNT),
                occurredAt = createdAt,
                note = "Phở",
                walletId = walletId,
                source = TransactionSource.TEXT,
                createdAt = createdAt,
            ),
        )

        val inserted = requireNotNull(repository.observeById(id).first())
        repository.update(
            inserted.copy(
                amount = Money(UPDATED_AMOUNT),
                note = "Phở đặc biệt",
                updatedAt = updatedAt,
            ),
        )

        val afterUpdate = requireNotNull(repository.observeById(id).first())
        assertEquals(Money(UPDATED_AMOUNT), afterUpdate.amount)
        assertEquals("Phở đặc biệt", afterUpdate.note)
        assertEquals(createdAt, afterUpdate.createdAt)
        assertEquals(updatedAt, afterUpdate.updatedAt)

        repository.markDeleted(id, updatedAt)
        assertNull(repository.observeById(id).first())

        repository.restore(id)
        assertNotNull(repository.observeById(id).first())

        repository.markDeleted(id, updatedAt)
        repository.purgeDeletedBefore(updatedAt)
        repository.restore(id)
        assertNull(repository.observeById(id).first())
    }
}
