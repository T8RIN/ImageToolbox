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
    val isSdxl = files.any { it.path == "text_encoder_2/model.onnx" }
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
            id = "realvis51-inpaint-int8-onnx",
            archiveSize = 847_868_964L,
            channels = 9,
            files = sd15Files(
                inpainting = true,
                textEncoder = "1bead67ef54eacedacc242dc6a4519cd72aed60e8466b13748e1eeb1666fc63c",
                textWeights = "71cd6d396df37fd8b22249791b94fdeab76f7c280706ee3c772db35c0da12e4a",
                unet = "94f8633d340ab47582ef6dbe528e2869d48971bfc20df449963a5851c8e9cf70",
                unetWeights = "cd1f20af92daa02118949aac3a9d8f588efe9478500b13b04f345d4e28ce43bb",
                vaeDecoder = "837d77e9da7baf9cf21353ed25f6d53411a6d1a90c2a3780b6b839a88c181f0d",
                vaeEncoder = "4b661371ed08d22ccbd7759decac8ea6897be4f7b8b8019cf23fc84aab51f956"
            )
        )

        val EpicRealism = DiffusionModel(
            title = "epiCRealism",
            id = "epicrealism-int8-onnx",
            archiveSize = 848_882_931L,
            channels = 4,
            files = sd15Files(
                textEncoder = "3226a6a839e7efb37cfaebed45ac699430825810da54ad2782f619260e1e995d",
                textWeights = "c19460fb3630527d556e66c7e539367314e18a5d3eb4d55bce6f4ce53bf7da4b",
                unet = "b0e262c2eb42a7ed998d95134ee4a2bd99d8951b69f6af999cd6a12461cf7166",
                unetWeights = "7fb926330c5ac148c6525d4f297ab4d89c44cad86d003eeccdd9d268d7ea4586",
                vaeDecoder = "0b96761f5357db8b45f1209e616dad30d155a9409a0f6067b8f661d6a5881883",
                vaeEncoder = "0e64623e026125376741a2e1dcbd9b3ba932d93c3fc611ba8f87c8ac18c85f7e"
            )
        )

        val DreamShaper = DiffusionModel(
            title = "DreamShaper 8",
            id = "dreamshaper-8-int8-onnx",
            archiveSize = 850_896_501L,
            channels = 4,
            files = sd15Files(
                textEncoder = "7617966dc7033e24f3c33c7cd4960ab998d817369ee7840417462d38f6fa609b",
                textWeights = "a220c65b26081b275590e5f079519b3471caa051863799dd84c49f4ec7e18f75",
                unet = "4ab7498dcaee352bd073e0e6f238180e2e0e14b931bd084ed09c54bd36b61ca5",
                unetWeights = "58926726687d229b5932d8a05b3b0d5f9fb18794474dc2e67d5ebb24e463ba2c",
                vaeDecoder = "05292485b2e375ed68992796030dbceaa082d36e14d7589147bba1659cd94fd6",
                vaeEncoder = "ab048db718fa89054dcaa59aa9b9cd7fc6bbf8926823752b658acb97d1966d4c"
            )
        )

        val Anything = DiffusionModel(
            title = "Anything V5",
            id = "anything-v5-int8-onnx",
            archiveSize = 853_210_125L,
            channels = 4,
            files = sd15Files(
                textEncoder = "5e513044b9f677bd9adeba5f5dde60ec19d615cef7dfeb4a160a52371acb7c3e",
                textWeights = "834b5b73dacdadce6c147920451fd267fd62f3aa1d00ef2092c14648ddc35a66",
                unet = "1f6aa9f4f995de08ebd587a631acdaa2511bf49af29dd21683c775011c64d157",
                unetWeights = "718a9d24822adebf98eea087fd73d03d90cf29b444237119ff260123ba1355da",
                vaeDecoder = "1f075dc6c5c5d55254a4e257a18ebe2b191ee2cf363178fc0a0d839c6d2b57fd",
                vaeEncoder = "cff2250c3c62b1471e0687e4a2aa9005017113e4adfd0e210746854584125be3"
            )
        )

        val AbsoluteReality = DiffusionModel(
            title = "AbsoluteReality 1.8.1",
            id = "absolutereality-181-int8-onnx",
            archiveSize = 846_344_984L,
            channels = 4,
            files = sd15Files(
                textEncoder = "0c9c703502d1d3f9ef713bec0f7e27ea8f481e2f5feb1be4a1f4776cf41e0e85",
                textWeights = "a863360fecd938533ead827e39364c9123227ecc5dfd09e3f6f18d4a15309cc8",
                unet = "597ca3c54c058d5f60b816773dac7bac581dc7d57742bb9438d3d2ef67382d0b",
                unetWeights = "d4d7ab99a0d306439fbb00c559e3f5acfe3299f138a929eb29fa4a62ac1b864d",
                vaeDecoder = "d20fce2bded0e7c069c35a328de028a56b95fbd572997ecd59907845c01ece3a",
                vaeEncoder = "70c16343f47b114ace4be85ac763e25556345ab075c931d72d10df0b34d04848"
            )
        )

        val ChilloutMix = DiffusionModel(
            title = "ChilloutMix Ni",
            id = "chilloutmix-ni-int8-onnx",
            archiveSize = 951_954_516L,
            channels = 4,
            files = sd15Files(
                textEncoder = "35513ff14e0187fa9211c27d0b3125fd577e45ada74eed71e3365157ff0889b2",
                textWeights = "d39cae6c78fa3e03021168767c6e54d04d2e9b15da11515b96be28294abf137d",
                unet = "704f56603189b1cf106f7455773c7ff2c1f7c7ffaa1d54e56f9c34e3defde15a",
                unetWeights = "3be60e2f56c274e158da3b0bdd07cf1d0b0a3c7ca00700294933fe395d7127ae",
                vaeDecoder = "d78445580e9e06038cfb6427eb0a54b5b13bcd5465206d2e2563194c793b0fb1",
                vaeEncoder = "5e2b68b064a5e54f79f6e5a7c3b672d60cfd71aa6787b0cd0f28b6eb97cc51c6"
            )
        )

        val QteaMix = DiffusionModel(
            title = "QteaMix Omega",
            id = "qteamix-omega-int8-onnx",
            archiveSize = 849_813_393L,
            channels = 4,
            files = sd15Files(
                textEncoder = "c505bcb9fcb153bb1a6cea3717a10a05e6660bafbf7bbb8d7aeaf82ae022cc0c",
                textWeights = "dec7278a235dd17c12561f35b727ce9fb9aa03324a9eda9e308868b8cebc113b",
                unet = "baa8e8ce14bcb75c0ecbcb49e9eabad75bebdf103e611d2560084b5cf4456723",
                unetWeights = "2e87a885ab1647b3d4bf6651e2c327b820a978c2fd7504728efd03449c7d2951",
                vaeDecoder = "61402805776dcb9b4aaa12d9d2601cc07261fa76ec77a76f47a1e94c587cd6b8",
                vaeEncoder = "cff2250c3c62b1471e0687e4a2aa9005017113e4adfd0e210746854584125be3"
            )
        )

        val CuteYukiMix = DiffusionModel(
            title = "CuteYukiMix Kemiaomiao",
            id = "cuteyukimix-kemiaomiao-int8-onnx",
            archiveSize = 847_542_677L,
            channels = 4,
            files = sd15Files(
                textEncoder = "e5b4ba4bc52b53946e1ce820c15abcb868fcda1bc5fdc354e28152129961c0a2",
                textWeights = "e61705fbfffd06bcea2d82aee1b534c3f2e287f1407dc83a8b540d9268c46d31",
                unet = "d47925d528d0902b48bc2bccc4abb3f41f0dd8a73421a496295cafddd07411ab",
                unetWeights = "6895778e024cfd5f73297503f701a3fe482c57b498dc4213e725fc9ce1803e74",
                vaeDecoder = "6106be66632f924b5025670bb48efe0e4b2c570dfe4c8208b7e454bd423964a5",
                vaeEncoder = "e3034b7c5308a4dd785809047d66f5d02679576bff2d0b199cac2b1a2e09fb73"
            )
        )

        val PowerPaint = DiffusionModel(
            title = "PowerPaint v1",
            id = "powerpaint-v1-int8-onnx",
            archiveSize = 850_951_993L,
            channels = 9,
            files = sd15Files(
                inpainting = true,
                textEncoder = "f4fe6f10a11c5984da218d50da851de85f960c6ef6f86438730fe211bf60e44e",
                textWeights = "6dd95861088b2173a044be7703f37793411088cfff2e14419ae87e7c6264d4be",
                unet = "654153f42ca8db3134917d254b935f008d0ffc7d7d3e8573c2043d6abd7ca961",
                unetWeights = "82c8d81483378a470335cc23878e0da4b8b80b5655d16a3bb37097da3183b680",
                vaeDecoder = "837d77e9da7baf9cf21353ed25f6d53411a6d1a90c2a3780b6b839a88c181f0d",
                vaeEncoder = "4b661371ed08d22ccbd7759decac8ea6897be4f7b8b8019cf23fc84aab51f956",
                textWeightsSize = 123_447_552
            )
        )

        val SdxlLightning = DiffusionModel(
            fixedSteps = 4,
            title = "SDXL-Lightning 4-step",
            id = "sdxl-lightning-4step-int8-onnx",
            archiveSize = 3_670_498_384L,
            channels = 4,
            files = sdxlFiles(
                unet = ModelFile(
                    "unet/model.onnx", 4_738_801L,
                    "69b8af55a1295838e60796ae1d0902adf9e565983bad1a0b377a6b0a6163e41b"
                ),
                weights = ModelFile(
                    "unet/model.onnx.data", 2_715_916_800L,
                    "f256efe086f2c0150809bbf905c6c7c2dba752f8c944b1442e7ca9dac8725e21"
                )
            )
        )

        val SdxlInpainting = DiffusionModel(
            title = "SDXL Inpainting 0.1",
            id = "sdxl-inpainting-0-1-int8-onnx",
            archiveSize = 3_666_290_266L,
            channels = 9,
            files = sdxlFiles(
                unet = ModelFile(
                    "unet/model.onnx", 4_738_798L,
                    "d08ebdbd4dbd8544e1ab21fea685bf7372cc2899c94f3c200923286dbf452f82"
                ),
                weights = ModelFile(
                    "unet/model.onnx.data", 2_715_931_200L,
                    "084b76c24c50f02a1100111c7576873d22ae0e07b6c85d422e9db7c7b3d0d67f"
                )
            )
        )

        val PowerPaintV2 = DiffusionModel(
            title = "PowerPaint v2.1",
            id = "powerpaint-v2-1-brushnet-int8-onnx",
            archiveSize = 742_610_947L,
            channels = 9,
            files = listOf(
                ModelFile(
                    "brush_encoder/model.onnx", 419_223L,
                    "f4fe6f10a11c5984da218d50da851de85f960c6ef6f86438730fe211bf60e44e"
                ),
                ModelFile(
                    "brush_encoder/model_int8.onnx.data", 123_447_552L,
                    "ce9b0e98db464c28bb97143ae452a59498759505b9e393bd662ae22d273b8b01"
                ),
                ModelFile(
                    "unet/absolutereality-181-int8-onnx.onnx", 3_709_011L,
                    "17c88322f03ed363ebb9154aec5289b3b5eaa6ce4d0313ab85a1d74cb4a4accb"
                ),
                ModelFile(
                    "unet/anything-v5-int8-onnx.onnx", 3_703_409L,
                    "a1e6e423ddeab1c4b8c8b848c0d1b06d140afd77b16bf2182a0e2800dc78d1cf"
                ),
                ModelFile(
                    "unet/brush.data", 967_019_520L,
                    "fcb1a23137b715cd453a717257ce901ff83ba916b004e0038722a484c1a2e991"
                ),
                ModelFile(
                    "unet/chilloutmix-ni-int8-onnx.onnx", 3_705_464L,
                    "469ca4aacd52e85a5daa0452f7a933cc6fd241118699b268b22c56fbf7c26724"
                ),
                ModelFile(
                    "unet/cuteyukimix-kemiaomiao-int8-onnx.onnx", 3_711_066L,
                    "62118e1a237c4d31d27a1f6a2c36c743b95af91381282637e5bfe6a3a171c922"
                ),
                ModelFile(
                    "unet/dreamshaper-8-int8-onnx.onnx", 3_704_779L,
                    "01e101de66e54dfa7a6e98ddabc8c58935cb6bf9790f4c7dcafa9d9690a22074"
                ),
                ModelFile(
                    "unet/epicrealism-int8-onnx.onnx", 3_703_409L,
                    "ba62e0eed4f21f6b62c7ec8b67f0d02446e2cffd1b7c3e1caa332b4fa60f3a42"
                ),
                ModelFile(
                    "unet/qteamix-omega-int8-onnx.onnx", 3_704_779L,
                    "5db89942eae4f3ee9f8ab0fc2c995e1be572ed1837fc1e3bd920061f5765af75"
                )
            )
        )

        val Flux2Klein4B = DiffusionModel(
            title = "FLUX.2 [klein] 4B",
            id = "flux-2-klein-4b-int4-onnx",
            archiveSize = 5_025_703_523L,
            channels = 32,
            files = flux2Klein4BFiles,
            fixedSteps = 4
        )

        val Flux2Klein9B = DiffusionModel(
            title = "FLUX.2 [klein] 9B",
            id = "flux-2-klein-9b-int4-onnx",
            archiveSize = 11_392_105_930L,
            channels = 32,
            files = flux2Klein9BFiles,
            fixedSteps = 4
        )

        val Flux3Klein = DiffusionModel(
            title = "FLUX.3 Image [klein]",
            id = "flux-3-image-klein-int4-onnx",
            archiveSize = 7_484_679_926L,
            channels = 32,
            files = flux3KleinFiles,
            fixedSteps = 16
        )

        val ZImageTurbo = DiffusionModel(
            title = "Z-Image Turbo",
            id = "z-image-turbo-int4-onnx",
            archiveSize = 6_591_708_167L,
            channels = 16,
            files = zImageTurboFiles,
            fixedSteps = 8
        )

        val Krea2Turbo = DiffusionModel(
            title = "Krea 2 Turbo",
            id = "krea-2-turbo-int4-onnx",
            archiveSize = 11_278_096_358L,
            channels = 16,
            files = krea2TurboFiles,
            fixedSteps = 8
        )

        val QwenImage = DiffusionModel(
            title = "Qwen-Image 2.1",
            id = "imagetoolbox-qwen-image-2.1-int4-onnx",
            archiveSize = 9_472_502_407L,
            channels = 64,
            files = qwenImageFiles,
            fixedSteps = 20
        )

        val QwenImageTurbo = DiffusionModel(
            title = "Qwen-Image 2.1 Turbo",
            id = "imagetoolbox-qwen-image-2.1-turbo-int4-onnx",
            archiveSize = 9_472_503_184L,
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
    textEncoder: String,
    textWeights: String,
    unet: String,
    unetWeights: String,
    vaeDecoder: String,
    vaeEncoder: String,
    inpainting: Boolean = false,
    textWeightsSize: Long = 123_424_512
) = listOf(
    ModelFile("text_encoder/model.onnx", 419_223, textEncoder),
    ModelFile("text_encoder/model_int8.onnx.data", textWeightsSize, textWeights),
    ModelFile(
        "tokenizer/merges.txt", 573_514,
        "0bc7695944744789d6fd6d0ab754bcbbb9e36f1c182df0a006d619ce70a1e052"
    ),
    ModelFile(
        "tokenizer/vocab.json", 1_109_372,
        "fd67774a869730a6b27bf53d3e434e72054f2a825873c7af3bece183bb1f791e"
    ),
    ModelFile("unet/model.onnx", if (inpainting) 1_890_121 else 1_891_087, unet),
    ModelFile(
        "unet/model_int8.onnx.data",
        if (inpainting) 860_944_640 else 860_852_480,
        unetWeights
    ),
    ModelFile("vae_decoder/model.onnx", 198_078_197, vaeDecoder),
    ModelFile("vae_encoder/model.onnx", 136_756_675, vaeEncoder)
)

