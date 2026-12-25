package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.CustomerEntity
import com.example.data.repository.BalanceOperationResult
import com.example.data.repository.CustomerRepository
import com.example.util.BengaliFormat
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class CustomerFilter {
    ALL,
    WITH_DUE,
}

sealed interface ActiveDialog {
    data object None : ActiveDialog
    data object AddCustomer : ActiveDialog
    data class EditCustomer(val customer: CustomerEntity) : ActiveDialog
    data class AddDue(val customer: CustomerEntity) : ActiveDialog
    data class ReceivePayment(val customer: CustomerEntity) : ActiveDialog
    data class DeleteCustomer(val customer: CustomerEntity) : ActiveDialog
}

sealed interface SnackbarMessage {
    data class CustomerAdded(val name: String) : SnackbarMessage
    data class CustomerUpdated(val name: String) : SnackbarMessage
    data class CustomerDeleted(val name: String) : SnackbarMessage
    data class DueAdded(val amountPaisa: Long) : SnackbarMessage
    data class PaymentReceived(val amountPaisa: Long, val clearedAll: Boolean) : SnackbarMessage
    data object SaveError : SnackbarMessage
}

sealed interface HomeUiState {
    data object Loading : HomeUiState

    data class Success(
        val customers: List<CustomerEntity>,
        val totalCustomerCount: Int,
        val customersWithDueCount: Int,
        val totalDuePaisa: Long,
        val searchQuery: String,
        val filter: CustomerFilter,
    ) : HomeUiState

    data class Error(val message: String?) : HomeUiState
}

sealed interface DialogActionError {
    data object NameRequired : DialogActionError
    data object PhoneRequired : DialogActionError
    data object PhoneInvalid : DialogActionError
    data object AmountInvalid : DialogActionError
    data object AmountPositive : DialogActionError
    data object AmountTooLarge : DialogActionError
    data object NegativeDue : DialogActionError
    data class PaymentExceedsDue(val currentDuePaisa: Long) : DialogActionError
    data object GenericError : DialogActionError
}

