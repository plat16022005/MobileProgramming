package com.group02.mobile.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.group02.mobile.data.model.vocabulary.UserVocabulary
import kotlinx.coroutines.flow.Flow

@Dao
interface UserVocabularyDao {
    @Query("SELECT * FROM user_vocabularies ORDER BY createdAt DESC")
    fun getAllVocabularies(): Flow<List<UserVocabulary>>

    @Query("SELECT * FROM user_vocabularies WHERE id IN (:ids)")
    fun getVocabulariesByIds(ids: List<String>): List<UserVocabulary>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertVocabulary(vocabulary: UserVocabulary): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertVocabularies(vocabularies: List<UserVocabulary>): List<Long>

    @Update
    fun updateVocabulary(vocabulary: UserVocabulary): Int

    @Query("DELETE FROM user_vocabularies WHERE id = :id")
    fun deleteVocabulary(id: String): Int
    
    @Query("DELETE FROM user_vocabularies")
    fun clearAll(): Int
}
