package hung.lct.chitieu.core.data.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import hung.lct.chitieu.core.data.repository.BudgetRepository
import hung.lct.chitieu.core.data.repository.CategoryRepository
import hung.lct.chitieu.core.data.repository.KeywordRuleRepository
import hung.lct.chitieu.core.data.repository.OfflineFirstBudgetRepository
import hung.lct.chitieu.core.data.repository.OfflineFirstCategoryRepository
import hung.lct.chitieu.core.data.repository.OfflineFirstKeywordRuleRepository
import hung.lct.chitieu.core.data.repository.OfflineFirstTransactionRepository
import hung.lct.chitieu.core.data.repository.OfflineFirstTransactionStatsRepository
import hung.lct.chitieu.core.data.repository.OfflineFirstUserDataRepository
import hung.lct.chitieu.core.data.repository.OfflineFirstWalletRepository
import hung.lct.chitieu.core.data.repository.TransactionRepository
import hung.lct.chitieu.core.data.repository.TransactionStatsRepository
import hung.lct.chitieu.core.data.repository.UserDataRepository
import hung.lct.chitieu.core.data.repository.WalletRepository

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {

    @Binds
    abstract fun bindWalletRepository(impl: OfflineFirstWalletRepository): WalletRepository

    @Binds
    abstract fun bindCategoryRepository(impl: OfflineFirstCategoryRepository): CategoryRepository

    @Binds
    abstract fun bindTransactionRepository(impl: OfflineFirstTransactionRepository): TransactionRepository

    @Binds
    abstract fun bindTransactionStatsRepository(
        impl: OfflineFirstTransactionStatsRepository,
    ): TransactionStatsRepository

    @Binds
    abstract fun bindKeywordRuleRepository(impl: OfflineFirstKeywordRuleRepository): KeywordRuleRepository

    @Binds
    abstract fun bindBudgetRepository(impl: OfflineFirstBudgetRepository): BudgetRepository

    @Binds
    abstract fun bindUserDataRepository(impl: OfflineFirstUserDataRepository): UserDataRepository
}
