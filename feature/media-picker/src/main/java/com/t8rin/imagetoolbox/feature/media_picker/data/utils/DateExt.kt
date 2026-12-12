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

package com.t8rin.imagetoolbox.feature.media_picker.data.utils

import com.t8rin.imagetoolbox.feature.media_picker.domain.model.MediaDateGroup
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

internal class MediaDateLabels(
    private val todayLabel: String,
    private val yesterdayLabel: String,
    private val today: LocalDate = LocalDate.now(),
    private val locale: Locale = Locale.getDefault()
) {
    private val year = DateTimeFormatter.ofPattern("yyyy", locale)
    private val month = DateTimeFormatter.ofPattern("LLLL yyyy", locale)
    private val weekday = DateTimeFormatter.ofPattern("EEEE", locale)
    private val day = DateTimeFormatter.ofPattern("EEE, d MMMM", locale)
    private val fullDate = DateTimeFormatter.ofPattern("EEE, d MMMM yyyy", locale)

    fun format(date: LocalDate, group: MediaDateGroup): String = when (group) {
        MediaDateGroup.Year -> date.format(year)
        MediaDateGroup.Month -> date.format(month)
        else -> when (today.toEpochDay() - date.toEpochDay()) {
            0L -> todayLabel
            1L -> yesterdayLabel
            in 2L..5L -> date.format(weekday)
            else -> date.format(if (today.year == date.year) day else fullDate)
        }.replaceFirstChar { it.titlecase(locale) }
    }
}