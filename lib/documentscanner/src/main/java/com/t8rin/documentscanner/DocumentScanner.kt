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

package com.t8rin.documentscanner

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.t8rin.documentscanner.constants.DefaultSetting
import com.t8rin.documentscanner.constants.DocumentScannerExtra
import com.t8rin.documentscanner.constants.ResponseType
import com.t8rin.documentscanner.extensions.toBase64
import com.t8rin.documentscanner.utils.ImageUtil
import java.io.File

/**
 * This class is used to start a document scan. It accepts parameters used to customize
 * the document scan, and callback parameters.
 *
 * @param activity the current activity
 * @param successHandler event handler that gets called on document scan success
 * @param errorHandler event handler that gets called on document scan error
 * @param cancelHandler event handler that gets called when a user cancels the document scan
 * @param responseType the cropped image gets returned in this format
 * @param letUserAdjustCrop whether or not the user can change the auto detected document corners
 * @param maxNumDocuments the maximum number of documents a user can scan at once
 * @param croppedImageQuality the 0 - 100 quality of the cropped image
 * @param cropperHandleColor color of cropper corner handles
 * @param cropperHandleOutlineColor color of cropper corner outer outline
 * @param cropperFrameColor color of cropper frame lines
 * @param cropperStrokeWidthDp width of cropper lines in dp
 * @param buttonTintColor color of scanner button icons
 * @param buttonContainerColor color of scanner button containers
 * @param doneButtonTintColor color of finish button icon
 * @param doneButtonContainerColor color of finish button inner circle
 * @param magnifierDotColor color of the center dot, or null to hide it
 * @param magnifierDotSizeDp diameter of the center dot in dp
 * @constructor creates document scanner
 */
