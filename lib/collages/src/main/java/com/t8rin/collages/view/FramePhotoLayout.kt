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

package com.t8rin.collages.view

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.ActivityManager.MemoryInfo
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PointF
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.RenderNode
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.widget.RelativeLayout
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.getSystemService
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withClip
import androidx.core.graphics.withSave
import androidx.core.graphics.withTranslation
import com.t8rin.collages.geometry.collageOutputDimensions
import com.t8rin.collages.geometry.collagePreviewSize
import com.t8rin.collages.handles.CollageHandleBounds
import com.t8rin.collages.handles.Handle
import com.t8rin.collages.handles.ParamsManager
import com.t8rin.collages.handles.collageHandleBounds
import com.t8rin.collages.image.CollageTransitionMask
import com.t8rin.collages.image.CollageTransitionMasks
import com.t8rin.collages.image.FrameImageRender
import com.t8rin.collages.image.ImageDecoder
import com.t8rin.collages.model.CollageDesign
import com.t8rin.collages.model.CollageSlotStyle
import com.t8rin.collages.model.CollageState
import com.t8rin.collages.model.CollageTransition
import com.t8rin.collages.model.PhotoItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.Color as ComposeColor

@SuppressLint("ViewConstructor")
internal class FramePhotoLayout(
    context: Context,
    var mPhotoItems: List<PhotoItem>,
    maxImageZoom: Float
) : RelativeLayout(context), FrameImageView.OnImageClickListener {

    private data class FrameMetrics(
        val leftMargin: Int,
        val topMargin: Int,
        val width: Int,
        val height: Int
    )

    private fun computeFrameMetrics(
        bound: RectF,
        width: Int = mViewWidth,
        height: Int = mViewHeight,
        padding: Float = min(outerPadding * 2, min(width, height) * .24f)
    ): FrameMetrics {
        val left = (padding + (width - padding * 2) * bound.left).roundToInt()
        val top = (padding + (height - padding * 2) * bound.top).roundToInt()
        val right = (padding + (width - padding * 2) * bound.right).roundToInt()
        val bottom = (padding + (height - padding * 2) * bound.bottom).roundToInt()
        return FrameMetrics(
            left,
            top,
            (right - left).coerceAtLeast(1),
            (bottom - top).coerceAtLeast(1)
        )
    }

    private class ImageDrag(
        val source: FrameImageView,
        val startX: Float,
        val startY: Float,
        val before: CollageState,
        var target: FrameImageView? = null,
        var settling: Boolean = false
    )

    private var imageDrag: ImageDrag? = null
    private val handleTouchOffset = PointF()
    private var touchX = 0f
    private var touchY = 0f

    private val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
    }
    private var outlineColor = Color.WHITE
    private var outlineAccent = Color.BLACK
    private var canvasScale = 1f
    private var outlinePhase = 0f
    private var outlineAnimator: ValueAnimator? = null
    private var selectionAlpha = FloatArray(0)
    private var selectionAnimator: ValueAnimator? = null

    fun setOutlineStyle(color: Int, accent: Int, scale: Float) {
        if (outlineColor == color && outlineAccent == accent && canvasScale == scale) return
        outlineColor = color
        outlineAccent = accent
        canvasScale = scale.coerceAtLeast(0.1f)
        invalidate()
    }

    private fun updateOutlineAnimation() {
        val visible = isAttachedToWindow && hasWindowFocus() &&
                (selectedItemIndex != null || imageDrag != null)
        if (!visible) {
            outlineAnimator?.cancel()
            outlineAnimator = null
        } else if (outlineAnimator == null) {
            outlineAnimator = ValueAnimator.ofFloat(0f, 80f).apply {
                duration = 1000L
                repeatCount = ValueAnimator.INFINITE
                interpolator = LinearInterpolator()
                addUpdateListener {
                    outlinePhase = it.animatedValue as Float
                    invalidate()
                }
                start()
            }
        }
    }

    private fun animateSelection() {
        selectionAnimator?.cancel()
        val target = FloatArray(mItemImageViews.size) {
            if (imageDrag == null && mItemImageViews[it].photoItem.index == selectedItemIndex) 1f else 0f
        }
        if (!isAttachedToWindow || selectionAlpha.size != target.size || selectionAlpha.contentEquals(
                target
            )
        ) {
            selectionAlpha = target
            invalidate()
            return
        }
        val start = selectionAlpha.copyOf()
        selectionAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 180L
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                val progress = it.animatedValue as Float
                for (i in target.indices) {
                    selectionAlpha[i] = start[i] + (target[i] - start[i]) * progress
                }
                invalidate()
            }
            start()
        }
    }

    private fun drawOutline(
        canvas: Canvas,
        view: FrameImageView,
        selected: Boolean,
        alpha: Float = 1f
    ) {
        outlinePaint.strokeWidth = 3f * resources.displayMetrics.density / canvasScale
        canvas.withTranslation(view.left.toFloat(), view.top.toFloat()) {
            if (selected) {
                outlinePaint.color = outlineColor
                outlinePaint.alpha = (Color.alpha(outlineColor) * alpha).roundToInt()
                outlinePaint.pathEffect = null
                view.drawOutline(this, outlinePaint)
            }
            outlinePaint.color = if (selected) outlineAccent else outlineColor
            outlinePaint.alpha = (outlinePaint.alpha * alpha).roundToInt()
            outlinePaint.pathEffect = DashPathEffect(
                floatArrayOf(20f / canvasScale, 20f / canvasScale),
                outlinePhase / canvasScale
            )
            view.drawOutline(this, outlinePaint)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        updateOutlineAnimation()
    }

    override fun onDetachedFromWindow() {
        finishHandleDrag()
        resetImageDrag()
        selectionAnimator?.end()
        selectionAnimator = null
        outlineAnimator?.cancel()
        outlineAnimator = null
        clearTransitionPreview()
        super.onDetachedFromWindow()
    }

    private val mItemImageViews: MutableList<FrameImageView> = ArrayList()
    var outputAspectRatio: Float = 1f
    var maxImageZoom: Float = maxImageZoom
        set(value) {
            if (field == value) return
            field = value
            mItemImageViews.forEach { it.maxImageZoom = value }
        }

    private var transition = CollageTransition.None
    private var transitionWidth = 20f
    private var transitionMasks: CollageTransitionMasks? = null
    private var maskRevision = 0L
    private var sceneRevision = 0L
    private var adjustingTransitionWidth = false
    private var transformingImage = false
    private var quickTransitionPreview = false
    private var renderingTransition = false
    private var transitionPreview: Bitmap? = null
    private var panOverlay: Bitmap? = null
    private var panScene: PanScene? = null
    private var transitionNeedsRedraw = true
    private val transitionPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val previewBounds = Rect()
    private var transitionOpacity = 1f
    private var transitionAnimator: ValueAnimator? = null
    private var fadeInNextPreview = false
    private val draggingFrame get() = activeHandle != null || imageDrag != null
    private val canRefreshTransition
        get() = !draggingFrame && (!fadeInNextPreview || transitionOpacity == 0f)
    private var appliedSpace: Float? = null
    private var lastSpace = 0f
    private var lastCorner = 0f
    private var lastSlotStyles = emptyList<CollageSlotStyle>()
    private val transitionsEnabled
        get() = mPhotoItems.size > 1 && mPhotoItems.any {
            (slotStyles.getOrNull(it.index)?.transition ?: transition) != CollageTransition.None
        }

    private fun invalidateTransitionMasks(widthOnly: Boolean = false) {
        panScene = null
        panOverlay = null
        maskRevision++
        if (!widthOnly) sceneRevision++
        transitionMasks?.release()
        transitionMasks = null
        transitionNeedsRedraw = true
        invalidate()
    }

    fun setTransition(
        transition: CollageTransition,
        width: Float,
        adjustingWidth: Boolean = false
    ) {
        val strength = width.coerceIn(1f, 100f)
        if (this.transition == transition && transitionWidth == strength &&
            adjustingTransitionWidth == adjustingWidth
        ) return
        val wasEnabled = transitionsEnabled
        val widthOnly = this.transition == transition && adjustingTransitionWidth == adjustingWidth
        this.transition = transition
        transitionWidth = strength
        adjustingTransitionWidth = adjustingWidth
        invalidateTransitionMasks(widthOnly)
        if (!transitionsEnabled) transitionPreview = null
        if (wasEnabled != transitionsEnabled && mItemImageViews.isNotEmpty()) {
            setSpace(lastSpace, lastCorner)
        }
    }

    fun invalidateTransitionPreview() {
        if (transitionsEnabled) invalidate()
    }

    var layoutDesign: CollageDesign? = null
    var slotStyles: List<CollageSlotStyle> = emptyList()
        set(value) {
            if (value == field) return
            val wasEnabled = transitionsEnabled
            val effectChanged = mPhotoItems.any {
                field.getOrNull(it.index)?.transition != value.getOrNull(it.index)?.transition
            }
            val widthChanged = mPhotoItems.any {
                field.getOrNull(it.index)?.transitionWidth != value.getOrNull(it.index)?.transitionWidth
            }
            field = value
            if (effectChanged || widthChanged) invalidateTransitionMasks(widthOnly = !effectChanged)
            if (!transitionsEnabled) transitionPreview = null
            if (wasEnabled != transitionsEnabled && mItemImageViews.isNotEmpty()) {
                setSpace(lastSpace, lastCorner)
            }
        }
    var slotBorderShaders: List<((Float, Float) -> Shader)?> = emptyList()
    var outerPadding: Float = 0f
        set(value) {
            if (field == value) return
            field = value
            if (mViewWidth > 0 && mViewHeight > 0) {
                mItemImageViews.indices.forEach { resizeItem(it) }
            }
        }

    private val framePadding get() = min(outerPadding * 2, min(mViewWidth, mViewHeight) * .24f)

    private var mViewWidth: Int = 0
    private var mViewHeight: Int = 0
    private val sourceDimensions = mutableMapOf<Uri, Int>()
    private var backgroundColor: ComposeColor = ComposeColor.White
    private var backgroundShader: ((Float, Float) -> Shader)? = null
    private var onItemTapListener: ((index: Int) -> Unit)? = null
    var onImagesLoaded: (() -> Unit)? = null
    val imagesReady: Boolean
        get() = mItemImageViews.size == mPhotoItems.size && mItemImageViews.all(FrameImageView::isStateReady)

    private var onStateReadyListener: ((CollageState) -> Unit)? = null
    private var onUserStateChangeListener: ((CollageState, CollageState, Pair<Int, Int>?) -> Unit)? =
        null
    private var interactionStartState: CollageState? = null
    private var isRestoringState: Boolean = false
    private var layoutId: String = ""

    // Handle overlay state
    private var selectedItemIndex: Int? = null
    private var activeHandle: Handle? = null
    private var paramsManager: ParamsManager? = null
    private var handleDrawable: Drawable? = null

    // Flags propagated from upper layers
    private var disableRotation: Boolean = false
    private var enableSnapToBorders: Boolean = false

    private val isNotLargeThan1Gb: Boolean
        get() = getMemoryInfo().run {
            totalMem > 0 && totalMem / 1048576.0 <= 1024
        }

    init {
        isMotionEventSplittingEnabled = false
        setWillNotDraw(false)
        // Enable focus so we can detect focus loss and clear selection
        isFocusable = true
        isFocusableInTouchMode = true
    }

    fun setParamsManager(manager: ParamsManager?) {
        paramsManager = manager
        // Update item views whenever params change
        paramsManager?.onItemUpdated = { itemIndex -> resizeItem(itemIndex) }
    }

    fun setDisableRotation(disable: Boolean) {
        disableRotation = disable
        // Update existing children
        for (v in mItemImageViews) {
            v.setRotationEnabled(!disableRotation)
        }
    }

    fun setEnableSnapToBorders(enable: Boolean) {
        if (enableSnapToBorders == enable) return
        enableSnapToBorders = enable
        // Update existing children
        for (v in mItemImageViews) {
            v.setSnapToBordersEnabled(enableSnapToBorders)
        }
        onStateReadyListener?.invoke(snapshotState())
    }

    fun build(
        viewWidth: Int,
        viewHeight: Int,
        space: Float = 0f,
        corner: Float = 0f
    ) {
        finishHandleDrag()
        clearTransitionPreview()
        appliedSpace = null
        lastSpace = space
        lastCorner = corner
        resetImageDrag()
        isRestoringState = false
        selectedItemIndex = null
        selectionAnimator?.cancel()
        selectionAlpha = FloatArray(mPhotoItems.size)
        updateOutlineAnimation()
        mItemImageViews.forEach(FrameImageView::release)
        mItemImageViews.clear()
        removeAllViews()
        if (viewWidth < 1 || viewHeight < 1) {
            return
        }

        setBackgroundColor(if (backgroundShader == null) backgroundColor.toArgb() else Color.TRANSPARENT)

        //add children views
        mViewWidth = viewWidth
        mViewHeight = viewHeight
        mItemImageViews.clear()
        //A circle view always is on top
        for (item in mPhotoItems) {
            val imageView = addPhotoItemView(item, if (transitionsEnabled) 0f else space, corner)
            mItemImageViews.add(imageView)
        }
    }

    fun resize(width: Int, height: Int) {
        if (mViewWidth == width && mViewHeight == height) return
        finishHandleDrag()
        resetImageDrag()
        mViewWidth = width
        mViewHeight = height
        for (i in mItemImageViews.indices) {
            resizeItem(i, scaleImage = true)
        }
    }

    fun release() {
        finishHandleDrag()
        clearTransitionPreview()
        selectedItemIndex = null
        resetImageDrag()
        selectionAnimator?.cancel()
        selectionAlpha.fill(0f)
        updateOutlineAnimation()
        mItemImageViews.forEach(FrameImageView::release)
        onStateReadyListener = null
        onImagesLoaded = null
        onUserStateChangeListener = null
    }

    private fun resizeItem(index: Int, scaleImage: Boolean = false) {
        invalidateTransitionMasks()
        val view = mItemImageViews[index]
        val item = mPhotoItems[index]
        val metrics = computeFrameMetrics(item.bound)
        val params = view.layoutParams as LayoutParams
        params.leftMargin = metrics.leftMargin
        params.topMargin = metrics.topMargin
        params.width = metrics.width
        params.height = metrics.height
        view.layoutParams = params
        view.updateFrame(metrics.width.toFloat(), metrics.height.toFloat(), scaleImage)
    }

    fun setBackgroundColor(color: ComposeColor) {
        backgroundColor = color
        setBackgroundColor(if (backgroundShader == null) backgroundColor.toArgb() else Color.TRANSPARENT)
        invalidate()
    }

    fun setBackgroundShader(shader: ((Float, Float) -> Shader)?) {
        backgroundShader = shader
        setBackgroundColor(backgroundColor)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        backgroundShader?.let {
            drawBackgroundGradient(
                canvas,
                width.toFloat(),
                height.toFloat(),
                it
            )
        }
    }

    private fun drawBackgroundGradient(
        canvas: Canvas,
        width: Float,
        height: Float,
        factory: (Float, Float) -> Shader,
        behind: Boolean = false
    ) {
        canvas.drawRect(
            0f,
            0f,
            width,
            height,
            Paint(Paint.DITHER_FLAG).apply {
                shader = factory(width, height)
                if (behind) xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OVER)
            }
        )
    }

    fun setOnItemTapListener(listener: ((index: Int) -> Unit)?) {
        onItemTapListener = listener
    }

    fun setStateListeners(
        layoutId: String,
        onStateReady: ((CollageState) -> Unit)?,
        onUserStateChange: ((CollageState, CollageState, Pair<Int, Int>?) -> Unit)?
    ) {
        this.layoutId = layoutId
        onStateReadyListener = onStateReady
        onUserStateChangeListener = onUserStateChange
    }

    fun snapshotState(): CollageState = CollageState(
        layoutId = layoutId,
        images = mItemImageViews.map(FrameImageView::snapshotState),
        layoutParams = paramsManager?.snapshotValues()?.toList().orEmpty(),
        design = layoutDesign
    )

    fun restoreState(state: CollageState) {
        if (state.layoutId != layoutId) return
        if (activeHandle != null) {
            interactionStartState = null
            finishHandleDrag()
        }
        isRestoringState = true
        paramsManager?.takeIf { it.snapshotValues().toList() != state.layoutParams }
            ?.restoreValues(state.layoutParams)
        var restored = true
        state.images.forEach { imageState ->
            val imageRestored = mItemImageViews
                .firstOrNull { it.photoItem.index == imageState.index }
                ?.restoreState(imageState) != false
            restored = restored && imageRestored
        }
        if (restored) {
            finishStateRestoration()
        }
    }

    private fun beginUserInteraction() {
        if (interactionStartState == null) {
            interactionStartState = snapshotState()
        }
    }

    private fun finishUserInteraction() {
        val before = interactionStartState ?: return
        interactionStartState = null
        dispatchUserStateChange(before)
    }

    private fun dispatchUserStateChange(
        before: CollageState,
        swappedImages: Pair<Int, Int>? = null
    ) {
        val after = snapshotState()
        if (before != after || swappedImages != null) {
            onUserStateChangeListener?.invoke(before, after, swappedImages)
        }
        onStateReadyListener?.invoke(after)
    }

    fun setSpace(space: Float, corner: Float) {
        val effectiveSpace = if (transitionsEnabled) 0f else space
        val geometryChanged = appliedSpace != effectiveSpace || lastCorner != corner
        val previousStyles = lastSlotStyles
        appliedSpace = effectiveSpace
        lastSpace = space
        lastCorner = corner
        lastSlotStyles = slotStyles
        var outlinesChanged = geometryChanged
        for (img in mItemImageViews) {
            val index = img.photoItem.index
            val style = slotStyles.getOrNull(index) ?: CollageSlotStyle()
            img.setStyle(style)
            img.setBorderShader(slotBorderShaders.getOrNull(index))
            img.outerPadding = 0f
            if (geometryChanged || previousStyles.getOrNull(index)?.cornerRadius != style.cornerRadius) {
                img.setSpace(effectiveSpace, corner)
                outlinesChanged = true
            }
        }
        if (outlinesChanged) invalidateTransitionMasks()
        invalidate()
    }

    fun setHandleDrawable(drawable: Drawable?) {
        handleDrawable = drawable ?: createDefaultHandleDrawable()
        invalidate()
    }

    fun updateImages(images: List<Uri>) {
        val minSize = min(images.size, mPhotoItems.size)
        for (i in 0 until minSize) {
            val newUri = images[i]
            val item = mPhotoItems[i]
            val oldUri = item.imagePath
            val changed = (oldUri?.toString() ?: "") != (newUri.toString())
            if (changed) {
                item.imagePath = newUri
                if (i < mItemImageViews.size) {
                    mItemImageViews[i].reloadImageFromPhotoItem()
                }
            }
        }
    }

    private fun createDefaultHandleDrawable(): Drawable {
        val diameterPx = 72 // equals previous 36px radius circle
        return GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.rgb(255, 165, 0))
            setSize(diameterPx, diameterPx)
        }
    }

    private fun addPhotoItemView(
        item: PhotoItem,
        space: Float,
        corner: Float
    ): FrameImageView {
        val imageView = FrameImageView(
            context = context,
            photoItem = item,
            maxImageZoom = maxImageZoom,
            previewSize = collagePreviewSize(
                imageCount = mPhotoItems.size,
                relativeArea = item.bound.width() * item.bound.height() /
                        mPhotoItems.sumOf { (it.bound.width() * it.bound.height()).toDouble() }
                            .toFloat(),
                lowMemory = isNotLargeThan1Gb
            )
        )
        val metrics = computeFrameMetrics(item.bound)
        imageView.setRotationEnabled(!disableRotation)
        imageView.setSnapToBordersEnabled(enableSnapToBorders)
        imageView.init(metrics.width.toFloat(), metrics.height.toFloat(), space, corner)
        imageView.setOnImageClickListener(this)
        val params = LayoutParams(metrics.width, metrics.height)
        params.leftMargin = metrics.leftMargin
        params.topMargin = metrics.topMargin
        imageView.originalLayoutParams = params
        addView(imageView, params)
        return imageView
    }

    internal val hasValidDimensions: Boolean
        get() = mViewWidth > 0 && mViewHeight > 0

    suspend fun outputDimensions(outputScaleRatio: Float): Pair<Int, Int> {
        if (!hasValidDimensions) return 0 to 0
        val sourceMaxDimension = mItemImageViews.maxOfOrNull { view ->
            view.photoItem.imagePath?.let { uri ->
                sourceDimensions[uri] ?: ImageDecoder.sourceMaxDimension(context, uri)
                    .also { size ->
                        if (size > 0) sourceDimensions[uri] = size
                    }
            } ?: 0
        }?.takeIf { it > 0 } ?: mItemImageViews.maxOfOrNull { view ->
            max(view.image?.width ?: 0, view.image?.height ?: 0)
        }?.takeIf { it > 0 } ?: 1600
        return collageOutputDimensions(
            sourceSize = sourceMaxDimension,
            aspectRatio = outputAspectRatio,
            scale = outputScaleRatio,
            maxPixels = Runtime.getRuntime().maxMemory() / 16
        )
    }

    suspend fun createImage(outputScaleRatio: Float): Bitmap {
        mItemImageViews.forEach(FrameImageView::finishTransform)
        val (outputWidth, outputHeight) = outputDimensions(outputScaleRatio)
        val decorationScale =
            min(outputWidth, outputHeight).toFloat() / min(mViewWidth, mViewHeight)
        val effect = transition.takeIf { transitionsEnabled }
        val widthPercent = transitionWidth
        val styles =
            mItemImageViews.map { slotStyles.getOrNull(it.photoItem.index) ?: CollageSlotStyle() }
        val frames = mItemImageViews.mapNotNull { view ->
            val (left, top, width, height) = computeFrameMetrics(
                view.photoItem.bound, outputWidth, outputHeight,
                min(outerPadding * 2 * decorationScale, min(outputWidth, outputHeight) * .24f)
            )
            view.prepareOutputImage(
                width.toFloat(), height.toFloat(), decorationScale, includeEmpty = effect != null
            )?.let {
                OutputFrame(
                    left = left,
                    top = top,
                    width = width,
                    height = height,
                    sourceSize = sourceDimensions[view.photoItem.imagePath]
                        ?: max(outputWidth, outputHeight),
                    image = it
                )
            }
        }
        val color = backgroundColor.toArgb()
        val shader = backgroundShader
        var rendered: Bitmap? = null
        try {
            return withContext(Dispatchers.Default) {
                val output = createBitmap(outputWidth, outputHeight).also { rendered = it }
                val canvas = Canvas(output)
                if (effect != null && frames.size > 1) {
                    val masks = CollageTransitionMasks(
                        outputWidth, outputHeight,
                        frames.map {
                            it.image.outline(it.width, it.height).apply {
                                offset(it.left.toFloat(), it.top.toFloat())
                            }
                        },
                        widthPercent, effect, slotStyles = styles
                    )
                    try {
                        frames.forEachIndexed { index, frame ->
                            currentCoroutineContext().ensureActive()
                            masks.masks[index]?.let {
                                frame.image.draw(
                                    canvas, frame.sourceSize, it,
                                    frame.left.toFloat(), frame.top.toFloat()
                                )
                            }
                        }
                        masks.finish(output)
                    } finally {
                        masks.release()
                    }
                    frames.forEach { frame ->
                        canvas.withTranslation(frame.left.toFloat(), frame.top.toFloat()) {
                            frame.image.drawBorder(this)
                        }
                    }
                    frames.asReversed().forEach { frame ->
                        canvas.withTranslation(frame.left.toFloat(), frame.top.toFloat()) {
                            frame.image.drawShadow(this, behind = true)
                        }
                    }
                    if (shader == null) {
                        canvas.drawColor(color, PorterDuff.Mode.DST_OVER)
                    } else {
                        drawBackgroundGradient(
                            canvas,
                            outputWidth.toFloat(),
                            outputHeight.toFloat(),
                            shader,
                            behind = true
                        )
                    }
                    return@withContext output
                }
                if (shader == null) {
                    canvas.drawColor(color)
                } else {
                    drawBackgroundGradient(
                        canvas,
                        outputWidth.toFloat(),
                        outputHeight.toFloat(),
                        shader
                    )
                }
                for ((left1, top1, _, _, _, image) in frames) {
                    currentCoroutineContext().ensureActive()
                    canvas.withTranslation(left1.toFloat(), top1.toFloat()) {
                        image.drawShadow(this)
                    }
                }
                for ((left1, top1, width1, height1, sourceSize, image) in frames) {
                    currentCoroutineContext().ensureActive()
                    val save = canvas.save()
                    try {
                        canvas.translate(left1.toFloat(), top1.toFloat())
                        canvas.clipRect(0, 0, width1, height1)
                        image.draw(canvas, sourceSize)
                    } finally {
                        canvas.restoreToCount(save)
                    }
                }
                output
            }
        } catch (throwable: Throwable) {
            rendered?.recycle()
            throw throwable
        }
    }

    private data class OutputFrame(
        val left: Int,
        val top: Int,
        val width: Int,
        val height: Int,
        val sourceSize: Int,
        val image: FrameImageRender
    )

    override fun onLongClickImage(view: FrameImageView) {
        startImageDrag(view, touchX, touchY)
    }

    fun startImageDragAt(x: Float, y: Float) {
        imageAt(x, y)?.let { startImageDrag(it, x, y) }
    }

    private fun startImageDrag(source: FrameImageView, x: Float, y: Float) {
        if (draggingFrame || mPhotoItems.size < 2 ||
            source.image == null || !source.isStateReady()
        ) return
        source.finishTransform()
        imageDrag = ImageDrag(source, x, y, snapshotState())
        animateSelection()
        hideTransitionForDrag()
        updateOutlineAnimation()
        parent?.requestDisallowInterceptTouchEvent(true)
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        source.translationZ = 12f * resources.displayMetrics.density
        source.animate().scaleX(1.04f).scaleY(1.04f).alpha(0.92f)
            .setDuration(140L).setInterpolator(DecelerateInterpolator()).start()
        invalidate()
    }

    fun moveImageDrag(x: Float, y: Float) {
        val drag = imageDrag?.takeUnless { it.settling } ?: return
        drag.source.translationX = x - drag.startX
        drag.source.translationY = y - drag.startY
        val target =
            imageAt(x, y)?.takeIf { it !== drag.source && it.image != null && it.isStateReady() }
        if (drag.target !== target) {
            drag.target?.animate()?.alpha(1f)?.setDuration(120L)?.start()
            drag.target = target
            target?.animate()?.alpha(0.55f)?.setDuration(120L)?.start()
        }
    }

    fun finishImageDrag(cancelled: Boolean = false) {
        val drag = imageDrag?.takeUnless { it.settling } ?: return
        drag.settling = true
        parent?.requestDisallowInterceptTouchEvent(false)
        val source = drag.source
        val target = drag.target.takeUnless { cancelled }
        if (target == null) {
            drag.target?.animate()?.alpha(1f)?.setDuration(120L)?.start()
            source.animate()
                .translationX(0f).translationY(0f)
                .scaleX(1f).scaleY(1f).alpha(1f)
                .setDuration(200L).setInterpolator(DecelerateInterpolator())
                .withEndAction { if (imageDrag === drag) resetImageDrag(animate = true) }
                .start()
            return
        }

        val targetAlpha = target.alpha
        resetImageDrag(animate = true, swapped = true)
        target.swapImage(source)
        val sourceIndex = source.photoItem.index
        val targetIndex = target.photoItem.index
        slotStyles = List(mItemImageViews.size) { index ->
            slotStyles.getOrNull(if (index == sourceIndex) targetIndex else if (index == targetIndex) sourceIndex else index)
                ?: CollageSlotStyle()
        }
        slotBorderShaders = List(mItemImageViews.size) { index ->
            slotBorderShaders.getOrNull(if (index == sourceIndex) targetIndex else if (index == targetIndex) sourceIndex else index)
        }
        target.alpha = targetAlpha
        target.animate().alpha(1f).setDuration(220L).start()
        when (selectedItemIndex) {
            source.photoItem.index -> onSingleTapImage(target)
            target.photoItem.index -> onSingleTapImage(source)
        }
        dispatchUserStateChange(drag.before, sourceIndex to targetIndex)
    }

    private fun resetImageDrag(animate: Boolean = false, swapped: Boolean = false) {
        val drag = imageDrag ?: return
        imageDrag = null
        animateSelection()
        if (swapped) invalidateTransitionMasks()
        if (animate) {
            restoreTransitionAfterDrag()
        } else {
            transitionAnimator?.cancel()
            fadeInNextPreview = false
            transitionOpacity = 1f
        }
        updateOutlineAnimation()
        listOfNotNull(drag.source, drag.target).forEach {
            it.animate().withEndAction(null).cancel()
            it.translationX = 0f
            it.translationY = 0f
            it.translationZ = 0f
            it.scaleX = 1f
            it.scaleY = 1f
            it.alpha = 1f
        }
        parent?.requestDisallowInterceptTouchEvent(false)
        invalidate()
    }

    private fun imageAt(x: Float, y: Float): FrameImageView? =
        mItemImageViews.asReversed().firstOrNull {
            it.isSelected(x - it.left, y - it.top)
        }

    override fun onDoubleClickImage(view: FrameImageView) {

    }

    fun clearSelection() {
        selectedItemIndex = null
        animateSelection()
        finishHandleDrag()
        onItemTapListener?.invoke(-1)
        updateOutlineAnimation()
        invalidate()
    }

    fun selectImageAt(x: Float, y: Float) {
        imageAt(x, y)?.let(::onSingleTapImage)
    }

    override fun onSingleTapImage(view: FrameImageView) {
        if (selectedItemIndex == view.photoItem.index) {
            clearSelection()
        } else {
            onItemTapListener?.invoke(view.photoItem.index)
            selectedItemIndex = view.photoItem.index
            animateSelection()
            updateOutlineAnimation()
            requestFocus()
            invalidate()
        }
    }

    override fun onImageTransformStart() {
        transformingImage = true
        beginUserInteraction()
    }

    override fun onImageTransformEnd() {
        if (mItemImageViews.any { it.isTransforming }) return
        transformingImage = false
        if (quickTransitionPreview && !adjustingTransitionWidth) invalidateTransitionMasks()
        if (panScene != null) {
            transitionNeedsRedraw = true
            invalidate()
        }
        finishUserInteraction()
    }

    override fun onImageStateReady() {
        if (imagesReady && interactionStartState == null) {
            onImagesLoaded?.invoke()
            if (isRestoringState) {
                finishStateRestoration()
            } else {
                onStateReadyListener?.invoke(snapshotState())
            }
        }
    }

    private fun finishStateRestoration() {
        isRestoringState = false
        onStateReadyListener?.invoke(snapshotState())
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        updateOutlineAnimation()
        if (!hasWindowFocus) {
            resetImageDrag(animate = true)
            // Clear selection when window focus is lost
            if (selectedItemIndex != null) {
                clearSelection()
            }
        }
    }

    override fun onFocusChanged(
        gainFocus: Boolean,
        direction: Int,
        previouslyFocusedRect: Rect?
    ) {
        super.onFocusChanged(gainFocus, direction, previouslyFocusedRect)
        if (!gainFocus) {
            // Clear selection when view focus is lost
            if (selectedItemIndex != null) {
                clearSelection()
            }
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        invalidateTransitionMasks()
        transitionPreview = null
    }

    private fun clearTransitionPreview() {
        invalidateTransitionMasks()
        transitionPreview = null
        transitionAnimator?.cancel()
        transitionAnimator = null
        transitionOpacity = 1f
        fadeInNextPreview = false
    }

    private fun hideTransitionForDrag() {
        fadeInNextPreview = false
        fadeTransitionTo(0f)
    }

    private fun restoreTransitionAfterDrag() {
        fadeInNextPreview = transitionsEnabled && (transitionNeedsRedraw || renderingTransition ||
                mItemImageViews.any { it.transitionImageChanged })
        if (fadeInNextPreview) {
            transitionNeedsRedraw = true
            invalidate()
        } else {
            fadeTransitionTo(1f)
        }
    }

    private fun fadeTransitionTo(opacity: Float) {
        transitionAnimator?.cancel()
        transitionAnimator = null
        if (!isAttachedToWindow || !transitionsEnabled) {
            transitionOpacity = opacity
        } else if (transitionOpacity != opacity) {
            transitionAnimator = ValueAnimator.ofFloat(transitionOpacity, opacity).apply {
                duration = if (opacity == 0f) 160L else 220L
                interpolator = DecelerateInterpolator()
                addUpdateListener {
                    transitionOpacity = it.animatedValue as Float
                    invalidate()
                }
                start()
            }
        }
    }

    private data class TransitionFrame(
        val bitmap: Bitmap,
        val masks: CollageTransitionMasks,
        val panOverlay: Bitmap?
    )

    private fun updateTransitionPreview(canDrawPan: Boolean) {
        if (renderingTransition || !transitionNeedsRedraw &&
            mItemImageViews.none { it.transitionImageChanged }
        ) return
        val quick =
            isAttachedToWindow && (adjustingTransitionWidth || transformingImage && !canDrawPan)
        if (quick != quickTransitionPreview) {
            quickTransitionPreview = quick
            invalidateTransitionMasks()
        }
        val scale = if (quick) min(1f, 480f / max(width, height)) else 1f
        val w = (width * scale).roundToInt().coerceAtLeast(1)
        val h = (height * scale).roundToInt().coerceAtLeast(1)
        val sx = w.toFloat() / width
        val sy = h.toFloat() / height
        val scaleMatrix = Matrix().apply { setScale(sx, sy) }
        val cachedMasks = transitionMasks
        transitionMasks = null
        val paths = if (cachedMasks != null) emptyList() else mItemImageViews.map { view ->
            view.transitionOutline(view.left, view.top).apply { if (quick) transform(scaleMatrix) }
        }
        val images = mItemImageViews.map { it.transitionImage(sx, sy) }
        val styles =
            mItemImageViews.map { slotStyles.getOrNull(it.photoItem.index) ?: CollageSlotStyle() }
        val effect = transition
        val strength = transitionWidth
        val revision = maskRevision
        val scene = sceneRevision
        transitionNeedsRedraw = false

        fun render(): TransitionFrame {
            val masks = cachedMasks ?: CollageTransitionMasks(
                w, h, paths, strength, effect, quickPreview = quick, slotStyles = styles
            )
            var output: Bitmap? = null
            try {
                val bitmap = createBitmap(w, h).also { output = it }
                val canvas = Canvas(bitmap)
                images.forEachIndexed { index, image ->
                    masks.masks[index]?.let { image?.draw(canvas, it) }
                }
                val overlay = masks.finish(bitmap, cachePanOverlay = canDrawPan && !quick)
                return TransitionFrame(bitmap, masks, overlay)
            } catch (throwable: Throwable) {
                output?.recycle()
                masks.release()
                throw throwable
            }
        }

        fun apply(frame: TransitionFrame) {
            val (bitmap, masks, overlay) = frame
            if (revision == maskRevision) transitionMasks = masks else masks.release()
            // During a drag, show each completed sample and start the next at the latest width.
            val imagesChanged = mItemImageViews.any {
                if (transformingImage && !fadeInNextPreview) it.transitionSourceChanged
                else it.transitionImageChanged
            }
            if (canRefreshTransition && scene == sceneRevision && !imagesChanged &&
                (revision == maskRevision || !fadeInNextPreview && quick && adjustingTransitionWidth)
            ) {
                transitionPreview = bitmap
                panOverlay = overlay
                panScene = null
                if (fadeInNextPreview) {
                    fadeInNextPreview = false
                    fadeTransitionTo(1f)
                }
            } else {
                transitionNeedsRedraw = true
                bitmap.recycle()
                overlay?.recycle()
            }
        }

        if (isAttachedToWindow) {
            renderingTransition = true
            CoroutineScope(Dispatchers.Main.immediate).launch {
                try {
                    apply(withContext(Dispatchers.Default) { render() })
                } finally {
                    renderingTransition = false
                    invalidate()
                }
            }
        } else {
            apply(render())
        }
    }

    @RequiresApi(29)
    private class PanScene(
        val moving: FrameImageView,
        private val masks: CollageTransitionMasks,
        private val movingMask: CollageTransitionMask,
        views: List<FrameImageView>,
        private val preview: Bitmap,
        private val overlay: Bitmap?
    ) {
        private val bounds = Rect(0, 0, preview.width, preview.height)
        private val dirty = Rect().apply {
            movingMask.bounds.roundOut(this)
            inset(-1, -1)
            if (!intersect(bounds)) setEmpty()
        }
        private val overlayPaint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
        }
        private val backdrop = if (dirty.isEmpty) null else RenderNode("Collage photos").apply {
            setPosition(dirty.left, dirty.top, dirty.right, dirty.bottom)
            setUseCompositingLayer(true, null)
            val canvas = beginRecording()
            try {
                canvas.translate(-dirty.left.toFloat(), -dirty.top.toFloat())
                val patch = RectF(dirty)
                views.forEachIndexed { i, view ->
                    val mask = masks.masks[i]
                    if (view !== moving && mask != null && RectF.intersects(mask.bounds, patch)) {
                        view.currentTransitionImage()?.draw(canvas, mask)
                    }
                }
            } finally {
                endRecording()
            }
        }

        fun draw(canvas: Canvas) {
            canvas.withSave {
                canvas.clipOutRect(dirty)
                canvas.drawBitmap(preview, null, bounds, null)
            }

            val neighbors = backdrop ?: return
            canvas.withClip(dirty) {
                val layer = saveLayer(null, null)
                drawRenderNode(neighbors)
                moving.currentTransitionImage()?.draw(this, movingMask)
                overlay?.let { drawBitmap(it, null, bounds, overlayPaint) }
                masks.clipOutline(this)
                restoreToCount(layer)
            }
        }
    }

    @RequiresApi(29)
    private fun currentPanScene(): PanScene? {
        if (adjustingTransitionWidth || quickTransitionPreview || draggingFrame || transitionOpacity != 1f) {
            panScene = null
            return null
        }
        if (!transformingImage) return panScene
        val index = mItemImageViews.indexOfFirst { it.isTransforming }
        val moving = mItemImageViews.getOrNull(index) ?: return null
        if (mItemImageViews.any { it !== moving && it.transitionImageChanged } || moving.transitionSourceChanged) {
            panScene = null
            return null
        }
        panScene?.takeIf { it.moving === moving }?.let { return it }
        val masks = transitionMasks ?: return null
        val mask = masks.masks[index] ?: return null
        val preview = transitionPreview ?: return null
        if (!moving.transitionImageChanged || transitionNeedsRedraw) return null
        return PanScene(moving, masks, mask, mItemImageViews, preview, panOverlay).also {
            panScene = it
        }
    }

    private fun drawTransitionPreview(canvas: Canvas) {
        val canDrawPan = Build.VERSION.SDK_INT >= 29 && canvas.isHardwareAccelerated
        val live = if (Build.VERSION.SDK_INT >= 29 && canDrawPan) currentPanScene() else null
        if (canRefreshTransition && (live == null || !transformingImage)) updateTransitionPreview(
            canDrawPan
        )
        val preview = transitionPreview
        if (Build.VERSION.SDK_INT >= 29 && live != null) {
            live.draw(canvas)
        } else {
            if (preview == null || transitionOpacity < 1f) super.dispatchDraw(canvas)
            if (preview == null || transitionOpacity <= 0f) return
            transitionPaint.alpha = (255 * transitionOpacity).roundToInt()
            previewBounds.set(0, 0, width, height)
            canvas.drawBitmap(preview, null, previewBounds, transitionPaint)
        }
        if (!draggingFrame) mItemImageViews.forEach { it.drawTransitionBorder(canvas) }
    }

    override fun dispatchDraw(canvas: Canvas) {
        mItemImageViews.forEach { it.drawShadow(canvas) }
        imageDrag?.source?.let { drawOutline(canvas, it, selected = false) }
        if (transitionsEnabled && width > 0 && height > 0) {
            drawTransitionPreview(canvas)
        } else {
            super.dispatchDraw(canvas)
        }
        mItemImageViews.forEachIndexed { index, view ->
            val alpha = selectionAlpha[index]
            if (alpha > 0f) drawSelection(canvas, view, alpha)
        }
        imageDrag?.target?.let { drawOutline(canvas, it, selected = true) }
    }

    private fun drawSelection(canvas: Canvas, view: FrameImageView, alpha: Float) {
        drawOutline(canvas, view, selected = true, alpha = alpha)
        val drawable = handleDrawable ?: return
        val diameter = handleDiameter()
        val half = (diameter / 2f).toInt()
        drawable.setBounds(-half, -half, half, half)
        val originalAlpha = drawable.alpha
        drawable.alpha = (originalAlpha * alpha).roundToInt()
        handlesFor(view.photoItem.index).forEach { (handle, bounds) ->
            canvas.withTranslation(bounds.centerX, bounds.centerY) {
                canvas.rotate(handle.getAngle() + 90f)
                val scale = bounds.diameter / diameter * (.85f + .15f * alpha)
                canvas.scale(scale, scale)
                drawable.draw(canvas)
            }
        }
        drawable.alpha = originalAlpha
    }

    private fun handleDiameter(): Float = handleDrawable?.let {
        max(it.intrinsicWidth, it.intrinsicHeight).takeIf { size -> size > 0 }?.toFloat()
    } ?: 72f

    private fun handlesFor(index: Int): List<Pair<Handle, CollageHandleBounds>> {
        val manager = paramsManager ?: return emptyList()
        val handles = manager.getHandles(index)
        val positions = handles.map { handle ->
            val point = handle.draggablePoint(manager)
            (framePadding + (mViewWidth - framePadding * 2) * point.x) to
                    (framePadding + (mViewHeight - framePadding * 2) * point.y)
        }
        return handles.zip(
            collageHandleBounds(
                positions = positions,
                diameter = handleDiameter(),
                touchRadius = 24f * resources.displayMetrics.density,
                scale = canvasScale
            )
        )
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        touchX = event.x
        touchY = event.y
        imageDrag?.let { drag ->
            if (!drag.settling) {
                when (event.actionMasked) {
                    MotionEvent.ACTION_MOVE -> moveImageDrag(event.x, event.y)
                    MotionEvent.ACTION_UP -> finishImageDrag()
                    MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_POINTER_DOWN ->
                        finishImageDrag(cancelled = true)
                }
            }
            return true
        }
        if (activeHandle != null || event.actionMasked == MotionEvent.ACTION_DOWN) {
            if (onTouchEvent(event)) return true
        }
        return super.dispatchTouchEvent(event)
    }

    fun startHandleDragAt(x: Float, y: Float): Boolean {
        if (draggingFrame) return false
        val index = selectedItemIndex ?: return false
        val nearest = handlesFor(index).filter { (_, bounds) ->
            kotlin.math.hypot(x - bounds.centerX, y - bounds.centerY) <= bounds.touchRadius
        }.minByOrNull { (_, bounds) ->
            kotlin.math.hypot(x - bounds.centerX, y - bounds.centerY)
        } ?: return false
        mItemImageViews.forEach(FrameImageView::finishTransform)
        activeHandle = nearest.first
        hideTransitionForDrag()
        handleTouchOffset.set(x - nearest.second.centerX, y - nearest.second.centerY)
        parent?.requestDisallowInterceptTouchEvent(true)
        beginUserInteraction()
        return true
    }

    fun moveHandleDrag(x: Float, y: Float) {
        val handle = activeHandle ?: return
        val manager = paramsManager ?: return
        val nx = ((x - handleTouchOffset.x - framePadding) / (mViewWidth - framePadding * 2))
            .coerceIn(0f, 1f)
        val ny = ((y - handleTouchOffset.y - framePadding) / (mViewHeight - framePadding * 2))
            .coerceIn(0f, 1f)
        handle.tryDrag(PointF(nx, ny), manager) ?: return
        invalidate()
    }

    fun finishHandleDrag() {
        if (activeHandle == null) return
        activeHandle = null
        parent?.requestDisallowInterceptTouchEvent(false)
        restoreTransitionAfterDrag()
        finishUserInteraction()
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
            if (startHandleDragAt(event.x, event.y)) return true
        } else if (activeHandle != null) {
            when (event.actionMasked) {
                MotionEvent.ACTION_MOVE -> moveHandleDrag(event.x, event.y)
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_POINTER_DOWN ->
                    finishHandleDrag()
            }
            return true
        }
        return super.onTouchEvent(event)
    }

    private fun getMemoryInfo(): MemoryInfo = MemoryInfo().apply {
        context.getSystemService<ActivityManager>()?.getMemoryInfo(this)
    }

}