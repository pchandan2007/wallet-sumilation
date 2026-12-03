package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.model.AppDatabase
import com.example.model.Transaction
import com.example.repository.AuthResult
import com.example.repository.WalletOperationResult
import com.example.repository.WalletRepository
import com.example.util.SecurityUtils
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WalletRepositoryTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: WalletRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = WalletRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `pin hashing generates unique salts and verifies accurately`() {
        val hash1 = SecurityUtils.hashPin("1234")
        val hash2 = SecurityUtils.hashPin("1234")
        assertTrue(hash1 != hash2)
        assertTrue(SecurityUtils.verifyPin("1234", hash1))
        assertTrue(SecurityUtils.verifyPin("1234", hash2))
        assertFalse(SecurityUtils.verifyPin("9999", hash1))
    }

    @Test
    fun `register and login succeed with valid PIN and fail with wrong PIN`() = runTest {
        val reg = repository.registerUser("Alice", "9000000001", "2580")
        assertTrue(reg is AuthResult.Success)

        val okLogin = repository.loginWithPin("9000000001", "2580")
        assertTrue(okLogin is AuthResult.Success)

        val badLogin = repository.loginWithPin("9000000001", "1111")
        assertTrue(badLogin is AuthResult.Error && badLogin.isWrongPin)
    }

    @Test
    fun `addMoney positive amount updates balance and logs TOP_UP transaction`() = runTest {
        val user = (repository.registerUser("Alice", "9000000001", "1234") as AuthResult.Success).user

        val result = repository.addMoney(user.id, 1500.50, "Salary bonus")
        assertTrue(result is WalletOperationResult.Success)
        assertEquals(1500.50, (result as WalletOperationResult.Success).newBalance, 0.001)

        val wallet = repository.getWalletByUserId(user.id)!!
        assertEquals(1500.50, wallet.balance, 0.001)

        val txs = repository.observeTransactions(user.id).first()
        assertEquals(1, txs.size)
        assertEquals(Transaction.TYPE_TOP_UP, txs[0].type)
        assertEquals(1500.50, txs[0].amount, 0.001)
    }

    @Test
    fun `addMoney negative or zero amount fails without modifying balance`() = runTest {
        val user = (repository.registerUser("Alice", "9000000001", "1234") as AuthResult.Success).user
        repository.addMoney(user.id, 500.0)

        val negativeResult = repository.addMoney(user.id, -100.0)
        val zeroResult = repository.addMoney(user.id, 0.0)

        assertTrue(negativeResult is WalletOperationResult.Error)
        assertTrue(zeroResult is WalletOperationResult.Error)
        assertEquals(500.0, repository.getWalletByUserId(user.id)!!.balance, 0.001)
    }

    @Test
    fun `sendMoney valid transfer atomically debits sender and credits receiver`() = runTest {
        val sender = (repository.registerUser("Sender", "9000000001", "1234") as AuthResult.Success).user
        val receiver = (repository.registerUser("Receiver", "9000000002", "5678") as AuthResult.Success).user

        repository.addMoney(sender.id, 1000.0)
        val result = repository.sendMoney(sender.id, "9000000002", 350.25, "Dinner")

        assertTrue(result is WalletOperationResult.Success)
        assertEquals(649.75, repository.getWalletByUserId(sender.id)!!.balance, 0.001)
        assertEquals(350.25, repository.getWalletByUserId(receiver.id)!!.balance, 0.001)

        val senderTxs = repository.observeTransactions(sender.id).first()
        assertEquals(2, senderTxs.size)
        assertEquals(Transaction.TYPE_TRANSFER, senderTxs.first().type)
        assertEquals(sender.id, senderTxs.first().fromId)
        assertEquals(receiver.id, senderTxs.first().toId)
    }

    @Test
    fun `sendMoney insufficient balance fails atomically`() = runTest {
        val sender = (repository.registerUser("Sender", "9000000001", "1234") as AuthResult.Success).user
        val receiver = (repository.registerUser("Receiver", "9000000002", "5678") as AuthResult.Success).user

        repository.addMoney(sender.id, 200.0)
        val result = repository.sendMoney(sender.id, "9000000002", 500.0)

        assertTrue(result is WalletOperationResult.Error)
        assertEquals(200.0, repository.getWalletByUserId(sender.id)!!.balance, 0.001)
        assertEquals(0.0, repository.getWalletByUserId(receiver.id)!!.balance, 0.001)
    }

    @Test
    fun `sendMoney self transfer is rejected`() = runTest {
        val user = (repository.registerUser("Self", "9000000001", "1234") as AuthResult.Success).user
        repository.addMoney(user.id, 500.0)

        val result = repository.sendMoney(user.id, "9000000001", 100.0)
        assertTrue(result is WalletOperationResult.Error)
        assertEquals(500.0, repository.getWalletByUserId(user.id)!!.balance, 0.001)
    }

    @Test
    fun `sendMoney negative amount or unknown receiver fails`() = runTest {
        val user = (repository.registerUser("Sender", "9000000001", "1234") as AuthResult.Success).user
        repository.addMoney(user.id, 500.0)

        val negativeRes = repository.sendMoney(user.id, "9000000002", -50.0)
        val unknownRes = repository.sendMoney(user.id, "9999999999", 50.0)

        assertTrue(negativeRes is WalletOperationResult.Error)
        assertTrue(unknownRes is WalletOperationResult.Error)
        assertEquals(500.0, repository.getWalletByUserId(user.id)!!.balance, 0.001)
    }
}
