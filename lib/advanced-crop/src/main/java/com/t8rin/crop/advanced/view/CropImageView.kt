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

package com.t8rin.crop.advanced.view

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import android.view.View
import android.view.animation.LinearInterpolator
import androidx.core.animation.doOnEnd
import androidx.core.graphics.withSave
import com.t8rin.crop.advanced.callback.BitmapCropCallback
import com.t8rin.crop.advanced.model.CropParameters
import com.t8rin.crop.advanced.model.ExifInfo
import com.t8rin.crop.advanced.model.ImageState
import com.t8rin.crop.advanced.task.BitmapCropTask
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

open class CropImageView(context: Context) : View(context) {

    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private var bitmap: Bitmap? = null
    private val bitmapRect = RectF()
    private val cropRect = RectF()
    private val imageCorners = FloatArray(8)
    private val imageCenter = FloatArray(2)
    private val imageMatrix = Matrix()
    private val tempMatrix = Matrix()
    private val matrixValues = FloatArray(9)
    private var imageAnimator: ValueAnimator? = null
    private var rotationPreview: Matrix? = null
    private var flipScale = 1f
    private var updatingAspectRatio = false
    private var minimumScale = 0f
    private var maximumScale = 0f

    var onImageLaidOut: (() -> Unit)? = null
    var onScaleChanged: (() -> Unit)? = null
    var onCropAspectRatioChanged: ((Float) -> Unit)? = null

    var targetAspectRatio = 0f
    var sourceRotationDegrees = 0
    var isImageFlipHorizontally = false
        set(value) {
            field = value
            invalidate()
        }

    var maxScaleMultiplier = 10f
        set(value) {
            require(value.isFinite() && value >= 1f) {
                "Maximum zoom must be finite and at least 1."
            }
            if (field != value) {
                maximumScale = maximumScale / field * value
                field = value
            }
        }

    val currentImageMatrix: Matrix
        get() = Matrix(imageMatrix)

    val currentScale: Float
        get() = hypot(matrixValues[Matrix.MSCALE_X], matrixValues[Matrix.MSKEW_Y])

    val currentAngle: Float
        get() = -Math.toDegrees(
            atan2(
                matrixValues[Matrix.MSKEW_X].toDouble(),
                matrixValues[Matrix.MSCALE_X].toDouble()
            )
        ).toFloat()

    val currentZoom: Float
        get() = calculateCurrentZoom(currentScale, minScale)

    protected val minScale: Float
        get() = minScaleForAngle(currentAngle)

    // A smaller freeform frame must not lower the limit and snap a previous zoom backwards.
    protected val maxScale: Float
        get() = maxOf(maximumScale, minScale)

    fun setImageBitmap(image: Bitmap) {
        bitmap = image
        bitmapRect.setEmpty()
        requestLayout()
        invalidate()
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        val image = bitmap ?: return
        if (!changed && !bitmapRect.isEmpty) return

        cancelAllAnimations()
        bitmapRect.set(0f, 0f, image.width.toFloat(), image.height.toFloat())
        if (targetAspectRatio == 0f) {
            targetAspectRatio = bitmapRect.width() / bitmapRect.height()
        }
        val [x0, y0, x1, y1] = calculateCropBounds(
            width - paddingLeft - paddingRight,
            height - paddingTop - paddingBottom,
            targetAspectRatio
        )
        cropRect.set(x0, y0, x1, y1)
        calculateImageScaleBounds(resetMaxScale = true)

        val scale = scaleToCoverCrop(bitmapRect.width(), bitmapRect.height())
        imageMatrix.setScale(scale, scale)
        imageMatrix.postTranslate(
            (cropRect.width() - bitmapRect.width() * scale) / 2f + cropRect.left,
            (cropRect.height() - bitmapRect.height() * scale) / 2f + cropRect.top
        )
        updateImagePoints()
        onCropAspectRatioChanged?.invoke(targetAspectRatio)
        onImageLaidOut?.invoke()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val image = bitmap ?: return
        if (image.isRecycled) return

        canvas.withSave {
            translate(paddingLeft.toFloat(), paddingTop.toFloat())
            concat(rotationPreview ?: imageMatrix)
            // A flip passes through zero width. Keep that scale out of the crop and undo matrices.
            val sideways = abs(sourceRotationDegrees) % 180 == 90
            val sign = if (isImageFlipHorizontally) -1f else 1f
            scale(
                if (sideways) sign else sign * flipScale,
                if (sideways) flipScale else 1f,
                bitmapRect.centerX(),
                bitmapRect.centerY()
            )
            drawBitmap(image, null, bitmapRect, paint)
        }
    }

