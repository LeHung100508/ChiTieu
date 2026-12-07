package hung.lct.chitieu.feature.settings.wallets

import app.cash.turbine.test
import hung.lct.chitieu.core.data.repository.WalletRepository
import hung.lct.chitieu.core.model.Money
import hung.lct.chitieu.core.model.Wallet
import hung.lct.chitieu.core.model.WalletWithBalance
import hung.lct.chitieu.core.testing.repository.FakeUserDataRepository
import hung.lct.chitieu.core.testing.repository.FakeWalletRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

private const val INITIAL_BALANCE = 1_200_000L

@OptIn(ExperimentalCoroutinesApi::class)
class WalletsViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var walletRepository: FakeWalletRepository
    private lateinit var userDataRepository: FakeUserDataRepository
    private lateinit var viewModel: WalletsViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        walletRepository = FakeWalletRepository()
        userDataRepository = FakeUserDataRepository()
        viewModel = WalletsViewModel(walletRepository, userDataRepository)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `create wallet validates empty name trims spaces merges draft alias and sets default`() = runTest {
        viewModel.uiState.test {
            val state = expectMostRecentItem()
            val readyState = state as? WalletsUiState.Ready ?: awaitItem() as WalletsUiState.Ready
            assertTrue(readyState.activeWallets.isEmpty())

            viewModel.onAction(WalletsAction.OpenCreate)
            assertTrue((awaitItem() as WalletsUiState.Ready).editorState != null)

            viewModel.onAction(WalletsAction.SaveWallet)
            assertTrue((awaitItem() as WalletsUiState.Ready).editorState?.nameError == true)

            viewModel.onAction(WalletsAction.UpdateName("  VCB  "))
            viewModel.onAction(WalletsAction.UpdateInitialBalance("1200000"))

            viewModel.onAction(WalletsAction.UpdateAliasDraft("vcb"))
            viewModel.onAction(WalletsAction.AddAlias)

            viewModel.onAction(WalletsAction.UpdateAliasDraft("thẻ"))
            viewModel.onAction(WalletsAction.SaveWallet)

            var finalState = awaitItem() as WalletsUiState.Ready
            while (finalState.editorState != null) {
                finalState = awaitItem() as WalletsUiState.Ready
            }

            assertEquals(1, finalState.activeWallets.size)

            val savedWallet = finalState.activeWallets.first().wallet
            assertEquals("VCB", savedWallet.name)
            assertEquals(Money(INITIAL_BALANCE), savedWallet.initialBalance)
            assertEquals(listOf("vcb", "thẻ"), savedWallet.aliases)
            assertEquals(savedWallet.id, finalState.defaultWalletId)
        }
    }

    @Test
    fun `edit wallet preserves id and archived flag and removes alias`() = runTest {
        val wallet = Wallet(
            name = "Ví cũ",
            icon = DEFAULT_WALLET_ICON,
            color = DEFAULT_WALLET_COLOR,
            isArchived = true,
            aliases = listOf("momo", "ví điện tử"),
        )
        walletRepository.upsertWallet(wallet)

        viewModel.uiState.test {
            val state = expectMostRecentItem()
            val readyState = state as? WalletsUiState.Ready ?: awaitItem() as WalletsUiState.Ready

            val savedWallet = readyState.archivedWallets.first().wallet
            viewModel.onAction(WalletsAction.OpenEdit(savedWallet))
            awaitItem() // OpenEdit state

            viewModel.onAction(WalletsAction.UpdateName("Ví siêu cũ"))
            viewModel.onAction(WalletsAction.RemoveAlias("ví điện tử"))
            viewModel.onAction(WalletsAction.SaveWallet)

            var finalState = awaitItem() as WalletsUiState.Ready
            while (finalState.editorState != null) {
                finalState = awaitItem() as WalletsUiState.Ready
            }

            assertEquals(1, finalState.archivedWallets.size)
            assertTrue(finalState.activeWallets.isEmpty())

            val updatedWallet = finalState.archivedWallets.first().wallet
            assertEquals(savedWallet.id, updatedWallet.id)
            assertTrue(updatedWallet.isArchived)
            assertEquals("Ví siêu cũ", updatedWallet.name)
            assertEquals(listOf("momo"), updatedWallet.aliases)
        }
    }

    @Test
    fun `addAlias ignores blank and case insensitive duplicates`() = runTest {
        viewModel.uiState.test {
            val state = expectMostRecentItem()
            if (state !is WalletsUiState.Ready) awaitItem()

            viewModel.onAction(WalletsAction.OpenCreate)
            awaitItem() // Wait for OpenCreate

            viewModel.onAction(WalletsAction.UpdateAliasDraft("   "))
            viewModel.onAction(WalletsAction.AddAlias)

            viewModel.onAction(WalletsAction.UpdateAliasDraft("VCB"))
            viewModel.onAction(WalletsAction.AddAlias)

            viewModel.onAction(WalletsAction.UpdateAliasDraft("vcb"))
            viewModel.onAction(WalletsAction.AddAlias)

            viewModel.onAction(WalletsAction.UpdateAliasDraft("Thẻ"))
            viewModel.onAction(WalletsAction.AddAlias)

            val editorState = (expectMostRecentItem() as WalletsUiState.Ready).editorState
            assertEquals(listOf("VCB", "Thẻ"), editorState?.aliases)
        }
    }

    @Test
    fun `setDefaultWallet updates default only for active wallets`() = runTest {
        walletRepository.upsertWallet(
            Wallet(name = "w1", icon = DEFAULT_WALLET_ICON, color = DEFAULT_WALLET_COLOR),
        )
        val w2Id = walletRepository.upsertWallet(
            Wallet(name = "w2", icon = DEFAULT_WALLET_ICON, color = DEFAULT_WALLET_COLOR),
        )
        val w3Id = walletRepository.upsertWallet(
            Wallet(name = "w3", icon = DEFAULT_WALLET_ICON, color = DEFAULT_WALLET_COLOR, isArchived = true),
        )

        viewModel.uiState.test {
            val state = expectMostRecentItem()
            val readyState = state as? WalletsUiState.Ready ?: awaitItem() as WalletsUiState.Ready
            assertEquals(null, readyState.defaultWalletId)

            viewModel.onAction(WalletsAction.SetDefaultWallet(w2Id))
            val stateAfterW2 = awaitItem() as WalletsUiState.Ready
            assertEquals(w2Id, stateAfterW2.defaultWalletId)

            viewModel.onAction(WalletsAction.SetDefaultWallet(w3Id))

            // Should not emit anything new because w3 is archived
            val currentState = viewModel.uiState.value as WalletsUiState.Ready
            assertEquals(w2Id, currentState.defaultWalletId)
        }
    }

    @Test
    fun `archiving default wallet reassigns default and unarchiving restores default when null`() = runTest {
        val w1Id = walletRepository.upsertWallet(
            Wallet(name = "w1", icon = DEFAULT_WALLET_ICON, color = DEFAULT_WALLET_COLOR),
        )
        val w2Id = walletRepository.upsertWallet(
            Wallet(name = "w2", icon = DEFAULT_WALLET_ICON, color = DEFAULT_WALLET_COLOR),
        )
        userDataRepository.setDefaultWalletId(w1Id)

        viewModel.uiState.test {
            val state = expectMostRecentItem()
            val readyState = state as? WalletsUiState.Ready ?: awaitItem() as WalletsUiState.Ready
            assertEquals(w1Id, readyState.defaultWalletId)

            viewModel.onAction(WalletsAction.SetWalletArchived(w1Id, true))
            var stateAfterArchivingW1 = awaitItem() as WalletsUiState.Ready
            while (stateAfterArchivingW1.defaultWalletId != w2Id) {
                stateAfterArchivingW1 = awaitItem() as WalletsUiState.Ready
            }
            assertEquals(w2Id, stateAfterArchivingW1.defaultWalletId)

            viewModel.onAction(WalletsAction.SetWalletArchived(w2Id, true))
            var stateAfterArchivingW2 = awaitItem() as WalletsUiState.Ready
            while (stateAfterArchivingW2.defaultWalletId != null) {
                stateAfterArchivingW2 = awaitItem() as WalletsUiState.Ready
            }
            assertNull(stateAfterArchivingW2.defaultWalletId)

            viewModel.onAction(WalletsAction.SetWalletArchived(w1Id, false))
            var stateAfterUnarchivingW1 = awaitItem() as WalletsUiState.Ready
            while (stateAfterUnarchivingW1.defaultWalletId != w1Id) {
                stateAfterUnarchivingW1 = awaitItem() as WalletsUiState.Ready
            }
            assertEquals(w1Id, stateAfterUnarchivingW1.defaultWalletId)
        }
    }

    @Test
    fun `saveWallet sets saveError when repository fails`() = runTest {
        val failingRepository = object : WalletRepository {
            override fun observeWalletsWithBalance(includeArchived: Boolean) = flowOf(
                emptyList<WalletWithBalance>(),
            )
            override fun observeWalletById(id: Long) = flowOf(null)
            override suspend fun upsertWallet(wallet: Wallet): Long = throw IOException("Simulated failure")
            override suspend fun setWalletArchived(
                id: Long,
                archived: Boolean,
            ): Unit = throw IOException("Simulated failure")
        }
        val failingViewModel = WalletsViewModel(failingRepository, userDataRepository)

        failingViewModel.uiState.test {
            val state = expectMostRecentItem()
            if (state !is WalletsUiState.Ready) awaitItem()

            failingViewModel.onAction(WalletsAction.OpenCreate)
            awaitItem() // OpenCreate state

            failingViewModel.onAction(WalletsAction.UpdateName("Tiền mặt"))
            failingViewModel.onAction(WalletsAction.SaveWallet)

            var errorState = awaitItem() as WalletsUiState.Ready
            while (errorState.editorState?.saveError != true) {
                errorState = awaitItem() as WalletsUiState.Ready
            }

            val editorState = errorState.editorState
            assertTrue(editorState.saveError)
            assertFalse(editorState.isSaving)
        }
    }
}
