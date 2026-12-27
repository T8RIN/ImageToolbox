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

package com.t8rin.imagetoolbox.feature.video_tools.domain.model

import com.t8rin.imagetoolbox.core.domain.model.DomainAspectRatio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoSequenceTest {

    private val portrait = VideoInfo(1080, 1920, 1000)
    private val photo = VideoInfo(4000, 3000, 3000, isImage = true)
    private val clips = listOf(VideoClip(portrait, "clip"), VideoClip(photo, "photo", 800))

    @Test
    fun automaticSizeFollowsTheFirstClipAfterReordering() {
        val original = VideoParams.Merge(clips = clips)
        val reversed = original.copy(clips = clips.reversed())
        assertEquals(1080 to 1920, original.outputSize(portrait))
        assertEquals(1920 to 1440, reversed.outputSize(portrait))
        assertEquals(1800L, reversed.durationMs)
        assertEquals(640 to 1440, reversed.copy(width = 640).outputSize(portrait))
        assertEquals(640 to 480, reversed.copy(width = 640, height = 480).outputSize(portrait))
    }

    @Test
    fun removingAShortClipExtendsTheCollageAndRestoresSingleVideoPlayback() {
        val shorter = VideoClip(portrait.copy(durationMs = 200), "short")
        val collage = VideoParams.Collage(clips = listOf(clips.first(), shorter))
        assertTrue(collage.multiVideo)
        assertEquals(200L, collage.durationMs)
        val single = collage.copy(clips = collage.clips.dropLast(1))
        assertFalse(single.multiVideo)
        assertEquals(1000L, single.durationMs)
    }

    @Test
    fun restartingAtTheEndKeepsOneDecodableFrameFromBothVideos() {
        val fast = portrait.copy(durationMs = 4000, fps = 30f)
        val slow = portrait.copy(durationMs = 4000, fps = 18f)
        val pair = listOf(VideoClip(fast, "first"), VideoClip(slow, "second"))
        val collage = VideoParams.Collage(clips = pair)
        assertEquals(3944L, collage.previewStartMs(fast, 3999, collage.durationMs))
        assertEquals(1500L, collage.previewStartMs(fast, 1500, collage.durationMs))
        val end = collage.copy(clips = pair + VideoClip(slow, "short", 56))
        assertEquals(0L, end.previewStartMs(fast, 55, end.durationMs))
        assertEquals(3999L, VideoParams.Trim().previewStartMs(fast, 3999, 4000))
    }

    @Test
    fun createVideoOnlyOverlapsEnabledJoinsAndKeepsTheSoundtrackInBounds() {
        val original = VideoParams.Merge(
            clips = clips,
            soundtrack = VideoParams.ReplaceAudio(audio = "music", offsetMs = 1700)
        )
        assertFalse(original.multiVideo)
        assertEquals(1800L, original.durationMs)
        assertEquals(500L..1500L, original.timeline.previewRange(0))

        val mixed = original.withTransition(
            after = "clip",
            transform = { copy(type = VideoTransition.Type.PushUp) }
        )
        assertTrue(mixed.multiVideo)
        assertEquals(1300L, mixed.durationMs)
        assertEquals(1299L, mixed.soundtrack.offsetMs)
        assertEquals(500L..1299L, mixed.timeline.previewRange(0))
        val disabled = mixed.withTransition(
            after = "clip",
            transform = { copy(type = VideoTransition.Type.None) }
        )
        assertFalse(disabled.multiVideo)
        assertEquals(original.durationMs, disabled.durationMs)
        val single = mixed.withClips(clips.drop(1))
        assertFalse(single.multiVideo)
        assertTrue(single.overrides.isEmpty())
        assertEquals(799L, single.soundtrack.offsetMs)
    }

    @Test
    fun threeSecondTransitionCanFillAnEntireClip() {
        val params = VideoParams.Merge(
            clips = listOf(VideoClip(portrait.copy(durationMs = 3000), "first"), clips.last()),
            transition = VideoTransition(VideoTransition.Type.PushLeft, durationMs = 3000)
        )
        assertEquals(3000, params.timeline.overlap(0))
        assertEquals(3000L, params.durationMs)
        assertEquals(1 to 0L, params.playlist?.positionAt(0))
        assertEquals(0L..2999L, params.timeline.previewRange(0))
    }

    @Test
    fun playbackEntersEachVideoOnceAfterAnImageOrGap() {
        val transition = VideoTransition(VideoTransition.Type.PushLeft, durationMs = 500)
        val mixed = VideoParams.Merge(clips = clips.reversed(), transition = transition)
        val timeline = mixed.timeline
        assertEquals(300L, timeline.videoStartBetween(278, 312))
        assertNull(timeline.videoStartBetween(300, 337))
        assertNull(timeline.videoStartBetween(450, 200))

        val third = VideoClip(portrait, "last")
        val sequence = mixed.copy(clips = clips + third)
        assertNull(sequence.timeline.videoStartBetween(490, 510))
        assertNull(sequence.timeline.videoStartBetween(990, 1020))
        val gap = sequence.copy(transition = transition.copy(durationMs = 300))
        assertEquals(1200L, gap.timeline.videoStartBetween(1199, 1210))
    }

    @Test
    fun aShortSlideCanCarryTwoFullTransitions() {
        val params = VideoParams.Merge(
            clips = listOf(VideoClip(photo, "a"), clips.last(), VideoClip(photo, "b")),
            transition = VideoTransition(VideoTransition.Type.Crossfade, durationMs = 3000)
        )
        assertEquals(6000L, params.timeline.clipDuration(1))
        assertEquals(6000L, params.durationMs)
        assertEquals(3000L..5999L, params.timeline.previewRange(1))
        assertEquals(800L, params.copy(transition = VideoTransition()).timeline.clipDuration(1))
    }

    @Test
    fun editingOneTransitionKeepsTheOtherDurationAndPreviewRange() {
        val params = VideoParams.Merge(
            clips = listOf(clips.first(), VideoClip(portrait, "middle", 8000), clips.last()),
            transition = VideoTransition(VideoTransition.Type.PushLeft, durationMs = 500)
        )
        val longer = params.withTransition(after = "middle", transform = { copy(durationMs = 3000) })
        assertEquals(5000, longer.timeline.maximumDuration(1))
        assertEquals(500, longer.timeline.overlap(0))
        assertEquals(3000, longer.timeline.overlap(1))
        assertEquals(params.timeline.previewRange(0), longer.timeline.previewRange(0))
        assertEquals(5500L..8499L, longer.timeline.previewRange(1))
    }

    @Test
    fun transitionsNeverRequireThreeDecodersAtOnce() {
        val short = VideoClip(portrait, "middle", 301)
        val params = VideoParams.Merge(
            clips = listOf(clips.first(), short, clips.last()),
            transition = VideoTransition(VideoTransition.Type.Crossfade, durationMs = 1000)
        )
        val timeline = params.timeline
        assertEquals(listOf(0L, 850L, 1001L), timeline.playlist?.starts)
        assertEquals(VideoFade(0, 150), timeline.fade(0))
        assertEquals(VideoFade(150, 150), timeline.fade(1))
        assertEquals(VideoFade(150, 0), timeline.fade(2))
        assertEquals(1801L, params.durationMs)
        assertEquals(850L..1000L, timeline.previewRange(0))
        assertEquals(1001L..1651L, timeline.previewRange(1))
        val cut = params.copy(overrides = mapOf(short.uri to VideoTransition(durationMs = 0)))
        assertEquals(listOf(0L, 699L, 1000L), cut.timeline.playlist?.starts)
        assertEquals(VideoFade(301, 0), cut.timeline.fade(1))
        assertEquals(1800L, cut.durationMs)
    }

    @Test
    fun transitionFollowsItsClipWhenReorderedAndCanBeReset() {
        val short = VideoClip(portrait, "short", 300)
        val params = VideoParams.Merge(
            clips = clips + short,
            transition = VideoTransition(VideoTransition.Type.Crossfade)
        ).withTransition(
            after = "photo",
            transform = { copy(type = VideoTransition.Type.Zoom) }
        )
        assertEquals(300, params.timeline.overlap(1))
        assertEquals(500, params.overrides.getValue("photo").durationMs)
        val reordered = params.withClips(listOf(clips.last(), clips.first(), short))
        assertEquals(VideoTransition.Type.Zoom, reordered.timeline.cuts[0].type)
        assertEquals(500, reordered.timeline.overlap(0))
        assertEquals(VideoTransition.Type.Crossfade, reordered.timeline.cuts[1].type)
        val reset = reordered.withTransition(
            after = "photo",
            transform = { copy(type = VideoTransition.Type.Crossfade) }
        )
        assertTrue(reset.overrides.isEmpty())
        assertEquals(300, reset.timeline.overlap(1))
    }

    @Test
    fun framingKeepsTheLongSideAndOnlyRebuildsForCanvasChanges() {
        val original = VideoParams.Framing()
        assertEquals(1080 to 1920, original.outputSize(portrait))
        val landscape = original.copy(aspectRatio = DomainAspectRatio.Numeric(16f, 9f))
        assertEquals(1920 to 1080, landscape.outputSize(portrait))
        assertNotEquals(original.compositionKey, landscape.compositionKey)
        assertEquals(original.compositionKey, original.copy(padding = 20).compositionKey)
    }

    @Test
    fun holdTimeAffectsPlaybackOnlyAfterSelectingAFrame() {
        val empty = VideoParams.Freeze()
        val selected = empty.copy(image = "still")
        assertEquals(empty.compositionKey, empty.copy(durationMs = 500).compositionKey)
        assertNotEquals(empty.compositionKey, selected.compositionKey)
        assertNotEquals(selected.compositionKey, selected.copy(durationMs = 500).compositionKey)
    }

    @Test
    fun frameSelectionTracksTheOriginalVideoAfterChangingHoldTime() {
        val freeze = VideoParams.Freeze(positionMs = 350, durationMs = 200, image = "still")
        assertEquals(349L, freeze.sourcePosition(349))
        assertEquals(350L, freeze.sourcePosition(350))
        assertEquals(350L, freeze.sourcePosition(550))
        assertEquals(351L, freeze.sourcePosition(551))
        assertEquals(350L, freeze.copy(durationMs = 500).sourcePosition(551))
        assertEquals(551L, freeze.copy(image = null).sourcePosition(551))
    }
}