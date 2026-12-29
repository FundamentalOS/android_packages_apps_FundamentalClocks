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
import android.graphics.PointF
import android.graphics.RectF
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import org.fundamentalos.clock.ClockFace
import org.fundamentalos.clock.ClockFrame
import org.fundamentalos.clock.ClockHost

/** A clock with hands, [round] or as wide as there is space. */
abstract class DialFace(context: Context, host: ClockHost, private val round: Boolean) : ClockFace(context, host) {
    private val digits by lazy { Digits(context, Font.Inter) }
    private val numbers by lazy { listOf("12", "03", "06", "09").map { digits.text(it) } }
    private val line =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }

    final override fun showsSeconds() = true

    final override fun draw(canvas: Canvas, frame: ClockFrame) {
        val dial = Dial(frame)
        canvas.drawFrame(dial, frame)
        canvas.drawMarks(dial, frame)
        canvas.drawHands(dial, frame)
    }

    /** The shape of the frame, in pixels. */
    private inner class Dial(frame: ClockFrame) {
        val x = frame.width / 2
        val y = frame.height / 2
        val radius = min(frame.width, frame.height) / 2
        val halfWidth = if (round) radius else x
        val halfHeight = if (round) radius else y
        val corner = if (round) radius else 34 * frame.density

        /** The point on the frame in the direction [turn], moved inwards by [inset]. */
        fun edge(turn: Float, inset: Float): PointF {
            val dx = directionX(turn)
            val dy = directionY(turn)
            if (round) return PointF(x + dx * (radius - inset), y + dy * (radius - inset))
            val w = halfWidth - inset
            val h = halfHeight - inset
            var length = min(if (abs(dx) < 1e-4f) 1e9f else w / abs(dx), if (abs(dy) < 1e-4f) 1e9f else h / abs(dy))
            // In a corner the ray has to stop at the arc.
            val r = (corner - inset).coerceAtLeast(0f)
            val cx = w - r
            val cy = h - r
            if (abs(dx) * length > cx && abs(dy) * length > cy) {
                val along = abs(dx) * cx + abs(dy) * cy
                length = along + sqrt((along * along - (cx * cx + cy * cy - r * r)).coerceAtLeast(0f))
            }
            return PointF(x + dx * length, y + dy * length)
        }
    }

    private fun Canvas.drawFrame(dial: Dial, frame: ClockFrame) {
        val width = 1.2f * frame.density
        val bounds = RectF(-dial.halfWidth, -dial.halfHeight, dial.halfWidth, dial.halfHeight)
        bounds.offset(dial.x, dial.y)
        bounds.inset(width / 2, width / 2)
        drawPath(host.roundRect(bounds, dial.corner - width / 2), line(width))
    }

    private fun Canvas.drawMarks(dial: Dial, frame: ClockFrame) {
        val dp = frame.density
        for (i in 0 until 60) {
            val isHour = i % 5 == 0
            if (!isHour && frame.doze >= 1) continue
            val from = dial.edge(i / 60f, 5 * dp)
            val to = dial.edge(i / 60f, (if (isHour && i % 15 != 0) 15 else 10) * dp)
            val paint = if (isHour) line(1.6f * dp) else line(dp, .75f * (1 - frame.doze))
            drawLine(from.x, from.y, to.x, to.y, paint)
        }
        val scale = 15 * dp / 1000 / .7f
        numbers.forEachIndexed { i, number ->
            val middle = dial.edge(i / 4f, (if (i % 2 == 0) 22 else 30) * dp)
            val x = middle.x - number.bounds.centerX() * scale
            drawDigits(number, x, middle.y + digits.font.digit * scale / 2, scale)
        }
    }

    private fun Canvas.drawHands(dial: Dial, frame: ClockFrame) {
        val dp = frame.density
        val seconds = frame.time.second + frame.time.nano / 1e9f
        val minutes = frame.time.minute + seconds / 60
        fun hand(turn: Float, from: Float, to: Float, paint: Paint) {
            val dx = directionX(turn)
            val dy = directionY(turn)
            drawLine(dial.x + dx * from, dial.y + dy * from, dial.x + dx * to, dial.y + dy * to, paint)
        }
        val reach = dial.radius - 43 * dp // ends before the numbers
        hand((frame.time.hour % 12 + minutes / 60) / 12, 0f, reach * .62f, line(4 * dp))
        hand(minutes / 60, 0f, reach, line(4 * dp))
        if (frame.doze < 1) hand(seconds / 60, -10 * dp, dial.radius - 12 * dp, line(1.2f * dp, 1 - frame.doze))
        drawCircle(dial.x, dial.y, 4 * dp, dot)
    }

    private fun line(width: Float, alpha: Float = 1f) =
        line.apply {
            strokeWidth = width
            color = Color.argb((alpha * 255).roundToInt(), 255, 255, 255)
        }
}

private fun directionX(turn: Float) = sin(turn * 2 * PI.toFloat())

private fun directionY(turn: Float) = -cos(turn * 2 * PI.toFloat())
