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

package com.t8rin.crop.advanced.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.t8rin.crop.advanced.view.AdvancedCropViewState

private const val MaxHistorySize = 50

@Stable
class AdvancedCropperState {
    class SavedState internal constructor(
        internal val snapshot: AdvancedCropSnapshot,
        internal val undoHistory: List<AdvancedCropSnapshot>,
        internal val redoHistory: List<AdvancedCropSnapshot>
    )

    private val _canUndo = mutableStateOf(false)
    val canUndo by _canUndo

    private val _canRedo = mutableStateOf(false)
    val canRedo by _canRedo

    private val _resetVersion = mutableIntStateOf(0)
    internal val resetVersion by _resetVersion

    private var imageKey: Any? = null
    private var attachmentKey: Any? = null
    private var captureSnapshot: (() -> AdvancedCropSnapshot?)? = null
    private var restoreSnapshot: ((AdvancedCropSnapshot) -> Unit)? = null
    private var pendingSnapshot: AdvancedCropSnapshot? = null
    private var currentSnapshot: AdvancedCropSnapshot? = null
    private var restoreCurrentSnapshotOnViewReady = false
    private var consumedResetVersion = 0
    private var stateToRestoreOnImageChange: SavedState? = null
    private val undoHistory = ArrayDeque<AdvancedCropSnapshot>()
    private val redoHistory = ArrayDeque<AdvancedCropSnapshot>()

    fun undo() {
        endTransformation()
        val current = currentSnapshot ?: captureSnapshot?.invoke() ?: return
        val previous = undoHistory.removeLastOrNull() ?: return

        redoHistory.addLast(current)
        redoHistory.trimToMaxSize()
        currentSnapshot = previous
        restoreSnapshot?.invoke(previous)
        updateAvailability()
    }

    fun redo() {
        endTransformation()
        val current = currentSnapshot ?: captureSnapshot?.invoke() ?: return
        val next = redoHistory.removeLastOrNull() ?: return

        undoHistory.addLast(current)
        undoHistory.trimToMaxSize()
        currentSnapshot = next
        restoreSnapshot?.invoke(next)
        updateAvailability()
    }

    fun beginTransformation() {
        stateToRestoreOnImageChange = null
        if (pendingSnapshot == null) {
            pendingSnapshot = captureSnapshot?.invoke()
        }
    }

    fun endTransformation(): Boolean {
        val before = pendingSnapshot ?: return false
        pendingSnapshot = null
        val after = captureSnapshot?.invoke() ?: return false
        currentSnapshot = after

        if (!before.hasSameStateAs(after)) {
            undoHistory.addLast(before)
            undoHistory.trimToMaxSize()
            redoHistory.clear()
            updateAvailability()
            return true
        }
        return false
    }

    fun discardPendingTransformation() {
        pendingSnapshot = null
    }

    fun saveState(): SavedState? = (captureSnapshot?.invoke() ?: currentSnapshot)?.let { snapshot ->
        SavedState(
            snapshot = snapshot,
            undoHistory = undoHistory.toList(),
            redoHistory = redoHistory.toList()
        )
    }

    fun restoreStateOnNextImageChange(savedState: SavedState) {
        stateToRestoreOnImageChange = savedState
    }

    fun discardStateRestore() {
        stateToRestoreOnImageChange = null
    }

    fun prepareForReattachment(attachmentKey: Any? = null) {
        if (attachmentKey != null && this.attachmentKey !== attachmentKey) return
        if (restoreCurrentSnapshotOnViewReady) return

        if (pendingSnapshot != null || currentSnapshot == null) {
            captureSnapshot?.invoke()?.let { currentSnapshot = it }
        }
        restoreCurrentSnapshotOnViewReady = currentSnapshot != null
    }

    internal fun attach(
        attachmentKey: Any,
        imageKey: Any?,
        captureSnapshot: () -> AdvancedCropSnapshot?,
        restoreSnapshot: (AdvancedCropSnapshot) -> Unit
    ) {
        val imageChanged = this.imageKey != imageKey
        if (!imageChanged && this.attachmentKey != null && this.attachmentKey !== attachmentKey) {
            // Capture the outgoing view only while a transformation is still pending. A
            // committed snapshot must not be replaced by a replacement view's temporary layout.
            if (pendingSnapshot != null || currentSnapshot == null) {
                this.captureSnapshot?.invoke()?.let { currentSnapshot = it }
            }
            restoreCurrentSnapshotOnViewReady = currentSnapshot != null
            pendingSnapshot = null
        }
        val stateToRestore = stateToRestoreOnImageChange
        if (imageChanged) {
            this.imageKey = imageKey
            pendingSnapshot = null
            currentSnapshot = stateToRestore?.snapshot
            restoreCurrentSnapshotOnViewReady = stateToRestore != null
            undoHistory.clear()
            undoHistory.addAll(stateToRestore?.undoHistory.orEmpty())
            redoHistory.clear()
            redoHistory.addAll(stateToRestore?.redoHistory.orEmpty())
            updateAvailability()
        }
        this.attachmentKey = attachmentKey
        this.captureSnapshot = captureSnapshot
        this.restoreSnapshot = restoreSnapshot
    }

    internal fun detach(attachmentKey: Any) {
        if (this.attachmentKey !== attachmentKey) return
        this.attachmentKey = null
        restoreCurrentSnapshotOnViewReady = currentSnapshot != null
        captureSnapshot = null
        restoreSnapshot = null
        pendingSnapshot = null
    }

    internal fun onViewReady() {
        if (restoreCurrentSnapshotOnViewReady) {
            currentSnapshot?.let { restoreSnapshot?.invoke(it) }
            restoreCurrentSnapshotOnViewReady = false
        } else if (currentSnapshot == null) {
            currentSnapshot = captureSnapshot?.invoke()
        }
    }

    fun clearHistory() {
        pendingSnapshot = null
        currentSnapshot = captureSnapshot?.invoke()
        stateToRestoreOnImageChange = null
        restoreCurrentSnapshotOnViewReady = false
        undoHistory.clear()
        redoHistory.clear()
        updateAvailability()
    }

    fun reset() {
        imageKey = null
        attachmentKey = null
        pendingSnapshot = null
        currentSnapshot = null
        stateToRestoreOnImageChange = null
        restoreCurrentSnapshotOnViewReady = false
        undoHistory.clear()
        redoHistory.clear()
        _resetVersion.intValue++
        updateAvailability()
    }

    internal fun consumeReset(): Boolean {
        if (consumedResetVersion == resetVersion) return false
        consumedResetVersion = resetVersion
        return true
    }

    private fun updateAvailability() {
        _canUndo.value = undoHistory.isNotEmpty()
        _canRedo.value = redoHistory.isNotEmpty()
    }

    private fun ArrayDeque<AdvancedCropSnapshot>.trimToMaxSize() {
        while (size > MaxHistorySize) removeFirst()
    }
}

@Composable
fun rememberAdvancedCropperState(): AdvancedCropperState = remember {
    AdvancedCropperState()
}

internal data class AdvancedCropSnapshot(
    val rotationAngle: Float,
    val sourceRotationDegrees: Int,
    val isFlippedHorizontally: Boolean,
    val viewState: AdvancedCropViewState?
) {
    fun hasSameStateAs(other: AdvancedCropSnapshot): Boolean {
        val hasSameViewState = viewState == null ||
                other.viewState == null ||
                viewState.hasSameStateAs(other.viewState)
        return rotationAngle == other.rotationAngle &&
                sourceRotationDegrees == other.sourceRotationDegrees &&
                isFlippedHorizontally == other.isFlippedHorizontally &&
                hasSameViewState
    }
}