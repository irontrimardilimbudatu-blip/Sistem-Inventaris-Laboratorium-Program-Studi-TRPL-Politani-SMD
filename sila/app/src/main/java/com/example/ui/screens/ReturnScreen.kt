package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AssignmentReturn
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ItemCategory
import com.example.data.model.LoanStatus
import com.example.data.model.LoanTransactionEntity
import com.example.data.model.ReturnCondition
import com.example.data.model.UserEntity
import com.example.data.model.UserRole
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ItemThumbnail
import com.example.ui.components.LoanStatusBadge
import com.example.ui.components.ReturnConditionBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.LabStatusColors
import com.example.util.DateFormatter

@Composable
fun ReturnScreen(
    currentUser: UserEntity,
    transactions: List<LoanTransactionEntity>,
    onInspectReturn: (Long, ReturnCondition, String) -> Unit
) {
    var selectedTab by rememberSaveable { mutableStateOf("DIGUNAKAN") } // DIGUNAKAN, SELESAI
    var inspectingTx by remember { mutableStateOf<LoanTransactionEntity?>(null) }

    val scopedAlatTransactions = remember(transactions, currentUser) {
        val base = transactions.filter { it.itemCategory == ItemCategory.ALAT }
        if (currentUser.role == UserRole.MAHASISWA || currentUser.role == UserRole.DOSEN) {
            base.filter { it.borrowerUid == currentUser.googleUid }
        } else {
            base
        }
    }

    val filtered = remember(scopedAlatTransactions, selectedTab) {
        when (selectedTab) {
            "DIGUNAKAN" -> scopedAlatTransactions.filter { it.status == LoanStatus.DIGUNAKAN }
            else -> scopedAlatTransactions.filter {
                it.status == LoanStatus.SELESAI && it.returnCondition != ReturnCondition.BELUM_DIKEMBALIKAN
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedTab == "DIGUNAKAN",
                onClick = { selectedTab = "DIGUNAKAN" },
                label = {
                    Text("Sedang Dipinjam (${scopedAlatTransactions.count { it.status == LoanStatus.DIGUNAKAN }})")
                }
            )
            FilterChip(
                selected = selectedTab == "SELESAI",
                onClick = { selectedTab = "SELESAI" },
                label = { Text("Sudah Dikembalikan") }
            )
        }

        if (filtered.isEmpty()) {
            EmptyStateView(
                icon = Icons.AutoMirrored.Filled.AssignmentReturn,
                title = if (selectedTab == "DIGUNAKAN") "Tidak Ada Alat Dipinjam" else "Belum Ada Pengembalian",
                subtitle = "Hanya item kategori Alat yang melalui proses pengembalian fisik dan pemeriksaan kondisi."
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filtered, key = { it.id }) { tx ->
                    ReturnTransactionCard(
                        tx = tx,
                        canInspect = currentUser.role == UserRole.LABORAN && tx.status == LoanStatus.DIGUNAKAN,
                        onInspectClick = { inspectingTx = tx }
                    )
                }
            }
        }
    }

    inspectingTx?.let { tx ->
        InspectReturnDialog(
            tx = tx,
            onDismiss = { inspectingTx = null },
            onConfirm = { condition, note ->
                onInspectReturn(tx.id, condition, note)
                inspectingTx = null
            }
        )
    }
}

