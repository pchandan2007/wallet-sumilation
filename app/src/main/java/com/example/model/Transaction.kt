package com.example.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val fromId: Long,
    val toId: Long,
    val amount: Double,
    val type: String,
    val timestamp: Long = System.currentTimeMillis(),
    val note: String = ""
) {
    companion object {
        const val TYPE_TOP_UP = "TOP_UP"
        const val TYPE_TRANSFER = "TRANSFER"
        const val SYSTEM_TOP_UP_SENDER_ID = 0L
    }
}
