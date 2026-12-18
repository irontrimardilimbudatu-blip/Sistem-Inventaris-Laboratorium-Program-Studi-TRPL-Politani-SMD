package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ItemCategory
import com.example.data.model.LabItemEntity
import com.example.data.model.LoanStatus
import com.example.data.model.LoanTransactionEntity
import com.example.data.model.UserEntity
import com.example.data.model.UserRole
import com.example.ui.components.CategoryBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ItemThumbnail
import com.example.ui.components.LoanLetterPrintDialog
import com.example.ui.components.LoanStatusBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.LabStatusColors
import com.example.util.DateFormatter

@Composable
fun BorrowingScreen(
    currentUser: UserEntity,
    items: List<LabItemEntity>,
    transactions: List<LoanTransactionEntity>,
    onOpenNewLoan: () -> Unit,
    onApprove: (Long) -> Unit,
    onReject: (Long, String) -> Unit,
    onRecordPickup: (Long) -> Unit
) {
    var statusFilter by rememberSaveable { mutableStateOf("AKTIF") } // AKTIF, MENUNGGU, DISETUJUI, DITOLAK, SEMUA
    var rejectingTx by remember { mutableStateOf<LoanTransactionEntity?>(null) }
    var printingTx by remember { mutableStateOf<LoanTransactionEntity?>(null) }

    val roleScopedTransactions = remember(transactions, currentUser) {
        if (currentUser.role == UserRole.MAHASISWA || currentUser.role == UserRole.DOSEN) {
            transactions.filter { it.borrowerUid == currentUser.googleUid }
        } else {
            transactions
        }
    }

    val filtered = remember(roleScopedTransactions, statusFilter) {
        when (statusFilter) {
            "AKTIF" -> roleScopedTransactions.filter {
                it.status == LoanStatus.MENUNGGU_VERIFIKASI || it.status == LoanStatus.DISETUJUI
            }
            "MENUNGGU" -> roleScopedTransactions.filter { it.status == LoanStatus.MENUNGGU_VERIFIKASI }
            "DISETUJUI" -> roleScopedTransactions.filter { it.status == LoanStatus.DISETUJUI }
            "DITOLAK" -> roleScopedTransactions.filter { it.status == LoanStatus.DITOLAK }
            else -> roleScopedTransactions
        }
    }

    val itemsById = remember(items) { items.associateBy { it.id } }

    Scaffold(
        floatingActionButton = {
            if (currentUser.role == UserRole.MAHASISWA || currentUser.role == UserRole.DOSEN) {
                ExtendedFloatingActionButton(
                    onClick = onOpenNewLoan,
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Ajukan Pinjam") },
                    modifier = Modifier.testTag("fab_new_loan")
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = statusFilter == "AKTIF",
                    onClick = { statusFilter = "AKTIF" },
                    label = { Text("Perlu Proses") }
                )
                FilterChip(
                    selected = statusFilter == "MENUNGGU",
                    onClick = { statusFilter = "MENUNGGU" },
                    label = { Text("Menunggu (${roleScopedTransactions.count { it.status == LoanStatus.MENUNGGU_VERIFIKASI }})") }
                )
                FilterChip(
                    selected = statusFilter == "DISETUJUI",
                    onClick = { statusFilter = "DISETUJUI" },
                    label = { Text("Siap Diambil (${roleScopedTransactions.count { it.status == LoanStatus.DISETUJUI }})") }
                )
                FilterChip(
                    selected = statusFilter == "DITOLAK",
                    onClick = { statusFilter = "DITOLAK" },
                    label = { Text("Ditolak") }
                )
                FilterChip(
                    selected = statusFilter == "SEMUA",
                    onClick = { statusFilter = "SEMUA" },
                    label = { Text("Semua") }
                )
            }

            if (filtered.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Filled.FactCheck,
                    title = "Belum Ada Pengajuan",
                    subtitle = if (currentUser.role == UserRole.LABORAN) {
                        "Tidak ada pengajuan yang perlu diverifikasi atau dicatat pengambilannya pada filter ini."
                    } else {
                        "Tekan tombol Ajukan Pinjam untuk membuat permohonan peminjaman alat atau bahan."
                    }
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filtered, key = { it.id }) { tx ->
                        val liveStock = itemsById[tx.itemId]?.availableStock
                        BorrowingRequestCard(
                            tx = tx,
                            liveAvailableStock = liveStock,
                            isLaboran = currentUser.role == UserRole.LABORAN,
                            onApprove = { onApprove(tx.id) },
                            onReject = { rejectingTx = tx },
                            onRecordPickup = { onRecordPickup(tx.id) },
                            onPrintLetter = { printingTx = tx }
                        )
                    }
                }
            }
        }
    }

    rejectingTx?.let { tx ->
        RejectReasonDialog(
            transactionCode = tx.transactionCode,
            itemName = tx.itemName,
            onDismiss = { rejectingTx = null },
            onConfirm = { reason ->
                onReject(tx.id, reason)
                rejectingTx = null
            }
        )
    }

    printingTx?.let { tx ->
        LoanLetterPrintDialog(
            transaction = tx,
            campusName = currentUser.campusName,
            onDismiss = { printingTx = null }
        )
    }
}

