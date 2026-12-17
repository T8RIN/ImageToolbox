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

import androidx.annotation.StringRes
import com.t8rin.imagetoolbox.core.resources.R
import io.github.tobsef.svgo.PRESET_DEFAULT_PLUGIN_NAMES

enum class SvgPlugin(
    val id: String,
    @StringRes val title: Int,
    val defaults: Map<SvgPluginParam, Any> = emptyMap()
) {
    RemoveDoctype(
        id = "removeDoctype",
        title = R.string.svgo_remove_doctype
    ),
    RemoveXMLProcInst(
        id = "removeXMLProcInst",
        title = R.string.svgo_remove_xml_proc_inst
    ),
    RemoveComments(
        id = "removeComments",
        title = R.string.svgo_remove_comments,
        defaults = mapOf(
            SvgPluginParam.PreservePatterns to "^!"
        )
    ),
    RemoveDeprecatedAttrs(
        id = "removeDeprecatedAttrs",
        title = R.string.svgo_remove_deprecated_attrs,
        defaults = mapOf(
            SvgPluginParam.RemoveUnsafe to false
        )
    ),
    RemoveMetadata(
        id = "removeMetadata",
        title = R.string.svgo_remove_metadata
    ),
    RemoveEditorsNSData(
        id = "removeEditorsNSData",
        title = R.string.svgo_remove_editors_ns_data,
        defaults = mapOf(
            SvgPluginParam.AdditionalNamespaces to ""
        )
    ),
    CleanupAttrs(
        id = "cleanupAttrs",
        title = R.string.svgo_cleanup_attrs,
        defaults = mapOf(
            SvgPluginParam.Newlines to true,
            SvgPluginParam.Trim to true,
            SvgPluginParam.Spaces to true
        )
    ),
    MergeStyles(
        id = "mergeStyles",
        title = R.string.svgo_merge_styles
    ),
    InlineStyles(
        id = "inlineStyles",
        title = R.string.svgo_inline_styles,
        defaults = mapOf(
            SvgPluginParam.OnlyMatchedOnce to true,
            SvgPluginParam.RemoveMatchedSelectors to true,
            SvgPluginParam.UseMqs to ",screen",
            SvgPluginParam.UsePseudos to ""
        )
    ),
    MinifyStyles(
        id = "minifyStyles",
        title = R.string.svgo_minify_styles,
        defaults = mapOf(
            SvgPluginParam.Tags to true,
            SvgPluginParam.Ids to true,
            SvgPluginParam.Classes to true,
            SvgPluginParam.Force to false
        )
    ),
    CleanupIds(
        id = "cleanupIds",
        title = R.string.svgo_cleanup_ids,
        defaults = mapOf(
            SvgPluginParam.Remove to true,
            SvgPluginParam.Minify to true,
            SvgPluginParam.Force to false,
            SvgPluginParam.Preserve to "",
            SvgPluginParam.PreservePrefixes to ""
        )
    ),
    RemoveUselessDefs(
        id = "removeUselessDefs",
        title = R.string.svgo_remove_useless_defs
    ),
    CleanupNumericValues(
        id = "cleanupNumericValues",
        title = R.string.svgo_cleanup_numeric_values,
        defaults = mapOf(
            SvgPluginParam.LeadingZero to true,
            SvgPluginParam.DefaultPx to true,
            SvgPluginParam.ConvertToPx to true,
            SvgPluginParam.FloatPrecision to 3
        )
    ),
    ConvertColors(
        id = "convertColors",
        title = R.string.svgo_convert_colors,
        defaults = mapOf(
            SvgPluginParam.Names2hex to true,
            SvgPluginParam.Rgb2hex to true,
            SvgPluginParam.Shorthex to true,
            SvgPluginParam.Shortname to true,
            SvgPluginParam.CurrentColor to false,
            SvgPluginParam.ConvertCase to SvgPluginParam.ColorCase.Lower
        )
    ),
    RemoveUnknownsAndDefaults(
        id = "removeUnknownsAndDefaults",
        title = R.string.svgo_remove_unknowns_and_defaults,
        defaults = mapOf(
            SvgPluginParam.UnknownContent to true,
            SvgPluginParam.UnknownAttrs to true,
            SvgPluginParam.DefaultAttrs to true,
            SvgPluginParam.DefaultMarkupDeclarations to true,
            SvgPluginParam.UselessOverrides to true,
            SvgPluginParam.KeepDataAttrs to true,
            SvgPluginParam.KeepAriaAttrs to true,
            SvgPluginParam.KeepRoleAttr to false
        )
    ),
    RemoveNonInheritableGroupAttrs(
        id = "removeNonInheritableGroupAttrs",
        title = R.string.svgo_remove_non_inheritable_group_attrs
    ),
    RemoveUselessStrokeAndFill(
        id = "removeUselessStrokeAndFill",
        title = R.string.svgo_remove_useless_stroke_and_fill,
        defaults = mapOf(
            SvgPluginParam.Stroke to true,
            SvgPluginParam.Fill to true,
            SvgPluginParam.RemoveNone to false
        )
    ),
    CleanupEnableBackground(
        id = "cleanupEnableBackground",
        title = R.string.svgo_cleanup_enable_background
    ),
    RemoveHiddenElems(
        id = "removeHiddenElems",
        title = R.string.svgo_remove_hidden_elems,
        defaults = mapOf(
            SvgPluginParam.IsHidden to true,
            SvgPluginParam.DisplayNone to true,
            SvgPluginParam.Opacity0 to true,
            SvgPluginParam.CircleR0 to true,
            SvgPluginParam.EllipseRX0 to true,
            SvgPluginParam.EllipseRY0 to true,
            SvgPluginParam.RectWidth0 to true,
            SvgPluginParam.RectHeight0 to true,
            SvgPluginParam.PatternWidth0 to true,
            SvgPluginParam.PatternHeight0 to true,
            SvgPluginParam.ImageWidth0 to true,
            SvgPluginParam.ImageHeight0 to true,
            SvgPluginParam.PathEmptyD to true,
            SvgPluginParam.PolylineEmptyPoints to true,
            SvgPluginParam.PolygonEmptyPoints to true
        )
    ),
    RemoveEmptyText(
        id = "removeEmptyText",
        title = R.string.svgo_remove_empty_text,
        defaults = mapOf(
            SvgPluginParam.Text to true,
            SvgPluginParam.Tspan to true,
            SvgPluginParam.Tref to true
        )
    ),
    ConvertShapeToPath(
        id = "convertShapeToPath",
        title = R.string.svgo_convert_shape_to_path,
        defaults = mapOf(
            SvgPluginParam.ConvertArcs to false,
            SvgPluginParam.FloatPrecision to -1
        )
    ),
    ConvertEllipseToCircle(
        id = "convertEllipseToCircle",
        title = R.string.svgo_convert_ellipse_to_circle
    ),
    MoveElemsAttrsToGroup(
        id = "moveElemsAttrsToGroup",
        title = R.string.svgo_move_elems_attrs_to_group
    ),
    MoveGroupAttrsToElems(
        id = "moveGroupAttrsToElems",
        title = R.string.svgo_move_group_attrs_to_elems
    ),
    CollapseGroups(
        id = "collapseGroups",
        title = R.string.svgo_collapse_groups
    ),
    ConvertPathData(
        id = "convertPathData",
        title = R.string.svgo_convert_path_data,
        defaults = mapOf(
            SvgPluginParam.ApplyTransforms to true,
            SvgPluginParam.ApplyTransformsStroked to true,
            SvgPluginParam.StraightCurves to true,
            SvgPluginParam.ConvertToQ to true,
            SvgPluginParam.LineShorthands to true,
            SvgPluginParam.ConvertToZ to true,
            SvgPluginParam.CurveSmoothShorthands to true,
            SvgPluginParam.SmartArcRounding to true,
            SvgPluginParam.RemoveUseless to true,
            SvgPluginParam.CollapseRepeated to true,
            SvgPluginParam.UtilizeAbsolute to true,
            SvgPluginParam.LeadingZero to true,
            SvgPluginParam.NegativeExtraSpace to true,
            SvgPluginParam.NoSpaceAfterFlags to false,
            SvgPluginParam.ForceAbsolutePath to false,
            SvgPluginParam.TransformPrecision to 5,
            SvgPluginParam.FloatPrecision to 3,
            SvgPluginParam.MakeArcs to true,
            SvgPluginParam.Threshold to 2.5,
            SvgPluginParam.Tolerance to 0.5
        )
    ),
    ConvertTransform(
        id = "convertTransform",
        title = R.string.svgo_convert_transform,
        defaults = mapOf(
            SvgPluginParam.ConvertToShorts to true,
            SvgPluginParam.MatrixToTransform to true,
            SvgPluginParam.ShortTranslate to true,
            SvgPluginParam.ShortScale to true,
            SvgPluginParam.ShortRotate to true,
            SvgPluginParam.RemoveUseless to true,
            SvgPluginParam.CollapseIntoOne to true,
            SvgPluginParam.LeadingZero to true,
            SvgPluginParam.NegativeExtraSpace to false,
            SvgPluginParam.FloatPrecision to 3,
            SvgPluginParam.TransformPrecision to 5,
            SvgPluginParam.DegPrecision to -1
        )
    ),
    RemoveEmptyAttrs(
        id = "removeEmptyAttrs",
        title = R.string.svgo_remove_empty_attrs
    ),
    RemoveEmptyContainers(
        id = "removeEmptyContainers",
        title = R.string.svgo_remove_empty_containers
    ),
    MergePaths(
        id = "mergePaths",
        title = R.string.svgo_merge_paths,
        defaults = mapOf(
            SvgPluginParam.Force to false,
            SvgPluginParam.NoSpaceAfterFlags to false,
            SvgPluginParam.FloatPrecision to 3
        )
    ),
    RemoveUnusedNS(
        id = "removeUnusedNS",
        title = R.string.svgo_remove_unused_ns
    ),
    SortAttrs(
        id = "sortAttrs",
        title = R.string.svgo_sort_attrs,
        defaults = mapOf(
            SvgPluginParam.Order to "",
            SvgPluginParam.XmlnsOrder to SvgPluginParam.NamespaceOrder.Front
        )
    ),
    SortDefsChildren(
        id = "sortDefsChildren",
        title = R.string.svgo_sort_defs_children
    ),
    RemoveDesc(
        id = "removeDesc",
        title = R.string.svgo_remove_desc,
        defaults = mapOf(
            SvgPluginParam.RemoveAny to false
        )
    ),
    AddAttributesToSVGElement(
        id = "addAttributesToSVGElement",
        title = R.string.svgo_add_attributes_to_svg_element,
        defaults = mapOf(
            SvgPluginParam.Attributes to ""
        )
    ),
    AddClassesToSVGElement(
        id = "addClassesToSVGElement",
        title = R.string.svgo_add_classes_to_svg_element,
        defaults = mapOf(
            SvgPluginParam.ClassNames to ""
        )
    ),
    CleanupListOfValues(
        id = "cleanupListOfValues",
        title = R.string.svgo_cleanup_list_of_values,
        defaults = mapOf(
            SvgPluginParam.LeadingZero to true,
            SvgPluginParam.DefaultPx to true,
            SvgPluginParam.ConvertToPx to true,
            SvgPluginParam.FloatPrecision to 3
        )
    ),
    ConvertOneStopGradients(
        id = "convertOneStopGradients",
        title = R.string.svgo_convert_one_stop_gradients
    ),
    ConvertStyleToAttrs(
        id = "convertStyleToAttrs",
        title = R.string.svgo_convert_style_to_attrs,
        defaults = mapOf(
            SvgPluginParam.KeepImportant to false
        )
    ),
    PrefixIds(
        id = "prefixIds",
        title = R.string.svgo_prefix_ids,
        defaults = mapOf(
            SvgPluginParam.PrefixIds to true,
            SvgPluginParam.PrefixClassNames to true,
            SvgPluginParam.Prefix to "",
            SvgPluginParam.Delim to "__"
        )
    ),
    RemoveAttributesBySelector(
        id = "removeAttributesBySelector",
        title = R.string.svgo_remove_attributes_by_selector,
        defaults = mapOf(
            SvgPluginParam.Selector to "",
            SvgPluginParam.Attributes to ""
        )
    ),
    RemoveAttrs(
        id = "removeAttrs",
        title = R.string.svgo_remove_attrs,
        defaults = mapOf(
            SvgPluginParam.PreserveCurrentColor to false,
            SvgPluginParam.Attrs to "",
            SvgPluginParam.ElemSeparator to ":"
        )
    ),
    RemoveDimensions(
        id = "removeDimensions",
        title = R.string.svgo_remove_dimensions
    ),
    RemoveElementsByAttr(
        id = "removeElementsByAttr",
        title = R.string.svgo_remove_elements_by_attr,
        defaults = mapOf(
            SvgPluginParam.Id to "",
            SvgPluginParam.Class to ""
        )
    ),
    RemoveOffCanvasPaths(
        id = "removeOffCanvasPaths",
        title = R.string.svgo_remove_off_canvas_paths
    ),
    RemoveRasterImages(
        id = "removeRasterImages",
        title = R.string.svgo_remove_raster_images
    ),
    RemoveScripts(
        id = "removeScripts",
        title = R.string.svgo_remove_scripts
    ),
    RemoveStyleElement(
        id = "removeStyleElement",
        title = R.string.svgo_remove_style_element
    ),
    RemoveTitle(
        id = "removeTitle",
        title = R.string.svgo_remove_title
    ),
    RemoveViewBox(
        id = "removeViewBox",
        title = R.string.svgo_remove_view_box
    ),
    RemoveXMLNS(
        id = "removeXMLNS",
        title = R.string.svgo_remove_xmlns
    ),
    RemoveXlink(
        id = "removeXlink",
        title = R.string.svgo_remove_xlink,
        defaults = mapOf(
            SvgPluginParam.IncludeLegacy to false
        )
    ),
    ReusePaths(
        id = "reusePaths",
        title = R.string.svgo_reuse_paths
    );

    companion object {
        private val byId = entries.associateBy { it.id }
        val default = PRESET_DEFAULT_PLUGIN_NAMES.map(byId::getValue)
        val additional = entries - default.toSet()
    }
}

