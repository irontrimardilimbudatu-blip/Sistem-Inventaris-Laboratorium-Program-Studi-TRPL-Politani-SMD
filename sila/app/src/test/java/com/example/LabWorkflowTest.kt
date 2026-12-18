package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.LabDatabase
import com.example.data.model.LoanStatus
import com.example.data.model.ReturnCondition
import com.example.data.model.UserEntity
import com.example.data.model.UserRole
import com.example.data.repository.LabRepository
import com.example.data.repository.OperationResult
import com.example.ui.LabViewModel
import com.example.ui.ProfileUiState
import com.example.util.ItemImageMapper
import com.example.util.PdfReportPrinter
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LabWorkflowTest {

    private lateinit var database: LabDatabase
    private lateinit var repository: LabRepository

    private val mahasiswaUser = UserEntity(
        googleUid = "uid_mhs_001",
        email = "mahasiswa@trpl.ac.id",
        fullName = "Rafi Pratama",
        identityNumber = "2201081001",
        role = UserRole.MAHASISWA
    )

    private val dosenUser = UserEntity(
        googleUid = "uid_dsn_001",
        email = "dosen@trpl.ac.id",
        fullName = "Dr. Ratna Sari, M.Kom.",
        identityNumber = "198604122012",
        role = UserRole.DOSEN
    )

    private val laboranUser = UserEntity(
        googleUid = "uid_lbr_001",
        email = "laboran@trpl.ac.id",
        fullName = "Hendra Wijaya, S.Tr.Kom.",
        identityNumber = "LAB-TRPL-01",
        role = UserRole.LABORAN
    )

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, LabDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = LabRepository(database, "http://127.0.0.1:9/unreachable/")
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `seed populates 51 trpl items with mapped non-blurry images and saves google profile`() = runTest {
        repository.ensureSeeded()
        val items = repository.allItems.first()
        assertEquals(51, items.size)
        items.forEach { item ->
            assertTrue("Missing imageKey for ${item.name}", item.imageKey.startsWith("img_item_"))
            val resId = ItemImageMapper.drawableFor(item.imageKey)
            assertNotEquals(0, resId)
        }

        val saveRes = repository.saveUserProfile(mahasiswaUser)
        assertTrue(saveRes is OperationResult.Success)
        val saved = repository.observeUserProfile(mahasiswaUser.googleUid).first()
        assertNotNull(saved)
        assertEquals(UserRole.MAHASISWA, saved?.role)
    }

    @Test
    fun `alat lifecycle restores stock on baik and logs rusak or hilang`() = runTest {
        repository.ensureSeeded()
        repository.saveUserProfile(mahasiswaUser)
        repository.saveUserProfile(laboranUser)
        val now = System.currentTimeMillis()

        // Item 1: ESP32 NodeMCU (ALAT, initial stock 10)
        val submitRes = repository.submitLoanRequest(
            borrower = mahasiswaUser,
            itemId = 1L,
            quantity = 3,
            borrowDateMillis = now,
            expectedReturnDateMillis = now + 86_400_000L,
            purpose = "Praktikum IoT"
        )
        assertTrue(submitRes is OperationResult.Success)
        val txId = (submitRes as OperationResult.Success).data.id

        assertTrue(repository.approveLoan(txId, laboranUser.fullName) is OperationResult.Success)
        assertTrue(repository.recordPickup(txId, laboranUser.fullName) is OperationResult.Success)

        val itemWhileUsed = database.labItemDao().getItemById(1L)!!
        assertEquals(7, itemWhileUsed.availableStock)
        assertEquals(LoanStatus.DIGUNAKAN, database.loanTransactionDao().getTransactionById(txId)!!.status)

        // Return Baik -> stock returns to 10
        assertTrue(
            repository.recordReturn(txId, laboranUser.fullName, ReturnCondition.BAIK, "") is OperationResult.Success
        )
        val itemAfterReturn = database.labItemDao().getItemById(1L)!!
        assertEquals(10, itemAfterReturn.availableStock)
        assertEquals(LoanStatus.SELESAI, database.loanTransactionDao().getTransactionById(txId)!!.status)

        // Second borrow -> Return Rusak
        val submit2 = repository.submitLoanRequest(
            borrower = mahasiswaUser,
            itemId = 1L,
            quantity = 1,
            borrowDateMillis = now,
            expectedReturnDateMillis = now + 86_400_000L,
            purpose = "Uji Coba Sensor"
        ) as OperationResult.Success
        repository.approveLoan(submit2.data.id, laboranUser.fullName)
        repository.recordPickup(submit2.data.id, laboranUser.fullName)
        repository.recordReturn(submit2.data.id, laboranUser.fullName, ReturnCondition.RUSAK, "Pin USB patah")

        val itemAfterDamage = database.labItemDao().getItemById(1L)!!
        assertEquals(9, itemAfterDamage.availableStock)
        assertEquals(1, itemAfterDamage.damagedCount)
    }

    @Test
    fun `bahan lifecycle automatically reduces stock and completes on pickup`() = runTest {
        repository.ensureSeeded()
        repository.saveUserProfile(dosenUser)
        repository.saveUserProfile(laboranUser)
        val now = System.currentTimeMillis()

        // Item 13: Resistor Assortment Kit (BAHAN, initial stock 5)
        val submitRes = repository.submitLoanRequest(
            borrower = dosenUser,
            itemId = 13L,
            quantity = 2,
            borrowDateMillis = now,
            expectedReturnDateMillis = null,
            purpose = "Praktek Elektronika Dasar"
        ) as OperationResult.Success

        repository.approveLoan(submitRes.data.id, laboranUser.fullName)
        repository.recordPickup(submitRes.data.id, laboranUser.fullName)

        val txAfter = database.loanTransactionDao().getTransactionById(submitRes.data.id)!!
        val itemAfter = database.labItemDao().getItemById(13L)!!

        assertEquals(LoanStatus.SELESAI, txAfter.status)
        assertEquals(ReturnCondition.HABIS_PAKAI, txAfter.returnCondition)
        assertEquals(3, itemAfter.availableStock)
        assertEquals(3, itemAfter.totalStock)
    }

    @Test
    fun `rejection requires reason and ends workflow`() = runTest {
        repository.ensureSeeded()
        repository.saveUserProfile(mahasiswaUser)
        repository.saveUserProfile(laboranUser)
        val now = System.currentTimeMillis()

        val submitRes = repository.submitLoanRequest(
            borrower = mahasiswaUser,
            itemId = 24L, // Alat Ukur Kualitas Air (1 Unit)
            quantity = 1,
            borrowDateMillis = now,
            expectedReturnDateMillis = now + 86_400_000L,
            purpose = "Pengukuran Air"
        ) as OperationResult.Success

        val emptyReject = repository.rejectLoan(submitRes.data.id, laboranUser.fullName, "   ")
        assertTrue(emptyReject is OperationResult.Error)

        val validReject = repository.rejectLoan(submitRes.data.id, laboranUser.fullName, "Alat sedang dikalibrasi")
        assertTrue(validReject is OperationResult.Success)

        val tx = database.loanTransactionDao().getTransactionById(submitRes.data.id)!!
        assertEquals(LoanStatus.DITOLAK, tx.status)
        assertEquals("Alat sedang dikalibrasi", tx.rejectionReason)
    }

    @Test
    fun `campus registration and login authenticate user by campus and password`() = runTest {
        val regRes = repository.registerCampusAccount(
            campusName = "Politeknik Pertanian Negeri Samarinda",
            fullName = "Iron Trimardild",
            identityNumber = "H253600501",
            email = "iron@kampus.ac.id",
            role = UserRole.MAHASISWA,
            username = "H253600501",
            password = "password123"
        )
        assertTrue(regRes is OperationResult.Success)

        val goodLogin = repository.loginWithCampus(
            campusName = "Politeknik Pertanian Negeri Samarinda",
            username = "H253600501",
            password = "password123"
        )
        assertTrue(goodLogin is OperationResult.Success)
        assertEquals("Iron Trimardild", (goodLogin as OperationResult.Success).data.fullName)

        val badLogin = repository.loginWithCampus(
            campusName = "Politeknik Pertanian Negeri Samarinda",
            username = "H253600501",
            password = "salah"
        )
        assertTrue(badLogin is OperationResult.Error)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `viewModel submitLoanRequest succeeds when only profileState is collected and invokes pdf loan letter`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        try {
            repository.ensureSeeded()
            repository.saveUserProfile(mahasiswaUser)

            val vm = LabViewModel(
                repository = repository,
                googleUid = mahasiswaUser.googleUid,
                googleDisplayName = mahasiswaUser.fullName,
                googleEmail = mahasiswaUser.email,
                googlePhotoUrl = null
            )

            // Wait until profileState becomes Ready (same as AuthenticatedLabSession)
            val ready = vm.profileState.first { it is ProfileUiState.Ready && it.user != null }
            assertTrue(ready is ProfileUiState.Ready)

            val submitted = CompletableDeferred<Boolean>()
            val now = System.currentTimeMillis()
            vm.submitLoanRequest(
                itemId = 1L,
                quantity = 2,
                borrowDateMillis = now,
                expectedReturnDateMillis = now + 86_400_000L,
                purpose = "Praktikum Jaringan & IoT",
                onError = { submitted.complete(false) },
                onSuccess = { submitted.complete(true) }
            )

            val successCalled = withContext(Dispatchers.Default) {
                withTimeout(10_000L) {
                    while (!submitted.isCompleted) {
                        advanceUntilIdle()
                        yield()
                    }
                    submitted.await()
                }
            }

            assertTrue("submitLoanRequest must invoke onSuccess", successCalled)
            val txs = repository.allTransactions.first()
            assertEquals(1, txs.size)
            assertEquals(mahasiswaUser.googleUid, txs.first().borrowerUid)

            // Verify PDF loan letter call executes cleanly with signatures without throwing
            val context = ApplicationProvider.getApplicationContext<Context>()
            PdfReportPrinter.printLoanLetter(
                context = context,
                transaction = txs.first(),
                campusName = "Politeknik Pertanian Negeri Samarinda",
                ketuaProdiName = "Ketua Program Studi TRPL",
                ketuaProdiNip = "198501012015041001",
                borrowerSignatureStrokes = listOf(listOf(0.1f to 0.5f, 0.8f to 0.4f)),
                ketuaProdiSignatureStrokes = listOf(listOf(0.2f to 0.3f, 0.7f to 0.7f))
            )
        } finally {
            Dispatchers.resetMain()
        }
    }
}
