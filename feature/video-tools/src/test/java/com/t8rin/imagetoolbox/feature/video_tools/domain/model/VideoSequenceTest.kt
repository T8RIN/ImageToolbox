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

    private val portrait = VideoInfo(
        width = 1080,
        height = 1920,
        durationMs = 1000
    )
    private val photo = VideoInfo(
        width = 4000,
        height = 3000,
        durationMs = 3000,
        isImage = true
    )
    private val clips = listOf(
        VideoClip(
            info = portrait,
            uri = "clip"
        ),
        VideoClip(
            info = photo,
            uri = "photo",
            durationMs = 800
        )
    )

    @Test
    fun automaticSizeFollowsTheFirstClipAfterReordering() {
        val original = VideoParams.Merge(clips = clips)
        val reversed = original.copy(clips = clips.reversed())
        assertEquals(1080 to 1920, original.outputSize(portrait))
        assertEquals(1920 to 1440, reversed.outputSize(portrait))
        assertEquals(1800L, reversed.durationMs)
        assertEquals(640 to 1440, reversed.copy(width = 640).outputSize(portrait))
        assertEquals(
            640 to 480,
            reversed.copy(
                width = 640,
                height = 480
            ).outputSize(portrait)
        )
    }

    @Test
    fun removingAShortClipExtendsTheCollageAndRestoresSingleVideoPlayback() {
        val shorter = VideoClip(
            info = portrait.copy(durationMs = 200),
            uri = "short"
        )
        val collage = VideoParams.Collage(clips = listOf(clips.first(), shorter))
        assertTrue(collage.multiVideo)
        assertEquals(200L, collage.durationMs)
        val single = collage.copy(clips = collage.clips.dropLast(1))
        assertFalse(single.multiVideo)
        assertEquals(1000L, single.durationMs)
    }

    @Test
    fun restartingAtTheEndKeepsOneDecodableFrameFromBothVideos() {
        val fast = portrait.copy(
            durationMs = 4000,
            fps = 30f
        )
        val slow = portrait.copy(
            durationMs = 4000,
            fps = 18f
        )
        val pair = listOf(
            VideoClip(
                info = fast,
                uri = "first"
            ),
            VideoClip(
                info = slow,
                uri = "second"
            )
        )
        val collage = VideoParams.Collage(clips = pair)
        assertEquals(
            3944L,
            collage.previewStartMs(
                info = fast,
                positionMs = 3999,
                durationMs = collage.durationMs
            )
        )
        assertEquals(
            1500L,
            collage.previewStartMs(
                info = fast,
                positionMs = 1500,
                durationMs = collage.durationMs
            )
        )
        val end = collage.copy(
            clips = pair + VideoClip(
                info = slow,
                uri = "short",
                durationMs = 56
            )
        )
        assertEquals(
            0L,
            end.previewStartMs(
                info = fast,
                positionMs = 55,
                durationMs = end.durationMs
            )
        )
        assertEquals(
            3999L,
            VideoParams.Trim().previewStartMs(
                info = fast,
                positionMs = 3999,
                durationMs = 4000
            )
        )
    }

    @Test
    fun createVideoOnlyOverlapsEnabledJoinsAndKeepsTheSoundtrackInBounds() {
        val original = VideoParams.Merge(
            clips = clips,
            soundtrack = VideoParams.ReplaceAudio(
                audio = "music",
                offsetMs = 1700
            )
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
            clips = listOf(
                VideoClip(
                    info = portrait.copy(durationMs = 3000),
                    uri = "first"
                ),
                clips.last()
            ),
            transition = VideoTransition(
                type = VideoTransition.Type.PushLeft,
                durationMs = 3000
            )
        )
        assertEquals(3000, params.timeline.overlap(0))
        assertEquals(3000L, params.durationMs)
        assertEquals(1 to 0L, params.playlist?.positionAt(0))
        assertEquals(0L..2999L, params.timeline.previewRange(0))
    }

    @Test
    fun playbackEntersEachVideoOnceAfterAnImageOrGap() {
        val transition = VideoTransition(
            type = VideoTransition.Type.PushLeft,
            durationMs = 500
        )
        val mixed = VideoParams.Merge(
            clips = clips.reversed(),
            transition = transition
        )
        val timeline = mixed.timeline
        assertEquals(
            300L,
            timeline.videoStartBetween(
                previousMs = 278,
                timeMs = 312
            )
        )
        assertNull(
            timeline.videoStartBetween(
                previousMs = 300,
                timeMs = 337
            )
        )
        assertNull(
            timeline.videoStartBetween(
                previousMs = 450,
                timeMs = 200
            )
        )

        val third = VideoClip(
            info = portrait,
            uri = "last"
        )
        val sequence = mixed.copy(clips = clips + third)
        assertNull(
            sequence.timeline.videoStartBetween(
                previousMs = 490,
                timeMs = 510
            )
        )
        assertNull(
            sequence.timeline.videoStartBetween(
                previousMs = 990,
                timeMs = 1020
            )
        )
        val gap = sequence.copy(transition = transition.copy(durationMs = 300))
        assertEquals(
            1200L,
            gap.timeline.videoStartBetween(
                previousMs = 1199,
                timeMs = 1210
            )
        )
    }

    @Test
    fun aShortSlideCanCarryTwoFullTransitions() {
        val params = VideoParams.Merge(
            clips = listOf(
                VideoClip(
                    info = photo,
                    uri = "a"
                ),
                clips.last(),
                VideoClip(
                    info = photo,
                    uri = "b"
                )
            ),
            transition = VideoTransition(
                type = VideoTransition.Type.Crossfade,
                durationMs = 3000
            )
        )
        assertEquals(6000L, params.timeline.clipDuration(1))
        assertEquals(6000L, params.durationMs)
        assertEquals(3000L..5999L, params.timeline.previewRange(1))
        assertEquals(800L, params.copy(transition = VideoTransition()).timeline.clipDuration(1))
    }

    @Test
    fun editingOneTransitionKeepsTheOtherDurationAndPreviewRange() {
        val params = VideoParams.Merge(
            clips = listOf(
                clips.first(),
                VideoClip(
                    info = portrait,
                    uri = "middle",
                    durationMs = 8000
                ),
                clips.last()
            ),
            transition = VideoTransition(
                type = VideoTransition.Type.PushLeft,
                durationMs = 500
            )
        )
        val longer = params.withTransition(
            after = "middle",
            transform = { copy(durationMs = 3000) }
        )
        assertEquals(5000, longer.timeline.maximumDuration(1))
        assertEquals(500, longer.timeline.overlap(0))
        assertEquals(3000, longer.timeline.overlap(1))
        assertEquals(params.timeline.previewRange(0), longer.timeline.previewRange(0))
        assertEquals(5500L..8499L, longer.timeline.previewRange(1))
    }

    @Test
    fun transitionsNeverRequireThreeDecodersAtOnce() {
        val short = VideoClip(
            info = portrait,
            uri = "middle",
            durationMs = 301
        )
        val params = VideoParams.Merge(
            clips = listOf(clips.first(), short, clips.last()),
            transition = VideoTransition(
                type = VideoTransition.Type.Crossfade,
                durationMs = 1000
            )
        )
        val timeline = params.timeline
        assertEquals(listOf(0L, 850L, 1001L), timeline.playlist?.starts)
        assertEquals(
            VideoFade(
                inMs = 0,
                outMs = 150
            ),
            timeline.fade(0)
        )
        assertEquals(
            VideoFade(
                inMs = 150,
                outMs = 150
            ),
            timeline.fade(1)
        )
        assertEquals(
            VideoFade(
                inMs = 150,
                outMs = 0
            ),
            timeline.fade(2)
        )
        assertEquals(1801L, params.durationMs)
        assertEquals(850L..1000L, timeline.previewRange(0))
        assertEquals(1001L..1651L, timeline.previewRange(1))
        val cut = params.copy(overrides = mapOf(short.uri to VideoTransition(durationMs = 0)))
        assertEquals(listOf(0L, 699L, 1000L), cut.timeline.playlist?.starts)
        assertEquals(
            VideoFade(
                inMs = 301,
                outMs = 0
            ),
            cut.timeline.fade(1)
        )
        assertEquals(1800L, cut.durationMs)
    }

    @Test
    fun transitionFollowsItsClipWhenReorderedAndCanBeReset() {
        val short = VideoClip(
            info = portrait,
            uri = "short",
            durationMs = 300
        )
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
    fun dualCropStartsWithBothHalvesOfTheSource() {
        val landscape = portrait.copy(width = 1920, height = 1080)
        val vertical = VideoParams.DualCrop()
        val horizontal = vertical.copy(horizontal = true)
        assertEquals(
            VideoParams.Crop(bottom = 0.5f) to VideoParams.Crop(top = 0.5f),
            vertical.crops(portrait)
        )
        assertEquals(
            VideoParams.Crop(right = 0.5f) to VideoParams.Crop(left = 0.5f),
            vertical.crops(landscape)
        )
        assertEquals(1080 to 1920, vertical.layout(portrait).size)
        assertEquals(1920 to 1080, horizontal.layout(landscape).size)
        assertEquals(854 to 1920, vertical.layout(landscape).size)
        assertEquals(1920 to 854, horizontal.layout(portrait).size)
    }

    @Test
    fun dualCropKeepsBothSelectionsWhenChangingDirectionAndSwapping() {
        val info = portrait.copy(width = 320, height = 240)
        val first = VideoParams.Crop(left = 0.55f, top = 0.25f, right = 0.95f, bottom = 0.65f)
        val second = VideoParams.Crop(left = 0.05f, top = 0.25f, right = 0.35f, bottom = 0.85f)
        val vertical = VideoParams.DualCrop(
            first = first,
            second = second
        )
        val horizontal = vertical.copy(horizontal = true)
        assertEquals(128 to 288, vertical.layout(info).size)
        assertEquals(1f / 3, vertical.layout(info).split, 0.0001f)
        assertEquals(288 to 144, horizontal.layout(info).size)
        assertEquals(2f / 3, horizontal.layout(info).split, 0.0001f)
        for (params in listOf(vertical, horizontal)) {
            val swapped = params.swapped(info)
            assertEquals(first to second, params.crops(info))
            assertEquals(second to first, swapped.crops(info))
            assertEquals(params.layout(info).size, swapped.layout(info).size)
            assertEquals(1f - params.layout(info).split, swapped.layout(info).split, 0.0001f)
            assertEquals(params, swapped.swapped(info))
        }
    }

    @Test
    fun framingKeepsTheLongSideAndOnlyRebuildsForCanvasChanges() {
        val original = VideoParams.Framing()
        assertEquals(1080 to 1920, original.outputSize(portrait))
        val landscape = original.copy(
            aspectRatio = DomainAspectRatio.Numeric(
                widthProportion = 16f,
                heightProportion = 9f
            )
        )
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
        val freeze = VideoParams.Freeze(
            positionMs = 350,
            durationMs = 200,
            image = "still"
        )
        assertEquals(349L, freeze.sourcePosition(349))
        assertEquals(350L, freeze.sourcePosition(350))
        assertEquals(350L, freeze.sourcePosition(550))
        assertEquals(351L, freeze.sourcePosition(551))
        assertEquals(350L, freeze.copy(durationMs = 500).sourcePosition(551))
        assertEquals(551L, freeze.copy(image = null).sourcePosition(551))
    }
}