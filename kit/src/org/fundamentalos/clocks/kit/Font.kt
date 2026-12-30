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
import android.graphics.Typeface
import androidx.annotation.FontRes
import androidx.annotation.StringRes

/**
 * A font for large digits. The names are what is saved.
 *
 * @param res the font, or 0 for Fundamental Numerals, which is part of the system
 * @param digit height of the digits for a text size of 1000
 * @param round how round the corners are, for Fundamental Numerals
 * @param stretches whether it has an axis for the height, so that high digits keep the width of their lines
 */
enum class Font(
    @param:StringRes val label: Int,
    @param:FontRes val res: Int,
    val digit: Float,
    val weights: IntRange,
    val stretches: Boolean = false,
    val round: Int = 0,
) {
    Inter(R.string.font_inter, 0, 728f, 200..800, true),
    Rounded(R.string.font_rounded, 0, 728f, 200..800, true, round = 100),
    Serif(R.string.font_serif, R.font.clock_serif, 649f, 200..800),
    Geometric(R.string.font_geometric, R.font.clock_geometric, 700f, 300..700),

    /** The first one with gaps, which [Digits] cuts. */
    Stencil(R.string.font_stencil, 0, 728f, 200..800);

    fun typeface(context: Context): Typeface =
        if (res == 0) Typeface.create("fundamental-numerals", Typeface.NORMAL) else context.resources.getFont(res)

    /** [height] is that of the digits, for a text size of 1000. */
    fun axes(height: Float, weight: Int) =
        buildString {
            append("'wght' $weight")
            if (res == 0) append(", 'ROND' $round")
            if (stretches) append(", 'HGHT' ${height / digit * 100}")
        }
}