private fun sdxlFiles(
    unet: ModelFile,
    weights: ModelFile
) = listOf(
    ModelFile(
        "text_encoder/model.onnx", 210_091L,
        "9592cbafb5cec9eeebe420b63a2616435fcb53c88a4ddf6b3ef0726eb599164e"
    ),
    ModelFile(
        "text_encoder/model.onnx.data", 232_747_008L,
        "e87f039f1089f83cf60d36e9137b8e79224d69ea7d537c35c563915cef50b623"
    ),
    ModelFile(
        "text_encoder_2/model.onnx", 662_552L,
        "6a04e8251eebbe6a76fe8391648ad1c0390834292a9d0c65ed3fb84ce78ac9ae"
    ),
    ModelFile(
        "text_encoder_2/model.onnx.data", 905_999_360L,
        "5993285ad72b983472d50425a8110e2fb82f9cc2557fea344824c08b5c14f157"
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
    weights,
    ModelFile(
        "vae_decoder/model.onnx", 198_078_743L,
        "e445340ddb54337a7597ebb29698bbbc5e70969d667af1f169bdec2664be54d7"
    ),
    ModelFile(
        "vae_encoder/model.onnx", 136_756_675L,
        "2f3bc87e0a16b7f305e1b3f325999ffe5e2b3850673de3a3b38263856b6e8c75"
    )
)

internal val nsfwModel = ModelFile(
    path = "nsfw_vit_tiny_384_int8.onnx",
    size = 6_661_897L,
    sha256 = "20cc99a8986320972273253325975203f2a647ca0010a1ac9c869a0dbb9eb77d"
)