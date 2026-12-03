package com.example.model

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTransaction(transaction: Transaction): Long

    @Query("SELECT * FROM transactions WHERE fromId = :userId OR toId = :userId ORDER BY timestamp DESC, id DESC")
    fun getTransactionsForUserFlow(userId: Long): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE fromId = :userId OR toId = :userId ORDER BY timestamp DESC, id DESC")
    suspend fun getTransactionsForUserOnce(userId: Long): List<Transaction>
}
