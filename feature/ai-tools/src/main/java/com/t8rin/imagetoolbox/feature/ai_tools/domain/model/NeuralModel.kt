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

@file:Suppress("FunctionName")

package com.t8rin.imagetoolbox.feature.ai_tools.domain.model

import com.t8rin.imagetoolbox.core.domain.HF_LITERT_PATH
import com.t8rin.imagetoolbox.core.domain.HF_ORIGIN
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.neural_tools.diffusion.DiffusionModel

data class NeuralModel(
    private val downloadLink: String,
    val name: String = downloadLink.substringAfterLast("/"),
    val title: String,
    val description: Int?,
    val type: Type?,
    val speed: Speed?,
    val downloadSize: Long,
    val recommendedRamGb: Int?,
    val checksum: String? = null,
    val aiDetectionContract: AiDetectionContract? = null,
    val fixedTileSize: Int? = null,
    val channelsFirstOutput: Boolean = false,
    val diffusion: DiffusionModel? = null,
    val installedSize: Long? = null
) {
    val canProcess = diffusion?.canOutpaint != false
    val canGenerate = diffusion?.canGenerate == true
    val isStyleTransfer = type == Type.STYLE_TRANSFER
    val isOptimizationStyleTransfer = name == OPTIMIZATION_STYLE_TRANSFER_MODEL_NAME
    val isFaceRestoration = name == "gfpgan_v1.4.tflite"
    val supportsStrength = name.contains("fbcnn_", true) || isStyleTransfer || isFaceRestoration
    val isImported = downloadLink == "imported"
    val isBundled = name == "u2netp.tflite"

    val isWatermarkRemover = name == WATERMARK_REMOVER_MODEL_NAME
    val isUvDocUnwarper = name == "uvdoc_grid.tflite"
    val isDocShadow = name == "docshadow_sd7k.tflite"
    val isScratchRemoval = name == "scratch_detection_fp16w.tflite"
    val isInformativeDrawing = downloadLink.contains("/informative-drawings/")
    val isAiDetector = type == Type.AI_DETECTION && aiDetectionContract != null

    val isNonChunkable =
        diffusion != null || name.contains("ddcolor") || type == Type.REMOVE_BG || isWatermarkRemover ||
                isUvDocUnwarper || isStyleTransfer || type == Type.DEPTH || isAiDetector ||
                isDocShadow || isScratchRemoval || isInformativeDrawing || isFaceRestoration ||
                name == "dehazeformer_t.tflite"

    val downloadUrl: String
        get() = if (isImported || isBundled) downloadLink else "$HF_ORIGIN$downloadLink"

    val pointerLink: String
        get() = downloadUrl.replace("/resolve/", "/blob/")

    enum class Type {
        UPSCALE, REMOVE_BG, COLORIZE, DE_JPEG, DENOISE, ARTIFACTS, ENHANCE, ANIME, SCANS,
        STYLE_TRANSFER, DEPTH, AI_DETECTION, DIFFUSION
    }

    sealed interface Speed {
        val speedValue: Float

        fun clone(value: Float): Speed = when (this) {
            is Fast -> copy(speedValue = value)
            is Normal -> copy(speedValue = value)
            is Slow -> copy(speedValue = value)
            is VeryFast -> copy(speedValue = value)
            is VerySlow -> copy(speedValue = value)
        }

        data class VeryFast(override val speedValue: Float) : Speed
        data class Fast(override val speedValue: Float) : Speed
        data class Normal(override val speedValue: Float) : Speed
        data class Slow(override val speedValue: Float) : Speed
        data class VerySlow(override val speedValue: Float) : Speed

        companion object {
            val entries by lazy {
                listOf(
                    VeryFast(0f),
                    Fast(0f),
                    Normal(0f),
                    Slow(0f),
                    VerySlow(0f)
                )
            }
        }
    }

    companion object {
        private const val WATERMARK_REMOVER_MODEL_NAME = "watermark_mit_b5_sigmoid.tflite"
        private const val OPTIMIZATION_STYLE_TRANSFER_MODEL_NAME =
            "vgg19_optimization_style_transfer_litert.zip"

        val entries: List<NeuralModel> by lazy {
            listOf(
                NeuralModel(
                    downloadLink = res("informative-drawings/contour.tflite"),
                    title = "Informative Drawings (Contour)",
                    description = R.string.model_informative_drawings,
                    type = Type.ENHANCE,
                    downloadSize = 18355260,
                    recommendedRamGb = 4,
                    speed = Speed.VeryFast(0.381f),
                    checksum = "4e1774b56c0f902dea1a7cf81b3c6f555f010524e8d6f19125128ccdaaf517de"
                ),
                NeuralModel(
                    downloadLink = res("informative-drawings/anime.tflite"),
                    title = "Informative Drawings (Anime)",
                    description = R.string.model_informative_drawings,
                    type = Type.ENHANCE,
                    downloadSize = 18355260,
                    recommendedRamGb = 4,
                    speed = Speed.VeryFast(0.398f),
                    checksum = "e53f9db5aabf5428e78dc0cb5e3bfb44ccb2196e7dfac93486fcd91416ec16fb"
                ),
                NeuralModel(
                    downloadLink = res("informative-drawings/opensketch.tflite"),
                    title = "Informative Drawings (OpenSketch)",
                    description = R.string.model_informative_drawings,
                    type = Type.ENHANCE,
                    downloadSize = 18355264,
                    recommendedRamGb = 4,
                    speed = Speed.VeryFast(0.365f),
                    checksum = "fd97efd3811061e394d8f0e0a09f01aea30dae2013d692b6b6926bad768a4ce8"
                ),
                NeuralModel(
                    downloadLink = res("scratch-detection/scratch_detection_fp16w.tflite"),
                    title = "Old Photo Scratch Removal",
                    description = R.string.model_scratch_removal,
                    type = Type.ARTIFACTS,
                    downloadSize = 150560944,
                    recommendedRamGb = 6,
                    speed = Speed.VeryFast(0.898f),
                    checksum = "63fa06c02d410946bd7cb249fdd2f7b04561711c6f2df71a02e607171d08f3ac"
                ),
                NeuralModel(
                    downloadLink = res("restoration/nafnet_sidd_width32.tflite"),
                    title = "NAFNet SIDD (Width 32)",
                    description = R.string.model_nafnet_sidd,
                    type = Type.DENOISE,
                    downloadSize = 117032992,
                    recommendedRamGb = 4,
                    speed = Speed.Fast(1.418f),
                    fixedTileSize = 768,
                    checksum = "ba859e5d388e3f5fed1ff98019771ae4326643094961d62917227fc0bf981296"
                ),
                NeuralModel(
                    downloadLink = res("restoration/1xDeH264_realplksr.tflite"),
                    title = "DeH264 (RealPLKSR)",
                    description = R.string.model_deh264_realplksr,
                    type = Type.ARTIFACTS,
                    downloadSize = 33940204,
                    fixedTileSize = 128,
                    channelsFirstOutput = true,
                    recommendedRamGb = 4,
                    speed = Speed.Normal(8.551f),
                    checksum = "fb78740b214e1f751117c003bd240b32144beaa8d18f26fed103bd328341e967"
                ),
                NeuralModel(
                    downloadLink = res("gfpgan_v1.4.tflite"),
                    title = "GFPGAN v1.4",
                    description = R.string.model_gfpgan,
                    type = Type.ENHANCE,
                    downloadSize = 350780116,
                    channelsFirstOutput = true,
                    recommendedRamGb = 3,
                    speed = Speed.Normal(2.252f),
                    checksum = "161abd451caf1a4bfc1bd41e4790b48a157999f9038c93befa40f54b3a53fabc"
                ),
                NeuralModel(
                    downloadLink = res("dynamic/dehazeformer_t.tflite"),
                    title = "DehazeFormer-T",
                    description = R.string.model_dehazeformer,
                    type = Type.ENHANCE,
                    downloadSize = 3336676,
                    recommendedRamGb = 4,
                    speed = Speed.VeryFast(0.833f),
                    checksum = "4837fbeb98373f7ba9175bffc6a3e0a8488dd5d21695e9820011ed8fb12f9dbd"
                ),
                NeuralModel(
                    downloadLink = res("dynamic/docshadow_sd7k.tflite"),
                    title = "DocShadow SD7K",
                    description = R.string.model_docshadow,
                    type = Type.SCANS,
                    downloadSize = 118256836,
                    recommendedRamGb = 2,
                    speed = Speed.VeryFast(0.604f),
                    checksum = "31456f5ebc6854f8e48bd385c96c9b09617bf8e321ed2de61378bb14855790d0"
                ),
                NeuralModel(
                    downloadLink = res("detectors/ai_detector_mirage_siglip2_base_fp16.tflite"),
                    title = "Mirage SigLIP2 Base (FP16)",
                    description = R.string.model_ai_detector_mirage,
                    type = Type.AI_DETECTION,
                    downloadSize = 343331076,
                    recommendedRamGb = 2,
                    speed = Speed.VeryFast(0.059f),
                    checksum = "92c94073c708c3ab8db65e263e92f0bf7ef821afaed384783ce355ad2374ea33",
                    aiDetectionContract = AiDetectionContract(
                        inputSize = 224,
                        mean = RgbValues(0.5f, 0.5f, 0.5f),
                        std = RgbValues(0.5f, 0.5f, 0.5f),
                        output = AiDetectionContract.Output.Softmax(
                            aiClassIndices = listOf(1)
                        )
                    )
                ),
                NeuralModel(
                    downloadLink = res("detectors/ai_detector_mirage_siglip2_base_fp32.tflite"),
                    title = "Mirage SigLIP2 Base (FP32)",
                    description = R.string.model_ai_detector_mirage_fp32,
                    type = Type.AI_DETECTION,
                    downloadSize = 343330156,
                    recommendedRamGb = 3,
                    speed = Speed.VeryFast(0.029f),
                    checksum = "5433548c70fdb184cdc72fa1178b3a50472b1c24d49d93779d7750c519ec52d9",
                    aiDetectionContract = AiDetectionContract(
                        inputSize = 224,
                        mean = RgbValues(0.5f, 0.5f, 0.5f),
                        std = RgbValues(0.5f, 0.5f, 0.5f),
                        output = AiDetectionContract.Output.Softmax(
                            aiClassIndices = listOf(1)
                        )
                    )
                ),
                NeuralModel(
                    downloadLink = res("detectors/ai_detector_lpx_swinv2_large_fp32.tflite"),
                    title = "LPX AI Detector SwinV2 Large",
                    description = R.string.model_ai_detector_lpx_swinv2,
                    type = Type.AI_DETECTION,
                    downloadSize = 915385028,
                    recommendedRamGb = 4,
                    speed = Speed.VerySlow(0.451f),
                    checksum = "3c6708377eb161b6c1f36d5a9ebbfab9060fd85a3abcb9d9f213e6e79cbc88e0",
                    aiDetectionContract = AiDetectionContract(
                        inputSize = 256,
                        mean = RgbValues(0.485f, 0.456f, 0.406f),
                        std = RgbValues(0.229f, 0.224f, 0.225f),
                        output = AiDetectionContract.Output.Softmax(
                            aiClassIndices = listOf(0)
                        )
                    )
                ),
                NeuralModel(
                    downloadLink = res("detectors/ai_detector_convnext_tiny_fp32.tflite"),
                    title = "ConvNeXT Tiny AI Detector",
                    description = R.string.model_ai_detector_convnext,
                    type = Type.AI_DETECTION,
                    downloadSize = 111390828,
                    recommendedRamGb = 2,
                    speed = Speed.VeryFast(0.070f),
                    checksum = "48c03bd9d632fff2ce8dc3d3b2ce8ed3378d1b18f74d56003c5fd9146e24b0d9",
                    aiDetectionContract = AiDetectionContract(
                        inputSize = 224,
                        resizeSize = 256,
                        resizeMode = AiDetectionContract.ResizeMode.ShortestSideCenterCrop,
                        mean = RgbValues(0.485f, 0.456f, 0.406f),
                        std = RgbValues(0.229f, 0.224f, 0.225f),
                        output = AiDetectionContract.Output.Softmax(
                            aiClassIndices = listOf(0)
                        )
                    )
                ),
                NeuralModel(
                    downloadLink = res("detectors/ai_detector_resnet50_fp32.tflite"),
                    title = "ResNet-50 AI Detector",
                    description = R.string.model_ai_detector_resnet,
                    type = Type.AI_DETECTION,
                    downloadSize = 93976364,
                    recommendedRamGb = 2,
                    speed = Speed.VeryFast(0.046f),
                    checksum = "a3c3d3f4d8de9e2c890dbe31421ae5a31eacc6fda5b1adaf3f38b836c8c3b342",
                    aiDetectionContract = AiDetectionContract(
                        inputSize = 224,
                        resizeSize = 256,
                        resizeMode = AiDetectionContract.ResizeMode.ShortestSideCenterCrop,
                        mean = RgbValues(0.485f, 0.456f, 0.406f),
                        std = RgbValues(0.229f, 0.224f, 0.225f),
                        output = AiDetectionContract.Output.Softmax(
                            aiClassIndices = listOf(0)
                        )
                    )
                ),
                NeuralModel(
                    downloadLink = res("detectors/ai_detector_ai_vs_deepfake_vs_real_fp32.tflite"),
                    title = "AI vs Deepfake vs Real",
                    description = R.string.model_ai_detector_ai_vs_deepfake,
                    type = Type.AI_DETECTION,
                    downloadSize = 343341264,
                    recommendedRamGb = 3,
                    speed = Speed.Normal(0.178f),
                    checksum = "6cba47b28ed6c1505f9f7179d1b30ae0d4de698dff34b49dc7a70ba04d759cb9",
                    aiDetectionContract = AiDetectionContract(
                        inputSize = 224,
                        mean = RgbValues(0.5f, 0.5f, 0.5f),
                        std = RgbValues(0.5f, 0.5f, 0.5f),
                        output = AiDetectionContract.Output.Softmax(
                            aiClassIndices = listOf(0, 1)
                        )
                    )
                ),
                NeuralModel(
                    downloadLink = res("detectors/ai_detector_capcheck_vit_base_fp32.tflite"),
                    title = "CapCheck AI Image Detection",
                    description = R.string.model_ai_detector_capcheck,
                    type = Type.AI_DETECTION,
                    downloadSize = 343338188,
                    recommendedRamGb = 3,
                    speed = Speed.Fast(0.136f),
                    checksum = "acdc89b50d02cd2d3349c6b63c851318931a68cbd1fcf49f8a00fa8b10b9d97d",
                    aiDetectionContract = AiDetectionContract(
                        inputSize = 224,
                        mean = RgbValues(0.5f, 0.5f, 0.5f),
                        std = RgbValues(0.5f, 0.5f, 0.5f),
                        output = AiDetectionContract.Output.Softmax(
                            aiClassIndices = listOf(1)
                        )
                    )
                ),
                NeuralModel(
                    downloadLink = res("detectors/ai_detector_deepfake_v2_vit_base_fp32.tflite"),
                    title = "Deep Fake Detector V2",
                    description = R.string.model_ai_detector_deepfake_v2,
                    type = Type.AI_DETECTION,
                    downloadSize = 343338188,
                    recommendedRamGb = 3,
                    speed = Speed.Fast(0.144f),
                    checksum = "2ea1d61000ba5262fb4af98cc270026360f134ac4fa23ac37db5b4b9d74f774b",
                    aiDetectionContract = AiDetectionContract(
                        inputSize = 224,
                        mean = RgbValues(0.5f, 0.5f, 0.5f),
                        std = RgbValues(0.5f, 0.5f, 0.5f),
                        output = AiDetectionContract.Output.Softmax(
                            aiClassIndices = listOf(1)
                        )
                    )
                ),
                NeuralModel(
                    downloadLink = res("detectors/ai_detector_distilled_vit_small_fp32.tflite"),
                    title = "AI Image Detect Distilled",
                    description = R.string.model_ai_detector_distilled,
                    type = Type.AI_DETECTION,
                    downloadSize = 58367512,
                    recommendedRamGb = 2,
                    speed = Speed.VeryFast(0.041f),
                    checksum = "3303dee61b7d88172b7a0d603b8c57420fe7874dfa2101998317909c39bf88fe",
                    aiDetectionContract = AiDetectionContract(
                        inputSize = 224,
                        mean = RgbValues(0.5f, 0.5f, 0.5f),
                        std = RgbValues(0.5f, 0.5f, 0.5f),
                        output = AiDetectionContract.Output.Softmax(
                            aiClassIndices = listOf(0)
                        )
                    )
                ),
                NeuralModel(
                    downloadLink = res("detectors/ai_detector_community_forensics_vit_small_384_fp32.tflite"),
                    title = "Community Forensics ViT-S/384",
                    description = R.string.model_ai_detector_community_forensics,
                    type = Type.AI_DETECTION,
                    downloadSize = 143755964,
                    recommendedRamGb = 2,
                    speed = Speed.Slow(0.214f),
                    checksum = "a043314db8435c45f151555b5cffcdcecfdbc3b231da356e21c7f1313ee6fa4b",
                    aiDetectionContract = AiDetectionContract(
                        inputSize = 384,
                        resizeSize = 440,
                        resizeMode = AiDetectionContract.ResizeMode.ShortestSideCenterCrop,
                        mean = RgbValues(0.48145467f, 0.4578275f, 0.40821072f),
                        std = RgbValues(0.26862955f, 0.2613026f, 0.2757771f),
                        output = AiDetectionContract.Output.Sigmoid
                    )
                ),
                NeuralModel(
                    downloadLink = res("detectors/ai_detector_smogy_swin_base_fp32.tflite"),
                    title = "SMOGY Swin Base",
                    description = R.string.model_ai_detector_smogy,
                    type = Type.AI_DETECTION,
                    downloadSize = 351547392,
                    recommendedRamGb = 3,
                    speed = Speed.Fast(0.153f),
                    checksum = "664fb24dfe6055cf449291b64a0052ce4d35875e6a94880975954f46e09eb3be",
                    aiDetectionContract = AiDetectionContract(
                        inputSize = 224,
                        mean = RgbValues(0.485f, 0.456f, 0.406f),
                        std = RgbValues(0.229f, 0.224f, 0.225f),
                        output = AiDetectionContract.Output.Softmax(
                            aiClassIndices = listOf(0)
                        )
                    )
                ),
                NeuralModel(
                    downloadLink = res("depth/depth_anything_v2_vits_q4.tflite"),
                    title = "Depth Anything V2 Small (Q4)",
                    description = R.string.model_depth_anything_v2_small,
                    type = Type.DEPTH,
                    downloadSize = 27362744,
                    fixedTileSize = 518,
                    recommendedRamGb = 2,
                    speed = Speed.Normal(2.537f),
                    checksum = "41c5afb9290b049387210f11f08c5db889c8a8a044a4b2860c6fa9f44caa3f4f"
                ),
                NeuralModel(
                    downloadLink = res("depth/depth_anything_v2_vits_fp32.tflite"),
                    title = "Depth Anything V2 Small (FP32)",
                    description = R.string.model_depth_anything_v2_small_fp32,
                    type = Type.DEPTH,
                    downloadSize = 98989000,
                    fixedTileSize = 518,
                    recommendedRamGb = 2,
                    speed = Speed.Normal(4.917f),
                    checksum = "b70fd0c98127717cbf67ec16b9f89590e3742144c84387a26a36c3ccd3524444"
                ),
                NeuralModel(
                    downloadLink = res("depth/depth_anything_v2_vitb_q4.tflite"),
                    title = "Depth Anything V2 Base (Q4)",
                    description = R.string.model_depth_anything_v2_base,
                    type = Type.DEPTH,
                    downloadSize = 102228152,
                    fixedTileSize = 518,
                    recommendedRamGb = 3,
                    speed = Speed.Slow(8.147f),
                    checksum = "3139502eec1265655a73a357a0c322906a7bbf84f37747601541cfc5e1599ccb"
                ),
                NeuralModel(
                    downloadLink = res("depth/depth_anything_v2_vitb_fp32.tflite"),
                    title = "Depth Anything V2 Base (FP32)",
                    description = R.string.model_depth_anything_v2_base_fp32,
                    type = Type.DEPTH,
                    downloadSize = 388845256,
                    fixedTileSize = 518,
                    recommendedRamGb = 4,
                    speed = Speed.Slow(15.761f),
                    checksum = "ed4c013162427a21826ae159faa82261e55e9cf9f7546f1db72154c99590aa2e"
                ),
                NeuralModel(
                    downloadLink = res("depth/depth_anything_v2_vitl_q4.tflite"),
                    title = "Depth Anything V2 Large (Q4)",
                    description = R.string.model_depth_anything_v2_large,
                    type = Type.DEPTH,
                    downloadSize = 317659176,
                    fixedTileSize = 518,
                    recommendedRamGb = 4,
                    speed = Speed.VerySlow(25.274f),
                    checksum = "3e200ab06da930f33ac5d1a5d4ad3fa2342237dcadcbbe124fd5fdec97713c1b"
                ),
                NeuralModel(
                    downloadLink = res("depth/depth_anything_v2_vitl_fp32.tflite"),
                    title = "Depth Anything V2 Large (FP32)",
                    description = R.string.model_depth_anything_v2_large_fp32,
                    type = Type.DEPTH,
                    downloadSize = 1336828884,
                    fixedTileSize = 518,
                    recommendedRamGb = 6,
                    speed = Speed.VerySlow(49.386f),
                    checksum = "fe33e4b179be74697781b9e1b24ea8a77881eb7e419432c5d5dbf8cab3c4a9d5"
                ),
                NeuralModel(
                    downloadLink = res("depth/depth_anything_v3_small_int8.tflite"),
                    title = "Depth Anything 3 Small (INT8)",
                    description = R.string.model_depth_anything_v3_small,
                    type = Type.DEPTH,
                    downloadSize = 32529376,
                    fixedTileSize = 504,
                    channelsFirstOutput = true,
                    recommendedRamGb = 3,
                    speed = Speed.Normal(4.183f),
                    checksum = "1a7eab485980a0af51b58921c1df7ad420333572182144ff9a44f4d087487fa4"
                ),
                NeuralModel(
                    downloadLink = res("depth/depth_anything_v3_small_fp32.tflite"),
                    title = "Depth Anything 3 Small (FP32)",
                    description = R.string.model_depth_anything_v3_small_fp32,
                    type = Type.DEPTH,
                    downloadSize = 141368688,
                    fixedTileSize = 504,
                    channelsFirstOutput = true,
                    recommendedRamGb = 3,
                    speed = Speed.Normal(5.947f),
                    checksum = "1f057c8e1732ddaa3c23c9340371c47840d96b28c1b0e96be1436350410b8541"
                ),
                NeuralModel(
                    downloadLink = res("depth/depth_anything_v3_base_int4.tflite"),
                    title = "Depth Anything 3 Base (INT4)",
                    description = R.string.model_depth_anything_v3_base,
                    type = Type.DEPTH,
                    downloadSize = 108254304,
                    fixedTileSize = 504,
                    channelsFirstOutput = true,
                    recommendedRamGb = 3,
                    speed = Speed.Slow(12.443f),
                    checksum = "4fa0ce7a8d3bb1fccbe040c63f2c993db47823818b2da92a99c4f3f0395b14d3"
                ),
                NeuralModel(
                    downloadLink = res("depth/depth_anything_v3_base_fp32.tflite"),
                    title = "Depth Anything 3 Base (FP32)",
                    description = R.string.model_depth_anything_v3_base_fp32,
                    type = Type.DEPTH,
                    downloadSize = 474667628,
                    fixedTileSize = 504,
                    channelsFirstOutput = true,
                    recommendedRamGb = 4,
                    speed = Speed.Slow(19.682f),
                    checksum = "efe8acbdb097e42169aa4887a9208e0431d8bf3bd82bf245378462a81256ba5e"
                ),
                NeuralModel(
                    downloadLink = res("depth/depth_anything_v3_large_int4.tflite"),
                    title = "Depth Anything 3 Large (INT4)",
                    description = R.string.model_depth_anything_v3_large,
                    type = Type.DEPTH,
                    downloadSize = 303286384,
                    fixedTileSize = 518,
                    channelsFirstOutput = true,
                    recommendedRamGb = 6,
                    speed = Speed.VerySlow(35.718f),
                    checksum = "80e57d931ff9a64f6ac33313bc3f2861f05ed14022cd6f301174f876f625f390"
                ),
                NeuralModel(
                    downloadLink = res("depth/depth_anything_v3_large_fp32.tflite"),
                    title = "Depth Anything 3 Large (FP32)",
                    description = R.string.model_depth_anything_v3_large_fp32,
                    type = Type.DEPTH,
                    downloadSize = 1499303308,
                    fixedTileSize = 504,
                    channelsFirstOutput = true,
                    recommendedRamGb = 6,
                    speed = Speed.VerySlow(58.241f),
                    checksum = "8c69651aad596e0356f8f21cdc8e55389cc72b25d76ddd39eb4ab60ca213cce3"
                ),
                NeuralModel(
                    downloadLink = res("depth/depth_anything_v3_mono_large_q4.tflite"),
                    title = "Depth Anything 3 Mono Large (Q4)",
                    description = R.string.model_depth_anything_v3_mono_large,
                    type = Type.DEPTH,
                    downloadSize = 289543736,
                    fixedTileSize = 518,
                    recommendedRamGb = 4,
                    speed = Speed.VerySlow(31.684f),
                    checksum = "b0605a38f37244b94ff74ac3504885454dad4827b04368fe18b7d266cdb28d3a"
                ),
                NeuralModel(
                    downloadLink = res("depth/depth_anything_v3_mono_large_fp32.tflite"),
                    title = "Depth Anything 3 Mono Large (FP32)",
                    description = R.string.model_depth_anything_v3_mono_large_fp32,
                    type = Type.DEPTH,
                    downloadSize = 1337025080,
                    fixedTileSize = 518,
                    recommendedRamGb = 6,
                    speed = Speed.VerySlow(46.927f),
                    checksum = "e74c8522e5d8668c69dce0713306b291fabb6445f2ab187db593587aba67649c"
                ),
                NeuralModel(
                    downloadLink = res("style/arbitrary_style_transfer_litert.zip"),
                    title = "Arbitrary Style Transfer",
                    description = R.string.model_arbitrary_style_transfer,
                    type = Type.STYLE_TRANSFER,
                    downloadSize = 10826643,
                    recommendedRamGb = 4,
                    speed = Speed.Fast(0.953f),
                    checksum = "775b2ea90eba2c1163ee4f1964c63382fa6a30232acd6f34a34d40f77059a016"
                ),
                NeuralModel(
                    downloadLink = res("style/microast_style_transfer_litert.zip"),
                    title = "MicroAST",
                    description = R.string.model_microast_style_transfer,
                    type = Type.STYLE_TRANSFER,
                    downloadSize = 1761502,
                    recommendedRamGb = 2,
                    speed = Speed.VeryFast(0.512f),
                    checksum = "976cfbdf91b92b3416c60cdf740eb617c42995cf0b0c5bb0d53931b9d7a97240"
                ),
                NeuralModel(
                    downloadLink = res("style/aesfa_style_transfer_litert.zip"),
                    title = "AesFA",
                    description = R.string.model_aesfa_style_transfer,
                    type = Type.STYLE_TRANSFER,
                    downloadSize = 11985668,
                    recommendedRamGb = 3,
                    speed = Speed.Fast(1.514f),
                    checksum = "c65d4c632bc9ea7c873a8a22638ffcb348d242bbd610c5c39af6d641b98ad54f"
                ),
                NeuralModel(
                    downloadLink = res("style/$OPTIMIZATION_STYLE_TRANSFER_MODEL_NAME"),
                    title = "VGG19 Optimization",
                    description = R.string.model_vgg19_optimization_style_transfer,
                    type = Type.STYLE_TRANSFER,
                    downloadSize = 48_039_268,
                    recommendedRamGb = 4,
                    speed = Speed.VerySlow(43.912f),
                    checksum = "3aadc6e068c6292b8dbb065aa2db7ee633efcce9d2216d2c2eb081b3c6cf2a6f"
                ),
                NeuralModel(
                    downloadLink = res("enhance/fbcnn/fbcnn_color_fp16.tflite"),
                    title = "FBCNN Color",
                    description = R.string.model_fbcnn_color_fp16,
                    type = Type.DE_JPEG,
                    downloadSize = 210112500,
                    fixedTileSize = 256,
                    channelsFirstOutput = true,
                    recommendedRamGb = 4,
                    speed = Speed.Fast(2.003f),
                    checksum = "15e1bad15921ea4f510c0c5e22412deabcd69cfce265444f5a8d1d6f9409cd0c"
                ),
                NeuralModel(
                    downloadLink = res("enhance/fbcnn/fbcnn_grey_fp16.tflite"),
                    title = "FBCNN Grayscale",
                    description = R.string.model_fbcnn_gray_fp16,
                    type = Type.DE_JPEG,
                    downloadSize = 210103288,
                    fixedTileSize = 256,
                    channelsFirstOutput = true,
                    recommendedRamGb = 4,
                    speed = Speed.VeryFast(1.992f),
                    checksum = "a3510fa45548c95cc8e19baf7ffe21d298cda52d857c93f3e17dad107586dbe5"
                ),
                NeuralModel(
                    downloadLink = res("enhance/fbcnn/fbcnn_gray_double_fp16.tflite"),
                    title = "FBCNN Grayscale Strong",
                    description = R.string.model_fbcnn_gray_double_fp16,
                    type = Type.DE_JPEG,
                    downloadSize = 210103296,
                    fixedTileSize = 256,
                    channelsFirstOutput = true,
                    recommendedRamGb = 4,
                    speed = Speed.VeryFast(1.934f),
                    checksum = "7ad0937fa7fce44b1081080079992efbf3734fd73afeba45e454eecca4d15bc3"
                ),
                NeuralModel(
                    downloadLink = res("enhance/scunet/scunet_color-GAN.tflite"),
                    title = "SCUNet Color GAN",
                    description = R.string.model_scunet_color_gan_fp16,
                    type = Type.DENOISE,
                    downloadSize = 96016692,
                    fixedTileSize = 256,
                    recommendedRamGb = 3,
                    speed = Speed.Fast(2.715f),
                    checksum = "606c30c12cb242ac6564cf5d674fed284866e57e2e3e47dc17f588604e038ced"
                ),
                NeuralModel(
                    downloadLink = res("enhance/scunet/scunet_color-PSNR.tflite"),
                    title = "SCUNet Color PSNR",
                    description = R.string.model_scunet_color_psnr_fp16,
                    type = Type.DENOISE,
                    downloadSize = 96016692,
                    fixedTileSize = 256,
                    recommendedRamGb = 3,
                    speed = Speed.Fast(2.633f),
                    checksum = "1624e9c5d9b53c88cb00a5cd0b18e1c2754473479ec9e4cd32b144fccf828d42"
                ),
                NeuralModel(
                    downloadLink = res("enhance/scunet/scunet_gray_15_fp16.tflite"),
                    title = "SCUNet Grayscale 15",
                    description = R.string.model_scunet_gray_15_fp16,
                    type = Type.DENOISE,
                    downloadSize = 118579220,
                    fixedTileSize = 256,
                    channelsFirstOutput = true,
                    recommendedRamGb = 3,
                    speed = Speed.Fast(3.048f),
                    checksum = "fba3216850e80c9fcbf9126ffc435ec0a2b05b5d742c416eff26c569c8b51fa9"
                ),
                NeuralModel(
                    downloadLink = res("enhance/scunet/scunet_gray_25_fp16.tflite"),
                    title = "SCUNet Grayscale 25",
                    description = R.string.model_scunet_gray_25_fp16,
                    type = Type.DENOISE,
                    downloadSize = 118579220,
                    fixedTileSize = 256,
                    channelsFirstOutput = true,
                    recommendedRamGb = 3,
                    speed = Speed.Fast(3.033f),
                    checksum = "a2ae584b12db1d11d14e1f8a383f999e9b2e89f8e8ce94d8045accbeea8949a4"
                ),
                NeuralModel(
                    downloadLink = res("enhance/scunet/scunet_gray_50_fp16.tflite"),
                    title = "SCUNet Grayscale 50",
                    description = R.string.model_scunet_gray_50_fp16,
                    type = Type.DENOISE,
                    downloadSize = 118579220,
                    fixedTileSize = 256,
                    channelsFirstOutput = true,
                    recommendedRamGb = 3,
                    speed = Speed.Fast(3.058f),
                    checksum = "f1aea150d348fffaa685ba7d6faef36bff4d4217e5ebd0c003998b90edda1a0f"
                ),
                NeuralModel(
                    downloadLink = res("enhance/scunet/scunet_color_15_fp16.tflite"),
                    title = "SCUNet Color 15",
                    description = R.string.model_scunet_color_15_fp16,
                    type = Type.DENOISE,
                    downloadSize = 118413072,
                    fixedTileSize = 256,
                    channelsFirstOutput = true,
                    recommendedRamGb = 4,
                    speed = Speed.Fast(7.095f),
                    checksum = "f401904d205713111a1acffbb5174313d89ef2d999f18e8b0bb5e2d981e78c89"
                ),
                NeuralModel(
                    downloadLink = res("enhance/scunet/scunet_color_25_fp16.tflite"),
                    title = "SCUNet Color 25",
                    description = R.string.model_scunet_color_25_fp16,
                    type = Type.DENOISE,
                    downloadSize = 118413068,
                    fixedTileSize = 256,
                    channelsFirstOutput = true,
                    recommendedRamGb = 4,
                    speed = Speed.Fast(6.994f),
                    checksum = "e368afe9560f9ae437c2eba216c3866bf69b581583f9277e9dc6e8bf361c1b0b"
                ),
                NeuralModel(
                    downloadLink = res("enhance/scunet/scunet_color_50_fp16.tflite"),
                    title = "SCUNet Color 50",
                    description = R.string.model_scunet_color_50_fp16,
                    type = Type.DENOISE,
                    downloadSize = 118413068,
                    fixedTileSize = 256,
                    channelsFirstOutput = true,
                    recommendedRamGb = 4,
                    speed = Speed.Normal(7.229f),
                    checksum = "5ea1fea6faf36726618defde32bc6c0f2ec4d53fecf6b963e9ca00bd2f58ddbb"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/nanomodels/1x-AnimeUndeint-Compact-fp16.tflite"),
                    title = "Anime Undeint",
                    description = R.string.model_anime_undeint,
                    type = Type.ANIME,
                    downloadSize = 2390340,
                    recommendedRamGb = 2,
                    speed = Speed.VeryFast(0.497f),
                    checksum = "7fa370b77016383290d233795407226f8420ffdb693b10de9fa156d0c8e9e972"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/nanomodels/1x-BroadcastToStudio_Compact-fp16.tflite"),
                    title = "Broadcast To Studio",
                    description = R.string.model_broadcast,
                    type = Type.ARTIFACTS,
                    downloadSize = 1205648,
                    recommendedRamGb = 4,
                    speed = Speed.VeryFast(0.625f),
                    checksum = "7b655161434a04e5a84a5c94c86043d92f9d9f2d84962bebd31cff95cf5e192c"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/nanomodels/1x-RGB-max-Denoise-fp16.tflite"),
                    title = "RGB Max Denoise",
                    description = R.string.model_rgb_max_denoise_fp16,
                    type = Type.DENOISE,
                    downloadSize = 313092,
                    recommendedRamGb = 2,
                    speed = Speed.VeryFast(0.172f),
                    checksum = "48ba008cb4c165999cbc8e18e8eef752fcae6924ef72f04e0d8d7cb6d9e53528"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/nanomodels/1x-WB-Denoise-fp16.tflite"),
                    title = "WB Denoise",
                    description = R.string.model_wb_denoise,
                    type = Type.DENOISE,
                    downloadSize = 313088,
                    recommendedRamGb = 2,
                    speed = Speed.VeryFast(0.177f),
                    checksum = "83d31633bb17a13630b92b297ff5cf70209d534a00afe722e01712398da01f6f"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/nanomodels/1x-span-anime-pretrain-fp16.tflite"),
                    title = "SPAN Anime Pretrain",
                    description = R.string.model_span_anime_pretrain,
                    type = Type.ANIME,
                    downloadSize = 831068,
                    recommendedRamGb = 3,
                    speed = Speed.VeryFast(0.399f),
                    checksum = "75f6db1966d899ecb06e72a89602ae3cba697488c90a507090dc45c2817b088e"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/nanomodels/1xBook-Compact-fp16.tflite"),
                    title = "Book Scan",
                    description = R.string.model_book_scan,
                    type = Type.SCANS,
                    downloadSize = 1205632,
                    recommendedRamGb = 2,
                    speed = Speed.VeryFast(0.452f),
                    checksum = "18f411b3cd3484dca0a756b46141e3ab64701eabeba1ffcac0ad3f929b4be540"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/nanomodels/1xOverExposureCorrection_compact-fp16.tflite"),
                    title = "Overexposure Correction",
                    description = R.string.model_overexposure,
                    type = Type.ENHANCE,
                    downloadSize = 2390348,
                    recommendedRamGb = 2,
                    speed = Speed.VeryFast(0.492f),
                    checksum = "ba8abe8b715189dba7ac8e56531020fdee321a382f184271a6003d12ae9c23e4"
                ),
                NeuralModel(
                    downloadLink = res("zero_dcepp.tflite"),
                    title = "Zero-DCE++",
                    description = R.string.model_zero_dcepp,
                    type = Type.ENHANCE,
                    downloadSize = 54480,
                    fixedTileSize = 504,
                    channelsFirstOutput = true,
                    recommendedRamGb = 2,
                    speed = Speed.VeryFast(0.002f),
                    checksum = "939f2b4446a27cfd7b6bb3fffe8f98ccb7c11a4e5483fc74ee490893f5168f0d"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x-Anti-Aliasing-fp16.tflite"),
                    title = "Anti-Aliasing",
                    description = R.string.model_antialias,
                    type = Type.ARTIFACTS,
                    downloadSize = 33508284,
                    recommendedRamGb = 6,
                    speed = Speed.Slow(14.806f),
                    checksum = "d84c9ab9e8c9912513219bdc095a9000db4688f52133824957db594cd7d56f72"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_ColorizerV2_22000G-fp16.tflite"),
                    title = "Colorizer",
                    description = R.string.model_colorizer,
                    type = Type.COLORIZE,
                    downloadSize = 33508288,
                    recommendedRamGb = 6,
                    speed = Speed.Slow(15.125f),
                    checksum = "6124729bf8b393293ce86aad861e3982e6a6effd0bcf14465db43174293665e8"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_DeSharpen-fp16.tflite"),
                    title = "DeSharpen",
                    description = R.string.model_desharpen,
                    type = Type.ENHANCE,
                    downloadSize = 33508280,
                    recommendedRamGb = 6,
                    speed = Speed.VerySlow(15.593f),
                    checksum = "fb3cf959fb9a2826f031bbf72c7f371d85ec4298c045dcbe07e829edeaf77240"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_DeEdge-fp16.tflite"),
                    title = "DeEdge",
                    description = R.string.model_deedge,
                    type = Type.ARTIFACTS,
                    downloadSize = 33508276,
                    recommendedRamGb = 6,
                    speed = Speed.Normal(14.099f),
                    checksum = "0de2df6f7d259ada2c27bcd663cc61c6ef8e669b74c93db72a1f781146e8ddc3"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_GainresV4-fp16.tflite"),
                    title = "GainRes",
                    description = R.string.model_gainres,
                    type = Type.ENHANCE,
                    downloadSize = 33508280,
                    recommendedRamGb = 6,
                    speed = Speed.Normal(14.415f),
                    checksum = "0de61fa74c930bd0b2bc49117f6037f40770514c719a4a3d4de0cc0b3c483aa7"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x-DeBink-v4.tflite"),
                    title = "DeBink v4",
                    description = R.string.model_debink_v4,
                    type = Type.ENHANCE,
                    downloadSize = 33508276,
                    recommendedRamGb = 6,
                    speed = Speed.Normal(12.947f),
                    checksum = "f258d8a474b7656357aba9483a269763f751d862caece47069492d0b6f8bff9e"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x-DeBink-v5.tflite"),
                    title = "DeBink v5",
                    description = R.string.model_debink_v5,
                    type = Type.ENHANCE,
                    downloadSize = 33508276,
                    recommendedRamGb = 6,
                    speed = Speed.Normal(13.597f),
                    checksum = "ff50b1bbfaee931bcf4664a6722c8b5f1239397b4c6e7d033d7103dc27dedf2c"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x-DeBink-v6.tflite"),
                    title = "DeBink v6",
                    description = R.string.model_debink_v6,
                    type = Type.ENHANCE,
                    downloadSize = 33508276,
                    recommendedRamGb = 6,
                    speed = Speed.Normal(13.789f),
                    checksum = "2afacf311a715431c2cff7e385be94e97533a51231bd378f017ebfa363f1a240"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x-KDM003-scans-fp16.tflite"),
                    title = "KDM003 Scans",
                    description = R.string.model_kdm003_scans,
                    type = Type.SCANS,
                    downloadSize = 33508284,
                    recommendedRamGb = 6,
                    speed = Speed.Slow(14.948f),
                    checksum = "35c1576e346d6c42758076b6693033d7b5a459c1b23092413bd8e635275fc06d"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x-NMKD-Jaywreck3-Lite-fp16.tflite"),
                    title = "NMKD Jaywreck3 Lite",
                    description = R.string.model_nmkd_jaywreck3_lite,
                    type = Type.ENHANCE,
                    downloadSize = 10139604,
                    recommendedRamGb = 2,
                    speed = Speed.Fast(4.896f),
                    checksum = "28ca2c478326f88004e472e04dcf97c4adb3c4a94006d941dc4ccebf1858da97"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x-SpongeColor-Lite-fp16.tflite"),
                    title = "SpongeColor Lite",
                    description = R.string.model_spongecolor_lite,
                    type = Type.COLORIZE,
                    downloadSize = 10138452,
                    recommendedRamGb = 6,
                    speed = Speed.Fast(4.731f),
                    checksum = "ed2b359f9a8b3296322b2cdb22d1f10ba09db96d5ac6e6c78617fc22ddcc44be"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x-cinepak-fp16.tflite"),
                    title = "Cinepak",
                    description = R.string.model_cinepak,
                    type = Type.ARTIFACTS,
                    downloadSize = 33508276,
                    recommendedRamGb = 6,
                    speed = Speed.VerySlow(15.515f),
                    checksum = "ce399d6d9bacda6615c5d357d2b37e8402baeadcb558265d2b0cb46618d1c4a8"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_BCGone-DetailedV2_40-60_115000_G-fp16.tflite"),
                    title = "BCGone Detailed V2",
                    description = R.string.model_bcgone_detailed_v2,
                    type = Type.ENHANCE,
                    downloadSize = 33508304,
                    recommendedRamGb = 6,
                    speed = Speed.Normal(14.694f),
                    checksum = "94c3cbdafd7d285f906ded64cfe5be4040181f61ec0c91a5c3db7e04689624e1"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_BCGone_Smooth_110000_G-fp16.tflite"),
                    title = "BCGone Smooth",
                    description = R.string.model_bcgone_smooth,
                    type = Type.ENHANCE,
                    downloadSize = 33508292,
                    recommendedRamGb = 6,
                    speed = Speed.VerySlow(15.44f),
                    checksum = "727338d117d051d3e0a64af18797baaa6dc938687bb0fd10f576071f97bac1c1"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_Bandage-Smooth-fp16.tflite"),
                    title = "Bandage Smooth",
                    description = R.string.model_bandage_smooth,
                    type = Type.ARTIFACTS,
                    downloadSize = 33508284,
                    recommendedRamGb = 6,
                    speed = Speed.Slow(15.176f),
                    checksum = "aa34f6b1a9fa7373a91efba5684de840d92e3d342a2219c1fb5137153e2f21ab"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_Bendel_Halftone-fp32.tflite"),
                    title = "Bendel Halftone",
                    description = R.string.model_bendel_halftone,
                    type = Type.ARTIFACTS,
                    downloadSize = 10484288,
                    fixedTileSize = 128,
                    channelsFirstOutput = true,
                    recommendedRamGb = 6,
                    speed = Speed.Fast(4.019f),
                    checksum = "2d957bde90c9e31e9806a627ae2ef98fa610445d7fd4106cd1e5d00efa64f483"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_DitherDeleterV3-Smooth-fp16.tflite"),
                    title = "Dither Deleter V3 Smooth",
                    description = R.string.model_dither_deleter_v3_smooth,
                    type = Type.ENHANCE,
                    downloadSize = 33508292,
                    recommendedRamGb = 6,
                    speed = Speed.VerySlow(15.618f),
                    checksum = "00515684f851cec623b01dd40681ed63d30247665ce3ad5366a133547910d88a"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_JPEGDestroyerV2_96000G-fp16.tflite"),
                    title = "JPEG Destroyer V2",
                    description = R.string.model_jpeg_destroyer_v2,
                    type = Type.DE_JPEG,
                    downloadSize = 33508292,
                    recommendedRamGb = 6,
                    speed = Speed.Slow(14.9f),
                    checksum = "8d3f013205a8d741bebef7b22c000f9ed33e7a2a0ad54f59ba333440a57872f6"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_NMKD-h264Texturize-fp16.tflite"),
                    title = "NMKD H264 Texturize",
                    description = R.string.model_nmkd_h264_texturize,
                    type = Type.ARTIFACTS,
                    downloadSize = 33508288,
                    recommendedRamGb = 6,
                    speed = Speed.Slow(14.886f),
                    checksum = "608f5c2dd427c57925a281152ab0c13c8df2e1a018a1f04c23f70d3d4c3ca4de"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/VHS-Sharpen-1x_46000_G-fp16.tflite"),
                    title = "VHS Sharpen",
                    description = R.string.model_vhs_sharpen,
                    type = Type.ENHANCE,
                    downloadSize = 66876860,
                    fixedTileSize = 128,
                    channelsFirstOutput = true,
                    recommendedRamGb = 6,
                    speed = Speed.Slow(15.192f),
                    checksum = "48ced72b32b301e64cb29f65a4d2420bb8adb3c12008fdb329a9bb43c2b274f5"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_artifacts_dithering_alsa-fp16.tflite"),
                    title = "Artifacts Dithering ALSA",
                    description = R.string.model_artifacts_dithering_alsa,
                    type = Type.ARTIFACTS,
                    downloadSize = 33502472,
                    recommendedRamGb = 6,
                    speed = Speed.VerySlow(15.392f),
                    checksum = "5b08dba136575d51c9b6dfba36447e46b298286cc742dcfefcb55d38fc6202c7"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_NMKD-BrightenRedux_200k-fp16.tflite"),
                    title = "NMKD Brighten Redux",
                    description = R.string.model_nmkd_brighten_redux,
                    type = Type.ENHANCE,
                    downloadSize = 33502468,
                    recommendedRamGb = 6,
                    speed = Speed.Slow(14.863f),
                    checksum = "7e44cda72ee920c8349c49082927ce8bc83d313459e96fb2658d2a868639c755"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_nmkdbrighten_10000_G-fp16.tflite"),
                    title = "NMKD Brighten",
                    description = R.string.model_nmkd_brighten,
                    type = Type.ENHANCE,
                    downloadSize = 33502468,
                    recommendedRamGb = 6,
                    speed = Speed.Slow(14.803f),
                    checksum = "442323f001f797a45e57f6bfcfefd6f33b60b5fa5b03c72561f60bc08ed4ef7f"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_NMKDDetoon_97500_G-fp16.tflite"),
                    title = "NMKD Detoon",
                    description = R.string.model_nmkd_detoon,
                    type = Type.ENHANCE,
                    downloadSize = 33502464,
                    recommendedRamGb = 6,
                    speed = Speed.Slow(14.817f),
                    checksum = "858b4d2ace4219638fca8f9d6717bd6fab6a4edb3b8c500a801e0739896ccbab"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_NoiseToner-Poisson-Detailed_108000_G-fp16.tflite"),
                    title = "Noise Toner Poisson Detailed",
                    description = R.string.model_noise_toner_poisson_detailed,
                    type = Type.DENOISE,
                    downloadSize = 33502484,
                    recommendedRamGb = 6,
                    speed = Speed.Normal(14.463f),
                    checksum = "b48ce9b7be0f7a6f4fc10628daa2958e5cd997b32b6ea7b8a6caee0e5e3dbba2"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_NoiseToner-Poisson-Soft_101000_G-fp16.tflite"),
                    title = "Noise Toner Poisson Soft",
                    description = R.string.model_noise_toner_poisson_soft,
                    type = Type.DENOISE,
                    downloadSize = 33502480,
                    recommendedRamGb = 6,
                    speed = Speed.Normal(14.606f),
                    checksum = "797780e9a72cd9e2cece6a3ceea6336983c8aecc4e56183b148704c5e19f4746"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_NoiseToner-Uniform-Detailed_100000_G-fp16.tflite"),
                    title = "Noise Toner Uniform Detailed",
                    description = R.string.model_noise_toner_uniform_detailed,
                    type = Type.DENOISE,
                    downloadSize = 33502484,
                    recommendedRamGb = 6,
                    speed = Speed.Normal(14.802f),
                    checksum = "833c607991e47e8e6d59f53a6ba1c472fe9710738a3452648a203c89d977b913"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_NoiseToner-Uniform-Soft_100000_G-fp16.tflite"),
                    title = "Noise Toner Uniform Soft",
                    description = R.string.model_noise_toner_uniform_soft,
                    type = Type.DENOISE,
                    downloadSize = 33502480,
                    recommendedRamGb = 6,
                    speed = Speed.Slow(15.001f),
                    checksum = "c122303cd72c61181ae82bee2ebd20c5e68c8941aa16147f3dc19f00b4a86741"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_Repainter_20000_G-fp16.tflite"),
                    title = "Repainter",
                    description = R.string.model_repainter,
                    type = Type.ENHANCE,
                    downloadSize = 33502464,
                    recommendedRamGb = 6,
                    speed = Speed.Normal(14.775f),
                    checksum = "31ed634fef9803a58a0df81a55a8bd9a4cc561b49674356dbac639153df7e22e"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x-Debandurh-FS-Ultra-lite-fp16.tflite"),
                    title = "Debandurh FS Ultra Lite",
                    description = R.string.model_debandurh_fs_ultra_lite,
                    type = Type.ENHANCE,
                    downloadSize = 1378420,
                    recommendedRamGb = 6,
                    speed = Speed.VeryFast(0.741f),
                    checksum = "2e15a54fa66b817e0de9657a1451d6d032440d747bf241b41f0c2d85b42cdf28"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_JPEG_00-20.tflite"),
                    title = "JPEG 0-20",
                    description = R.string.model_jpeg_0_20,
                    type = Type.DE_JPEG,
                    downloadSize = 33510240,
                    recommendedRamGb = 4,
                    speed = Speed.VerySlow(15.994f),
                    checksum = "9ffd514ab777436c0fe371c84612dd7f27630726ca8a9edc203b667b3901c62c"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_JPEG_20-40.tflite"),
                    title = "JPEG 20-40",
                    description = R.string.model_jpeg_20_40,
                    type = Type.DE_JPEG,
                    downloadSize = 33510240,
                    recommendedRamGb = 4,
                    speed = Speed.VerySlow(15.754f),
                    checksum = "8bc255b126041282a10885bbc4d0bd71d0a32a279a47b8760548acb17fdcc22b"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_JPEG_40-60.tflite"),
                    title = "JPEG 40-60",
                    description = R.string.model_jpeg_40_60,
                    type = Type.DE_JPEG,
                    downloadSize = 33510240,
                    recommendedRamGb = 4,
                    speed = Speed.VerySlow(15.959f),
                    checksum = "da7744339447c43a1b456e5c2462c65f3d0e82899dc8fc16994d06493c8fe61d"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_JPEG_60-80.tflite"),
                    title = "JPEG 60-80",
                    description = R.string.model_jpeg_60_80,
                    type = Type.DE_JPEG,
                    downloadSize = 33510240,
                    recommendedRamGb = 4,
                    speed = Speed.Normal(14.307f),
                    checksum = "6a97eccbe4fd7ef6156ee948b796c2713277b147c6ba544f5ce1bd08271175fe"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_JPEG_80-100.tflite"),
                    title = "JPEG 80-100",
                    description = R.string.model_jpeg_80_100,
                    type = Type.DE_JPEG,
                    downloadSize = 33510240,
                    recommendedRamGb = 4,
                    speed = Speed.Slow(15.018f),
                    checksum = "c518bbf613394343ab4637461dfa8b05b69da745f3ecc02e5672ed841c434d1d"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_DeBLR.tflite"),
                    title = "DeBLR",
                    description = R.string.model_deblr,
                    type = Type.ENHANCE,
                    downloadSize = 33510236,
                    recommendedRamGb = 6,
                    speed = Speed.VerySlow(16.079f),
                    checksum = "aba3a7a9f9d06ca67c19784731922e11ccbbfadb03780935c3ccb59646b9378f"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_artifacts_jpg_00_20_alsa-fp16.tflite"),
                    title = "JPEG Artifacts 0-20",
                    description = R.string.model_artifacts_jpg_0_20,
                    type = Type.DE_JPEG,
                    downloadSize = 33493640,
                    recommendedRamGb = 4,
                    speed = Speed.Slow(15.041f),
                    checksum = "3e6794b3518ab0d7d8fb7455068455f6ecc290331fa4e3b5a67c858b5691d592"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_artifacts_jpg_20_40_alsa-fp16.tflite"),
                    title = "JPEG Artifacts 20-40",
                    description = R.string.model_artifacts_jpg_20_40,
                    type = Type.DE_JPEG,
                    downloadSize = 33493640,
                    recommendedRamGb = 4,
                    speed = Speed.Normal(14.733f),
                    checksum = "681a793c2303fb08c68df6912368860e262b93d9b8c4c61583367349c3fa86ab"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_artifacts_jpg_40_60_alsa-fp16.tflite"),
                    title = "JPEG Artifacts 40-60",
                    description = R.string.model_artifacts_jpg_40_60,
                    type = Type.DE_JPEG,
                    downloadSize = 33493640,
                    recommendedRamGb = 4,
                    speed = Speed.Slow(14.973f),
                    checksum = "88bfe145c4544184825079f8a8c0386b020722de0c122327aadc4451666829b4"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_artifacts_jpg_60_80_alsa-fp16.tflite"),
                    title = "JPEG Artifacts 60-80",
                    description = R.string.model_artifacts_jpg_60_80,
                    type = Type.DE_JPEG,
                    downloadSize = 33493640,
                    recommendedRamGb = 4,
                    speed = Speed.Normal(14.572f),
                    checksum = "a3ab68123f99b0b0eb1fb2b9d00393100ebbe40139e17ac1aa6f20aedf38c091"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_artifacts_jpg_80_100_alsa-fp16.tflite"),
                    title = "JPEG Artifacts 80-100",
                    description = R.string.model_artifacts_jpg_80_100,
                    type = Type.DE_JPEG,
                    downloadSize = 33493640,
                    recommendedRamGb = 4,
                    speed = Speed.VerySlow(15.404f),
                    checksum = "31019199dc99383baa80c610e29acdf3e40b9b66fe4d65dcea5e09773b146ce8"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_ReDetail_v2_126000_G-fp16.tflite"),
                    title = "ReDetail v2",
                    description = R.string.model_redetail_v2,
                    type = Type.ENHANCE,
                    downloadSize = 33493636,
                    recommendedRamGb = 4,
                    speed = Speed.Slow(15.265f),
                    checksum = "fe1eed739b9b07feec8cd8a0283a474db2f798873c9fb8ad561aa3523527d615"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x-ITF-SkinDiffDetail-Lite-v1.tflite"),
                    title = "ITF Skin DiffDetail Lite",
                    description = R.string.model_itf_skin_diffdetail_lite,
                    type = Type.ENHANCE,
                    downloadSize = 10140692,
                    recommendedRamGb = 4,
                    speed = Speed.Fast(5.138f),
                    checksum = "5708ed71482448028ceaf0143f13326a4a2622efe186bd4d9b0c8331d83a82bb"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_SBDV-DeJPEG-Lite_130000_G.tflite"),
                    title = "SBDV DeJPEG",
                    description = R.string.model_sbdv_dejpeg,
                    type = Type.DE_JPEG,
                    downloadSize = 10140692,
                    recommendedRamGb = 4,
                    speed = Speed.Fast(5.158f),
                    checksum = "314ae6f00bb07f260f48746f47887e36c824d0846067a4c1576b96a3f6b652e8"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_ISO_denoise_v1.tflite"),
                    title = "ISO Denoise v1",
                    description = R.string.model_iso_denoise_v1,
                    type = Type.DENOISE,
                    downloadSize = 33510244,
                    recommendedRamGb = 4,
                    speed = Speed.VerySlow(15.463f),
                    checksum = "18a0405d0be662c858f572fd1b2eab89b793dbd0c015ba705089076dc94e35de"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_DeJumbo.tflite"),
                    title = "DeJumbo",
                    description = R.string.model_dejumbo,
                    type = Type.ARTIFACTS,
                    downloadSize = 33510236,
                    recommendedRamGb = 4,
                    speed = Speed.VerySlow(15.717f),
                    checksum = "d26026337e86c488c898350352b083f71a8d1c36710875bfbde80fc41f4361fb"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/ddcolor_paper_tiny.tflite"),
                    title = "DDColor Tiny",
                    description = R.string.model_ddcolor_tiny,
                    type = Type.COLORIZE,
                    downloadSize = 225921060,
                    channelsFirstOutput = true,
                    recommendedRamGb = 3,
                    speed = Speed.VeryFast(0.159f),
                    checksum = "5a04ff8a680d4cd03c9b0e02b39df62f6fccd4dd2af57a1c6007064b51f11e31"
                ),
                NeuralModel(
                    downloadLink = res("enhance/upscale/RealESRGAN-x4v3.tflite"),
                    title = "RealESRGAN x4v3",
                    description = R.string.model_realesrgan_x4v3,
                    type = Type.UPSCALE,
                    downloadSize = 4866344,
                    fixedTileSize = 512,
                    recommendedRamGb = 3,
                    speed = Speed.VeryFast(1.215f),
                    checksum = "b5743d45296ae0bd19ccb97fdb6a8bd001352cb1445f0461342ed90500c6889c"
                ),
                NeuralModel(
                    downloadLink = res("enhance/upscale/RealESRGAN_x2plus.tflite"),
                    title = "RealESRGAN x2 Plus",
                    description = R.string.model_realesrgan_x2plus,
                    type = Type.UPSCALE,
                    downloadSize = 33646964,
                    fixedTileSize = 128,
                    recommendedRamGb = 6,
                    speed = Speed.Fast(4.437f),
                    checksum = "e4481f796d8976eced4d9fbd5a795911bb26809763816abbeb8fa00efa4b5fa7"
                ),
                NeuralModel(
                    downloadLink = res("enhance/upscale/RealESRGAN_x4plus.tflite"),
                    title = "RealESRGAN x4 Plus",
                    description = R.string.model_realesrgan_x4plus,
                    type = Type.UPSCALE,
                    downloadSize = 33635076,
                    fixedTileSize = 128,
                    recommendedRamGb = 8,
                    speed = Speed.VerySlow(18.018f),
                    checksum = "50690a877e57153231318678f7b15110e17a9713a01e928c56c7038095f17b38"
                ),
                NeuralModel(
                    downloadLink = res("enhance/upscale/RealESRGAN_x4plus_anime_6B.tflite"),
                    title = "RealESRGAN x4 Plus Anime 6B",
                    description = R.string.model_realesrgan_x4plus_anime,
                    type = Type.UPSCALE,
                    downloadSize = 9000792,
                    fixedTileSize = 128,
                    recommendedRamGb = 8,
                    speed = Speed.Fast(5.793f),
                    checksum = "8c7c1807de57cf18757f0030c3366773e5d7bbdd7b95810883a769c9aeab6999"
                ),
                NeuralModel(
                    downloadLink = res("enhance/upscale/RealESRNet_x4plus.tflite"),
                    title = "RealESRNet x4 Plus",
                    description = R.string.model_realesrnet_x4plus,
                    type = Type.UPSCALE,
                    downloadSize = 33635076,
                    fixedTileSize = 128,
                    recommendedRamGb = 8,
                    speed = Speed.VerySlow(17.11f),
                    checksum = "a523b9d04e910aca06770148d77ae2aeec763b07621903fec9bc55544fc38c44"
                ),
                NeuralModel(
                    downloadLink = res("enhance/upscale/RealESRGAN_x4plus_anime_4B32F.tflite"),
                    title = "RealESRGAN x4 Plus Anime 4B",
                    description = R.string.model_realesrgan_x4plus_anime_4b32f,
                    type = Type.UPSCALE,
                    downloadSize = 5159924,
                    fixedTileSize = 128,
                    recommendedRamGb = 6,
                    speed = Speed.VeryFast(1.534f),
                    checksum = "16f4445187f059560d8dc260a34e8c6af9678d5b1728ecdbaa78ab022f209faa"
                ),
                NeuralModel(
                    downloadLink = res("enhance/upscale/x4-UltraSharpV2_fp32_op17.tflite"),
                    title = "UltraSharp x4 V2",
                    description = R.string.model_ultrasharp_v2_x4,
                    type = Type.UPSCALE,
                    downloadSize = 119765876,
                    fixedTileSize = 128,
                    recommendedRamGb = 8,
                    speed = Speed.VerySlow(36.695f),
                    checksum = "6c56f6e9948cf26efd12df8df23aad1dc132285b8af3172f2e22b256d588324c"
                ),
                NeuralModel(
                    downloadLink = res("enhance/upscale/x4-UltraSharpV2_Lite_fp16_op17.tflite"),
                    title = "UltraSharp x4 V2 Lite",
                    description = R.string.model_ultrasharp_v2_lite_x4,
                    type = Type.UPSCALE,
                    downloadSize = 34039576,
                    fixedTileSize = 128,
                    channelsFirstOutput = true,
                    recommendedRamGb = 4,
                    speed = Speed.Normal(7.718f),
                    checksum = "3f74e3dc15011ede0f2f1759025f198173610c32c19af23d4da46812521cd84d"
                ),
                NeuralModel(
                    downloadLink = res("bgremove/RMBG_1.4.tflite"),
                    title = "RMBG 1.4",
                    description = R.string.model_rmbg_1_4,
                    type = Type.REMOVE_BG,
                    downloadSize = 176126416,
                    recommendedRamGb = 3,
                    speed = Speed.Normal(0.603f),
                    checksum = "a5782109f28ba2ab2080c86d03b8e0618d6fae90641eb191592c082374d25d52"
                ),
                NeuralModel(
                    downloadLink = res("bgremove/inspyrenet.tflite"),
                    title = "InSPyReNet",
                    description = R.string.model_inspyrenet,
                    type = Type.REMOVE_BG,
                    downloadSize = 449199176,
                    channelsFirstOutput = true,
                    recommendedRamGb = 6,
                    speed = Speed.Slow(3.029f),
                    checksum = "fab3b5c14ff6a77efaeddc73f9cbb847d148f3b7272e8b54266ee05070d53ef7"
                ),
                NeuralModel(
                    downloadLink = res("bgremove/u2net.tflite"),
                    title = "U2Net",
                    description = R.string.model_u2net,
                    type = Type.REMOVE_BG,
                    downloadSize = 175988120,
                    recommendedRamGb = 3,
                    speed = Speed.Fast(0.19f),
                    checksum = "1b65736e3f4946502960b0b42110bff02e29224d1f955017e3fbe52acb8cd527"
                ),
                NeuralModel(
                    downloadLink = "https://github.com/xuebinqin/U-2-Net",
                    name = "u2netp.tflite",
                    title = "U2NetP",
                    description = R.string.model_u2netp,
                    type = Type.REMOVE_BG,
                    downloadSize = 4565780,
                    recommendedRamGb = 2,
                    speed = Speed.VeryFast(0.074f),
                    checksum = "fd05c978e281ded1528f56997f7de20e184f386a854717258834b52918449279"
                ),
                NeuralModel(
                    downloadLink = res("ddcolor_modelscope.tflite"),
                    title = "DDColor",
                    description = R.string.model_ddcolor,
                    type = Type.COLORIZE,
                    downloadSize = 917430676,
                    channelsFirstOutput = true,
                    recommendedRamGb = 6,
                    speed = Speed.VeryFast(0.362f),
                    checksum = "9bc1f512627262cdbf6425ba44085c969c4ab14b4db3f99afdf1979c6fe2a9bc"
                ),
                NeuralModel(
                    downloadLink = res("ddcolor_artistic.tflite"),
                    title = "DDColor Artistic",
                    description = R.string.model_ddcolor_artistic,
                    type = Type.COLORIZE,
                    downloadSize = 917430676,
                    channelsFirstOutput = true,
                    recommendedRamGb = 6,
                    speed = Speed.VeryFast(0.334f),
                    checksum = "e0efda4a505d76e9bd41f64458c1dfaa54b3b2214797b27c7fec6ad2365e529c"
                ),
                NeuralModel(
                    downloadLink = res("birefnet_swin_tiny_v2.tflite"),
                    title = "BiRefNet",
                    description = R.string.model_birefnet,
                    type = Type.REMOVE_BG,
                    downloadSize = 199038384,
                    recommendedRamGb = 8,
                    speed = Speed.VerySlow(4.117f),
                    checksum = "f67e53230215221257d3a725124d48c3c6e50b1108f50ab4accf438b13dd8ccc"
                ),
                NeuralModel(
                    downloadLink = res("modnet_portrait_matting.tflite"),
                    title = "MODNet",
                    description = R.string.model_modnet,
                    type = Type.REMOVE_BG,
                    downloadSize = 27244996,
                    recommendedRamGb = 2,
                    speed = Speed.VeryFast(0.061f),
                    checksum = "dca36ec99cd582700b807532d2e4c3d1a95468d89460014843fd7b0cb6e7ca1c"
                ),
                NeuralModel(
                    downloadLink = res("isnet-general-use.tflite"),
                    title = "ISNet",
                    description = R.string.model_isnet,
                    type = Type.REMOVE_BG,
                    downloadSize = 176090884,
                    recommendedRamGb = 4,
                    speed = Speed.Normal(0.573f),
                    checksum = "83515d884cf59b6082a72818e2d5d6f770987ef1eea636f6593bde497235cbe3"
                ),
                NeuralModel(
                    downloadLink = res(WATERMARK_REMOVER_MODEL_NAME),
                    title = "Watermark Remover",
                    description = R.string.model_watermark_remover,
                    type = Type.ARTIFACTS,
                    downloadSize = 339_873_824,
                    recommendedRamGb = 6,
                    speed = Speed.Normal(8.324f),
                    checksum = "c3c18397c0748b8dd9db26237b45319ca79d3762be12ba6c8cd959c031748b51"
                ),
                NeuralModel(
                    downloadLink = res("upscalers/1x-Fatality-DeBlur.tflite"),
                    title = "Fatality DeBlur",
                    description = R.string.model_fatality_deblur,
                    type = Type.ARTIFACTS,
                    downloadSize = 33508280,
                    recommendedRamGb = 6,
                    speed = Speed.Normal(11.609f),
                    checksum = "d766550da4c87c52ab7993d121dcecd3b2f3f254419c936e56ba2a4dc809b9c1"
                ),
                NeuralModel(
                    downloadLink = res("upscalers/1x-UnResize-V3.tflite"),
                    title = "UnResize V3",
                    description = R.string.model_unresize_v3,
                    type = Type.ARTIFACTS,
                    downloadSize = 33508276,
                    recommendedRamGb = 6,
                    speed = Speed.Normal(12.356f),
                    checksum = "7f5bf26001c6730dba4ecf8b7056eb7c4beda7f2d0b74ea8948c855e6d6b0186"
                ),
                NeuralModel(
                    downloadLink = res("upscalers/2xLiveActionV1_SPAN_490000.tflite"),
                    title = "LiveAction V1 SPAN x2",
                    description = R.string.model_liveaction_v1_span,
                    type = Type.UPSCALE,
                    downloadSize = 1655668,
                    recommendedRamGb = 3,
                    speed = Speed.VeryFast(0.311f),
                    checksum = "37671822dfc6652d9c2cb881903385014dc6d65b051fc7ecd4d27886fdadea1a"
                ),
                NeuralModel(
                    downloadLink = res("upscalers/2xVHS2HD-RealPLKSR.tflite"),
                    title = "VHS to HD x2",
                    description = R.string.model_vhs2hd_realplksr,
                    type = Type.UPSCALE,
                    downloadSize = 33916648,
                    fixedTileSize = 128,
                    recommendedRamGb = 4,
                    speed = Speed.Fast(5.591f),
                    checksum = "cb679fc7c82f301ea51604c1e89a2c77002bac630f2a6f67b9797c7e1b4c4f48"
                ),
                NeuralModel(
                    downloadLink = res("upscalers/2x_Text2HD_v.1-RealPLKSR.tflite"),
                    title = "Text2HD x2",
                    description = R.string.model_text2hd_v1,
                    type = Type.UPSCALE,
                    downloadSize = 33916652,
                    fixedTileSize = 128,
                    recommendedRamGb = 4,
                    speed = Speed.Fast(5.550f),
                    checksum = "40fd3fdea4fdf4ead8861e9802a12dea266d404e1d6414291a5b8cd22590e528"
                ),
                NeuralModel(
                    downloadLink = res("upscalers/4x-FrankendataPretrainer_SRFormer400K.tflite"),
                    title = "SRFormer x4",
                    description = R.string.model_frankendata_pretrainer,
                    type = Type.UPSCALE,
                    downloadSize = 117057820,
                    fixedTileSize = 64,
                    recommendedRamGb = 8,
                    speed = Speed.Slow(15.130f),
                    checksum = "86ed703c964378a4685ef8796aefe7278e7ae9bed9a71894ba84e928f7ca6a6c"
                ),
                NeuralModel(
                    downloadLink = res("upscalers/4xRealWebPhoto_v2_rgt_s.tflite"),
                    title = "RealWebPhoto v2 RGT-S x4",
                    description = R.string.model_realwebphoto_v2,
                    type = Type.UPSCALE,
                    downloadSize = 78670180,
                    fixedTileSize = 64,
                    recommendedRamGb = 8,
                    speed = Speed.VerySlow(39.655f),
                    checksum = "68916b011f62896d56fd8a5023840bb67cf70a16c4f32e3474ddaaf7b723a73d"
                ),
                NeuralModel(
                    downloadLink = res("upscalers/4xRealWebPhoto_v4_dat2.tflite"),
                    title = "RealWebPhoto v4 DAT2 x4",
                    description = R.string.model_realwebphoto_v4,
                    type = Type.UPSCALE,
                    downloadSize = 85518504,
                    fixedTileSize = 64,
                    recommendedRamGb = 8,
                    speed = Speed.VerySlow(25.959f),
                    checksum = "9c68e2365a58c87431136ca4c06dbd98d5c722cebc0f42d26d0de1a97b6de861"
                ),
                NeuralModel(
                    downloadLink = res("upscalers/DAT_2_x2.tflite"),
                    title = "DAT2 x2",
                    description = R.string.model_dat_2x,
                    type = Type.UPSCALE,
                    downloadSize = 84931360,
                    fixedTileSize = 64,
                    recommendedRamGb = 8,
                    speed = Speed.VerySlow(25.567f),
                    checksum = "ba1a44acb9ae098e2cd5c424a3aca0278af76fce81ac9ddddbce3bf81861b3c5"
                ),
                NeuralModel(
                    downloadLink = res("upscalers/DAT_2_x3.tflite"),
                    title = "DAT2 x3",
                    description = R.string.model_dat_3x,
                    type = Type.UPSCALE,
                    downloadSize = 85671200,
                    fixedTileSize = 64,
                    recommendedRamGb = 8,
                    speed = Speed.VerySlow(25.736f),
                    checksum = "9901973412cefaf10d718c5206302850f202171ba816f3fa3e0e80aa3198f294"
                ),
                NeuralModel(
                    downloadLink = res("upscalers/DAT_2_x4.tflite"),
                    title = "DAT2 x4",
                    description = R.string.model_dat_4x,
                    type = Type.UPSCALE,
                    downloadSize = 85522948,
                    fixedTileSize = 64,
                    recommendedRamGb = 8,
                    speed = Speed.VerySlow(26.169f),
                    checksum = "9fcc989d66fd09d90ebecdaa5af76f5aaf7a12f5d4498c104d90c40b830d97b5"
                ),
                NeuralModel(
                    downloadLink = res("deblurring_nafnet_2025may.tflite"),
                    title = "NAFNET deblurring",
                    description = R.string.model_nafnet_deblurring,
                    type = Type.DENOISE,
                    downloadSize = 272216580,
                    fixedTileSize = 512,
                    channelsFirstOutput = true,
                    recommendedRamGb = 4,
                    speed = Speed.VeryFast(1.371f),
                    checksum = "b49731aa101c621d52465e8539bf9d808d7be7b45d611d268897840cf60ebd67"
                ),
                NeuralModel(
                    downloadLink = res("restormer_deraining.tflite"),
                    title = "Restormer Deraining",
                    description = R.string.model_restormer_deraining,
                    type = Type.ENHANCE,
                    downloadSize = 154021604,
                    fixedTileSize = 256,
                    channelsFirstOutput = true,
                    recommendedRamGb = 6,
                    speed = Speed.Normal(12.615f),
                    checksum = "b54adb641e1af907e5f05ea3f6ef8ec09d70dd5e5cb98c79db160db8efa640e5"
                ),
                NeuralModel(
                    downloadLink = res("uvdoc_grid.tflite"),
                    title = "UVDOC Grid",
                    description = R.string.model_uvdoc_grid,
                    type = Type.SCANS,
                    downloadSize = 31589596,
                    recommendedRamGb = 2,
                    speed = Speed.VeryFast(0.912f),
                    checksum = "64455e7b17175991243e1ad67b46e5dd93e80781767344e1b8cc0b6b3a29ef20"
                ),
                NeuralModel(
                    downloadLink = res("upscalers/swin2SR-x4-bsrgan-psnr.tflite"),
                    title = "Swin2SR BSRGAN PSNR x4",
                    description = R.string.model_swin2sr_x4_bsrgan_psnr,
                    type = Type.UPSCALE,
                    downloadSize = 55807856,
                    fixedTileSize = 64,
                    recommendedRamGb = 8,
                    speed = Speed.Normal(14.478f),
                    checksum = "5c794bb539dc0ce180a43b588b6552f8d05abc46b324ffaa9d458178f4cb7b38"
                ),
                NeuralModel(
                    downloadLink = res("upscalers/BSRGAN_SwinIR-M_x4_GAN.tflite"),
                    title = "SwinIR-M BSRGAN GAN x4",
                    description = R.string.model_bsrgan_swinir_m_x4_gan,
                    type = Type.UPSCALE,
                    downloadSize = 51694160,
                    fixedTileSize = 64,
                    recommendedRamGb = 8,
                    speed = Speed.Normal(13.116f),
                    checksum = "e09d80f3545301448a37728969fadda6490f9b53940fe30035a096189fbf12ec"
                ),
                NeuralModel(
                    downloadLink = res("upscalers/RealESR-AnimeVideo-x4v3.tflite"),
                    title = "RealESR AnimeVideo x4v3",
                    description = R.string.model_realesr_animevideo_v3x4,
                    type = Type.UPSCALE,
                    downloadSize = 2493656,
                    fixedTileSize = 512,
                    recommendedRamGb = 3,
                    speed = Speed.VeryFast(0.437f),
                    checksum = "b6cb6d32fe993bfa89fe9ce75fbc5f4f4c394179792c80cb23031c26f88b9753"
                ),
                NeuralModel(
                    downloadLink = res("yolo11x-seg.tflite"),
                    title = "YOLO v11",
                    description = R.string.model_yolo,
                    type = Type.REMOVE_BG,
                    downloadSize = 248801696,
                    recommendedRamGb = 4,
                    speed = Speed.Normal(1.260f),
                    checksum = "e489e17bd98b9ae43cb8b829e9fbc989c9ece5743351df224779a9c9bf0d74a8"
                ),
                NeuralModel(
                    downloadLink = DiffusionModel.RealVis.downloadPath,
                    title = "Realistic Vision 5.1 Inpainting",
                    description = R.string.model_realvis,
                    type = Type.DIFFUSION,
                    downloadSize = DiffusionModel.RealVis.downloadSize,
                    recommendedRamGb = 6,
                    speed = Speed.VerySlow(33.103f),
                    checksum = "06797e53a5063a30ada2cd037c57dadfcee6fc3aa2f72a97a5b399a39edd31c8",
                    diffusion = DiffusionModel.RealVis
                ),
                NeuralModel(
                    downloadLink = DiffusionModel.EpicRealism.downloadPath,
                    title = "epiCRealism",
                    description = R.string.model_epic,
                    type = Type.DIFFUSION,
                    downloadSize = DiffusionModel.EpicRealism.downloadSize,
                    recommendedRamGb = 6,
                    speed = Speed.VerySlow(31.967f),
                    checksum = "3a80a521f7ca06a89c99dd5b844958d6f9e2e356648992f4b32aea5121a42093",
                    diffusion = DiffusionModel.EpicRealism
                ),
                NeuralModel(
                    downloadLink = DiffusionModel.DreamShaper.downloadPath,
                    title = "DreamShaper 8",
                    description = R.string.model_dreamshaper,
                    type = Type.DIFFUSION,
                    downloadSize = DiffusionModel.DreamShaper.downloadSize,
                    recommendedRamGb = 6,
                    speed = Speed.VerySlow(54.434f),
                    checksum = "ca311524768ce5237d60e2a1cb1c13f5d85213ca9d420db6747203499707dcd2",
                    diffusion = DiffusionModel.DreamShaper
                ),
                NeuralModel(
                    downloadLink = DiffusionModel.Anything.downloadPath,
                    title = "Anything V5",
                    description = R.string.model_anything,
                    type = Type.DIFFUSION,
                    downloadSize = DiffusionModel.Anything.downloadSize,
                    recommendedRamGb = 6,
                    speed = Speed.VerySlow(30.591f),
                    checksum = "726b5c0d67327886c955dcb7a0bff47ebb06f410be7107f4c61e7f301b2dbd9b",
                    diffusion = DiffusionModel.Anything
                ),
                NeuralModel(
                    downloadLink = DiffusionModel.AbsoluteReality.downloadPath,
                    title = "AbsoluteReality 1.8.1",
                    description = R.string.model_absolute_reality,
                    type = Type.DIFFUSION,
                    downloadSize = DiffusionModel.AbsoluteReality.downloadSize,
                    recommendedRamGb = 6,
                    speed = Speed.VerySlow(17.288f),
                    checksum = "824748d64752661f41d426f63c61f784273615798bdaae8f4fa6f8d6572a151f",
                    diffusion = DiffusionModel.AbsoluteReality
                ),
                NeuralModel(
                    downloadLink = DiffusionModel.ChilloutMix.downloadPath,
                    title = "ChilloutMix Ni",
                    description = R.string.model_chillout_mix,
                    type = Type.DIFFUSION,
                    downloadSize = DiffusionModel.ChilloutMix.downloadSize,
                    recommendedRamGb = 6,
                    speed = Speed.VerySlow(17.486f),
                    checksum = "7d18f12a65902681d73f7ea57da7d212607e992a3b1045f77842b9112ab1c2cf",
                    diffusion = DiffusionModel.ChilloutMix
                ),
                NeuralModel(
                    downloadLink = DiffusionModel.QteaMix.downloadPath,
                    title = "QteaMix Omega",
                    description = R.string.model_qtea_mix,
                    type = Type.DIFFUSION,
                    downloadSize = DiffusionModel.QteaMix.downloadSize,
                    recommendedRamGb = 6,
                    speed = Speed.VerySlow(18.780f),
                    checksum = "3b412297d03be53ec47b9ac1cff6d35f4ec0c7f520fd8f25c41082ab4049e252",
                    diffusion = DiffusionModel.QteaMix
                ),
                NeuralModel(
                    downloadLink = DiffusionModel.CuteYukiMix.downloadPath,
                    title = "CuteYukiMix Kemiaomiao",
                    description = R.string.model_cute_yuki_mix,
                    type = Type.DIFFUSION,
                    downloadSize = DiffusionModel.CuteYukiMix.downloadSize,
                    recommendedRamGb = 6,
                    speed = Speed.VerySlow(18.545f),
                    checksum = "58c23bee46bc986b94070586e613f62ddbfb3dd839b369f9a88d111a66d92338",
                    diffusion = DiffusionModel.CuteYukiMix
                ),
                NeuralModel(
                    downloadLink = DiffusionModel.PowerPaint.downloadPath,
                    title = "PowerPaint v1",
                    description = R.string.model_power_paint,
                    type = Type.DIFFUSION,
                    downloadSize = DiffusionModel.PowerPaint.downloadSize,
                    recommendedRamGb = 6,
                    speed = Speed.VerySlow(31.809f),
                    checksum = "5e754b0e581ba5b5174eb9246b4f3fadf26977f896fea2299c57fb0a5891f611",
                    diffusion = DiffusionModel.PowerPaint
                ),
                NeuralModel(
                    downloadLink = DiffusionModel.SdxlLightning.downloadPath,
                    title = "SDXL-Lightning 4-step",
                    description = R.string.model_sdxl_lightning,
                    type = Type.DIFFUSION,
                    downloadSize = DiffusionModel.SdxlLightning.downloadSize,
                    recommendedRamGb = 8,
                    speed = Speed.VerySlow(58.414f),
                    checksum = "776734d77231cb82b581c8f08a2b8b78f69bc6aff8e7655faeda18762f148cf3",
                    diffusion = DiffusionModel.SdxlLightning
                ),
                NeuralModel(
                    downloadLink = DiffusionModel.SdxlInpainting.downloadPath,
                    title = "SDXL Inpainting 0.1",
                    description = R.string.model_sdxl_inpainting,
                    type = Type.DIFFUSION,
                    downloadSize = DiffusionModel.SdxlInpainting.downloadSize,
                    recommendedRamGb = 8,
                    speed = Speed.VerySlow(255.498f),
                    checksum = "841ac4a88eba345e619c2482ca6cc1558002b7db7cf8ba93c0b165875308cbbc",
                    diffusion = DiffusionModel.SdxlInpainting
                ),
                NeuralModel(
                    downloadLink = DiffusionModel.Flux2Klein4B.downloadPath,
                    title = DiffusionModel.Flux2Klein4B.title,
                    description = R.string.model_flux_2_klein,
                    type = Type.DIFFUSION,
                    downloadSize = DiffusionModel.Flux2Klein4B.downloadSize,
                    recommendedRamGb = 12,
                    speed = Speed.VerySlow(167.917f),
                    checksum = "29d27e9165873f61fd5df186cc90d16e987a170200581fc6e73f0220263b6d0d",
                    diffusion = DiffusionModel.Flux2Klein4B
                ),
                NeuralModel(
                    downloadLink = DiffusionModel.Flux2Klein9B.downloadPath,
                    title = DiffusionModel.Flux2Klein9B.title,
                    description = R.string.model_flux_2_klein_9b,
                    type = Type.DIFFUSION,
                    downloadSize = DiffusionModel.Flux2Klein9B.downloadSize,
                    recommendedRamGb = 16,
                    speed = Speed.VerySlow(200.516f),
                    checksum = "84e6117873087225889a601aae60077dce6eb563d01826c5847707a410d2ad05",
                    diffusion = DiffusionModel.Flux2Klein9B
                ),
                NeuralModel(
                    downloadLink = DiffusionModel.Flux3Klein.downloadPath,
                    title = DiffusionModel.Flux3Klein.title,
                    description = R.string.model_flux_3_klein,
                    type = Type.DIFFUSION,
                    downloadSize = DiffusionModel.Flux3Klein.downloadSize,
                    recommendedRamGb = 12,
                    speed = Speed.VerySlow(153.070f),
                    checksum = "47fb7f1788b8f531e50aa3916505cc9d62c94a4b2d3b7fe87aae847d12d534c3",
                    diffusion = DiffusionModel.Flux3Klein
                ),
                NeuralModel(
                    downloadLink = DiffusionModel.ZImageTurbo.downloadPath,
                    title = DiffusionModel.ZImageTurbo.title,
                    description = R.string.model_z_image_turbo,
                    type = Type.DIFFUSION,
                    downloadSize = DiffusionModel.ZImageTurbo.downloadSize,
                    recommendedRamGb = 12,
                    speed = Speed.VerySlow(393.268f),
                    checksum = "bedfdf53470c53b1b326fc5b03b553c64fe02e121b3a5690b6d8d783661d88ff",
                    diffusion = DiffusionModel.ZImageTurbo
                ),
                NeuralModel(
                    downloadLink = DiffusionModel.Krea2Turbo.downloadPath,
                    title = DiffusionModel.Krea2Turbo.title,
                    description = R.string.model_krea_2_turbo,
                    type = Type.DIFFUSION,
                    downloadSize = DiffusionModel.Krea2Turbo.downloadSize,
                    recommendedRamGb = 16,
                    speed = Speed.VerySlow(227.137f),
                    checksum = "89fa40731a823d180e8d28ab1a5366d7e5f66999d4688881621f858a5e9c9fb7",
                    diffusion = DiffusionModel.Krea2Turbo
                ),
                NeuralModel(
                    downloadLink = DiffusionModel.QwenImage.downloadPath,
                    title = DiffusionModel.QwenImage.title,
                    description = R.string.model_qwen_image,
                    type = Type.DIFFUSION,
                    downloadSize = DiffusionModel.QwenImage.downloadSize,
                    recommendedRamGb = 12,
                    speed = Speed.VerySlow(210.664f),
                    checksum = "a1d0e602cd3d8ef12ffb090e2142d5ec34075f56a344e979b38a3c0970a40a61",
                    diffusion = DiffusionModel.QwenImage
                ),
                NeuralModel(
                    downloadLink = DiffusionModel.QwenImageTurbo.downloadPath,
                    title = DiffusionModel.QwenImageTurbo.title,
                    description = R.string.model_qwen_image_turbo,
                    type = Type.DIFFUSION,
                    downloadSize = DiffusionModel.QwenImageTurbo.downloadSize,
                    recommendedRamGb = 12,
                    speed = Speed.VerySlow(93.687f),
                    checksum = "e2e99e88717afbe2f50bc5d5367dff16915c91304a76c9a9f23b1b9e7bf509dd",
                    diffusion = DiffusionModel.QwenImageTurbo
                )
            ).sortedBy { it.type?.ordinal }
        }

        fun find(name: String?): NeuralModel? = entries.find { model ->
            model.name.equals(name, true)
        }

        internal fun forImport(filename: String?, checksum: String, size: Long): NeuralModel {
            require(size > 0) { "Empty model file" }
            entries.find { it.checksum == checksum }?.let {
                require(it.diffusion == null) { "Import ${it.name} as a ZIP archive" }
                return it
            }
            val name = filename.orEmpty().substringAfterLast('/').substringAfterLast('\\')
            val known = find(name)
            if (known != null) {
                require(known.checksum.isNullOrBlank() && known.downloadSize == size) {
                    "File does not match ${known.name}"
                }
                return known
            }
            val safeName = name.ifBlank { "imported_model_($checksum).tflite" }
            require(
                safeName.endsWith(
                    ".tflite",
                    ignoreCase = true
                )
            ) { "Unsupported file: $safeName" }
            return Imported(safeName, checksum)
        }

        fun Imported(
            name: String,
            checksum: String
        ): NeuralModel = NeuralModel(
            downloadLink = "imported",
            name = name,
            title = name.replace("_", " ").replace("-", " ").substringBefore('.'),
            description = null,
            type = null,
            speed = null,
            downloadSize = 0,
            recommendedRamGb = null,
            checksum = checksum
        )

        private fun res(path: String) = HF_LITERT_PATH.replace("*", path)
    }

}