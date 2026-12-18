package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.data.model.LoanTransactionEntity
import com.example.util.PdfReportPrinter

@Composable
fun LoanLetterPrintDialog(
    transaction: LoanTransactionEntity,
    campusName: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var ketuaProdiName by remember { mutableStateOf("") }
    var ketuaProdiNip by remember { mutableStateOf("") }
    var activeSigTab by remember { mutableIntStateOf(0) } // 0 = TTD Peminjam (Kita), 1 = TTD Ketua Prodi

    val borrowerStrokes = remember { mutableStateListOf<List<Pair<Float, Float>>>() }
    val kaprodiStrokes = remember { mutableStateListOf<List<Pair<Float, Float>>>() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Cetak Surat Peminjaman (PDF)",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "${transaction.transactionCode} • ${transaction.itemName}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Peminjam: ${transaction.borrowerName} (${transaction.borrowerIdentity}) • ${transaction.quantity} ${transaction.itemUnit}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedTextField(
                    value = ketuaProdiName,
                    onValueChange = { ketuaProdiName = it },
                    label = { Text("Nama Ketua Prodi TRPL") },
                    placeholder = { Text("Kosongkan jika ingin diisi manual") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ketua_prodi_name_input")
                )

                OutlinedTextField(
                    value = ketuaProdiNip,
                    onValueChange = { ketuaProdiNip = it },
                    label = { Text("NIP Ketua Prodi TRPL (Opsional)") },
                    placeholder = { Text("Contoh: 198501012015041001") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ketua_prodi_nip_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = activeSigTab == 0,
                        onClick = { activeSigTab = 0 },
                        label = {
                            Text(
                                if (borrowerStrokes.isEmpty()) "TTD Kita (Peminjam)" else "TTD Kita ✓"
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tab_sig_borrower")
                    )
                    FilterChip(
                        selected = activeSigTab == 1,
                        onClick = { activeSigTab = 1 },
                        label = {
                            Text(
                                if (kaprodiStrokes.isEmpty()) "TTD Ketua Prodi" else "TTD Kaprodi ✓"
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tab_sig_kaprodi")
                    )
                }

                val activeStrokes = if (activeSigTab == 0) borrowerStrokes else kaprodiStrokes
                val signerLabel = if (activeSigTab == 0) {
                    "Goreskan tanda tangan Anda (${transaction.borrowerName}) di kotak bawah:"
                } else {
                    "Goreskan tanda tangan Ketua Prodi TRPL (opsional, biarkan kosong untuk TTD basah):"
                }

                Text(
                    text = signerLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                SignaturePadBox(
                    strokes = activeStrokes,
                    onAddStroke = { stroke -> activeStrokes.add(stroke) }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (activeStrokes.isEmpty()) "Belum ada tanda tangan" else "Tanda tangan siap dicetak",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (activeStrokes.isEmpty()) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )
                    TextButton(
                        onClick = { activeStrokes.clear() },
                        enabled = activeStrokes.isNotEmpty()
                    ) {
                        Icon(
                            Icons.Filled.CleaningServices,
                            contentDescription = "Hapus tanda tangan",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Hapus TTD")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    PdfReportPrinter.printLoanLetter(
                        context = context,
                        transaction = transaction,
                        campusName = campusName,
                        ketuaProdiName = ketuaProdiName,
                        ketuaProdiNip = ketuaProdiNip,
                        borrowerSignatureStrokes = borrowerStrokes.toList(),
                        ketuaProdiSignatureStrokes = kaprodiStrokes.toList()
                    )
                    onDismiss()
                },
                modifier = Modifier.testTag("confirm_print_loan_letter")
            ) {
                Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Cetak / Simpan PDF")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )
}

@Composable
private fun SignaturePadBox(
    strokes: List<List<Pair<Float, Float>>>,
    onAddStroke: (List<Pair<Float, Float>>) -> Unit
) {
    var boxSize by remember { mutableStateOf(IntSize(1, 1)) }
    val currentStroke = remember { mutableStateListOf<Pair<Float, Float>>() }

    fun Offset.toNormalized(): Pair<Float, Float> {
        val w = boxSize.width.coerceAtLeast(1).toFloat()
        val h = boxSize.height.coerceAtLeast(1).toFloat()
        return (x / w).coerceIn(0f, 1f) to (y / h).coerceIn(0f, 1f)
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
        color = Color.White,
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
            .clip(RoundedCornerShape(12.dp))
            .testTag("signature_pad_canvas")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White)
                .onSizeChanged { boxSize = it }
                .pointerInput(strokes) {
                    detectTapGestures { offset ->
                        val pt = offset.toNormalized()
                        onAddStroke(listOf(pt))
                    }
                }
                .pointerInput(strokes) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            currentStroke.clear()
                            currentStroke.add(offset.toNormalized())
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            currentStroke.add(change.position.toNormalized())
                        },
                        onDragEnd = {
                            if (currentStroke.isNotEmpty()) {
                                onAddStroke(currentStroke.toList())
                                currentStroke.clear()
                            }
                        },
                        onDragCancel = {
                            currentStroke.clear()
                        }
                    )
                }
        ) {
            if (strokes.isEmpty() && currentStroke.isEmpty()) {
                Row(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Draw,
                        contentDescription = null,
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Tanda tangan di sini",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF94A3B8)
                    )
                }
            }

            Canvas(modifier = Modifier.fillMaxSize()) {
                val inkColor = Color(0xFF0F2747)
                val strokeStyle = Stroke(
                    width = 5f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )

                fun drawNormalized(pts: List<Pair<Float, Float>>) {
                    if (pts.isEmpty()) return
                    if (pts.size == 1) {
                        drawCircle(
                            color = inkColor,
                            radius = 2.8f,
                            center = Offset(pts[0].first * size.width, pts[0].second * size.height)
                        )
                    } else {
                        val path = Path()
                        pts.forEachIndexed { idx, (nx, ny) ->
                            val x = nx * size.width
                            val y = ny * size.height
                            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(path = path, color = inkColor, style = strokeStyle)
                    }
                }

                strokes.forEach { drawNormalized(it) }
                if (currentStroke.isNotEmpty()) drawNormalized(currentStroke)
            }
        }
    }
}
