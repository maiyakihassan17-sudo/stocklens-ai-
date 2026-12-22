package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.roundToLong

object NairaFormatter {
    private val integerFormatter: NumberFormat = NumberFormat.getNumberInstance(
        Locale.Builder().setLanguage("en").setRegion("NG").build()
    ).apply {
        maximumFractionDigits = 0
        minimumFractionDigits = 0
    }

    fun format(amount: Double): String {
        val rounded = amount.roundToLong()
        val prefix = if (rounded < 0) "-₦" else "₦"
        return "$prefix${integerFormatter.format(abs(rounded))}"
    }

    fun formatCompact(amount: Double): String {
        val absVal = abs(amount)
        val sign = if (amount < 0) "-" else ""
        return when {
            absVal >= 1_000_000.0 -> "${sign}₦${String.format(Locale.US, "%.2fM", absVal / 1_000_000.0)}"
            absVal >= 100_000.0 -> "${sign}₦${String.format(Locale.US, "%.0fK", absVal / 1_000.0)}"
            else -> format(amount)
        }
    }

    fun formatRelativeTime(timestampMs: Long, nowMs: Long = System.currentTimeMillis()): String {
        val diff = (nowMs - timestampMs).coerceAtLeast(0L)
        val mins = TimeUnit.MILLISECONDS.toMinutes(diff)
        val hours = TimeUnit.MILLISECONDS.toHours(diff)
        val days = TimeUnit.MILLISECONDS.toDays(diff)
        return when {
            mins < 1 -> "Just now"
            mins < 60 -> "${mins}m ago"
            hours < 24 -> "${hours}h ago"
            days == 1L -> "1d ago"
            else -> "${days}d ago"
        }
    }

    fun daysBetween(olderMs: Long, nowMs: Long = System.currentTimeMillis()): Int {
        return TimeUnit.MILLISECONDS.toDays((nowMs - olderMs).coerceAtLeast(0L)).toInt()
    }

    fun daysUntilIsoDate(isoDate: String): Int? {
        if (isoDate.isBlank()) return null
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
            val parsed = sdf.parse(isoDate.trim()) ?: return null
            val diff = parsed.time - System.currentTimeMillis()
            TimeUnit.MILLISECONDS.toDays(diff).toInt()
        } catch (_: Exception) {
            null
        }
    }
}

object ComplianceValidator {
    private val nafdacRegex = Regex("^(NAFDAC\\s*)?[A-Z0-9]{1,3}-\\d{3,6}$", RegexOption.IGNORE_CASE)
    private val sonRegex = Regex("^(SON|NIS|SONCAP)[\\s\\-/:A-Z0-9]{3,}$", RegexOption.IGNORE_CASE)

    fun isNafdacFormatValid(code: String): Boolean {
        val clean = code.trim()
        return clean.isNotEmpty() && nafdacRegex.matches(clean)
    }

    fun isSonFormatValid(code: String): Boolean {
        val clean = code.trim()
        return clean.isNotEmpty() && sonRegex.matches(clean)
    }

    fun isNearExpiry(isoDate: String, thresholdDays: Int = 90): Boolean {
        val days = NairaFormatter.daysUntilIsoDate(isoDate) ?: return false
        return days <= thresholdDays
    }
}

