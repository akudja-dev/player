package phanan.koel.app.widgets

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

/** Widgets can't load images themselves; covers are fetched into bitmaps first. */
object WidgetArtwork {
    private const val PIXEL_SIZE = 256
    private const val ARTWORK_FOLDER = "widget-artwork"
    private const val ARTWORK_NAME_LENGTH = 24
    private const val ARTWORK_QUALITY = 85
    private const val ARTWORK_KEEP = 40

    suspend fun load(context: Context, url: String?): Bitmap? {
        if (url.isNullOrBlank()) return null
        read(context, url)?.let { return it }
        val fetched = fetch(context, url) ?: return null
        write(context, url, fetched)
        return fetched
    }

    private suspend fun fetch(context: Context, url: String): Bitmap? {
        val request = ImageRequest.Builder(context)
            .data(url)
            .size(PIXEL_SIZE)
            .allowHardware(false)
            .build()
        return SingletonImageLoader.get(context).execute(request).image?.toBitmap()
    }

    /**
     * Covers are kept in files named after the URL, as iOS keeps them in the app group, so a widget
     * redraws what it showed before even when the server can't be reached and doesn't wait on a
     * download while the launcher is still willing to draw it.
     */
    private fun fileFor(context: Context, url: String): File =
        File(context.cacheDir, "$ARTWORK_FOLDER/${digest(url).take(ARTWORK_NAME_LENGTH)}.jpg")

    private fun read(context: Context, url: String): Bitmap? =
        runCatching { BitmapFactory.decodeFile(fileFor(context, url).absolutePath) }.getOrNull()

    private fun write(context: Context, url: String, bitmap: Bitmap) = runCatching {
        val file = fileFor(context, url)
        file.parentFile?.mkdirs()
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.JPEG, ARTWORK_QUALITY, it) }
        trim(context)
    }

    /** Keeps the folder from growing with every album ever heard: the newest covers stay. */
    private fun trim(context: Context) {
        val files = File(context.cacheDir, ARTWORK_FOLDER).listFiles()?.toList().orEmpty()
        files.sortedByDescending(File::lastModified).drop(ARTWORK_KEEP).forEach(File::delete)
    }

    private fun digest(value: String): String =
        MessageDigest.getInstance("SHA-256").digest(value.toByteArray()).joinToString("") { "%02x".format(it.toInt() and 0xff) }

    suspend fun preload(context: Context, urls: List<String?>): Map<String?, Bitmap?> =
        urls.distinct().associateWith { load(context, it) }
}

/** Covers for [urls], starting from [preloaded] and fetching any that change. */
@Composable
fun rememberWidgetCovers(context: Context, urls: List<String?>, preloaded: Map<String?, Bitmap?>): Map<String?, Bitmap?> =
    produceState(preloaded, urls) {
        value = urls.distinct().associateWith { url -> preloaded[url] ?: WidgetArtwork.load(context, url) }
    }.value
