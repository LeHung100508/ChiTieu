package hung.lct.chitieu.feature.settings.wallets

import app.cash.turbine.test
import hung.lct.chitieu.core.data.repository.DefaultWalletManager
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
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
        viewModel = WalletsViewModel(
            walletRepository = walletRepository,
            userDataRepository = userDataRepository,
            defaultWalletManager = DefaultWalletManager(walletRepository, userDataRepository),
        )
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
    fun `archiving default wallet moves default to another active wallet`() = runTest {
        val w1Id = addWallet("w1")
        val w2Id = addWallet("w2")
        userDataRepository.setDefaultWalletId(w1Id)

        viewModel.uiState.test {
            viewModel.onAction(WalletsAction.SetWalletArchived(w1Id, true))
            advanceUntilIdle()

            val state = currentReadyState()
            assertEquals(listOf(w2Id), state.activeWallets.map { it.wallet.id })
            assertEquals(listOf(w1Id), state.archivedWallets.map { it.wallet.id })
            assertEquals(w2Id, state.defaultWalletId)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `last active wallet cannot be archived`() = runTest {
        val w1Id = addWallet("w1")
        addWallet("w2", archived = true)
        userDataRepository.setDefaultWalletId(w1Id)

        viewModel.uiState.test {
            viewModel.onAction(WalletsAction.SetWalletArchived(w1Id, true))
            advanceUntilIdle()

            val state = currentReadyState()
            assertEquals(listOf(w1Id), state.activeWallets.map { it.wallet.id })
            assertEquals(w1Id, state.defaultWalletId)
            assertFalse(state.actionError)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `unarchiving restores default when none is set`() = runTest {
        addWallet("w1")
        val w2Id = addWallet("w2", archived = true)

        viewModel.uiState.test {
            viewModel.onAction(WalletsAction.SetWalletArchived(w2Id, false))
            advanceUntilIdle()

            val state = currentReadyState()
            assertTrue(state.archivedWallets.isEmpty())
            assertEquals(w2Id, state.defaultWalletId)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `alias already used by another wallet is rejected on add and on save`() = runTest {
        addWallet("VCB", aliases = listOf("thẻ"))

        viewModel.uiState.test {
            advanceUntilIdle()
            viewModel.onAction(WalletsAction.OpenCreate)
            viewModel.onAction(WalletsAction.UpdateName("Techcombank"))

            viewModel.onAction(WalletsAction.UpdateAliasDraft("Thẻ"))
            viewModel.onAction(WalletsAction.AddAlias)
            var editor = currentReadyState().editorState!!
            assertTrue(editor.aliasError)
            assertEquals("Thẻ", editor.aliasDraft)
            assertTrue(editor.aliases.isEmpty())

            // Trùng tên của ví khác cũng bị từ chối.
            viewModel.onAction(WalletsAction.UpdateAliasDraft("vcb"))
            assertFalse(currentReadyState().editorState!!.aliasError)
            viewModel.onAction(WalletsAction.AddAlias)
            assertTrue(currentReadyState().editorState!!.aliasError)

            viewModel.onAction(WalletsAction.UpdateAliasDraft("tcb"))
            viewModel.onAction(WalletsAction.AddAlias)
            assertEquals(listOf("tcb"), currentReadyState().editorState!!.aliases)

            // Bí danh đang gõ dở được gộp khi lưu, nên cũng phải bị kiểm tra.
            viewModel.onAction(WalletsAction.UpdateAliasDraft(" THẺ "))
            viewModel.onAction(WalletsAction.SaveWallet)
            advanceUntilIdle()

            val state = currentReadyState()
            editor = state.editorState!!
            assertTrue(editor.aliasError)
            assertFalse(editor.isSaving)
            assertEquals(1, state.activeWallets.size)
            cancelAndIgnoreRemainingEvents()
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
        val failingViewModel = WalletsViewModel(
            walletRepository = failingRepository,
            userDataRepository = userDataRepository,
            defaultWalletManager = DefaultWalletManager(failingRepository, userDataRepository),
        )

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

    private suspend fun addWallet(
        name: String,
        archived: Boolean = false,
        aliases: List<String> = emptyList(),
    ): Long = walletRepository.upsertWallet(
        Wallet(
            name = name,
            icon = DEFAULT_WALLET_ICON,
            color = DEFAULT_WALLET_COLOR,
            isArchived = archived,
            aliases = aliases,
        ),
    )

    private fun currentReadyState(): WalletsUiState.Ready = viewModel.uiState.value as WalletsUiState.Ready
}
