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
import java.util.EnumMap
import kotlin.math.roundToInt
import org.fundamentalos.clock.ClockFace
import org.fundamentalos.clock.ClockFrame
import org.fundamentalos.clock.ClockHost
import org.fundamentalos.clock.ClockOption
import org.fundamentalos.clock.ClockSettings

/** A clock of large digits, whose font and weight the user can choose. It can be stretched if the font can. */
abstract class DigitFace(context: Context, host: ClockHost, private val highest: Float) : ClockFace(context, host) {
    private val digits = EnumMap<Font, Digits>(Font::class.java)

    final override fun getMaxHeight(settings: ClockSettings) = if (settings.font.stretches) highest else minHeight

    final override fun getOptions(settings: ClockSettings): List<ClockOption> {
        val fonts = Font.entries.map { ClockOption.Item(it.name, context.getString(it.label)) }
        val weights = settings.font.weights
        return listOf(
            ClockOption.Choice(FONT, context.getString(R.string.font), fonts),
            ClockOption.Range(WEIGHT, context.getString(R.string.weight), weights.first, weights.last, Digits.WEIGHT),
        )
    }

    final override fun draw(canvas: Canvas, frame: ClockFrame) =
        canvas.draw(frame, digits(frame.settings.font), weight(frame))

    protected abstract fun Canvas.draw(frame: ClockFrame, digits: Digits, weight: Int)

    final override fun drawItem(canvas: Canvas, width: Float, height: Float, option: String, item: String) {
        if (option != FONT) return
        val digits = digits(Font.entries.find { it.name == item } ?: return)
        val text = digits.text("12")
        val scale = height / digits.font.digit
        canvas.drawDigits(text, width / 2 - text.bounds.centerX() * scale, height, scale)
    }

    private fun digits(font: Font) = digits.getOrPut(font) { Digits(context, font) }

    /**
     * Thinner on the always-on display, which lights fewer pixels: less power and less burn-in. It gets there in steps
     * too small to see, because each weight on the way takes time to make and is kept for the next time.
     */
    private fun weight(frame: ClockFrame): Int {
        val weights = frame.settings.font.weights
        val weight = frame.settings.getNumber(WEIGHT, weights.first, weights.last, Digits.WEIGHT)
        val thin = (weight - 200).coerceAtLeast(weights.first)
        return weight + (thin - weight) * (frame.doze * STEPS).roundToInt() / STEPS
    }

    private val ClockSettings.font
        get() = Font.entries.find { it.name == getItem(FONT) } ?: Font.Inter

    private companion object {
        const val FONT = "font"
        const val WEIGHT = "weight"
        const val STEPS = 16
    }
}

/** As the user is used to it: 09 with 24 hours, but 9 with 12. */
val ClockFrame.hour: String
    get() = if (is24Hour) twoDigits(time.hour) else ((time.hour + 11) % 12 + 1).toString()

val ClockFrame.minute: String
    get() = twoDigits(time.minute)

fun twoDigits(n: Int) = n.toString().padStart(2, '0')
