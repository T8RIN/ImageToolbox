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

package com.t8rin.neural_tools.assistant

import com.t8rin.imagetoolbox.core.domain.model.AssistantModel
import com.t8rin.neural_tools.ModelFiles

internal object AssistantModelFiles {

    operator fun get(variant: AssistantModel): ModelFiles.Model = when (variant) {
        AssistantModel.Lite -> ModelFiles.Model(
            name = "model.litertlm",
            size = 343_490_560L,
            sha256 = "bf1aba9ce8d963124407353c6aa4cbf72eba78db21ae133de983eac672ce83e0"
        )

        AssistantModel.Advanced -> ModelFiles.Model(
            name = "model.litertlm",
            size = 977_184_032L,
            sha256 = "2a72330b504a6596d53a2c00923c57173b10f1b83e6a541213ffec08d1fc5de8"
        )

        AssistantModel.Max -> ModelFiles.Model(
            name = "model.litertlm",
            size = 4_887_412_736L,
            sha256 = "ad803478f3693395c155210225157d12a2bd544d212864ea341f5a0340dab793"
        )

        AssistantModel.VisionLite -> ModelFiles.Model(
            name = "model.litertlm",
            size = 1_303_724_032L,
            sha256 = "7413f51eafb82e7cf0b707fa506eddfc76c10433b26fa8f0dc2f051970d2feb5"
        )

        AssistantModel.VisionAdvanced -> ModelFiles.Model(
            name = "model.litertlm",
            size = 3_152_429_056L,
            sha256 = "90ece8de37537b757ef21075a7d17c14bc11ac29793dada058a5be7c3fe03ccc"
        )

        AssistantModel.VisionMax -> ModelFiles.Model(
            name = "model.litertlm",
            size = 9_518_678_016L,
            sha256 = "e2b7a98d5f140080609fec87151c1d3559acd18239b53dba14256e9bdffc1001"
        )
    }
}
