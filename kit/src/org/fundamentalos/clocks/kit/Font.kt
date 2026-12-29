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

import androidx.annotation.FontRes
import androidx.annotation.StringRes

/**
 * A font for large digits. The names are what is saved.
 *
 * @param digit height of the digits for a text size of 1000
 * @param stretches whether it has an axis for the height, so that high digits keep the width of their lines
 */
enum class Font(
    @param:StringRes val label: Int,
    @param:FontRes val res: Int,
    val digit: Float,
    val weights: IntRange,
    val stretches: Boolean = false,
) {
    Inter(R.string.font_inter, R.font.fundamental_numerals, 728f, 200..800, true),
    Rounded(R.string.font_rounded, R.font.clock_rounded, 728f, 200..800, true),
    Serif(R.string.font_serif, R.font.clock_serif, 649f, 200..800),
    Geometric(R.string.font_geometric, R.font.clock_geometric, 700f, 300..700),

    /** The first one with gaps, which [Digits] cuts. */
    Stencil(R.string.font_stencil, R.font.fundamental_numerals, 728f, 200..800),
}