class MainViewModel(
    private val repository: CustomerRepository,
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _filter = MutableStateFlow(CustomerFilter.ALL)
    private val _activeDialog = MutableStateFlow<ActiveDialog>(ActiveDialog.None)
    private val _retryTrigger = MutableStateFlow(0)

    val activeDialog: StateFlow<ActiveDialog> = _activeDialog.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<SnackbarMessage>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<SnackbarMessage> = _snackbarEvents.asSharedFlow()

    val uiState: StateFlow<HomeUiState> = combine(
        repository.customers,
        _searchQuery,
        _filter,
        _retryTrigger,
    ) { allCustomers, query, filter, _ ->
        val totalDue = allCustomers.sumOf { it.dueAmountPaisa.coerceAtLeast(0L) }
        val dueCount = allCustomers.count { it.dueAmountPaisa > 0L }
        val trimmedQuery = query.trim()

        val filtered = allCustomers.filter { customer ->
            val matchesFilter = when (filter) {
                CustomerFilter.ALL -> true
                CustomerFilter.WITH_DUE -> customer.dueAmountPaisa > 0L
            }
            val matchesQuery = if (trimmedQuery.isEmpty()) {
                true
            } else {
                customer.name.contains(trimmedQuery, ignoreCase = true)
            }
            matchesFilter && matchesQuery
        }

        HomeUiState.Success(
            customers = filtered,
            totalCustomerCount = allCustomers.size,
            customersWithDueCount = dueCount,
            totalDuePaisa = totalDue,
            searchQuery = query,
            filter = filter,
        ) as HomeUiState
    }
        .catch { emit(HomeUiState.Error(it.localizedMessage)) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HomeUiState.Loading,
        )

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onClearSearch() {
        _searchQuery.value = ""
    }

    fun onFilterChange(filter: CustomerFilter) {
        _filter.value = filter
    }

    fun retry() {
        _retryTrigger.value += 1
    }

    fun openAddCustomerDialog() {
        _activeDialog.value = ActiveDialog.AddCustomer
    }

    fun openEditCustomerDialog(customer: CustomerEntity) {
        _activeDialog.value = ActiveDialog.EditCustomer(customer)
    }

    fun openAddDueDialog(customer: CustomerEntity) {
        _activeDialog.value = ActiveDialog.AddDue(customer)
    }

    fun openReceivePaymentDialog(customer: CustomerEntity) {
        _activeDialog.value = ActiveDialog.ReceivePayment(customer)
    }

    fun openDeleteDialog(customer: CustomerEntity) {
        _activeDialog.value = ActiveDialog.DeleteCustomer(customer)
    }

    fun dismissDialog() {
        _activeDialog.value = ActiveDialog.None
    }

    fun validateAndAddCustomer(
        name: String,
        phone: String,
        initialDueText: String,
        onValidationError: (nameError: DialogActionError?, phoneError: DialogActionError?, dueError: DialogActionError?) -> Unit,
    ) {
        val cleanName = name.trim()
        val cleanPhone = BengaliFormat.normalizePhoneDigits(phone)

        val nameErr = if (cleanName.isEmpty()) DialogActionError.NameRequired else null
        val phoneErr = when {
            cleanPhone.isEmpty() -> DialogActionError.PhoneRequired
            !BengaliFormat.isValidPhone(cleanPhone) -> DialogActionError.PhoneInvalid
            else -> null
        }

        val initialDuePaisa: Long
        val dueErr: DialogActionError?
        if (initialDueText.trim().isEmpty()) {
            initialDuePaisa = 0L
            dueErr = null
        } else {
            val parsed = BengaliFormat.parseTakaToPaisa(initialDueText)
            when {
                parsed == null -> {
                    initialDuePaisa = 0L
                    dueErr = DialogActionError.AmountInvalid
                }
                parsed < 0L -> {
                    initialDuePaisa = 0L
                    dueErr = DialogActionError.NegativeDue
                }
                parsed > BengaliFormat.MAX_AMOUNT_PAISA -> {
                    initialDuePaisa = 0L
                    dueErr = DialogActionError.AmountTooLarge
                }
                else -> {
                    initialDuePaisa = parsed
                    dueErr = null
                }
            }
        }

        if (nameErr != null || phoneErr != null || dueErr != null) {
            onValidationError(nameErr, phoneErr, dueErr)
            return
        }

        viewModelScope.launch {
            runCatching {
                repository.addCustomer(
                    name = cleanName,
                    phone = cleanPhone,
                    initialDuePaisa = initialDuePaisa,
                )
            }.onSuccess {
                _activeDialog.value = ActiveDialog.None
                _snackbarEvents.tryEmit(SnackbarMessage.CustomerAdded(cleanName))
            }.onFailure {
                onValidationError(null, null, DialogActionError.GenericError)
                _snackbarEvents.tryEmit(SnackbarMessage.SaveError)
            }
        }
    }

    fun validateAndUpdateCustomer(
        customer: CustomerEntity,
        name: String,
        phone: String,
        dueText: String,
        onValidationError: (nameError: DialogActionError?, phoneError: DialogActionError?, dueError: DialogActionError?) -> Unit,
    ) {
        val cleanName = name.trim()
        val cleanPhone = BengaliFormat.normalizePhoneDigits(phone)

        val nameErr = if (cleanName.isEmpty()) DialogActionError.NameRequired else null
        val phoneErr = when {
            cleanPhone.isEmpty() -> DialogActionError.PhoneRequired
            !BengaliFormat.isValidPhone(cleanPhone) -> DialogActionError.PhoneInvalid
            else -> null
        }

        val updatedDuePaisa: Long
        val dueErr: DialogActionError?
        if (dueText.trim().isEmpty()) {
            updatedDuePaisa = 0L
            dueErr = null
        } else {
            val parsed = BengaliFormat.parseTakaToPaisa(dueText)
            when {
                parsed == null -> {
                    updatedDuePaisa = customer.dueAmountPaisa
                    dueErr = DialogActionError.AmountInvalid
                }
                parsed < 0L -> {
                    updatedDuePaisa = customer.dueAmountPaisa
                    dueErr = DialogActionError.NegativeDue
                }
                parsed > BengaliFormat.MAX_AMOUNT_PAISA -> {
                    updatedDuePaisa = customer.dueAmountPaisa
                    dueErr = DialogActionError.AmountTooLarge
                }
                else -> {
                    updatedDuePaisa = parsed
                    dueErr = null
                }
            }
        }

        if (nameErr != null || phoneErr != null || dueErr != null) {
            onValidationError(nameErr, phoneErr, dueErr)
            return
        }

        viewModelScope.launch {
            runCatching {
                repository.updateCustomer(
                    id = customer.id,
                    name = cleanName,
                    phone = cleanPhone,
                    dueAmountPaisa = updatedDuePaisa,
                )
            }.onSuccess { updated ->
                if (updated) {
                    _activeDialog.value = ActiveDialog.None
                    _snackbarEvents.tryEmit(SnackbarMessage.CustomerUpdated(cleanName))
                } else {
                    onValidationError(null, null, DialogActionError.GenericError)
                }
            }.onFailure {
                onValidationError(null, null, DialogActionError.GenericError)
                _snackbarEvents.tryEmit(SnackbarMessage.SaveError)
            }
        }
    }

    fun validateAndAddDue(
        customer: CustomerEntity,
        amountText: String,
        onValidationError: (DialogActionError) -> Unit,
    ) {
        val parsed = BengaliFormat.parseTakaToPaisa(amountText)
        when {
            parsed == null -> {
                onValidationError(DialogActionError.AmountInvalid)
                return
            }
            parsed <= 0L -> {
                onValidationError(DialogActionError.AmountPositive)
                return
            }
            parsed > BengaliFormat.MAX_AMOUNT_PAISA -> {
                onValidationError(DialogActionError.AmountTooLarge)
                return
            }
        }

        viewModelScope.launch {
            when (val result = repository.addDue(customer.id, parsed)) {
                is BalanceOperationResult.Success -> {
                    _activeDialog.value = ActiveDialog.None
                    _snackbarEvents.tryEmit(SnackbarMessage.DueAdded(parsed))
                }
                BalanceOperationResult.InvalidAmount -> {
                    onValidationError(DialogActionError.AmountPositive)
                }
                BalanceOperationResult.AmountTooLarge -> {
                    onValidationError(DialogActionError.AmountTooLarge)
                }
                else -> {
                    onValidationError(DialogActionError.GenericError)
                    _snackbarEvents.tryEmit(SnackbarMessage.SaveError)
                }
            }
        }
    }

    fun validateAndReceivePayment(
        customer: CustomerEntity,
        amountText: String,
        onValidationError: (DialogActionError) -> Unit,
    ) {
        val parsed = BengaliFormat.parseTakaToPaisa(amountText)
        when {
            parsed == null -> {
                onValidationError(DialogActionError.AmountInvalid)
                return
            }
            parsed <= 0L -> {
                onValidationError(DialogActionError.AmountPositive)
                return
            }
            parsed > customer.dueAmountPaisa -> {
                onValidationError(DialogActionError.PaymentExceedsDue(customer.dueAmountPaisa))
                return
            }
        }

        viewModelScope.launch {
            when (val result = repository.receivePayment(customer.id, parsed)) {
                is BalanceOperationResult.Success -> {
                    _activeDialog.value = ActiveDialog.None
                    _snackbarEvents.tryEmit(
                        SnackbarMessage.PaymentReceived(
                            amountPaisa = parsed,
                            clearedAll = result.updatedDuePaisa == 0L,
                        ),
                    )
                }
                is BalanceOperationResult.ExceedsCurrentDue -> {
                    onValidationError(DialogActionError.PaymentExceedsDue(result.currentDuePaisa))
                }
                BalanceOperationResult.InvalidAmount -> {
                    onValidationError(DialogActionError.AmountPositive)
                }
                else -> {
                    onValidationError(DialogActionError.GenericError)
                    _snackbarEvents.tryEmit(SnackbarMessage.SaveError)
                }
            }
        }
    }

    fun confirmDeleteCustomer(customer: CustomerEntity) {
        viewModelScope.launch {
            runCatching { repository.deleteCustomer(customer) }
                .onSuccess { deleted ->
                    _activeDialog.value = ActiveDialog.None
                    if (deleted) {
                        _snackbarEvents.tryEmit(SnackbarMessage.CustomerDeleted(customer.name))
                    } else {
                        _snackbarEvents.tryEmit(SnackbarMessage.SaveError)
                    }
                }
                .onFailure {
                    _activeDialog.value = ActiveDialog.None
                    _snackbarEvents.tryEmit(SnackbarMessage.SaveError)
                }
        }
    }

    class Factory(
        private val repository: CustomerRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(MainViewModel::class.java)) {
                "Unknown ViewModel class: ${modelClass.name}"
            }
            return MainViewModel(repository) as T
        }
    }
}
