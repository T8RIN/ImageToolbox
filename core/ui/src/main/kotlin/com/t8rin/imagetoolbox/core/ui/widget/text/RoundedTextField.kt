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

@file:Suppress("DEPRECATION")

package com.t8rin.imagetoolbox.core.ui.widget.text

import android.annotation.SuppressLint
import androidx.compose.animation.Animatable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.t8rin.imagetoolbox.core.ui.theme.blend
import com.t8rin.imagetoolbox.core.ui.theme.inverse
import com.t8rin.imagetoolbox.core.ui.theme.outlineVariant
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.animateContentSizeNoClip
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

@Composable
fun rememberTextFieldState(
    value: String,
    onValueChange: (String) -> Unit
): TextFieldState {
    val state = remember { TextFieldState(value) }
    val onChange by rememberUpdatedState(onValueChange)
    var lastText by remember { mutableStateOf(value) }

    LaunchedEffect(value) {
        if (value != lastText) {
            lastText = value
            state.setTextAndPlaceCursorAtEnd(value)
        }
    }

    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }.collect { text ->
            if (text != lastText) {
                lastText = text
                onChange(text)
            }
        }
    }

    return state
}

// Material3 value-based text fields still require VisualTransformation.
@Composable
fun RoundedTextField(
    modifier: Modifier = Modifier,
    onValueChange: (String) -> Unit,
    label: String = "",
    hint: String = "",
    shape: Shape = ShapeDefaults.small,
    startIcon: ImageVector? = null,
    value: String,
    isError: Boolean = false,
    loading: Boolean = false,
    supportingText: (@Composable (isError: Boolean) -> Unit)? = null,
    supportingTextVisible: Boolean = true,
    endIcon: (@Composable (Boolean) -> Unit)? = null,
    formatText: String.() -> String = { this },
    textStyle: TextStyle = LocalTextStyle.current,
    onLoseFocusTransformation: String.() -> String = { this },
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = true,
    readOnly: Boolean = false,
    colors: TextFieldColors = RoundedTextFieldColors(isError),
    enabled: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    minLines: Int = 1,
    maxSymbols: Int = Int.MAX_VALUE,
    selection: TextRange? = null,
    onSelectionChange: ((TextRange) -> Unit)? = null
) {
    val labelImpl = @Composable {
        Text(
            text = label
        )
    }
    val hintImpl = @Composable {
        Text(text = hint, modifier = Modifier.padding(start = 4.dp))
    }
    val leadingIconImpl = @Composable {
        Icon(
            imageVector = startIcon!!,
            contentDescription = null
        )
    }

    RoundedTextField(
        modifier = modifier,
        value = value,
        onValueChange = { onValueChange(it.formatText()) },
        textStyle = textStyle,
        colors = colors,
        shape = shape,
        singleLine = singleLine,
        readOnly = readOnly,
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        endIcon = endIcon,
        startIcon = if (startIcon != null) leadingIconImpl else null,
        label = if (label.isNotEmpty()) labelImpl else null,
        hint = if (hint.isNotEmpty()) hintImpl else null,
        isError = isError,
        loading = loading,
        supportingText = supportingText,
        supportingTextVisible = supportingTextVisible,
        formatText = formatText,
        onLoseFocusTransformation = onLoseFocusTransformation,
        keyboardActions = keyboardActions,
        enabled = enabled,
        maxLines = maxLines,
        interactionSource = interactionSource,
        minLines = minLines,
        maxSymbols = maxSymbols,
        selection = selection,
        onSelectionChange = onSelectionChange
    )
}

