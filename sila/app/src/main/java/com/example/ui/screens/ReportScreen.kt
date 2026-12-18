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
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ItemCategory
import com.example.data.model.LabItemEntity
import com.example.data.model.LoanStatus
import com.example.data.model.LoanTransactionEntity
import com.example.data.model.ReturnCondition
import com.example.data.model.UserEntity
import com.example.data.model.UserRole
import com.example.ui.components.CategoryBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ItemThumbnail
import com.example.ui.components.LoanStatusBadge
import com.example.ui.components.ReturnConditionBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.LabStatusColors
import com.example.util.DateFormatter
import com.example.util.PdfReportPrinter

private enum class ReportTab(val label: String) {
    PERIODE("Ringkasan Periode"),
    PEMINJAMAN("Riwayat Peminjaman"),
    PENGEMBALIAN("Riwayat Pengembalian"),
    STOK("Stok Alat & Bahan"),
    KERUSAKAN("Rusak / Hilang"),
    PENGGUNAAN_BAHAN("Penggunaan Bahan")
}

private enum class PeriodPreset(val label: String) {
    SEMUA("Semua Waktu"),
    HARI_INI("Hari Ini"),
    TUJUH_HARI("7 Hari"),
    TIGA_PULUH_HARI("30 Hari"),
    KUSTOM("Pilih Tanggal")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportScreen(
    currentUser: UserEntity,
    items: List<LabItemEntity>,
    transactions: List<LoanTransactionEntity>
) {
    val context = LocalContext.current
    var activeTab by rememberSaveable { mutableStateOf(ReportTab.PERIODE) }
    var periodPreset by rememberSaveable { mutableStateOf(PeriodPreset.SEMUA) }

    val now = remember { System.currentTimeMillis() }
    val sevenDaysMs = 7L * 24L * 60L * 60L * 1000L
    val thirtyDaysMs = 30L * 24L * 60L * 60L * 1000L

    var customStartMillis by rememberSaveable { mutableLongStateOf(now - sevenDaysMs) }
    var customEndMillis by rememberSaveable { mutableLongStateOf(now) }
    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }

    val (rangeStart, rangeEnd, periodLabel) = remember(periodPreset, customStartMillis, customEndMillis, now) {
        when (periodPreset) {
            PeriodPreset.SEMUA -> Triple(0L, Long.MAX_VALUE, "Semua Waktu")
            PeriodPreset.HARI_INI -> Triple(
                DateFormatter.startOfDay(now),
                DateFormatter.endOfDay(now),
                "Hari Ini (${DateFormatter.formatDate(now)})"
            )
            PeriodPreset.TUJUH_HARI -> Triple(
                DateFormatter.startOfDay(now - sevenDaysMs),
                DateFormatter.endOfDay(now),
                "7 Hari Terakhir"
            )
            PeriodPreset.TIGA_PULUH_HARI -> Triple(
                DateFormatter.startOfDay(now - thirtyDaysMs),
                DateFormatter.endOfDay(now),
                "30 Hari Terakhir"
            )
            PeriodPreset.KUSTOM -> Triple(
                DateFormatter.startOfDay(customStartMillis),
                DateFormatter.endOfDay(customEndMillis),
                "${DateFormatter.formatCompactDate(customStartMillis)} - ${DateFormatter.formatCompactDate(customEndMillis)}"
            )
        }
    }

    val periodTransactions = remember(transactions, rangeStart, rangeEnd) {
        transactions.filter { it.borrowDateMillis in rangeStart..rangeEnd }
    }

    val returnTransactions = remember(periodTransactions) {
        periodTransactions.filter {
            it.itemCategory == ItemCategory.ALAT &&
                (it.status == LoanStatus.DIGUNAKAN || it.status == LoanStatus.SELESAI)
        }
    }

    val damagedOrLostTransactions = remember(periodTransactions) {
        periodTransactions.filter {
            it.returnCondition == ReturnCondition.RUSAK || it.returnCondition == ReturnCondition.HILANG
        }
    }

    val materialUsageTransactions = remember(periodTransactions) {
        periodTransactions.filter {
            it.itemCategory == ItemCategory.BAHAN && it.status == LoanStatus.SELESAI
        }
    }

