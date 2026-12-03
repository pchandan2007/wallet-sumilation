package com.example.repository

import androidx.room.withTransaction
import com.example.model.AppDatabase
import com.example.model.Transaction
import com.example.model.User
import com.example.model.Wallet
import com.example.util.Formatters
import com.example.util.SecurityUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

sealed interface AuthResult {
    data class Success(val user: User) : AuthResult
    data class Error(val message: String, val isWrongPin: Boolean = false) : AuthResult
}

sealed interface WalletOperationResult {
    data class Success(
        val newBalance: Double,
        val amount: Double,
        val message: String
    ) : WalletOperationResult

    data class Error(val message: String) : WalletOperationResult
}

class WalletRepository(private val db: AppDatabase) {

    private val userDao = db.userDao()
    private val walletDao = db.walletDao()
    private val transactionDao = db.transactionDao()

    fun observeUser(userId: Long): Flow<User?> = userDao.getUserByIdFlow(userId)

    fun observeOtherUsers(userId: Long): Flow<List<User>> = userDao.getOtherUsersFlow(userId)

    fun observeWallet(userId: Long): Flow<Wallet?> = walletDao.getWalletByUserIdFlow(userId)

    fun observeTransactions(userId: Long): Flow<List<Transaction>> =
        transactionDao.getTransactionsForUserFlow(userId)

    suspend fun getAllUsersOnce(): List<User> = withContext(Dispatchers.IO) {
        userDao.getAllUsersOnce()
    }

    suspend fun getUserById(userId: Long): User? = withContext(Dispatchers.IO) {
        userDao.getUserById(userId)
    }

    suspend fun getWalletByUserId(userId: Long): Wallet? = withContext(Dispatchers.IO) {
        walletDao.getWalletByUserId(userId)
    }

    suspend fun seedSandboxContactsIfNeeded() = withContext(Dispatchers.IO) {
        if (userDao.getUserCount() > 0) return@withContext
        db.withTransaction {
            if (userDao.getUserCount() > 0) return@withTransaction
            val sandboxContacts = listOf(
                Triple("Aarav Mehta", "9876543210", 2500.0),
                Triple("Priya Sharma", "9123456789", 4200.0),
                Triple("Rohan Verma", "9988776655", 1800.0)
            )
            sandboxContacts.forEachIndexed { index, (name, phone, startingBalance) ->
                val demoPin = "${index + 1}${index + 1}${index + 1}${index + 1}"
                val userId = userDao.insertUser(
                    User(
                        name = name,
                        phone = phone,
                        pinHash = SecurityUtils.hashPin(demoPin)
                    )
                )
                walletDao.insertWallet(Wallet(userId = userId, balance = startingBalance))
                transactionDao.insertTransaction(
                    Transaction(
                        fromId = Transaction.SYSTEM_TOP_UP_SENDER_ID,
                        toId = userId,
                        amount = startingBalance,
                        type = Transaction.TYPE_TOP_UP,
                        timestamp = System.currentTimeMillis() - (index + 1) * 3_600_000L,
                        note = "Sandbox Opening Balance"
                    )
                )
            }
        }
    }

    suspend fun registerUser(name: String, phoneRaw: String, pin: String): AuthResult =
        withContext(Dispatchers.IO) {
            val cleanName = name.trim()
            val cleanPhone = SecurityUtils.normalizePhone(phoneRaw)

            if (cleanName.length < 2) {
                return@withContext AuthResult.Error("Please enter your full name (at least 2 characters).")
            }
            if (!SecurityUtils.isValidPhone(cleanPhone)) {
                return@withContext AuthResult.Error("Enter a valid 10 to 13 digit phone number.")
            }
            if (!SecurityUtils.isValidPin(pin)) {
                return@withContext AuthResult.Error("PIN must be 4 to 6 numeric digits.")
            }

            db.withTransaction {
                val existing = userDao.getUserByPhone(cleanPhone)
                if (existing != null) {
                    return@withTransaction AuthResult.Error("An account with this phone number already exists.")
                }
                val newUser = User(
                    name = cleanName,
                    phone = cleanPhone,
                    pinHash = SecurityUtils.hashPin(pin)
                )
                val userId = userDao.insertUser(newUser)
                walletDao.insertWallet(Wallet(userId = userId, balance = 0.0))
                AuthResult.Success(newUser.copy(id = userId))
            }
        }

    suspend fun loginWithPin(phoneRaw: String, pin: String): AuthResult =
        withContext(Dispatchers.IO) {
            val cleanPhone = SecurityUtils.normalizePhone(phoneRaw)
            if (!SecurityUtils.isValidPhone(cleanPhone)) {
                return@withContext AuthResult.Error("Enter a valid phone number.")
            }
            if (!SecurityUtils.isValidPin(pin)) {
                return@withContext AuthResult.Error("Enter your 4 to 6 digit PIN.")
            }
            val user = userDao.getUserByPhone(cleanPhone)
                ?: return@withContext AuthResult.Error("No wallet found for this phone number.")

            if (!SecurityUtils.verifyPin(pin, user.pinHash)) {
                return@withContext AuthResult.Error("Incorrect PIN. Please try again.", isWrongPin = true)
            }
            AuthResult.Success(user)
        }

