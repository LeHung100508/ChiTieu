package hung.lct.chitieu.core.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import hung.lct.chitieu.core.database.ChiTieuDatabase
import hung.lct.chitieu.core.model.ThemeMode
import hung.lct.chitieu.core.model.UserPreferences
import hung.lct.chitieu.core.model.Wallet
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DefaultWalletManagerTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var db: ChiTieuDatabase
    private lateinit var walletRepository: OfflineFirstWalletRepository
    private lateinit var userDataRepository: InMemoryUserDataRepository
    private lateinit var manager: DefaultWalletManager

    @Before
    fun setup() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            ChiTieuDatabase::class.java,
        ).allowMainThreadQueries().build()
        walletRepository = OfflineFirstWalletRepository(
            walletDao = db.walletDao(),
            ioDispatcher = testDispatcher,
        )
        userDataRepository = InMemoryUserDataRepository()
        manager = DefaultWalletManager(walletRepository, userDataRepository)
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun setDefaultWallet_acceptsActive_rejectsArchivedAndUnknown() = runTest(testDispatcher) {
        val activeId = walletRepository.upsertWallet(
            Wallet(name = "Tiền mặt", icon = "wallet", color = 1L),
        )
        val archivedId = walletRepository.upsertWallet(
            Wallet(name = "Ví cũ", icon = "wallet", color = 1L, isArchived = true),
        )

        assertTrue(manager.setDefaultWallet(activeId))
        assertEquals(activeId, userDataRepository.userPreferences.first().defaultWalletId)

        assertFalse(manager.setDefaultWallet(archivedId))
        assertFalse(manager.setDefaultWallet(UNKNOWN_WALLET_ID))
        assertEquals(activeId, userDataRepository.userPreferences.first().defaultWalletId)
    }

    @Test
    fun archiveWallet_transfersDefault_andRefusesLastActiveWallet() = runTest(testDispatcher) {
        val w1 = walletRepository.upsertWallet(Wallet(name = "Ví 1", icon = "wallet", color = 1L))
        val w2 = walletRepository.upsertWallet(Wallet(name = "Ví 2", icon = "wallet", color = 1L))
        manager.setDefaultWallet(w1)

        assertTrue(manager.archiveWallet(w1))
        assertEquals(w2, userDataRepository.userPreferences.first().defaultWalletId)

        assertFalse(manager.archiveWallet(w2))
        val activeIds = walletRepository.observeWalletsWithBalance(includeArchived = false)
            .first()
            .map { it.wallet.id }
        assertEquals(listOf(w2), activeIds)
    }

    @Test
    fun unarchiveAndEnsureDefault_restoreWhenDefaultMissing() = runTest(testDispatcher) {
        val w1 = walletRepository.upsertWallet(Wallet(name = "Ví 1", icon = "wallet", color = 1L))
        val w2 = walletRepository.upsertWallet(
            Wallet(name = "Ví 2", icon = "wallet", color = 1L, isArchived = true),
        )
        userDataRepository.setDefaultWalletId(w2)

        manager.ensureDefaultWallet()
        assertEquals(w1, userDataRepository.userPreferences.first().defaultWalletId)

        userDataRepository.setDefaultWalletId(null)
        manager.unarchiveWallet(w2)
        assertEquals(w2, userDataRepository.userPreferences.first().defaultWalletId)
    }

    @Test
    fun observeEffectiveDefaultWallet_fallsBackToFirstActive() = runTest(testDispatcher) {
        val w1 = walletRepository.upsertWallet(Wallet(name = "Ví 1", icon = "wallet", color = 1L))
        val w2 = walletRepository.upsertWallet(Wallet(name = "Ví 2", icon = "wallet", color = 1L))
        userDataRepository.setDefaultWalletId(UNKNOWN_WALLET_ID)

        manager.observeEffectiveDefaultWallet().test {
            assertEquals(w1, awaitItem()?.id)

            manager.setDefaultWallet(w2)
            assertEquals(w2, awaitItem()?.id)

            cancelAndIgnoreRemainingEvents()
        }
    }

    private class InMemoryUserDataRepository : UserDataRepository {
        private val prefs = MutableStateFlow(UserPreferences())
        override val userPreferences: Flow<UserPreferences> = prefs

        override suspend fun setDefaultWalletId(walletId: Long?) {
            prefs.update { it.copy(defaultWalletId = walletId) }
        }

        override suspend fun setMonthStartDay(day: Int) {
            prefs.update { it.copy(monthStartDay = day) }
        }

        override suspend fun setThemeMode(themeMode: ThemeMode) {
            prefs.update { it.copy(themeMode = themeMode) }
        }

        override suspend fun setUseDynamicColor(enabled: Boolean) {
            prefs.update { it.copy(useDynamicColor = enabled) }
        }

        override suspend fun setOnboardingCompleted(completed: Boolean) {
            prefs.update { it.copy(onboardingCompleted = completed) }
        }
    }

    private companion object {
        const val UNKNOWN_WALLET_ID = 999L
    }
}