@Composable
fun RoundedTextField(
    modifier: Modifier = Modifier,
    onValueChange: (String) -> Unit,
    label: (@Composable () -> Unit)? = null,
    hint: (@Composable () -> Unit)? = null,
    shape: Shape = ShapeDefaults.small,
    startIcon: (@Composable () -> Unit)? = null,
    value: String,
    isError: Boolean = false,
    loading: Boolean = false,
    supportingText: (@Composable (isError: Boolean) -> Unit)? = null,
    supportingTextVisible: Boolean = true,
    endIcon: (@Composable (Boolean) -> Unit)? = null,
    formatText: String.() -> String = { this },
    textStyle: TextStyle = LocalTextStyle.current,
    onLoseFocusTransformation: String.() -> String = { this },
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = true,
    readOnly: Boolean = false,
    colors: TextFieldColors = RoundedTextFieldColors(isError),
    enabled: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    minLines: Int = 1,
    maxSymbols: Int = Int.MAX_VALUE,
    selection: TextRange? = null,
    onSelectionChange: ((TextRange) -> Unit)? = null,
    styledText: AnnotatedString? = null,
    onTextLayout: (TextLayoutResult) -> Unit = {},
    drawTextDecoration: (ContentDrawScope.(TextLayoutResult) -> Unit)? = null
) {
    val focus = LocalFocusManager.current
    val focused = interactionSource.collectIsFocusedAsState().value

    val colorScheme = MaterialTheme.colorScheme
    val unfocusedColor = if (!enabled) colorScheme.outlineVariant(
        onTopOf = colors.focusedContainerColor,
        luminance = 0.2f
    ) else colors.unfocusedIndicatorColor

    val focusedColor = if (isError) {
        colors.errorIndicatorColor
    } else colors.focusedIndicatorColor

    val borderColor by remember(focusedColor, enabled, focused) {
        derivedStateOf {
            Animatable(
                initialValue = if (!focused) unfocusedColor
                else focusedColor
            )
        }
    }

    val scope = rememberCoroutineScope()
    LaunchedEffect(isError) {
        borderColor.animateTo(if (focused) focusedColor else unfocusedColor)
    }

    val fieldTransformation = if (singleLine || value.length <= MaxWordLength) {
        visualTransformation
    } else remember(visualTransformation) {
        VisualTransformation { text ->
            val transformed = visualTransformation.filter(text)
            TransformedText(
                text = transformed.text.wrapLongWords(),
                offsetMapping = transformed.offsetMapping
            )
        }
    }

    val mergedModifier = Modifier
        .fillMaxWidth()
        .then(if (singleLine) Modifier else MultilineTextFieldModifier)
        .border(
            width = animateDpAsState(
                if (borderColor.value == unfocusedColor) 1.dp
                else 2.dp
            ).value,
            color = borderColor.value,
            shape = shape
        )
        .onFocusChanged {
            scope.launch {
                if (readOnly) {
                    focus.clearFocus()
                    cancel()
                }
                if (it.isFocused) borderColor.animateTo(focusedColor)
                else {
                    if (!isError) borderColor.animateTo(unfocusedColor)
                    onValueChange(value.onLoseFocusTransformation())
                }
                cancel()
            }
        }
        .animateContentSizeNoClip()

    val supportingTextImpl = @Composable {
        if (!loading && supportingText != null) {
            supportingText(isError)
        }
    }

    Column(
        modifier = modifier.animateContentSizeNoClip()
    ) {
        val showSupportingText =
            !loading && (isError || (supportingText != null && supportingTextVisible))
        if (onSelectionChange != null) {
            var textFieldValue by remember {
                mutableStateOf(
                    TextFieldValue(
                        text = value,
                        selection = selection?.coerceIn(value.length) ?: TextRange(value.length)
                    )
                )
            }
            val textColor = textStyle.color.takeOrElse {
                colors.textColor(enabled, isError, focused)
            }
            var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
            CompositionLocalProvider(LocalTextSelectionColors provides colors.textSelectionColors) {
                BasicTextField(
                    modifier = mergedModifier
                        .clip(shape)
                        .defaultMinSize(TextFieldDefaults.MinWidth, TextFieldDefaults.MinHeight),
                    value = TextFieldValue(
                        annotatedString = styledText ?: AnnotatedString(value),
                        selection = (selection ?: textFieldValue.selection).coerceIn(value.length),
                        composition = textFieldValue.composition.takeIf { textFieldValue.text == value }
                    ),
                    onValueChange = {
                        val formatted = it.text.take(maxSymbols).formatText()
                        textFieldValue = it.copy(
                            text = formatted,
                            selection = it.selection.coerceIn(formatted.length)
                        )
                        onSelectionChange(textFieldValue.selection)
                        if (formatted != value) {
                            onValueChange(formatted)
                        }
                    },
                    textStyle = textStyle.copy(color = textColor),
                    cursorBrush = SolidColor(colors.cursorColor(isError)),
                    singleLine = singleLine,
                    readOnly = readOnly,
                    keyboardOptions = keyboardOptions,
                    visualTransformation = fieldTransformation,
                    keyboardActions = keyboardActions,
                    enabled = enabled,
                    maxLines = maxLines,
                    interactionSource = interactionSource,
                    minLines = minLines,
                    onTextLayout = {
                        layout = it
                        onTextLayout(it)
                    },
                    decorationBox = { innerTextField ->
                        TextFieldDefaults.DecorationBox(
                            value = value,
                            innerTextField = {
                                if (drawTextDecoration == null) innerTextField()
                                else Box(
                                    modifier = Modifier.drawWithContent {
                                        layout?.let { drawTextDecoration(it) } ?: drawContent()
                                    }
                                ) {
                                    innerTextField()
                                }
                            },
                            enabled = enabled,
                            singleLine = singleLine,
                            visualTransformation = fieldTransformation,
                            interactionSource = interactionSource,
                            trailingIcon = endIcon?.let { { it(focused) } },
                            leadingIcon = startIcon,
                            label = label,
                            placeholder = hint,
                            shape = shape,
                            colors = colors
                        )
                    }
                )
            }
        } else {
            TextField(
                modifier = mergedModifier.clip(shape),
                value = value,
                onValueChange = { onValueChange(it.take(maxSymbols).formatText()) },
                textStyle = textStyle,
                colors = colors,
                shape = shape,
                singleLine = singleLine,
                readOnly = readOnly,
                keyboardOptions = keyboardOptions,
                visualTransformation = fieldTransformation,
                trailingIcon = endIcon?.let { { it(focused) } },
                leadingIcon = startIcon,
                label = label,
                placeholder = hint,
                keyboardActions = keyboardActions,
                enabled = enabled,
                maxLines = maxLines,
                interactionSource = interactionSource,
                minLines = minLines,
            )
        }
        val showMaxSymbols = maxSymbols != Int.MAX_VALUE && value.isNotEmpty()

        AnimatedVisibility(
            visible = showSupportingText || showMaxSymbols,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .padding(horizontal = 8.dp)
            ) {
                if (showSupportingText) {
                    ProvideTextStyle(
                        LocalTextStyle.current.copy(
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp,
                            lineHeight = 12.sp,
                        )
                    ) {
                        Row {
                            supportingTextImpl()
                            Spacer(modifier = Modifier.width(16.dp))
                        }
                    }
                }
                if (showMaxSymbols) {
                    Text(
                        text = "${value.length} / $maxSymbols",
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.End,
                        fontSize = 12.sp,
                        lineHeight = 12.sp,
                        color = borderColor.value
                    )
                }
            }
        }
    }
}

