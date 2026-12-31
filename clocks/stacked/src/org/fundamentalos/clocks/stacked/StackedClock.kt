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

package org.fundamentalos.clocks.stacked

import android.content.Context
import android.graphics.Canvas
import kotlin.math.min
import org.fundamentalos.clock.ClockFrame
import org.fundamentalos.clock.ClockHost
import org.fundamentalos.clocks.kit.DigitFace
import org.fundamentalos.clocks.kit.Digits
import org.fundamentalos.clocks.kit.Weight
import org.fundamentalos.clocks.kit.drawDigits
import org.fundamentalos.clocks.kit.hour
import org.fundamentalos.clocks.kit.minute

/** The hour above the minute. */
class StackedClock(context: Context, host: ClockHost) : DigitFace(context, host, highest = 440f) {
    override fun getName(): String = context.getString(R.string.name)

    override fun getMinHeight() = 218f

    override fun Canvas.draw(frame: ClockFrame, digits: Digits, weight: Weight) {
        val line = (frame.height - 18 * frame.density) / 2
        val scale = min(100 * frame.density, line) / digits.font.digit
        // Two digits with 12 hours as well, or the lines would not be equally wide.
        for ((text, baseline) in listOf(frame.hour.padStart(2, '0') to line, frame.minute to frame.height)) {
            val shape = digits.text(text, line / scale, weight, equal = true)
            drawDigits(shape, (frame.width - shape.advance * scale) / 2, baseline, scale)
        }
    }
}