@Composable
private fun ReturnTransactionCard(
    tx: LoanTransactionEntity,
    canInspect: Boolean,
    onInspectClick: () -> Unit
) {
    val isOverdue = tx.status == LoanStatus.DIGUNAKAN &&
        tx.expectedReturnDateMillis != null &&
        System.currentTimeMillis() > DateFormatter.endOfDay(tx.expectedReturnDateMillis)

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
                StatusPill(
                    text = tx.transactionCode,
                    backgroundColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (tx.status == LoanStatus.SELESAI) {
                    ReturnConditionBadge(condition = tx.returnCondition)
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (isOverdue) {
                            StatusPill(
                                text = "Lewat Batas",
                                backgroundColor = LabStatusColors.RejectedBg,
                                contentColor = LabStatusColors.RejectedFg
                            )
                        }
                        LoanStatusBadge(status = tx.status)
                    }
                }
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
                        text = "${tx.quantity} ${tx.itemUnit}  •  Peminjam: ${tx.borrowerName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = "Dipinjam: ${DateFormatter.formatDate(tx.borrowDateMillis)}  •  Batas Kembali: ${DateFormatter.formatDate(tx.expectedReturnDateMillis)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )

            if (tx.status == LoanStatus.SELESAI) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Dikembalikan: ${DateFormatter.formatDateTime(tx.actualReturnDateMillis)} • Diperiksa: ${tx.inspectedBy ?: "-"}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                        if (!tx.conditionNote.isNullOrBlank()) {
                            Text(
                                text = "Catatan: ${tx.conditionNote}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else if (canInspect) {
                HorizontalDivider()
                Button(
                    onClick = onInspectClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("inspect_return_button_${tx.transactionCode}")
                ) {
                    Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Periksa Kondisi & Catat Pengembalian")
                }
            } else {
                Surface(
                    color = LabStatusColors.InUseBg,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Kembalikan alat ke Laboratorium TRPL agar laboran dapat memeriksa kondisi dan menyelesaikan peminjaman.",
                        style = MaterialTheme.typography.bodySmall,
                        color = LabStatusColors.InUseFg,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun InspectReturnDialog(
    tx: LoanTransactionEntity,
    onDismiss: () -> Unit,
    onConfirm: (ReturnCondition, String) -> Unit
) {
    var selectedCondition by remember { mutableStateOf(ReturnCondition.BAIK) }
    var note by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    val options = listOf(
        Triple(
            ReturnCondition.BAIK,
            "Kondisi Baik",
            "Stok alat (${tx.quantity} ${tx.itemUnit}) otomatis kembali tersedia"
        ),
        Triple(
            ReturnCondition.RUSAK,
            "Rusak",
            "Kerusakan dicatat dalam sistem, tidak masuk stok siap pakai"
        ),
        Triple(
            ReturnCondition.HILANG,
            "Hilang",
            "Kehilangan dicatat dalam sistem"
        )
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Periksa Kondisi Alat") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${tx.itemName} (${tx.quantity} ${tx.itemUnit})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )

                options.forEach { (cond, label, desc) ->
                    val selected = selectedCondition == cond
                    val icon = when (cond) {
                        ReturnCondition.BAIK -> Icons.Filled.CheckCircle
                        ReturnCondition.RUSAK -> Icons.Filled.ReportProblem
                        else -> Icons.Filled.ErrorOutline
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                selectedCondition = cond
                                showError = false
                            }
                            .testTag("condition_option_${cond.name}")
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = {
                                    selectedCondition = cond
                                    showError = false
                                }
                            )
                            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(label, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    desc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = {
                        note = it
                        showError = false
                    },
                    label = {
                        Text(
                            if (selectedCondition == ReturnCondition.BAIK) {
                                "Catatan (Opsional)"
                            } else {
                                "Catatan Kerusakan / Kehilangan (Wajib)"
                            }
                        )
                    },
                    placeholder = { Text("Tuliskan detail kondisi alat...") },
                    minLines = 2,
                    isError = showError,
                    modifier = Modifier.fillMaxWidth()
                )
                if (showError) {
                    Text(
                        text = "Catatan wajib diisi untuk kondisi rusak atau hilang.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (selectedCondition != ReturnCondition.BAIK && note.isBlank()) {
                        showError = true
                    } else {
                        onConfirm(selectedCondition, note)
                    }
                },
                modifier = Modifier.testTag("confirm_return_inspection_button")
            ) {
                Text("Simpan & Selesaikan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
