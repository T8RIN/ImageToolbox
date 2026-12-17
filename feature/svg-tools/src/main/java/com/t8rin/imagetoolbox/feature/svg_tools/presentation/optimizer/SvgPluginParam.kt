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

enum class SvgPluginParam(
    val id: String,
    @StringRes val title: Int
) {
    AdditionalNamespaces(
        id = "additionalNamespaces",
        title = R.string.svgo_param_additional_namespaces
    ),
    ApplyTransforms(
        id = "applyTransforms",
        title = R.string.svgo_param_apply_transforms
    ),
    ApplyTransformsStroked(
        id = "applyTransformsStroked",
        title = R.string.svgo_param_apply_transforms_stroked
    ),
    Attributes(
        id = "attributes",
        title = R.string.svgo_param_attributes
    ),
    Attrs(
        id = "attrs",
        title = R.string.svgo_param_attrs
    ),
    CircleR0(
        id = "circleR0",
        title = R.string.svgo_param_circle_r0
    ),
    Class(
        id = "class",
        title = R.string.svgo_param_class_names
    ),
    ClassNames(
        id = "classNames",
        title = R.string.svgo_param_class_names
    ),
    Classes(
        id = "classes",
        title = R.string.svgo_param_classes
    ),
    CollapseIntoOne(
        id = "collapseIntoOne",
        title = R.string.svgo_param_collapse_into_one
    ),
    CollapseRepeated(
        id = "collapseRepeated",
        title = R.string.svgo_param_collapse_repeated
    ),
    ConvertArcs(
        id = "convertArcs",
        title = R.string.svgo_param_convert_arcs
    ),
    ConvertCase(
        id = "convertCase",
        title = R.string.filename_pattern_letter_case
    ),
    ConvertToPx(
        id = "convertToPx",
        title = R.string.svgo_param_convert_to_px
    ),
    ConvertToQ(
        id = "convertToQ",
        title = R.string.svgo_param_convert_to_q
    ),
    ConvertToShorts(
        id = "convertToShorts",
        title = R.string.svgo_param_convert_to_shorts
    ),
    ConvertToZ(
        id = "convertToZ",
        title = R.string.svgo_param_convert_to_z
    ),
    CurrentColor(
        id = "currentColor",
        title = R.string.svgo_param_current_color
    ),
    CurveSmoothShorthands(
        id = "curveSmoothShorthands",
        title = R.string.svgo_param_curve_smooth_shorthands
    ),
    DefaultAttrs(
        id = "defaultAttrs",
        title = R.string.svgo_param_default_attrs
    ),
    DefaultMarkupDeclarations(
        id = "defaultMarkupDeclarations",
        title = R.string.svgo_param_default_markup_declarations
    ),
    DefaultPx(
        id = "defaultPx",
        title = R.string.svgo_param_default_px
    ),
    DegPrecision(
        id = "degPrecision",
        title = R.string.svgo_param_deg_precision
    ),
    Delim(
        id = "delim",
        title = R.string.svgo_param_delim
    ),
    DisplayNone(
        id = "displayNone",
        title = R.string.svgo_param_display_none
    ),
    ElemSeparator(
        id = "elemSeparator",
        title = R.string.svgo_param_elem_separator
    ),
    EllipseRX0(
        id = "ellipseRX0",
        title = R.string.svgo_param_ellipse_rx0
    ),
    EllipseRY0(
        id = "ellipseRY0",
        title = R.string.svgo_param_ellipse_ry0
    ),
    Fill(
        id = "fill",
        title = R.string.svgo_param_fill
    ),
    FloatPrecision(
        id = "floatPrecision",
        title = R.string.svg_precision
    ),
    Force(
        id = "force",
        title = R.string.svgo_param_force
    ),
    ForceAbsolutePath(
        id = "forceAbsolutePath",
        title = R.string.svgo_param_force_absolute_path
    ),
    Id(
        id = "id",
        title = R.string.svgo_param_id
    ),
    Ids(
        id = "ids",
        title = R.string.svgo_param_ids
    ),
    ImageHeight0(
        id = "imageHeight0",
        title = R.string.svgo_param_image_height0
    ),
    ImageWidth0(
        id = "imageWidth0",
        title = R.string.svgo_param_image_width0
    ),
    IncludeLegacy(
        id = "includeLegacy",
        title = R.string.svgo_param_include_legacy
    ),
    IsHidden(
        id = "isHidden",
        title = R.string.svgo_param_is_hidden
    ),
    KeepAriaAttrs(
        id = "keepAriaAttrs",
        title = R.string.svgo_param_keep_aria_attrs
    ),
    KeepDataAttrs(
        id = "keepDataAttrs",
        title = R.string.svgo_param_keep_data_attrs
    ),
    KeepImportant(
        id = "keepImportant",
        title = R.string.svgo_param_keep_important
    ),
    KeepRoleAttr(
        id = "keepRoleAttr",
        title = R.string.svgo_param_keep_role_attr
    ),
    LeadingZero(
        id = "leadingZero",
        title = R.string.svgo_param_leading_zero
    ),
    LineShorthands(
        id = "lineShorthands",
        title = R.string.svgo_param_line_shorthands
    ),
    MakeArcs(
        id = "makeArcs",
        title = R.string.svgo_param_make_arcs
    ),
    MatrixToTransform(
        id = "matrixToTransform",
        title = R.string.svgo_param_matrix_to_transform
    ),
    Minify(
        id = "minify",
        title = R.string.svgo_param_minify
    ),
    Names2hex(
        id = "names2hex",
        title = R.string.svgo_param_names2hex
    ),
    NegativeExtraSpace(
        id = "negativeExtraSpace",
        title = R.string.svgo_param_negative_extra_space
    ),
    Newlines(
        id = "newlines",
        title = R.string.svgo_param_newlines
    ),
    NoSpaceAfterFlags(
        id = "noSpaceAfterFlags",
        title = R.string.svgo_param_no_space_after_flags
    ),
    OnlyMatchedOnce(
        id = "onlyMatchedOnce",
        title = R.string.svgo_param_only_matched_once
    ),
    Opacity0(
        id = "opacity0",
        title = R.string.svgo_param_opacity0
    ),
    Order(
        id = "order",
        title = R.string.svgo_param_order
    ),
    PathEmptyD(
        id = "pathEmptyD",
        title = R.string.svgo_param_path_empty_d
    ),
    PatternHeight0(
        id = "patternHeight0",
        title = R.string.svgo_param_pattern_height0
    ),
    PatternWidth0(
        id = "patternWidth0",
        title = R.string.svgo_param_pattern_width0
    ),
    PolygonEmptyPoints(
        id = "polygonEmptyPoints",
        title = R.string.svgo_param_polygon_empty_points
    ),
    PolylineEmptyPoints(
        id = "polylineEmptyPoints",
        title = R.string.svgo_param_polyline_empty_points
    ),
    Prefix(
        id = "prefix",
        title = R.string.prefix
    ),
    PrefixClassNames(
        id = "prefixClassNames",
        title = R.string.svgo_param_prefix_class_names
    ),
    PrefixIds(
        id = "prefixIds",
        title = R.string.svgo_param_prefix_ids
    ),
    Preserve(
        id = "preserve",
        title = R.string.svgo_param_preserve
    ),
    PreserveCurrentColor(
        id = "preserveCurrentColor",
        title = R.string.svgo_param_preserve_current_color
    ),
    PreservePatterns(
        id = "preservePatterns",
        title = R.string.svgo_param_preserve_patterns
    ),
    PreservePrefixes(
        id = "preservePrefixes",
        title = R.string.svgo_param_preserve_prefixes
    ),
    RectHeight0(
        id = "rectHeight0",
        title = R.string.svgo_param_rect_height0
    ),
    RectWidth0(
        id = "rectWidth0",
        title = R.string.svgo_param_rect_width0
    ),
    Remove(
        id = "remove",
        title = R.string.svgo_param_remove
    ),
    RemoveAny(
        id = "removeAny",
        title = R.string.svgo_param_remove_any
    ),
    RemoveMatchedSelectors(
        id = "removeMatchedSelectors",
        title = R.string.svgo_param_remove_matched_selectors
    ),
    RemoveNone(
        id = "removeNone",
        title = R.string.svgo_param_remove_none
    ),
    RemoveUnsafe(
        id = "removeUnsafe",
        title = R.string.svgo_param_remove_unsafe
    ),
    RemoveUseless(
        id = "removeUseless",
        title = R.string.svgo_param_remove_useless
    ),
    Rgb2hex(
        id = "rgb2hex",
        title = R.string.svgo_param_rgb2hex
    ),
    Selector(
        id = "selector",
        title = R.string.svgo_param_selector
    ),
    ShortRotate(
        id = "shortRotate",
        title = R.string.svgo_param_short_rotate
    ),
    ShortScale(
        id = "shortScale",
        title = R.string.svgo_param_short_scale
    ),
    ShortTranslate(
        id = "shortTranslate",
        title = R.string.svgo_param_short_translate
    ),
    Shorthex(
        id = "shorthex",
        title = R.string.svgo_param_shorthex
    ),
    Shortname(
        id = "shortname",
        title = R.string.svgo_param_shortname
    ),
    SmartArcRounding(
        id = "smartArcRounding",
        title = R.string.svgo_param_smart_arc_rounding
    ),
    Spaces(
        id = "spaces",
        title = R.string.svgo_param_spaces
    ),
    StraightCurves(
        id = "straightCurves",
        title = R.string.svgo_param_straight_curves
    ),
    Stroke(
        id = "stroke",
        title = R.string.svgo_param_stroke
    ),
    Tags(
        id = "tags",
        title = R.string.svgo_param_tags
    ),
    Text(
        id = "text",
        title = R.string.text
    ),
    Threshold(
        id = "threshold",
        title = R.string.threshold
    ),
    Tolerance(
        id = "tolerance",
        title = R.string.tolerance
    ),
    TransformPrecision(
        id = "transformPrecision",
        title = R.string.svgo_param_transform_precision
    ),
    Tref(
        id = "tref",
        title = R.string.svgo_param_tref
    ),
    Trim(
        id = "trim",
        title = R.string.svgo_param_trim
    ),
    Tspan(
        id = "tspan",
        title = R.string.svgo_param_tspan
    ),
    UnknownAttrs(
        id = "unknownAttrs",
        title = R.string.svgo_param_unknown_attrs
    ),
    UnknownContent(
        id = "unknownContent",
        title = R.string.svgo_param_unknown_content
    ),
    Usage(
        id = "usage",
        title = R.string.svgo_param_usage
    ),
    UseMqs(
        id = "useMqs",
        title = R.string.svgo_param_use_mqs
    ),
    UsePseudos(
        id = "usePseudos",
        title = R.string.svgo_param_use_pseudos
    ),
    UselessOverrides(
        id = "uselessOverrides",
        title = R.string.svgo_param_useless_overrides
    ),
    UtilizeAbsolute(
        id = "utilizeAbsolute",
        title = R.string.svgo_param_utilize_absolute
    ),
    XmlnsOrder(
        id = "xmlnsOrder",
        title = R.string.svgo_param_xmlns_order
    );

    enum class ColorCase(
        val value: String,
        @StringRes val title: Int
    ) {
        Lower(
            value = "lower",
            title = R.string.svgo_param_lower
        ),
        Upper(
            value = "upper",
            title = R.string.svgo_param_upper
        ),
        None(
            value = "none",
            title = R.string.svgo_param_none
        )
    }

    enum class NamespaceOrder(
        val value: String,
        @StringRes val title: Int
    ) {
        Front(
            value = "front",
            title = R.string.svgo_param_front
        ),
        Alphabetical(
            value = "alphabetical",
            title = R.string.svgo_param_alphabetical
        )
    }
}