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

package org.fundamentalos.clocks.round

import android.content.Context
import org.fundamentalos.clock.ClockHost
import org.fundamentalos.clocks.kit.DialFace

/** Hands in a circle. */
class RoundClock(context: Context, host: ClockHost) : DialFace(context, host, round = true) {
    override fun getName(): String = context.getString(R.string.name)

    override fun getMinHeight() = 172f
}
