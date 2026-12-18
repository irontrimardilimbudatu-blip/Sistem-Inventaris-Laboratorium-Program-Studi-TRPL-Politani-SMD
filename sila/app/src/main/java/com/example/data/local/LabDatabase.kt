package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.example.data.model.ItemCategory
import com.example.data.model.LabItemEntity
import com.example.data.model.LoanStatus
import com.example.data.model.LoanTransactionEntity
import com.example.data.model.ReturnCondition
import com.example.data.model.UserEntity
import com.example.data.model.UserRole

class LabConverters {
    @TypeConverter
    fun fromUserRole(role: UserRole): String = role.name

    @TypeConverter
    fun toUserRole(value: String): UserRole =
        UserRole.entries.firstOrNull { it.name == value } ?: UserRole.MAHASISWA

    @TypeConverter
    fun fromItemCategory(category: ItemCategory): String = category.name

    @TypeConverter
    fun toItemCategory(value: String): ItemCategory =
        ItemCategory.entries.firstOrNull { it.name == value } ?: ItemCategory.ALAT

    @TypeConverter
    fun fromLoanStatus(status: LoanStatus): String = status.name

    @TypeConverter
    fun toLoanStatus(value: String): LoanStatus =
        LoanStatus.entries.firstOrNull { it.name == value } ?: LoanStatus.MENUNGGU_VERIFIKASI

    @TypeConverter
    fun fromReturnCondition(condition: ReturnCondition): String = condition.name

    @TypeConverter
    fun toReturnCondition(value: String): ReturnCondition =
        ReturnCondition.entries.firstOrNull { it.name == value } ?: ReturnCondition.BELUM_DIKEMBALIKAN
}

@Database(
    entities = [UserEntity::class, LabItemEntity::class, LoanTransactionEntity::class],
    version = 3,
    exportSchema = false
)
@TypeConverters(LabConverters::class)
abstract class LabDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun labItemDao(): LabItemDao
    abstract fun loanTransactionDao(): LoanTransactionDao

    companion object {
        @Volatile
        private var INSTANCE: LabDatabase? = null

        fun getInstance(context: Context): LabDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LabDatabase::class.java,
                    "lab_trpl_database.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
