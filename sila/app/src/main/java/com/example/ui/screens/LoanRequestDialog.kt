package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ItemCategory
import com.example.data.model.LabItemEntity
import com.example.ui.components.CategoryBadge
import com.example.ui.components.ItemThumbnail
import com.example.ui.theme.LabStatusColors
import com.example.util.DateFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoanRequestDialog(
    items: List<LabItemEntity>,
    initialItem: LabItemEntity?,
    isSubmitting: Boolean = false,
    externalError: String? = null,
    onDismiss: () -> Unit,
    onSubmit: (
        itemId: Long,
        quantity: Int,
        borrowDateMillis: Long,
        expectedReturnDateMillis: Long?,
        purpose: String
    ) -> Unit
) {
    val availableItems = remember(items) { items.filter { it.availableStock > 0 } }
    var selectedItem by remember {
        mutableStateOf(initialItem ?: availableItems.firstOrNull())
    }
    var quantity by remember { mutableIntStateOf(1) }
    val today = remember { System.currentTimeMillis() }
    val threeDaysLater = remember { today + 3L * 24L * 60L * 60L * 1000L }
    var borrowDateMillis by remember { mutableLongStateOf(today) }
    var returnDateMillis by remember { mutableLongStateOf(threeDaysLater) }
    var purpose by remember { mutableStateOf("") }
    var showItemPicker by remember { mutableStateOf(false) }
    var showBorrowDatePicker by remember { mutableStateOf(false) }
    var showReturnDatePicker by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(availableItems, initialItem) {
        val currentId = selectedItem?.id
        val refreshed = availableItems.firstOrNull { it.id == currentId }
        selectedItem = refreshed
            ?: initialItem?.takeIf { it.availableStock > 0 }
            ?: availableItems.firstOrNull()
        val maxAllowed = (selectedItem?.availableStock ?: 1).coerceAtLeast(1)
        if (quantity > maxAllowed) quantity = maxAllowed
    }

    LaunchedEffect(externalError) {
        if (!externalError.isNullOrBlank()) {
            errorMsg = externalError
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Ajukan Peminjaman",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Item Picker Card
                Text("Nama Alat atau Bahan", style = MaterialTheme.typography.labelLarge)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showItemPicker = true }
                        .testTag("loan_item_selector")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val current = selectedItem
                        if (current != null) {
                            ItemThumbnail(
                                imageKey = current.imageKey,
                                contentDescription = current.name,
                                size = 48.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    CategoryBadge(category = current.category)
                                    Text(
                                        text = "Stok: ${current.availableStock} ${current.unit}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = current.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            Text(
                                text = "Tidak ada item dengan stok tersedia",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Pilih item")
                    }
                }

                // Jumlah Stepper
                val maxQty = (selectedItem?.availableStock ?: 1).coerceAtLeast(1)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Jumlah", style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = "Maksimal $maxQty ${selectedItem?.unit ?: "Unit"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { if (quantity > 1) quantity-- },
                            enabled = quantity > 1
                        ) {
                            Icon(Icons.Filled.Remove, contentDescription = "Kurangi jumlah")
                        }
                        Text(
                            text = quantity.toString(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp)
                        )
                        IconButton(
                            onClick = { if (quantity < maxQty) quantity++ },
                            enabled = quantity < maxQty
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Tambah jumlah")
                        }
                    }
                }

                // Tanggal Pinjam
                OutlinedButton(
                    onClick = { showBorrowDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Tanggal Pinjam: ${DateFormatter.formatDate(borrowDateMillis)}")
                }

                // Tanggal Kembali (khusus ALAT) vs Info Habis Pakai (khusus BAHAN)
                if (selectedItem?.category == ItemCategory.ALAT) {
                    OutlinedButton(
                        onClick = { showReturnDatePicker = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Tanggal Kembali: ${DateFormatter.formatDate(returnDateMillis)}")
                    }
                } else if (selectedItem?.category == ItemCategory.BAHAN) {
                    Surface(
                        color = LabStatusColors.BahanBadgeBg,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = null,
                                tint = LabStatusColors.BahanBadgeFg,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Bahan bersifat habis pakai. Stok otomatis berkurang saat diambil tanpa pengembalian fisik.",
                                style = MaterialTheme.typography.bodySmall,
                                color = LabStatusColors.BahanBadgeFg
                            )
                        }
                    }
                }

                // Keperluan Penggunaan
                OutlinedTextField(
                    value = purpose,
                    onValueChange = {
                        purpose = it
                        errorMsg = null
                    },
                    label = { Text("Keperluan Penggunaan") },
                    placeholder = { Text("Misal: Praktikum IoT Modul 3 / Riset Tugas Akhir") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("loan_purpose_input")
                )

                if (errorMsg != null) {
                    Text(
                        text = errorMsg ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val item = selectedItem
                    if (item == null) {
                        errorMsg = "Pilih alat atau bahan terlebih dahulu."
                        return@Button
                    }
                    if (purpose.isBlank()) {
                        errorMsg = "Keperluan penggunaan wajib diisi."
                        return@Button
                    }
                    if (item.category == ItemCategory.ALAT && returnDateMillis < DateFormatter.startOfDay(borrowDateMillis)) {
                        errorMsg = "Tanggal kembali tidak boleh lebih awal dari tanggal pinjam."
                        return@Button
                    }
                    onSubmit(
                        item.id,
                        quantity.coerceIn(1, item.availableStock.coerceAtLeast(1)),
                        borrowDateMillis,
                        if (item.category == ItemCategory.ALAT) returnDateMillis else null,
                        purpose
                    )
                },
                enabled = selectedItem != null && !isSubmitting,
                modifier = Modifier.testTag("submit_loan_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Mengirim...")
                } else {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Kirim Pengajuan")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) { Text("Batal") }
        }
    )

    if (showItemPicker) {
        ItemSearchPickerDialog(
            items = availableItems,
            onDismiss = { showItemPicker = false },
            onSelect = { chosen ->
                selectedItem = chosen
                quantity = quantity.coerceIn(1, chosen.availableStock.coerceAtLeast(1))
                showItemPicker = false
            }
        )
    }

    if (showBorrowDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = borrowDateMillis)
        DatePickerDialog(
            onDismissRequest = { showBorrowDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { borrowDateMillis = it }
                        showBorrowDatePicker = false
                    }
                ) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { showBorrowDatePicker = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = state)
        }
    }

    if (showReturnDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = returnDateMillis)
        DatePickerDialog(
            onDismissRequest = { showReturnDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { returnDateMillis = it }
                        showReturnDatePicker = false
                    }
                ) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { showReturnDatePicker = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = state)
        }
    }
}

@Composable
private fun ItemSearchPickerDialog(
    items: List<LabItemEntity>,
    onDismiss: () -> Unit,
    onSelect: (LabItemEntity) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(items, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) items else items.filter {
            it.name.lowercase().contains(q) || it.code.lowercase().contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pilih Alat / Bahan Tersedia") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Cari nama item...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it.id }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelect(item) }
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ItemThumbnail(
                                imageKey = item.imageKey,
                                contentDescription = item.name,
                                size = 48.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CategoryBadge(category = item.category)
                                    Text(
                                        text = "Tersedia: ${item.availableStock} ${item.unit}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${item.code} • ${item.name}",
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        HorizontalDivider()
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )
}
