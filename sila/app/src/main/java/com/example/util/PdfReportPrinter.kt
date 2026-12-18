package com.example.util

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import com.example.R
import com.example.data.model.ItemCategory
import com.example.data.model.LabItemEntity
import com.example.data.model.LoanStatus
import com.example.data.model.LoanTransactionEntity
import com.example.data.model.ReturnCondition
import com.example.data.model.UserRole
import java.io.FileOutputStream

object PdfReportPrinter {
    fun printLabReport(
        context: Context,
        reportTitle: String,
        periodLabel: String,
        generatedBy: String,
        items: List<LabItemEntity>,
        transactions: List<LoanTransactionEntity>
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "Laporan_SILA_TRPL_${System.currentTimeMillis()}"
        val adapter = LabReportPrintAdapter(
            reportTitle = reportTitle,
            periodLabel = periodLabel,
            generatedBy = generatedBy,
            items = items,
            transactions = transactions
        )
        val attributes = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .build()
        printManager.print(jobName, adapter, attributes)
    }

    fun printLoanLetter(
        context: Context,
        transaction: LoanTransactionEntity,
        campusName: String,
        ketuaProdiName: String,
        ketuaProdiNip: String,
        borrowerSignatureStrokes: List<List<Pair<Float, Float>>> = emptyList(),
        ketuaProdiSignatureStrokes: List<List<Pair<Float, Float>>> = emptyList(),
        letterDateMillis: Long = System.currentTimeMillis()
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "Surat_Peminjaman_${transaction.transactionCode}"
        val adapter = LoanLetterPrintAdapter(
            context = context.applicationContext,
            transaction = transaction,
            campusName = campusName.ifBlank { "Politeknik Pertanian Negeri Samarinda" },
            ketuaProdiName = ketuaProdiName.trim(),
            ketuaProdiNip = ketuaProdiNip.trim(),
            borrowerSignatureStrokes = borrowerSignatureStrokes,
            ketuaProdiSignatureStrokes = ketuaProdiSignatureStrokes,
            letterDateMillis = letterDateMillis
        )
        val attributes = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .build()
        printManager.print(jobName, adapter, attributes)
    }
}