private const val MaxWordLength = 4096

// Android's line breaker slows down on very long unbroken runs. Paragraph boundaries
// split the layout work without inserting characters or changing selection offsets.
private fun AnnotatedString.wrapLongWords(): AnnotatedString {
    if (paragraphStyles.isNotEmpty()) return this

    var builder: AnnotatedString.Builder? = null
    var paragraphStart = 0
    var wordStart = 0
    for (index in indices) {
        if (this[index] !in '!'..'~') {
            wordStart = index + 1
        } else if (index - wordStart == MaxWordLength) {
            if (builder == null) builder = AnnotatedString.Builder(this)
            builder.addStyle(ParagraphStyle(), paragraphStart, index)
            paragraphStart = index
            wordStart = index
        }
    }
    return builder?.toAnnotatedString() ?: this
}

private val MultilineTextFieldModifier = Modifier.layout { measurable, constraints ->
    // Material measures the container with fixed constraints, even inside a scrollable column.
    val fieldConstraints = if (constraints.hasBoundedHeight) constraints else {
        Constraints.fitPrioritizingWidth(
            minWidth = constraints.minWidth,
            maxWidth = constraints.maxWidth,
            minHeight = constraints.minHeight,
            maxHeight = Constraints.Infinity - 1
        )
    }
    val placeable = measurable.measure(fieldConstraints)
    layout(placeable.width, placeable.height) {
        placeable.place(0, 0)
    }
}

private fun TextRange.coerceIn(textLength: Int): TextRange = TextRange(
    start = start.coerceIn(0, textLength),
    end = end.coerceIn(0, textLength)
)

@SuppressLint("ComposableNaming")
@Composable
fun RoundedTextFieldColors(
    isError: Boolean,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    focusedIndicatorColor: Color = MaterialTheme.colorScheme.primary,
    unfocusedIndicatorColor: Color = MaterialTheme.colorScheme.surfaceVariant.inverse({ 0.2f })
): TextFieldColors =
    MaterialTheme.colorScheme.run {
        val containerColorNew = if (isError) {
            containerColor.blend(error)
        } else containerColor
        TextFieldDefaults.colors(
            focusedContainerColor = containerColorNew,
            unfocusedContainerColor = containerColorNew,
            disabledContainerColor = containerColorNew,
            cursorColor = if (isError) error else focusedIndicatorColor,
            focusedIndicatorColor = focusedIndicatorColor,
            unfocusedIndicatorColor = unfocusedIndicatorColor,
            focusedLeadingIconColor = if (isError) error else focusedIndicatorColor,
            unfocusedLeadingIconColor = if (isError) error else surfaceVariant.inverse(),
            focusedTrailingIconColor = if (isError) error else focusedIndicatorColor,
            unfocusedTrailingIconColor = if (isError) error else surfaceVariant.inverse(),
            focusedLabelColor = if (isError) error else focusedIndicatorColor,
            unfocusedLabelColor = if (isError) error else MaterialTheme.colorScheme.onSurfaceVariant.copy(
                0.9f
            ),
            selectionColors = TextSelectionColors(
                handleColor = focusedIndicatorColor.copy(1f),
                backgroundColor = focusedIndicatorColor.copy(0.4f)
            )
        )
    }