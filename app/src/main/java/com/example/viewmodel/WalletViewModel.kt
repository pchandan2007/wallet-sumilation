package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.model.Transaction
import com.example.model.User
import com.example.repository.AuthResult
import com.example.repository.ThemeMode
import com.example.repository.UserPreferencesRepository
import com.example.repository.UserPrefsSnapshot
import com.example.repository.WalletOperationResult
import com.example.repository.WalletRepository
import com.example.util.Formatters
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

enum class HistoryFilter {
    ALL, CREDITS, DEBITS, TOP_UPS
}

data class TransactionUiItem(
    val id: Long,
    val amount: Double,
    val isCredit: Boolean,
    val type: String,
    val title: String,
    val subtitle: String,
    val timestamp: Long,
    val formattedAmount: String,
    val formattedTime: String
)

data class DailyActivityPoint(
    val dayLabel: String,
    val creditTotal: Double,
    val debitTotal: Double
)

data class InsightsSummary(
    val totalCredits: Double = 0.0,
    val totalDebits: Double = 0.0,
    val totalTopUps: Double = 0.0,
    val totalReceivedTransfers: Double = 0.0,
    val netFlow: Double = 0.0,
    val transactionCount: Int = 0,
    val dailyActivity: List<DailyActivityPoint> = emptyList()
)

sealed interface OperationDialogState {
    data object Hidden : OperationDialogState
    data class Success(val title: String, val amountText: String, val message: String) : OperationDialogState
    data class Error(val title: String, val message: String) : OperationDialogState
}

data class WalletUiState(
    val isBootstrapping: Boolean = true,
    val activeUser: User? = null,
    val rememberedUser: User? = null,
    val balance: Double = 0.0,
    val hideBalance: Boolean = false,
    val biometricEnabled: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val otherUsers: List<User> = emptyList(),
    val allTransactions: List<TransactionUiItem> = emptyList(),
    val filteredTransactions: List<TransactionUiItem> = emptyList(),
    val historyFilter: HistoryFilter = HistoryFilter.ALL,
    val historySearchQuery: String = "",
    val insights: InsightsSummary = InsightsSummary(),
    val failedPinAttempts: Int = 0,
    val lockoutRemainingSeconds: Int = 0,
    val authErrorMessage: String? = null,
    val isAuthBusy: Boolean = false,
    val isOperationBusy: Boolean = false,
    val dialogState: OperationDialogState = OperationDialogState.Hidden
) {
    val isLockedOut: Boolean get() = lockoutRemainingSeconds > 0
}

