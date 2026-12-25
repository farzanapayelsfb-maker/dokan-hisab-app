package com.example.data.repository

import com.example.data.local.CustomerDao
import com.example.data.local.CustomerEntity
import com.example.util.BengaliFormat
import kotlinx.coroutines.flow.Flow

sealed interface BalanceOperationResult {
    data class Success(val updatedDuePaisa: Long) : BalanceOperationResult
    data object CustomerNotFound : BalanceOperationResult
    data object InvalidAmount : BalanceOperationResult
    data object AmountTooLarge : BalanceOperationResult
    data class ExceedsCurrentDue(val currentDuePaisa: Long) : BalanceOperationResult
}

interface CustomerRepository {
    val customers: Flow<List<CustomerEntity>>

    suspend fun addCustomer(name: String, phone: String, initialDuePaisa: Long): Long

    suspend fun updateCustomer(
        id: Long,
        name: String,
        phone: String,
        dueAmountPaisa: Long,
    ): Boolean

    suspend fun addDue(id: Long, amountPaisa: Long): BalanceOperationResult

    suspend fun receivePayment(id: Long, amountPaisa: Long): BalanceOperationResult

    suspend fun deleteCustomer(customer: CustomerEntity): Boolean
}

class RoomCustomerRepository(
    private val customerDao: CustomerDao,
) : CustomerRepository {

    override val customers: Flow<List<CustomerEntity>> = customerDao.observeAllCustomers()

    override suspend fun addCustomer(
        name: String,
        phone: String,
        initialDuePaisa: Long,
    ): Long {
        val safeDue = initialDuePaisa.coerceIn(0L, BengaliFormat.MAX_AMOUNT_PAISA)
        val entity = CustomerEntity(
            name = name.trim(),
            phone = phone.trim(),
            dueAmountPaisa = safeDue,
            updatedAt = System.currentTimeMillis(),
        )
        return customerDao.insertCustomer(entity)
    }

    override suspend fun updateCustomer(
        id: Long,
        name: String,
        phone: String,
        dueAmountPaisa: Long,
    ): Boolean {
        val safeDue = dueAmountPaisa.coerceIn(0L, BengaliFormat.MAX_AMOUNT_PAISA)
        val updated = CustomerEntity(
            id = id,
            name = name.trim(),
            phone = phone.trim(),
            dueAmountPaisa = safeDue,
            updatedAt = System.currentTimeMillis(),
        )
        return customerDao.updateCustomer(updated) > 0
    }

    override suspend fun addDue(id: Long, amountPaisa: Long): BalanceOperationResult {
        if (amountPaisa <= 0L) return BalanceOperationResult.InvalidAmount
        val existing = customerDao.getCustomerById(id)
            ?: return BalanceOperationResult.CustomerNotFound
        if (existing.dueAmountPaisa > BengaliFormat.MAX_AMOUNT_PAISA - amountPaisa) {
            return BalanceOperationResult.AmountTooLarge
        }
        val rows = customerDao.addDueAmount(
            id = id,
            amountPaisa = amountPaisa,
            updatedAt = System.currentTimeMillis(),
        )
        if (rows == 0) return BalanceOperationResult.CustomerNotFound
        return BalanceOperationResult.Success(existing.dueAmountPaisa + amountPaisa)
    }

    override suspend fun receivePayment(id: Long, amountPaisa: Long): BalanceOperationResult {
        if (amountPaisa <= 0L) return BalanceOperationResult.InvalidAmount
        val existing = customerDao.getCustomerById(id)
            ?: return BalanceOperationResult.CustomerNotFound
        if (amountPaisa > existing.dueAmountPaisa) {
            return BalanceOperationResult.ExceedsCurrentDue(existing.dueAmountPaisa)
        }
        val rows = customerDao.subtractPaymentAmount(
            id = id,
            amountPaisa = amountPaisa,
            updatedAt = System.currentTimeMillis(),
        )
        if (rows == 0) return BalanceOperationResult.ExceedsCurrentDue(existing.dueAmountPaisa)
        return BalanceOperationResult.Success(existing.dueAmountPaisa - amountPaisa)
    }

    override suspend fun deleteCustomer(customer: CustomerEntity): Boolean {
        return customerDao.deleteCustomer(customer) > 0
    }
}
