package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class UserRole(val displayName: String, val subtitle: String) {
    MAHASISWA("Mahasiswa", "Peminjam"),
    DOSEN("Dosen", "Peminjam"),
    LABORAN("Laboran", "Verifikasi & Pencatatan"),
    ADMIN("Admin", "Data & Laporan")
}

enum class ItemCategory(val displayName: String) {
    ALAT("Alat"),
    BAHAN("Bahan")
}

enum class LoanStatus(val displayName: String) {
    MENUNGGU_VERIFIKASI("Menunggu Verifikasi"),
    DITOLAK("Ditolak"),
    DISETUJUI("Disetujui"),
    DIGUNAKAN("Sedang Digunakan"),
    SELESAI("Selesai")
}

enum class ReturnCondition(val displayName: String) {
    BELUM_DIKEMBALIKAN("Belum Dikembalikan"),
    BAIK("Baik"),
    RUSAK("Rusak"),
    HILANG("Hilang"),
    HABIS_PAKAI("Habis Pakai")
}

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val googleUid: String,
    val email: String,
    val fullName: String,
    val identityNumber: String,
    val role: UserRole,
    val campusName: String = "Politeknik Pertanian Negeri Samarinda",
    val username: String = "",
    val passwordHash: String = "",
    val photoUrl: String? = null,
    val department: String = "Teknologi Rekayasa Perangkat Lunak (S1 Terapan)"
)

@Entity(tableName = "lab_items")
data class LabItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val code: String,
    val name: String,
    val specification: String,
    val category: ItemCategory,
    val unit: String,
    val totalStock: Int,
    val availableStock: Int,
    val damagedCount: Int = 0,
    val lostCount: Int = 0,
    val location: String = "Lab TRPL",
    val imageKey: String = "img_item_01"
) {
    val isAvailable: Boolean
        get() = availableStock > 0

    val conditionSummary: String
        get() = when {
            availableStock <= 0 && damagedCount == 0 && lostCount == 0 -> "Stok Habis"
            damagedCount > 0 && lostCount > 0 -> "Baik ($availableStock), Rusak ($damagedCount), Hilang ($lostCount)"
            damagedCount > 0 -> "Sebagian Rusak ($damagedCount $unit)"
            lostCount > 0 -> "Tercatat Hilang ($lostCount $unit)"
            else -> "Baik & Siap Pakai"
        }
}

@Entity(tableName = "loan_transactions")
data class LoanTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val transactionCode: String,
    val itemId: Long,
    val itemCode: String,
    val itemName: String,
    val itemCategory: ItemCategory,
    val itemUnit: String,
    val itemImageKey: String = "img_item_01",
    val borrowerUid: String,
    val borrowerEmail: String,
    val borrowerName: String,
    val borrowerIdentity: String,
    val borrowerRole: UserRole,
    val quantity: Int,
    val borrowDateMillis: Long,
    val expectedReturnDateMillis: Long?,
    val actualReturnDateMillis: Long? = null,
    val purpose: String,
    val status: LoanStatus = LoanStatus.MENUNGGU_VERIFIKASI,
    val rejectionReason: String? = null,
    val verifiedBy: String? = null,
    val verifiedAtMillis: Long? = null,
    val pickedUpRecordedBy: String? = null,
    val pickedUpAtMillis: Long? = null,
    val returnCondition: ReturnCondition = ReturnCondition.BELUM_DIKEMBALIKAN,
    val conditionNote: String? = null,
    val inspectedBy: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)
