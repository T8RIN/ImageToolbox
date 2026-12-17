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

package com.t8rin.imagetoolbox.feature.svg_tools.presentation.optimizer

import com.t8rin.imagetoolbox.core.domain.image.model.SvgDocument
import com.t8rin.imagetoolbox.core.domain.model.MimeType
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.common.encodeSvgSource
import io.github.tobsef.svgo.Config
import io.github.tobsef.svgo.Params
import io.github.tobsef.svgo.PluginConfig
import io.github.tobsef.svgo.StringifyOptions
import io.github.tobsef.svgo.encodeSvgDatauri
import io.github.tobsef.svgo.optimize

data class SvgOptimizerParams(
    val multipass: Boolean = false,
    val precision: Int? = null,
    val pretty: Boolean = false,
    val indent: Int = 4,
    val shortTags: Boolean = true,
    val crlf: Boolean = false,
    val finalNewline: Boolean = false,
    val output: Output = Output.Svg,
    val plugins: Set<SvgPlugin> = SvgPlugin.default.toSet(),
    val params: Map<SvgPlugin, Map<SvgPluginParam, Any>> = emptyMap()
) {
    enum class Output(val encoding: String?) {
        Svg(null),
        Base64("base64"),
        Encoded("enc"),
        Plain("unenc");

        val mimeType get() = if (this == Svg) MimeType.Svg else MimeType.Txt
        val extension get() = if (this == Svg) "svg" else "txt"
    }

    val isValid: Boolean
        get() = plugins.all { isConfigured(it) }

    fun isConfigured(plugin: SvgPlugin): Boolean {
        val values = params[plugin].orEmpty()
        fun has(key: SvgPluginParam) = !(values[key] as? String).isNullOrBlank()
        return when (plugin) {
            SvgPlugin.AddAttributesToSVGElement -> has(SvgPluginParam.Attributes)
            SvgPlugin.AddClassesToSVGElement -> has(SvgPluginParam.ClassNames)
            SvgPlugin.RemoveAttributesBySelector -> has(SvgPluginParam.Selector) && has(
                SvgPluginParam.Attributes
            )

            SvgPlugin.RemoveElementsByAttr -> has(SvgPluginParam.Id) || has(SvgPluginParam.Class)
            SvgPlugin.RemoveAttrs -> has(SvgPluginParam.Attrs)
            else -> true
        }
    }

    fun withParam(plugin: SvgPlugin, key: SvgPluginParam, value: Any): SvgOptimizerParams {
        val current = params[plugin].orEmpty()
        val default = if (key == SvgPluginParam.FloatPrecision) {
            precision ?: plugin.defaults[key]
        } else plugin.defaults[key]
        val options = if (value == default || value == -1) current - key
        else current + (key to value)
        return copy(
            params = if (options.isEmpty()) params - plugin else params + (plugin to options)
        )
    }

    fun optimizeSvg(text: String, name: String): String {
        SvgDocument.parse(text)
        val config = Config(
            path = name,
            multipass = multipass,
            plugins = allPlugins.filter { it in plugins }.map { plugin ->
                val options = plugin.options(params[plugin].orEmpty())
                val values =
                    if (precision != null && SvgPluginParam.FloatPrecision.id !in options) {
                        options + (SvgPluginParam.FloatPrecision.id to precision)
                    } else options
                PluginConfig(plugin.id, Params(values))
            },
            js2svg = StringifyOptions(
                pretty = pretty,
                indent = indent,
                useShortTags = shortTags,
                eol = if (crlf) "crlf" else "lf",
                finalNewline = finalNewline
            )
        )
        return SvgDocument.parse(optimize(text, config).data).text
    }

    fun encode(text: String): ByteArray = output.encoding?.let {
        encodeSvgDatauri(text, it).encodeToByteArray()
    } ?: text.encodeSvgSource()

    companion object {
        val Default = SvgOptimizerParams()
        val allPlugins = SvgPlugin.default + SvgPlugin.additional
    }
}