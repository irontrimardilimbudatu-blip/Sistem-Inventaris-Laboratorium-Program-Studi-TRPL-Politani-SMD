package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.auth.CampusSessionStore
import com.example.data.local.LabDatabase
import com.example.data.model.ItemCategory
import com.example.data.model.LabItemEntity
import com.example.data.model.LoanTransactionEntity
import com.example.data.model.ReturnCondition
import com.example.data.model.UserEntity
import com.example.data.model.UserRole
import com.example.data.remote.LaragonConfigStore
import com.example.data.repository.LabRepository
import com.example.data.repository.LaragonConnectionState
import com.example.data.repository.OperationResult
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ProfileUiState {
    data object Loading : ProfileUiState
    data class Ready(val user: UserEntity?) : ProfileUiState
}

class LabViewModel(
    private val repository: LabRepository,
    private val googleUid: String,
    val googleDisplayName: String,
    val googleEmail: String,
    val googlePhotoUrl: String?
) : ViewModel() {

    val userProfile: StateFlow<UserEntity?> = repository.observeUserProfile(googleUid)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val profileState: StateFlow<ProfileUiState> = userProfile
        .map<UserEntity?, ProfileUiState> { ProfileUiState.Ready(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ProfileUiState.Loading)

    val allItems: StateFlow<List<LabItemEntity>> = repository.allItems
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val allTransactions: StateFlow<List<LoanTransactionEntity>> = repository.allTransactions
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val laragonState: StateFlow<LaragonConnectionState> = repository.laragonState

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            repository.syncWithLaragon(googleUid)
        }
    }

    private suspend fun resolveActiveUser(): UserEntity? {
        return userProfile.value
            ?: (profileState.value as? ProfileUiState.Ready)?.user
            ?: repository.getUserByUid(googleUid)
    }

    fun getCurrentLaragonUrl(): String = repository.getCurrentLaragonUrl()

    fun saveAndTestLaragonUrl(context: Context, newUrl: String) {
        viewModelScope.launch {
            val saved = repository.updateLaragonBaseUrl(context, newUrl)
            when (val res = repository.syncWithLaragon(googleUid)) {
                is OperationResult.Success -> _snackbarEvents.emit(res.message)
                is OperationResult.Error -> _snackbarEvents.emit("URL disimpan ($saved). ${res.message}")
            }
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            when (val res = repository.syncWithLaragon(googleUid)) {
                is OperationResult.Success -> _snackbarEvents.emit(res.message)
                is OperationResult.Error -> _snackbarEvents.emit(res.message)
            }
        }
    }

    fun saveUserRoleProfile(
        fullName: String,
        identityNumber: String,
        campusName: String,
        role: UserRole
    ) {
        viewModelScope.launch {
            val existing = resolveActiveUser()
            val entity = UserEntity(
                googleUid = googleUid,
                email = existing?.email ?: googleEmail,
                fullName = fullName.trim().ifBlank { existing?.fullName ?: googleDisplayName.ifBlank { googleEmail } },
                identityNumber = identityNumber.trim().ifBlank { "-" },
                role = role,
                campusName = campusName.trim().ifBlank { existing?.campusName ?: CampusSessionStore.DEFAULT_CAMPUS },
                username = existing?.username ?: "",
                passwordHash = existing?.passwordHash ?: "",
                photoUrl = existing?.photoUrl ?: googlePhotoUrl
            )
            when (val res = repository.saveUserProfile(entity)) {
                is OperationResult.Success -> _snackbarEvents.emit(res.message)
                is OperationResult.Error -> _snackbarEvents.emit(res.message)
            }
        }
    }

    fun submitLoanRequest(
        itemId: Long,
        quantity: Int,
        borrowDateMillis: Long,
        expectedReturnDateMillis: Long?,
        purpose: String,
        onError: (String) -> Unit = {},
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val user = resolveActiveUser()
            if (user == null) {
                val msg = "Profil pengguna belum termuat. Silakan pilih peran Anda terlebih dahulu."
                onError(msg)
                _snackbarEvents.emit(msg)
                return@launch
            }
            when (val res = repository.submitLoanRequest(
                borrower = user,
                itemId = itemId,
                quantity = quantity,
                borrowDateMillis = borrowDateMillis,
                expectedReturnDateMillis = expectedReturnDateMillis,
                purpose = purpose
            )) {
                is OperationResult.Success -> {
                    _snackbarEvents.emit(res.message)
                    onSuccess()
                }
                is OperationResult.Error -> {
                    onError(res.message)
                    _snackbarEvents.emit(res.message)
                }
            }
        }
    }

    fun approveLoan(transactionId: Long) {
        viewModelScope.launch {
            val user = resolveActiveUser()
            if (user == null) {
                _snackbarEvents.emit("Profil laboran belum termuat.")
                return@launch
            }
            when (val res = repository.approveLoan(transactionId, user.fullName)) {
                is OperationResult.Success -> _snackbarEvents.emit(res.message)
                is OperationResult.Error -> _snackbarEvents.emit(res.message)
            }
        }
    }

    fun rejectLoan(transactionId: Long, reason: String) {
        viewModelScope.launch {
            val user = resolveActiveUser()
            if (user == null) {
                _snackbarEvents.emit("Profil laboran belum termuat.")
                return@launch
            }
            when (val res = repository.rejectLoan(transactionId, user.fullName, reason)) {
                is OperationResult.Success -> _snackbarEvents.emit(res.message)
                is OperationResult.Error -> _snackbarEvents.emit(res.message)
            }
        }
    }

    fun recordPickup(transactionId: Long) {
        viewModelScope.launch {
            val user = resolveActiveUser()
            if (user == null) {
                _snackbarEvents.emit("Profil laboran belum termuat.")
                return@launch
            }
            when (val res = repository.recordPickup(transactionId, user.fullName)) {
                is OperationResult.Success -> _snackbarEvents.emit(res.message)
                is OperationResult.Error -> _snackbarEvents.emit(res.message)
            }
        }
    }

    fun recordReturn(transactionId: Long, condition: ReturnCondition, note: String) {
        viewModelScope.launch {
            val user = resolveActiveUser()
            if (user == null) {
                _snackbarEvents.emit("Profil laboran belum termuat.")
                return@launch
            }
            when (val res = repository.recordReturn(transactionId, user.fullName, condition, note)) {
                is OperationResult.Success -> _snackbarEvents.emit(res.message)
                is OperationResult.Error -> _snackbarEvents.emit(res.message)
            }
        }
    }

    fun saveItem(
        existingId: Long = 0,
        code: String,
        name: String,
        specification: String,
        category: ItemCategory,
        unit: String,
        totalStock: Int,
        availableStock: Int,
        location: String,
        damagedCount: Int = 0,
        lostCount: Int = 0,
        imageKey: String = "img_item_01"
    ) {
        viewModelScope.launch {
            val item = LabItemEntity(
                id = existingId,
                code = code.trim(),
                name = name.trim(),
                specification = specification.trim(),
                category = category,
                unit = unit.trim().ifBlank { "Unit" },
                totalStock = totalStock,
                availableStock = availableStock,
                damagedCount = damagedCount,
                lostCount = lostCount,
                location = location.trim().ifBlank { "Lab TRPL" },
                imageKey = imageKey
            )
            when (val res = repository.saveItem(item)) {
                is OperationResult.Success -> _snackbarEvents.emit(res.message)
                is OperationResult.Error -> _snackbarEvents.emit(res.message)
            }
        }
    }

    fun deleteItem(itemId: Long) {
        viewModelScope.launch {
            when (val res = repository.deleteItem(itemId)) {
                is OperationResult.Success -> _snackbarEvents.emit(res.message)
                is OperationResult.Error -> _snackbarEvents.emit(res.message)
            }
        }
    }

    companion object {
        fun createForGoogle(appContext: Context, firebaseUser: FirebaseUser): LabViewModel {
            val db = LabDatabase.getInstance(appContext)
            val laragonUrl = LaragonConfigStore.getBaseUrl(appContext)
            val repo = LabRepository(db, laragonUrl)
            return LabViewModel(
                repository = repo,
                googleUid = firebaseUser.uid,
                googleDisplayName = firebaseUser.displayName ?: "Pengguna SILA",
                googleEmail = firebaseUser.email ?: "",
                googlePhotoUrl = firebaseUser.photoUrl?.toString()
            )
        }

        fun createForCampus(appContext: Context, campusUid: String): LabViewModel {
            val db = LabDatabase.getInstance(appContext)
            val laragonUrl = LaragonConfigStore.getBaseUrl(appContext)
            val repo = LabRepository(db, laragonUrl)
            return LabViewModel(
                repository = repo,
                googleUid = campusUid,
                googleDisplayName = "Pengguna Kampus",
                googleEmail = "",
                googlePhotoUrl = null
            )
        }
    }
}
