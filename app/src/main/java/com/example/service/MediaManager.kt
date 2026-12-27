package com.example.service

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.example.data.local.FashionItemEntity
import com.example.data.local.GarmentSlotSelection
import com.example.data.local.HealthLogEntity
import com.example.data.local.MenstrualCycleEntity
import com.example.data.local.WalletTransactionEntity
import com.example.ui.fashion.GarmentVectorEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class LocalMediaResult(
    val localPath: String,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long
)

data class StorageStats(
    val imagesVideosBytes: Long,
    val audioBytes: Long,
    val documentsBytes: Long,
    val databaseBytes: Long
) {
    val totalBytes: Long get() = imagesVideosBytes + audioBytes + documentsBytes + databaseBytes
}

class MediaManager(private val context: Context) {
    private val mediaRoot = File(context.filesDir, "aurelia_media").apply { mkdirs() }
    private val imagesDir = File(mediaRoot, "images").apply { mkdirs() }
    private val videosDir = File(mediaRoot, "videos").apply { mkdirs() }
    private val audioDir = File(mediaRoot, "audio").apply { mkdirs() }
    private val docsDir = File(mediaRoot, "docs").apply { mkdirs() }
    private val exportsDir = File(mediaRoot, "exports").apply { mkdirs() }

    private var recorder: MediaRecorder? = null
    private var currentRecordingFile: File? = null
    private var mediaPlayer: MediaPlayer? = null

