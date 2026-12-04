package hung.lct.chitieu.core.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import hung.lct.chitieu.core.database.ChiTieuDatabase
import hung.lct.chitieu.core.database.dao.TransactionDao
import hung.lct.chitieu.core.database.model.TransactionEntity
import hung.lct.chitieu.core.model.Money
import hung.lct.chitieu.core.model.TransactionSource
import hung.lct.chitieu.core.model.TransactionType
import hung.lct.chitieu.core.model.Wallet
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

private const val INITIAL_BALANCE = 1_000_000L
private const val EXPENSE_AMOUNT = 200_000L
private const val EXPECTED_BALANCE = 800_000L

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class OfflineFirstWalletRepositoryTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var db: ChiTieuDatabase
    private lateinit var transactionDao: TransactionDao
    private lateinit var repository: OfflineFirstWalletRepository

    @Before
    fun setup() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            ChiTieuDatabase::class.java,
        ).allowMainThreadQueries().build()
        transactionDao = db.transactionDao()
        repository = OfflineFirstWalletRepository(
            walletDao = db.walletDao(),
            ioDispatcher = testDispatcher,
        )
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun observeWalletsWithBalance_computesBalance_andFiltersArchived() = runTest(testDispatcher) {
        val activeId = repository.upsertWallet(
            Wallet(
                name = "VCB",
                initialBalance = Money(INITIAL_BALANCE),
                icon = "bank",
                color = 1L,
            ),
        )
        val archivedId = repository.upsertWallet(
            Wallet(name = "Cũ", initialBalance = Money(EXPENSE_AMOUNT), icon = "old", color = 1L),
        )
        val now = Instant.parse("2026-11-15T10:00:00Z")
        transactionDao.insert(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amount = EXPENSE_AMOUNT,
                occurredAt = now,
                walletId = activeId,
                source = TransactionSource.MANUAL,
                createdAt = now,
                updatedAt = now,
            ),
        )

        repository.setWalletArchived(archivedId, true)

        repository.observeWalletsWithBalance().test {
            val activeWallets = awaitItem()
            assertEquals(1, activeWallets.size)
            assertEquals(activeId, activeWallets.first().wallet.id)
            assertEquals(Money(EXPECTED_BALANCE), activeWallets.first().balance)
            cancelAndIgnoreRemainingEvents()
        }

        assertEquals(2, repository.observeWalletsWithBalance(includeArchived = true).first().size)
        assertEquals("VCB", repository.observeWalletById(activeId).first()?.name)
    }

    @Test
    fun upsertWallet_whenUpdatingExisting_returnsWalletIdAndPersistsChanges() = runTest(testDispatcher) {
        val original = Wallet(
            name = "VCB",
            initialBalance = Money(INITIAL_BALANCE),
            icon = "bank",
            color = 1L,
        )
        val createdId = repository.upsertWallet(original)
        val updatedWallet = original.copy(id = createdId, name = "VCB mới")

        val returnedId = repository.upsertWallet(updatedWallet)
        val reloaded = repository.observeWalletById(createdId).first()

        assertEquals(createdId, returnedId)
        assertEquals("VCB mới", reloaded?.name)
    }
}