    override fun onDetachedFromWindow() {
        cancelAllAnimations()
        super.onDetachedFromWindow()
    }

    fun setImageMatrix(value: Matrix) {
        imageMatrix.set(value)
        updateImagePoints()
    }

    private fun updateImagePoints() {
        val previousScale = currentScale
        imageMatrix.getValues(matrixValues)
        bitmapRect.corners(imageCorners)
        imageMatrix.mapPoints(imageCorners)
        imageCenter[0] = bitmapRect.centerX()
        imageCenter[1] = bitmapRect.centerY()
        imageMatrix.mapPoints(imageCenter)
        if (abs(currentScale - previousScale) > 0.001f) {
            onScaleChanged?.invoke()
        }
        invalidate()
    }

    fun prepareForCrop() {
        cancelAllAnimations()
        setImageToWrapCropBounds(animate = false)
    }

    internal fun cropAndSaveImageTask(
        inputUri: Uri,
        outputUri: Uri,
        exifInfo: ExifInfo,
        cropCallback: BitmapCropCallback,
        fixedAspectRatio: Boolean
    ): BitmapCropTask {
        prepareForCrop()
        return BitmapCropTask(
            bitmap,
            ImageState(
                cropRect = RectF(cropRect),
                currentImageRect = imageCorners.bounds(roundCoordinates = false),
                currentScale = currentScale,
                currentAngle = currentAngle
            ),
            CropParameters(
                imageInputPath = requireNotNull(inputUri.path),
                imageOutputPath = requireNotNull(outputUri.path),
                exifInfo = exifInfo,
                sourceRotationDegrees = sourceRotationDegrees,
                flipHorizontally = isImageFlipHorizontally
            ),
            cropCallback,
            fixedAspectRatio
        ).also { it.execute() }
    }

    fun applyTargetTransform(
        rotationAngle: Float,
        sourceRotationDegrees: Int,
        flippedHorizontally: Boolean,
        targetAspectRatio: Float,
        isChangingValues: Boolean,
        resetImage: Boolean = false
    ) {
        if (bitmapRect.isEmpty || targetAspectRatio <= 0f) return

        val angle = normalizeAngle(rotationAngle + sourceRotationDegrees)
        val delta = normalizeAngle(angle - currentAngle)
        val rotationChanged = abs(delta) > Epsilon
        val sourceChanged = this.sourceRotationDegrees != sourceRotationDegrees
        val flipChanged = isImageFlipHorizontally != flippedHorizontally
        val aspectChanged = abs(this.targetAspectRatio - targetAspectRatio) > Epsilon
        if (!rotationChanged && !sourceChanged && !flipChanged && !aspectChanged && !resetImage) {
            return
        }

        // At 90°/270° mirroring the displayed image reverses the source rotation as well.
        val flipCompensatesRotation = flipChanged && sourceChanged &&
                abs(abs(delta) - 180f) <= Epsilon
        val resetZoom =
            resetImage || (!isChangingValues && sourceChanged && !flipCompensatesRotation)
        val startFlipScale = -flipScale
        cancelAllAnimations()
        if (aspectChanged) {
            updatingAspectRatio = true
            this.targetAspectRatio = targetAspectRatio
            onCropAspectRatioChanged?.invoke(targetAspectRatio)
            updatingAspectRatio = false
        }

        this.sourceRotationDegrees = sourceRotationDegrees
        isImageFlipHorizontally = flippedHorizontally
        if (!flipChanged && (sourceChanged || resetImage) && rotationChanged) {
            animateRotation(delta, resetZoom)
            return
        }

        if (rotationChanged) {
            val aroundImage = flipChanged && sourceChanged
            val x = if (aroundImage) imageCenter[0] else cropRect.centerX()
            val y = if (aroundImage) imageCenter[1] else cropRect.centerY()
            imageMatrix.postRotate(delta, x, y)
            updateImagePoints()
            val minimum = minScale
            if (currentScale > 0f && currentScale < minimum) {
                scaleBy(minimum / currentScale, x, y)
            }
        }

        when {
            resetZoom -> resetImageToCropBounds(wrapAfter = !sourceChanged)
            aspectChanged || ((rotationChanged || sourceChanged) && !flipCompensatesRotation) ->
                setImageToWrapCropBounds(animate = false)
        }
        if (flipChanged && !resetZoom) {
            flipScale = startFlipScale
            animateImage { progress ->
                flipScale = startFlipScale + (1f - startFlipScale) * easeInOut(progress)
                invalidate()
            }
        }
    }