    fun createCameraTempUri(): Uri {
        val file = File(imagesDir, "cam_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun uriToShareableUri(pathOrUri: String): Uri? {
        return try {
            if (pathOrUri.startsWith("content://")) {
                Uri.parse(pathOrUri)
            } else {
                val clean = pathOrUri.removePrefix("file://")
                val f = File(clean)
                if (!f.exists()) return null
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun importUri(uri: Uri, preferredFolder: String? = null): Result<LocalMediaResult> = withContext(Dispatchers.IO) {
        try {
            val cr: ContentResolver = context.contentResolver
            val mimeType = cr.getType(uri) ?: "application/octet-stream"
            val displayName = queryDisplayName(cr, uri) ?: "file_${System.currentTimeMillis()}"
            val targetDir = when {
                preferredFolder == "audio" || mimeType.startsWith("audio/") -> audioDir
                preferredFolder == "videos" || mimeType.startsWith("video/") -> videosDir
                preferredFolder == "images" || mimeType.startsWith("image/") -> imagesDir
                else -> docsDir
            }
            val safeName = "${UUID.randomUUID().toString().take(8)}_${displayName.replace(Regex("[^A-Za-z0-9._-]"), "_")}"
            val outFile = File(targetDir, safeName)

            val input = cr.openInputStream(uri)
                ?: return@withContext Result.failure(IllegalStateException("Unable to open selected file"))
            input.use { stream ->
                FileOutputStream(outFile).use { fos ->
                    stream.copyTo(fos)
                }
            }
            if (!outFile.exists() || outFile.length() == 0L) {
                outFile.delete()
                return@withContext Result.failure(IllegalStateException("Imported file is empty"))
            }
            Result.success(
                LocalMediaResult(
                    localPath = outFile.absolutePath,
                    displayName = displayName,
                    mimeType = mimeType,
                    sizeBytes = outFile.length()
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun queryDisplayName(cr: ContentResolver, uri: Uri): String? {
        cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return cursor.getString(idx)
            }
        }
        return uri.lastPathSegment
    }

    fun startVoiceRecording(): Result<File> {
        return try {
            stopVoiceRecordingInternal(deleteIfFailed = true)
            val file = File(audioDir, "voice_${System.currentTimeMillis()}.m4a")
            val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            rec.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(44100)
                setAudioEncodingBitRate(96000)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = rec
            currentRecordingFile = file
            Result.success(file)
        } catch (e: Exception) {
            stopVoiceRecordingInternal(deleteIfFailed = true)
            Result.failure(e)
        }
    }

    fun pauseVoiceRecording(): Boolean {
        return try {
            recorder?.pause()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun resumeVoiceRecording(): Boolean {
        return try {
            recorder?.resume()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun stopAndSaveVoiceRecording(): Result<File> {
        val file = currentRecordingFile
        return try {
            recorder?.apply {
                stop()
                reset()
                release()
            }
            recorder = null
            currentRecordingFile = null
            if (file != null && file.exists() && file.length() > 0) {
                Result.success(file)
            } else {
                Result.failure(IllegalStateException("Recording file was empty"))
            }
        } catch (e: Exception) {
            stopVoiceRecordingInternal(deleteIfFailed = true)
            Result.failure(e)
        }
    }

    private fun stopVoiceRecordingInternal(deleteIfFailed: Boolean) {
        try {
            recorder?.reset()
            recorder?.release()
        } catch (_: Exception) {
        }
        recorder = null
        if (deleteIfFailed) {
            currentRecordingFile?.delete()
        }
        currentRecordingFile = null
    }

    fun playAudio(pathOrUri: String, onCompletion: () -> Unit): Result<Unit> {
        return try {
            stopAudio()
            val player = MediaPlayer()
            if (pathOrUri.startsWith("content://")) {
                player.setDataSource(context, Uri.parse(pathOrUri))
            } else {
                val f = File(pathOrUri)
                if (!f.exists()) return Result.failure(IllegalStateException("Audio file not found"))
                player.setDataSource(f.absolutePath)
            }
            player.setOnCompletionListener {
                stopAudio()
                onCompletion()
            }
            player.prepare()
            player.start()
            mediaPlayer = player
            Result.success(Unit)
        } catch (e: Exception) {
            stopAudio()
            Result.failure(e)
        }
    }

    fun stopAudio() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
    }

    fun deleteLocalFile(path: String): Boolean {
        return try {
            val f = File(path)
            if (f.exists() && f.absolutePath.startsWith(mediaRoot.absolutePath)) f.delete() else false
        } catch (_: Exception) {
            false
        }
    }

    suspend fun calculateStorageStats(): StorageStats = withContext(Dispatchers.IO) {
        fun folderSize(dir: File): Long =
            dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }

        val dbFile = context.getDatabasePath("aurelia_local.db")
        val dbBytes = if (dbFile.exists()) dbFile.length() else 0L
        StorageStats(
            imagesVideosBytes = folderSize(imagesDir) + folderSize(videosDir),
            audioBytes = folderSize(audioDir),
            documentsBytes = folderSize(docsDir) + folderSize(exportsDir),
            databaseBytes = dbBytes
        )
    }

    suspend fun composeLocalOutfitBoard(
        outfitName: String,
        occasion: String,
        items: List<FashionItemEntity>,
        slots: List<GarmentSlotSelection> = emptyList()
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val width = 900
            val height = 1120
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            // Soft blush cream background
            val bgPaint = Paint().apply { color = 0xFFFFF4F8.toInt() }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

            val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFF3B8D3.toInt()
                style = Paint.Style.STROKE
                strokeWidth = 4f
            }

            // Header badge
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF4A1833.toInt()
                textSize = 42f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF8C4A6B.toInt()
                textSize = 26f
            }
            canvas.drawText("AURELIA • $outfitName", 56f, 84f, titlePaint)
            canvas.drawText("Occasion: $occasion • Local Outfit Preview Board", 56f, 126f, subPaint)

            if (slots.isNotEmpty()) {
                val upperSel = slots.firstOrNull { it.slot == "UPPER" } ?: slots.firstOrNull { it.slot == "MIDDLE" }
                val lowerSel = slots.firstOrNull { it.slot == "LOWER" }
                val shoesSel = slots.firstOrNull { it.slot == "SHOES" }
                val accSel = slots.firstOrNull { it.slot == "ACCESSORY" }

                val pad = 48f
                val gap = 24f
                val mainColW = if (accSel != null) 512f else (width - pad * 2)
                val sideColLeft = pad + mainColW + gap
                val sideColW = width - pad - sideColLeft

                val verticalRows = listOfNotNull(
                    upperSel?.let { it to Triple(165f, 290f, "Upper") },
                    lowerSel?.let { it to Triple(477f, 290f, "Lower") },
                    shoesSel?.let { it to Triple(789f, 240f, "Shoes") }
                )

                val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFF321B28.toInt()
                    textSize = 22f
                    typeface = Typeface.DEFAULT_BOLD
                }
                val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFF7A5669.toInt()
                    textSize = 18f
                }

                fun drawSlotCard(slotSel: GarmentSlotSelection, rect: RectF) {
                    canvas.drawRoundRect(rect, 28f, 28f, cardPaint)
                    canvas.drawRoundRect(rect, 28f, 28f, borderPaint)

                    val imgRect = RectF(rect.left + 28f, rect.top + 16f, rect.right - 28f, rect.bottom - 72f)
                    val imageDrawn = if (slotSel.imageUri.isNotBlank()) {
                        loadBitmapSafely(slotSel.imageUri, 360, 200)?.let { bmp ->
                            canvas.drawBitmap(bmp, null, imgRect, null)
                            bmp.recycle()
                            true
                        } ?: false
                    } else false

                    if (!imageDrawn) {
                        GarmentVectorEngine.drawSelectionOnBitmapCanvas(canvas, imgRect, slotSel, showShadow = true)
                    }

                    canvas.drawText(slotSel.name.take(26), rect.left + 20f, rect.bottom - 42f, namePaint)
                    val hexLabel = String.format("#%06X", 0xFFFFFFL and slotSel.customColorHex)
                    canvas.drawText("${slotSel.category} • $hexLabel", rect.left + 20f, rect.bottom - 18f, metaPaint)
                }

                verticalRows.forEach { (slotSel, pos) ->
                    val (top, cardH, _) = pos
                    drawSlotCard(slotSel, RectF(pad, top, pad + mainColW, top + cardH))
                }

                accSel?.let { sel ->
                    drawSlotCard(sel, RectF(sideColLeft, 410f, sideColLeft + sideColW, 710f))
                }
            } else {
                val cols = 2
                val pad = 48f
                val gap = 28f
                val cardW = (width - pad * 2 - gap) / cols
                val cardH = 265f
                val displayItems = items.take(6)

                displayItems.forEachIndexed { index, item ->
                    val col = index % cols
                    val row = index / cols
                    val left = pad + col * (cardW + gap)
                    val top = 165f + row * (cardH + gap)
                    val rect = RectF(left, top, left + cardW, top + cardH)
                    canvas.drawRoundRect(rect, 28f, 28f, cardPaint)
                    canvas.drawRoundRect(rect, 28f, 28f, borderPaint)

                    val imageDrawn = if (item.imageUri.isNotBlank()) {
                        loadBitmapSafely(item.imageUri, 320, 175)?.let { bmp ->
                            val imgRect = RectF(left + 16f, top + 16f, left + cardW - 16f, top + cardH - 72f)
                            canvas.drawBitmap(bmp, null, imgRect, null)
                            bmp.recycle()
                            true
                        } ?: false
                    } else false

                    if (!imageDrawn) {
                        val swatchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = item.swatchHex.toInt()
                        }
                        val swatchRect = RectF(left + 24f, top + 24f, left + cardW - 24f, top + cardH - 76f)
                        canvas.drawRoundRect(swatchRect, 20f, 20f, swatchPaint)
                        val catPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = 0xFF3E1F2E.toInt()
                            textSize = 26f
                            typeface = Typeface.DEFAULT_BOLD
                        }
                        canvas.drawText(item.category, left + 40f, top + 108f, catPaint)
                    }

                    val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = 0xFF321B28.toInt()
                        textSize = 22f
                        typeface = Typeface.DEFAULT_BOLD
                    }
                    val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = 0xFF7A5669.toInt()
                        textSize = 18f
                    }
                    canvas.drawText(item.name.take(24), left + 20f, top + cardH - 42f, namePaint)
                    canvas.drawText("${item.category} • ${item.color}", left + 20f, top + cardH - 18f, metaPaint)
                }
            }

            val outFile = File(exportsDir, "outfit_${System.currentTimeMillis()}.png")
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
            }
            bitmap.recycle()
            Result.success(outFile.absolutePath)
        } catch (t: Throwable) {
            Result.failure(if (t is Exception) t else IllegalStateException(t.message ?: "Bitmap composition failed"))
        }
    }

    private fun loadBitmapSafely(pathOrUri: String, reqW: Int, reqH: Int): Bitmap? {
        return try {
            val bytes = if (pathOrUri.startsWith("content://")) {
                context.contentResolver.openInputStream(Uri.parse(pathOrUri))?.use { it.readBytes() }
            } else {
                val f = File(pathOrUri)
                if (f.exists()) f.readBytes() else null
            } ?: return null
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            var sample = 1
            while (opts.outWidth / sample > reqW * 2 || opts.outHeight / sample > reqH * 2) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
        } catch (_: Throwable) {
            null
        }
    }

    suspend fun exportHealthReportPdf(
        cycles: List<MenstrualCycleEntity>,
        logs: List<HealthLogEntity>
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val doc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = doc.startPage(pageInfo)
            val canvas = page.canvas
            val titlePaint = Paint().apply {
                textSize = 20f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                color = 0xFF7B2850.toInt()
            }
            val bodyPaint = Paint().apply {
                textSize = 11.5f
                color = 0xFF222222.toInt()
            }
            val mutedPaint = Paint().apply {
                textSize = 10f
                color = 0xFF666666.toInt()
            }
            var y = 52f
            canvas.drawText("AURELIA — Private Health & Cycle Summary", 40f, y, titlePaint)
            y += 22f
            val dateStr = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date())
            canvas.drawText("Generated locally on $dateStr", 40f, y, mutedPaint)
            y += 18f
            canvas.drawText("Note: Wellness log only. Predictions are estimates and do not replace medical care.", 40f, y, mutedPaint)
            y += 28f

            titlePaint.textSize = 14f
            canvas.drawText("Recorded Menstrual Cycles (${cycles.size})", 40f, y, titlePaint)
            y += 20f
            cycles.take(14).forEach { c ->
                val start = SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(c.startDateMillis))
                val line = "• Start: $start | Length: ${c.cycleLengthDays}d | Duration: ${c.periodDurationDays}d | Flow: ${c.flowLevel} | Pain: ${c.painLevel}/5"
                canvas.drawText(line, 44f, y, bodyPaint)
                y += 18f
            }
            y += 16f
            canvas.drawText("Recent Symptom & Wellness Logs (${logs.size})", 40f, y, titlePaint)
            y += 20f
            logs.take(14).forEach { l ->
                val line = "• ${l.dayKey} | Mood: ${l.mood} | Sleep: ${l.sleepHours}h (${l.sleepQuality}) | Symptoms: ${l.symptomsCsv.ifBlank { "None" }}"
                canvas.drawText(line.take(92), 44f, y, bodyPaint)
                y += 18f
            }
            doc.finishPage(page)
            val file = File(exportsDir, "aurelia_health_report_${System.currentTimeMillis()}.pdf")
            FileOutputStream(file).use { doc.writeTo(it) }
            doc.close()
            Result.success(file)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun exportWalletCsv(transactions: List<WalletTransactionEntity>): Result<File> = withContext(Dispatchers.IO) {
        try {
            val sb = StringBuilder()
            sb.appendLine("Date,Type,Title,Category,Amount,PaymentMethod,Recurring,Projected,Notes")
            val df = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            transactions.forEach { tx ->
                val date = df.format(Date(tx.dateMillis))
                val type = if (tx.isIncome) "Income" else "Expense"
                val esc = { s: String -> "\"${s.replace("\"", "\"\"")}\"" }
                sb.appendLine("${esc(date)},$type,${esc(tx.title)},${esc(tx.category)},${tx.amountString},${esc(tx.paymentMethod)},${tx.isRecurring},${tx.isProjected},${esc(tx.notes)}")
            }
            val file = File(exportsDir, "aurelia_wallet_${System.currentTimeMillis()}.csv")
            file.writeText(sb.toString())
            Result.success(file)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun exportWalletPdf(
        transactions: List<WalletTransactionEntity>,
        summaryText: String
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val doc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = doc.startPage(pageInfo)
            val canvas = page.canvas
            val titlePaint = Paint().apply {
                textSize = 20f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                color = 0xFF4A1833.toInt()
            }
            val bodyPaint = Paint().apply { textSize = 11f; color = 0xFF222222.toInt() }
            var y = 52f
            canvas.drawText("AURELIA — Wallet Financial Statement", 40f, y, titlePaint)
            y += 24f
            canvas.drawText(summaryText, 40f, y, bodyPaint)
            y += 28f
            val df = SimpleDateFormat("dd MMM yyyy", Locale.US)
            transactions.take(32).forEach { tx ->
                val sign = if (tx.isIncome) "+" else "-"
                val line = "${df.format(Date(tx.dateMillis))} | $sign${tx.amountString} | ${tx.category} | ${tx.title}"
                canvas.drawText(line.take(90), 40f, y, bodyPaint)
                y += 17f
            }
            doc.finishPage(page)
            val file = File(exportsDir, "aurelia_wallet_${System.currentTimeMillis()}.pdf")
            FileOutputStream(file).use { doc.writeTo(it) }
            doc.close()
            Result.success(file)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun shareFile(file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    fun openFile(pathOrUri: String, mimeType: String): Boolean {
        val uri = uriToShareableUri(pathOrUri) ?: return false
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType.ifBlank { "*/*" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
