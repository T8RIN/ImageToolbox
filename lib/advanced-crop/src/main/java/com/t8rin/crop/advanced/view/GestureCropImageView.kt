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

import android.content.Context
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ViewConfiguration
import kotlin.math.hypot
import kotlin.math.pow

internal class GestureCropImageView(context: Context) : CropImageView(context) {

    var isOneFingerZoomEnabled = true

    private val configuration = ViewConfiguration.get(context)
    private var previousScaleSpan = 0f
    private var zoomLastY = 0f
    private var downX = 0f
    private var downY = 0f
    private var lastTapX = 0f
    private var lastTapY = 0f
    private var lastTapUpTime = 0L
    private var isOneFingerZooming = false
    private var hasMoved = false

    private val gestureDetector = GestureDetector(
        context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onDoubleTap(e: MotionEvent): Boolean {
                zoomInAt(e)
                return super.onDoubleTap(e)
            }

            override fun onSingleTapUp(e: MotionEvent): Boolean = true

            override fun onScroll(
                e1: MotionEvent?,
                e2: MotionEvent,
                distanceX: Float,
                distanceY: Float
            ): Boolean {
                if (!isOneFingerZooming) postTranslate(-distanceX, -distanceY)
                return true
            }
        }
    )

    override fun performClick(): Boolean = super.performClick()

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!isEnabled) return false
        val action = event.actionMasked
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
            cancelAllAnimations()
            previousScaleSpan = 0f
            if (action == MotionEvent.ACTION_POINTER_DOWN) isOneFingerZooming = false
        }

        if (!isOneFingerZoomEnabled || !handleOneFingerZoom(event)) {
            if (gestureDetector.onTouchEvent(event) && action == MotionEvent.ACTION_UP) {
                performClick()
            }
            handleScale(event)
        }

        when (action) {
            MotionEvent.ACTION_POINTER_UP -> previousScaleSpan = 0f
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                previousScaleSpan = 0f
                setImageToWrapCropBounds()
            }
        }
        return true
    }

    private fun zoomInAt(event: MotionEvent) {
        zoomImageToPosition(currentScale * (maxScale / minScale).pow(0.2f), event.x, event.y)
    }

    private fun handleScale(event: MotionEvent) {
        if (event.pointerCount < 2) {
            previousScaleSpan = 0f
            return
        }

        val span = hypot(event.getX(0) - event.getX(1), event.getY(0) - event.getY(1))
        if (span < MinScaleSpan) return
        if (previousScaleSpan >= MinScaleSpan) {
            postScale(
                span / previousScaleSpan,
                (event.getX(0) + event.getX(1)) / 2,
                (event.getY(0) + event.getY(1)) / 2
            )
        }
        previousScaleSpan = span
    }

    private fun handleOneFingerZoom(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                hasMoved = false
                if (lastTapUpTime > 0 &&
                    event.eventTime - lastTapUpTime <= ViewConfiguration.getDoubleTapTimeout() &&
                    !event.movedPast(lastTapX, lastTapY, configuration.scaledDoubleTapSlop)
                ) {
                    isOneFingerZooming = true
                    zoomLastY = event.y
                    lastTapUpTime = 0L
                    return true
                }
            }

            MotionEvent.ACTION_MOVE -> {
                if (isOneFingerZooming) {
                    val dy = event.y - zoomLastY
                    if (dy != 0f) {
                        postScale(maxOf(0.01f, 1f + dy * 0.004f), downX, downY)
                        zoomLastY = event.y
                        hasMoved = true
                    }
                    return true
                }
                if (!hasMoved && event.movedPast(downX, downY, configuration.scaledTouchSlop)) {
                    hasMoved = true
                }
            }

            MotionEvent.ACTION_UP -> {
                if (isOneFingerZooming) {
                    if (!hasMoved) zoomInAt(event)
                    isOneFingerZooming = false
                    return true
                }
                if (!hasMoved && event.eventTime - event.downTime <= ViewConfiguration.getLongPressTimeout()) {
                    lastTapUpTime = event.eventTime
                    lastTapX = event.x
                    lastTapY = event.y
                } else {
                    lastTapUpTime = 0L
                }
            }

            MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_CANCEL -> {
                isOneFingerZooming = false
                lastTapUpTime = 0L
            }
        }
        return false
    }

    private fun MotionEvent.movedPast(startX: Float, startY: Float, slop: Int): Boolean {
        val dx = x - startX
        val dy = y - startY
        return dx * dx + dy * dy > slop * slop
    }

    private companion object {
        const val MinScaleSpan = 10f
    }
}