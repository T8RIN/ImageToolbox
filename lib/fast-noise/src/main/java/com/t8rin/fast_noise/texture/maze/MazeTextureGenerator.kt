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

package com.t8rin.fast_noise.texture.maze

import android.graphics.Bitmap
import com.t8rin.fast_noise.texture.ProceduralTextureGenerator
import com.t8rin.fast_noise.texture.ProceduralTextureParameters
import com.t8rin.trickle.FastNoise

enum class MazeAlgorithm(internal val nativeValue: Int) {
    Backtracking(0),
    Prim(1),
    Kruskal(2),
    AldousBroder(3),
    Wilson(4),
    HuntAndKill(5),
    GrowingTree(6),
    Eller(7),
    Sidewinder(8),
    BinaryTree(9),
    RecursiveDivision(10),
    BlobbyDivision(11),
    Houston(12),
    ReverseDelete(13),
    GrowingBinaryTree(14),
    OriginShift(15)
}

data class MazeTextureParameters(
    override val seed: Int = 1337,
    val columns: Int = 32,
    val rows: Int = 32,
    val algorithm: MazeAlgorithm = MazeAlgorithm.Backtracking,
    val wallWidth: Float = 0.12f,
    val padding: Float = 0.04f,
    val openings: Boolean = true,
    val wallColor: Int = 0xFF172638.toInt(),
    val backgroundColor: Int = 0xFFFFF3D8.toInt(),
    val directionBias: Float = 0.5f,
    val branching: Float = 0.5f,
    val braid: Float = 0f
) : ProceduralTextureParameters

class MazeTextureGenerator : ProceduralTextureGenerator<MazeTextureParameters> {
    override fun generate(width: Int, height: Int, parameters: MazeTextureParameters): Bitmap? {
        require(width > 0 && height > 0) { "Texture dimensions must be positive" }
        require(width.toLong() * height <= Int.MAX_VALUE) { "Texture is too large" }
        require(parameters.columns in 1..256 && parameters.rows in 1..256) {
            "Maze dimensions must be between 1 and 256"
        }
        return FastNoise.generateMaze(
            width = width,
            height = height,
            columns = parameters.columns,
            rows = parameters.rows,
            algorithm = parameters.algorithm.nativeValue,
            seed = parameters.seed,
            wallWidth = parameters.wallWidth,
            padding = parameters.padding,
            openings = parameters.openings,
            wallColor = parameters.wallColor,
            backgroundColor = parameters.backgroundColor,
            directionBias = parameters.directionBias,
            branching = parameters.branching,
            braid = parameters.braid
        )
    }
}