package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomerDao {

    @Query(
        """
        SELECT * FROM customers
        ORDER BY
            CASE WHEN dueAmountPaisa > 0 THEN 0 ELSE 1 END ASC,
            updatedAt DESC,
            name COLLATE NOCASE ASC
        """
    )
    fun observeAllCustomers(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers WHERE id = :id LIMIT 1")
    suspend fun getCustomerById(id: Long): CustomerEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCustomer(customer: CustomerEntity): Long

    @Update
    suspend fun updateCustomer(customer: CustomerEntity): Int

    @Query(
        """
        UPDATE customers
        SET dueAmountPaisa = dueAmountPaisa + :amountPaisa,
            updatedAt = :updatedAt
        WHERE id = :id
        """
    )
    suspend fun addDueAmount(id: Long, amountPaisa: Long, updatedAt: Long): Int

    @Query(
        """
        UPDATE customers
        SET dueAmountPaisa = dueAmountPaisa - :amountPaisa,
            updatedAt = :updatedAt
        WHERE id = :id AND dueAmountPaisa >= :amountPaisa
        """
    )
    suspend fun subtractPaymentAmount(id: Long, amountPaisa: Long, updatedAt: Long): Int

    @Delete
    suspend fun deleteCustomer(customer: CustomerEntity): Int
}