@OptIn(ExperimentalCoroutinesApi::class)
class WalletViewModel(
    private val repository: WalletRepository,
    private val prefsRepo: UserPreferencesRepository
) : ViewModel() {

    private val _sessionUserId = MutableStateFlow<Long?>(null)
    private val _rememberedUser = MutableStateFlow<User?>(null)
    private val _isBootstrapping = MutableStateFlow(true)
    private val _authError = MutableStateFlow<String?>(null)
    private val _isAuthBusy = MutableStateFlow(false)
    private val _isOperationBusy = MutableStateFlow(false)
    private val _dialogState = MutableStateFlow<OperationDialogState>(OperationDialogState.Hidden)
    private val _historyFilter = MutableStateFlow(HistoryFilter.ALL)
    private val _historyQuery = MutableStateFlow("")
    private val _lockoutRemainingSeconds = MutableStateFlow(0)
    private val _allUsersMap = MutableStateFlow<Map<Long, User>>(emptyMap())

    private val prefsState: StateFlow<UserPrefsSnapshot> = prefsRepo.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UserPrefsSnapshot()
    )

    private val activeUserFlow = _sessionUserId.flatMapLatest { id ->
        if (id == null) flowOf(null) else repository.observeUser(id)
    }

    private val activeWalletFlow = _sessionUserId.flatMapLatest { id ->
        if (id == null) flowOf(null) else repository.observeWallet(id)
    }

    private val otherUsersFlow = _sessionUserId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repository.observeOtherUsers(id)
    }

    private val activeTransactionsFlow = _sessionUserId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repository.observeTransactions(id)
    }

    val uiState: StateFlow<WalletUiState> = combine(
        _isBootstrapping,
        activeUserFlow,
        _rememberedUser,
        activeWalletFlow,
        otherUsersFlow,
        activeTransactionsFlow,
        prefsState,
        _historyFilter,
        _historyQuery,
        _lockoutRemainingSeconds,
        _authError,
        _isAuthBusy,
        _isOperationBusy,
        _dialogState,
        _allUsersMap
    ) { values ->
        val isBoot = values[0] as Boolean
        val activeUser = values[1] as User?
        val rememberedUser = values[2] as User?
        val wallet = values[3] as com.example.model.Wallet?
        @Suppress("UNCHECKED_CAST")
        val otherUsers = values[4] as List<User>
        @Suppress("UNCHECKED_CAST")
        val rawTransactions = values[5] as List<Transaction>
        val prefs = values[6] as UserPrefsSnapshot
        val filter = values[7] as HistoryFilter
        val query = values[8] as String
        val lockoutSec = values[9] as Int
        val authErr = values[10] as String?
        val authBusy = values[11] as Boolean
        val opBusy = values[12] as Boolean
        val dialog = values[13] as OperationDialogState
        @Suppress("UNCHECKED_CAST")
        val usersMap = values[14] as Map<Long, User>

        val mappedItems = mapTransactions(activeUser?.id, rawTransactions, usersMap)
        val filtered = filterTransactions(mappedItems, filter, query)
        val insights = computeInsights(activeUser?.id, rawTransactions)

        WalletUiState(
            isBootstrapping = isBoot,
            activeUser = activeUser,
            rememberedUser = rememberedUser,
            balance = wallet?.balance ?: 0.0,
            hideBalance = prefs.hideBalance,
            biometricEnabled = prefs.biometricEnabled,
            themeMode = prefs.themeMode,
            otherUsers = otherUsers,
            allTransactions = mappedItems,
            filteredTransactions = filtered,
            historyFilter = filter,
            historySearchQuery = query,
            insights = insights,
            failedPinAttempts = prefs.failedPinAttempts,
            lockoutRemainingSeconds = lockoutSec,
            authErrorMessage = authErr,
            isAuthBusy = authBusy,
            isOperationBusy = opBusy,
            dialogState = dialog
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WalletUiState()
    )

    init {
        bootstrap()
        observeLockoutTicker()
    }

    private fun bootstrap() {
        viewModelScope.launch {
            repository.seedSandboxContactsIfNeeded()
            refreshUsersMap()
            // Wait briefly for initial prefs snapshot
            delay(80)
            val lastId = prefsState.value.lastUserId
            if (lastId != null) {
                _rememberedUser.value = repository.getUserById(lastId)
            }
            delay(650)
            _isBootstrapping.value = false
        }
    }

    private fun observeLockoutTicker() {
        viewModelScope.launch {
            while (true) {
                val until = prefsState.value.lockoutUntilMillis
                val now = System.currentTimeMillis()
                if (until > now) {
                    val remaining = ((until - now) / 1000L).toInt() + 1
                    _lockoutRemainingSeconds.value = remaining
                } else {
                    if (_lockoutRemainingSeconds.value != 0) {
                        _lockoutRemainingSeconds.value = 0
                        prefsRepo.resetPinLockout()
                    }
                }
                delay(1000)
            }
        }
    }

    private suspend fun refreshUsersMap() {
        val all = repository.getAllUsersOnce()
        _allUsersMap.value = all.associateBy { it.id }
    }

    fun clearAuthError() {
        _authError.value = null
    }

    fun register(name: String, phone: String, pin: String, confirmPin: String) {
        if (pin != confirmPin) {
            _authError.value = "PINs do not match."
            return
        }
        viewModelScope.launch {
            _isAuthBusy.value = true
            _authError.value = null
            when (val result = repository.registerUser(name, phone, pin)) {
                is AuthResult.Success -> {
                    refreshUsersMap()
                    prefsRepo.resetPinLockout()
                    prefsRepo.setLastUserId(result.user.id)
                    _rememberedUser.value = result.user
                    _sessionUserId.value = result.user.id
                }
                is AuthResult.Error -> {
                    _authError.value = result.message
                }
            }
            _isAuthBusy.value = false
        }
    }

    fun loginWithPin(phone: String, pin: String) {
        if (uiState.value.isLockedOut) {
            _authError.value = "Too many failed attempts. Try again in ${uiState.value.lockoutRemainingSeconds}s."
            return
        }
        viewModelScope.launch {
            _isAuthBusy.value = true
            _authError.value = null
            when (val result = repository.loginWithPin(phone, pin)) {
                is AuthResult.Success -> {
                    refreshUsersMap()
                    prefsRepo.resetPinLockout()
                    prefsRepo.setLastUserId(result.user.id)
                    _rememberedUser.value = result.user
                    _sessionUserId.value = result.user.id
                }
                is AuthResult.Error -> {
                    if (result.isWrongPin) {
                        val (attempts, until) = prefsRepo.recordFailedPinAttempt()
                        if (until > System.currentTimeMillis()) {
                            _authError.value = "3 failed PIN attempts. Wallet locked for 30 seconds."
                        } else {
                            val left = (3 - attempts).coerceAtLeast(1)
                            _authError.value = "Incorrect PIN. $left attempt(s) remaining before lockout."
                        }
                    } else {
                        _authError.value = result.message
                    }
                }
            }
            _isAuthBusy.value = false
        }
    }

    fun loginWithBiometricSuccess() {
        val user = _rememberedUser.value ?: return
        viewModelScope.launch {
            prefsRepo.resetPinLockout()
            refreshUsersMap()
            _sessionUserId.value = user.id
        }
    }

    fun logout() {
        viewModelScope.launch {
            _sessionUserId.value = null
            _authError.value = null
        }
    }

    fun switchAccountClearRemembered() {
        viewModelScope.launch {
            _sessionUserId.value = null
            _rememberedUser.value = null
            prefsRepo.setLastUserId(null)
            prefsRepo.setBiometricEnabled(false)
            _authError.value = null
        }
    }

    fun addMoney(amountText: String, note: String) {
        val userId = _sessionUserId.value ?: return
        val amount = amountText.toDoubleOrNull()
        if (amount == null) {
            _dialogState.value = OperationDialogState.Error(
                title = "Invalid Amount",
                message = "Please enter a valid numeric amount."
            )
            return
        }
        viewModelScope.launch {
            _isOperationBusy.value = true
            when (val res = repository.addMoney(userId, amount, note)) {
                is WalletOperationResult.Success -> {
                    _dialogState.value = OperationDialogState.Success(
                        title = "Top-Up Successful",
                        amountText = "+${Formatters.formatCurrency(res.amount)}",
                        message = res.message
                    )
                }
                is WalletOperationResult.Error -> {
                    _dialogState.value = OperationDialogState.Error(
                        title = "Top-Up Failed",
                        message = res.message
                    )
                }
            }
            _isOperationBusy.value = false
        }
    }

    fun sendMoneyWithPin(
        toPhone: String,
        amountText: String,
        note: String,
        pin: String,
        onTransferCompleted: () -> Unit = {}
    ) {
        val userId = _sessionUserId.value ?: return
        if (uiState.value.isLockedOut) {
            _dialogState.value = OperationDialogState.Error(
                title = "Security Lockout",
                message = "PIN verification locked for ${uiState.value.lockoutRemainingSeconds}s."
            )
            return
        }
        val amount = amountText.toDoubleOrNull()
        if (amount == null) {
            _dialogState.value = OperationDialogState.Error(
                title = "Invalid Amount",
                message = "Please enter a valid transfer amount."
            )
            return
        }
        viewModelScope.launch {
            _isOperationBusy.value = true
            val pinOk = repository.verifyUserPin(userId, pin)
            if (!pinOk) {
                val (attempts, until) = prefsRepo.recordFailedPinAttempt()
                val msg = if (until > System.currentTimeMillis()) {
                    "3 incorrect PIN attempts. Transfers locked for 30 seconds."
                } else {
                    "Incorrect PIN. ${(3 - attempts).coerceAtLeast(1)} attempt(s) left."
                }
                _dialogState.value = OperationDialogState.Error(
                    title = "PIN Verification Failed",
                    message = msg
                )
                _isOperationBusy.value = false
                return@launch
            }

            prefsRepo.resetPinLockout()
            when (val res = repository.sendMoney(userId, toPhone, amount, note)) {
                is WalletOperationResult.Success -> {
                    _dialogState.value = OperationDialogState.Success(
                        title = "Transfer Sent",
                        amountText = "-${Formatters.formatCurrency(res.amount)}",
                        message = res.message
                    )
                    onTransferCompleted()
                }
                is WalletOperationResult.Error -> {
                    _dialogState.value = OperationDialogState.Error(
                        title = "Transfer Failed",
                        message = res.message
                    )
                }
            }
            _isOperationBusy.value = false
        }
    }

    fun dismissDialog() {
        _dialogState.value = OperationDialogState.Hidden
    }

    fun setHistoryFilter(filter: HistoryFilter) {
        _historyFilter.value = filter
    }

    fun setHistoryQuery(query: String) {
        _historyQuery.value = query
    }

    fun toggleHideBalance() {
        viewModelScope.launch {
            prefsRepo.setHideBalance(!uiState.value.hideBalance)
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setBiometricEnabled(enabled)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            prefsRepo.setThemeMode(mode)
        }
    }

    private fun mapTransactions(
        userId: Long?,
        raw: List<Transaction>,
        usersMap: Map<Long, User>
    ): List<TransactionUiItem> {
        if (userId == null) return emptyList()
        return raw.map { tx ->
            val isCredit = tx.toId == userId
            val title = when {
                tx.type == Transaction.TYPE_TOP_UP -> "Wallet Top-Up"
                isCredit -> "From ${usersMap[tx.fromId]?.name ?: "Wallet User"}"
                else -> "To ${usersMap[tx.toId]?.name ?: "Wallet User"}"
            }
            val sign = if (isCredit) "+" else "-"
            TransactionUiItem(
                id = tx.id,
                amount = tx.amount,
                isCredit = isCredit,
                type = tx.type,
                title = title,
                subtitle = tx.note.ifBlank { if (isCredit) "Wallet Credit" else "Wallet Debit" },
                timestamp = tx.timestamp,
                formattedAmount = "$sign${Formatters.formatCurrency(tx.amount)}",
                formattedTime = Formatters.formatShortDate(tx.timestamp)
            )
        }
    }

    private fun filterTransactions(
        items: List<TransactionUiItem>,
        filter: HistoryFilter,
        query: String
    ): List<TransactionUiItem> {
        val byFilter = when (filter) {
            HistoryFilter.ALL -> items
            HistoryFilter.CREDITS -> items.filter { it.isCredit }
            HistoryFilter.DEBITS -> items.filter { !it.isCredit }
            HistoryFilter.TOP_UPS -> items.filter { it.type == Transaction.TYPE_TOP_UP }
        }
        val cleanQuery = query.trim().lowercase()
        if (cleanQuery.isEmpty()) return byFilter
        return byFilter.filter {
            it.title.lowercase().contains(cleanQuery) ||
                it.subtitle.lowercase().contains(cleanQuery) ||
                it.formattedAmount.lowercase().contains(cleanQuery)
        }
    }

    private fun computeInsights(userId: Long?, raw: List<Transaction>): InsightsSummary {
        if (userId == null) return InsightsSummary()
        var credits = 0.0
        var debits = 0.0
        var topUps = 0.0
        var receivedTransfers = 0.0

        raw.forEach { tx ->
            if (tx.toId == userId) {
                credits += tx.amount
                if (tx.type == Transaction.TYPE_TOP_UP) {
                    topUps += tx.amount
                } else {
                    receivedTransfers += tx.amount
                }
            } else if (tx.fromId == userId) {
                debits += tx.amount
            }
        }

        // Last 7 days daily breakdown
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val todayStart = cal.timeInMillis
        val dayMs = 86_400_000L

        val points = (6 downTo 0).map { offset ->
            val start = todayStart - offset * dayMs
            val end = start + dayMs
            var dayIn = 0.0
            var dayOut = 0.0
            raw.forEach { tx ->
                if (tx.timestamp in start until end) {
                    if (tx.toId == userId) dayIn += tx.amount else if (tx.fromId == userId) dayOut += tx.amount
                }
            }
            DailyActivityPoint(
                dayLabel = Formatters.formatDayLabel(start),
                creditTotal = Formatters.roundCurrency(dayIn),
                debitTotal = Formatters.roundCurrency(dayOut)
            )
        }

        return InsightsSummary(
            totalCredits = Formatters.roundCurrency(credits),
            totalDebits = Formatters.roundCurrency(debits),
            totalTopUps = Formatters.roundCurrency(topUps),
            totalReceivedTransfers = Formatters.roundCurrency(receivedTransfers),
            netFlow = Formatters.roundCurrency(credits - debits),
            transactionCount = raw.size,
            dailyActivity = points
        )
    }
}

class WalletViewModelFactory(
    private val repository: WalletRepository,
    private val prefsRepo: UserPreferencesRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return WalletViewModel(repository, prefsRepo) as T
    }
}