@Composable
private fun BorrowingRequestCard(
    tx: LoanTransactionEntity,
    liveAvailableStock: Int?,
    isLaboran: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onRecordPickup: () -> Unit,
    onPrintLetter: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(
                        text = tx.transactionCode,
                        backgroundColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    CategoryBadge(category = tx.itemCategory)
                }
                LoanStatusBadge(status = tx.status)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ItemThumbnail(
                    imageKey = tx.itemImageKey,
                    contentDescription = tx.itemName,
                    size = 56.dp
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = tx.itemName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Jumlah: ${tx.quantity} ${tx.itemUnit}  •  Peminjam: ${tx.borrowerName} (${tx.borrowerRole.displayName})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Keperluan: ${tx.purpose}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    val returnInfo = if (tx.itemCategory == ItemCategory.ALAT) {
                        "Kembali: ${DateFormatter.formatDate(tx.expectedReturnDateMillis)}"
                    } else {
                        "Bahan Habis Pakai (Tidak perlu kembali)"
                    }
                    Text(
                        text = "Pinjam: ${DateFormatter.formatDate(tx.borrowDateMillis)}  •  $returnInfo",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (tx.status == LoanStatus.DITOLAK && !tx.rejectionReason.isNullOrBlank()) {
                Surface(
                    color = LabStatusColors.RejectedBg,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Alasan Penolakan: ${tx.rejectionReason}",
                        style = MaterialTheme.typography.bodySmall,
                        color = LabStatusColors.RejectedFg,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (tx.status == LoanStatus.DISETUJUI && !isLaboran) {
                Surface(
                    color = LabStatusColors.ApprovedBg,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Disetujui oleh ${tx.verifiedBy ?: "Laboran"}. Silakan mengambil item langsung di Laboratorium TRPL.",
                        style = MaterialTheme.typography.bodySmall,
                        color = LabStatusColors.ApprovedFg,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (isLaboran && (tx.status == LoanStatus.MENUNGGU_VERIFIKASI || tx.status == LoanStatus.DISETUJUI)) {
                HorizontalDivider()
                if (liveAvailableStock != null) {
                    Text(
                        text = "Cek Ketersediaan Lab: Tersedia $liveAvailableStock ${tx.itemUnit}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (liveAvailableStock >= tx.quantity) LabStatusColors.ApprovedFg else LabStatusColors.RejectedFg
                    )
                }

                when (tx.status) {
                    LoanStatus.MENUNGGU_VERIFIKASI -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onReject,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = LabStatusColors.RejectedFg),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("reject_button_${tx.transactionCode}")
                            ) {
                                Icon(Icons.Filled.Cancel, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Tolak")
                            }
                            Button(
                                onClick = onApprove,
                                enabled = (liveAvailableStock ?: 0) >= tx.quantity,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("approve_button_${tx.transactionCode}")
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Setujui")
                            }
                        }
                    }
                    LoanStatus.DISETUJUI -> {
                        Button(
                            onClick = onRecordPickup,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pickup_button_${tx.transactionCode}")
                        ) {
                            Icon(Icons.Filled.Inventory2, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (tx.itemCategory == ItemCategory.BAHAN) {
                                    "Catat Pengambilan (Stok Otomatis Berkurang)"
                                } else {
                                    "Catat Pengambilan Alat di Lab"
                                }
                            )
                        }
                    }
                    else -> Unit
                }
            }

            if (tx.status != LoanStatus.DITOLAK) {
                OutlinedButton(
                    onClick = onPrintLetter,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("print_loan_letter_${tx.transactionCode}")
                ) {
                    Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Cetak Surat Peminjaman (PDF)")
                }
            }
        }
    }
}

@Composable
private fun RejectReasonDialog(
    transactionCode: String,
    itemName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var reason by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tolak Pengajuan $transactionCode") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Masukkan alasan penolakan untuk $itemName:",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = {
                        reason = it
                        showError = false
                    },
                    label = { Text("Alasan Penolakan") },
                    placeholder = { Text("Misal: Stok alat sedang digunakan kelas lain / tidak tersedia") },
                    minLines = 2,
                    isError = showError,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reject_reason_input")
                )
                if (showError) {
                    Text(
                        text = "Alasan penolakan wajib diisi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (reason.isBlank()) {
                        showError = true
                    } else {
                        onConfirm(reason)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = LabStatusColors.RejectedFg)
            ) {
                Text("Kirim Penolakan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
