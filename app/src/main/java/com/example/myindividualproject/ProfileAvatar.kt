package com.example.myindividualproject

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.net.Uri
import android.os.Build
import android.util.Base64
import android.widget.ImageView
import androidx.core.graphics.drawable.RoundedBitmapDrawableFactory
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest

private const val MAX_AVATAR_SIZE = 512

private fun avatarFile(context: Context, account: Account): File {
    val key = "${account.projectId}\n${account.uid}".toByteArray()
    val digest = MessageDigest.getInstance("SHA-256").digest(key)
    val encoded = Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    return File(context.noBackupFilesDir, "avatar_$encoded.png")
}

internal fun readAvatar(context: Context, account: Account): Bitmap? = try {
    avatarFile(context, account).inputStream().use { BitmapFactory.decodeStream(it) }
} catch (_: IOException) {
    null
}

internal fun writeAvatar(context: Context, account: Account, bitmap: Bitmap?) {
    val file = avatarFile(context, account)
    if (bitmap == null) {
        if (!file.delete() && file.exists()) throw IOException("Avatar could not be deleted")
        return
    }
    val pending = File.createTempFile("avatar_", ".tmp", context.noBackupFilesDir)
    try {
        FileOutputStream(pending).use { output ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                throw IOException("Avatar could not be encoded")
            }
            output.fd.sync()
        }
        if (!pending.renameTo(file)) throw IOException("Avatar could not be replaced")
    } finally {
        pending.delete()
    }
}

internal fun decodeAvatar(context: Context, uri: Uri): Bitmap {
    val resolver = context.contentResolver
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        return ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, info, _ ->
            val largestSide = maxOf(info.size.width, info.size.height)
            if (largestSide > MAX_AVATAR_SIZE) {
                decoder.setTargetSize(
                    (info.size.width.toLong() * MAX_AVATAR_SIZE / largestSide).toInt().coerceAtLeast(1),
                    (info.size.height.toLong() * MAX_AVATAR_SIZE / largestSide).toInt().coerceAtLeast(1)
                )
            }
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
    }

    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
    if (options.outWidth <= 0 || options.outHeight <= 0) throw IOException("Invalid image")
    options.inSampleSize = Integer.highestOneBit((maxOf(options.outWidth, options.outHeight) / MAX_AVATAR_SIZE).coerceAtLeast(1))
    options.inJustDecodeBounds = false
    return resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
        ?: throw IOException("Image could not be decoded")
}

internal fun ImageView.showAvatar(bitmap: Bitmap?) {
    if (bitmap == null) {
        setImageResource(R.drawable.profile_avatar)
        return
    }
    val border = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(context.getColor(R.color.surface))
        setStroke(context.dp(1), context.getColor(R.color.accent))
    }
    val photo = RoundedBitmapDrawableFactory.create(resources, bitmap).apply { isCircular = true }
    val size = context.dp(100)
    val inset = context.dp(1)
    val avatar = LayerDrawable(arrayOf(border, photo)).apply {
        setLayerSize(0, size, size)
        setLayerSize(1, size - 2 * inset, size - 2 * inset)
        setLayerInset(1, inset, inset, inset, inset)
    }
    setImageDrawable(avatar)
}
