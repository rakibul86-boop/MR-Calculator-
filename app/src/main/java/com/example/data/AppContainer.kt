package com.example.data

import android.content.Context
import com.example.data.currency.CurrencyRepository
import com.example.data.db.AppDatabase
import com.example.data.db.CalculationHistoryDao
import com.example.data.db.CalculationHistoryEntity
import com.example.data.prefs.PreferencesRepository
import com.example.data.remote.RemoteConfigRepository
import com.example.security.VaultFileRepository
import kotlinx.coroutines.flow.Flow

class HistoryRepository(private val dao: CalculationHistoryDao) {
    val allHistory: Flow<List<CalculationHistoryEntity>> = dao.getAllHistory()
    val favorites: Flow<List<CalculationHistoryEntity>> = dao.getFavorites()

    fun search(query: String): Flow<List<CalculationHistoryEntity>> = dao.searchHistory(query)

    suspend fun save(expression: String, result: String, mode: String) {
        if (expression.isBlank() || result.isBlank()) return
        dao.insert(
            CalculationHistoryEntity(
                expression = expression,
                result = result,
                mode = mode
            )
        )
    }

    suspend fun setFavorite(id: Long, favorite: Boolean) = dao.setFavorite(id, favorite)
    suspend fun deleteById(id: Long) = dao.deleteById(id)
    suspend fun clearAll() = dao.clearAll()
}

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: AppDatabase = AppDatabase.getInstance(appContext)
    val preferencesRepository = PreferencesRepository(appContext)
    val historyRepository = HistoryRepository(database.historyDao())
    val currencyRepository = CurrencyRepository(database.currencyRateDao(), preferencesRepository)
    val vaultFileRepository = VaultFileRepository(appContext, database.vaultFileDao())
    val adminAuditLogDao = database.adminAuditLogDao()
    val remoteConfigRepository = RemoteConfigRepository(appContext, preferencesRepository)
}
