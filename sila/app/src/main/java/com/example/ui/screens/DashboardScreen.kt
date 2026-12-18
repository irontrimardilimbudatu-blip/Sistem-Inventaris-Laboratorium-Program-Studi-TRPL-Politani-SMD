package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AssignmentReturn
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.auth.CampusSessionStore
import com.example.data.model.ItemCategory
import com.example.data.model.LabItemEntity
import com.example.data.model.LoanStatus
import com.example.data.model.LoanTransactionEntity
import com.example.data.model.UserEntity
import com.example.data.model.UserRole
import com.example.ui.components.RoleBadge
import com.example.ui.components.StatSummaryCard
import com.example.ui.theme.LabBannerPalette
import com.example.ui.theme.LabStatusColors

enum class DashboardDestination(val route: String) {
    DATA_ALAT("data_alat"),
    DATA_BAHAN("data_bahan"),
    PEMINJAMAN("peminjaman"),
    PENGEMBALIAN("pengembalian"),
    RIWAYAT("riwayat"),
    LAPORAN("laporan")
}

private data class MenuTileItem(
    val title: String,
    val subtitle: String,
    val badgeText: String?,
    val icon: ImageVector,
    val accentColor: Color,
    val destination: DashboardDestination,
    val testTag: String
)

@Composable
fun DashboardScreen(
    currentUser: UserEntity,
    items: List<LabItemEntity>,
    transactions: List<LoanTransactionEntity>,
    onNavigate: (DashboardDestination) -> Unit,
    onOpenNewLoan: () -> Unit,
    onUpdateRoleProfile: (fullName: String, identityNumber: String, campusName: String, role: UserRole) -> Unit,
    onLogout: () -> Unit
) {
    var showRoleDialog by remember { mutableStateOf(false) }

    val alatItems = items.filter { it.category == ItemCategory.ALAT }
    val bahanItems = items.filter { it.category == ItemCategory.BAHAN }
    val pendingCount = transactions.count { it.status == LoanStatus.MENUNGGU_VERIFIKASI }
    val approvedCount = transactions.count { it.status == LoanStatus.DISETUJUI }
    val activeLoanCount = transactions.count { it.status == LoanStatus.DIGUNAKAN }
    val damagedOrLostCount = items.sumOf { it.damagedCount + it.lostCount }

    val menuTiles = listOf(
        MenuTileItem(
            title = "Data Alat",
            subtitle = "${alatItems.size} jenis alat tersedia",
            badgeText = "${alatItems.sumOf { it.availableStock }} unit",
            icon = Icons.Filled.Build,
            accentColor = MaterialTheme.colorScheme.primary,
            destination = DashboardDestination.DATA_ALAT,
            testTag = "menu_data_alat"
        ),
        MenuTileItem(
            title = "Data Bahan",
            subtitle = "${bahanItems.size} jenis bahan habis pakai",
            badgeText = "${bahanItems.sumOf { it.availableStock }} unit",
            icon = Icons.Filled.Science,
            accentColor = MaterialTheme.colorScheme.secondary,
            destination = DashboardDestination.DATA_BAHAN,
            testTag = "menu_data_bahan"
        ),
        MenuTileItem(
            title = "Peminjaman",
            subtitle = if (currentUser.role == UserRole.LABORAN) "Verifikasi & pengambilan" else "Ajukan & pantau status",
            badgeText = if (pendingCount + approvedCount > 0) "${pendingCount + approvedCount} aktif" else null,
            icon = Icons.Filled.FactCheck,
            accentColor = LabStatusColors.PendingFg,
            destination = DashboardDestination.PEMINJAMAN,
            testTag = "menu_peminjaman"
        ),
        MenuTileItem(
            title = "Pengembalian",
            subtitle = if (currentUser.role == UserRole.LABORAN) "Cek kondisi alat kembali" else "Alat sedang dipinjam",
            badgeText = if (activeLoanCount > 0) "$activeLoanCount alat" else null,
            icon = Icons.AutoMirrored.Filled.AssignmentReturn,
            accentColor = LabStatusColors.InUseFg,
            destination = DashboardDestination.PENGEMBALIAN,
            testTag = "menu_pengembalian"
        ),
        MenuTileItem(
            title = "Riwayat",
            subtitle = "Log seluruh transaksi lab",
            badgeText = "${transactions.size} catatan",
            icon = Icons.Filled.History,
            accentColor = MaterialTheme.colorScheme.tertiary,
            destination = DashboardDestination.RIWAYAT,
            testTag = "menu_riwayat"
        ),
        MenuTileItem(
            title = "Laporan",
            subtitle = if (currentUser.role == UserRole.ADMIN) "Rekap periode & cetak PDF" else "Ringkasan stok & kondisi",
            badgeText = if (damagedOrLostCount > 0) "$damagedOrLostCount catatan" else "PDF",
            icon = Icons.Filled.Assessment,
            accentColor = LabStatusColors.CompletedFg,
            destination = DashboardDestination.LAPORAN,
            testTag = "menu_laporan"
        )
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // User Profile & Welcome Banner (Teduh & kontras tinggi di mode terang maupun gelap)
        item {
            val bannerGradient = LabBannerPalette.gradientColors()
            val bannerBorder = LabBannerPalette.bannerBorderColor()
            val ctaContainer = LabBannerPalette.ctaContainerColor()
            val ctaContent = LabBannerPalette.ctaContentColor()

            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                border = if (bannerBorder != Color.Transparent) BorderStroke(1.dp, bannerBorder) else null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(colors = bannerGradient),
                            shape = RoundedCornerShape(22.dp)
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Institutional label (logos are shown once in the TopAppBar above)
                        Text(
                            text = "POLITANI SAMARINDA • PRODI TRPL",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.88f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!currentUser.photoUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = currentUser.photoUrl,
                                        contentDescription = "Foto profil",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Person,
                                            contentDescription = null,
                                            tint = Color.White
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = currentUser.fullName,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${currentUser.email} • ${currentUser.identityNumber}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (currentUser.campusName.isNotBlank()) {
                                        Text(
                                            text = currentUser.campusName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.78f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = onLogout,
                                modifier = Modifier.testTag("logout_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = "Keluar akun Google",
                                    tint = Color.White
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RoleBadge(role = currentUser.role)
                            Surface(
                                color = Color.White.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showRoleDialog = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ManageAccounts,
                                        contentDescription = "Ubah peran",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Ubah Peran",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        when (currentUser.role) {
                            UserRole.MAHASISWA, UserRole.DOSEN -> {
                                Button(
                                    onClick = onOpenNewLoan,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ctaContainer,
                                        contentColor = ctaContent
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("quick_new_loan_button")
                                ) {
                                    Icon(Icons.Filled.AddCircleOutline, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Ajukan Peminjaman Alat / Bahan")
                                }
                            }
                            UserRole.LABORAN -> {
                                Button(
                                    onClick = { onNavigate(DashboardDestination.PEMINJAMAN) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ctaContainer,
                                        contentColor = ctaContent
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Filled.FactCheck, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Verifikasi ($pendingCount) & Pengambilan ($approvedCount)")
                                }
                            }
                            UserRole.ADMIN -> {
                                Button(
                                    onClick = { onNavigate(DashboardDestination.LAPORAN) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ctaContainer,
                                        contentColor = ctaContent
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Filled.Print, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Kelola Data & Cetak Laporan PDF")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Info Penting / KPI 2x2 Grid
        item {
            Text(
                text = "Informasi Penting Laboratorium",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatSummaryCard(
                        title = "Total Katalog TRPL",
                        value = "${items.size}",
                        subtitle = "${alatItems.size} Alat • ${bahanItems.size} Bahan",
                        icon = Icons.Filled.Inventory2,
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    StatSummaryCard(
                        title = "Menunggu Verifikasi",
                        value = "$pendingCount",
                        subtitle = "$approvedCount siap diambil di lab",
                        icon = Icons.Filled.HourglassTop,
                        accentColor = LabStatusColors.PendingFg,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatSummaryCard(
                        title = "Alat Sedang Dipinjam",
                        value = "$activeLoanCount",
                        subtitle = "Wajib cek kondisi saat kembali",
                        icon = Icons.Filled.SwapHoriz,
                        accentColor = LabStatusColors.InUseFg,
                        modifier = Modifier.weight(1f)
                    )
                    StatSummaryCard(
                        title = "Rusak / Hilang",
                        value = "$damagedOrLostCount",
                        subtitle = "Total unit tercatat bermasalah",
                        icon = Icons.Filled.Assessment,
                        accentColor = LabStatusColors.DamagedFg,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 6 Menu Utama
        item {
            Text(
                text = "Menu Utama",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                menuTiles.chunked(2).forEach { rowTiles ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowTiles.forEach { tile ->
                            MenuGridCard(
                                tile = tile,
                                onClick = { onNavigate(tile.destination) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showRoleDialog) {
        var editName by remember(currentUser) { mutableStateOf(currentUser.fullName) }
        var editId by remember(currentUser) { mutableStateOf(currentUser.identityNumber) }
        var editRole by remember(currentUser) { mutableStateOf(currentUser.role) }

        AlertDialog(
            onDismissRequest = { showRoleDialog = false },
            title = { Text("Ubah Profil & Peran Lab") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${CampusSessionStore.POLITANI_CAMPUS} • Prodi TRPL",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Nama Lengkap") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editId,
                        onValueChange = { editId = it },
                        label = { Text("NIM / NIP") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        UserRole.entries.take(2).forEach { role ->
                            FilterChip(
                                selected = editRole == role,
                                onClick = { editRole = role },
                                label = { Text(role.displayName) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        UserRole.entries.drop(2).forEach { role ->
                            FilterChip(
                                selected = editRole == role,
                                onClick = { editRole = role },
                                label = { Text(role.displayName) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateRoleProfile(editName, editId, CampusSessionStore.POLITANI_CAMPUS, editRole)
                    showRoleDialog = false
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showRoleDialog = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun MenuGridCard(
    tile: MenuTileItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(tile.testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(tile.accentColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = tile.icon,
                        contentDescription = tile.title,
                        tint = tile.accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                if (tile.badgeText != null) {
                    Surface(
                        color = tile.accentColor.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = tile.badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = tile.accentColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            Text(
                text = tile.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = tile.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
