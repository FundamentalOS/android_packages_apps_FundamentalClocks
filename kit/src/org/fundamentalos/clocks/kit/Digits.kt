/*
 * Copyright (C) 2026-2027 FundamentalOS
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

/**
 * How heavy digits are: [lit], and [thin] on the always-on display, which lights fewer pixels: less power and less
 * burn-in. [doze] is how far the phone has gone there, from 0 to 1.
 */
class Weight(val lit: Int, val thin: Int, val doze: Float)

/** The digits of a [font] as outlines, so that they can be placed by their edges and not by the line height. */
class Digits(context: Context, val font: Font) {
    private val paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = font.typeface(context)
            textSize = 1000f
            hinting = Paint.HINTING_OFF // keeps the curves exactly as drawn
            isLinearText = true
        }

    /** The first digit starts at 0, and the baseline is at 0. */
    class Text(val path: Path, val advance: Float) {
        val bounds = RectF().also { path.computeBounds(it, true) }
    }

    private data class Key(val s: String, val height: Int, val weight: Int, val equal: Boolean)

    private val cache =
        object : LinkedHashMap<Key, Text>(16, .75f, true) {
            // Two lines in all the steps between two weights.
            override fun removeEldestEntry(eldest: Map.Entry<Key, Text>) = size > 64
        }

    private val stretch by lazy { Stretch(font, paint) }

    /** Of the widest time at the highest weight, so that the size does not depend on the time or the weight. */
    val widest: Float = listOf("00:00", "04:44").maxOf { text(it, weight = font.weights.last).bounds.width() }

    /**
     * [s] with digits that are [height] units high, if the font can do that. A new height or weight is a new instance of
     * the font, which takes a few milliseconds.
     *
     * @param equal whether all digits are equally wide, for lines that stand above each other
     */
    fun text(s: String, height: Float = font.digit, weight: Int = WEIGHT, equal: Boolean = false): Text =
        cache.getOrPut(Key(s, height.roundToInt(), weight, equal)) {
            paint.fontFeatureSettings = if (equal) "tnum" else null
            val times = if (font.stretches) height / font.digit else 1f
            paint.textSize = 1000 * times
            paint.fontVariationSettings = if (times > 1) stretch.axes(times, weight) else font.axes(weight.toFloat())
            val path = Path().also { paint.getTextPath(s, 0, s.length, 0f, 0f, it) }
            if (font == Font.Stencil) path.op(gaps(s, height, weight), Path.Op.DIFFERENCE)
            Text(path, paint.measureText(s))
        }

    /**
     * The same on the way to the always-on display. Where possible, what is in between is made of the outlines at both
     * ends, because each weight on the way is an instance of the font.
     */
    fun text(s: String, height: Float, weight: Weight, equal: Boolean = false): Text {
        if (weight.doze <= 0 || weight.thin == weight.lit) return text(s, height, weight.lit, equal)
        if (weight.doze >= 1) return text(s, height, weight.thin, equal)
        val lit = text(s, height, weight.lit, equal)
        val thin = text(s, height, weight.thin, equal)
        // The system joins strokes that overlap and we cut the gaps. After that, weights may have different points.
        if (font == Font.Stencil || !lit.path.isInterpolatable(thin.path)) {
            val step = (weight.doze * STEPS).roundToInt() // too small to see
            return text(s, height, weight.lit + (weight.thin - weight.lit) * step / STEPS, equal)
        }
        val path = Path().also { thin.path.interpolate(lit.path, weight.doze, it) } // 1 is the first of the two
        return Text(path, lit.advance + (thin.advance - lit.advance) * weight.doze)
    }

    /** One upright gap through the middle of every digit; the 1 needs none. */
    private fun gaps(s: String, height: Float, weight: Int) =
        Path().apply {
            val gap = 34f + .03f * weight
            var x = 0f
            val widths = FloatArray(s.length).also { paint.getTextWidths(s, it) } // with the kerning
            for ((i, c) in s.withIndex()) {
                val width = widths[i]
                if (c.isDigit() && c != '1') {
                    val left = x + width * (if (c == '4') .38f else .5f) - gap / 2
                    addRect(left, -height - 50, left + gap, 50f, Path.Direction.CW)
                }
                x += width
            }
        }

    companion object {
        const val WEIGHT = 500
        private const val STEPS = 16
    }
}

private val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }

/** [x] and [baseline] are in pixels, [scale] is that of the units of [text]. */
fun Canvas.drawDigits(text: Digits.Text, x: Float, baseline: Float, scale: Float) =
    withTranslation(x, baseline) {
        scale(scale, scale)
        drawPath(text.path, white)
    }