private class LoanLetterPrintAdapter(
    private val context: Context,
    private val transaction: LoanTransactionEntity,
    private val campusName: String,
    private val ketuaProdiName: String,
    private val ketuaProdiNip: String,
    private val borrowerSignatureStrokes: List<List<Pair<Float, Float>>>,
    private val ketuaProdiSignatureStrokes: List<List<Pair<Float, Float>>>,
    private val letterDateMillis: Long
) : PrintDocumentAdapter() {

    private val pageWidth = 595
    private val pageHeight = 842
    private val margin = 42f

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes?,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback,
        extras: Bundle?
    ) {
        if (cancellationSignal?.isCanceled == true) {
            callback.onLayoutCancelled()
            return
        }
        val info = PrintDocumentInfo.Builder("surat_peminjaman_${transaction.transactionCode}.pdf")
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(1)
            .build()
        callback.onLayoutFinished(info, true)
    }

    override fun onWrite(
        pages: Array<out PageRange>?,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback
    ) {
        val pdfDocument = PdfDocument()
        try {
            val page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create())
            val canvas = page.canvas

            val headerSmallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(30, 41, 59)
                textSize = 9.5f
                textAlign = Paint.Align.CENTER
            }
            val headerTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(13, 59, 102)
                textSize = 13f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val headerProdiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(0, 105, 92)
                textSize = 10.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val headerAddrPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(100, 116, 139)
                textSize = 8.5f
                textAlign = Paint.Align.CENTER
            }
            val docTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(15, 23, 42)
                textSize = 12f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val docNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(71, 85, 105)
                textSize = 9.5f
                textAlign = Paint.Align.CENTER
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(15, 23, 42)
                textSize = 10.2f
            }
            val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(15, 23, 42)
                textSize = 10.2f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(100, 116, 139)
                textSize = 8.8f
            }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(148, 163, 184)
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
            val boxBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(248, 250, 252)
                style = Paint.Style.FILL
            }
            val kopLineThick = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(13, 59, 102)
                strokeWidth = 2.2f
            }
            val kopLineThin = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(13, 59, 102)
                strokeWidth = 0.8f
            }
            val sigInkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(15, 39, 71)
                style = Paint.Style.STROKE
                strokeWidth = 2.2f
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }

            // Kop Surat dengan logo Politani Samarinda & Prodi TRPL
            val logoSize = 54f
            val kopTop = 36f
            val politaniBmp = BitmapFactory.decodeResource(context.resources, R.drawable.logo_politani)
            if (politaniBmp != null) {
                canvas.drawBitmap(
                    politaniBmp,
                    null,
                    RectF(margin, kopTop, margin + logoSize, kopTop + logoSize),
                    null
                )
            }
            val trplBmp = BitmapFactory.decodeResource(context.resources, R.drawable.logo_trpl)
            if (trplBmp != null) {
                canvas.drawBitmap(
                    trplBmp,
                    null,
                    RectF(pageWidth - margin - logoSize, kopTop, pageWidth - margin, kopTop + logoSize),
                    null
                )
            }

            val centerX = pageWidth / 2f
            var y = kopTop + 11f
            canvas.drawText("KEMENTERIAN PENDIDIKAN TINGGI, SAINS, DAN TEKNOLOGI", centerX, y, headerSmallPaint)
            y += 15f
            canvas.drawText(campusName.uppercase(), centerX, y, headerTitlePaint)
            y += 14f
            canvas.drawText("PROGRAM STUDI TEKNOLOGI REKAYASA PERANGKAT LUNAK (TRPL)", centerX, y, headerProdiPaint)
            y += 12f
            canvas.drawText("Kampus Sungai Keledang, Jl. Samratulangi, Samarinda 75131 • Laboratorium TRPL", centerX, y, headerAddrPaint)

            y = kopTop + logoSize + 10f
            canvas.drawLine(margin, y, pageWidth - margin, y, kopLineThick)
            canvas.drawLine(margin, y + 3f, pageWidth - margin, y + 3f, kopLineThin)
            y += 26f

            // Judul Surat
            canvas.drawText("SURAT PERMOHONAN PEMINJAMAN ALAT & BAHAN LABORATORIUM", centerX, y, docTitlePaint)
            y += 6f
            canvas.drawLine(margin + 46f, y, pageWidth - margin - 46f, y, kopLineThin)
            y += 14f
            canvas.drawText("Nomor Surat: ${transaction.transactionCode}/LAB-TRPL/POLITANI/2026", centerX, y, docNumPaint)
            y += 24f

            val contentWidth = pageWidth - (margin * 2)
            y = drawWrappedText(
                canvas = canvas,
                text = "Yang bertanda tangan di bawah ini, sivitas akademika Program Studi Teknologi Rekayasa Perangkat Lunak (TRPL) $campusName:",
                x = margin,
                startY = y,
                maxWidth = contentWidth,
                lineHeight = 15f,
                paint = bodyPaint
            )
            y += 6f

            fun drawKeyValue(label: String, value: String) {
                val labelX = margin + 12f
                val colonX = margin + 140f
                val valueX = margin + 150f
                canvas.drawText(label, labelX, y, bodyPaint)
                canvas.drawText(":", colonX, y, bodyPaint)
                y = drawWrappedText(
                    canvas = canvas,
                    text = value,
                    x = valueX,
                    startY = y,
                    maxWidth = pageWidth - margin - valueX,
                    lineHeight = 15f,
                    paint = boldBodyPaint
                )
            }

            val idLabel = if (transaction.borrowerRole == UserRole.MAHASISWA) "NIM" else "NIP / Identitas"
            drawKeyValue("Nama Peminjam", transaction.borrowerName)
            drawKeyValue(idLabel, transaction.borrowerIdentity)
            drawKeyValue("Peran / Status", transaction.borrowerRole.displayName)
            drawKeyValue("Email Akun", transaction.borrowerEmail.ifBlank { "-" })
            y += 8f

            y = drawWrappedText(
                canvas = canvas,
                text = "Dengan ini mengajukan permohonan peminjaman alat / bahan praktikum Laboratorium TRPL dengan rincian sebagai berikut:",
                x = margin,
                startY = y,
                maxWidth = contentWidth,
                lineHeight = 15f,
                paint = bodyPaint
            )
            y += 8f

            // Kotak rincian item yang dipinjam
            val boxTop = y
            val purposeLines = wrapLines(transaction.purpose, bodyPaint, contentWidth - 166f)
            val returnLabel = if (transaction.itemCategory == ItemCategory.ALAT) {
                DateFormatter.formatDate(transaction.expectedReturnDateMillis)
            } else {
                "Habis Pakai (Tidak perlu dikembalikan)"
            }
            val boxHeight = 112f + (purposeLines.size - 1).coerceAtLeast(0) * 14f
            val boxRect = RectF(margin, boxTop, pageWidth - margin, boxTop + boxHeight)
            canvas.drawRoundRect(boxRect, 8f, 8f, boxBgPaint)
            canvas.drawRoundRect(boxRect, 8f, 8f, borderPaint)

            var by = boxTop + 18f
            fun drawBoxRow(label: String, value: String, boldValue: Boolean = false) {
                canvas.drawText(label, margin + 12f, by, bodyPaint)
                canvas.drawText(":", margin + 140f, by, bodyPaint)
                canvas.drawText(value, margin + 150f, by, if (boldValue) boldBodyPaint else bodyPaint)
                by += 16f
            }
            drawBoxRow("Kode & Nama Item", "${transaction.itemCode} — ${transaction.itemName}", boldValue = true)
            drawBoxRow("Kategori / Jumlah", "${transaction.itemCategory.displayName} • ${transaction.quantity} ${transaction.itemUnit}")
            drawBoxRow("Tanggal Pinjam", DateFormatter.formatDate(transaction.borrowDateMillis))
            drawBoxRow("Tanggal Kembali", returnLabel)
            drawBoxRow("Status Verifikasi", transaction.status.displayName)
            canvas.drawText("Keperluan", margin + 12f, by, bodyPaint)
            canvas.drawText(":", margin + 140f, by, bodyPaint)
            purposeLines.forEachIndexed { idx, line ->
                canvas.drawText(line, margin + 150f, by + idx * 14f, bodyPaint)
            }

            y = boxTop + boxHeight + 18f

            y = drawWrappedText(
                canvas = canvas,
                text = "Peminjam bertanggung jawab penuh atas keamanan, kebersihan, dan penggunaan alat/bahan sesuai prosedur Laboratorium TRPL. Apabila terjadi kerusakan atau kehilangan akibat kelalaian peminjam, peminjam bersedia menindaklanjuti sesuai ketentuan Program Studi TRPL.",
                x = margin,
                startY = y,
                maxWidth = contentWidth,
                lineHeight = 15f,
                paint = bodyPaint
            )

            // Area Tanda Tangan (Ketua Prodi TRPL & Peminjam)
            y = maxOf(y + 18f, 540f)
            val rightColX = pageWidth - margin - 200f
            val leftColX = margin + 10f

            canvas.drawText("Samarinda, ${DateFormatter.formatDate(letterDateMillis)}", rightColX, y, bodyPaint)
            y += 18f

            canvas.drawText("Mengetahui & Menyetujui,", leftColX, y, bodyPaint)
            canvas.drawText("Pemohon / Peminjam,", rightColX, y, bodyPaint)
            y += 14f
            canvas.drawText("Ketua Program Studi TRPL", leftColX, y, boldBodyPaint)
            canvas.drawText("${transaction.borrowerRole.displayName} Prodi TRPL", rightColX, y, boldBodyPaint)
            y += 10f

            val sigBoxWidth = 175f
            val sigBoxHeight = 68f
            val leftSigRect = RectF(leftColX, y, leftColX + sigBoxWidth, y + sigBoxHeight)
            val rightSigRect = RectF(rightColX, y, rightColX + sigBoxWidth, y + sigBoxHeight)

            drawSignatureStrokes(canvas, ketuaProdiSignatureStrokes, leftSigRect, sigInkPaint)
            drawSignatureStrokes(canvas, borrowerSignatureStrokes, rightSigRect, sigInkPaint)

            y += sigBoxHeight + 16f
            val displayKaprodi = ketuaProdiName.ifBlank { "( ............................................ )" }
            canvas.drawText(displayKaprodi, leftColX, y, boldBodyPaint)
            canvas.drawText(transaction.borrowerName, rightColX, y, boldBodyPaint)
            y += 4f
            canvas.drawLine(leftColX, y, leftColX + sigBoxWidth, y, kopLineThin)
            canvas.drawLine(rightColX, y, rightColX + sigBoxWidth, y, kopLineThin)
            y += 13f
            canvas.drawText("NIP. ${ketuaProdiNip.ifBlank { "...................................." }}", leftColX, y, mutedPaint)
            canvas.drawText("$idLabel. ${transaction.borrowerIdentity}", rightColX, y, mutedPaint)

            // Footer catatan verifikasi Laboran
            val footerY = pageHeight - 40f
            canvas.drawLine(margin, footerY - 14f, pageWidth - margin, footerY - 14f, borderPaint)
            val verifInfo = if (!transaction.verifiedBy.isNullOrBlank()) {
                "Diverifikasi oleh Laboran: ${transaction.verifiedBy}"
            } else {
                "Menunggu verifikasi Laboran TRPL"
            }
            canvas.drawText(
                "SILA — Sistem Inventaris Laboratorium Prodi TRPL Politani Samarinda • ${transaction.transactionCode} • $verifInfo",
                margin,
                footerY,
                mutedPaint
            )

            pdfDocument.finishPage(page)
            FileOutputStream(destination.fileDescriptor).use { out ->
                pdfDocument.writeTo(out)
            }
            callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        } catch (e: Exception) {
            callback.onWriteFailed(e.message ?: "Gagal mencetak surat peminjaman PDF")
        } finally {
            pdfDocument.close()
        }
    }

    private fun drawSignatureStrokes(
        canvas: Canvas,
        strokes: List<List<Pair<Float, Float>>>,
        box: RectF,
        paint: Paint
    ) {
        if (strokes.isEmpty()) return
        val pad = 6f
        val innerLeft = box.left + pad
        val innerTop = box.top + pad
        val innerW = (box.width() - pad * 2).coerceAtLeast(1f)
        val innerH = (box.height() - pad * 2).coerceAtLeast(1f)

        strokes.forEach { pts ->
            if (pts.isEmpty()) return@forEach
            if (pts.size == 1) {
                val x = innerLeft + pts[0].first.coerceIn(0f, 1f) * innerW
                val y = innerTop + pts[0].second.coerceIn(0f, 1f) * innerH
                canvas.drawPoint(x, y, paint)
            } else {
                val path = Path()
                pts.forEachIndexed { index, (nx, ny) ->
                    val px = innerLeft + nx.coerceIn(0f, 1f) * innerW
                    val py = innerTop + ny.coerceIn(0f, 1f) * innerH
                    if (index == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                canvas.drawPath(path, paint)
            }
        }
    }

    private fun wrapLines(text: String, paint: Paint, maxWidth: Float): List<String> {
        val cleaned = text.trim().ifBlank { "-" }
        val words = cleaned.split(Regex("\\s+"))
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = StringBuilder(candidate)
            } else {
                if (current.isNotEmpty()) lines.add(current.toString())
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        return lines
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        x: Float,
        startY: Float,
        maxWidth: Float,
        lineHeight: Float,
        paint: Paint
    ): Float {
        var y = startY
        val lines = wrapLines(text, paint, maxWidth)
        lines.forEach { line ->
            canvas.drawText(line, x, y, paint)
            y += lineHeight
        }
        return y
    }
}

private class LabReportPrintAdapter(
    private val reportTitle: String,
    private val periodLabel: String,
    private val generatedBy: String,
    private val items: List<LabItemEntity>,
    private val transactions: List<LoanTransactionEntity>
) : PrintDocumentAdapter() {

    private val pageWidth = 595
    private val pageHeight = 842
    private val margin = 36f

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes?,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback,
        extras: Bundle?
    ) {
        if (cancellationSignal?.isCanceled == true) {
            callback.onLayoutCancelled()
            return
        }
        val info = PrintDocumentInfo.Builder("laporan_lab_trpl.pdf")
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
            .build()
        callback.onLayoutFinished(info, true)
    }

    override fun onWrite(
        pages: Array<out PageRange>?,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback
    ) {
        val pdfDocument = PdfDocument()
        try {
            val titlePaint = Paint().apply {
                color = Color.rgb(13, 71, 161)
                textSize = 15f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val subTitlePaint = Paint().apply {
                color = Color.rgb(0, 121, 107)
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val sectionPaint = Paint().apply {
                color = Color.rgb(15, 23, 42)
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyPaint = Paint().apply {
                color = Color.rgb(30, 41, 59)
                textSize = 9.2f
            }
            val mutedPaint = Paint().apply {
                color = Color.rgb(100, 116, 139)
                textSize = 8.5f
            }
            val linePaint = Paint().apply {
                color = Color.rgb(203, 213, 225)
                strokeWidth = 1f
            }

            var pageNumber = 1
            var page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            var canvas: Canvas = page.canvas
            var y = margin + 12f

            fun ensureSpace(neededHeight: Float) {
                if (y + neededHeight > pageHeight - margin) {
                    pdfDocument.finishPage(page)
                    pageNumber++
                    page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                    canvas = page.canvas
                    y = margin + 12f
                }
            }

            // Header
            canvas.drawText("POLITEKNIK PERTANIAN NEGERI SAMARINDA", margin, y, titlePaint)
            y += 15f
            canvas.drawText("SILA — SISTEM INVENTARIS LABORATORIUM PRODI TRPL", margin, y, subTitlePaint)
            y += 14f
            canvas.drawText(reportTitle, margin, y, sectionPaint)
            y += 14f
            canvas.drawText(
                "Periode: $periodLabel  |  Dicetak oleh: $generatedBy  |  Tanggal: ${DateFormatter.formatDateTime(System.currentTimeMillis())}",
                margin,
                y,
                mutedPaint
            )
            y += 10f
            canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
            y += 18f

            // Ringkasan Statistik
            val totalAlat = items.count { it.category == ItemCategory.ALAT }
            val totalBahan = items.count { it.category == ItemCategory.BAHAN }
            val damagedTotal = items.sumOf { it.damagedCount }
            val lostTotal = items.sumOf { it.lostCount }
            val activeLoans = transactions.count { it.status == LoanStatus.DIGUNAKAN }
            val materialUses = transactions.filter { it.itemCategory == ItemCategory.BAHAN && it.status == LoanStatus.SELESAI }

            canvas.drawText("RINGKASAN SISTEM", margin, y, sectionPaint)
            y += 14f
            canvas.drawText(
                "Jenis Alat: $totalAlat  |  Jenis Bahan: $totalBahan  |  Total Transaksi Periode: ${transactions.size}  |  Alat Dipinjam: $activeLoans",
                margin,
                y,
                bodyPaint
            )
            y += 13f
            canvas.drawText(
                "Total Unit Rusak: $damagedTotal  |  Total Unit Hilang: $lostTotal  |  Penggunaan Bahan: ${materialUses.sumOf { it.quantity }} unit",
                margin,
                y,
                bodyPaint
            )
            y += 18f

            // Riwayat Transaksi
            canvas.drawText("DAFTAR TRANSAKSI PEMINJAMAN & PENGEMBALIAN", margin, y, sectionPaint)
            y += 14f
            if (transactions.isEmpty()) {
                canvas.drawText("Tidak ada transaksi pada periode ini.", margin, y, mutedPaint)
                y += 16f
            } else {
                transactions.forEachIndexed { idx, tx ->
                    ensureSpace(34f)
                    val line1 = "${idx + 1}. [${tx.transactionCode}] ${tx.itemName} (${tx.quantity} ${tx.itemUnit} - ${tx.itemCategory.displayName})"
                    val line2 = "    Peminjam: ${tx.borrowerName} (${tx.borrowerRole.displayName}) | Pinjam: ${DateFormatter.formatCompactDate(tx.borrowDateMillis)} | Status: ${tx.status.displayName} | Kondisi: ${tx.returnCondition.displayName}"
                    canvas.drawText(line1.take(92), margin, y, bodyPaint)
                    y += 12f
                    canvas.drawText(line2.take(98), margin, y, mutedPaint)
                    y += 14f
                    val extraNote = tx.rejectionReason ?: tx.conditionNote
                    if (!extraNote.isNullOrBlank()) {
                        ensureSpace(14f)
                        canvas.drawText("    Catatan: ${extraNote.take(86)}", margin, y, mutedPaint)
                        y += 12f
                    }
                }
            }

            y += 10f
            ensureSpace(36f)
            canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
            y += 16f
            canvas.drawText("RINGKASAN STOK ALAT & BAHAN SAAT INI (${items.size} ITEM)", margin, y, sectionPaint)
            y += 14f
            items.forEachIndexed { idx, item ->
                ensureSpace(14f)
                val row = "${idx + 1}. ${item.code} - ${item.name.take(38)} | ${item.category.displayName} | Tersedia: ${item.availableStock}/${item.totalStock} ${item.unit} | Rusak: ${item.damagedCount} | Hilang: ${item.lostCount}"
                canvas.drawText(row, margin, y, bodyPaint)
                y += 12f
            }

            pdfDocument.finishPage(page)

            FileOutputStream(destination.fileDescriptor).use { out ->
                pdfDocument.writeTo(out)
            }
            callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        } catch (e: Exception) {
            callback.onWriteFailed(e.message ?: "Gagal membuat dokumen PDF")
        } finally {
            pdfDocument.close()
        }
    }
}
