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

package org.fundamentalos.clocks.digital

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

/** The time in one line. */
class DigitalClock(context: Context, host: ClockHost) : DigitFace(context, host, highest = 240f) {
    override fun getName(): String = context.getString(R.string.name)

    override fun getMinHeight() = 96f

    override fun Canvas.draw(frame: ClockFrame, digits: Digits, weight: Weight) {
        // The width sets the size of the digits, so that it stays the same all day.
        val usual = min(minHeight * frame.density, frame.height)
        val scale = min(usual / digits.font.digit, frame.width * .91f / digits.widest)
        val text = digits.text(frame.hour + ":" + frame.minute, frame.height / scale, weight)
        // On a narrow screen the font may not get narrow enough: then the digits are not quite as high.
        val fit = min(scale, frame.width / text.advance)
        drawDigits(text, (frame.width - text.advance * fit) / 2, frame.height, fit)
    }
}
