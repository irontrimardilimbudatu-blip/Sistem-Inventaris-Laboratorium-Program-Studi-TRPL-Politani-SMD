package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ItemCategory
import com.example.data.model.LabItemEntity
import com.example.data.model.UserEntity
import com.example.data.model.UserRole
import com.example.ui.components.CategoryBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ItemThumbnail
import com.example.ui.components.StatusPill
import com.example.ui.theme.LabStatusColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(
    currentUser: UserEntity,
    items: List<LabItemEntity>,
    fixedCategory: ItemCategory?,
    onRequestLoanForItem: (LabItemEntity) -> Unit,
    onSaveItem: (
        existingId: Long,
        code: String,
        name: String,
        specification: String,
        category: ItemCategory,
        unit: String,
        totalStock: Int,
        availableStock: Int,
        location: String,
        damagedCount: Int,
        lostCount: Int,
        imageKey: String
    ) -> Unit,
    onDeleteItem: (Long) -> Unit
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable(fixedCategory) { mutableStateOf(fixedCategory) }
    var availabilityFilter by rememberSaveable { mutableStateOf("SEMUA") } // SEMUA, TERSEDIA, HABIS_BERMASALAH
    var detailItem by remember { mutableStateOf<LabItemEntity?>(null) }
    var editingItem by remember { mutableStateOf<LabItemEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val filteredItems = remember(items, searchQuery, selectedCategory, availabilityFilter) {
        items.filter { item ->
            val matchCat = selectedCategory == null || item.category == selectedCategory
            val q = searchQuery.trim().lowercase()
            val matchQuery = q.isEmpty() ||
                item.name.lowercase().contains(q) ||
                item.code.lowercase().contains(q) ||
                item.specification.lowercase().contains(q) ||
                item.location.lowercase().contains(q)
            val matchAvail = when (availabilityFilter) {
                "TERSEDIA" -> item.availableStock > 0
                "HABIS_BERMASALAH" -> item.availableStock == 0 || item.damagedCount > 0 || item.lostCount > 0
                else -> true
            }
            matchCat && matchQuery && matchAvail
        }
    }

    Scaffold(
        floatingActionButton = {
            if (currentUser.role == UserRole.ADMIN) {
                ExtendedFloatingActionButton(
                    onClick = { showAddDialog = true },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Tambah Item") },
                    modifier = Modifier.testTag("add_item_fab")
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Search & Filter Bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Cari nama, kode TRPL, atau spesifikasi...") },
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("catalog_search_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (fixedCategory == null) {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text("Semua (${items.size})") }
                        )
                        FilterChip(
                            selected = selectedCategory == ItemCategory.ALAT,
                            onClick = { selectedCategory = ItemCategory.ALAT },
                            label = { Text("Alat (${items.count { it.category == ItemCategory.ALAT }})") }
                        )
                        FilterChip(
                            selected = selectedCategory == ItemCategory.BAHAN,
                            onClick = { selectedCategory = ItemCategory.BAHAN },
                            label = { Text("Bahan (${items.count { it.category == ItemCategory.BAHAN }})") }
                        )
                    }
                    FilterChip(
                        selected = availabilityFilter == "SEMUA",
                        onClick = { availabilityFilter = "SEMUA" },
                        label = { Text("Semua Status") }
                    )
                    FilterChip(
                        selected = availabilityFilter == "TERSEDIA",
                        onClick = { availabilityFilter = "TERSEDIA" },
                        label = { Text("Tersedia") }
                    )
                    FilterChip(
                        selected = availabilityFilter == "HABIS_BERMASALAH",
                        onClick = { availabilityFilter = "HABIS_BERMASALAH" },
                        label = { Text("Habis / Rusak") }
                    )
                }
            }

            if (filteredItems.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Filled.Inventory,
                    title = "Item Tidak Ditemukan",
                    subtitle = "Coba ubah kata kunci pencarian atau filter ketersediaan."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredItems, key = { it.id }) { item ->
                        CatalogItemCard(
                            item = item,
                            onClick = { detailItem = item }
                        )
                    }
                }
            }
        }
    }

    // Detail Bottom Sheet
    detailItem?.let { item ->
        val latestItem = items.find { it.id == item.id } ?: item
        ModalBottomSheet(
            onDismissRequest = { detailItem = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusPill(
                            text = latestItem.code,
                            backgroundColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        CategoryBadge(category = latestItem.category)
                    }
                    StatusPill(
                        text = if (latestItem.isAvailable) "Tersedia" else "Stok Habis",
                        backgroundColor = if (latestItem.isAvailable) LabStatusColors.ApprovedBg else LabStatusColors.RejectedBg,
                        contentColor = if (latestItem.isAvailable) LabStatusColors.ApprovedFg else LabStatusColors.RejectedFg
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ItemThumbnail(
                        imageKey = latestItem.imageKey,
                        contentDescription = latestItem.name,
                        size = 112.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = latestItem.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = latestItem.specification,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Lokasi: ${latestItem.location}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StockInfoBox(
                        label = "Tersedia",
                        value = "${latestItem.availableStock} ${latestItem.unit}",
                        modifier = Modifier.weight(1f)
                    )
                    StockInfoBox(
                        label = "Total",
                        value = "${latestItem.totalStock} ${latestItem.unit}",
                        modifier = Modifier.weight(1f)
                    )
                    StockInfoBox(
                        label = "Rusak",
                        value = "${latestItem.damagedCount}",
                        modifier = Modifier.weight(1f)
                    )
                    StockInfoBox(
                        label = "Hilang",
                        value = "${latestItem.lostCount}",
                        modifier = Modifier.weight(1f)
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (latestItem.damagedCount > 0 || latestItem.lostCount > 0) {
                                Icons.Filled.WarningAmber
                            } else {
                                Icons.Filled.CheckCircle
                            },
                            contentDescription = null,
                            tint = if (latestItem.damagedCount > 0 || latestItem.lostCount > 0) {
                                LabStatusColors.DamagedFg
                            } else {
                                LabStatusColors.ApprovedFg
                            },
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Kondisi: ${latestItem.conditionSummary}",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = if (latestItem.category == ItemCategory.ALAT) {
                                    "Alat wajib dikembalikan dan diperiksa kondisinya oleh laboran."
                                } else {
                                    "Bahan bersifat habis pakai, stok otomatis berkurang saat diambil."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (currentUser.role == UserRole.ADMIN) {
                        OutlinedButton(
                            onClick = {
                                detailItem = null
                                editingItem = latestItem
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ubah")
                        }
                        OutlinedButton(
                            onClick = {
                                onDeleteItem(latestItem.id)
                                detailItem = null
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Hapus")
                        }
                    }
                }

                Button(
                    onClick = {
                        detailItem = null
                        onRequestLoanForItem(latestItem)
                    },
                    enabled = latestItem.availableStock > 0,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("detail_request_loan_button")
                ) {
                    Icon(Icons.Filled.ShoppingBag, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (latestItem.availableStock > 0) "Ajukan Peminjaman" else "Stok Tidak Tersedia"
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Add / Edit Item Dialog for Admin
    if (showAddDialog || editingItem != null) {
        ItemEditorDialog(
            initialItem = editingItem,
            defaultCategory = fixedCategory ?: ItemCategory.ALAT,
            onDismiss = {
                showAddDialog = false
                editingItem = null
            },
            onConfirm = { code, name, spec, cat, unit, total, avail, loc, damaged, lost ->
                onSaveItem(
                    editingItem?.id ?: 0L,
                    code,
                    name,
                    spec,
                    cat,
                    unit,
                    total,
                    avail,
                    loc,
                    damaged,
                    lost,
                    editingItem?.imageKey ?: "img_item_01"
                )
                showAddDialog = false
                editingItem = null
            }
        )
    }
}

@Composable
private fun CatalogItemCard(
    item: LabItemEntity,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("item_card_${item.code}")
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
                        text = item.code,
                        backgroundColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    CategoryBadge(category = item.category)
                }
                StatusPill(
                    text = if (item.isAvailable) "Tersedia" else "Habis",
                    backgroundColor = if (item.isAvailable) LabStatusColors.ApprovedBg else LabStatusColors.RejectedBg,
                    contentColor = if (item.isAvailable) LabStatusColors.ApprovedFg else LabStatusColors.RejectedFg
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ItemThumbnail(
                    imageKey = item.imageKey,
                    contentDescription = item.name,
                    size = 76.dp
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = item.specification,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Stok: ${item.availableStock} / ${item.totalStock} ${item.unit}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = item.conditionSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (item.damagedCount > 0 || item.lostCount > 0) {
                        LabStatusColors.DamagedFg
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun StockInfoBox(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ItemEditorDialog(
    initialItem: LabItemEntity?,
    defaultCategory: ItemCategory,
    onDismiss: () -> Unit,
    onConfirm: (
        code: String,
        name: String,
        spec: String,
        category: ItemCategory,
        unit: String,
        totalStock: Int,
        availableStock: Int,
        location: String,
        damaged: Int,
        lost: Int
    ) -> Unit
) {
    var code by remember { mutableStateOf(initialItem?.code ?: "TRPL-") }
    var name by remember { mutableStateOf(initialItem?.name ?: "") }
    var spec by remember { mutableStateOf(initialItem?.specification ?: "") }
    var category by remember { mutableStateOf(initialItem?.category ?: defaultCategory) }
    var unit by remember { mutableStateOf(initialItem?.unit ?: "Unit") }
    var totalStock by remember { mutableStateOf((initialItem?.totalStock ?: 1).toString()) }
    var availableStock by remember { mutableStateOf((initialItem?.availableStock ?: 1).toString()) }
    var location by remember { mutableStateOf(initialItem?.location ?: "Lab TRPL") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialItem == null) "Tambah Inventaris Lab" else "Ubah Data Inventaris") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("Kode Item") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Alat / Bahan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = spec,
                    onValueChange = { spec = it },
                    label = { Text("Spesifikasi") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = category == ItemCategory.ALAT,
                        onClick = { category = ItemCategory.ALAT },
                        label = { Text("Alat") }
                    )
                    FilterChip(
                        selected = category == ItemCategory.BAHAN,
                        onClick = { category = ItemCategory.BAHAN },
                        label = { Text("Bahan") }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = totalStock,
                        onValueChange = { totalStock = it.filter(Char::isDigit) },
                        label = { Text("Stok Total") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = availableStock,
                        onValueChange = { availableStock = it.filter(Char::isDigit) },
                        label = { Text("Tersedia") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("Satuan") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it },
                        label = { Text("Lokasi Rak") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val total = totalStock.toIntOrNull() ?: 0
                    val avail = availableStock.toIntOrNull() ?: total
                    onConfirm(
                        code,
                        name,
                        spec,
                        category,
                        unit,
                        total,
                        avail.coerceAtMost(total),
                        location,
                        initialItem?.damagedCount ?: 0,
                        initialItem?.lostCount ?: 0
                    )
                }
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
