package com.example.model

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WalletDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertWallet(wallet: Wallet): Long

    @Query("SELECT * FROM wallets WHERE userId = :userId LIMIT 1")
    suspend fun getWalletByUserId(userId: Long): Wallet?

    @Query("SELECT * FROM wallets WHERE userId = :userId LIMIT 1")
    fun getWalletByUserIdFlow(userId: Long): Flow<Wallet?>

    @Query("UPDATE wallets SET balance = ROUND(balance + :amount, 2) WHERE userId = :userId")
    suspend fun creditBalance(userId: Long, amount: Double): Int

    @Query("UPDATE wallets SET balance = ROUND(balance - :amount, 2) WHERE userId = :userId AND balance >= :amount")
    suspend fun debitBalanceIfSufficient(userId: Long, amount: Double): Int
}
