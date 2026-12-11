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

package com.t8rin.imagetoolbox.core.ui.widget.other

import android.app.ActivityManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.getSystemService
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Memory
import com.t8rin.imagetoolbox.core.resources.icons.WarningAmber
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.hapticsClickable
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container

@Composable
fun rememberDeviceRam(): Long {
    val context = LocalContext.current
    return remember(context) {
        ActivityManager.MemoryInfo().apply {
            context.getSystemService<ActivityManager>()?.getMemoryInfo(this)
        }.totalMem
    }
}

fun Long.isBelowRecommendedRam(recommendedRamGb: Int): Boolean =
    this > 0 && this < recommendedRamGb * 1_000_000_000L

@Composable
fun ModelRamBadge(
    recommendedRamGb: Int,
    totalRam: Long,
    selected: Boolean
) {
    val lowRam = totalRam.isBelowRecommendedRam(recommendedRamGb)

    ModelBadge(
        text = stringResource(R.string.assistant_model_ram, recommendedRamGb),
        icon = if (lowRam) Icons.Rounded.WarningAmber else Icons.Rounded.Memory,
        selected = selected,
        warning = lowRam
    )
}

@Composable
fun ModelRamNotice(
    recommendedRamGb: Int,
    modifier: Modifier = Modifier
) {
    InfoContainer(
        text = stringResource(R.string.model_ram_recommended, recommendedRamGb),
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        icon = Icons.Rounded.WarningAmber
    )
}

@Composable
fun ModelRamWarningIcon(modifier: Modifier = Modifier) {
    Icon(
        imageVector = Icons.Rounded.WarningAmber,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.error,
        modifier = modifier.size(16.dp)
    )
}

@Composable
fun ModelBadge(
    text: String,
    icon: ImageVector,
    selected: Boolean,
    warning: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    val containerColor = when {
        warning -> colors.errorContainer
        selected -> colors.surface
        else -> colors.surfaceVariant
    }
    val contentColor = when {
        warning -> colors.onErrorContainer
        selected -> colors.onSurface
        else -> colors.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .heightIn(min = 22.dp)
            .container(
                color = containerColor,
                shape = ShapeDefaults.circle,
                resultPadding = 0.dp
            )
            .then(if (onClick != null) Modifier.hapticsClickable(onClick = onClick) else Modifier)
            .padding(start = 4.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(modifier = Modifier.size(20.dp), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = text,
            color = contentColor,
            style = MaterialTheme.typography.labelSmall
        )
    }
}
