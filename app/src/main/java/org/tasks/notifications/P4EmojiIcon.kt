package org.tasks.notifications

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.icu.lang.UCharacter
import android.icu.lang.UProperty
import android.icu.text.BreakIterator
import android.os.Build

/**
 * p4 fork: an emoji typed anywhere in the task title becomes the picture of its reminder.
 */
object P4EmojiIcon {
    fun firstEmoji(text: String?): String? {
        if (text.isNullOrEmpty() || Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return null
        }
        val iterator = BreakIterator.getCharacterInstance()
        iterator.setText(text)
        var start = iterator.first()
        var end = iterator.next()
        while (end != BreakIterator.DONE) {
            val cluster = text.substring(start, end)
            val codePoint = cluster.codePointAt(0)
            // above U+2000 skips digits, # and * which also carry the emoji property
            if (codePoint > 0x2000 && UCharacter.hasBinaryProperty(codePoint, UProperty.EMOJI)) {
                return cluster
            }
            start = end
            end = iterator.next()
        }
        return null
    }

    fun bitmap(emoji: String, sizePx: Int = 192): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.textSize = sizePx * 0.78f
        paint.textAlign = Paint.Align.CENTER
        val metrics = paint.fontMetrics
        canvas.drawText(emoji, sizePx / 2f, sizePx / 2f - (metrics.ascent + metrics.descent) / 2f, paint)
        return bitmap
    }
}
