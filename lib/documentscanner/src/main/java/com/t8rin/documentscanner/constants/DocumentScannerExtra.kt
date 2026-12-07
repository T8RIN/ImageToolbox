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

package com.t8rin.documentscanner.constants

/**
 * This class contains constants meant to be used as intent extras
 */
class DocumentScannerExtra {
    companion object {
        const val EXTRA_IMAGE_URIS = "imageUris"
        const val EXTRA_CROPPED_IMAGE_QUALITY = "croppedImageQuality"
        const val EXTRA_LET_USER_ADJUST_CROP = "letUserAdjustCrop"
        const val EXTRA_MAX_NUM_DOCUMENTS = "maxNumDocuments"
        const val EXTRA_CROPPER_HANDLE_COLOR = "cropperHandleColor"
        const val EXTRA_CROPPER_HANDLE_OUTLINE_COLOR = "cropperHandleOutlineColor"
        const val EXTRA_CROPPER_FRAME_COLOR = "cropperFrameColor"
        const val EXTRA_CROPPER_STROKE_WIDTH_DP = "cropperStrokeWidthDp"
        const val EXTRA_MAGNIFIER_DOT_COLOR = "magnifierDotColor"
        const val EXTRA_MAGNIFIER_DOT_SIZE_DP = "magnifierDotSizeDp"
        const val EXTRA_BUTTON_TINT_COLOR = "buttonTintColor"
        const val EXTRA_BUTTON_CONTAINER_COLOR = "buttonContainerColor"
        const val EXTRA_DONE_BUTTON_TINT_COLOR = "doneButtonTintColor"
        const val EXTRA_DONE_BUTTON_CONTAINER_COLOR = "doneButtonContainerColor"
    }
}
