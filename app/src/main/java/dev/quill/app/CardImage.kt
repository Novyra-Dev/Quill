package dev.quill.app

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/** Colours of a quote card: background, quote text, accent (quote mark, bar, author) and muted (source, brand). */
enum class CardStyle(val label: String, val bg: Int, val fg: Int, val accent: Int, val muted: Int) {
    DARK("Dark", 0xFF0B1220.toInt(), 0xFFF2F4F8.toInt(), 0xFFE0B25A.toInt(), 0xFF8FA0B8.toInt()),
    LIGHT("Light", 0xFFFAF7F0.toInt(), 0xFF1B1B1F.toInt(), 0xFF8A5A00.toInt(), 0xFF6B6454.toInt()),
    GOLD("Gold", 0xFFE0B25A.toInt(), 0xFF1A1305.toInt(), 0xFF5A3A00.toInt(), 0xFF6B4C10.toInt()),
    BLACK("Black", 0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFF8A8A8A.toInt());

    companion object {
        fun fromName(n: String): CardStyle = entries.firstOrNull { it.name == n } ?: DARK
    }
}

/** Draws a quote as a 1080x1350 picture for sharing. */
object CardImage {
    private const val W = 1080
    private const val H = 1350
    private const val PAD = 96f

    private fun layout(text: String, paint: TextPaint, width: Int, maxLines: Int = Int.MAX_VALUE): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setLineSpacing(0f, 1.2f)
            .setMaxLines(maxLines)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()

    fun render(q: Quote, style: CardStyle = CardStyle.DARK): Bitmap {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(style.bg)
        val width = (W - 2 * PAD).toInt()

        val bar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = style.accent }
        c.drawRect(PAD, PAD, PAD + 120f, PAD + 10f, bar)

        val mark = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.accent; textSize = 220f; typeface = Typeface.SERIF
        }
        c.drawText("“", PAD - 8f, PAD + 210f, mark)

        // Biggest font that fits the space between the quote mark and the author line.
        val top = 360f
        val maxH = H - 340f - top
        val body = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = style.fg; typeface = Typeface.SERIF }
        var size = 72f
        body.textSize = size
        var body1 = layout(q.text, body, width)
        while (body1.height > maxH && size > 28f) {
            size -= 4f
            body.textSize = size
            body1 = layout(q.text, body, width)
        }
        c.save()
        c.translate(PAD, top)
        c.clipRect(0f, 0f, width.toFloat(), maxH)
        body1.draw(c)
        c.restore()

        val who = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = style.accent; textSize = 46f; typeface = Typeface.SERIF }
        if (q.author.isNotBlank()) {
            c.save(); c.translate(PAD, H - 290f)
            layout("— " + q.author.trim(), who, width, 1).draw(c)
            c.restore()
        }
        val src = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = style.muted; textSize = 34f; typeface = Typeface.SERIF }
        if (q.source.isNotBlank()) {
            c.save(); c.translate(PAD, H - 220f)
            layout(q.source.trim(), src, width, 1).draw(c)
            c.restore()
        }

        val brand = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = style.muted; textSize = 30f; typeface = Typeface.DEFAULT_BOLD }
        c.drawText("Quill", PAD, H - 90f, brand)
        return bmp
    }

    /** Renders the card to the cache folder and opens the share sheet. Call from the main thread. */
    suspend fun share(ctx: Context, q: Quote, style: CardStyle) {
        val uri = withContext(Dispatchers.Default) {
            val dir = File(ctx.cacheDir, "cards").apply { mkdirs() }
            val f = File(dir, "quote_${q.id}.png")
            val bmp = render(q, style)
            FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", f)
        }
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri("", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(Intent.createChooser(send, null))
    }
}
