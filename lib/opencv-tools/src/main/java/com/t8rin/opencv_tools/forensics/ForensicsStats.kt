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

package com.t8rin.opencv_tools.forensics

import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sqrt

enum class NoiseChannel {
    RGB,
    LUMINANCE,
    RED,
    GREEN,
    BLUE
}

enum class SpectrumVerdict {
    NATURAL,
    PERIODIC_PATTERNS,
    HIGH_FREQ_ARTIFACTS,
    JPEG_BLOCK_ARTIFACTS
}

data class NoiseStats(
    val stddevR: Double,
    val stddevG: Double,
    val stddevB: Double,
    val cv: Double,
    val anomalousBlocks: Int,
    val totalBlocks: Int,
    val blockSize: Int,
    val isConsistent: Boolean
)

data class SpectrumStats(
    val lowFreqMean: Double,
    val midFreqMean: Double,
    val highFreqMean: Double,
    val highToLowRatio: Double,
    val periodicPeaksCount: Int,
    val crossArtifactScore: Double,
    val verdict: SpectrumVerdict
)

object ForensicsStats {

    /**
     * Computes per-channel noise residual standard deviations and 32x32 block uniformity metrics
     * matching Scanly Noise Analysis (CV = blockStddev.std / blockStddev.mean, anomalous > mean + 2*std).
     */
    fun computeNoiseStats(
        resR: DoubleArray,
        resG: DoubleArray,
        resB: DoubleArray,
        width: Int,
        height: Int,
        blockSize: Int = 32
    ): NoiseStats {
        val stddevR = stddev(resR)
        val stddevG = stddev(resG)
        val stddevB = stddev(resB)

        val blocksX = width / blockSize
        val blocksY = height / blockSize
        if (blocksX <= 0 || blocksY <= 0) {
            return NoiseStats(
                stddevR = stddevR,
                stddevG = stddevG,
                stddevB = stddevB,
                cv = 0.0,
                anomalousBlocks = 0,
                totalBlocks = 0,
                blockSize = blockSize,
                isConsistent = true
            )
        }

        val totalBlocks = blocksX * blocksY
        val blockRms = DoubleArray(totalBlocks)
        val elemsPerBlock = blockSize * blockSize * 3.0

        var idx = 0
        for (by in 0 until blocksY) {
            val yStart = by * blockSize
            for (bx in 0 until blocksX) {
                val xStart = bx * blockSize
                var sumSq = 0.0
                for (dy in 0 until blockSize) {
                    val rowOffset = (yStart + dy) * width + xStart
                    for (dx in 0 until blockSize) {
                        val p = rowOffset + dx
                        val r = resR[p]
                        val g = resG[p]
                        val b = resB[p]
                        sumSq += r * r + g * g + b * b
                    }
                }
                blockRms[idx++] = sqrt(sumSq / elemsPerBlock)
            }
        }

        val mean = blockRms.average()
        val std = stddev(blockRms, mean)
        val cv = if (mean > 1e-9) std / mean else 0.0
        val threshold = mean + 2.0 * std
        val anomalous = blockRms.count { it > threshold }

        return NoiseStats(
            stddevR = stddevR,
            stddevG = stddevG,
            stddevB = stddevB,
            cv = cv,
            anomalousBlocks = anomalous,
            totalBlocks = totalBlocks,
            blockSize = blockSize,
            isConsistent = cv <= 0.6
        )
    }

    private data class RadialBandSums(
        val sumAll: Double,
        val lowSum: Double,
        val lowCnt: Int,
        val midSum: Double,
        val midCnt: Int,
        val highSum: Double,
        val highCnt: Int,
        val axisSum: Double,
        val axisCnt: Int
    )

