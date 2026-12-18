package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.LabItemEntity
import com.example.data.model.LoanTransactionEntity
import com.example.data.model.UserEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE googleUid = :googleUid LIMIT 1")
    fun observeUser(googleUid: String): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE googleUid = :googleUid LIMIT 1")
    suspend fun getUserByUid(googleUid: String): UserEntity?

    @Query(
        """
        SELECT * FROM users
        WHERE LOWER(TRIM(campusName)) = LOWER(TRIM(:campusName))
          AND (
            LOWER(TRIM(username)) = LOWER(TRIM(:loginId))
            OR LOWER(TRIM(identityNumber)) = LOWER(TRIM(:loginId))
            OR LOWER(TRIM(email)) = LOWER(TRIM(:loginId))
          )
        LIMIT 1
        """
    )
    suspend fun findByCampusLogin(campusName: String, loginId: String): UserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUser(user: UserEntity)
}

@Dao
interface LabItemDao {
    @Query("SELECT * FROM lab_items ORDER BY id ASC")
    fun observeAllItems(): Flow<List<LabItemEntity>>

    @Query("SELECT * FROM lab_items WHERE id = :id LIMIT 1")
    suspend fun getItemById(id: Long): LabItemEntity?

    @Query("SELECT COUNT(*) FROM lab_items")
    suspend fun countItems(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<LabItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: LabItemEntity): Long

    @Update
    suspend fun updateItem(item: LabItemEntity)

    @Query("DELETE FROM lab_items WHERE id = :id")
    suspend fun deleteItemById(id: Long)

    @Query("DELETE FROM lab_items")
    suspend fun clearAll()
}

@Dao
interface LoanTransactionDao {
    @Query("SELECT * FROM loan_transactions ORDER BY createdAtMillis DESC")
    fun observeAllTransactions(): Flow<List<LoanTransactionEntity>>

    @Query("SELECT * FROM loan_transactions WHERE id = :id LIMIT 1")
    suspend fun getTransactionById(id: Long): LoanTransactionEntity?

    @Query("SELECT COUNT(*) FROM loan_transactions")
    suspend fun countTransactions(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: LoanTransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(transactions: List<LoanTransactionEntity>)

    @Update
    suspend fun updateTransaction(transaction: LoanTransactionEntity)

    @Query("DELETE FROM loan_transactions")
    suspend fun clearAll()
}
