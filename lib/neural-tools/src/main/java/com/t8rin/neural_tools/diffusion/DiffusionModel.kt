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

import com.t8rin.imagetoolbox.core.domain.HF_DIFFUSION_PATH
import com.t8rin.imagetoolbox.core.domain.HF_ORIGIN
import com.t8rin.imagetoolbox.core.domain.model.IntegerSize
import com.t8rin.imagetoolbox.core.domain.utils.Flavor

internal data class ModelFile(val path: String, val size: Long, val sha256: String)

class DiffusionModel internal constructor(
    val title: String,
    val id: String,
    val archiveSize: Long,
    val channels: Int,
    internal val files: List<ModelFile>,
    val fixedSteps: Int? = null
) {
    val isTransformer = files.any { it.path == "tokenizer/tokenizer.json" }
    val isSdxl = files.any { it.path == "text_encoder_2/model.tflite" }
    internal val isSdxlInpainting = isSdxl && channels == 9

    val usesInstructions: Boolean
        get() = isTransformer && this != ZImageTurbo && this != Krea2Turbo

    val canOutpaint: Boolean
        get() = !isTransformer && this != PowerPaintV2

    val isImported: Boolean
        get() = this !in entries

    val supportsPowerPaint: Boolean
        get() = channels == 4 && !isSdxl && !isImported

    val canGenerate: Boolean
        get() = !isSdxlInpainting && this != PowerPaint && this != PowerPaintV2

    val tileSize: Int
        get() = if (isSdxl) 768 else TILE_SIZE

    val nativeSizeLimit = if (isTransformer) 1024 else null

    internal fun renderSize(size: IntegerSize): IntegerSize {
        val longest = maxOf(size.width, size.height)
        val target = when {
            nativeSizeLimit != null && longest > nativeSizeLimit -> nativeSizeLimit
            this == SdxlLightning && longest < tileSize -> tileSize
            else -> return size
        }
        return IntegerSize(
            width = (size.width * target / longest).coerceAtLeast(1),
            height = (size.height * target / longest).coerceAtLeast(1)
        )
    }

    fun steps(params: DiffusionParams): Int = fixedSteps ?: params.steps

    val archivePath = if (isTransformer) "dit/$id.zip" else "diffusion/$id.zip"
    val downloadPath = HF_DIFFUSION_PATH.replace("*", archivePath)
    val downloadUrl: String
        get() = "$HF_ORIGIN$downloadPath"

    val downloadSize: Long
        get() = archiveSize + if (isImported || Flavor.isFoss()) 0L else nsfwModel.size

    val size = files.sumOf { it.size }

    companion object {
        val RealVis = DiffusionModel(
            title = "Realistic Vision 5.1 Inpainting",
            id = "realvis51-inpaint-int8-litert",
            archiveSize = 846_948_591L,
            channels = 9,
            files = sd15Files(
                textEncoder = ModelFile(
                    "text_encoder/model.tflite", 123_611_792L,
                    "758a0a78d5192b2504808e4462184633ede50c7b7e974d57d2245d4fe2136a81"
                ),
                unet = ModelFile(
                    "unet/model.tflite", 863_921_912L,
                    "78031510fd5c17ce8da6f92b3eb8ebf4b12f2b52db2aa45ab26a3a82f9239042"
                ),
                vaeDecoder = "2139dbc3679626b044b8e0593314a9c6f51d12e5185ce8f427f1fdf3f7d28af1",
                vaeEncoder = "1720ff2f46ef389803d9ffb395dee0de6a5d38e1dfe6622b9908b9c7e5faa7ba"
            )
        )

        val EpicRealism = DiffusionModel(
            title = "epiCRealism",
            id = "epicrealism-int8-litert",
            archiveSize = 847_373_055L,
            channels = 4,
            files = sd15Files(
                textEncoder = ModelFile(
                    "text_encoder/model.tflite", 123_611_544L,
                    "68c7973c213c64e425815778662c1bf67962332469d97f230c7b619ee7da1e14"
                ),
                unet = ModelFile(
                    "unet/model.tflite", 863_845_544L,
                    "1e698f3c3fcca953b69a66d2a2e679dc49bdd78ccd719f385b65875fa4c570e7"
                ),
                vaeDecoder = "3ab51032a4de2fa56dffa57d9018d9ad2d94385bf2fa7e1ef01af6047e5f59de",
                vaeEncoder = "11f52820f0fca36ab43c6ddc85ecc626a557d73f93a7e6f9627b3c240fd63c58"
            )
        )

        val DreamShaper = DiffusionModel(
            title = "DreamShaper 8",
            id = "dreamshaper-8-int8-litert",
            archiveSize = 849_568_923L,
            channels = 4,
            files = sd15Files(
                textEncoder = ModelFile(
                    "text_encoder/model.tflite", 123_611_672L,
                    "fc404d46e46858b69bdadde38cfc84e956875088c344519751271d1c5c7bc051"
                ),
                unet = ModelFile(
                    "unet/model.tflite", 863_845_448L,
                    "56d723896e10d2933fc8259730ba02968ddba45aff5e9994b21ab5f2993c6d62"
                ),
                vaeDecoder = "81b8b9b18182d395874eefd74a3440cd02529fa33c6e3eeddcbde3fc285a9708",
                vaeEncoder = "31270ba7ddf7fd0fa83272e872e4a48697e6c1d7a17e1539fdf149f14af1b6f5"
            )
        )

        val Anything = DiffusionModel(
            title = "Anything V5",
            id = "anything-v5-int8-litert",
            archiveSize = 852_325_281L,
            channels = 4,
            files = sd15Files(
                textEncoder = ModelFile(
                    "text_encoder/model.tflite", 123_611_728L,
                    "8bce20d206c26e2dfbdc34053c44fb3b4821383714916ba914c3ebe46312ff45"
                ),
                unet = ModelFile(
                    "unet/model.tflite", 863_845_784L,
                    "45ff7678be3499c40d7e3195e147a463905d6400b070184b323a12d45b77682a"
                ),
                vaeDecoder = "0a950ea2a68e13f3d759a085676751737176f48914d2d4fb46444e5a3083e4ac",
                vaeEncoder = "f7f33e0d9c4789a6d479e9b1f4184cb3c95a90a2ee64cf580a2fa7f647665e5b"
            )
        )

        val AbsoluteReality = DiffusionModel(
            title = "AbsoluteReality 1.8.1",
            id = "absolutereality-181-int8-litert",
            archiveSize = 849_134_504L,
            channels = 4,
            files = sd15Files(
                textEncoder = ModelFile(
                    "text_encoder/model.tflite", 123_611_792L,
                    "892fc29bc13ae970f8e9ac607bf0f5b5a53d89d7db104c71d70c000fcf46e746"
                ),
                unet = ModelFile(
                    "unet/model.tflite", 863_845_760L,
                    "19c4ea047d22be68751875cd018b11e9c827508d0c237392385f283455b8d912"
                ),
                vaeDecoder = "dc1f08a49fcd83d0712a2ab7a4e5fc742c882962f34acfa20d3cc1a8f08cfb42",
                vaeEncoder = "0953e8bf9b9ef150586c12cac7414b28862f8812c21bd73abe00280e9bfd0174"
            )
        )

        val ChilloutMix = DiffusionModel(
            title = "ChilloutMix Ni",
            id = "chilloutmix-ni-int8-litert",
            archiveSize = 954_750_984L,
            channels = 4,
            files = sd15Files(
                textEncoder = ModelFile(
                    "text_encoder/model.tflite", 123_611_792L,
                    "445d13bc13f782db3a8ba99fe68bc6b8d5c4fc216129681a9a887e8f9bbbdefa"
                ),
                unet = ModelFile(
                    "unet/model.tflite", 863_846_520L,
                    "1e653579e267b6c481e408350e2e96436425f25bc76d4325d8b0eff74d1011e5"
                ),
                vaeDecoder = "d1772e66fa12047df1c3e8f8bde984e471cd55116dec9345c0d767c7f388eee5",
                vaeEncoder = "d6ca053cf5fd1830b3db03cb313ec734b66ed91197047738b1c43a9d3bfc79f3"
            )
        )

        val QteaMix = DiffusionModel(
            title = "QteaMix Omega",
            id = "qteamix-omega-int8-litert",
            archiveSize = 852_634_284L,
            channels = 4,
            files = sd15Files(
                textEncoder = ModelFile(
                    "text_encoder/model.tflite", 123_611_728L,
                    "f2d8df5c1fa2fa74e5e1a586e0a14f64c6c1417c6f32fef5b37d5419f5ad603a"
                ),
                unet = ModelFile(
                    "unet/model.tflite", 863_846_008L,
                    "577f3706d0e56684a95f264ad332344ba0b17b664314f0139a0d1e2188d2cc1a"
                ),
                vaeDecoder = "c04f49eab5e3a762211d4a79f9c2ffd97ab356ea69613182c9d8809f2e45cfd6",
                vaeEncoder = "f7f33e0d9c4789a6d479e9b1f4184cb3c95a90a2ee64cf580a2fa7f647665e5b"
            )
        )

        val CuteYukiMix = DiffusionModel(
            title = "CuteYukiMix Kemiaomiao",
            id = "cuteyukimix-kemiaomiao-int8-litert",
            archiveSize = 850_380_220L,
            channels = 4,
            files = sd15Files(
                textEncoder = ModelFile(
                    "text_encoder/model.tflite", 123_611_608L,
                    "422ad70431840c50812f7b8b2ca705173671497075bad6a4b2a6d2f1d2de3c10"
                ),
                unet = ModelFile(
                    "unet/model.tflite", 863_845_008L,
                    "53e05e444759b010a6f9d2b78a7e5e3fd8d7366e0f2a856676aafa22a865a9fd"
                ),
                vaeDecoder = "51d0198e7603b2d9efb3451f05056d919b7aac53e3f9c788479369a887b4e664",
                vaeEncoder = "6ccd39ce72065f19d7449607fffedfa773d0677fa83e0896ea8ff6d47f295d44"
            )
        )

        val PowerPaint = DiffusionModel(
            title = "PowerPaint v1",
            id = "powerpaint-v1-int8-litert",
            archiveSize = 849_914_394L,
            channels = 9,
            files = sd15Files(
                textEncoder = ModelFile(
                    "text_encoder/model.tflite", 123_634_768L,
                    "7e597e8cdaa78de9c4badbe23b37b393c5892213e7ba94963706a903bfc2f243"
                ),
                unet = ModelFile(
                    "unet/model.tflite", 863_923_440L,
                    "952f39b1421d495a214845fc61167d0e045c00bad918cd398151d5ee97f57e25"
                ),
                vaeDecoder = "2139dbc3679626b044b8e0593314a9c6f51d12e5185ce8f427f1fdf3f7d28af1",
                vaeEncoder = "1720ff2f46ef389803d9ffb395dee0de6a5d38e1dfe6622b9908b9c7e5faa7ba"
            )
        )

        val SdxlLightning = DiffusionModel(
            fixedSteps = 4,
            title = "SDXL-Lightning 4-step",
            id = "sdxl-lightning-4step-int8-litert",
            archiveSize = 3_503_965_972L,
            channels = 4,
            files = sdxlFiles(
                unet = ModelFile(
                    "unet/model.tflite", 2_671_784_192L,
                    "d51cbf92c634d50cd44426670fe7b4c043c9338b326c5e1b24bf91b2a12e1f4c"
                )
            )
        )

        val SdxlInpainting = DiffusionModel(
            title = "SDXL Inpainting 0.1",
            id = "sdxl-inpainting-0-1-int8-litert",
            archiveSize = 3_501_904_963L,
            channels = 9,
            files = sdxlFiles(
                unet = ModelFile(
                    "unet/model.tflite", 2_671_798_592L,
                    "a3f98b6917f6dd7bcb3415e21614948c6f2bc9c8af343e775bac4ef2b4553686"
                )
            )
        )

        val PowerPaintV2 = DiffusionModel(
            title = "PowerPaint v2.1",
            id = "powerpaint-v2-1-brushnet-int8-litert",
            archiveSize = 739_702_454L,
            channels = 9,
            files = listOf(
                ModelFile(
                    "brush_encoder/model.tflite", 123_634_768L,
                    "35d4bf95aff51683ed6a43281b9523a21908ae85307f950ff4676444624fb285"
                ),
                ModelFile(
                    "brushnet/model.tflite", 970_103_600L,
                    "ecfea2068b3e130c7f018945b486bc0ce16e9a9253592d482a907213df8e5804"
                )
            )
        )

        val Flux2Klein4B = DiffusionModel(
            title = "FLUX.2 [klein] 4B",
            id = "flux-2-klein-4b-int4-litert",
            archiveSize = 4_698_622_151L,
            channels = 32,
            files = flux2Klein4BFiles,
            fixedSteps = 4
        )

        val Flux2Klein9B = DiffusionModel(
            title = "FLUX.2 [klein] 9B",
            id = "flux-2-klein-9b-int4-litert",
            archiveSize = 9_329_697_049L,
            channels = 32,
            files = flux2Klein9BFiles,
            fixedSteps = 4
        )

        val Flux3Klein = DiffusionModel(
            title = "FLUX.3 Image [klein]",
            id = "flux-3-image-klein-int4-litert",
            archiveSize = 6_167_891_692L,
            channels = 32,
            files = flux3KleinFiles,
            fixedSteps = 16
        )

        val ZImageTurbo = DiffusionModel(
            title = "Z-Image Turbo",
            id = "z-image-turbo-int4-litert",
            archiveSize = 6_044_532_272L,
            channels = 16,
            files = zImageTurboFiles,
            fixedSteps = 8
        )

        val Krea2Turbo = DiffusionModel(
            title = "Krea 2 Turbo",
            id = "krea-2-turbo-int4-litert",
            archiveSize = 9_845_698_744L,
            channels = 16,
            files = krea2TurboFiles,
            fixedSteps = 8
        )

        val QwenImage = DiffusionModel(
            title = "Qwen-Image 2.1",
            id = "imagetoolbox-qwen-image-2.1-int4-litert",
            archiveSize = 8_850_746_162L,
            channels = 64,
            files = qwenImageFiles,
            fixedSteps = 20
        )

        val QwenImageTurbo = DiffusionModel(
            title = "Qwen-Image 2.1 Turbo",
            id = "imagetoolbox-qwen-image-2.1-turbo-int4-litert",
            archiveSize = 8_850_749_055L,
            channels = 64,
            files = qwenImageTurboFiles,
            fixedSteps = 8
        )

        val entries = listOf(
            RealVis,
            EpicRealism,
            DreamShaper,
            Anything,
            AbsoluteReality,
            ChilloutMix,
            QteaMix,
            CuteYukiMix,
            PowerPaint,
            SdxlLightning,
            SdxlInpainting,
            PowerPaintV2,
            Flux2Klein4B,
            Flux2Klein9B,
            Flux3Klein,
            ZImageTurbo,
            Krea2Turbo,
            QwenImage,
            QwenImageTurbo
        )
    }
}