object ShareHelper {
    fun shareToWhatsAppOrChooser(context: Context, message: String, phoneE164: String? = null) {
        copyToClipboard(context, message)
        val cleanPhone = phoneE164?.replace(Regex("[^0-9]"), "")
        if (!cleanPhone.isNullOrBlank()) {
            val waUrl = "https://wa.me/$cleanPhone?text=${Uri.encode(message)}"
            val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse(waUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (waIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(waIntent)
                return
            }
        }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
        val chooser = Intent.createChooser(sendIntent, "Share via WhatsApp or Messaging").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun shareToSocialPlatform(
        context: Context,
        targetPackage: String?,
        platformLabel: String,
        message: String
    ) {
        copyToClipboard(context, message)
        if (!targetPackage.isNullOrBlank()) {
            val targeted = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
                setPackage(targetPackage)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (targeted.resolveActivity(context.packageManager) != null) {
                runCatching {
                    context.startActivity(targeted)
                    return
                }
            }
        }
        val generic = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
        val chooser = Intent.createChooser(generic, "Share to $platformLabel").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }

    fun copyToClipboard(context: Context, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("StockLens Summary", text))
    }

    fun openOfficialLookupGuidance(context: Context, isPharmacyOrFood: Boolean) {
        val url = if (isPharmacyOrFood) {
            "https://greenbook.nafdac.gov.ng/"
        } else {
            "https://son.gov.ng/"
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}

object BitmapHelper {
    fun decodeScaledBitmapFromUri(context: Context, uri: Uri, maxDim: Int = 1280): Bitmap? {
        return try {
            val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
                runCatching {
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
            } ?: ExifInterface.ORIENTATION_NORMAL

            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
            var sampleSize = 1
            while (opts.outWidth / sampleSize > maxDim || opts.outHeight / sampleSize > maxDim) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return null

            val rotationDegrees = when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
            if (rotationDegrees == 0f) {
                decoded
            } else {
                val matrix = Matrix().apply { postRotate(rotationDegrees) }
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                    if (it != decoded) decoded.recycle()
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    fun decodeScaledBitmapFromResource(context: Context, resId: Int, maxDim: Int = 1280): Bitmap? {
        return try {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(context.resources, resId, opts)
            var sampleSize = 1
            while (opts.outWidth / sampleSize > maxDim || opts.outHeight / sampleSize > maxDim) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            BitmapFactory.decodeResource(context.resources, resId, decodeOpts)
        } catch (_: Exception) {
            null
        }
    }

    fun saveAuditBitmap(context: Context, bitmap: Bitmap, prefix: String = "audit"): String? {
        return try {
            val dir = File(context.filesDir, "audits").apply { mkdirs() }
            pruneOldAuditBitmaps(dir)
            val file = File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
            }
            file.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    private fun pruneOldAuditBitmaps(dir: File, maxAgeDays: Long = 30L, maxFiles: Int = 80) {
        val files = dir.listFiles()?.filter { it.isFile } ?: return
        val cutoffMs = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(maxAgeDays)
        val retained = mutableListOf<File>()
        files.forEach { file ->
            if (file.lastModified() < cutoffMs) {
                runCatching { file.delete() }
            } else {
                retained.add(file)
            }
        }
        if (retained.size > maxFiles) {
            retained.sortedByDescending { it.lastModified() }
                .drop(maxFiles)
                .forEach { file -> runCatching { file.delete() } }
        }
    }

    fun scaleBitmap(bitmap: Bitmap, maxDim: Int = 1280): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDim && h <= maxDim) return bitmap
        val ratio = minOf(maxDim.toFloat() / w, maxDim.toFloat() / h)
        return Bitmap.createScaledBitmap(
            bitmap,
            (w * ratio).toInt().coerceAtLeast(1),
            (h * ratio).toInt().coerceAtLeast(1),
            true
        )
    }
}

object DeviceTelemetryHelper {
    @SuppressLint("HardwareIds")
    fun getDeviceStampId(context: Context): String {
        val androidId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
            ?.takeLast(4)?.uppercase(Locale.US) ?: "8821"
        val model = Build.MODEL.take(4).uppercase(Locale.US).replace(" ", "")
        return "SL-$model-$androidId"
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchGpsCoordinatesOrFallback(context: Context, fallbackGps: String): Pair<String, Boolean> {
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!fineGranted && !coarseGranted) {
            return fallbackGps to false
        }

        return suspendCancellableCoroutine { cont ->
            try {
                val client = LocationServices.getFusedLocationProviderClient(context)
                client.lastLocation
                    .addOnSuccessListener { loc ->
                        if (loc != null) {
                            val latDir = if (loc.latitude >= 0) "N" else "S"
                            val lonDir = if (loc.longitude >= 0) "E" else "W"
                            val formatted = String.format(
                                Locale.US,
                                "%.4f° %s, %.4f° %s",
                                abs(loc.latitude),
                                latDir,
                                abs(loc.longitude),
                                lonDir
                            )
                            if (cont.isActive) cont.resume(formatted to true)
                        } else {
                            if (cont.isActive) cont.resume(fallbackGps to false)
                        }
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(fallbackGps to false)
                    }
            } catch (_: Exception) {
                if (cont.isActive) cont.resume(fallbackGps to false)
            }
        }
    }

    fun observeNetworkConnectivity(context: Context): Flow<Boolean> = callbackFlow {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        fun checkOnline(): Boolean {
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }
        trySend(checkOnline())

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(true)
            }

            override fun onLost(network: Network) {
                trySend(checkOnline())
            }
        }
        cm.registerDefaultNetworkCallback(callback)
        awaitClose { cm.unregisterNetworkCallback(callback) }
    }
}
