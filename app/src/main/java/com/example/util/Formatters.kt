package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Formatters {
    private val thaiLocale = Locale("th", "TH")

    fun formatDateTimeThai(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy HH:mm", thaiLocale)
        return sdf.format(Date(millis))
    }

    fun formatDateTimeShort(millis: Long): String {
        val sdf = SimpleDateFormat("dd/MM HH:mm", thaiLocale)
        return sdf.format(Date(millis))
    }

    fun formatDateTimeIso(millis: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        return sdf.format(Date(millis))
    }

    fun formatCoords(lat: Double?, lng: Double?): String {
        if (lat == null || lng == null) return "ยังไม่มีพิกัด GPS"
        return String.format(Locale.US, "%.6f, %.6f", lat, lng)
    }

    fun formatMapsUrl(lat: Double, lng: Double): String =
        "https://maps.google.com/?q=$lat,$lng"

    fun copyToClipboard(context: Context, label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun openInGoogleMaps(context: Context, lat: Double, lng: Double, label: String) {
        val geoUri = Uri.parse("geo:$lat,$lng?q=$lat,$lng(${Uri.encode(label)})")
        val mapIntent = Intent(Intent.ACTION_VIEW, geoUri)
        val fallbackIntent = Intent(Intent.ACTION_VIEW, Uri.parse(formatMapsUrl(lat, lng)))
        runCatching {
            context.startActivity(mapIntent)
        }.onFailure {
            runCatching { context.startActivity(fallbackIntent) }
        }
    }

    fun openUrl(context: Context, url: String) {
        val clean = url.trim()
        if (!clean.startsWith("https://") && !clean.startsWith("http://")) return
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(clean))
            context.startActivity(intent)
        }
    }

    fun shareFile(context: Context, file: File, mimeType: String, title: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, title))
        }
    }

    fun shareQrBitmap(context: Context, bitmap: Bitmap, filename: String, title: String, text: String) {
        val dir = File(context.cacheDir, "qr_codes").apply { mkdirs() }
        val file = File(dir, "$filename.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, title))
        }
    }

    fun saveBitmapToGallery(context: Context, bitmap: Bitmap, displayName: String): Boolean {
        return try {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "$displayName.png")
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/RoadInspect")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return false
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            } ?: return false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            true
        } catch (_: Exception) {
            false
        }
    }
}
