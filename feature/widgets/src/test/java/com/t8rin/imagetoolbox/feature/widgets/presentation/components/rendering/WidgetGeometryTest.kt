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

package com.t8rin.imagetoolbox.feature.widgets.presentation.components.rendering

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import com.t8rin.imagetoolbox.core.ui.utils.helper.rotate
import com.t8rin.imagetoolbox.feature.widgets.domain.model.PhotoLayout
import com.t8rin.imagetoolbox.feature.widgets.domain.model.PhotoToolShape
import com.t8rin.imagetoolbox.feature.widgets.domain.model.PolygonShape
import com.t8rin.imagetoolbox.feature.widgets.domain.model.RandomShape
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetConfig
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetLayout
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetPhoto
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetTool
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetGeometryTest {

    @Test
    fun rotatedGroupsKeepAllTargetsInsideTheWidgetAndSeparate() {
        val layouts = listOf(
            WidgetLayout.Flower, WidgetLayout.Triangle,
            WidgetLayout.Honeycomb, WidgetLayout.Star, WidgetLayout.Oval
        )
        for (layout in layouts) {
            val config = WidgetConfig(layout = layout, tools = tools.take(6))
            for (angle in -180..180) {
                for (size in sizes) {
                    val geometry = config.copy(rotation = angle.toFloat()).geometry(size, 0)
                    val count = if (layout == WidgetLayout.Triangle) 5 else 6
                    assertEquals(count, geometry.targets.count { it.toolIndex != null })
                    val dots = if (layout == WidgetLayout.Star) 0 else 1
                    assertEquals(dots, geometry.targets.count { it.toolIndex == null })
                    geometry.checkTargets(size)
                }
            }
        }
    }

    @Test
    fun layoutSelectorAndSavedWidgetUseTheSameVariants() {
        val config = WidgetConfig(
            tools = tools,
            petals = 4,
            triangleTools = 3,
            triangleAngle = 180,
            starPoints = 7,
            ovalTools = 8,
            polygon = PolygonShape.Gem
        )
        val counts = mapOf(
            WidgetLayout.Flower to 8,
            WidgetLayout.Triangle to 6,
            WidgetLayout.Star to 5,
            WidgetLayout.Oval to 4,
            WidgetLayout.Polygon to 5,
            WidgetLayout.Capsule to 4
        )
        for (layout in WidgetLayout.entries) {
            val current = config.copy(layout = layout)
            val entries = current.layoutVariants
            assertEquals(counts[layout] ?: 0, entries.size)
            if (entries.isEmpty()) continue

            assertTrue(current in entries)
            assertEquals(entries.size, entries.map { it.toolLayout }.distinct().size)
            for (entry in entries) {
                val saved = Json.decodeFromString<WidgetConfig>(Json.encodeToString(entry))
                assertEquals(entry, saved)
                assertEquals(layout, saved.layout)
                assertEquals(saved.pageSize, requireNotNull(saved.toolLayout).centers.lastIndex)
            }
        }
    }

    @Test
    fun eachFlowerFitsOneToolPerPetalAndKeepsTheCenterFree() {
        for (petals in 2..8) {
            checkCenterButton(
                config = WidgetConfig(
                    layout = WidgetLayout.Flower,
                    petals = petals
                ),
                count = petals
            )
        }
    }

    @Test
    fun twoPetalFlowerKeepsItsSelectedOrientationAtAnyWidgetAspectRatio() {
        for (vertical in listOf(false, true)) {
            val config = WidgetConfig(
                layout = WidgetLayout.Flower,
                tools = tools.take(2),
                petals = 2,
                verticalFlower = vertical
            )
            for (size in sizes) {
                for (rotation in listOf(0f, -45f, 90f)) {
                    val geometry = config.copy(rotation = rotation).geometry(
                        size = size,
                        page = 0
                    )
                    geometry.checkTargets(size)
                    val angle = rotation + if (vertical) 90f else 0f
                    assertEquals(angle, geometry.rotation, 0.001f)
                    val container = requireNotNull(geometry.container)
                    assertEquals(0f, (container.center - size.center).getDistance(), 0.001f)
                    val offset = Offset(container.width * 0.26f, 0f).rotate(angle.toDouble())
                    val centers = listOf(size.center - offset, size.center + offset, size.center)
                    assertEquals(listOf(0, 1, null), geometry.targets.map { it.toolIndex })
                    geometry.targets.forEachIndexed { index, target ->
                        val distance = (target.bounds.center - centers[index]).getDistance()
                        assertEquals(0f, distance, 0.001f)
                    }
                }
            }
        }
    }

    @Test
    fun starUsesTheCenterForAnExtraToolUntilPagingIsNeeded() {
        for (points in 4..8) {
            checkCenterButton(
                config = WidgetConfig(
                    layout = WidgetLayout.Star,
                    starPoints = points
                ),
                count = points
            )
        }
    }

    @Test
    fun ovalsCapsulesAndPolygonsKeepTheCenterFree() {
        for (count in listOf(2, 4, 6, 8)) {
            checkCenterButton(
                config = WidgetConfig(
                    layout = WidgetLayout.Oval,
                    ovalTools = count
                ),
                count = count
            )
            checkCenterButton(
                config = WidgetConfig(
                    layout = WidgetLayout.Capsule,
                    capsuleTools = count
                ),
                count = count
            )
        }
        for (shape in PolygonShape.entries) {
            checkCenterButton(
                config = WidgetConfig(
                    layout = WidgetLayout.Polygon,
                    polygon = shape
                ),
                count = when (shape) {
                    PolygonShape.Diamond -> 4
                    PolygonShape.Pentagon -> 5
                    PolygonShape.Gem, PolygonShape.Hexagon -> 6
                    PolygonShape.Octagon -> 8
                }
            )
        }
    }

    @Test
    fun triangleOrientationAndToolCountAreIndependentOfPetals() {
        assertEquals(6, triangleLayouts.size)
        for (angle in listOf(195, 0, 180)) {
            for (count in listOf(3, 5)) {
                val config = WidgetConfig(
                    layout = WidgetLayout.Triangle,
                    tools = tools.take(count),
                    petals = 8,
                    triangleTools = count,
                    triangleAngle = angle
                )
                for (size in sizes) {
                    for (rotation in -180..180) {
                        val geometry = config.copy(rotation = rotation.toFloat()).geometry(
                            size = size,
                            page = 0
                        )
                        geometry.checkTargets(size)
                        assertEquals(1, geometry.pageCount)
                        assertEquals(angle + rotation.toFloat(), geometry.rotation, 0.001f)
                        assertEquals(
                            config.tools.indices.toList(),
                            geometry.targets.mapNotNull { it.toolIndex }
                        )
                        val dots = geometry.targets.single { it.toolIndex == null }
                        if (count == 3) {
                            val buttons = geometry.targets.filter { it.toolIndex != null }
                            val center =
                                buttons.map { it.bounds.center }.reduce { a, b -> a + b } / 3f
                            assertEquals(center.x, dots.bounds.center.x, 0.001f)
                            assertEquals(center.y, dots.bounds.center.y, 0.001f)
                        } else assertEquals(dots, geometry.targets[4])
                    }
                }
                config.copy(tools = tools).checkPages()
            }
        }
    }

    @Test
    fun uprightTriangleHasCenteredApexAndHorizontalBase() {
        val config = WidgetConfig(
            layout = WidgetLayout.Triangle,
            tools = tools.take(5),
            triangleAngle = 0
        )
        for (size in sizes) {
            val geometry = config.geometry(size, 0)
            val centers = geometry.targets.map { it.bounds.center }
            assertEquals(size.width / 2, centers.first().x, 0.001f)
            assertTrue(centers.first().y < centers[1].y && centers[1].y < centers[3].y)
            assertEquals(centers[1].y, centers[2].y, 0.001f)
            assertEquals(centers[3].y, centers[4].y, 0.001f)
            assertEquals(centers[4].y, centers[5].y, 0.001f)
            assertEquals(0f, geometry.rotation, 0.001f)
        }
    }

    @Test
    fun sixToolsFitOnOnePageAndLargerSetsStayReachable() {
        val layouts = listOf(
            WidgetLayout.Line, WidgetLayout.Arc, WidgetLayout.Zigzag, WidgetLayout.Honeycomb,
            WidgetLayout.Mosaic, WidgetLayout.Star, WidgetLayout.Oval
        )
        for (layout in layouts) {
            val config = WidgetConfig(layout = layout, shape = -1, tools = tools.take(6))
            for (size in sizes) {
                val geometry = config.geometry(size, 0)
                assertEquals(1, geometry.pageCount)
                assertEquals((0..5).toList(), geometry.targets.mapNotNull { it.toolIndex })
                geometry.checkTargets(size)
            }
            config.copy(tools = tools).checkPages()
        }
    }

    @Test
    fun allGridDimensionsReserveRoomForPagingOnlyOnOverflow() {
        for (columns in 1..6) {
            for (rows in 1..6) {
                val config = WidgetConfig(
                    layout = WidgetLayout.Grid,
                    columns = columns,
                    rows = rows,
                    tools = tools.take(columns * rows)
                )
                val geometry = config.geometry(sizes.first(), 0)
                assertEquals(1, geometry.pageCount)
                assertEquals(config.tools.indices.toList(), geometry.targets.map { it.toolIndex })
                config.copy(tools = tools).checkPages()
            }
        }
    }

    @Test
    fun incompletePagesStillHaveOneFeaturedToolAndASeparatePagingButton() {
        for (count in 6..13) {
            val config = WidgetConfig(
                layout = WidgetLayout.Featured,
                shape = -1,
                tools = tools.take(count)
            )
            config.checkPages()
            for (size in sizes) {
                val last = config.geometry(size, config.geometry(size, 0).pageCount - 1)
                val large = last.targets.single { it.toolIndex == count - 1 }
                val more = last.targets.single { it.toolIndex == null }
                assertEquals(more.bounds.width * 2, large.bounds.width, 0.001f)
                assertEquals(7, config.toolShape(count - 1))
            }
        }
    }

    @Test
    fun featuredShapesRespectExplicitCircleAndIndividualOverrides() {
        val config = WidgetConfig(layout = WidgetLayout.Featured, shape = -1, tools = tools.take(5))
        assertEquals((3..7).toList(), config.tools.indices.map(config::toolShape))
        assertEquals(0, config.copy(shape = 0).toolShape(4))
        assertEquals(2, config.copy(tools = listOf(WidgetTool(1, shape = 2))).toolShape(0))
    }

    @Test
    fun randomShapesKeepTheirSelectionAndDoNotRepeatAcrossToolsAndPhoto() {
        assertEquals(widgetShapes.lastIndex, PhotoToolShape)
        val config = WidgetConfig(
            layout = WidgetLayout.PhotoTools,
            tools = tools,
            shape = RandomShape,
            photoShape = RandomShape,
            shapeSeed = Int.MIN_VALUE
        )
        val shapes = config.tools.indices.map(config::toolShape) + config.resolvedPhotoShape(0)
        assertTrue(shapes.all { it in widgetShapes.indices })
        assertEquals(shapes.size, shapes.distinct().size)
        assertEquals(RandomShape, config.toolShapeSelection(0))

        val custom = config.copy(shape = 0, tools = listOf(WidgetTool(1, shape = RandomShape)))
        assertEquals(RandomShape, custom.toolShapeSelection(0))
        assertEquals(config.toolShape(0), custom.toolShape(0))
        assertEquals(0, config.copy(tools = listOf(WidgetTool(1, shape = 0))).toolShape(0))
    }

    @Test
    fun randomPhotoShapesFollowSlideIndexAndPersistWhenUrisChange() {
        val config = WidgetConfig(
            layout = WidgetLayout.PhotoGrid,
            photos = photos,
            shape = RandomShape,
            shapeSeed = 42
        )
        val shapes = photos.indices.map(config::resolvedPhotoShape)
        val saved = config.copy(
            layout = WidgetLayout.Slideshow,
            photos = photos.indices.map { WidgetPhoto("file://saved/$it") }
        )
        assertEquals(photos.size, shapes.distinct().size)
        assertEquals(shapes, photos.indices.map(saved::resolvedPhotoShape))
        assertNotEquals(shapes, photos.indices.map(config.copy(shapeSeed = 43)::resolvedPhotoShape))

        val custom = config.copy(
            shape = 0,
            photos = listOf(WidgetPhoto("a"), WidgetPhoto("b", shape = RandomShape))
        )
        assertEquals(0, custom.resolvedPhotoShape(0))
        assertEquals(shapes[1], custom.resolvedPhotoShape(1))
    }

    @Test
    fun slideshowWrapsPhotosAndShapesInBothDirections() {
        val config = WidgetConfig(
            layout = WidgetLayout.Slideshow,
            photos = photos.take(3).mapIndexed { index, photo -> photo.copy(shape = index + 2) }
        )
        for (page in -6..6) {
            val index = page.mod(3)
            assertEquals(photos[index].uri, config.photoAt(page))
            assertEquals(index + 2, config.resolvedPhotoShape(page))
        }
    }

    @Test
    fun singleToolAndPhotoHaveNoPages() {
        val config = WidgetConfig(layout = WidgetLayout.Single, tools = tools)
        val single = config.geometry(sizes.first(), 2)
        assertEquals(1, single.pageCount)
        assertEquals(0, single.targets.single().toolIndex)
        for (layout in listOf(WidgetLayout.Photo, WidgetLayout.Slideshow)) {
            val photo = config.copy(layout = layout).geometry(sizes.first(), 1)
            assertEquals(1, photo.pageCount)
            assertTrue(photo.targets.isEmpty())
        }
    }

    @Test
    fun mainPhotoKeepsItsSelectedSideInBothOrientations() {
        val config = WidgetConfig(layout = WidgetLayout.PhotoGrid, photos = photos.take(3))
        val layouts =
            listOf(PhotoLayout.Left, PhotoLayout.Right, PhotoLayout.Top, PhotoLayout.Bottom)
        for (size in sizes) {
            val gap = size.minDimension * 0.03f
            for (layout in layouts) {
                val grid = config.copy(photoLayout = layout).geometry(size, 0)
                val [first, second, third] = grid.targets.map { it.bounds }
                if (layout == PhotoLayout.Left || layout == PhotoLayout.Right) {
                    assertEquals((size.width - gap) * 0.6f, first.width, 0.001f)
                    val left = if (layout == PhotoLayout.Left) 0f else size.width - first.width
                    assertEquals(left, first.left, 0.001f)
                    assertEquals(second.bottom + gap, third.top, 0.001f)
                } else {
                    assertEquals((size.height - gap) * 0.6f, first.height, 0.001f)
                    val top = if (layout == PhotoLayout.Top) 0f else size.height - first.height
                    assertEquals(top, first.top, 0.001f)
                    assertEquals(second.right + gap, third.left, 0.001f)
                }
                assertEquals(second.width, third.width, 0.001f)
                assertEquals(second.height, third.height, 0.001f)
            }
        }
    }

    @Test
    fun threePhotoPreviewsHaveDistinctLayoutsAndKeepTheCenterAligned() {
        val config =
            WidgetConfig(layout = WidgetLayout.PhotoGrid, photos = photos.take(3), columns = 2)
        for (bounds in listOf(Rect(3f, 5f, 111f, 61f), Rect(2f, 9f, 63f, 128f))) {
            val layouts = PhotoLayout.entries.associateWith {
                config.copy(photoLayout = it)
                    .photoGrid(bounds).targets.map { target -> target.bounds }
            }
            assertEquals(PhotoLayout.entries.size, layouts.values.distinct().size)
            val center = layouts.getValue(PhotoLayout.Center).first()
            assertEquals(bounds.center.x, center.center.x, 0.001f)
            assertEquals(bounds.center.y, center.center.y, 0.001f)
            val mosaic = layouts.getValue(PhotoLayout.Mosaic)
            assertEquals(3, mosaic.distinctBy { it.size }.size)
        }
    }

    @Test
    fun photoGridFillsTheLastRowAndKeepsEveryPhotoReachable() {
        val previewSizes = sizes + listOf(Size(47f, 391f), Size(391f, 47f))
        for (layout in PhotoLayout.entries) {
            for (count in 1..photos.size) {
                val config = WidgetConfig(
                    layout = WidgetLayout.PhotoGrid,
                    photos = photos.take(count),
                    photoLayout = layout,
                    columns = 3,
                    spacing = 0f
                )
                for (size in previewSizes) {
                    val geometry = config.geometry(size, 0)
                    geometry.checkTargets(size)
                    assertEquals(
                        config.photos.indices.toList(),
                        geometry.targets.map { it.photoIndex })
                    val area =
                        geometry.targets.sumOf { (it.bounds.width * it.bounds.height).toDouble() }
                    assertEquals((size.width * size.height).toDouble(), area, 0.1)
                    config.copy(spacing = 2f, scale = 0.5f).geometry(size, 0).checkTargets(size)
                }
            }
        }
    }

    @Test
    fun photoAndToolsHaveSeparateTargetsAndOnlyOverflowAddsPaging() {
        for (count in 0..14) {
            val config = WidgetConfig(
                layout = WidgetLayout.PhotoTools,
                tools = tools.take(count),
                shape = -1
            )
            for (size in sizes) {
                val first = config.geometry(size, 0)
                config.copy(spacing = 2f, scale = 0.5f).geometry(size, 0, 12f).checkTargets(size)
                val indices = (0 until first.pageCount).flatMap { page ->
                    val geometry = config.geometry(size, page)
                    geometry.checkTargets(size)
                    val image = geometry.targets.single { it.photoIndex == 0 }
                    assertEquals(null, image.toolIndex)
                    val dots =
                        geometry.targets.count { it.photoIndex == null && it.toolIndex == null }
                    assertEquals(if (count > 6) 1 else 0, dots)
                    geometry.targets.mapNotNull { it.toolIndex }
                }
                assertEquals(config.tools.indices.toList(), indices)
                if (count == 6) {
                    assertEquals(1, first.pageCount)
                    assertEquals(6, indices.map(config::toolShape).distinct().size)
                    val cells = first.targets.filter { it.toolIndex != null }
                    val cols = if (size.width >= size.height) 2 else 3
                    assertEquals(cols, cells.distinctBy { it.bounds.left }.size)
                    assertEquals(6 / cols, cells.distinctBy { it.bounds.top }.size)
                }
            }
        }
    }

    private fun checkCenterButton(
        config: WidgetConfig,
        count: Int
    ) {
        val star = config.layout == WidgetLayout.Star
        val capacity = if (star) count + 1 else count
        for (amount in capacity..capacity + 1) {
            val widget = config.copy(tools = tools.take(amount))
            val overflow = amount > capacity
            val firstPage = if (overflow) count else capacity
            for (size in sizes) {
                for (angle in 0 until 360 step 5) {
                    val geometry = widget.copy(rotation = angle.toFloat()).geometry(
                        size = size,
                        page = 0,
                        borderWidth = 12f
                    )
                    geometry.checkTargets(size)
                    assertEquals(if (overflow) 2 else 1, geometry.pageCount)
                    assertEquals(count + 1, geometry.targets.size)
                    assertEquals(
                        (0 until firstPage).toList(),
                        geometry.targets.mapNotNull { it.toolIndex }
                    )
                    val center = geometry.targets.dropLast(1).fold(Offset.Zero) { sum, button ->
                        sum + button.bounds.center
                    } / count.toFloat()
                    val button = geometry.targets.single { it.bounds.contains(center) }
                    assertEquals(star && !overflow, button.toolIndex != null)
                    assertEquals(center.x, button.bounds.center.x, 0.001f)
                    assertEquals(center.y, button.bounds.center.y, 0.001f)
                }
            }
            if (overflow) widget.checkPages()
        }
        config.copy(tools = tools).checkPages()
    }

    private fun WidgetConfig.checkPages() {
        for (size in sizes) {
            val first = geometry(size, 0)
            val indices = (0 until first.pageCount).flatMap { page ->
                val geometry = geometry(size, page)
                geometry.checkTargets(size)
                assertEquals(1, geometry.targets.count { it.toolIndex == null })
                geometry.targets.mapNotNull { it.toolIndex }
            }
            assertEquals(tools.indices.toList(), indices)
            assertEquals(first, geometry(size, first.pageCount))
        }
    }

    private fun WidgetGeometry.checkTargets(size: Size) {
        targets.forEachIndexed { index, target ->
            val bounds = target.normalized(size).bounds
            assertTrue(bounds.left >= 0f && bounds.top >= 0f)
            assertTrue(bounds.right <= 1f && bounds.bottom <= 1f)
            assertFalse(bounds.isEmpty)
            for (i in 0 until index) {
                assertFalse(target.bounds.overlaps(targets[i].bounds))
            }
        }
    }

    private val sizes = listOf(Size(363f, 177f), Size(177f, 363f), Size(197f, 197f))
    private val tools = List(37) { WidgetTool(it) }
    private val photos = List(36) { WidgetPhoto("content://photos/$it") }
}