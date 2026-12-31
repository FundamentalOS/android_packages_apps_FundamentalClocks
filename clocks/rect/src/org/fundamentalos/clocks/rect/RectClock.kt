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

package org.fundamentalos.clocks.rect

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.text.format.DateFormat
import androidx.core.graphics.withRotation
import androidx.core.graphics.withSave
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min
import org.fundamentalos.clock.ClockFace
import org.fundamentalos.clock.ClockFrame
import org.fundamentalos.clock.ClockHost
import org.fundamentalos.clock.ClockSettings
import org.fundamentalos.clocks.kit.directionX
import org.fundamentalos.clocks.kit.directionY

/** Hands on a dial as wide as the display. The marks run from its edges towards the middle, and the date is on it too. */
class RectClock(context: Context, host: ClockHost) : ClockFace(context, host) {
    private val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private val number = text("'wght' 540, 'wdth' 150, 'opsz' 20").apply { letterSpacing = .01f }
    private val date = text("'wght' 600, 'opsz' 16").apply { letterSpacing = .01f }
    private var dial: Dial? = null

    override fun getName(): String = context.getString(R.string.name)

    override fun getMinHeight() = HEIGHT

    override fun getMaxHeight(settings: ClockSettings) = 340f

    override fun showsSeconds() = true

    override fun showsDate() = true

    override fun hasHands() = true

    override fun hasSecondary() = true

    override fun draw(canvas: Canvas, frame: ClockFrame) {
        val dial = dial(frame)
        canvas.drawPath(dial.hours, white)
        canvas.withSave {
            clipOutHands(dial, frame)
            drawNumbers(dial)
            drawDate(dial, frame, secondary = false)
        }
    }

    override fun drawHands(canvas: Canvas, frame: ClockFrame) {
        canvas.withDial(dial(frame)) {
            withRotation(frame.hourTurn * 360) { drawPath(HOUR, white) }
            withRotation(frame.minuteTurn * 360) { drawPath(MINUTE, white) }
            drawPath(HUB, white)
        }
    }

    override fun drawSecondary(canvas: Canvas, frame: ClockFrame) {
        val dial = dial(frame)
        white.alpha = ((1 - frame.doze) * 255).toInt()
        if (frame.doze < 1) {
            canvas.drawPath(dial.minutes, white)
            canvas.withDial(dial) { withRotation(frame.time.second * 6f) { drawPath(SECOND, white) } }
        }
        white.alpha = 255
        canvas.withSave {
            clipOutHands(dial, frame)
            drawDate(dial, frame, secondary = true)
        }
    }

    /** Only made again when it changes, not for every frame of an animation. */
    private var weekday: Weekday? = null

    private fun dial(frame: ClockFrame) =
        dial?.takeIf { it.width == frame.width && it.height == frame.height && it.dp == frame.density }
            ?: Dial(frame.width, frame.height, frame.density).also { dial = it }

    /** What only depends on the size, in pixels. */
    private class Dial(val width: Float, val height: Float, val dp: Float) {
        val x = width / 2
        val y = height / 2
        /** The size of the hands. It hardly changes, because the width stays the same. */
        val scale = min(y, x / 1.5f) / (HEIGHT / 2)

        val hours = Path().apply {
            for (i in 0 until 12) when (i) {
                // Shorter, in front of the numbers.
                0, 6 -> mark(i / 12f, 1.5f, 25f, 25f)
                3, 9 -> mark(i / 12f, 1.5f, 38f, 38f)
                else -> mark(i / 12f, 1.5f, 56f, 44f)
            }
        }
        val minutes = Path().apply { for (i in 0 until 60) if (i % 5 != 0) mark(i / 60f, 1f, 19f, 16f) }

        /**
         * A line that points to the middle, between the edge and a rectangle [insetX] and [insetY] further inside. Its ends
         * are parallel to them.
         */
        private fun Path.mark(turn: Float, line: Float, insetX: Float, insetY: Float) {
            val dx = directionX(turn)
            val dy = directionY(turn)
            val half = line * dp / 2
            fun end(w: Float, h: Float, side: Float): Pair<Float, Float> {
                // One edge of the line: all points at [side] from the middle one, up to where they leave the rectangle.
                val px = -dy * side
                val py = dx * side
                val isSide = abs(dx) * h > abs(dy) * w
                val length = if (isSide) (w - px * sign(dx)) / abs(dx) else (h - py * sign(dy)) / abs(dy)
                return x + px + dx * length to y + py + dy * length
            }
            val inX = x - insetX * dp
            val inY = y - insetY * dp
            listOf(end(x, y, -half), end(x, y, half), end(inX, inY, half), end(inX, inY, -half)).forEachIndexed { i, (px, py) ->
                if (i == 0) moveTo(px, py) else lineTo(px, py)
            }
            close()
        }

        private fun sign(v: Float) = if (v < 0) -1 else 1
    }