internal fun SvgPlugin.options(values: Map<SvgPluginParam, Any>): Map<String, Any> {
    if (values.isEmpty()) return emptyMap()
    val options = values.toMutableMap()
    when (this) {
        SvgPlugin.ConvertPathData -> {
            val threshold = options.remove(SvgPluginParam.Threshold) ?: 2.5
            val tolerance = options.remove(SvgPluginParam.Tolerance) ?: 0.5
            if (options[SvgPluginParam.MakeArcs] != false) {
                options[SvgPluginParam.MakeArcs] = mapOf(
                    SvgPluginParam.Threshold.id to threshold,
                    SvgPluginParam.Tolerance.id to tolerance
                )
            }
        }

        SvgPlugin.MinifyStyles -> return mapOf(SvgPluginParam.Usage.id to values.mapKeys { it.key.id })
        SvgPlugin.AddAttributesToSVGElement -> {
            val attributes =
                values[SvgPluginParam.Attributes].toString().lines().filter(String::isNotBlank)
            options[SvgPluginParam.Attributes] = attributes.map {
                mapOf(it.substringBefore('=').trim() to it.substringAfter('=', ""))
            }
        }

        SvgPlugin.RemoveAttrs, SvgPlugin.RemoveComments -> {
            val key =
                if (this == SvgPlugin.RemoveAttrs) SvgPluginParam.Attrs else SvgPluginParam.PreservePatterns
            val lines = (values[key] as? String)?.lines()?.filter(String::isNotBlank)
            if (lines != null) options[key] = lines
        }

        else -> {
            values.forEach { [key, value] ->
                if (value is String && key in listOptions) {
                    options[key] = value.split(',').map(String::trim)
                }
            }
        }
    }
    return options.mapKeys { it.key.id }.mapValues { [_, value] ->
        when (value) {
            is SvgPluginParam.ColorCase -> value.value
            is SvgPluginParam.NamespaceOrder -> value.value
            else -> value
        }
    }
}

internal val listOptions = setOf(
    SvgPluginParam.Attributes,
    SvgPluginParam.ClassNames,
    SvgPluginParam.Id,
    SvgPluginParam.Class,
    SvgPluginParam.Order,
    SvgPluginParam.Preserve,
    SvgPluginParam.PreservePrefixes,
    SvgPluginParam.AdditionalNamespaces,
    SvgPluginParam.UseMqs,
    SvgPluginParam.UsePseudos
)