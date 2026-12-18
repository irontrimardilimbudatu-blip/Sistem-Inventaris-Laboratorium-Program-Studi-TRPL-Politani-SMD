package com.example.data.repository

import android.content.Context
import android.util.Log
import androidx.room.withTransaction
import com.example.auth.CampusSessionStore
import com.example.data.local.LabDatabase
import com.example.data.local.LabSeedData
import com.example.data.model.ItemCategory
import com.example.data.model.LabItemEntity
import com.example.data.model.LoanStatus
import com.example.data.model.LoanTransactionEntity
import com.example.data.model.ReturnCondition
import com.example.data.model.UserEntity
import com.example.data.model.UserRole
import com.example.data.remote.CampusAuthRequest
import com.example.data.remote.LaragonApiService
import com.example.data.remote.LaragonConfigStore
import com.example.data.remote.LoanActionRequest
import com.example.data.remote.RemoteItemDto
import com.example.data.remote.RemoteLoanDto
import com.example.data.remote.RemoteUserDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import retrofit2.HttpException

sealed class OperationResult<out T> {
    data class Success<T>(val data: T, val message: String) : OperationResult<T>()
    data class Error(val message: String) : OperationResult<Nothing>()
}

sealed interface LaragonConnectionState {
    data class Connected(val baseUrl: String, val databaseName: String) : LaragonConnectionState
    data class OfflineLocal(val baseUrl: String, val reason: String) : LaragonConnectionState
}

