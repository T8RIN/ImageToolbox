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

package com.t8rin.imagetoolbox.texture_generation.presentation.components

import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.texture_generation.domain.model.PatternPlacement
import com.t8rin.imagetoolbox.texture_generation.domain.model.TextureFilterType

fun TextureFilterType.parameterTitles(): List<Int> {
    val pattern = pattern
    return when {
        isFastNoise -> fastNoiseTitles()
        pattern != null -> buildList {
            if (pattern.colorCount > 0) add(R.string.color)
            pattern.parameters.mapTo(this) { it.title }
            if (pattern.placement == PatternPlacement.Canvas) {
                add(R.string.frequency)
                add(R.string.offset_x)
                add(R.string.offset_y)
            } else if (pattern.hasScale) add(R.string.scale)
            if (pattern.hasRotation) add(R.string.rotation)
            if (pattern.placement == PatternPlacement.Phase) add(R.string.phase)
            if (pattern.placement == PatternPlacement.PhaseXY) {
                add(R.string.texture_phase_x)
                add(R.string.texture_phase_y)
            }
        }

        isRaymarch -> buildList {
            add(R.string.texture_use_environment)
            add(R.string.texture_environment_image)
            if (this@parameterTitles == TextureFilterType.EmptiedCube3D) add(R.string.texture_inner_radius)
            add(R.string.texture_object_color)
            add(R.string.background_color)
            add(R.string.texture_object_size)
            if (hasThickness) add(R.string.texture_thickness)
            if (hasRoundness) add(R.string.texture_roundness)
            if (this@parameterTitles != TextureFilterType.Sphere3D) {
                add(R.string.texture_rotation_x)
                add(R.string.texture_rotation_y)
                add(R.string.texture_rotation_z)
            }
            add(R.string.texture_camera_distance)
            add(R.string.texture_camera_yaw)
            add(R.string.texture_camera_pitch)
            add(R.string.texture_field_of_view)
            add(R.string.texture_metallic)
            add(R.string.texture_roughness)
            add(R.string.texture_transmission)
            add(R.string.texture_light_angle)
            add(R.string.texture_light_elevation)
            if (this@parameterTitles == TextureFilterType.MobiusTorus3D) add(R.string.procedural_count)
        }

        this == TextureFilterType.BrushedMetal -> listOf(
            R.string.color,
            R.string.radius,
            R.string.amount,
            R.string.shine,
            R.string.monochrome
        )

        this == TextureFilterType.Caustics -> listOf(
            R.string.color,
            R.string.scale,
            R.string.brightness,
            R.string.amount,
            R.string.turbulence,
            R.string.dispersion,
            R.string.time
        )

        this == TextureFilterType.Cellular -> listOf(
            R.string.color,
            R.string.scale,
            R.string.stretch,
            R.string.angle,
            R.string.angle_coefficient,
            R.string.gradient_coefficient,
            R.string.randomness,
            R.string.grid_type,
            R.string.distance_power,
            R.string.turbulence,
            R.string.amount,
            R.string.gain,
            R.string.bias
        )

        this == TextureFilterType.Check -> listOf(
            R.string.light_color,
            R.string.dark_color,
            R.string.scale_x,
            R.string.scale_y,
            R.string.fuzziness,
            R.string.angle
        )

        this == TextureFilterType.FBM -> listOf(
            R.string.amount,
            R.string.scale,
            R.string.stretch,
            R.string.angle
        )

        this == TextureFilterType.Marble -> listOf(
            R.string.scale,
            R.string.stretch,
            R.string.angle,
            R.string.turbulence,
            R.string.turbulence_factor
        )

        this == TextureFilterType.Plasma -> listOf(
            R.string.color,
            R.string.turbulence,
            R.string.scaling
        )

        this == TextureFilterType.Maze -> listOf(
            R.string.texture_maze_algorithm,
            R.string.columns,
            R.string.rows,
            R.string.texture_maze_wall_width,
            R.string.padding,
            R.string.texture_maze_direction_bias,
            R.string.texture_maze_branching,
            R.string.texture_maze_braid,
            R.string.texture_maze_openings,
            R.string.texture_wall_color,
            R.string.background_color,
            R.string.seed
        )

        this == TextureFilterType.Quilt -> listOf(
            R.string.dark_color,
            R.string.light_color,
            R.string.iterations
        )

        this == TextureFilterType.Wood -> listOf(
            R.string.rings,
            R.string.turbulence,
            R.string.gain,
            R.string.bias,
            R.string.scale,
            R.string.stretch,
            R.string.angle
        )

        this == TextureFilterType.OrganicFibers -> listOf(
            R.string.gmic_param_agent_density,
            R.string.iterations,
            R.string.orientation,
            R.string.gmic_param_sensor_distance,
            R.string.gmic_param_sensor_angle,
            R.string.gmic_param_motion_distance,
            R.string.gmic_param_motion_angle,
            R.string.gmic_param_motion_moment,
            R.string.gmic_param_trail_blur,
            R.string.gmic_param_particle_size,
            R.string.gmic_param_particle_thickness,
            R.string.gmic_param_quantized_orientations,
            R.string.opacity,
            R.string.sharpen,
            R.string.palette
        )

        this == TextureFilterType.GmicReactionDiffusion -> listOf(
            R.string.iterations,
            R.string.just_size,
            R.string.gmic_param_mode
        )

        this == TextureFilterType.Truchet -> listOf(
            R.string.scale,
            R.string.radius,
            R.string.gmic_param_smoothness,
            R.string.type,
            R.string.gmic_param_color_mode
        )

        else -> error("Unsupported texture type: $this")
    }
}