    fun setCropRect(rect: RectF) {
        targetAspectRatio = rect.width() / rect.height()
        cropRect.set(
            rect.left - paddingLeft,
            rect.top - paddingTop,
            rect.right - paddingRight,
            rect.bottom - paddingBottom
        )
        calculateImageScaleBounds(resetMaxScale = false)
        if (!updatingAspectRatio) setImageToWrapCropBounds()
    }

    fun cancelAllAnimations() {
        val running = imageAnimator
        imageAnimator = null
        running?.cancel()
        clearPreview()
    }

    private fun clearPreview() {
        if (rotationPreview == null && flipScale == 1f) return
        rotationPreview = null
        flipScale = 1f
        invalidate()
    }

    private fun animateImage(
        duration: Long = 250L,
        onEnd: () -> Unit = {},
        onFrame: (Float) -> Unit
    ) {
        if (imageAnimator != null) cancelAllAnimations()
        val animator = ValueAnimator.ofFloat(0f, 1f)
        imageAnimator = animator
        animator.duration = duration
        animator.interpolator = LinearInterpolator()
        animator.addUpdateListener { onFrame(it.animatedFraction) }
        animator.doOnEnd {
            if (imageAnimator === it) {
                imageAnimator = null
                clearPreview()
                onEnd()
            }
        }
        animator.start()
    }

    private fun animateRotation(delta: Float, resetZoom: Boolean) {
        val startMatrix = currentImageMatrix
        val centerX = cropRect.centerX()
        val centerY = cropRect.centerY()
        val center = imageCenter.copyOf()
        val rotated = center.copyOf()
        val scale = if (resetZoom && currentScale > 0f) {
            minScaleForAngle(normalizeAngle(currentAngle + delta)) / currentScale
        } else 1f
        tempMatrix.setRotate(delta, centerX, centerY)
        tempMatrix.mapPoints(rotated)
        val dx = centerX - rotated[0]
        val dy = centerY - rotated[1]

        val frame = Matrix()
        fun rotate(fraction: Float) {
            val angle = delta * fraction
            frame.set(startMatrix)
            frame.postRotate(angle, centerX, centerY)
            if (resetZoom) {
                val factor = 1f + (scale - 1f) * fraction
                tempMatrix.setRotate(angle, centerX, centerY)
                tempMatrix.mapPoints(rotated, center)
                frame.postScale(factor, factor, rotated[0], rotated[1])
                frame.postTranslate(dx * fraction, dy * fraction)
            }
        }

        rotate(1f)
        setImageMatrix(frame)
        if (!resetZoom) setImageToWrapCropBounds(animate = false)

        rotationPreview = frame
        animateImage { progress ->
            rotate(easeInOut(progress))
            invalidate()
        }
    }

    protected fun postTranslate(dx: Float, dy: Float) {
        if (dx == 0f && dy == 0f) return
        imageMatrix.postTranslate(dx, dy)
        updateImagePoints()
    }

