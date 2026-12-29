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
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import androidx.core.animation.doOnEnd
import com.t8rin.crop.advanced.R
import kotlin.math.hypot

internal class OverlayView(context: Context) : View(context) {

    val cropViewRect = RectF()
    var onCropRectUpdated: ((RectF) -> Unit)? = null
    var onOverlayTouch: ((MotionEvent) -> Unit)? = null

    var freestyleCropMode = FREESTYLE_CROP_MODE_DISABLE
        set(value) {
            if (field == value) return
            field = value
            invalidate()
        }

    private val dimmedColorPaint = Paint().apply {
        color = context.getColor(R.color.advanced_crop_color_default_dimmed)
    }
    private val touchThreshold =
        resources.getDimensionPixelSize(R.dimen.advanced_crop_default_crop_rect_corner_touch_threshold)
    private val cropRectMinSize =
        resources.getDimensionPixelSize(R.dimen.advanced_crop_default_crop_rect_min_size)
    private val cornerSize =
        resources.getDimension(R.dimen.advanced_crop_default_corner_handle_length)
    private val middleSize =
        resources.getDimension(R.dimen.advanced_crop_default_middle_handle_length)
    private val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = context.getColor(R.color.advanced_crop_color_default_crop_frame)
        style = Paint.Style.STROKE
        strokeWidth = resources.getDimensionPixelSize(
            R.dimen.advanced_crop_default_crop_frame_stoke_width
        ).toFloat()
    }
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = context.getColor(R.color.advanced_crop_color_default_crop_grid)
        strokeWidth = resources.getDimensionPixelSize(
            R.dimen.advanced_crop_default_crop_grid_stoke_width
        ).toFloat()
    }
    private val cornerPaint = Paint(framePaint).apply {
        strokeWidth =
            resources.getDimension(R.dimen.advanced_crop_default_corner_handle_stroke_width)
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val middlePaint = Paint(cornerPaint).apply {
        strokeWidth =
            resources.getDimension(R.dimen.advanced_crop_default_middle_handle_stroke_width)
    }
    private val dimmedArea = Path()
    private val handles = Path()
    private val initialRect = RectF()
    private val animatedRect = RectF()
    private val displayRect: RectF
        get() = if (cropBoundsAnimator != null) animatedRect else cropViewRect
    private val tempRect = RectF()
    private var lines = FloatArray(16)
    private var targetAspectRatio = 0f
    private var cropBoundsAnimator: ValueAnimator? = null
    private var handleScaleAnimator: ValueAnimator? = null
    private var initialX = 0f
    private var initialY = 0f
    private var selectedHandle = -1
    private var animatedHandle = -1
    private var handleScale = 1f
    private var lastMultiTouchTime = 0L

    fun setGridStyle(color: Int, handleColor: Int, linesCount: Int) {
        if (framePaint.color == color && gridPaint.color == color &&
            cornerPaint.color == handleColor && lines.size == linesCount * 8
        ) return
        framePaint.color = color
        gridPaint.color = color
        cornerPaint.color = handleColor
        middlePaint.color = handleColor
        if (lines.size != linesCount * 8) lines = FloatArray(linesCount * 8)
        invalidate()
    }

    fun setCropViewRect(rect: RectF) {
        cropBoundsAnimator?.cancel()
        cropBoundsAnimator = null
        cropViewRect.set(rect)
        targetAspectRatio = rect.width() / rect.height()
        onCropRectUpdated?.invoke(cropViewRect)
        invalidate()
    }

    fun setTargetAspectRatio(ratio: Float) {
        targetAspectRatio = ratio
        val width = width - paddingLeft - paddingRight
        val height = height - paddingTop - paddingBottom
        if (width <= 0 || height <= 0) return
        val [left, top, right, bottom] = CropImageView.calculateCropBounds(width, height, ratio)
        val end = RectF(
            paddingLeft + left,
            paddingTop + top,
            paddingLeft + right,
            paddingTop + bottom
        )
        if (cropViewRect.isEmpty) {
            setCropViewRect(end)
            return
        }
        if (cropViewRect == end) return

        val start = RectF(displayRect)
        cropBoundsAnimator?.cancel()
        cropViewRect.set(end)
        onCropRectUpdated?.invoke(cropViewRect)
        val animator = ValueAnimator.ofFloat(0f, 1f)
        cropBoundsAnimator = animator
        animator.duration = 200L
        animator.addUpdateListener {
            val t = it.animatedFraction
            animatedRect.set(
                start.left + (end.left - start.left) * t,
                start.top + (end.top - start.top) * t,
                start.right + (end.right - start.right) * t,
                start.bottom + (end.bottom - start.bottom) * t
            )
            invalidate()
        }
        animator.doOnEnd {
            cropBoundsAnimator = null
            invalidate()
        }
        animator.start()
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        if (changed && cropViewRect.isEmpty && targetAspectRatio > 0f) {
            setTargetAspectRatio(targetAspectRatio)
        }
    }

    override fun onDetachedFromWindow() {
        cropBoundsAnimator?.cancel()
        handleScaleAnimator?.cancel()
        super.onDetachedFromWindow()
    }

    override fun performClick(): Boolean = super.performClick()

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!isEnabled || cropViewRect.isEmpty || freestyleCropMode == FREESTYLE_CROP_MODE_DISABLE) {
            return false
        }

        if (event.pointerCount > 1) {
            releaseHandle()
            lastMultiTouchTime = event.eventTime
            onOverlayTouch?.invoke(event)
            return false
        }
        if (event.eventTime - lastMultiTouchTime < 200L) {
            onOverlayTouch?.invoke(event)
            return false
        }

        val x = event.x.coerceAtLeast(paddingLeft.toFloat())
            .coerceAtMost((width - paddingRight).toFloat())
        val y = event.y.coerceAtLeast(paddingTop.toFloat())
            .coerceAtMost((height - paddingBottom).toFloat())
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                cropBoundsAnimator?.cancel()
                selectedHandle = findHandle(event.x, event.y)
                handleScaleAnimator?.cancel()
                if (selectedHandle != -1 && selectedHandle != Center) {
                    animatedHandle = selectedHandle
                    animateHandleScale(1.4f)
                } else {
                    animatedHandle = -1
                    handleScale = 1f
                    invalidate()
                }
                initialX = x
                initialY = y
                initialRect.set(cropViewRect)
                return selectedHandle != -1
            }

            MotionEvent.ACTION_MOVE -> if (selectedHandle != -1) {
                updateCropViewRect(x - initialX, y - initialY)
                return true
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                releaseHandle()
                if (event.actionMasked == MotionEvent.ACTION_UP) {
                    onCropRectUpdated?.invoke(cropViewRect)
                    if (x == initialX && y == initialY) performClick()
                }
            }
        }
        return false
    }

    private fun releaseHandle() {
        animateHandleScale(1f)
        selectedHandle = -1
    }

    private fun animateHandleScale(target: Float) {
        handleScaleAnimator?.cancel()
        if (animatedHandle < 0) {
            handleScale = 1f
            invalidate()
            return
        }
        val animator = ValueAnimator.ofFloat(handleScale, target)
        handleScaleAnimator = animator
        animator.duration = 150L
        animator.addUpdateListener {
            handleScale = it.animatedValue as Float
            invalidate()
        }
        animator.doOnEnd {
            if (handleScaleAnimator === it) {
                handleScaleAnimator = null
                if (target == 1f) animatedHandle = -1
            }
        }
        animator.start()
    }

    private fun findHandle(x: Float, y: Float): Int = with(cropViewRect) {
        var closest = -1
        var distance = touchThreshold.toFloat()

        fun checkPoint(handle: Int, px: Float, py: Float) {
            val d = hypot(x - px, y - py)
            if (d < distance) {
                closest = handle
                distance = d
            }
        }

        checkPoint(TopLeft, left, top)
        checkPoint(TopRight, right, top)
        checkPoint(BottomRight, right, bottom)
        checkPoint(BottomLeft, left, bottom)
        checkPoint(Top, centerX(), top)
        checkPoint(Bottom, centerX(), bottom)
        checkPoint(Left, left, centerY())
        checkPoint(Right, right, centerY())

        if (closest == -1 && freestyleCropMode == FREESTYLE_CROP_MODE_ENABLE && contains(x, y)) {
            Center
        } else closest
    }

    private fun updateCropViewRect(dx: Float, dy: Float) {
        tempRect.set(initialRect)
        if (selectedHandle == Center) {
            tempRect.offset(
                dx.coerceAtLeast(paddingLeft - initialRect.left)
                    .coerceAtMost(width - paddingRight - initialRect.right),
                dy.coerceAtLeast(paddingTop - initialRect.top)
                    .coerceAtMost(height - paddingBottom - initialRect.bottom)
            )
            cropViewRect.set(tempRect)
        } else {
            when (selectedHandle) {
                TopLeft, BottomLeft, Left -> tempRect.left += dx
                TopRight, BottomRight, Right -> tempRect.right += dx
            }
            when (selectedHandle) {
                TopLeft, TopRight, Top -> tempRect.top += dy
                BottomLeft, BottomRight, Bottom -> tempRect.bottom += dy
            }
            if (tempRect.width() >= cropRectMinSize) {
                cropViewRect.left = tempRect.left
                cropViewRect.right = tempRect.right
            }
            if (tempRect.height() >= cropRectMinSize) {
                cropViewRect.top = tempRect.top
                cropViewRect.bottom = tempRect.bottom
            }
        }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        dimmedArea.rewind()
        dimmedArea.fillType = Path.FillType.INVERSE_EVEN_ODD
        dimmedArea.addRect(displayRect, Path.Direction.CW)
        canvas.drawPath(dimmedArea, dimmedColorPaint)
        if (displayRect.isEmpty) return

        val count = lines.size / 8
        with(displayRect) {
            for (i in 0 until count) {
                val fraction = (i + 1f) / (count + 1)
                val x = left + width() * fraction
                val y = top + height() * fraction
                val index = i * 8
                lines[index] = left
                lines[index + 1] = y
                lines[index + 2] = right
                lines[index + 3] = y
                lines[index + 4] = x
                lines[index + 5] = top
                lines[index + 6] = x
                lines[index + 7] = bottom
            }
        }
        canvas.drawLines(lines, gridPaint)
        canvas.drawRect(displayRect, framePaint)
        if (freestyleCropMode == FREESTYLE_CROP_MODE_DISABLE) return

        drawHandles(canvas, middle = true)
        drawHandles(canvas, middle = false)
        if (animatedHandle >= 0) {
            drawHandles(canvas, middle = animatedHandle >= Top, index = animatedHandle)
        }
    }

    private fun drawHandles(canvas: Canvas, middle: Boolean, index: Int = -1) {
        val scale = if (index < 0) 1f else handleScale
        val size = if (middle) middleSize * scale / 2f else cornerSize * scale
        val paint = if (middle) middlePaint else cornerPaint
        handles.rewind()
        with(displayRect) {
            if (middle) {
                if (index == -1 || index == Top) {
                    handles.moveTo(centerX() - size, top)
                    handles.lineTo(centerX() + size, top)
                }
                if (index == -1 || index == Right) {
                    handles.moveTo(right, centerY() - size)
                    handles.lineTo(right, centerY() + size)
                }
                if (index == -1 || index == Bottom) {
                    handles.moveTo(centerX() - size, bottom)
                    handles.lineTo(centerX() + size, bottom)
                }
                if (index == -1 || index == Left) {
                    handles.moveTo(left, centerY() - size)
                    handles.lineTo(left, centerY() + size)
                }
            } else {
                if (index == -1 || index == TopLeft) {
                    handles.moveTo(left, top + size)
                    handles.lineTo(left, top)
                    handles.lineTo(left + size, top)
                }
                if (index == -1 || index == TopRight) {
                    handles.moveTo(right - size, top)
                    handles.lineTo(right, top)
                    handles.lineTo(right, top + size)
                }
                if (index == -1 || index == BottomRight) {
                    handles.moveTo(right, bottom - size)
                    handles.lineTo(right, bottom)
                    handles.lineTo(right - size, bottom)
                }
                if (index == -1 || index == BottomLeft) {
                    handles.moveTo(left + size, bottom)
                    handles.lineTo(left, bottom)
                    handles.lineTo(left, bottom - size)
                }
            }
        }
        val strokeWidth = paint.strokeWidth
        paint.strokeWidth = strokeWidth * scale
        canvas.drawPath(handles, paint)
        paint.strokeWidth = strokeWidth
    }

    companion object {
        const val FREESTYLE_CROP_MODE_DISABLE = 0
        const val FREESTYLE_CROP_MODE_ENABLE = 1
        const val FREESTYLE_CROP_MODE_ENABLE_WITH_PASS_THROUGH = 2

        private const val TopLeft = 0
        private const val TopRight = 1
        private const val BottomRight = 2
        private const val BottomLeft = 3
        private const val Center = 4
        private const val Top = 5
        private const val Bottom = 6
        private const val Left = 7
        private const val Right = 8
    }
}