class LabRepository(
    private val database: LabDatabase,
    private val initialLaragonUrl: String = LaragonConfigStore.DEFAULT_BASE_URL
) {
    private val userDao = database.userDao()
    private val itemDao = database.labItemDao()
    private val transactionDao = database.loanTransactionDao()
    private val seedMutex = Mutex()

    private var laragonBaseUrl: String = initialLaragonUrl
    private var apiService: LaragonApiService = LaragonConfigStore.createService(initialLaragonUrl)

    private val _laragonState = MutableStateFlow<LaragonConnectionState>(
        LaragonConnectionState.OfflineLocal(initialLaragonUrl, "Belum disinkronkan ke Laragon")
    )
    val laragonState: StateFlow<LaragonConnectionState> = _laragonState.asStateFlow()

    val allItems: Flow<List<LabItemEntity>> = itemDao.observeAllItems()
    val allTransactions: Flow<List<LoanTransactionEntity>> = transactionDao.observeAllTransactions()

    fun observeUserProfile(googleUid: String): Flow<UserEntity?> = userDao.observeUser(googleUid)

    suspend fun getUserByUid(googleUid: String): UserEntity? = userDao.getUserByUid(googleUid)

    suspend fun ensureSeeded() {
        seedMutex.withLock {
            if (itemDao.countItems() == 0) {
                itemDao.insertAll(LabSeedData.trplCatalogItems)
            }
        }
    }

    fun updateLaragonBaseUrl(context: Context, newUrl: String): String {
        val normalized = LaragonConfigStore.saveBaseUrl(context, newUrl)
        laragonBaseUrl = normalized
        apiService = LaragonConfigStore.createService(normalized)
        return normalized
    }

    fun getCurrentLaragonUrl(): String = laragonBaseUrl

    suspend fun syncWithLaragon(googleUid: String? = null): OperationResult<Unit> {
        ensureSeeded()
        return try {
            val pingRes = apiService.ping()
            if (!pingRes.success) {
                val msg = pingRes.message.ifBlank { "Server Laragon merespons error." }
                _laragonState.value = LaragonConnectionState.OfflineLocal(laragonBaseUrl, msg)
                return OperationResult.Error(msg)
            }

            // Pull items from Laragon MySQL
            val remoteItems = apiService.getItems()
            if (remoteItems.success && !remoteItems.data.isNullOrEmpty()) {
                val mappedItems = remoteItems.data.map { it.toEntity() }
                database.withTransaction {
                    itemDao.clearAll()
                    itemDao.insertAll(mappedItems)
                }
            }

            // Pull transactions from Laragon MySQL
            val remoteLoans = apiService.getLoans()
            if (remoteLoans.success && remoteLoans.data != null) {
                val mappedLoans = remoteLoans.data.map { it.toEntity() }
                database.withTransaction {
                    transactionDao.clearAll()
                    transactionDao.insertAll(mappedLoans)
                }
            }

            // Pull user profile if present on Laragon
            if (!googleUid.isNullOrBlank()) {
                try {
                    val userRes = apiService.getUser(googleUid)
                    if (userRes.success && userRes.data != null) {
                        userDao.upsertUser(userRes.data.toEntity())
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // User may not exist in Laragon yet until role registration
                }
            }

            val dbName = pingRes.data?.database?.ifBlank { "db_lab_trpl" } ?: "db_lab_trpl"
            _laragonState.value = LaragonConnectionState.Connected(laragonBaseUrl, dbName)
            OperationResult.Success(Unit, "Terhubung & tersinkron dengan MySQL Laragon ($dbName).")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("LaragonSync", "Laragon tidak terjangkau di $laragonBaseUrl: ${e.message}")
            val reason = "Server Laragon tidak terjangkau (${e.localizedMessage ?: "offline"}). Menggunakan cache lokal."
            _laragonState.value = LaragonConnectionState.OfflineLocal(laragonBaseUrl, reason)
            OperationResult.Error(reason)
        }
    }

    suspend fun loginWithCampus(
        campusName: String,
        username: String,
        password: String
    ): OperationResult<UserEntity> {
        ensureSeeded()
        val campus = campusName.trim()
        val loginId = username.trim()
        if (campus.isBlank() || loginId.isBlank() || password.isBlank()) {
            return OperationResult.Error("Nama kampus, username, dan password wajib diisi.")
        }
        val pwHash = CampusSessionStore.sha256(password)

        try {
            val res = apiService.campusAuth(
                CampusAuthRequest(
                    action = "login",
                    campusName = campus,
                    username = loginId,
                    password = password
                )
            )
            if (res.success && res.data != null) {
                val entity = res.data.toEntity(passwordHash = pwHash)
                userDao.upsertUser(entity)
                _laragonState.value = LaragonConnectionState.Connected(laragonBaseUrl, "db_lab_trpl")
                return OperationResult.Success(entity, "Berhasil masuk via server Laragon.")
            } else {
                return OperationResult.Error(res.message.ifBlank { "Username atau password tidak sesuai." })
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            val msg = parseHttpErrorMessage(e) ?: "Nama kampus, username, atau password tidak cocok."
            return OperationResult.Error(msg)
        } catch (_: Exception) {
            // Laragon offline -> verify against local Room cache
            val localUser = userDao.findByCampusLogin(campus, loginId)
            return if (localUser != null && localUser.passwordHash == pwHash) {
                OperationResult.Success(localUser, "Berhasil masuk ke sistem SILA.")
            } else if (localUser != null) {
                OperationResult.Error("Password yang Anda masukkan salah.")
            } else {
                OperationResult.Error("Akun belum terdaftar di $campus. Silakan daftar akun kampus terlebih dahulu.")
            }
        }
    }

    suspend fun registerCampusAccount(
        campusName: String,
        fullName: String,
        identityNumber: String,
        email: String,
        role: UserRole,
        username: String,
        password: String
    ): OperationResult<UserEntity> {
        ensureSeeded()
        val campus = campusName.trim()
        val name = fullName.trim()
        val idNum = identityNumber.trim().ifBlank { username.trim() }
        val uname = username.trim()
        if (campus.isBlank() || name.isBlank() || uname.isBlank() || password.length < 4) {
            return OperationResult.Error("Isi nama kampus, nama lengkap, username, dan password minimal 4 karakter.")
        }

        val cleanEmail = email.trim().ifBlank {
            val slug = uname.lowercase().filter { it.isLetterOrDigit() }.ifBlank { "user" }
            "$slug@kampus.trpl.ac.id"
        }
        val pwHash = CampusSessionStore.sha256(password)
        val uid = "campus_${CampusSessionStore.sha256("${campus.lowercase()}|${uname.lowercase()}").take(16)}"

        try {
            val res = apiService.campusAuth(
                CampusAuthRequest(
                    action = "register",
                    campusName = campus,
                    username = uname,
                    password = password,
                    fullName = name,
                    identityNumber = idNum,
                    email = cleanEmail,
                    role = role.name
                )
            )
            if (res.success && res.data != null) {
                val entity = res.data.toEntity(passwordHash = pwHash)
                userDao.upsertUser(entity)
                _laragonState.value = LaragonConnectionState.Connected(laragonBaseUrl, "db_lab_trpl")
                return OperationResult.Success(entity, "Akun kampus berhasil didaftarkan.")
            } else {
                return OperationResult.Error(res.message.ifBlank { "Gagal mendaftarkan akun kampus." })
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            val msg = parseHttpErrorMessage(e) ?: "Username sudah digunakan di kampus ini."
            return OperationResult.Error(msg)
        } catch (_: Exception) {
            val existing = userDao.findByCampusLogin(campus, uname)
            if (existing != null) {
                return OperationResult.Error("Username '$uname' sudah terdaftar di $campus.")
            }
            val entity = UserEntity(
                googleUid = uid,
                email = cleanEmail,
                fullName = name,
                identityNumber = idNum,
                role = role,
                campusName = campus,
                username = uname,
                passwordHash = pwHash
            )
            userDao.upsertUser(entity)
            return OperationResult.Success(entity, "Akun kampus berhasil didaftarkan.")
        }
    }

    private fun parseHttpErrorMessage(e: HttpException): String? {
        return try {
            val raw = e.response()?.errorBody()?.string() ?: return null
            JSONObject(raw).optString("message").takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun saveUserProfile(user: UserEntity): OperationResult<UserEntity> {
        userDao.upsertUser(user)
        try {
            val res = apiService.syncGoogleUser(
                RemoteUserDto(
                    googleUid = user.googleUid,
                    email = user.email,
                    fullName = user.fullName,
                    identityNumber = user.identityNumber,
                    role = user.role.name,
                    campusName = user.campusName,
                    username = user.username.ifBlank { null },
                    photoUrl = user.photoUrl
                )
            )
            if (res.success) {
                _laragonState.value = LaragonConnectionState.Connected(laragonBaseUrl, "db_lab_trpl")
                return OperationResult.Success(user, "Profil ${user.role.displayName} berhasil disimpan.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Keep local profile saved cleanly
        }
        return OperationResult.Success(user, "Profil ${user.role.displayName} berhasil disimpan.")
    }

    suspend fun submitLoanRequest(
        borrower: UserEntity,
        itemId: Long,
        quantity: Int,
        borrowDateMillis: Long,
        expectedReturnDateMillis: Long?,
        purpose: String
    ): OperationResult<LoanTransactionEntity> {
        if (quantity <= 0) return OperationResult.Error("Jumlah peminjaman harus minimal 1.")
        if (purpose.isBlank()) return OperationResult.Error("Keperluan penggunaan wajib diisi.")

        val localResult = database.withTransaction {
            val item = itemDao.getItemById(itemId)
                ?: return@withTransaction OperationResult.Error("Data alat atau bahan tidak ditemukan.")

            if (item.category == ItemCategory.ALAT && expectedReturnDateMillis == null) {
                return@withTransaction OperationResult.Error("Tanggal kembali wajib diisi untuk peminjaman alat.")
            }
            if (item.availableStock < quantity) {
                return@withTransaction OperationResult.Error(
                    "Stok tersedia (${item.availableStock} ${item.unit}) tidak mencukupi."
                )
            }

            val seq = transactionDao.countTransactions() + 1
            val code = "PJM-2026-%03d".format(seq)
            val entity = LoanTransactionEntity(
                transactionCode = code,
                itemId = item.id,
                itemCode = item.code,
                itemName = item.name,
                itemCategory = item.category,
                itemUnit = item.unit,
                itemImageKey = item.imageKey,
                borrowerUid = borrower.googleUid,
                borrowerEmail = borrower.email,
                borrowerName = borrower.fullName,
                borrowerIdentity = borrower.identityNumber,
                borrowerRole = borrower.role,
                quantity = quantity,
                borrowDateMillis = borrowDateMillis,
                expectedReturnDateMillis = if (item.category == ItemCategory.ALAT) expectedReturnDateMillis else null,
                purpose = purpose.trim(),
                status = LoanStatus.MENUNGGU_VERIFIKASI
            )
            val insertedId = transactionDao.insertTransaction(entity)
            OperationResult.Success(entity.copy(id = insertedId), "Pengajuan $code berhasil dikirim ke laboran.")
        }

        if (localResult is OperationResult.Success) {
            try {
                apiService.performLoanAction(
                    LoanActionRequest(
                        action = "submit",
                        itemId = itemId,
                        borrowerUid = borrower.googleUid,
                        borrowerEmail = borrower.email,
                        borrowerName = borrower.fullName,
                        borrowerIdentity = borrower.identityNumber,
                        borrowerRole = borrower.role.name,
                        quantity = quantity,
                        borrowDateMillis = borrowDateMillis,
                        expectedReturnDateMillis = expectedReturnDateMillis,
                        purpose = purpose.trim()
                    )
                )
                syncWithLaragon(borrower.googleUid)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Offline cache already committed
            }
        }
        return localResult
    }

    suspend fun approveLoan(transactionId: Long, laboranName: String): OperationResult<Unit> {
        val localResult = database.withTransaction {
            val tx = transactionDao.getTransactionById(transactionId)
                ?: return@withTransaction OperationResult.Error("Transaksi tidak ditemukan.")
            if (tx.status != LoanStatus.MENUNGGU_VERIFIKASI) {
                return@withTransaction OperationResult.Error("Pengajuan ini sudah diverifikasi sebelumnya.")
            }
            val item = itemDao.getItemById(tx.itemId)
                ?: return@withTransaction OperationResult.Error("Item tidak ditemukan.")
            if (item.availableStock < tx.quantity) {
                return@withTransaction OperationResult.Error(
                    "Stok ${item.name} tersisa ${item.availableStock} ${item.unit}. Tolak pengajuan jika stok tidak tersedia."
                )
            }
            transactionDao.updateTransaction(
                tx.copy(
                    status = LoanStatus.DISETUJUI,
                    verifiedBy = laboranName,
                    verifiedAtMillis = System.currentTimeMillis()
                )
            )
            OperationResult.Success(Unit, "Pengajuan ${tx.transactionCode} disetujui. Menunggu pengambilan di lab.")
        }

        if (localResult is OperationResult.Success) {
            pushLoanActionSilently(LoanActionRequest(action = "approve", transactionId = transactionId, actorName = laboranName))
        }
        return localResult
    }

    suspend fun rejectLoan(transactionId: Long, laboranName: String, reason: String): OperationResult<Unit> {
        if (reason.isBlank()) return OperationResult.Error("Alasan penolakan wajib diisi.")
        val localResult = database.withTransaction {
            val tx = transactionDao.getTransactionById(transactionId)
                ?: return@withTransaction OperationResult.Error("Transaksi tidak ditemukan.")
            if (tx.status != LoanStatus.MENUNGGU_VERIFIKASI) {
                return@withTransaction OperationResult.Error("Pengajuan ini tidak berada pada tahap verifikasi.")
            }
            transactionDao.updateTransaction(
                tx.copy(
                    status = LoanStatus.DITOLAK,
                    rejectionReason = reason.trim(),
                    verifiedBy = laboranName,
                    verifiedAtMillis = System.currentTimeMillis()
                )
            )
            OperationResult.Success(Unit, "Pengajuan ${tx.transactionCode} ditolak.")
        }

        if (localResult is OperationResult.Success) {
            pushLoanActionSilently(
                LoanActionRequest(action = "reject", transactionId = transactionId, actorName = laboranName, reason = reason.trim())
            )
        }
        return localResult
    }

    suspend fun recordPickup(transactionId: Long, laboranName: String): OperationResult<Unit> {
        val localResult = database.withTransaction {
            val tx = transactionDao.getTransactionById(transactionId)
                ?: return@withTransaction OperationResult.Error("Transaksi tidak ditemukan.")
            if (tx.status != LoanStatus.DISETUJUI) {
                return@withTransaction OperationResult.Error("Pengambilan hanya dapat dicatat untuk pengajuan yang disetujui.")
            }
            val item = itemDao.getItemById(tx.itemId)
                ?: return@withTransaction OperationResult.Error("Item tidak ditemukan.")
            if (item.availableStock < tx.quantity) {
                return@withTransaction OperationResult.Error(
                    "Stok saat ini tidak mencukupi (${item.availableStock} ${item.unit})."
                )
            }

            val now = System.currentTimeMillis()
            if (tx.itemCategory == ItemCategory.BAHAN) {
                itemDao.updateItem(
                    item.copy(
                        totalStock = (item.totalStock - tx.quantity).coerceAtLeast(0),
                        availableStock = (item.availableStock - tx.quantity).coerceAtLeast(0)
                    )
                )
                transactionDao.updateTransaction(
                    tx.copy(
                        status = LoanStatus.SELESAI,
                        pickedUpRecordedBy = laboranName,
                        pickedUpAtMillis = now,
                        actualReturnDateMillis = now,
                        returnCondition = ReturnCondition.HABIS_PAKAI,
                        conditionNote = "Bahan habis pakai digunakan (${tx.quantity} ${tx.itemUnit}), stok otomatis berkurang.",
                        inspectedBy = laboranName
                    )
                )
                OperationResult.Success(
                    Unit,
                    "Pengambilan bahan dicatat. Stok ${item.name} otomatis berkurang ${tx.quantity} ${item.unit}."
                )
            } else {
                itemDao.updateItem(
                    item.copy(availableStock = (item.availableStock - tx.quantity).coerceAtLeast(0))
                )
                transactionDao.updateTransaction(
                    tx.copy(
                        status = LoanStatus.DIGUNAKAN,
                        pickedUpRecordedBy = laboranName,
                        pickedUpAtMillis = now
                    )
                )
                OperationResult.Success(
                    Unit,
                    "Pengambilan alat dicatat. Status berubah menjadi Sedang Digunakan."
                )
            }
        }

        if (localResult is OperationResult.Success) {
            pushLoanActionSilently(LoanActionRequest(action = "pickup", transactionId = transactionId, actorName = laboranName))
        }
        return localResult
    }

    suspend fun recordReturn(
        transactionId: Long,
        laboranName: String,
        condition: ReturnCondition,
        note: String
    ): OperationResult<Unit> {
        if (condition != ReturnCondition.BAIK && note.isBlank()) {
            return OperationResult.Error("Catatan kondisi wajib diisi untuk alat rusak atau hilang.")
        }
        val localResult = database.withTransaction {
            val tx = transactionDao.getTransactionById(transactionId)
                ?: return@withTransaction OperationResult.Error("Transaksi tidak ditemukan.")
            if (tx.itemCategory != ItemCategory.ALAT || tx.status != LoanStatus.DIGUNAKAN) {
                return@withTransaction OperationResult.Error("Pengembalian hanya berlaku untuk alat yang sedang digunakan.")
            }
            val item = itemDao.getItemById(tx.itemId)
                ?: return@withTransaction OperationResult.Error("Item tidak ditemukan.")

            val updatedItem = when (condition) {
                ReturnCondition.BAIK -> item.copy(
                    availableStock = (item.availableStock + tx.quantity).coerceAtMost(item.totalStock)
                )
                ReturnCondition.RUSAK -> item.copy(damagedCount = item.damagedCount + tx.quantity)
                ReturnCondition.HILANG -> item.copy(lostCount = item.lostCount + tx.quantity)
                else -> return@withTransaction OperationResult.Error("Kondisi pengembalian tidak valid.")
            }

            itemDao.updateItem(updatedItem)
            transactionDao.updateTransaction(
                tx.copy(
                    status = LoanStatus.SELESAI,
                    actualReturnDateMillis = System.currentTimeMillis(),
                    returnCondition = condition,
                    conditionNote = note.trim().ifBlank { "Alat dikembalikan dalam kondisi baik." },
                    inspectedBy = laboranName
                )
            )
            val msg = when (condition) {
                ReturnCondition.BAIK -> "Alat dikembalikan dalam kondisi baik. Stok kembali tersedia."
                ReturnCondition.RUSAK -> "Kerusakan alat berhasil dicatat dalam sistem."
                ReturnCondition.HILANG -> "Kehilangan alat berhasil dicatat dalam sistem."
                else -> "Pengembalian dicatat."
            }
            OperationResult.Success(Unit, msg)
        }

        if (localResult is OperationResult.Success) {
            pushLoanActionSilently(
                LoanActionRequest(
                    action = "return_alat",
                    transactionId = transactionId,
                    actorName = laboranName,
                    returnCondition = condition.name,
                    conditionNote = note.trim()
                )
            )
        }
        return localResult
    }

    suspend fun saveItem(item: LabItemEntity): OperationResult<Unit> {
        if (item.name.isBlank() || item.code.isBlank()) {
            return OperationResult.Error("Kode dan nama item wajib diisi.")
        }
        if (item.totalStock < 0 || item.availableStock < 0 || item.availableStock > item.totalStock) {
            return OperationResult.Error("Nilai stok tidak valid.")
        }
        itemDao.insertItem(item)
        try {
            apiService.saveItem(
                RemoteItemDto(
                    id = item.id,
                    code = item.code,
                    name = item.name,
                    specification = item.specification,
                    category = item.category.name,
                    unit = item.unit,
                    totalStock = item.totalStock,
                    availableStock = item.availableStock,
                    damagedCount = item.damagedCount,
                    lostCount = item.lostCount,
                    location = item.location,
                    imageKey = item.imageKey
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Saved locally
        }
        return OperationResult.Success(Unit, "Data ${item.name} berhasil disimpan.")
    }

    suspend fun deleteItem(itemId: Long): OperationResult<Unit> {
        itemDao.deleteItemById(itemId)
        try {
            apiService.deleteItem(itemId)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Deleted locally
        }
        return OperationResult.Success(Unit, "Item dihapus dari katalog.")
    }

    private suspend fun pushLoanActionSilently(request: LoanActionRequest) {
        try {
            apiService.performLoanAction(request)
            _laragonState.value = LaragonConnectionState.Connected(laragonBaseUrl, "db_lab_trpl")
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Local Room transaction remains consistent
        }
    }

    private fun RemoteUserDto.toEntity(passwordHash: String = "") = UserEntity(
        googleUid = googleUid,
        email = email,
        fullName = fullName,
        identityNumber = identityNumber,
        role = UserRole.entries.firstOrNull { it.name == role } ?: UserRole.MAHASISWA,
        campusName = campusName.ifBlank { CampusSessionStore.DEFAULT_CAMPUS },
        username = username ?: "",
        passwordHash = passwordHash,
        photoUrl = photoUrl
    )

    private fun RemoteItemDto.toEntity() = LabItemEntity(
        id = id,
        code = code,
        name = name,
        specification = specification,
        category = ItemCategory.entries.firstOrNull { it.name == category } ?: ItemCategory.ALAT,
        unit = unit,
        totalStock = totalStock,
        availableStock = availableStock,
        damagedCount = damagedCount,
        lostCount = lostCount,
        location = location,
        imageKey = imageKey
    )

    private fun RemoteLoanDto.toEntity() = LoanTransactionEntity(
        id = id,
        transactionCode = transactionCode,
        itemId = itemId,
        itemCode = itemCode,
        itemName = itemName,
        itemCategory = ItemCategory.entries.firstOrNull { it.name == itemCategory } ?: ItemCategory.ALAT,
        itemUnit = itemUnit,
        itemImageKey = LabSeedData.trplCatalogItems.firstOrNull { it.id == itemId }?.imageKey
            ?: "img_item_%02d".format(itemId.coerceIn(1, 48)),
        borrowerUid = borrowerUid,
        borrowerEmail = borrowerEmail,
        borrowerName = borrowerName,
        borrowerIdentity = borrowerIdentity,
        borrowerRole = UserRole.entries.firstOrNull { it.name == borrowerRole } ?: UserRole.MAHASISWA,
        quantity = quantity,
        borrowDateMillis = borrowDateMillis,
        expectedReturnDateMillis = expectedReturnDateMillis,
        actualReturnDateMillis = actualReturnDateMillis,
        purpose = purpose,
        status = LoanStatus.entries.firstOrNull { it.name == status } ?: LoanStatus.MENUNGGU_VERIFIKASI,
        rejectionReason = rejectionReason,
        verifiedBy = verifiedBy,
        verifiedAtMillis = verifiedAtMillis,
        pickedUpRecordedBy = pickedUpRecordedBy,
        pickedUpAtMillis = pickedUpAtMillis,
        returnCondition = ReturnCondition.entries.firstOrNull { it.name == returnCondition } ?: ReturnCondition.BELUM_DIKEMBALIKAN,
        conditionNote = conditionNote,
        inspectedBy = inspectedBy,
        createdAtMillis = createdAtMillis
    )
}
