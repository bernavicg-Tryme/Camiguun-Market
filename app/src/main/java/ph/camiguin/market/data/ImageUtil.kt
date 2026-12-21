package ph.camiguin.market.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

object ImageUtil {
    /**
     * Resize a photo to maxWidth px, fix the rotation from the camera, and compress it as JPEG.
     * Photos are sampled down first, so a big camera photo does not run out of memory on a low-end phone.
     */
    suspend fun compress(context: Context, uri: Uri, maxWidth: Int = 1080): ByteArray =
        withContext(Dispatchers.IO) {
            val bitmap = decode(context, uri, maxWidth)
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 80, out)
            out.toByteArray()
        }

    private fun decode(context: Context, uri: Uri, maxWidth: Int): Bitmap {
        val resolver = context.contentResolver

        // 1. Read the image size only, so we can pick a sample size.
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val width = bounds.outWidth
        if (width <= 0) throw IllegalStateException("Dili mabasa ang picture.")

        var sample = 1
        while (width / (sample * 2) >= maxWidth) sample *= 2

        // 2. Decode the photo at the sample size.
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val raw = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            ?: throw IllegalStateException("Dili mabasa ang picture.")

        // 3. Scale down to maxWidth if it is still bigger.
        val ratio = minOf(1f, maxWidth.toFloat() / raw.width)
        val scaled = if (ratio < 1f) {
            Bitmap.createScaledBitmap(
                raw,
                (raw.width * ratio).toInt(),
                (raw.height * ratio).toInt(),
                true
            )
        } else {
            raw
        }

        // 4. Fix the rotation some phone cameras add to the file.
        val degrees = resolver.openInputStream(uri)?.use { input ->
            when (ExifInterface(input).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f

        if (degrees == 0f) return scaled
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(scaled, 0, 0, scaled.width, scaled.height, matrix, true)
    }
}
