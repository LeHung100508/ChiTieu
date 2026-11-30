package hung.lct.chitieu.core.database.dao

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import hung.lct.chitieu.core.database.ChiTieuDatabase
import hung.lct.chitieu.core.database.model.TransactionEntity
import hung.lct.chitieu.core.database.model.WalletEntity
import hung.lct.chitieu.core.model.TransactionSource
import hung.lct.chitieu.core.model.TransactionType
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WalletDaoTest {

    private lateinit var db: ChiTieuDatabase
    private lateinit var walletDao: WalletDao
    private lateinit var transactionDao: TransactionDao

    @Before
    fun setup() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            ChiTieuDatabase::class.java,
        ).allowMainThreadQueries().build()
        walletDao = db.walletDao()
        transactionDao = db.transactionDao()
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun observeWalletsWithBalance_calculatesIncomeExpenseAndTransfer() = runTest {
        val walletA = walletDao.upsert(sampleWallet("Ví A", initialBalance = 1_000_000L))
        val walletB = walletDao.upsert(sampleWallet("Ví B", initialBalance = 0L))
        transactionDao.insertAll(
            listOf(
                sampleTx(TransactionType.INCOME, 500_000L, walletA),
                sampleTx(TransactionType.EXPENSE, 200_000L, walletA),
                sampleTx(TransactionType.TRANSFER, 300_000L, walletA, toWalletId = walletB),
            ),
        )

        walletDao.observeWalletsWithBalance().test {
            val balances = awaitItem().associate { it.wallet.id to it.currentBalance }
            assertEquals(1_000_000L, balances[walletA])
            assertEquals(300_000L, balances[walletB])
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun observeWalletsWithBalance_ignoresSoftDeletedTransactions() = runTest {
        val walletId = walletDao.upsert(sampleWallet("Ví chính", initialBalance = 1_000_000L))
        val txId = transactionDao.insert(sampleTx(TransactionType.EXPENSE, 200_000L, walletId))

        walletDao.observeWalletsWithBalance().test {
            assertEquals(800_000L, awaitItem().first().currentBalance)
            transactionDao.markDeleted(txId, now)
            assertEquals(1_000_000L, awaitItem().first().currentBalance)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun observeWalletsWithBalance_filtersArchivedWallets() = runTest {
        walletDao.upsert(sampleWallet("Ví 1"))
        val wallet2 = walletDao.upsert(sampleWallet("Ví 2"))
        walletDao.setArchived(wallet2, archived = true)

        walletDao.observeWalletsWithBalance(includeArchived = false).test {
            val activeWallets = awaitItem()
            assertEquals(1, activeWallets.size)
            assertEquals("Ví 1", activeWallets.first().wallet.name)
            cancelAndIgnoreRemainingEvents()
        }
        walletDao.observeWalletsWithBalance(includeArchived = true).test {
            assertEquals(2, awaitItem().size)
            cancelAndIgnoreRemainingEvents()
        }
    }

    private val now = Instant.parse("2026-11-26T10:00:00Z")

    private fun sampleWallet(name: String, initialBalance: Long = 0L) = WalletEntity(
        name = name,
        initialBalance = initialBalance,
        icon = "wallet",
        color = 0xFF1B6B4AL,
    )

    private fun sampleTx(
        type: TransactionType,
        amount: Long,
        walletId: Long,
        toWalletId: Long? = null,
    ) = TransactionEntity(
        type = type,
        amount = amount,
        occurredAt = now,
        walletId = walletId,
        toWalletId = toWalletId,
        source = TransactionSource.MANUAL,
        createdAt = now,
        updatedAt = now,
    )
}
