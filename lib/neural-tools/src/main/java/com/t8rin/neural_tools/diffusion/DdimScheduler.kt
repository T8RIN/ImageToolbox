/*
 * ImageToolbox is an image editor for android
 * Copyright (c) 2026 T8RIN (Malik Mukhametzyanov)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * You should have received a copy of the Apache License
 * along with this program.  If not, see <http://www.apache.org/licenses/LICENSE-2.0>.
 */

package com.t8rin.neural_tools.diffusion

import kotlin.math.sqrt

/** Scaled-linear training schedule, deterministic DDIM (eta = 0). */
internal class DdimScheduler(val steps: Int, private val leadingTimesteps: Int? = null) {
    constructor(model: DiffusionModel, params: DiffusionParams) : this(
        steps = model.steps(params),
        // Keep the full step count but start closer to the prepared background without a prompt.
        leadingTimesteps = when {
            model != DiffusionModel.SdxlInpainting -> null
            params.prompt.isBlank() -> 700
            else -> 1000
        }
    )

    init {
        require(steps in 1..50)
    }

    private val alpha = run {
        val start = sqrt(0.00085)
        val end = sqrt(0.012)
        var product = 1.0
        FloatArray(1000) {
            val betaRoot = start + (end - start) * it / 999
            product *= 1 - betaRoot * betaRoot
            product.toFloat()
        }
    }

    fun timestep(index: Int) = if (leadingTimesteps != null) {
        (steps - 1 - index) * (leadingTimesteps / steps) + 1
    } else 999 - index * 1000 / steps

    fun startStep(strength: Int): Int {
        require(strength in 1..100)
        return steps - (steps * strength / 100).coerceAtLeast(1)
    }

    fun addNoise(index: Int, original: FloatArray, noise: FloatArray, latent: FloatArray) {
        val current = alpha[timestep(index)]
        val clean = sqrt(current)
        val noisy = sqrt(1 - current)
        for (i in latent.indices) {
            latent[i] = clean * original[i] + noisy * noise[i]
        }
    }

    fun advance(
        index: Int,
        latent: FloatArray,
        positive: FloatArray,
        negative: FloatArray,
        guidance: Float,
        original: FloatArray?,
        noise: FloatArray,
        mask: FloatArray
    ) {
        val current = alpha[timestep(index)]
        val next = if (index + 1 == steps) 1f else alpha[timestep(index + 1)]
        val scale = sqrt(next / current)
        val clean = sqrt(next)
        val noisy = sqrt(1 - next)
        val correction = noisy - scale * sqrt(1 - current)
        // Keep the original near the seam longer, then let the last steps refine the texture.
        val remaining = (steps - index).toFloat() / steps
        for (i in latent.indices) {
            val predicted = negative[i] + guidance * (positive[i] - negative[i])
            latent[i] = if (original != null && mask[i % mask.size] < remaining) {
                clean * original[i] + noisy * noise[i]
            } else scale * latent[i] + correction * predicted
        }
    }
}