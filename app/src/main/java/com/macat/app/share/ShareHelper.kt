package com.macat.app.share

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

enum class ShareTarget(val packages: List<String>) {
    INSTAGRAM(listOf("com.instagram.android")),
    WHATSAPP(listOf("com.whatsapp", "com.whatsapp.w4b")),
    X(listOf("com.twitter.android")),
    FACEBOOK(listOf("com.facebook.katana", "com.facebook.lite")),
    TELEGRAM(listOf("org.telegram.messenger", "org.telegram.messenger.web")),
    OTHER(emptyList()),
}

/** Share = redirect only (PLAN.md §5): open the target app with the image attached; MaCat never posts. */
object ShareHelper {

    fun installedPackage(context: Context, target: ShareTarget): String? =
        target.packages.firstOrNull { isInstalled(context, it) }

    private fun isInstalled(context: Context, pkg: String): Boolean = try {
        context.packageManager.getPackageInfo(pkg, 0); true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

    fun uriFor(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    /** Returns false when the target app is missing (caller then offers the share sheet). */
    fun share(context: Context, file: File, target: ShareTarget, mime: String = "image/png"): Boolean {
        val uri = uriFor(context, file)
        val base = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        if (target == ShareTarget.OTHER) {
            context.startActivity(Intent.createChooser(base, "Bagikan").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return true
        }
        val pkg = installedPackage(context, target) ?: return false
        return try {
            context.startActivity(base.setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    /** Puts the image on the clipboard (content URI from our FileProvider; readers get a temporary grant). */
    fun copyImage(context: Context, file: File, label: String) {
        val uri = uriFor(context, file)
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        cm.setPrimaryClip(android.content.ClipData.newUri(context.contentResolver, label, uri))
    }

    /** Opens an original photo in the phone's gallery app. */
    fun openInGallery(context: Context, uri: Uri) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "image/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    /** "Rute ke sini": hands the coordinates to any maps app via geo: */
    fun openRoute(context: Context, lat: Double, lng: Double, label: String) {
        val uri = Uri.parse("geo:$lat,$lng?q=$lat,$lng(${Uri.encode(label)})")
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
}
