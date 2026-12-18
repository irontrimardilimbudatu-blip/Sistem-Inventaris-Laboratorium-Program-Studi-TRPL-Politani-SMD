package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.ItemCategory
import com.example.data.model.LoanStatus
import com.example.data.model.ReturnCondition
import com.example.data.model.UserRole
import com.example.ui.theme.LabStatusColors
import com.example.util.ItemImageMapper

@Composable
fun ItemThumbnail(
    imageKey: String?,
    contentDescription: String,
    size: Dp = 68.dp,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFF3F6FA),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Image(
            painter = painterResource(id = ItemImageMapper.drawableFor(imageKey)),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
        )
    }
}

@Composable
fun StatusPill(
    text: String,
    backgroundColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = backgroundColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun LoanStatusBadge(status: LoanStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        LoanStatus.MENUNGGU_VERIFIKASI -> LabStatusColors.PendingBg to LabStatusColors.PendingFg
        LoanStatus.DISETUJUI -> LabStatusColors.ApprovedBg to LabStatusColors.ApprovedFg
        LoanStatus.DIGUNAKAN -> LabStatusColors.InUseBg to LabStatusColors.InUseFg
        LoanStatus.SELESAI -> LabStatusColors.CompletedBg to LabStatusColors.CompletedFg
        LoanStatus.DITOLAK -> LabStatusColors.RejectedBg to LabStatusColors.RejectedFg
    }
    StatusPill(text = status.displayName, backgroundColor = bg, contentColor = fg, modifier = modifier)
}

@Composable
fun ReturnConditionBadge(condition: ReturnCondition, modifier: Modifier = Modifier) {
    val (bg, fg) = when (condition) {
        ReturnCondition.BELUM_DIKEMBALIKAN -> LabStatusColors.InUseBg to LabStatusColors.InUseFg
        ReturnCondition.BAIK -> LabStatusColors.ApprovedBg to LabStatusColors.ApprovedFg
        ReturnCondition.RUSAK -> LabStatusColors.DamagedBg to LabStatusColors.DamagedFg
        ReturnCondition.HILANG -> LabStatusColors.RejectedBg to LabStatusColors.RejectedFg
        ReturnCondition.HABIS_PAKAI -> LabStatusColors.CompletedBg to LabStatusColors.CompletedFg
    }
    StatusPill(text = condition.displayName, backgroundColor = bg, contentColor = fg, modifier = modifier)
}

@Composable
fun CategoryBadge(category: ItemCategory, modifier: Modifier = Modifier) {
    val (bg, fg) = when (category) {
        ItemCategory.ALAT -> LabStatusColors.AlatBadgeBg to LabStatusColors.AlatBadgeFg
        ItemCategory.BAHAN -> LabStatusColors.BahanBadgeBg to LabStatusColors.BahanBadgeFg
    }
    StatusPill(text = category.displayName, backgroundColor = bg, contentColor = fg, modifier = modifier)
}

@Composable
fun RoleBadge(role: UserRole, modifier: Modifier = Modifier) {
    val (bg, fg) = when (role) {
        UserRole.MAHASISWA -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        UserRole.DOSEN -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        UserRole.LABORAN -> LabStatusColors.PendingBg to LabStatusColors.PendingFg
        UserRole.ADMIN -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    }
    StatusPill(text = "${role.displayName} • ${role.subtitle}", backgroundColor = bg, contentColor = fg, modifier = modifier)
}

@Composable
fun StatSummaryCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
