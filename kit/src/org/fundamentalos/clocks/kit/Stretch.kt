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

import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF

/**
 * Makes digits higher but not wider: the text gets larger and the font as much narrower. Larger text has thicker lines
 * too, so the weight goes down until they are as thick as before.
 *
 * Both the width and the lines of the font change evenly between a few weights and widths, which are measured once.
 */
internal class Stretch(private val font: Font, paint: Paint) {
    private class Sample(val width: Float, val line: Float)

    private val weights = floatArrayOf(100f, 400f, 800f)
    private val narrow: List<Sample>
    private val normal: List<Sample>

    init {
        val p = Paint(paint).apply { textSize = 1000f }
        narrow = weights.map { p.measure(it, NARROWEST) }
        normal = weights.map { p.measure(it, 100f) }
    }

    private fun Paint.measure(weight: Float, width: Float): Sample {
        fontVariationSettings = font.axes(weight, width)
        val zero = Path().also { getTextPath("0", 0, 1, 0f, 0f, it) }
        val all = RectF().also { zero.computeBounds(it, true) }
        val slice = Path().apply { addRect(all.left, all.centerY() - 1, all.centerX(), all.centerY() + 1, Path.Direction.CW) }
        slice.op(zero, Path.Op.INTERSECT)
        return Sample(measureText("00:00"), RectF().also { slice.computeBounds(it, true) }.width())
    }

    /** For digits that are [times] as high as usual, but as wide and with lines as thick as usual with [weight]. */
    fun axes(times: Float, weight: Int): String {
        val width = normal.at(weight.toFloat()) { it.width } / times
        val line = normal.at(weight.toFloat()) { it.line } / times
        // The highest weight whose lines are not too thick, and which gets narrow enough.
        var low = weights.first()
        var high = weight.toFloat()
        repeat(12) {
            val w = (low + high) / 2
            val part = part(w, width)
            val thin = narrow.at(w) { it.line } * (1 - part) + normal.at(w) { it.line } * part <= line
            if (thin && narrow.at(w) { it.width } <= width) low = w else high = w
        }
        return font.axes(low, NARROWEST + (100 - NARROWEST) * part(low, width))
    }

    /** Where between the narrowest and the normal width the text is [width] wide, from 0 to 1. */
    private fun part(weight: Float, width: Float): Float {
        val min = narrow.at(weight) { it.width }
        return ((width - min) / (normal.at(weight) { it.width } - min)).coerceIn(0f, 1f)
    }

    private inline fun List<Sample>.at(weight: Float, value: (Sample) -> Float): Float {
        val i = if (weight < weights[1]) 0 else 1
        val t = (weight - weights[i]) / (weights[i + 1] - weights[i])
        return value(this[i]) * (1 - t) + value(this[i + 1]) * t
    }

    private companion object {
        /** The least the font can do, in percent. */
        const val NARROWEST = 33f
    }
}
