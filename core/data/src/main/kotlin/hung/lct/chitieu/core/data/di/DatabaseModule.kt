package hung.lct.chitieu.core.data.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import hung.lct.chitieu.core.database.ChiTieuDatabase
import hung.lct.chitieu.core.database.dao.BudgetDao
import hung.lct.chitieu.core.database.dao.CategoryDao
import hung.lct.chitieu.core.database.dao.KeywordRuleDao
import hung.lct.chitieu.core.database.dao.TransactionDao
import hung.lct.chitieu.core.database.dao.TransactionStatsDao
import hung.lct.chitieu.core.database.dao.WalletDao
import hung.lct.chitieu.core.database.seed.CategorySeeder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Provider
import javax.inject.Singleton

private const val DATABASE_NAME = "chitieu.db"

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun providesDatabase(
        @ApplicationContext context: Context,
        @ApplicationScope applicationScope: CoroutineScope,
        seederProvider: Provider<CategorySeeder>,
    ): ChiTieuDatabase = Room.databaseBuilder(
        context,
        ChiTieuDatabase::class.java,
        DATABASE_NAME,
    ).addCallback(
        object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                applicationScope.launch {
                    seederProvider.get().seedIfNeeded()
                }
            }
        },
    ).build()

    @Provides
    fun providesCategorySeeder(
        categoryDao: CategoryDao,
    ): CategorySeeder = CategorySeeder(categoryDao)

    @Provides
    fun providesWalletDao(database: ChiTieuDatabase): WalletDao = database.walletDao()

    @Provides
    fun providesCategoryDao(database: ChiTieuDatabase): CategoryDao = database.categoryDao()

    @Provides
    fun providesTransactionDao(database: ChiTieuDatabase): TransactionDao = database.transactionDao()

    @Provides
    fun providesTransactionStatsDao(database: ChiTieuDatabase): TransactionStatsDao = database.transactionStatsDao()

    @Provides
    fun providesBudgetDao(database: ChiTieuDatabase): BudgetDao = database.budgetDao()

    @Provides
    fun providesKeywordRuleDao(database: ChiTieuDatabase): KeywordRuleDao = database.keywordRuleDao()
}