    protected fun postScale(delta: Float, x: Float, y: Float) {
        val scale = currentScale
        val target = constrainScale(scale, scale * delta, maxScale)
        val angle = abs(currentAngle) % 180f
        val limit = if (angle < 0.5f || abs(angle - 180f) < 0.5f) minimumScale else minScale
        val adjusted = if (target < limit) {
            maxOf(limit * 0.6f, limit - (limit - target) * 0.35f)
        } else target

        if (abs(adjusted - scale) > 0.001f) {
            scaleBy(adjusted / scale, x, y)
        }
    }

    private fun scaleBy(factor: Float, x: Float, y: Float) {
        imageMatrix.postScale(factor, factor, x, y)
        updateImagePoints()
    }

    protected fun zoomImageToPosition(scale: Float, x: Float, y: Float) {
        val start = currentScale
        val delta = constrainScale(start, scale, maxScale) - start
        animateImage(
            duration = 200L,
            onEnd = { setImageToWrapCropBounds() }
        ) { progress ->
            val target = start + delta * easeInOut(progress)
            postScale(target / currentScale, x, y)
        }
    }

    private fun resetImageToCropBounds(wrapAfter: Boolean) {
        val scale = currentScale
        val target = minScale
        val x = imageCenter[0]
        val y = imageCenter[1]
        val factor = target / scale
        val dx = cropRect.centerX() - x
        val dy = cropRect.centerY() - y
        if (scale <= 0f || target <= 0f ||
            (abs(factor - 1f) <= Epsilon && abs(dx) <= Epsilon && abs(dy) <= Epsilon)
        ) {
            if (wrapAfter) setImageToWrapCropBounds()
            return
        }
        val targetMatrix = currentImageMatrix.apply {
            postScale(factor, factor, x, y)
            postTranslate(dx, dy)
        }
        animateBounds(targetMatrix, factor, dx, dy, x, y, wrapAfter)
    }

    private fun animateBounds(
        target: Matrix,
        factor: Float,
        dx: Float,
        dy: Float,
        x: Float = cropRect.centerX(),
        y: Float = cropRect.centerY(),
        wrapAfter: Boolean = false
    ) {
        val startMatrix = currentImageMatrix
        animateImage(
            onEnd = {
                setImageMatrix(target)
                if (wrapAfter) setImageToWrapCropBounds(animate = false)
            }
        ) { progress ->
            val scale = 1f + (factor - 1f) * easeInOut(progress)
            val t = progress - 1f
            val translation = t * t * t + 1f
            imageMatrix.set(startMatrix)
            imageMatrix.postScale(scale, scale, x, y)
            imageMatrix.postTranslate(dx * translation, dy * translation)
            updateImagePoints()
        }
    }

    fun setImageToWrapCropBounds(animate: Boolean = true) {
        if (bitmapRect.isEmpty) return
        val unrotatedCrop = unrotate(cropRect.corners())
        val unrotatedImage = unrotate(imageCorners.copyOf())
        if (unrotatedImage.contains(unrotatedCrop)) return

        fun requiredScale(image: RectF) = maxOf(
            1f,
            unrotatedCrop.width() / image.width(),
            unrotatedCrop.height() / image.height()
        )

        var scale = requiredScale(unrotatedImage)
        val target = Matrix()
        val corners = FloatArray(8)
        var dx = 0f
        var dy = 0f
        fun calculateCorrection() {
            target.set(imageMatrix)
            imageCorners.copyInto(corners)
            if (scale > 1f) {
                val x = cropRect.centerX()
                val y = cropRect.centerY()
                target.postScale(scale, scale, x, y)
                tempMatrix.setScale(scale, scale, x, y)
                tempMatrix.mapPoints(corners)
            }
            val rect = unrotate(corners.copyOf())
            val indents = floatArrayOf(
                maxOf(0f, rect.left - unrotatedCrop.left),
                maxOf(0f, rect.top - unrotatedCrop.top),
                minOf(0f, rect.right - unrotatedCrop.right),
                minOf(0f, rect.bottom - unrotatedCrop.bottom)
            )
            tempMatrix.setRotate(currentAngle)
            tempMatrix.mapPoints(indents)
            dx = -(indents[0] + indents[2])
            dy = -(indents[1] + indents[3])
            target.postTranslate(dx, dy)
            tempMatrix.setTranslate(dx, dy)
            tempMatrix.mapPoints(corners)
        }

        calculateCorrection()
        val corrected = unrotate(corners)
        if (!corrected.contains(unrotatedCrop)) {
            scale *= maxOf(1.001f, requiredScale(corrected))
            calculateCorrection()
        }
        if (animate) {
            animateBounds(target, scale, dx, dy)
        } else {
            setImageMatrix(target)
        }
    }

