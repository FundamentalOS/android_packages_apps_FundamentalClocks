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

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Where a hand points to after a [turn], from 0 to 1 around the dial.

fun directionX(turn: Float) = sin(turn * 2 * PI.toFloat())

fun directionY(turn: Float) = -cos(turn * 2 * PI.toFloat())
