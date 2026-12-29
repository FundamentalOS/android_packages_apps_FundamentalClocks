/*
 * Copyright (C) 2026 FundamentalOS
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.fundamentalos.clocks.kit

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.core.graphics.withTranslation
import kotlin.math.roundToInt

/** The digits of a [font] as outlines, so that they can be placed by their edges and not by the line height. */
class Digits(context: Context, val font: Font) {
    private val paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = context.resources.getFont(font.res)
            textSize = 1000f
            hinting = Paint.HINTING_OFF // keeps the curves exactly as drawn
            isLinearText = true
        }

    /** The first digit starts at 0, and the baseline is at 0. */
    class Text(val path: Path, val advance: Float) {
        val bounds = RectF().also { path.computeBounds(it, true) }
    }

    private val cache =
        object : LinkedHashMap<Triple<String, Int, Int>, Text>(16, .75f, true) {
            // Two lines in all the steps of ClockFace.weight.
            override fun removeEldestEntry(eldest: Map.Entry<Triple<String, Int, Int>, Text>) = size > 64
        }

    /** Of "00:00" when it is widest, so that the size does not depend on the time or the weight. */
    val widest: Float = text("00:00", weight = font.weights.last).bounds.width()

    /**
     * [s] with digits that are [height] units high, if the font can do that. A new height or weight is a new instance of
     * the font, which takes a few milliseconds.
     */
    fun text(s: String, height: Float = font.digit, weight: Int = WEIGHT): Text =
        cache.getOrPut(Triple(s, height.roundToInt(), weight)) {
            val stretch = if (font.stretches) ", 'HGHT' ${height / font.digit * 100}" else ""
            paint.fontVariationSettings = "'wght' $weight$stretch"
            val path = Path().also { paint.getTextPath(s, 0, s.length, 0f, 0f, it) }
            if (font == Font.Stencil) path.op(gaps(s, height, weight), Path.Op.DIFFERENCE)
            Text(path, paint.measureText(s))
        }

    /** One upright gap through the middle of every digit; the 1 needs none. */
    private fun gaps(s: String, height: Float, weight: Int) =
        Path().apply {
            val gap = 34f + .03f * weight
            var x = 0f
            for (c in s) {
                val width = paint.measureText(c.toString())
                if (c.isDigit() && c != '1') {
                    val left = x + width * (if (c == '4') .38f else .5f) - gap / 2
                    addRect(left, -height - 50, left + gap, 50f, Path.Direction.CW)
                }
                x += width
            }
        }

    companion object {
        const val WEIGHT = 500
    }
}

private val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }

/** [x] and [baseline] are in pixels, [scale] is that of the units of [text]. */
fun Canvas.drawDigits(text: Digits.Text, x: Float, baseline: Float, scale: Float) =
    withTranslation(x, baseline) {
        scale(scale, scale)
        drawPath(text.path, white)
    }