class DocumentScanner(
    private val activity: ComponentActivity,
    private val successHandler: ((documentScanResults: ArrayList<String>) -> Unit)? = null,
    private val errorHandler: ((errorMessage: String) -> Unit)? = null,
    private val cancelHandler: (() -> Unit)? = null,
    private var responseType: String? = null,
    private var letUserAdjustCrop: Boolean? = null,
    private var maxNumDocuments: Int? = null,
    private var croppedImageQuality: Int? = null,
    private val cropperHandleColor: Int? = null,
    private val cropperHandleOutlineColor: Int? = null,
    private val cropperFrameColor: Int? = null,
    private val cropperStrokeWidthDp: Float? = null,
    private val buttonTintColor: Int? = null,
    private val buttonContainerColor: Int? = null,
    private val doneButtonTintColor: Int? = null,
    private val doneButtonContainerColor: Int? = null,
    private val magnifierDotColor: Int? = null,
    private val magnifierDotSizeDp: Float = 4f
) {
    init {
        responseType = responseType ?: DefaultSetting.RESPONSE_TYPE
        croppedImageQuality = croppedImageQuality ?: DefaultSetting.CROPPED_IMAGE_QUALITY
    }

    /**
     * create intent to launch document scanner and set custom options
     */
    fun createDocumentScanIntent(imageUris: List<Uri> = emptyList()): Intent {
        val documentScanIntent = Intent(activity, DocumentScannerActivity::class.java)
        if (imageUris.isNotEmpty()) {
            documentScanIntent.putParcelableArrayListExtra(
                DocumentScannerExtra.EXTRA_IMAGE_URIS,
                ArrayList(imageUris)
            )
        }
        documentScanIntent.putExtra(
            DocumentScannerExtra.EXTRA_CROPPED_IMAGE_QUALITY,
            croppedImageQuality
        )
        documentScanIntent.putExtra(
            DocumentScannerExtra.EXTRA_LET_USER_ADJUST_CROP,
            letUserAdjustCrop
        )
        documentScanIntent.putExtra(
            DocumentScannerExtra.EXTRA_MAX_NUM_DOCUMENTS,
            maxNumDocuments
        )
        cropperHandleColor?.let {
            documentScanIntent.putExtra(DocumentScannerExtra.EXTRA_CROPPER_HANDLE_COLOR, it)
        }
        cropperHandleOutlineColor?.let {
            documentScanIntent.putExtra(
                DocumentScannerExtra.EXTRA_CROPPER_HANDLE_OUTLINE_COLOR,
                it
            )
        }
        cropperFrameColor?.let {
            documentScanIntent.putExtra(DocumentScannerExtra.EXTRA_CROPPER_FRAME_COLOR, it)
        }
        cropperStrokeWidthDp?.let {
            documentScanIntent.putExtra(DocumentScannerExtra.EXTRA_CROPPER_STROKE_WIDTH_DP, it)
        }
        magnifierDotColor?.let {
            documentScanIntent.putExtra(DocumentScannerExtra.EXTRA_MAGNIFIER_DOT_COLOR, it)
            documentScanIntent.putExtra(
                DocumentScannerExtra.EXTRA_MAGNIFIER_DOT_SIZE_DP,
                magnifierDotSizeDp
            )
        }
        buttonTintColor?.let {
            documentScanIntent.putExtra(DocumentScannerExtra.EXTRA_BUTTON_TINT_COLOR, it)
        }
        buttonContainerColor?.let {
            documentScanIntent.putExtra(DocumentScannerExtra.EXTRA_BUTTON_CONTAINER_COLOR, it)
        }
        doneButtonTintColor?.let {
            documentScanIntent.putExtra(
                DocumentScannerExtra.EXTRA_DONE_BUTTON_TINT_COLOR,
                it
            )
        }
        doneButtonContainerColor?.let {
            documentScanIntent.putExtra(
                DocumentScannerExtra.EXTRA_DONE_BUTTON_CONTAINER_COLOR,
                it
            )
        }

        return documentScanIntent
    }

    /**
     * handle response from document scanner
     *
     * @param result the document scanner activity result
     */
    fun handleDocumentScanIntentResult(result: ActivityResult) = try {
        // make sure responseType is valid
        if (!arrayOf(
                ResponseType.BASE64,
                ResponseType.IMAGE_FILE_PATH
            ).contains(responseType)
        ) {
            throw Throwable(
                "responseType must be either ${ResponseType.BASE64} " +
                        "or ${ResponseType.IMAGE_FILE_PATH}"
            )
        }

        when (result.resultCode) {
            Activity.RESULT_OK -> {
                // check for errors
                val error = result.data?.extras?.getString("error")
                if (error != null) {
                    throw Throwable("error - $error")
                }

                // get an array with scanned document file paths
                val croppedImageResults: ArrayList<String> =
                    result.data?.getStringArrayListExtra(
                        "croppedImageResults"
                    ) ?: throw Throwable("No cropped images returned")

                // if responseType is imageFilePath return an array of file paths
                var successResponse: ArrayList<String> = croppedImageResults

                // if responseType is base64 return an array of base64 images
                if (responseType == ResponseType.BASE64) {
                    val base64CroppedImages =
                        croppedImageResults.map { croppedImagePath ->
                            // read cropped image from file path, and convert to base 64
                            val base64Image = ImageUtil().readBitmapFromFileUriString(
                                croppedImagePath,
                                activity.contentResolver
                            ).toBase64(croppedImageQuality!!)

                            // delete cropped image from android device to avoid
                            // accumulating photos
                            File(croppedImagePath).delete()

                            base64Image
                        }

                    successResponse = base64CroppedImages as ArrayList<String>
                }

                // trigger the success event handler with an array of cropped images
                successHandler?.let { it(successResponse) }
            }

            Activity.RESULT_CANCELED -> {
                // user closed camera
                cancelHandler?.let { it() }
            }

            else -> Unit
        }
    } catch (exception: Throwable) {
        // trigger the error event handler
        errorHandler?.let { it(exception.localizedMessage ?: "An error happened") }
    }

    /**
     * add document scanner result handler and launch the document scanner
     */
    fun startScan() {
        activity.registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result: ActivityResult -> handleDocumentScanIntentResult(result) }
            .launch(createDocumentScanIntent())
    }
}