    /**
     * Analyzes a centered log-magnitude FFT spectrum for radial energy falloff,
     * periodic peaks (GAN / moire / tiling), high-frequency boost, and DC cross artifacts (JPEG blocks).
     */
    fun computeSpectrumStats(
        logMagCentered: DoubleArray,
        width: Int,
        height: Int
    ): SpectrumStats {
        if (width <= 0 || height <= 0 || logMagCentered.size < width * height) {
            return SpectrumStats(0.0, 0.0, 0.0, 0.0, 0, 0.0, SpectrumVerdict.NATURAL)
        }

        val bands = accumulateRadialBands(logMagCentered, width, height)
        val n = width * height
        val globalMean = bands.sumAll / n
        val globalStd = computeGlobalStd(logMagCentered, n, globalMean)
        val periodicPeaks = countPeriodicPeaks(logMagCentered, width, height, globalMean, globalStd)

        val lowMean = if (bands.lowCnt > 0) bands.lowSum / bands.lowCnt else 0.0
        val midMean = if (bands.midCnt > 0) bands.midSum / bands.midCnt else 0.0
        val highMean = if (bands.highCnt > 0) bands.highSum / bands.highCnt else 0.0
        val ratio = if (lowMean > 1e-9) highMean / lowMean else 0.0
        val axisMean = if (bands.axisCnt > 0) bands.axisSum / bands.axisCnt else globalMean
        val crossScore = (axisMean - globalMean) / globalStd

        return SpectrumStats(
            lowFreqMean = lowMean,
            midFreqMean = midMean,
            highFreqMean = highMean,
            highToLowRatio = ratio,
            periodicPeaksCount = periodicPeaks,
            crossArtifactScore = crossScore,
            verdict = classifySpectrum(periodicPeaks, crossScore, ratio)
        )
    }

    private fun accumulateRadialBands(
        logMagCentered: DoubleArray,
        width: Int,
        height: Int
    ): RadialBandSums {
        val cx = width / 2.0
        val cy = height / 2.0
        val maxR = min(cx, cy).coerceAtLeast(1.0)
        var sumAll = 0.0
        var lowSum = 0.0
        var lowCnt = 0
        var midSum = 0.0
        var midCnt = 0
        var highSum = 0.0
        var highCnt = 0
        var axisSum = 0.0
        var axisCnt = 0

        for (y in 0 until height) {
            val dy = y - cy
            for (x in 0 until width) {
                val dx = x - cx
                val r = hypot(dx, dy) / maxR
                val v = logMagCentered[y * width + x]
                sumAll += v
                if (r < 0.2) {
                    lowSum += v
                    lowCnt++
                } else if (r < 0.6) {
                    midSum += v
                    midCnt++
                } else {
                    highSum += v
                    highCnt++
                }
                if ((kotlin.math.abs(dx) <= 1.5 || kotlin.math.abs(dy) <= 1.5) && r > 0.08) {
                    axisSum += v
                    axisCnt++
                }
            }
        }
        return RadialBandSums(sumAll, lowSum, lowCnt, midSum, midCnt, highSum, highCnt, axisSum, axisCnt)
    }

    private fun computeGlobalStd(
        logMagCentered: DoubleArray,
        count: Int,
        mean: Double
    ): Double {
        var varSum = 0.0
        for (i in 0 until count) {
            val d = logMagCentered[i] - mean
            varSum += d * d
        }
        return sqrt(varSum / count).coerceAtLeast(1e-9)
    }

    private fun countPeriodicPeaks(
        logMagCentered: DoubleArray,
        width: Int,
        height: Int,
        globalMean: Double,
        globalStd: Double
    ): Int {
        val cx = width / 2.0
        val cy = height / 2.0
        var periodicPeaks = 0
        for (y in 1 until height - 1) {
            val dy = y - cy
            if (kotlin.math.abs(dy) <= 3.0) continue
            for (x in 1 until width - 1) {
                val dx = x - cx
                if (kotlin.math.abs(dx) <= 3.0) continue
                val z = (logMagCentered[y * width + x] - globalMean) / globalStd
                if (z > 6.5) periodicPeaks++
            }
        }
        return periodicPeaks
    }

    private fun classifySpectrum(
        periodicPeaks: Int,
        crossScore: Double,
        ratio: Double
    ): SpectrumVerdict = when {
        periodicPeaks >= 4 -> SpectrumVerdict.PERIODIC_PATTERNS
        crossScore > 1.35 -> SpectrumVerdict.JPEG_BLOCK_ARTIFACTS
        ratio > 0.78 -> SpectrumVerdict.HIGH_FREQ_ARTIFACTS
        else -> SpectrumVerdict.NATURAL
    }

    private fun stddev(arr: DoubleArray, knownMean: Double? = null): Double {
        if (arr.isEmpty()) return 0.0
        val mean = knownMean ?: arr.average()
        var sumSq = 0.0
        for (v in arr) {
            val d = v - mean
            sumSq += d * d
        }
        return sqrt(sumSq / arr.size)
    }
}