    private fun Canvas.drawNumbers(dial: Dial) {
        val dp = dial.dp
        number.textSize = 19.5f * dp
        val down = CAPITAL * number.textSize / 2
        drawText("12", dial.x, 38 * dp + down, number)
        drawText("6", dial.x, dial.height - 39 * dp + down, number)
        drawText("9", 54.5f * dp, dial.y + down, number)
        drawText("3", dial.width - 54.5f * dp, dial.y + down, number)
    }

    /** The days are what is read, so the weekday and the month of the lunar calendar are [secondary]. */
    private fun Canvas.drawDate(dial: Dial, frame: ClockFrame, secondary: Boolean) {
        val dp = dial.dp
        date.textSize = 16 * dp
        val first = dial.y - 9 * dp + CAPITAL * date.textSize / 2
        val second = first + 18 * dp
        val left = 94.5f * dp
        val right = dial.width - left
        val today = frame.time.toLocalDate()
        val lunar = frame.lunarDate
        if (secondary) {
            drawDay(weekday(today), left, second, dp)
            if (lunar.size == 2) drawDay(lunar[0], right, first, dp)
        } else {
            drawDay(today.dayOfMonth.toString(), left, first, dp)
            if (lunar.size == 2) drawDay(lunar[1], right, second, dp)
        }
    }

    /** A long one, such as a leap month, gets smaller and does not touch the number beside it. */
    private fun Canvas.drawDay(s: String, x: Float, y: Float, dp: Float) {
        date.textSize = 16 * dp
        date.textSize *= min(1f, 56 * dp / date.measureText(s))
        drawText(s, x, y, date)
    }

    private fun weekday(day: LocalDate): String {
        val locale = context.resources.configuration.locales[0]
        weekday?.let { if (it.day == day && it.locale == locale) return it.name }
        val name = day.format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEE"), locale))
        weekday = Weekday(day, locale, name)
        return name
    }

    private class Weekday(val day: LocalDate, val locale: Locale, val name: String)

    /** Text ends a little before the hands, so that both can be read when they meet. */
    private fun Canvas.clipOutHands(dial: Dial, frame: ClockFrame) = clipOutPath(
        Path().apply {
            for ((path, turn) in listOf(HOUR_ROOM to frame.hourTurn, MINUTE_ROOM to frame.minuteTurn))
                addPath(path, Matrix().apply {
                    setRotate(turn * 360)
                    postScale(dial.scale, dial.scale)
                    postTranslate(dial.x, dial.y)
                })
        }
    )

    /** From here on the middle of the dial is at 0, and one unit is a dp. */
    private inline fun Canvas.withDial(dial: Dial, crossinline draw: Canvas.() -> Unit) = withSave {
        translate(dial.x, dial.y)
        scale(dial.scale, dial.scale)
        draw()
    }

    private fun text(axes: String) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = Typeface.create("fundamental-sans-display", Typeface.NORMAL)
            fontVariationSettings = axes
            textAlign = Paint.Align.CENTER
        }

    private companion object {
        /** Of the design, in dp; its width is one and a half times that. */
        const val HEIGHT = 253f
        /** How high digits are, for a text size of 1. */
        const val CAPITAL = .728f

        val ClockFrame.minuteTurn get() = (time.minute + time.second / 60f) / 60
        val ClockFrame.hourTurn get() = (time.hour % 12 + minuteTurn) / 12

        // The hands point upwards from the middle of the dial.

        /** A thin line from the hub, then the wide part from [from] to [to]. */
        fun hand(from: Float, to: Float, room: Float = 0f) = Path().apply {
            addRect(-1 - room, -from - 3, 1 + room, -3f, Path.Direction.CW)
            val part = Path().apply { addRoundRect(-3 - room, -to - room, 3 + room, -from + room, 3 + room, 3 + room, Path.Direction.CW) }
            op(part, Path.Op.UNION)
            op(ring(3f, 0f), Path.Op.DIFFERENCE)
        }

        fun ring(outer: Float, inner: Float) = Path().apply {
            addCircle(0f, 0f, outer, Path.Direction.CW)
            if (inner > 0) addCircle(0f, 0f, inner, Path.Direction.CCW)
        }

        val HOUR = hand(8.4f, 71.8f)
        val MINUTE = hand(11f, 112f)
        val HOUR_ROOM = hand(8.4f, 71.8f, room = 1.5f)
        val MINUTE_ROOM = hand(11f, 112f, room = 1.5f)
        val HUB = ring(4f, 2f)
        val SECOND = ring(3f, 2f).apply {
            val line = Path().apply {
                addRoundRect(-1f, -112f, 1f, -2.5f, 1f, 1f, Path.Direction.CW)
                addRoundRect(-1f, 2.5f, 1f, 11.5f, 1f, 1f, Path.Direction.CW)
            }
            op(line, Path.Op.UNION)
        }
    }
}
