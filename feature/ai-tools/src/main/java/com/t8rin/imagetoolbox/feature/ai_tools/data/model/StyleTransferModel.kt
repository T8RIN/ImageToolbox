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

package com.t8rin.imagetoolbox.feature.ai_tools.data.model

import com.t8rin.imagetoolbox.feature.ai_tools.domain.model.NeuralModel
import com.t8rin.neural_tools.isValidModel
import java.io.File

internal enum class StyleTransferModel(
    private val archiveName: String,
    val multiple: Int,
    val files: List<StyleModelFile>
) {
    Arbitrary(
        archiveName = "arbitrary_style_transfer_litert.zip",
        multiple = 1,
        files = listOf(
            StyleModelFile(
                name = "style_mobilenet.tflite",
                size = 9_412_560L,
                checksum = "5a3c65658bab62247663315accb522ebe9cd2f83749c4f34d6c5b90efb6dee5a"
            ),
            StyleModelFile(
                name = "transformer_separable.tflite",
                size = 2_317_720L,
                checksum = "f1759c524cf57c00391ec501ea3b3c92dfb768caa43dd217fba828436b61b943"
            )
        )
    ),
    MicroAst(
        archiveName = "microast_style_transfer_litert.zip",
        multiple = 4,
        files = listOf(
            StyleModelFile(
                name = "microast_style.tflite",
                size = 656_880L,
                checksum = "c1d8eec1a1e5d380add942097172dda9ed5f01ff14c1954a5326d486f0b6bcfb"
            ),
            StyleModelFile(
                name = "microast_transform.tflite",
                size = 1_272_724L,
                checksum = "037b67a203a27706d37e4d4741edba2158cf2f07c6cf4e6b9e19b70983dcd49f"
            )
        )
    ),
    AesFa(
        archiveName = "aesfa_style_transfer_litert.zip",
        multiple = 8,
        files = listOf(
            StyleModelFile(
                name = "aesfa_style.tflite",
                size = 3_321_688L,
                checksum = "fd6fa210a4801a79e9a40b91618411e77f79abb5834ff01ba4370c5e6a80b392"
            ),
            StyleModelFile(
                name = "aesfa_transform.tflite",
                size = 9_716_976L,
                checksum = "846a28d9dc3013b2ae5f276f4af79f5898de00015201348de0ea08f5653e481a"
            )
        )
    ),
    Optimization(
        archiveName = NeuralModel.OPTIMIZATION_STYLE_TRANSFER_MODEL_NAME,
        multiple = 16,
        files = listOf(
            StyleModelFile(
                name = "vgg19.tflite",
                size = 103_640_972L,
                checksum = "2d723f194c8d4534744a4d591666e16e78d3c0b7c53ad0559390f1594f5d34fc"
            )
        )
    );

    fun isDownloaded(directory: File): Boolean = files.all {
        File(directory, it.name).isValidModel(it.size, it.checksum)
    }

    companion object {
        fun from(model: NeuralModel): StyleTransferModel = entries.single {
            it.archiveName == model.name
        }
    }
}

internal class StyleModelFile(
    val name: String,
    val size: Long,
    val checksum: String
)