    Scaffold(
        floatingActionButton = {
            if (currentUser.role == UserRole.ADMIN) {
                ExtendedFloatingActionButton(
                    onClick = {
                        PdfReportPrinter.printLabReport(
                            context = context,
                            reportTitle = "Laporan ${activeTab.label} Laboratorium TRPL",
                            periodLabel = periodLabel,
                            generatedBy = currentUser.fullName,
                            items = items,
                            transactions = periodTransactions
                        )
                    },
                    icon = { Icon(Icons.Filled.Print, contentDescription = null) },
                    text = { Text("Cetak / PDF") },
                    modifier = Modifier.testTag("print_report_button")
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Admin notice or non-admin info
            if (currentUser.role != UserRole.ADMIN) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Pencetakan laporan PDF resmi dikelola oleh Admin Lab TRPL.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            // Period Filters
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PeriodPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = periodPreset == preset,
                        onClick = { periodPreset = preset },
                        label = { Text(preset.label) }
                    )
                }
            }

            if (periodPreset == PeriodPreset.KUSTOM) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showStartPicker = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Dari: ${DateFormatter.formatCompactDate(customStartMillis)}")
                    }
                    OutlinedButton(
                        onClick = { showEndPicker = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Sampai: ${DateFormatter.formatCompactDate(customEndMillis)}")
                    }
                }
            }

            // 6 Report Category Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReportTab.entries.forEach { tab ->
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        label = { Text(tab.label) }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (activeTab) {
                    ReportTab.PERIODE -> {
                        item {
                            PeriodSummaryCard(
                                periodLabel = periodLabel,
                                items = items,
                                periodTransactions = periodTransactions,
                                damagedCount = items.sumOf { it.damagedCount },
                                lostCount = items.sumOf { it.lostCount },
                                materialUsedUnits = materialUsageTransactions.sumOf { it.quantity }
                            )
                        }
                        items(periodTransactions, key = { it.id }) { tx ->
                            CompactReportTxCard(tx = tx)
                        }
                    }

                    ReportTab.PEMINJAMAN -> {
                        if (periodTransactions.isEmpty()) {
                            item {
                                EmptyStateView(
                                    icon = Icons.Filled.Assessment,
                                    title = "Tidak Ada Data Peminjaman",
                                    subtitle = "Belum ada pengajuan peminjaman pada periode $periodLabel."
                                )
                            }
                        } else {
                            items(periodTransactions, key = { it.id }) { tx ->
                                CompactReportTxCard(tx = tx)
                            }
                        }
                    }

                    ReportTab.PENGEMBALIAN -> {
                        if (returnTransactions.isEmpty()) {
                            item {
                                EmptyStateView(
                                    icon = Icons.Filled.Assessment,
                                    title = "Belum Ada Pengembalian Alat",
                                    subtitle = "Tidak ada transaksi alat pada periode $periodLabel."
                                )
                            }
                        } else {
                            items(returnTransactions, key = { it.id }) { tx ->
                                CompactReportTxCard(tx = tx, showReturnFocus = true)
                            }
                        }
                    }

                    ReportTab.STOK -> {
                        items(items, key = { it.id }) { item ->
                            StockReportItemCard(item = item)
                        }
                    }

                    ReportTab.KERUSAKAN -> {
                        val problemItems = items.filter { it.damagedCount > 0 || it.lostCount > 0 }
                        if (damagedOrLostTransactions.isEmpty() && problemItems.isEmpty()) {
                            item {
                                EmptyStateView(
                                    icon = Icons.Filled.Assessment,
                                    title = "Nihil Kerusakan & Kehilangan",
                                    subtitle = "Seluruh alat laboratorium dalam kondisi baik pada periode ini."
                                )
                            }
                        } else {
                            items(problemItems, key = { "prob_${it.id}" }) { item ->
                                StockReportItemCard(item = item)
                            }
                            items(damagedOrLostTransactions, key = { "tx_${it.id}" }) { tx ->
                                CompactReportTxCard(tx = tx, showReturnFocus = true)
                            }
                        }
                    }

                    ReportTab.PENGGUNAAN_BAHAN -> {
                        if (materialUsageTransactions.isEmpty()) {
                            item {
                                EmptyStateView(
                                    icon = Icons.Filled.Assessment,
                                    title = "Belum Ada Penggunaan Bahan",
                                    subtitle = "Belum ada bahan habis pakai yang diambil pada periode $periodLabel."
                                )
                            }
                        } else {
                            items(materialUsageTransactions, key = { it.id }) { tx ->
                                CompactReportTxCard(tx = tx)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showStartPicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = customStartMillis)
        DatePickerDialog(
            onDismissRequest = { showStartPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { customStartMillis = it }
                    showStartPicker = false
                }) { Text("Pilih") }
            },
            dismissButton = { TextButton(onClick = { showStartPicker = false }) { Text("Batal") } }
        ) { DatePicker(state = state) }
    }

    if (showEndPicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = customEndMillis)
        DatePickerDialog(
            onDismissRequest = { showEndPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { customEndMillis = it }
                    showEndPicker = false
                }) { Text("Pilih") }
            },
            dismissButton = { TextButton(onClick = { showEndPicker = false }) { Text("Batal") } }
        ) { DatePicker(state = state) }
    }
}

@Composable
private fun PeriodSummaryCard(
    periodLabel: String,
    items: List<LabItemEntity>,
    periodTransactions: List<LoanTransactionEntity>,
    damagedCount: Int,
    lostCount: Int,
    materialUsedUnits: Int
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Rekap Laporan • $periodLabel",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Total Jenis Item", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${items.size} item", style = MaterialTheme.typography.labelLarge)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Transaksi Periode", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${periodTransactions.size} transaksi", style = MaterialTheme.typography.labelLarge)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Penggunaan Bahan", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("$materialUsedUnits unit terpakai", style = MaterialTheme.typography.labelLarge)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Unit Rusak / Hilang", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    "$damagedCount rusak • $lostCount hilang",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (damagedCount + lostCount > 0) LabStatusColors.DamagedFg else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun CompactReportTxCard(
    tx: LoanTransactionEntity,
    showReturnFocus: Boolean = false
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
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
                if (showReturnFocus && tx.status == LoanStatus.SELESAI) {
                    ReturnConditionBadge(condition = tx.returnCondition)
                } else {
                    LoanStatusBadge(status = tx.status)
                }
            }
            Text(
                text = "${tx.itemName} (${tx.quantity} ${tx.itemUnit})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${tx.borrowerName} • Pinjam: ${DateFormatter.formatDate(tx.borrowDateMillis)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val note = tx.rejectionReason ?: tx.conditionNote
            if (!note.isNullOrBlank()) {
                Text(
                    text = "Catatan: $note",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun StockReportItemCard(item: LabItemEntity) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ItemThumbnail(
                imageKey = item.imageKey,
                contentDescription = item.name,
                size = 46.dp
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(
                        text = item.code,
                        backgroundColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    CategoryBadge(category = item.category)
                }
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Rusak: ${item.damagedCount}  •  Hilang: ${item.lostCount}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (item.damagedCount + item.lostCount > 0) LabStatusColors.DamagedFg else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${item.availableStock}/${item.totalStock}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = item.unit,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