private fun sd15Files(
    textEncoder: ModelFile,
    unet: ModelFile,
    vaeDecoder: String,
    vaeEncoder: String
) = listOf(
    textEncoder,
    ModelFile(
        "tokenizer/merges.txt", 573_514L,
        "0bc7695944744789d6fd6d0ab754bcbbb9e36f1c182df0a006d619ce70a1e052"
    ),
    ModelFile(
        "tokenizer/vocab.json", 1_109_372L,
        "fd67774a869730a6b27bf53d3e434e72054f2a825873c7af3bece183bb1f791e"
    ),
    unet,
    ModelFile("vae_decoder/model.tflite", 198_055_260L, vaeDecoder),
    ModelFile("vae_encoder/model.tflite", 136_725_752L, vaeEncoder)
)

private fun sdxlFiles(unet: ModelFile) = listOf(
    ModelFile(
        "text_encoder/model.tflite", 231_616_352L,
        "7c9d4359a4bad16d2ec32fce7fea94d734dbc470d0017993025f742f79da4f61"
    ),
    ModelFile(
        "text_encoder_2/model.tflite", 892_440_384L,
        "8c2d1da5261d7770d4f2905a3f13a8600ba2dd337e8999faa2a6a7b024c6eb86"
    ),
    ModelFile(
        "tokenizer/merges.txt", 524_619L,
        "9fd691f7c8039210e0fced15865466c65820d09b63988b0174bfe25de299051a"
    ),
    ModelFile(
        "tokenizer/vocab.json", 1_059_962L,
        "e089ad92ba36837a0d31433e555c8f45fe601ab5c221d4f607ded32d9f7a4349"
    ),
    unet,
    ModelFile(
        "vae_decoder/model.tflite", 198_055_260L,
        "238eed6a537f33d4d7e0583660e88bb6a90b5cf0db21357cf88df0c118eae235"
    ),
    ModelFile(
        "vae_encoder/model.tflite", 136_725_752L,
        "5465b0f40bbbcf5d425c6d0086074ccb719f6ae4fedbd2b5d4e526d401e47d51"
    )
)

internal val nsfwModel = ModelFile(
    path = "nsfw_vit_tiny_384_int8.tflite",
    size = 6_785_576L,
    sha256 = "3253129108c39258dc60f1fdec4348f03516c0f462b8da7f9deaf1e0f6a0e66d"
)