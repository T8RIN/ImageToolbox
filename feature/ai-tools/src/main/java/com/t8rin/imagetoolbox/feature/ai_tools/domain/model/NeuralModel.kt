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
import com.t8rin.imagetoolbox.core.domain.model.ModelLicense
import com.t8rin.imagetoolbox.core.domain.model.ModelSource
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
    val checksum: String,
    val source: ModelSource? = null,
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

    val isScuNet = name.startsWith("scunet_")
    val maxChunkSize = 512.takeIf { isScuNet }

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
        internal const val OPTIMIZATION_STYLE_TRANSFER_MODEL_NAME =
            "vgg19_optimization_style_transfer_litert.zip"

        val entries: List<NeuralModel> by lazy {
            listOf(
                NeuralModel(
                    downloadLink = res("informative-drawings/contour.tflite"),
                    source = ModelSource(
                        path = "https://github.com/carolineec/informative-drawings",
                        license = ModelLicense.MIT
                    ),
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
                    source = ModelSource(
                        path = "https://github.com/carolineec/informative-drawings",
                        license = ModelLicense.MIT
                    ),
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
                    source = ModelSource(
                        path = "https://github.com/carolineec/informative-drawings",
                        license = ModelLicense.MIT
                    ),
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
                    source = ModelSource(
                        path = "https://github.com/microsoft/Bringing-Old-Photos-Back-to-Life",
                        license = ModelLicense.MIT
                    ),
                    title = "Old Photo Scratch Removal",
                    description = R.string.model_scratch_removal,
                    type = Type.ARTIFACTS,
                    downloadSize = 150560904,
                    recommendedRamGb = 6,
                    speed = Speed.VeryFast(0.898f),
                    checksum = "3e08c9eedeecb295b23489df6e2ec99abedae3bb80aaccb54ec886f91900ce15"
                ),
                NeuralModel(
                    downloadLink = res("restoration/nafnet_sidd_width32.tflite"),
                    source = ModelSource(
                        path = "https://github.com/megvii-research/NAFNet",
                        license = ModelLicense.MIT
                    ),
                    title = "NAFNet SIDD (Width 32)",
                    description = R.string.model_nafnet_sidd,
                    type = Type.DENOISE,
                    downloadSize = 117032932,
                    recommendedRamGb = 4,
                    speed = Speed.Fast(1.418f),
                    checksum = "114a8961069f30fd0ab3d7e5ddce1a12d24fdb8ee330586175e44c0a06097585"
                ),
                NeuralModel(
                    downloadLink = res("restoration/1xDeH264_realplksr.tflite"),
                    source = ModelSource(
                        path = "Phips/1xDeH264_realplksr",
                        license = ModelLicense.Attribution
                    ),
                    title = "DeH264 (RealPLKSR)",
                    description = R.string.model_deh264_realplksr,
                    type = Type.ARTIFACTS,
                    downloadSize = 29738356,
                    recommendedRamGb = 4,
                    speed = Speed.Normal(8.551f),
                    checksum = "62874080b13727069573164ab8692689ff24017d97fa13aa9034a7d1669a138f"
                ),
                NeuralModel(
                    downloadLink = res("gfpgan_v1.4.tflite"),
                    source = ModelSource(
                        path = "https://github.com/TencentARC/GFPGAN",
                        license = ModelLicense.Apache
                    ),
                    title = "GFPGAN v1.4",
                    description = R.string.model_gfpgan,
                    type = Type.ENHANCE,
                    downloadSize = 350805144,
                    channelsFirstOutput = true,
                    recommendedRamGb = 3,
                    speed = Speed.Normal(2.252f),
                    checksum = "460e707f69ca80593ac66d133c3bf04220c0ed23f9095a014446204654e5eab4"
                ),
                NeuralModel(
                    downloadLink = res("dynamic/dehazeformer_t.tflite"),
                    source = ModelSource(
                        path = "https://github.com/IDKiro/DehazeFormer",
                        license = ModelLicense.MIT
                    ),
                    title = "DehazeFormer-T",
                    description = R.string.model_dehazeformer,
                    type = Type.ENHANCE,
                    downloadSize = 3385356,
                    recommendedRamGb = 4,
                    speed = Speed.VeryFast(0.833f),
                    checksum = "9e1ca259ea76e5a06a95b20c8a8194ff882a02acef2547c75337bd78a18f68b7"
                ),
                NeuralModel(
                    downloadLink = res("dynamic/docshadow_sd7k.tflite"),
                    source = ModelSource(
                        path = "https://github.com/CXH-Research/DocShadow-SD7K",
                        license = ModelLicense.MIT
                    ),
                    title = "DocShadow SD7K",
                    description = R.string.model_docshadow,
                    type = Type.SCANS,
                    downloadSize = 118536132,
                    recommendedRamGb = 2,
                    speed = Speed.VeryFast(0.604f),
                    checksum = "50fb1a7137c8ad923f9a109b325db2ecc60a19f5459fed41c63096a4b5bc504a"
                ),
                NeuralModel(
                    downloadLink = res("detectors/ai_detector_mirage_siglip2_base_fp16.tflite"),
                    source = ModelSource(
                        path = "prithivMLmods/Mirage-Photo-Classifier",
                        license = ModelLicense.Apache
                    ),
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
                    source = ModelSource(
                        path = "prithivMLmods/Mirage-Photo-Classifier",
                        license = ModelLicense.Apache
                    ),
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
                    source = ModelSource(
                        path = "haywoodsloan/ai-image-detector-deploy",
                        license = ModelLicense.Apache
                    ),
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
                    source = ModelSource(
                        path = "mmanikanta/ConvNeXT_AI_image_detector",
                        license = ModelLicense.Apache
                    ),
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
                    source = ModelSource(
                        path = "mmanikanta/ResNet_AI_image_detector",
                        license = ModelLicense.Apache
                    ),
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
                    source = ModelSource(
                        path = "prithivMLmods/AI-vs-Deepfake-vs-Real",
                        license = ModelLicense.Apache
                    ),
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
                    source = ModelSource(
                        path = "aaronkantrowitz/ai-image-detection",
                        license = ModelLicense.Apache
                    ),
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
                    source = ModelSource(
                        path = "prithivMLmods/Deep-Fake-Detector-v2-Model",
                        license = ModelLicense.Apache
                    ),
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
                    source = ModelSource(
                        path = "jacoballessio/ai-image-detect-distilled",
                        license = ModelLicense.MIT
                    ),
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
                    source = ModelSource(
                        path = "OwensLab/commfor-model-384",
                        license = ModelLicense.MIT
                    ),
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
                    source = ModelSource(
                        path = "Smogy/SMOGY-Ai-images-detector",
                        license = ModelLicense.AttributionNonCommercial
                    ),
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
                    source = ModelSource(
                        path = "depth-anything/Depth-Anything-V2-Small",
                        license = ModelLicense.Apache
                    ),
                    title = "Depth Anything V2 Small (Q4)",
                    description = R.string.model_depth_anything_v2_small,
                    type = Type.DEPTH,
                    downloadSize = 27607688,
                    recommendedRamGb = 2,
                    speed = Speed.Normal(2.537f),
                    checksum = "882178c9bf6363bcdd4bef610f061b9f906f33f4bac775576ae430c909425f5a"
                ),
                NeuralModel(
                    downloadLink = res("depth/depth_anything_v2_vits_fp32.tflite"),
                    source = ModelSource(
                        path = "depth-anything/Depth-Anything-V2-Small",
                        license = ModelLicense.Apache
                    ),
                    title = "Depth Anything V2 Small (FP32)",
                    description = R.string.model_depth_anything_v2_small_fp32,
                    type = Type.DEPTH,
                    downloadSize = 99221308,
                    recommendedRamGb = 2,
                    speed = Speed.Normal(4.917f),
                    checksum = "223d9341ef0d7f34f933867450188219377ab4c617bb463a40ce905183fc8f2a"
                ),
                NeuralModel(
                    downloadLink = res("depth/depth_anything_v2_vitb_q4.tflite"),
                    source = ModelSource(
                        path = "depth-anything/Depth-Anything-V2-Base",
                        license = ModelLicense.AttributionNonCommercial
                    ),
                    title = "Depth Anything V2 Base (Q4)",
                    description = R.string.model_depth_anything_v2_base,
                    type = Type.DEPTH,
                    downloadSize = 108152884,
                    recommendedRamGb = 3,
                    speed = Speed.Slow(8.147f),
                    checksum = "6b7903a3b77f832bec60f352426bdc6b093b828eba819fd6032d44c3da10a110"
                ),
                NeuralModel(
                    downloadLink = res("depth/depth_anything_v2_vitb_fp32.tflite"),
                    source = ModelSource(
                        path = "depth-anything/Depth-Anything-V2-Base",
                        license = ModelLicense.AttributionNonCommercial
                    ),
                    title = "Depth Anything V2 Base (FP32)",
                    description = R.string.model_depth_anything_v2_base_fp32,
                    type = Type.DEPTH,
                    downloadSize = 389077564,
                    recommendedRamGb = 4,
                    speed = Speed.Slow(15.761f),
                    checksum = "d434046ac602ce789b38c4df0a2794d667dbc62a2aed3133e3513093767912e8"
                ),
                NeuralModel(
                    downloadLink = res("depth/depth_anything_v2_vitl_q4.tflite"),
                    source = ModelSource(
                        path = "depth-anything/Depth-Anything-V2-Large",
                        license = ModelLicense.AttributionNonCommercial
                    ),
                    title = "Depth Anything V2 Large (Q4)",
                    description = R.string.model_depth_anything_v2_large,
                    type = Type.DEPTH,
                    downloadSize = 336170968,
                    recommendedRamGb = 4,
                    speed = Speed.VerySlow(25.274f),
                    checksum = "466098e8aaeaf46fde71fbccde88cc751e56cf54c49ab3259d90c6f347e3bdcf"
                ),
                NeuralModel(
                    downloadLink = res("depth/depth_anything_v2_vitl_fp32.tflite"),
                    source = ModelSource(
                        path = "depth-anything/Depth-Anything-V2-Large",
                        license = ModelLicense.AttributionNonCommercial
                    ),
                    title = "Depth Anything V2 Large (FP32)",
                    description = R.string.model_depth_anything_v2_large_fp32,
                    type = Type.DEPTH,
                    downloadSize = 1337104836,
                    recommendedRamGb = 6,
                    speed = Speed.VerySlow(49.386f),
                    checksum = "428b6bbcf8bbb7da417c2e7510c76c8b36e17dd7ba40522c987df3a6601d2dcc"
                ),
                NeuralModel(
                    downloadLink = res("depth/depth_anything_v3_small_int8.tflite"),
                    source = ModelSource(
                        path = "depth-anything/DA3-SMALL",
                        license = ModelLicense.Apache
                    ),
                    title = "Depth Anything 3 Small (INT8)",
                    description = R.string.model_depth_anything_v3_small,
                    type = Type.DEPTH,
                    downloadSize = 27737080,
                    channelsFirstOutput = true,
                    recommendedRamGb = 3,
                    speed = Speed.Normal(4.183f),
                    checksum = "8ed474da5fc855c650136ee94927be557f29f6203caf989e662cf60bbac71ff0"
                ),
                NeuralModel(
                    downloadLink = res("depth/depth_anything_v3_small_fp32.tflite"),
                    source = ModelSource(
                        path = "depth-anything/DA3-SMALL",
                        license = ModelLicense.Apache
                    ),
                    title = "Depth Anything 3 Small (FP32)",
                    description = R.string.model_depth_anything_v3_small_fp32,
                    type = Type.DEPTH,
                    downloadSize = 100679880,
                    channelsFirstOutput = true,
                    recommendedRamGb = 3,
                    speed = Speed.Normal(5.947f),
                    checksum = "ba75382f62d3e70796740cbdf1574d8b82320bbf44958aef4c7b47f735f86c9b"
                ),
                NeuralModel(
                    downloadLink = res("depth/depth_anything_v3_base_int4.tflite"),
                    source = ModelSource(
                        path = "depth-anything/DA3-BASE",
                        license = ModelLicense.Apache
                    ),
                    title = "Depth Anything 3 Base (INT4)",
                    description = R.string.model_depth_anything_v3_base,
                    type = Type.DEPTH,
                    downloadSize = 99381392,
                    channelsFirstOutput = true,
                    recommendedRamGb = 3,
                    speed = Speed.Slow(12.443f),
                    checksum = "452e58ca5cf8c809592eb7266d182dd60c439e5d654426767f015cbdc5f0a954"
                ),
                NeuralModel(
                    downloadLink = res("depth/depth_anything_v3_base_fp32.tflite"),
                    source = ModelSource(
                        path = "depth-anything/DA3-BASE",
                        license = ModelLicense.Apache
                    ),
                    title = "Depth Anything 3 Base (FP32)",
                    description = R.string.model_depth_anything_v3_base_fp32,
                    type = Type.DEPTH,
                    downloadSize = 393975204,
                    channelsFirstOutput = true,
                    recommendedRamGb = 4,
                    speed = Speed.Slow(19.682f),
                    checksum = "b95c9896b9bc223f5e46eeb9c488ecbeca8011a474ed4cc05224365a8334a85f"
                ),
                NeuralModel(
                    downloadLink = res("depth/depth_anything_v3_large_int4.tflite"),
                    source = ModelSource(
                        path = "depth-anything/DA3-LARGE",
                        license = ModelLicense.AttributionNonCommercial
                    ),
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
                    source = ModelSource(
                        path = "depth-anything/DA3-LARGE",
                        license = ModelLicense.AttributionNonCommercial
                    ),
                    title = "Depth Anything 3 Large (FP32)",
                    description = R.string.model_depth_anything_v3_large_fp32,
                    type = Type.DEPTH,
                    downloadSize = 1349286140,
                    channelsFirstOutput = true,
                    recommendedRamGb = 6,
                    speed = Speed.VerySlow(58.241f),
                    checksum = "309ae268c20d1fc7c8fe0b3a4f6a71723687c7a4ec0865f0353b438d818e166a"
                ),
                NeuralModel(
                    downloadLink = res("depth/depth_anything_v3_mono_large_q4.tflite"),
                    source = ModelSource(
                        path = "depth-anything/DA3MONO-LARGE",
                        license = ModelLicense.Apache
                    ),
                    title = "Depth Anything 3 Mono Large (Q4)",
                    description = R.string.model_depth_anything_v3_mono_large,
                    type = Type.DEPTH,
                    downloadSize = 295435624,
                    fixedTileSize = 518,
                    recommendedRamGb = 4,
                    speed = Speed.VerySlow(31.684f),
                    checksum = "cae8489530bbb8dd8b4239b393d782915ab333072a924e2c2b3aee2178a6e30a"
                ),
                NeuralModel(
                    downloadLink = res("depth/depth_anything_v3_mono_large_fp32.tflite"),
                    source = ModelSource(
                        path = "depth-anything/DA3MONO-LARGE",
                        license = ModelLicense.Apache
                    ),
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
                    source = ModelSource(
                        path = "https://www.kaggle.com/models/google/arbitrary-image-stylization-v1",
                        license = ModelLicense.Apache
                    ),
                    title = "Arbitrary Style Transfer",
                    description = R.string.model_arbitrary_style_transfer,
                    type = Type.STYLE_TRANSFER,
                    downloadSize = 10824220,
                    recommendedRamGb = 4,
                    speed = Speed.Fast(0.953f),
                    checksum = "d8c17a43ef166bbb31bda2f7eea6b6e4e69fc2e48248760c59c72e794efc0a52"
                ),
                NeuralModel(
                    downloadLink = res("style/microast_style_transfer_litert.zip"),
                    source = ModelSource(
                        path = "https://github.com/EndyWon/MicroAST",
                        license = ModelLicense.MIT
                    ),
                    title = "MicroAST",
                    description = R.string.model_microast_style_transfer,
                    type = Type.STYLE_TRANSFER,
                    downloadSize = 1765123,
                    recommendedRamGb = 2,
                    speed = Speed.VeryFast(0.512f),
                    checksum = "6880e755ab58178d0be6c9025de7d4ce854cb593ebeee7919f9144a7e7ccd5c7"
                ),
                NeuralModel(
                    downloadLink = res("style/aesfa_style_transfer_litert.zip"),
                    source = ModelSource(
                        path = "https://github.com/Sooyyoungg/AesFA",
                        license = ModelLicense.MIT
                    ),
                    title = "AesFA",
                    description = R.string.model_aesfa_style_transfer,
                    type = Type.STYLE_TRANSFER,
                    downloadSize = 11987398,
                    recommendedRamGb = 3,
                    speed = Speed.Fast(1.514f),
                    checksum = "f7932b63a4aea687f16ad9776df836b85c60019a12e8f76f4bc3088df176fb94"
                ),
                NeuralModel(
                    downloadLink = res("style/$OPTIMIZATION_STYLE_TRANSFER_MODEL_NAME"),
                    source = ModelSource(
                        path = "timm/vgg19.tv_in1k",
                        license = ModelLicense.BSD3
                    ),
                    title = "VGG19 Optimization",
                    description = R.string.model_vgg19_optimization_style_transfer,
                    type = Type.STYLE_TRANSFER,
                    downloadSize = 96_027_485,
                    recommendedRamGb = 4,
                    speed = Speed.VerySlow(43.912f),
                    checksum = "51ff4f5d189103f3264437b9c7ac1f25a800f5f91d7ef5c272e006261b24a6db"
                ),
                NeuralModel(
                    downloadLink = res("enhance/fbcnn/fbcnn_color_fp16.tflite"),
                    source = ModelSource(
                        path = "https://github.com/jiaxi-jiang/FBCNN",
                        license = ModelLicense.Apache
                    ),
                    title = "FBCNN Color",
                    description = R.string.model_fbcnn_color_fp16,
                    type = Type.DE_JPEG,
                    downloadSize = 210120064,
                    recommendedRamGb = 4,
                    speed = Speed.Fast(2.003f),
                    checksum = "c9436b20cb0b12d4232fab45495f94a712011118be74e6993906931cb70682d0"
                ),
                NeuralModel(
                    downloadLink = res("enhance/fbcnn/fbcnn_grey_fp16.tflite"),
                    source = ModelSource(
                        path = "https://github.com/jiaxi-jiang/FBCNN",
                        license = ModelLicense.Apache
                    ),
                    title = "FBCNN Grayscale",
                    description = R.string.model_fbcnn_gray_fp16,
                    type = Type.DE_JPEG,
                    downloadSize = 210110828,
                    recommendedRamGb = 4,
                    speed = Speed.VeryFast(1.992f),
                    checksum = "fd42c64bbdc362942f90f5bcd2da64fd08906a712f3a2f1217ba3a856eaa3215"
                ),
                NeuralModel(
                    downloadLink = res("enhance/fbcnn/fbcnn_gray_double_fp16.tflite"),
                    source = ModelSource(
                        path = "https://github.com/jiaxi-jiang/FBCNN",
                        license = ModelLicense.Apache
                    ),
                    title = "FBCNN Grayscale Strong",
                    description = R.string.model_fbcnn_gray_double_fp16,
                    type = Type.DE_JPEG,
                    downloadSize = 210110836,
                    recommendedRamGb = 4,
                    speed = Speed.VeryFast(1.934f),
                    checksum = "5d3e2599ec853ac244da86e6a42131b9ed64a98c686184a0deec6b4191fe3306"
                ),
                NeuralModel(
                    downloadLink = res("enhance/scunet/scunet_color-GAN.tflite"),
                    source = ModelSource(
                        path = "https://github.com/cszn/SCUNet",
                        license = ModelLicense.Apache
                    ),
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
                    source = ModelSource(
                        path = "https://github.com/cszn/SCUNet",
                        license = ModelLicense.Apache
                    ),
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
                    source = ModelSource(
                        path = "https://github.com/cszn/SCUNet",
                        license = ModelLicense.Apache
                    ),
                    title = "SCUNet Grayscale 15",
                    description = R.string.model_scunet_gray_15_fp16,
                    type = Type.DENOISE,
                    downloadSize = 118579220,
                    fixedTileSize = 256,
                    channelsFirstOutput = true,
                    recommendedRamGb = 3,
                    speed = Speed.Fast(3.048f),
                    checksum = "75193a9aae8863c9548a8d7f2b27a715ddcaf2c55d362720a9ca5cf20cbfe805"
                ),
                NeuralModel(
                    downloadLink = res("enhance/scunet/scunet_gray_25_fp16.tflite"),
                    source = ModelSource(
                        path = "https://github.com/cszn/SCUNet",
                        license = ModelLicense.Apache
                    ),
                    title = "SCUNet Grayscale 25",
                    description = R.string.model_scunet_gray_25_fp16,
                    type = Type.DENOISE,
                    downloadSize = 73548032,
                    recommendedRamGb = 3,
                    speed = Speed.Fast(3.033f),
                    checksum = "35fb142ee4b43ad1816465c8ad88c534318738647bc36a305cdb996a314606f3"
                ),
                NeuralModel(
                    downloadLink = res("enhance/scunet/scunet_gray_50_fp16.tflite"),
                    source = ModelSource(
                        path = "https://github.com/cszn/SCUNet",
                        license = ModelLicense.Apache
                    ),
                    title = "SCUNet Grayscale 50",
                    description = R.string.model_scunet_gray_50_fp16,
                    type = Type.DENOISE,
                    downloadSize = 73548032,
                    recommendedRamGb = 3,
                    speed = Speed.Fast(3.058f),
                    checksum = "026d124ffaf427f3cdafb530af5b3d19ee72c967960fb12306d8c7f9c8265c86"
                ),
                NeuralModel(
                    downloadLink = res("enhance/scunet/scunet_color_15_fp16.tflite"),
                    source = ModelSource(
                        path = "https://github.com/cszn/SCUNet",
                        license = ModelLicense.Apache
                    ),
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
                    source = ModelSource(
                        path = "https://github.com/cszn/SCUNet",
                        license = ModelLicense.Apache
                    ),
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
                    source = ModelSource(
                        path = "https://github.com/cszn/SCUNet",
                        license = ModelLicense.Apache
                    ),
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
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-AnimeUndeint-Compact",
                        license = ModelLicense.WTFPL
                    ),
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
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-BroadcastToStudio-Compact",
                        license = ModelLicense.AttributionNonCommercialShareAlike
                    ),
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
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-RGB-max-Denoise",
                        license = ModelLicense.AttributionNonCommercialShareAlike
                    ),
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
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-BW-Denoise",
                        license = ModelLicense.AttributionNonCommercialShareAlike
                    ),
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
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-span-anime-pretrain",
                        license = ModelLicense.CC0
                    ),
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
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-Book-Compact",
                        license = ModelLicense.AttributionShareAlike
                    ),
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
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-OverExposureCorrection-compact",
                        license = ModelLicense.Attribution
                    ),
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
                    source = ModelSource(
                        path = "https://github.com/Li-Chongyi/Zero-DCE_extension/issues/30",
                        license = ModelLicense.ZeroDce
                    ),
                    title = "Zero-DCE++",
                    description = R.string.model_zero_dcepp,
                    type = Type.ENHANCE,
                    downloadSize = 59752,
                    recommendedRamGb = 2,
                    speed = Speed.VeryFast(0.002f),
                    checksum = "23d5acd2b21d1a081309c2f763f38c46cee7d50abd88475258530b1674a0d3d3"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x-Anti-Aliasing-fp16.tflite"),
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-Anti-Aliasing",
                        license = ModelLicense.AttributionNonCommercial
                    ),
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
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-BS-Colorizer",
                        license = ModelLicense.GPL
                    ),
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
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-DeSharpen",
                        license = ModelLicense.AttributionNonCommercialShareAlike
                    ),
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
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-DeEdge",
                        license = ModelLicense.WTFPL
                    ),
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
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-GainRESV4",
                        license = ModelLicense.AttributionNonCommercialShareAlike
                    ),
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
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-DeBink-v4",
                        license = ModelLicense.AttributionNonCommercialShareAlike
                    ),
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
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-DeBink-v5",
                        license = ModelLicense.AttributionNonCommercialShareAlike
                    ),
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
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-DeBink-v6",
                        license = ModelLicense.AttributionNonCommercialShareAlike
                    ),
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
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-NMKD-Jaywreck3-Lite",
                        license = ModelLicense.WTFPL
                    ),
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
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-SpongeColor-Lite",
                        license = ModelLicense.AttributionNonCommercialShareAlike
                    ),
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
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-cinepak",
                        license = ModelLicense.AttributionNonCommercialShareAlike
                    ),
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
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-BCGone-DetailedV2-40-60",
                        license = ModelLicense.WTFPL
                    ),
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
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-BCGone-Smooth",
                        license = ModelLicense.WTFPL
                    ),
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
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-Bandage-Smooth",
                        license = ModelLicense.WTFPL
                    ),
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
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-Bendel-Halftone",
                        license = ModelLicense.Attribution
                    ),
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
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-DitherDeleterV3-Smooth",
                        license = ModelLicense.WTFPL
                    ),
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
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-JPEGDestroyer",
                        license = ModelLicense.GPL
                    ),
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
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-NMKD-h264Texturize",
                        license = ModelLicense.WTFPL
                    ),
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
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-VHS-Sharpen",
                        license = ModelLicense.AttributionNonCommercialShareAlike
                    ),
                    title = "VHS Sharpen",
                    description = R.string.model_vhs_sharpen,
                    type = Type.ENHANCE,
                    downloadSize = 33508288,
                    recommendedRamGb = 6,
                    speed = Speed.Slow(15.192f),
                    checksum = "d4a0d83cc5d741926ac74311da84dcd34cb706e960941840329ddf3c50379394"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_artifacts_dithering_alsa-fp16.tflite"),
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-artifacts-dithering-alsa",
                        license = ModelLicense.AttributionNonCommercialShareAlike
                    ),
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
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-NoiseToner-Poisson-Detailed",
                        license = ModelLicense.WTFPL
                    ),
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
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-Debandurh-FS-Ultra-lite",
                        license = ModelLicense.AttributionNonCommercialShareAlike
                    ),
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
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-JPG-00-20",
                        license = ModelLicense.AttributionNonCommercial
                    ),
                    title = "JPEG 0-20",
                    description = R.string.model_jpeg_0_20,
                    type = Type.DE_JPEG,
                    downloadSize = 33513580,
                    recommendedRamGb = 4,
                    speed = Speed.VerySlow(15.994f),
                    checksum = "9fe73c83320ccbd80a41978defc3f376553b9cb6e6c358dc0adfde44d62dd015"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_JPEG_20-40.tflite"),
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-JPG-20-40",
                        license = ModelLicense.AttributionNonCommercial
                    ),
                    title = "JPEG 20-40",
                    description = R.string.model_jpeg_20_40,
                    type = Type.DE_JPEG,
                    downloadSize = 33513580,
                    recommendedRamGb = 4,
                    speed = Speed.VerySlow(15.754f),
                    checksum = "f0cbf8280caf985e03ca06708a67420518cd70fe67e4b5414733980c2c620270"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_JPEG_40-60.tflite"),
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-JPG-40-60",
                        license = ModelLicense.AttributionNonCommercial
                    ),
                    title = "JPEG 40-60",
                    description = R.string.model_jpeg_40_60,
                    type = Type.DE_JPEG,
                    downloadSize = 33513580,
                    recommendedRamGb = 4,
                    speed = Speed.VerySlow(15.959f),
                    checksum = "6df21c8cea127dbb1be376b94e2b66b62e0a3cebc2d18f8ccddb9d7feec1bcfd"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_JPEG_60-80.tflite"),
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-JPG-60-80",
                        license = ModelLicense.AttributionNonCommercial
                    ),
                    title = "JPEG 60-80",
                    description = R.string.model_jpeg_60_80,
                    type = Type.DE_JPEG,
                    downloadSize = 33513580,
                    recommendedRamGb = 4,
                    speed = Speed.Normal(14.307f),
                    checksum = "2b4881f80326ddf58b90769d83bbe039713f38f58dac168482d4fd2d0d5e4400"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_JPEG_80-100.tflite"),
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-JPG-80-100",
                        license = ModelLicense.AttributionNonCommercial
                    ),
                    title = "JPEG 80-100",
                    description = R.string.model_jpeg_80_100,
                    type = Type.DE_JPEG,
                    downloadSize = 33513580,
                    recommendedRamGb = 4,
                    speed = Speed.Slow(15.018f),
                    checksum = "7308d2dcbc6c7f1dd52760c9c75a738558e856f2f55e59f120f5e55c2fe0dce5"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_DeBLR.tflite"),
                    title = "DeBLR",
                    description = R.string.model_deblr,
                    type = Type.ENHANCE,
                    downloadSize = 33513576,
                    recommendedRamGb = 6,
                    speed = Speed.VerySlow(16.079f),
                    checksum = "e2e4a89448b26985666c81aa0022aeda36792b2f27aeec25c43bbb9f9d3c76bc"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_artifacts_jpg_00_20_alsa-fp16.tflite"),
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-JPG-00-20-alsa",
                        license = ModelLicense.AttributionNonCommercialShareAlike
                    ),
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
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-JPG-20-40-alsa",
                        license = ModelLicense.AttributionNonCommercialShareAlike
                    ),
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
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-JPG-40-60-alsa",
                        license = ModelLicense.AttributionNonCommercialShareAlike
                    ),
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
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-JPG-60-80-alsa",
                        license = ModelLicense.AttributionNonCommercialShareAlike
                    ),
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
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-JPG-80-100-alsa",
                        license = ModelLicense.AttributionNonCommercialShareAlike
                    ),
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
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-ITF-SkinDiffDetail-Lite-v1",
                        license = ModelLicense.AttributionNonCommercialShareAlike
                    ),
                    title = "ITF Skin DiffDetail Lite",
                    description = R.string.model_itf_skin_diffdetail_lite,
                    type = Type.ENHANCE,
                    downloadSize = 10142448,
                    recommendedRamGb = 4,
                    speed = Speed.Fast(5.138f),
                    checksum = "7960e1df4a0f0175a92ff5a9c4741d5d67f1f60b68aa23556d5648e367483164"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_SBDV-DeJPEG-Lite_130000_G.tflite"),
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-SBDV-DeJPEG-Lite",
                        license = ModelLicense.AttributionNonCommercialShareAlike
                    ),
                    title = "SBDV DeJPEG",
                    description = R.string.model_sbdv_dejpeg,
                    type = Type.DE_JPEG,
                    downloadSize = 10142448,
                    recommendedRamGb = 4,
                    speed = Speed.Fast(5.158f),
                    checksum = "ebf9772b2709ae1862c11a6a27e5d7a2097dc5ebe9cca5c30f0bd71f59b4f75b"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_ISO_denoise_v1.tflite"),
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-ISO-denoise-v1",
                        license = ModelLicense.WTFPL
                    ),
                    title = "ISO Denoise v1",
                    description = R.string.model_iso_denoise_v1,
                    type = Type.DENOISE,
                    downloadSize = 33513584,
                    recommendedRamGb = 4,
                    speed = Speed.VerySlow(15.463f),
                    checksum = "fd2e5924e67285df8d5ac9c7950431509b78cbea028eb19d82f4b9c601feefc7"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/1x_DeJumbo.tflite"),
                    title = "DeJumbo",
                    description = R.string.model_dejumbo,
                    type = Type.ARTIFACTS,
                    downloadSize = 33513576,
                    recommendedRamGb = 4,
                    speed = Speed.VerySlow(15.717f),
                    checksum = "f181fae70c6fd5fd521c5acbfb80750cfe40942143e72931804eddb4f199a50a"
                ),
                NeuralModel(
                    downloadLink = res("enhance/other-models/ddcolor_paper_tiny.tflite"),
                    source = ModelSource(
                        path = "piddnad/ddcolor_paper_tiny",
                        license = ModelLicense.Apache
                    ),
                    title = "DDColor Tiny",
                    description = R.string.model_ddcolor_tiny,
                    type = Type.COLORIZE,
                    downloadSize = 226209492,
                    channelsFirstOutput = true,
                    recommendedRamGb = 3,
                    speed = Speed.VeryFast(0.159f),
                    checksum = "d8cb5376c8c9b44bde785be0292d461b768bd6b8a75c19d68af31d2ccb89b62b"
                ),
                NeuralModel(
                    downloadLink = res("enhance/upscale/RealESRGAN-x4v3.tflite"),
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/4x-realesr-general-x4v3",
                        license = ModelLicense.BSD3
                    ),
                    title = "RealESRGAN x4v3",
                    description = R.string.model_realesrgan_x4v3,
                    type = Type.UPSCALE,
                    downloadSize = 4868464,
                    recommendedRamGb = 3,
                    speed = Speed.VeryFast(1.215f),
                    checksum = "1898dea922b00f6303f2986b2cc445a78224f8fb7acc34cac9c12c32b465b99a"
                ),
                NeuralModel(
                    downloadLink = res("enhance/upscale/RealESRGAN_x2plus.tflite"),
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/2x-realesrgan-x2plus",
                        license = ModelLicense.BSD3
                    ),
                    title = "RealESRGAN x2 Plus",
                    description = R.string.model_realesrgan_x2plus,
                    type = Type.UPSCALE,
                    downloadSize = 33675328,
                    recommendedRamGb = 6,
                    speed = Speed.Fast(4.437f),
                    checksum = "ad055329e46a80c1c94ecac3fd75ac70bc3b591994e58651b8841edb721df2f0"
                ),
                NeuralModel(
                    downloadLink = res("enhance/upscale/RealESRGAN_x4plus.tflite"),
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/4x-realesrgan-x4plus",
                        license = ModelLicense.BSD3
                    ),
                    title = "RealESRGAN x4 Plus",
                    description = R.string.model_realesrgan_x4plus,
                    type = Type.UPSCALE,
                    downloadSize = 33663416,
                    recommendedRamGb = 8,
                    speed = Speed.VerySlow(18.018f),
                    checksum = "31e02460d0d95b7031065120c04cd9c9f29a7456807310fb45dc726ad5c00910"
                ),
                NeuralModel(
                    downloadLink = res("enhance/upscale/RealESRGAN_x4plus_anime_6B.tflite"),
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/4x-realesrgan-x4plus-anime-6b",
                        license = ModelLicense.BSD3
                    ),
                    title = "RealESRGAN x4 Plus Anime 6B",
                    description = R.string.model_realesrgan_x4plus_anime,
                    type = Type.UPSCALE,
                    downloadSize = 9008724,
                    recommendedRamGb = 8,
                    speed = Speed.Fast(5.793f),
                    checksum = "4d31845114ff17a1248082424e25eb648efd57cb7bd9e5727700d2f3f698eab2"
                ),
                NeuralModel(
                    downloadLink = res("enhance/upscale/RealESRNet_x4plus.tflite"),
                    source = ModelSource(
                        path = "https://github.com/xinntao/Real-ESRGAN/releases/tag/v0.1.1",
                        license = ModelLicense.BSD3
                    ),
                    title = "RealESRNet x4 Plus",
                    description = R.string.model_realesrnet_x4plus,
                    type = Type.UPSCALE,
                    downloadSize = 33663416,
                    recommendedRamGb = 8,
                    speed = Speed.VerySlow(17.11f),
                    checksum = "923412fab5ac5639b39b8872229123f0326faa728faa9d2129195f9d22468b1f"
                ),
                NeuralModel(
                    downloadLink = res("enhance/upscale/RealESRGAN_x4plus_anime_4B32F.tflite"),
                    title = "RealESRGAN x4 Plus Anime 4B",
                    description = R.string.model_realesrgan_x4plus_anime_4b32f,
                    type = Type.UPSCALE,
                    downloadSize = 5163700,
                    recommendedRamGb = 6,
                    speed = Speed.VeryFast(1.534f),
                    checksum = "c1f8cd9becaa85ed3df21a164407ce9b514c1debafe1224803360e87b42589a0"
                ),
                NeuralModel(
                    downloadLink = res("enhance/upscale/x4-UltraSharpV2_fp32_op17.tflite"),
                    source = ModelSource(
                        path = "Kim2091/UltraSharpV2",
                        license = ModelLicense.AttributionNonCommercialShareAlike
                    ),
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
                    source = ModelSource(
                        path = "Kim2091/UltraSharpV2",
                        license = ModelLicense.AttributionNonCommercialShareAlike
                    ),
                    title = "UltraSharp x4 V2 Lite",
                    description = R.string.model_ultrasharp_v2_lite_x4,
                    type = Type.UPSCALE,
                    downloadSize = 29686784,
                    recommendedRamGb = 4,
                    speed = Speed.Normal(7.718f),
                    checksum = "3fbec3b521ed5fca74aa18ad0a42244e6c65155e5f7557b0058c8f9e364a0112"
                ),
                NeuralModel(
                    downloadLink = res("bgremove/RMBG_1.4.tflite"),
                    source = ModelSource(
                        path = "briaai/RMBG-1.4",
                        license = ModelLicense.Bria
                    ),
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
                    source = ModelSource(
                        path = "OS-Software/InSPyReNet-SwinB-Plus-Ultra-ONNX",
                        license = ModelLicense.MIT
                    ),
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
                    source = ModelSource(
                        path = "https://github.com/xuebinqin/U-2-Net",
                        license = ModelLicense.Apache
                    ),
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
                    source = ModelSource(
                        path = "https://github.com/xuebinqin/U-2-Net",
                        license = ModelLicense.Apache
                    ),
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
                    source = ModelSource(
                        path = "piddnad/ddcolor_modelscope",
                        license = ModelLicense.Apache
                    ),
                    title = "DDColor",
                    description = R.string.model_ddcolor,
                    type = Type.COLORIZE,
                    downloadSize = 918132820,
                    channelsFirstOutput = true,
                    recommendedRamGb = 6,
                    speed = Speed.VeryFast(0.362f),
                    checksum = "b06bd6c63f44cbe7ce654cb53eb2ec65916d9a1f491171625ebdbdcbd32d82eb"
                ),
                NeuralModel(
                    downloadLink = res("ddcolor_artistic.tflite"),
                    source = ModelSource(
                        path = "piddnad/ddcolor_artistic",
                        license = ModelLicense.Apache
                    ),
                    title = "DDColor Artistic",
                    description = R.string.model_ddcolor_artistic,
                    type = Type.COLORIZE,
                    downloadSize = 918132820,
                    channelsFirstOutput = true,
                    recommendedRamGb = 6,
                    speed = Speed.VeryFast(0.334f),
                    checksum = "0b3226be1901a2bbb510cc2c06e2478fc04346ecb5175491c3b69f7bfb2193d0"
                ),
                NeuralModel(
                    downloadLink = res("birefnet_swin_tiny_v2.tflite"),
                    source = ModelSource(
                        path = "ZhengPeng7/BiRefNet_lite",
                        license = ModelLicense.MIT
                    ),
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
                    source = ModelSource(
                        path = "https://github.com/ZHKKKe/MODNet",
                        license = ModelLicense.Apache
                    ),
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
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-Fatality-DeBlur",
                        license = ModelLicense.AttributionNonCommercialShareAlike
                    ),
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
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/1x-UnResize-V3",
                        license = ModelLicense.AttributionNonCommercialShareAlike
                    ),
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
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/2x-LiveActionV1-SPAN",
                        license = ModelLicense.AttributionNonCommercialShareAlike
                    ),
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
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/2x-VHS2HD",
                        license = ModelLicense.AttributionShareAlike
                    ),
                    title = "VHS to HD x2",
                    description = R.string.model_vhs2hd_realplksr,
                    type = Type.UPSCALE,
                    downloadSize = 29759876,
                    recommendedRamGb = 4,
                    speed = Speed.Fast(5.591f),
                    checksum = "b4ea88e70f7a40f57a0ff7510e26255738c8a3e9e33c69a27ede89d633d8fcc1"
                ),
                NeuralModel(
                    downloadLink = res("upscalers/2x_Text2HD_v.1-RealPLKSR.tflite"),
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/2x-Text2HD-v-1",
                        license = ModelLicense.AttributionShareAlike
                    ),
                    title = "Text2HD x2",
                    description = R.string.model_text2hd_v1,
                    type = Type.UPSCALE,
                    downloadSize = 29759884,
                    recommendedRamGb = 4,
                    speed = Speed.Fast(5.550f),
                    checksum = "985f6e3e7644a34cbbe8fa7bb323a0e3b0ed8c381c3e67b2ff4d5112d1e6c019"
                ),
                NeuralModel(
                    downloadLink = res("upscalers/4x-FrankendataPretrainer_SRFormer400K.tflite"),
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/4x-FrankendataPretainer-SRFormer",
                        license = ModelLicense.AttributionShareAlike
                    ),
                    title = "SRFormer x4",
                    description = R.string.model_frankendata_pretrainer,
                    type = Type.UPSCALE,
                    downloadSize = 126015772,
                    fixedTileSize = 128,
                    recommendedRamGb = 8,
                    speed = Speed.Slow(15.130f),
                    checksum = "87b2153df01acea6f7d9d26884691ef8dd6fc4a7d349089995badca2ba6fb892"
                ),
                NeuralModel(
                    downloadLink = res("upscalers/4xRealWebPhoto_v2_rgt_s.tflite"),
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/4x-RealWebPhoto-v2-rgt-s",
                        license = ModelLicense.Attribution
                    ),
                    title = "RealWebPhoto v2 RGT-S x4",
                    description = R.string.model_realwebphoto_v2,
                    type = Type.UPSCALE,
                    downloadSize = 103836004,
                    fixedTileSize = 128,
                    recommendedRamGb = 8,
                    speed = Speed.VerySlow(39.655f),
                    checksum = "48c48214a0ed1c7de1674ef1d24ae59aeb948f006cf3b098e101afa0c5ebbd81"
                ),
                NeuralModel(
                    downloadLink = res("upscalers/4xRealWebPhoto_v4_dat2.tflite"),
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/4x-RealWebPhoto-v4-dat2",
                        license = ModelLicense.Attribution
                    ),
                    title = "RealWebPhoto v4 DAT2 x4",
                    description = R.string.model_realwebphoto_v4,
                    type = Type.UPSCALE,
                    downloadSize = 76276680,
                    fixedTileSize = 128,
                    recommendedRamGb = 8,
                    speed = Speed.VerySlow(25.959f),
                    checksum = "db78aacbc90496601f00e4527221fd78069c81a0a0033ddd13d236ecbbd66019"
                ),
                NeuralModel(
                    downloadLink = res("upscalers/DAT_2_x2.tflite"),
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/2x-DAT-2",
                        license = ModelLicense.Apache
                    ),
                    title = "DAT2 x2",
                    description = R.string.model_dat_2x,
                    type = Type.UPSCALE,
                    downloadSize = 118944544,
                    fixedTileSize = 128,
                    recommendedRamGb = 8,
                    speed = Speed.VerySlow(25.567f),
                    checksum = "cc9b040d66d3e2200e91ff6b627b52599add50c15b7ab0587f39a6a7b07f35a3"
                ),
                NeuralModel(
                    downloadLink = res("upscalers/DAT_2_x3.tflite"),
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/3x-DAT-2",
                        license = ModelLicense.Apache
                    ),
                    title = "DAT2 x3",
                    description = R.string.model_dat_3x,
                    type = Type.UPSCALE,
                    downloadSize = 76429376,
                    fixedTileSize = 128,
                    recommendedRamGb = 8,
                    speed = Speed.VerySlow(25.736f),
                    checksum = "3767a202bbf115ed973d62b37e3c03d270aa668c4b6d5bf7ac62bb54cb27bbc2"
                ),
                NeuralModel(
                    downloadLink = res("upscalers/DAT_2_x4.tflite"),
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/4x-DAT-2",
                        license = ModelLicense.Apache
                    ),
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
                    source = ModelSource(
                        path = "opencv/deblurring_nafnet",
                        license = ModelLicense.MIT
                    ),
                    title = "NAFNET deblurring",
                    description = R.string.model_nafnet_deblurring,
                    type = Type.DENOISE,
                    downloadSize = 272243636,
                    channelsFirstOutput = true,
                    recommendedRamGb = 4,
                    speed = Speed.VeryFast(1.371f),
                    checksum = "d762339b0bd85d9f47951b1e2293b3dd0d7ed7452ebf29f6549c047846f50add"
                ),
                NeuralModel(
                    downloadLink = res("restormer_deraining.tflite"),
                    source = ModelSource(
                        path = "https://github.com/swz30/Restormer",
                        license = ModelLicense.MIT
                    ),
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
                    source = ModelSource(
                        path = "https://github.com/tanguymagne/UVDoc",
                        license = ModelLicense.MIT
                    ),
                    title = "UVDOC Grid",
                    description = R.string.model_uvdoc_grid,
                    type = Type.SCANS,
                    downloadSize = 31589620,
                    recommendedRamGb = 2,
                    speed = Speed.VeryFast(0.912f),
                    checksum = "d1204430ca257dc38e72e47ab336aa3492e718b101130e94450550cbe3071b4a"
                ),
                NeuralModel(
                    downloadLink = res("upscalers/swin2SR-x4-bsrgan-psnr.tflite"),
                    source = ModelSource(
                        path = "caidas/swin2SR-realworld-sr-x4-64-bsrgan-psnr",
                        license = ModelLicense.Apache
                    ),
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
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/4x-realSR-BSRGAN-DFO-s64w8-SwinIR-M-x4-GAN",
                        license = ModelLicense.Apache
                    ),
                    title = "SwinIR-M BSRGAN GAN x4",
                    description = R.string.model_bsrgan_swinir_m_x4_gan,
                    type = Type.UPSCALE,
                    downloadSize = 50712340,
                    fixedTileSize = 128,
                    recommendedRamGb = 8,
                    speed = Speed.Normal(13.116f),
                    checksum = "d2bb0bd39bde32e104e00696be3f502128de1dc0ca44cb1aaaf289f5d04e7668"
                ),
                NeuralModel(
                    downloadLink = res("upscalers/RealESR-AnimeVideo-x4v3.tflite"),
                    source = ModelSource(
                        path = "https://openmodeldb.info/models/4x-realesr-animevideo-v3",
                        license = ModelLicense.BSD3
                    ),
                    title = "RealESR AnimeVideo x4v3",
                    description = R.string.model_realesr_animevideo_v3x4,
                    type = Type.UPSCALE,
                    downloadSize = 2494808,
                    recommendedRamGb = 3,
                    speed = Speed.VeryFast(0.437f),
                    checksum = "566506f233c465a9aacf3af5096b4d46a6d5f71cbcd6881401bd90ba1f377b3d"
                ),
                NeuralModel(
                    downloadLink = res("yolo11x-seg.tflite"),
                    source = ModelSource(
                        path = "Ultralytics/YOLO11",
                        license = ModelLicense.AGPL
                    ),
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
                    source = ModelSource(
                        path = "Uminosachi/realisticVisionV51_v51VAE-inpainting",
                        license = ModelLicense.OpenRail
                    ),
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
                    source = ModelSource(
                        path = "emilianJR/epiCRealism",
                        license = ModelLicense.OpenRail
                    ),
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
                    source = ModelSource(
                        path = "Lykon/dreamshaper-8",
                        license = ModelLicense.OpenRail
                    ),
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
                    source = ModelSource(
                        path = "stablediffusionapi/anything-v5",
                        license = ModelLicense.OpenRail
                    ),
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
                    source = ModelSource(
                        path = "https://civitai.com/models/81458",
                        license = ModelLicense.OpenRail
                    ),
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
                    source = ModelSource(
                        path = "naonovn/chilloutmix_NiPrunedFp32Fix",
                        license = ModelLicense.ChilloutMix
                    ),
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
                    source = ModelSource(
                        path = "chenxluo/QteaMix",
                        license = ModelLicense.QteaMix
                    ),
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
                    source = ModelSource(
                        path = "eienmojiki/CuteYukiMix-kemiaomiao",
                        license = ModelLicense.OpenRail
                    ),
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
                    source = ModelSource(
                        path = "JunhaoZhuang/PowerPaint-v1",
                        license = ModelLicense.OpenRail
                    ),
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
                    source = ModelSource(
                        path = "ByteDance/SDXL-Lightning",
                        license = ModelLicense.OpenRailPlus
                    ),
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
                    source = ModelSource(
                        path = "diffusers/stable-diffusion-xl-1.0-inpainting-0.1",
                        license = ModelLicense.OpenRailPlus
                    ),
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
                    source = ModelSource(
                        path = "black-forest-labs/FLUX.2-klein-4B",
                        license = ModelLicense.Apache
                    ),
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
                    source = ModelSource(
                        path = "black-forest-labs/FLUX.2-klein-9B",
                        license = ModelLicense.FluxNonCommercial
                    ),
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
                    source = ModelSource(
                        path = "black-forest-labs/flux-3-image-klein",
                        license = ModelLicense.FluxKommunity
                    ),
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
                    source = ModelSource(
                        path = "Tongyi-MAI/Z-Image-Turbo",
                        license = ModelLicense.Apache
                    ),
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
                    source = ModelSource(
                        path = "krea/Krea-2-Turbo",
                        license = ModelLicense.Krea
                    ),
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
                    source = ModelSource(
                        path = "Qwen/Qwen-Image-2.1",
                        license = ModelLicense.Qwen
                    ),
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
                    source = ModelSource(
                        path = "Qwen/Qwen-Image-2.1-Turbo",
                        license = ModelLicense.Qwen
                    ),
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
                .ifBlank { "imported_model_($checksum).tflite" }
            require(find(name) == null) { "File does not match $name" }
            require(name.endsWith(".tflite", ignoreCase = true)) { "Unsupported file: $name" }
            return Imported(name, checksum)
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