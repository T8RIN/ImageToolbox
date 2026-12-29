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


package com.t8rin.imagetoolbox.core.ksp.processor

import com.google.devtools.ksp.processing.CodeGenerator
import com.google.devtools.ksp.processing.Dependencies
import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSFile
import com.google.devtools.ksp.symbol.KSPropertyDeclaration
import com.google.devtools.ksp.symbol.KSType
import com.google.devtools.ksp.symbol.KSTypeAlias
import com.google.devtools.ksp.symbol.Variance
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterGroups

internal class FilterDefinitionGenerator(
    private val codegen: CodeGenerator,
    private val logger: KSPLogger
) {
    private fun read(resolver: Resolver): List<FilterSpec> {
        return resolver
            .getSymbolsWithAnnotation(ANNOTATION)
            .filterIsInstance<KSClassDeclaration>()
            .mapNotNull { declaration ->
                val className = declaration.simpleName.asString()
                val source = declaration.containingFile ?: return@mapNotNull null
                val modelPackage = declaration.packageName.asString()
                val isVideo = modelPackage == VIDEO_MODEL_PACKAGE
                val contract = if (isVideo) VIDEO_FILTER else FILTER
                val group = declaration.annotations.first {
                    it.annotationType.resolve().declaration.qualifiedName?.asString() == ANNOTATION
                }.arguments.single().value as String
                val constructor = declaration.primaryConstructor?.parameters.orEmpty()
                val value = constructor.singleOrNull { it.name?.asString() == "value" }
                if ((!isVideo && modelPackage != MODEL_PACKAGE) || !className.endsWith("Filter")) {
                    logger.error(
                        "Filter implementations must be named NameFilter in $MODEL_PACKAGE or $VIDEO_MODEL_PACKAGE",
                        declaration
                    )
                    return@mapNotNull null
                }
                val onError = !isVideo && constructor.any { it.name?.asString() == "onError" }
                val expectedSize = if (onError) 2 else 1
                if (value == null || constructor.size != expectedSize) {
                    logger.error(
                        "A filter must declare value and only supported optional parameters",
                        declaration
                    )
                    return@mapNotNull null
                }
                val groups = if (isVideo) videoGroups else photoGroups
                if (group !in groups) {
                    logger.error("Unknown filter group: $group", declaration)
                    return@mapNotNull null
                }
                val declaredType = value.type.resolve()
                val typeName = declaredType.renderType()
                val schema = declaration.schema(typeName, group != FilterGroups.HIDDEN)
                    ?: return@mapNotNull null
                val empty = schema == "Empty"
                val owner = declaredType.declaration.parentDeclaration
                val ownerName = owner?.qualifiedName?.asString()
                val parents = declaration.superTypes.map {
                    it.resolve().declaration.qualifiedName?.asString()
                }.toList()
                if (owner == null || ownerName !in parents ||
                    owner.parentDeclaration?.qualifiedName?.asString() != contract ||
                    typeName != "$ownerName.Value"
                ) {
                    logger.error(
                        "The filter constructor must use its domain interface's Value",
                        declaration
                    )
                    return@mapNotNull null
                }
                val filterName = owner.simpleName.asString()
                val shader = "$SHADER_PACKAGE.ShaderEffectFilter" in parents
                val model = if (!empty) {
                    parameterModel(
                        "${filterName}Params",
                        declaredType,
                        className
                    ) ?: return@mapNotNull null
                } else null
                if (empty && (declaredType.declaration as? KSClassDeclaration)?.getAllProperties()
                        ?.any() != false
                ) {
                    logger.error(
                        "Filter.Schema.Empty requires a Value without parameters",
                        declaration
                    )
                    return@mapNotNull null
                }
                if (shader && (model == null || model.fields.any {
                        it.kind !in setOf(
                            FieldKind.Number,
                            FieldKind.Integer,
                            FieldKind.Color
                        )
                    })) {
                    logger.error(
                        "The shader renderer needs its own numeric or color fields",
                        declaration
                    )
                    return@mapNotNull null
                }
                FilterSpec(
                    name = className,
                    group = group,
                    filterName = filterName,
                    onError = onError,
                    customEditor = schema == "Custom",
                    model = model,
                    source = source,
                    isVideo = isVideo
                )
            }.toList()
    }

    private fun KSClassDeclaration.schema(typeName: String, hasUi: Boolean): String? {
        val companion = declarations.filterIsInstance<KSClassDeclaration>()
            .singleOrNull { it.isCompanionObject }
        val schemaTypes = companion?.superTypes.orEmpty()
            .map { it.resolve() }
            .filter { it.declaration.parentDeclaration?.qualifiedName?.asString() == "$FILTER.Schema" }
            .associateBy { it.declaration.simpleName.asString() }
        val expected = when {
            !hasUi -> "HiddenValue"
            "Empty" in schemaTypes -> "Empty"
            "Custom" in schemaTypes -> "Custom"
            else -> "Structured"
        }
        val schema = schemaTypes[expected]
        if (schema == null) {
            logger.error("The companion must implement Filter.Schema.$expected", this)
            return null
        }
        if (schema.arguments.singleOrNull()?.type?.resolve()?.renderType() != typeName) {
            logger.error("The schema value type must match $typeName", this)
            return null
        }
        return expected
    }

    private fun parameterModel(
        name: String,
        value: KSType,
        owner: String
    ): ParameterModel? {
        val declaration = value.declaration as? KSClassDeclaration ?: return null
        val valueType = value.renderType()
        val fields = parameterFields(declaration, valueType, owner) ?: return null
        if (fields.isEmpty()) {
            logger.error(
                "The filter parameter contract must declare at least one property",
                declaration
            )
            return null
        }
        val inputType = if (declaration.packageName.asString() == VIDEO_DOMAIN_PACKAGE &&
            declaration.declarations.none { it is KSPropertyDeclaration }
        ) {
            declaration.superTypes.singleOrNull()?.resolve()?.takeIf {
                val contract = it.declaration.parentDeclaration?.parentDeclaration
                contract?.qualifiedName?.asString() == FILTER
            }
        } else null
        return ParameterModel(name, inputType?.renderType() ?: valueType, owner, fields)
    }

    private fun parameterFields(
        declaration: KSClassDeclaration,
        valueType: String,
        owner: String
    ): List<Field>? {
        return declaration.getAllProperties()
            .sortedBy { it.simpleName.asString() }.toList()
            .map { property ->
                val name = property.simpleName.asString()
                val resolved = property.type.resolve().expandedType()
                val type = resolved.renderType()
                val kind = when {
                    resolved.isMarkedNullable -> FieldKind.Custom
                    else -> FieldKind.entries.firstOrNull { it.qualifiedType == type }
                        ?: FieldKind.Custom
                }
                if (property.isMutable) {
                    logger.error("Filter parameter $name must be immutable", property)
                    return null
                }
                Field(
                    name = name,
                    kind = kind,
                    type = type,
                    reference = "$valueType::$name",
                    owner = owner,
                    nullable = resolved.isMarkedNullable,
                    hasConcreteTypeArguments = resolved.arguments.any { it.variance != Variance.STAR }
                )
            }
    }

    private fun KSClassDeclaration.values() =
        declarations.filterIsInstance<KSClassDeclaration>().mapNotNull { filter ->
            val value = filter.declarations.filterIsInstance<KSClassDeclaration>()
                .singleOrNull { it.simpleName.asString() == "Value" } ?: return@mapNotNull null
            filter.simpleName.asString() to value
        }.toList()

    fun generateValueFactories(resolver: Resolver): Boolean {
        val root =
            resolver.getSymbolsWithAnnotation("$PACKAGE.core.ksp.annotations.GenerateFilterValues")
                .filterIsInstance<KSClassDeclaration>().singleOrNull() ?: return false
        val source = root.containingFile ?: return false
        val domain = root.packageName.asString()
        val contract = root.simpleName.asString()
        val factories = "${contract}Values"
        val params = "$domain.params"
        val filters = root.values().sortedBy { it.first }
        val values = filters.mapNotNull { [name, declaration] ->
            val fields = parameterFields(declaration, "$contract.$name.Value", factories)
                ?: return@mapNotNull null
            name to fields
        }
        values.filter { it.second.isNotEmpty() }.forEach { [name, fields] ->
            write(Dependencies(false, source), params, "${name}Params") {
                appendValueModel("${name}Params", "$domain.$contract.$name.Value", fields)
            }
        }
        write(Dependencies(false, source), domain, factories) {
            appendLine("object $factories {")
            values.forEachIndexed { index, [name, fields] ->
                if (index > 0) appendLine()
                val type = "$contract.$name.Value"
                val factory = name.factoryName()
                if (fields.isEmpty()) {
                    appendLine("    fun $factory(): $type = ${name}Value")
                    appendLine()
                    appendLine("    private data object ${name}Value : $type")
                } else {
                    appendLine("    fun $factory(")
                    appendLine(fields.joinToString(",\n") { "        ${it.name}: ${it.type}" })
                    appendLine("    ): $type = $params.${name}Params(")
                    appendLine(fields.joinToString(",\n") { "        ${it.name} = ${it.name}" })
                    appendLine("    )")
                }
            }
            appendLine("}")
            values.filter { it.second.isNotEmpty() }.forEach { [name, fields] ->
                val type = "$contract.$name.Value"
                val factory = name.factoryName()
                appendLine()
                appendLine("fun $type.copy(")
                appendLine(fields.joinToString(",\n") { "    ${it.name}: ${it.type} = this.${it.name}" })
                appendLine("): $type = $factories.$factory(")
                appendLine(fields.joinToString(",\n") { "    ${it.name} = ${it.name}" })
                appendLine(")")
            }
        }
        return true
    }

    fun generate(resolver: Resolver): Boolean {
        val definitions = read(resolver).groupBy(FilterSpec::isVideo)
        definitions.forEach { [isVideo, specs] ->
            val contract = if (isVideo) {
                resolver.getClassDeclarationByName(resolver.getKSNameFromString(VIDEO_FILTER))
            } else null
            if (isVideo && contract == null) {
                logger.error("Missing VideoFilter contract")
                return@forEach
            }
            generate(
                specs = specs.sortedBy { if (isVideo) it.domain else it.name },
                videoContract = contract
            )
        }
        return definitions.isNotEmpty()
    }

    private fun generate(specs: List<FilterSpec>, videoContract: KSClassDeclaration?) {
        val duplicates =
            specs.map(FilterSpec::name).duplicates() + specs.map(FilterSpec::domain).duplicates()
        if (duplicates.isNotEmpty()) {
            logger.error("Duplicate filter definitions: $duplicates")
            return
        }

        val isVideo = videoContract != null
        if (videoContract != null) {
            val entries = videoContract.values().map { it.first }.toSet()
            val names = specs.map(FilterSpec::filterName).toSet()
            if (entries != names) {
                for (name in (entries - names) + (names - entries)) {
                    logger.error("Expected one video filter definition for $name", videoContract)
                }
                return
            }
        }

        val uiPackage = if (isVideo) VIDEO_UI_PACKAGE else UI_PACKAGE
        specs.forEach { spec ->
            val dependencies = Dependencies(false, spec.source)
            spec.model?.let { model ->
                write(dependencies, spec.modelPackage, "${spec.name}Codec") {
                    appendCodec(model, isVideo)
                }
            }
            spec.uiName?.let { name ->
                write(dependencies, uiPackage, name) { appendUiFilter(spec, name) }
            }
        }

        val sources = specs.map(FilterSpec::source) + listOfNotNull(videoContract?.containingFile)
        val dependencies = Dependencies(true, *sources.distinct().toTypedArray())
        val presentationPackage = if (isVideo) VIDEO_UI_PACKAGE else PRESENTATION_PACKAGE
        val registration = if (isVideo) "UiVideoFilterRegistration" else "UiFilterRegistration"
        if (!isVideo) {
            write(dependencies, MODEL_PACKAGE, "FilterRegistrations") {
                appendLine("import $FILTER")
                appendLine()
                appendMappings(specs, "FilterRegistration", "FilterRegistration<*>") {
                    appendRegistration(it)
                }
            }
        }
        write(dependencies, presentationPackage, "${registration}s") {
            if (isVideo) {
                appendLine("import $VIDEO_FILTER")
                appendLine("import $UI_PACKAGE.UiFilter.Group")
                appendLine()
                appendLine("internal const val VIDEO_FILTER_COUNT = ${specs.size}")
            } else {
                appendLine("import $FILTER")
                appendLine("import $UI_PACKAGE.*")
            }
            appendLine()
            appendMappings(specs.filter { it.uiName != null }, registration) {
                appendUiRegistration(it, registration)
            }
        }
    }

    private fun List<String>.duplicates(): Set<String> =
        groupingBy { it }.eachCount().filterValues { it > 1 }.keys

    private fun write(
        dependencies: Dependencies,
        packageName: String,
        name: String,
        block: Appendable.() -> Unit
    ) {
        codegen.createNewFile(dependencies, packageName, name).bufferedWriter().use {
            it.appendLine("// Generated by KSP")
            it.appendLine("package $packageName")
            it.appendLine()
            it.block()
        }
    }

    private fun Appendable.appendArrayEquality(name: String, fields: List<Field>, indent: String) {
        appendLine("${indent}override fun equals(other: Any?): Boolean = other is $name &&")
        appendLine(fields.joinToString(" &&\n") {
            val comparison = when {
                it.isArray -> "${it.name}.contentEquals(other.${it.name})"
                it.type.removeSuffix("?") in setOf("kotlin.Float", "kotlin.Double") -> {
                    val access = if (it.nullable) "?." else "."
                    "${it.name}${access}toBits() == other.${it.name}${access}toBits()"
                }

                else -> "${it.name} == other.${it.name}"
            }
            "$indent    $comparison"
        })
        appendLine()
        appendLine("${indent}override fun hashCode(): Int {")
        appendLine("$indent    var result = 1")
        fields.forEach {
            val hash = if (it.isArray) "contentHashCode" else "hashCode"
            appendLine("$indent    result = 31 * result + ${it.name}.$hash()")
        }
        appendLine("$indent    return result")
        appendLine("$indent}")
    }

    private fun Appendable.appendValueModel(name: String, valueType: String, fields: List<Field>) {
        appendLine("data class $name(")
        appendLine(fields.joinToString(",\n") { "    override val ${it.name}: ${it.type}" })
        append(") : $valueType")
        if (fields.any { it.isArray }) {
            appendLine(" {")
            appendArrayEquality(name, fields, "    ")
            appendLine("}")
        } else appendLine()
    }

    private fun Appendable.appendCodec(model: ParameterModel, isVideo: Boolean) {
        val domain = if (isVideo) VIDEO_DOMAIN_PACKAGE else DOMAIN_PACKAGE
        appendLine("import $domain.params.${model.name}")
        appendLine("import $SERIALIZATION_PACKAGE.StoredParameterValues")
        if (!isVideo) {
            appendLine("import $SERIALIZATION_PACKAGE.storedFieldOrder")
            appendLine("import $SERIALIZATION_PACKAGE.storedParameterValues")
        }
        appendLine()
        appendLine("internal object ${model.owner}Codec {")
        val hasArray = model.fields.any { it.isArray }
        if (hasArray) {
            appendLine("    val Default get(): ${model.name} {")
            appendLine("        fieldOrder")
            appendLine("        return ${model.name}(")
        } else {
            appendLine("    val Default by lazy {")
            appendLine("        fieldOrder")
            appendLine("        ${model.name}(")
        }
        val indent = "        "
        appendLine(model.fields.joinToString(",\n") { "$indent    ${it.name} = ${it.source}.default" })
        appendLine("$indent)")
        appendLine("    }")
        appendLine()
        appendLine("    val fieldOrder by lazy {")
        appendLine("        ${model.owner}.parameters.orderedFields(")
        appendLine(model.fields.joinToString(",\n") { "            ${it.reference}" })
        appendLine("        )")
        appendLine("    }")
        appendLine()
        if (!isVideo) {
            appendLine("    private val storedFieldOrder by lazy {")
            appendLine("        ${model.inputType.removeSuffix(".Value")}::class.storedFieldOrder()")
            appendLine("    }")
            appendLine()
        }
        appendLine("    fun from(value: ${model.inputType}): ${model.name} {")
        appendLine("        fieldOrder")
        appendLine("        return value as? ${model.name} ?: ${model.name}(")
        appendLine(model.fields.joinToString(",\n") { "            ${it.name} = value.${it.name}" })
        appendLine("        )")
        appendLine("    }")
        if (!isVideo) {
            appendLine()
            if (model.fields.any { it.hasConcreteTypeArguments }) {
                appendLine("    @Suppress(\"UNCHECKED_CAST\")")
            }
            appendLine("    fun readStoredValue(value: Any?): ${model.name}? {")
            appendLine("        val stored = storedParameterValues(value, storedFieldOrder.size) ?: return null")
            appendLine("        return ${model.name}(")
            appendLine(model.fields.joinToString(",\n") { field ->
                val storedValue = "stored[storedFieldOrder.indexOf(${field.reference})]"
                val decoded = if (field.nullable) {
                    "$storedValue?.let { it as? ${field.type.removeSuffix("?")} ?: return null }"
                } else "$storedValue as? ${field.type} ?: return null"
                "            ${field.name} = if (${field.reference} !in storedFieldOrder) ${field.source}.default else $decoded"
            })
            appendLine("        )")
            appendLine("    }")
        }
        appendLine()
        appendLine("    fun decode(value: String): ${model.name} {")
        if (isVideo) appendLine("        require(${model.owner}.parameters.isSerializable)")
        val order = if (isVideo) "fieldOrder" else "fieldOrder, storedFieldOrder"
        appendLine("        val fields = StoredParameterValues(value, $order)")
        appendLine("        return ${model.name}(")
        appendLine(model.fields.joinToString(",\n") { field ->
            val nullable = if (field.nullable) ", nullable = true" else ""
            "            ${field.name} = fields.read(${field.reference}, ${field.source}$nullable)"
        })
        if (isVideo) {
            appendLine("        ).also { require(${model.owner}.parameters.isValid(it)) }")
        } else appendLine("        )")
        appendLine("    }")
        appendLine("}")
    }

    private fun Appendable.appendUiFilter(spec: FilterSpec, name: String) {
        appendLine("import ${spec.modelPackage}.${spec.name}")
        val singleField = spec.fields.singleOrNull()
        val singleInt = spec.isVideo && singleField?.kind == FieldKind.Integer
        appendLine(if (spec.isVideo) "import $VIDEO_FILTER" else "import $FILTER")
        if (singleInt) appendLine("import kotlin.math.roundToInt")
        if (spec.domain == "Filter.RawGmic") {
            appendLine("import androidx.compose.runtime.getValue")
            appendLine("import androidx.compose.runtime.mutableStateOf")
            appendLine("import androidx.compose.runtime.setValue")
            appendLine("import $PACKAGE.core.domain.model.ImageModel")
        }
        if (spec.hasGeneratedEditor) {
            appendLine("import androidx.compose.foundation.layout.Column")
            appendLine("import androidx.compose.foundation.layout.padding")
            appendLine("import androidx.compose.runtime.Composable")
            appendLine("import androidx.compose.ui.Modifier")
            appendLine("import androidx.compose.ui.unit.dp")
            appendLine("import $PACKAGE.feature.filters.presentation.components.FilterFieldItem")
            appendLine("import $PACKAGE.feature.filters.presentation.components.requireFieldEditors")
        }
        appendLine()
        val base = if (spec.isVideo) "UiVideoFilter" else "UiFilter"
        if (spec.isVideo) append("internal ")
        append("class $name")
        if (!spec.empty) {
            appendLine("(")
            appendLine("    override val value: ${spec.valueType} = ${spec.defaultValue}")
            append(")")
        }
        appendLine(" : $base<${spec.domainValueType}>(")
        appendLine("    schema = ${spec.name},")
        if (spec.isVideo) {
            val fields = if (spec.empty) "$MODEL_PACKAGE.structuredParameters {}"
            else "${spec.name}.parameters"
            appendLine("    parameters = $fields,")
        }
        appendLine("""    serializationKey = "${spec.uiKey}",""")
        appendLine(if (spec.empty) "    value = ${spec.defaultValue}" else "    value = value")
        append("), ${spec.domain}")
        if (spec.hasGeneratedEditor && !spec.isVideo) append(", FilterParameterEditor")
        appendLine(" {")
        if (spec.hasGeneratedEditor) {
            appendLine("    init {")
            appendLine("        ${spec.codecType}.fieldOrder")
            appendLine("        requireFieldEditors(${spec.name}.parameters)")
            appendLine("    }")
            appendLine()
        }
        appendLine("    override fun recreate(value: Any?): $name = ${spec.createUiFilter}")
        if (spec.isVideo) {
            appendLine()
            appendLine("    override val transformation by lazy { ${spec.name}(value = value) }")
        }
        if (spec.domain == "Filter.RawGmic") {
            appendLine()
            appendLine("    override var auxiliaryImages: List<ImageModel> by mutableStateOf(emptyList())")
        }
        if (singleField != null && (singleField.kind == FieldKind.Number || singleInt)) {
            val read =
                if (singleInt) "value.${singleField.name}.toFloat()" else "value.${singleField.name}"
            val write = if (singleInt) "value.roundToInt()" else "value"
            appendLine()
            appendLine("    override val singleNumber get() = $read")
            appendLine("    override fun withSingleNumber(value: Float) = this.value.copy(${singleField.name} = $write)")
        }
        if (spec.hasGeneratedEditor) appendEditor(spec)
        appendLine("}")
    }

    private fun Appendable.appendEditor(spec: FilterSpec) {
        appendLine()
        appendLine("    @Composable")
        appendLine("    override fun ParamsItem(onFilterChange: (Any) -> Unit, previewOnly: Boolean) {")
        appendLine("        Column(modifier = Modifier.padding(8.dp)) {")
        appendLine("            ${spec.codecType}.fieldOrder.forEach { property ->")
        appendLine("                when (property) {")
        spec.fields.forEach { field ->
            appendLine("                    ${field.reference} -> FilterFieldItem(")
            appendLine("                        property = ${field.reference},")
            appendLine("                        field = ${field.source},")
            appendLine("                        value = value.${field.name},")
            appendLine("                        filter = this@${spec.uiName},")
            appendLine("                        previewOnly = previewOnly")
            appendLine("                    ) { onFilterChange(value.copy(${field.name} = it)) }")
        }
        appendLine("                }")
        appendLine("            }")
        appendLine("        }")
        appendLine("    }")
    }

    private fun Appendable.appendMappings(
        specs: List<FilterSpec>,
        name: String,
        type: String = name,
        emit: Appendable.(FilterSpec) -> Unit
    ) {
        val function = name.replaceFirstChar(Char::lowercase) + "s"
        val chunks = specs.chunked(64)
        appendLine("internal fun $function(): List<$type> = buildList {")
        chunks.indices.forEach { appendLine("    addAll($function$it())") }
        appendLine("}")
        chunks.forEachIndexed { index, chunk ->
            appendLine()
            appendLine("private fun $function$index(): List<$type> = listOf(")
            chunk.forEach { emit(it) }
            appendLine(")")
        }
    }

    private fun Appendable.appendRegistration(spec: FilterSpec) {
        appendLine("    FilterRegistration<${spec.name}>(")
        appendLine("        type = ${spec.domain}::class,")
        appendLine("        implementation = ${spec.name}::class,")
        appendLine("""        transformationKey = "$MODEL_PACKAGE.${spec.name}",""")
        if (spec.uiName != null) appendLine("""        storedKey = "${spec.uiKey}",""")
        if (spec.model != null) {
            appendLine("""        paramsKey = "${spec.model.name}",""")
            appendLine("        decodeParams = ${spec.codecType}::decode,")
            appendLine("        readStoredParams = ${spec.codecType}::readStoredValue,")
            appendLine("        encodeParams = { ${spec.typedValue("it")}?.let(${spec.name}.parameters::encode) },")
            appendLine("        normalizeParams = { ${spec.typedValue("it")} },")
            appendLine("        cacheParams = { ${spec.typedValue("it")}?.let(${spec.name}.parameters::cacheKey) },")
        }
        val callback = "onError = { error -> owner?.pushError(error) }"
        val args = if (spec.onError) ", $callback" else ""
        val owner = if (spec.onError) "owner" else "_"
        val value = if (spec.empty) "_" else "value"
        appendLine("        createTransformation = { $value, $owner ->")
        if (!spec.empty) appendLine("            val typed = ${spec.typedValue("value")}")
        if (spec.empty) {
            appendLine("            ${spec.name}(value = ${spec.defaultValue}$args)")
        } else if (spec.uiName == null) {
            appendLine("            typed?.let { ${spec.name}(value = it$args) }")
        } else {
            appendLine("            ${spec.name}(value = typed ?: ${spec.defaultValue}$args)")
        }
        appendLine("        }")
        appendLine("    ),")
    }

    private fun Appendable.appendUiRegistration(spec: FilterSpec, type: String) {
        appendLine("    $type(")
        appendLine("        type = ${spec.domain}::class,")
        appendLine("""        key = "${spec.uiKey}",""")
        if (spec.isVideo) {
            val group = if (spec.group in customGroups) spec.group else "Group.${spec.group}"
            appendLine("        group = $group,")
            appendLine("        implementation = ${spec.modelPackage}.${spec.name}::class,")
            if (spec.model != null) {
                val parameters = "${spec.modelPackage}.${spec.name}.parameters"
                appendLine("""        paramsKey = "${spec.model.name}",""")
                appendLine("        decodeParams = ${spec.codecType}::decode,")
                appendLine("        encodeParams = { ${spec.typedValue("it")}?.takeIf($parameters::isValid)?.let($parameters::encode) },")
            }
        } else appendLine("""        group = "${spec.group}",""")
        val parameter = if (spec.empty) "_" else "value"
        appendLine("        create = { $parameter -> ${spec.createUiFilter} }")
        appendLine("    ),")
    }

    private data class FilterSpec(
        val name: String,
        val group: String,
        val filterName: String,
        val onError: Boolean,
        val customEditor: Boolean,
        val model: ParameterModel?,
        val source: KSFile,
        val isVideo: Boolean
    ) {
        private val domainPackage get() = if (isVideo) VIDEO_DOMAIN_PACKAGE else DOMAIN_PACKAGE
        private val contract get() = if (isVideo) "VideoFilter" else "Filter"
        val domain get() = "$contract.$filterName"
        val modelPackage get() = if (isVideo) VIDEO_MODEL_PACKAGE else MODEL_PACKAGE
        val domainValueType get() = "$domainPackage.$domain.Value"
        val uiName get() = if (group == FilterGroups.HIDDEN) null else "Ui$name"
        val empty get() = model == null
        val valueType get() = "$domainPackage.params.${requireNotNull(model).name}"
        val fields get() = model?.fields.orEmpty()
        val hasGeneratedEditor
            get() = group != FilterGroups.HIDDEN && !customEditor && fields.isNotEmpty()
        val codecType get() = "$modelPackage.${name}Codec"
        val defaultValue
            get() = if (empty) {
                "$domainPackage.${contract}Values.${filterName.factoryName()}()"
            } else "$codecType.Default"

        fun typedValue(value: String): String =
            "($value as? ${requireNotNull(model).inputType})?.let($codecType::from)"

        val createUiFilter
            get() = if (empty) "$uiName()" else "$uiName(${typedValue("value")} ?: $defaultValue)"
        val uiKey get() = if (isVideo) "$VIDEO_UI_PACKAGE.$uiName" else "$UI_PACKAGE.$uiName"
    }

    private data class ParameterModel(
        val name: String,
        val inputType: String,
        val owner: String,
        val fields: List<Field>
    )

    private data class Field(
        val name: String,
        val kind: FieldKind,
        val type: String,
        val reference: String,
        val owner: String,
        val nullable: Boolean,
        val hasConcreteTypeArguments: Boolean
    ) {
        val source get() = "$owner.parameters.field($reference)"
        val isArray get() = type.removeSuffix("?") == "kotlin.FloatArray"
    }

    private enum class FieldKind(val qualifiedType: String?) {
        Number("kotlin.Float"),
        Integer("kotlin.Int"),
        Color("$PACKAGE.core.domain.model.ColorModel"),
        Custom(null)
    }

    private companion object {
        private const val PACKAGE = "com.t8rin.imagetoolbox"
        private const val ANNOTATION = "$PACKAGE.core.ksp.annotations.FilterDefinition"
        private const val DOMAIN_PACKAGE = "$PACKAGE.core.filters.domain.model"
        private const val FILTER = "$DOMAIN_PACKAGE.Filter"
        private const val MODEL_PACKAGE = "$PACKAGE.feature.filters.data.model"
        private const val VIDEO_PACKAGE = "$PACKAGE.feature.video_tools"
        private const val VIDEO_DOMAIN_PACKAGE = "$VIDEO_PACKAGE.domain.model"
        private const val VIDEO_FILTER = "$VIDEO_DOMAIN_PACKAGE.VideoFilter"
        private const val VIDEO_MODEL_PACKAGE = "$VIDEO_PACKAGE.data.effects.filters.model"
        private const val VIDEO_UI_PACKAGE = "$VIDEO_PACKAGE.presentation.filters.components.model"
        private const val UI_PACKAGE = "$PACKAGE.core.filters.presentation.model"
        private const val PRESENTATION_PACKAGE = "$PACKAGE.feature.filters.presentation.model"
        private const val SERIALIZATION_PACKAGE =
            "$PACKAGE.feature.filters.data.utils.serialization"
        private const val SHADER_PACKAGE = "$PACKAGE.feature.filters.data.utils.gpu"
        private val commonGroups = setOf(
            FilterGroups.SIMPLE,
            FilterGroups.COLOR,
            FilterGroups.LUT,
            FilterGroups.LIGHT,
            FilterGroups.ENHANCEMENT,
            FilterGroups.ARTISTIC,
            FilterGroups.FRAMES,
            FilterGroups.EFFECTS,
            FilterGroups.BLUR,
            FilterGroups.PIXELATION,
            FilterGroups.DISTORTION,
            FilterGroups.GLITCH,
            FilterGroups.GEOMETRY,
            FilterGroups.DITHERING
        )
        private val customGroups = setOf(FilterGroups.CINEMA, FilterGroups.TEMPORAL)
        private val photoGroups = commonGroups + FilterGroups.HIDDEN
        private val videoGroups = commonGroups + customGroups
    }
}

private val factoryPrefix = Regex("^[A-Z]+(?=[A-Z][a-z]|[0-9]|$)|^[A-Z]")

internal fun String.factoryName(): String = factoryPrefix.replace(this) { it.value.lowercase() }

internal tailrec fun KSType.expandedType(): KSType {
    val alias = declaration as? KSTypeAlias ?: return this
    return alias.type.resolve().expandedType()
}

internal fun KSType.renderType(): String {
    val declarationName = declaration.qualifiedName?.asString()
        ?: declaration.simpleName.asString()

    val argumentsRendered = arguments.takeIf { it.isNotEmpty() }
        ?.joinToString(", ") { argument ->
            val type = argument.type?.resolve()
            if (type == null || argument.variance == Variance.STAR) {
                "*"
            } else {
                val rendered = type.renderType()
                when (argument.variance) {
                    Variance.COVARIANT -> "out $rendered"
                    Variance.CONTRAVARIANT -> "in $rendered"
                    else -> rendered
                }
            }
        }
        ?.let { "<$it>" }
        ?: ""

    val nullable = if (isMarkedNullable) "?" else ""

    return declarationName + argumentsRendered + nullable
}