    suspend fun verifyUserPin(userId: Long, pin: String): Boolean =
        withContext(Dispatchers.IO) {
            val user = userDao.getUserById(userId) ?: return@withContext false
            SecurityUtils.verifyPin(pin, user.pinHash)
        }

    suspend fun addMoney(
        userId: Long,
        amount: Double,
        note: String = "Simulated Top-Up"
    ): WalletOperationResult = withContext(Dispatchers.IO) {
        if (amount.isNaN() || amount.isInfinite() || amount <= 0.0) {
            return@withContext WalletOperationResult.Error("Amount must be greater than zero.")
        }
        val roundedAmount = Formatters.roundCurrency(amount)
        if (roundedAmount <= 0.0) {
            return@withContext WalletOperationResult.Error("Amount must be at least ₹0.01.")
        }
        if (roundedAmount > 1_000_000.0) {
            return@withContext WalletOperationResult.Error("Single simulated top-up limit is ₹10,00,000.")
        }

        db.withTransaction {
            val wallet = walletDao.getWalletByUserId(userId)
                ?: return@withTransaction WalletOperationResult.Error("Wallet not found.")

            walletDao.creditBalance(userId, roundedAmount)
            val cleanNote = note.trim().ifBlank { "Simulated Top-Up" }
            transactionDao.insertTransaction(
                Transaction(
                    fromId = Transaction.SYSTEM_TOP_UP_SENDER_ID,
                    toId = userId,
                    amount = roundedAmount,
                    type = Transaction.TYPE_TOP_UP,
                    timestamp = System.currentTimeMillis(),
                    note = cleanNote
                )
            )
            val updatedWallet = walletDao.getWalletByUserId(userId) ?: wallet
            WalletOperationResult.Success(
                newBalance = updatedWallet.balance,
                amount = roundedAmount,
                message = "${Formatters.formatCurrency(roundedAmount)} added to your wallet."
            )
        }
    }

    suspend fun sendMoney(
        fromUserId: Long,
        toPhoneRaw: String,
        amount: Double,
        note: String = ""
    ): WalletOperationResult = withContext(Dispatchers.IO) {
        if (amount.isNaN() || amount.isInfinite() || amount <= 0.0) {
            return@withContext WalletOperationResult.Error("Transfer amount must be greater than zero.")
        }
        val roundedAmount = Formatters.roundCurrency(amount)
        if (roundedAmount <= 0.0) {
            return@withContext WalletOperationResult.Error("Transfer amount must be at least ₹0.01.")
        }
        val cleanPhone = SecurityUtils.normalizePhone(toPhoneRaw)
        if (!SecurityUtils.isValidPhone(cleanPhone)) {
            return@withContext WalletOperationResult.Error("Enter a valid recipient phone number.")
        }

        db.withTransaction {
            val sender = userDao.getUserById(fromUserId)
                ?: return@withTransaction WalletOperationResult.Error("Sender account not found.")
            val receiver = userDao.getUserByPhone(cleanPhone)
                ?: return@withTransaction WalletOperationResult.Error("Recipient phone number is not registered.")

            if (receiver.id == sender.id) {
                return@withTransaction WalletOperationResult.Error("Self-transfer is not allowed.")
            }

            val receiverWallet = walletDao.getWalletByUserId(receiver.id)
                ?: return@withTransaction WalletOperationResult.Error("Recipient wallet is unavailable.")

            val debitedRows = walletDao.debitBalanceIfSufficient(sender.id, roundedAmount)
            if (debitedRows == 0) {
                return@withTransaction WalletOperationResult.Error("Insufficient balance for this transfer.")
            }

            walletDao.creditBalance(receiverWallet.userId, roundedAmount)

            val cleanNote = note.trim().ifBlank { "Transfer to ${receiver.name}" }
            transactionDao.insertTransaction(
                Transaction(
                    fromId = sender.id,
                    toId = receiver.id,
                    amount = roundedAmount,
                    type = Transaction.TYPE_TRANSFER,
                    timestamp = System.currentTimeMillis(),
                    note = cleanNote
                )
            )

            val updatedSenderWallet = walletDao.getWalletByUserId(sender.id)
            WalletOperationResult.Success(
                newBalance = updatedSenderWallet?.balance ?: 0.0,
                amount = roundedAmount,
                message = "Sent ${Formatters.formatCurrency(roundedAmount)} to ${receiver.name}."
            )
        }
    }
}
