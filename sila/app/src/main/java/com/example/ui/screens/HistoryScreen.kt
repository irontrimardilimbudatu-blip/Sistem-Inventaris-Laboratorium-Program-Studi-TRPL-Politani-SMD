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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.data.model.LoanStatus
import com.example.data.model.LoanTransactionEntity
import com.example.data.model.ReturnCondition
import com.example.data.model.UserEntity
import com.example.data.model.UserRole
import com.example.ui.components.CategoryBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ItemThumbnail
import com.example.ui.components.LoanLetterPrintDialog
import com.example.ui.components.LoanStatusBadge
import com.example.ui.components.ReturnConditionBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.LabStatusColors
import com.example.util.DateFormatter

@Composable
fun HistoryScreen(
    currentUser: UserEntity,
    transactions: List<LoanTransactionEntity>
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var filterType by rememberSaveable { mutableStateOf("SEMUA") }
    var printingTx by remember { mutableStateOf<LoanTransactionEntity?>(null) }

    val scoped = remember(transactions, currentUser) {
        if (currentUser.role == UserRole.MAHASISWA || currentUser.role == UserRole.DOSEN) {
            transactions.filter { it.borrowerUid == currentUser.googleUid }
        } else {
            transactions
        }
    }

    val filtered = remember(scoped, searchQuery, filterType) {
        scoped.filter { tx ->
            val q = searchQuery.trim().lowercase()
            val matchQuery = q.isEmpty() ||
                tx.itemName.lowercase().contains(q) ||
                tx.transactionCode.lowercase().contains(q) ||
                tx.borrowerName.lowercase().contains(q) ||
                tx.purpose.lowercase().contains(q)
            val matchFilter = when (filterType) {
                "ALAT" -> tx.itemCategory == ItemCategory.ALAT
                "BAHAN" -> tx.itemCategory == ItemCategory.BAHAN
                "DITOLAK" -> tx.status == LoanStatus.DITOLAK
                "BERMASALAH" -> tx.returnCondition == ReturnCondition.RUSAK || tx.returnCondition == ReturnCondition.HILANG
                else -> true
            }
            matchQuery && matchFilter
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Cari kode, nama item, atau peminjam...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Hapus pencarian")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(selected = filterType == "SEMUA", onClick = { filterType = "SEMUA" }, label = { Text("Semua (${scoped.size})") })
                FilterChip(selected = filterType == "ALAT", onClick = { filterType = "ALAT" }, label = { Text("Jalur Alat") })
                FilterChip(selected = filterType == "BAHAN", onClick = { filterType = "BAHAN" }, label = { Text("Jalur Bahan") })
                FilterChip(selected = filterType == "DITOLAK", onClick = { filterType = "DITOLAK" }, label = { Text("Ditolak") })
                FilterChip(selected = filterType == "BERMASALAH", onClick = { filterType = "BERMASALAH" }, label = { Text("Rusak / Hilang") })
            }
        }

        if (filtered.isEmpty()) {
            EmptyStateView(
                icon = Icons.Filled.History,
                title = "Riwayat Kosong",
                subtitle = "Belum ada catatan transaksi yang sesuai dengan filter."
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { tx ->
                    HistoryTransactionCard(
                        tx = tx,
                        onPrintLetter = { printingTx = tx }
                    )
                }
            }
        }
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
private fun HistoryTransactionCard(
    tx: LoanTransactionEntity,
    onPrintLetter: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    size = 50.dp
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "${tx.itemName} (${tx.quantity} ${tx.itemUnit})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "Peminjam: ${tx.borrowerName} (${tx.borrowerRole.displayName} • ${tx.borrowerIdentity})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = "Keperluan: ${tx.purpose}",
                style = MaterialTheme.typography.bodySmall
            )

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Pinjam: ${DateFormatter.formatDate(tx.borrowDateMillis)}",
                        style = MaterialTheme.typography.labelSmall
                    )
                    if (tx.actualReturnDateMillis != null) {
                        Text(
                            text = "Selesai: ${DateFormatter.formatDateTime(tx.actualReturnDateMillis)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (tx.status == LoanStatus.SELESAI) {
                    ReturnConditionBadge(condition = tx.returnCondition)
                }
            }

            val auditLines = buildList {
                if (!tx.verifiedBy.isNullOrBlank()) add("Verifikasi: ${tx.verifiedBy}")
                if (!tx.pickedUpRecordedBy.isNullOrBlank()) add("Pengambilan dicatat: ${tx.pickedUpRecordedBy}")
                if (!tx.inspectedBy.isNullOrBlank()) add("Pemeriksaan: ${tx.inspectedBy}")
            }
            if (auditLines.isNotEmpty()) {
                Text(
                    text = auditLines.joinToString("  •  "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!tx.rejectionReason.isNullOrBlank()) {
                Surface(
                    color = LabStatusColors.RejectedBg,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Ditolak: ${tx.rejectionReason}",
                        style = MaterialTheme.typography.bodySmall,
                        color = LabStatusColors.RejectedFg,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            } else if (!tx.conditionNote.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = tx.conditionNote,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            if (tx.status != LoanStatus.DITOLAK) {
                OutlinedButton(
                    onClick = onPrintLetter,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("history_print_loan_letter_${tx.transactionCode}")
                ) {
                    Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Cetak Surat Peminjaman (PDF)")
                }
            }
        }
    }
}