    private fun unrotate(corners: FloatArray): RectF {
        tempMatrix.setRotate(-currentAngle)
        tempMatrix.mapPoints(corners)
        return corners.bounds()
    }

    private fun calculateImageScaleBounds(resetMaxScale: Boolean) {
        if (bitmapRect.isEmpty) return
        val width = bitmapRect.width()
        val height = bitmapRect.height()
        minimumScale = minOf(
            cropRect.width() / width,
            cropRect.width() / height,
            cropRect.height() / height,
            cropRect.height() / width
        )
        val initialMax = scaleToCoverCrop(width, height) * maxScaleMultiplier
        maximumScale = if (resetMaxScale) initialMax else maxOf(maximumScale, initialMax)
    }

    private fun minScaleForAngle(degrees: Float): Float {
        val angle = Math.toRadians(degrees.toDouble())
        val cos = abs(cos(angle))
        val sin = abs(sin(angle))
        val width = bitmapRect.width()
        val height = bitmapRect.height()
        val rotatedWidth = (width * cos + height * sin).toFloat()
        val rotatedHeight = (width * sin + height * cos).toFloat()
        if (rotatedWidth <= 0f || rotatedHeight <= 0f) return minimumScale
        return maxOf(minimumScale, scaleToCoverCrop(rotatedWidth, rotatedHeight))
    }

    private fun scaleToCoverCrop(width: Float, height: Float) =
        maxOf(cropRect.width() / width, cropRect.height() / height)

    companion object {
        private const val Epsilon = 0.01f

        internal fun calculateCurrentZoom(scale: Float, minScale: Float): Float =
            if (minScale > 0f) maxOf(scale, minScale) / minScale else 1f

        internal fun constrainScale(current: Float, target: Float, max: Float): Float =
            minOf(target, maxOf(current, max))

        internal fun calculateCropBounds(
            width: Int,
            height: Int,
            aspectRatio: Float
        ): FloatArray {
            val cropWidth = minOf(width.toFloat(), height * aspectRatio)
            val cropHeight = minOf(height.toFloat(), width / aspectRatio)
            val left = (width - cropWidth) / 2f
            val top = (height - cropHeight) / 2f
            return floatArrayOf(left, top, left + cropWidth, top + cropHeight)
        }

        private fun normalizeAngle(degrees: Float) =
            ((degrees + 180f) % 360f + 360f) % 360f - 180f

        private fun easeInOut(t: Float): Float {
            val x = if (t < 0.5f) t else t - 1f
            return 4f * x * x * x + if (t < 0.5f) 0f else 1f
        }

        private fun RectF.corners(out: FloatArray = FloatArray(8)): FloatArray {
            out[0] = left
            out[1] = top
            out[2] = right
            out[3] = top
            out[4] = right
            out[5] = bottom
            out[6] = left
            out[7] = bottom
            return out
        }

        private fun FloatArray.bounds(roundCoordinates: Boolean = true): RectF {
            val rect = RectF(
                Float.POSITIVE_INFINITY,
                Float.POSITIVE_INFINITY,
                Float.NEGATIVE_INFINITY,
                Float.NEGATIVE_INFINITY
            )
            for (i in indices step 2) {
                val x = if (roundCoordinates) (this[i] * 10f).roundToInt() / 10f else this[i]
                val y =
                    if (roundCoordinates) (this[i + 1] * 10f).roundToInt() / 10f else this[i + 1]
                rect.left = minOf(rect.left, x)
                rect.top = minOf(rect.top, y)
                rect.right = maxOf(rect.right, x)
                rect.bottom = maxOf(rect.bottom, y)
            }
            return rect
        }
    }
}