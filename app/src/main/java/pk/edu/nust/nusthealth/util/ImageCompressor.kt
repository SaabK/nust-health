package pk.edu.nust.nusthealth.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.InputStream

/**
 * Turns whatever photo the student picks into a small square JPEG suitable
 * for storing inside a Firestore document (hard limit is 1 MB, we aim for
 * well under 50 KB so profile screens load instantly).
 */
object ImageCompressor {

    private const val AVATAR_SIZE = 256
    private const val MAX_BYTES = 45_000

    /** Blocking work: call from a background dispatcher. Returns null if the image can't be read. */
    fun compressToAvatar(context: Context, uri: Uri): ByteArray? {
        val resolver = context.contentResolver

        // Pass 1: read only the dimensions, so a 12 MP photo isn't loaded in full.
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        // Pass 2: decode at a reduced size, but never smaller than the avatar.
        var sample = 1
        val shortSide = minOf(bounds.outWidth, bounds.outHeight)
        while (shortSide / (sample * 2) >= AVATAR_SIZE) sample *= 2

        val decoded = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return null

        // Camera photos often store rotation as metadata instead of rotating
        // the pixels. Without this, portrait photos would come out sideways.
        val rotation = resolver.openInputStream(uri)?.use { readRotationDegrees(it) } ?: 0
        val upright = if (rotation != 0) {
            val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        } else decoded

        // Center-crop to a square, then scale to the final size.
        val side = minOf(upright.width, upright.height)
        val cropped = Bitmap.createBitmap(
            upright,
            (upright.width - side) / 2,
            (upright.height - side) / 2,
            side,
            side
        )
        val avatar = Bitmap.createScaledBitmap(cropped, AVATAR_SIZE, AVATAR_SIZE, true)

        // Lower the JPEG quality until the file is small enough.
        var quality = 85
        var bytes: ByteArray
        do {
            val out = ByteArrayOutputStream()
            avatar.compress(Bitmap.CompressFormat.JPEG, quality, out)
            bytes = out.toByteArray()
            quality -= 10
        } while (bytes.size > MAX_BYTES && quality >= 35)

        return bytes
    }

    private fun readRotationDegrees(stream: InputStream): Int {
        return try {
            when (ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90
                ExifInterface.ORIENTATION_ROTATE_180 -> 180
                ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }
        } catch (e: Exception) {
            0
        }
    }
}