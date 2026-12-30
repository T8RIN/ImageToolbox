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

import com.google.devtools.ksp.getClassDeclarationByName
import com.google.devtools.ksp.getDeclaredProperties
import com.google.devtools.ksp.isPublic
import com.google.devtools.ksp.processing.Dependencies
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.processing.SymbolProcessor
import com.google.devtools.ksp.processing.SymbolProcessorEnvironment
import com.google.devtools.ksp.processing.SymbolProcessorProvider
import com.google.devtools.ksp.symbol.ClassKind
import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSDeclaration
import com.google.devtools.ksp.symbol.KSDeclarationContainer
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import com.google.devtools.ksp.symbol.KSType
import com.google.devtools.ksp.symbol.Modifier
import com.google.devtools.ksp.symbol.Variance

internal class ScreenProcessor : SymbolProcessorProvider {
    override fun create(environment: SymbolProcessorEnvironment): SymbolProcessor =
        ScreenProcessorImpl(environment)
}

private class ScreenProcessorImpl(
    private val environment: SymbolProcessorEnvironment
) : SymbolProcessor {

    private val codeGenerator = environment.codeGenerator
    private var generated = false

    override fun process(resolver: Resolver): List<KSAnnotated> {
        if (generated) return emptyList()
        generated = true

        val contract = resolver.getClassDeclarationByName("$NAVIGATION.ScreenComponent")
            ?.asStarProjectedType() ?: return emptyList()
        val screenType = resolver.getClassDeclarationByName(SCREEN)?.asStarProjectedType()
            ?: return emptyList()
        val contextType = resolver.getClassDeclarationByName("com.arkivanov.decompose.ComponentContext")
            ?.asStarProjectedType()
        val hostType = resolver.getClassDeclarationByName("$NAVIGATION.ScreenHost")?.asStarProjectedType()
        val backType = resolver.callbackType()
        val navigateType = resolver.callbackType(screenType)

        val routes = mutableSetOf<String>()
        resolver.getSymbolsWithAnnotation("dagger.assisted.AssistedInject")
            .filterIsInstance<KSFunctionDeclaration>()
            .forEach { constructor ->
                val component = constructor.parentDeclaration as? KSClassDeclaration ?: return@forEach
                if (!contract.isAssignableFrom(component.asStarProjectedType())) return@forEach

                val parameters = constructor.parameters.filter { parameter ->
                    parameter.annotations.any {
                        it.annotationType.resolve().declaration.qualifiedName?.asString() == "dagger.assisted.Assisted"
                    }
                }
                val screen = parameters.firstOrNull { screenType.isAssignableFrom(it.type.resolve()) }
                val routeType = screen?.type ?: component.getDeclaredProperties()
                    .firstOrNull { it.simpleName.asString() == "screen" }?.type
                val route = routeType?.resolve()?.expandedType()?.declaration as? KSClassDeclaration
                val name = route?.qualifiedName?.asString()
                val base = route?.routeBase()
                if (route == null || name == null || base == null ||
                    (screen == null && route.classKind != ClassKind.OBJECT)
                ) {
                    environment.logger.error("Expected an @Assisted screen of a concrete Screen type or a Screen object getter", component)
                    return@forEach
                }
                if (!routes.add(name)) {
                    environment.logger.error("Duplicate component for $name", component)
                    return@forEach
                }
                val routeClass = route.asStarProjectedType()
                val seen = mutableSetOf<KSType>()
                val arguments = parameters.map { parameter ->
                    val key = requireNotNull(parameter.name).asString()
                    val type = parameter.type.resolve()
                    if (!seen.add(type)) {
                        environment.logger.error("Duplicate @Assisted parameter of type $type", parameter)
                        return@forEach
                    }
                    when (type) {
                        routeClass -> Argument(key, name, "screen as $name")
                        contextType -> Argument(key, "ComponentContext", "componentContext")
                        hostType -> Argument(key, "ScreenHost", "host")
                        backType -> Argument(key, "() -> Unit", "host::navigateBack")
                        navigateType -> Argument(
                            key,
                            "(Screen) -> Unit",
                            "if (screen.replaceOnNavigate) host::replaceTo else host::navigateTo"
                        )
                        else -> {
                            environment.logger.error("Unsupported @Assisted parameter $key of type $type", parameter)
                            return@forEach
                        }
                    }
                }
                generateRegistration(component, route, arguments, base == TOOL)
            }

        resolver.getNewFiles().flatMap { it.classes() }
            .filter { it.qualifiedName?.asString() !in routes && it.routeBase() != null }
            .forEach { route ->
                environment.logger.error("Missing ScreenComponent for ${route.qualifiedName?.asString()}", route)
            }
        return emptyList()
    }

    private fun Resolver.callbackType(vararg parameters: KSType): KSType {
        val function = requireNotNull(getClassDeclarationByName("kotlin.Function${parameters.size}"))
        return function.asType(
            (parameters.toList() + builtIns.unitType).map { type ->
                getTypeArgument(createKSTypeReferenceFromKSType(type), Variance.INVARIANT)
            }
        )
    }

    private fun KSDeclarationContainer.classes(): Sequence<KSClassDeclaration> =
        declarations.filterIsInstance<KSClassDeclaration>().flatMap { sequenceOf(it) + it.classes() }

    private fun KSClassDeclaration.routeBase(): String? {
        if (Modifier.DATA !in modifiers && classKind != ClassKind.OBJECT) return null

        return superTypes.map { it.resolve().expandedType().declaration.qualifiedName?.asString() }
            .firstOrNull { it == TOOL || it == PAGE }
    }

    private val KSDeclaration.isPublicApi: Boolean
        get() = generateSequence(this) { it.parentDeclaration }.all { it.isPublic() }

    private fun generateRegistration(
        component: KSClassDeclaration,
        route: KSClassDeclaration,
        arguments: List<Argument>,
        isTool: Boolean
    ) {
        val serializable = route.annotations.any {
            it.annotationType.resolve().declaration.qualifiedName?.asString() == "kotlinx.serialization.Serializable"
        }
        if (!serializable) {
            environment.logger.error("Missing @Serializable on ${route.simpleName.asString()}", route)
            return
        }
        if (isTool) {
            route.primaryConstructor?.parameters?.firstOrNull { !it.hasDefault }?.let { parameter ->
                environment.logger.error(
                    "Screen.entries requires a default value for ${route.simpleName.asString()}.${parameter.name?.asString()}",
                    parameter
                )
                return
            }
        }

        val type = requireNotNull(route.qualifiedName).asString()
        val routePackage = route.packageName.asString()
        val prefix = type.removePrefix("$routePackage.").replace('.', '_')
        val factory = "${prefix}Factory"

        // Keep the route and its component in the same incremental processing round.
        val sources = listOfNotNull(component.containingFile, route.containingFile).distinct()
        codeGenerator.createNewFile(
            dependencies = Dependencies(false, *sources.toTypedArray()),
            packageName = "$routePackage.factories",
            fileName = factory
        ).bufferedWriter().use { writer ->
            writer.appendLine("package $routePackage.factories")
            writer.appendLine()
            writer.appendLine("import com.arkivanov.decompose.ComponentContext")
            writer.appendLine("import $SCREEN")
            writer.appendLine("import $NAVIGATION.ScreenComponent")
            writer.appendLine("import $NAVIGATION.ScreenHost")
            writer.appendLine("import $NAVIGATION.ScreenRegistration")
            writer.appendLine()
            writer.appendLine("@dagger.assisted.AssistedFactory")
            val visibility = if (component.isPublicApi && route.isPublicApi) "" else "internal "
            writer.appendLine("${visibility}fun interface $factory {")
            writer.appendLine("    operator fun invoke(")
            arguments.forEach { writer.appendLine("        `${it.name}`: ${it.type},") }
            writer.appendLine("    ): ${component.qualifiedName!!.asString()}")
            writer.appendLine("}")
            writer.appendLine()
            writer.appendLine("@dagger.Module")
            writer.appendLine("@dagger.hilt.InstallIn(dagger.hilt.components.SingletonComponent::class)")
            writer.appendLine("internal object ${prefix}Module {")
            writer.appendLine("    @dagger.Provides")
            writer.appendLine("    @dagger.multibindings.IntoMap")
            writer.appendLine("    @dagger.multibindings.ClassKey($type::class)")
            writer.appendLine("    fun registration(factory: javax.inject.Provider<$factory>): ScreenRegistration = object : ScreenRegistration {")
            if (isTool) {
                val constructor = if (route.classKind == ClassKind.OBJECT) "" else "()"
                writer.appendLine("        override val entry: Screen get() = $type$constructor")
                route.inputExpression(type)?.let { expression ->
                    writer.appendLine("        override fun withInput(screen: Screen, uris: List<android.net.Uri>): Screen? =")
                    writer.appendLine("            $expression")
                }
            }
            writer.appendLine("        override fun registerSerializers(builder: kotlinx.serialization.modules.PolymorphicModuleBuilder<Screen>) {")
            writer.appendLine("            builder.subclass($type::class, $type.serializer())")
            writer.appendLine("        }")
            writer.appendLine("        override fun create(")
            writer.appendLine("            screen: Screen,")
            writer.appendLine("            host: ScreenHost,")
            writer.appendLine("            componentContext: ComponentContext")
            writer.appendLine("        ): ScreenComponent = factory.get()(")
            arguments.forEach { writer.appendLine("            `${it.name}` = ${it.value},") }
            writer.appendLine("        )")
            writer.appendLine("    }")
            writer.appendLine("}")
        }
    }

    private fun KSClassDeclaration.inputExpression(type: String): String? =
        primaryConstructor?.parameters?.firstNotNullOfOrNull { parameter ->
            val input = parameter.type.resolve().expandedType()
            when (parameter.name?.asString()) {
                "uris" if input.declaration.qualifiedName?.asString() == "kotlin.collections.List" &&
                    input.arguments.single().type?.resolve()?.expandedType()?.declaration
                        ?.qualifiedName?.asString() == URI -> "(screen as $type).copy(uris = uris)"

                "uri" if input.declaration.qualifiedName?.asString() == URI ->
                    "if (uris.isEmpty()) screen else uris.singleOrNull()?.let { (screen as $type).copy(uri = it) }"

                else -> null
            }
        }

    private data class Argument(
        val name: String,
        val type: String,
        val value: String
    )

    private companion object {
        const val URI = "android.net.Uri"
        const val NAVIGATION = "com.t8rin.imagetoolbox.core.ui.utils.navigation"
        const val SCREEN = "$NAVIGATION.Screen"
        const val TOOL = "$SCREEN.Tool"
        const val PAGE = "$SCREEN.Page"
    }
}