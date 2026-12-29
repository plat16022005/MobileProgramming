package com.group02.mobile.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.group02.mobile.data.local.dao.UserVocabularyDao
import com.group02.mobile.data.model.vocabulary.UserVocabulary
import com.group02.mobile.data.remote.NihonlishBackendClient
import com.group02.mobile.utils.CsvParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class UserVocabularyRepository(
    private val dao: UserVocabularyDao,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {

    private val currentUserId: String?
        get() = auth.currentUser?.uid

    fun getAllVocabularies(): Flow<List<UserVocabulary>> {
        return dao.getAllVocabularies()
    }

    suspend fun getVocabulariesByIds(ids: List<String>): List<UserVocabulary> = withContext(Dispatchers.IO) {
        dao.getVocabulariesByIds(ids)
    }

    suspend fun addVocabulary(item: UserVocabulary): Result<Unit> {
        return try {
            withContext(Dispatchers.IO) {
                dao.insertVocabulary(item)
            }
            if (currentUserId != null) {
                NihonlishBackendClient.upsertCustomVocabulary(item)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateVocabulary(item: UserVocabulary): Result<Unit> {
        return try {
            val updatedItem = item.copy(updatedAt = System.currentTimeMillis())
            withContext(Dispatchers.IO) {
                dao.updateVocabulary(updatedItem)
            }
            if (currentUserId != null) {
                NihonlishBackendClient.upsertCustomVocabulary(updatedItem)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteVocabulary(id: String): Result<Unit> {
        return try {
            withContext(Dispatchers.IO) {
                dao.deleteVocabulary(id)
            }
            if (currentUserId != null) {
                NihonlishBackendClient.deleteCustomVocabulary(id)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun importFromCsv(csvContent: String): Result<Int> {
        return try {
            val vocabularies = CsvParser.parse(csvContent)
            if (vocabularies.isEmpty()) {
                return Result.success(0)
            }
            withContext(Dispatchers.IO) {
                dao.insertVocabularies(vocabularies)
            }
            if (currentUserId != null) {
                NihonlishBackendClient.batchUpsertCustomVocabularies(vocabularies)
            }
            Result.success(vocabularies.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun clearLocalData() {
        withContext(Dispatchers.IO) {
            dao.clearAll()
        }
    }

    /**
     * Replace local cache with the current user's cloud vocabulary loaded via NihonlishBackend.
     */
    suspend fun syncFromFirestore() {
        if (currentUserId == null) return
        try {
            val vocabularies = NihonlishBackendClient.getCustomVocabularies()
            withContext(Dispatchers.IO) {
                dao.clearAll()
                if (vocabularies.isNotEmpty()) {
                    dao.insertVocabularies(vocabularies)
                }
            }
        } catch (_: Exception) {
            // Keep existing local cache on transient error
        }
    }
}
