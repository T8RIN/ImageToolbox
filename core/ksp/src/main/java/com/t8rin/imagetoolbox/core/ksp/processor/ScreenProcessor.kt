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
import com.google.devtools.ksp.getDeclaredFunctions
import com.google.devtools.ksp.getDeclaredProperties
import com.google.devtools.ksp.processing.Dependencies
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.processing.SymbolProcessor
import com.google.devtools.ksp.processing.SymbolProcessorEnvironment
import com.google.devtools.ksp.processing.SymbolProcessorProvider
import com.google.devtools.ksp.symbol.ClassKind
import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSFile
import com.google.devtools.ksp.symbol.KSFunctionDeclaration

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

        val screen = resolver.getClassDeclarationByName(SCREEN) ?: return emptyList()
        val root = resolver.getClassDeclarationByName("$PRESENTATION.screenLogic.RootComponent")
        when {
            screen.containingFile != null -> generateCatalog(screen)
            root?.containingFile != null -> generateProvider(resolver, screen, root)
            else -> generateFactories(resolver)
        }
        return emptyList()
    }

    private fun generateCatalog(screen: KSClassDeclaration) {
        val tools = screen.routes().filter { route ->
            route.getDeclaredProperties().any { it.simpleName.asString() == "group" }
        }

        codeGenerator.createNewFile(
            dependencies = Dependencies(true, *tools.sources(screen)),
            packageName = NAVIGATION,
            fileName = "RegisteredScreens"
        ).bufferedWriter().use { writer ->
            writer.appendLine("package $NAVIGATION")
            writer.appendLine()
            writer.appendLine("internal val registeredScreens: List<Screen> by lazy {")
            writer.appendLine("    listOf(")
            tools.forEach { tool ->
                val constructor = if (tool.classKind == ClassKind.OBJECT) "" else "()"
                writer.appendLine("        Screen.${tool.route}$constructor,")
            }
            writer.appendLine("    )")
            writer.appendLine("}")
            writer.appendLine()
            writer.appendLine("internal fun Screen.withInput(uris: List<android.net.Uri>): Screen? = when (this) {")
            tools.forEach { tool ->
                val argument = tool.primaryConstructor?.parameters?.firstNotNullOfOrNull { parameter ->
                    val type = parameter.type.resolve().expandedType()
                    when (parameter.name?.asString()) {
                        "uris" if type.declaration.qualifiedName?.asString() == "kotlin.collections.List" &&
                            type.arguments.single().type?.resolve()?.expandedType()?.declaration
                                ?.qualifiedName?.asString() == URI -> "copy(uris = uris)"

                        "uri" if type.declaration.qualifiedName?.asString() == URI ->
                            "if (uris.isEmpty()) this else uris.singleOrNull()?.let { copy(uri = it) }"

                        else -> null
                    }
                } ?: return@forEach
                writer.appendLine("    is Screen.${tool.route} -> $argument")
            }
            writer.appendLine("    else -> null")
            writer.appendLine("}")
        }
    }

    private fun generateFactories(resolver: Resolver) {
        val contract = resolver.getClassDeclarationByName("$NAVIGATION.ScreenComponent")
            ?.asStarProjectedType() ?: return
        val factories = mutableSetOf<String>()
        resolver.getSymbolsWithAnnotation("dagger.assisted.AssistedInject")
            .filterIsInstance<KSFunctionDeclaration>()
            .forEach { constructor ->
                val component = constructor.parentDeclaration as? KSClassDeclaration ?: return@forEach
                if (!contract.isAssignableFrom(component.asStarProjectedType())) return@forEach

                val parameters = constructor.parameters.filter { parameter ->
                    parameter.annotations.any {
                        it.annotationType.resolve().declaration.qualifiedName?.asString() == "dagger.assisted.Assisted"
                    }
                }.map { requireNotNull(it.name).asString() }

                val screen = constructor.parameters.firstOrNull { it.name?.asString() == "screen" }
                    ?.type ?: component.getDeclaredProperties()
                    .firstOrNull { it.simpleName.asString() == "screen" }?.type
                val route = screen?.resolve()?.declaration as? KSClassDeclaration
                if (route?.qualifiedName?.asString()?.startsWith("$SCREEN.") != true ||
                    ("screen" !in parameters && route.classKind != ClassKind.OBJECT)
                ) {
                    environment.logger.error("Expected an @Assisted screen of a concrete Screen type or a Screen object getter", component)
                    return@forEach
                }
                if (!factories.add(route.factory)) {
                    environment.logger.error("Duplicate component for Screen.${route.route}", component)
                    return@forEach
                }
                val arguments = parameters.map { name ->
                    val type = when (name) {
                        "screen" -> "Screen.${route.route}"
                        "host" -> "ScreenHost"
                        "componentContext" -> "ComponentContext"
                        "onGoBack" -> "() -> Unit"
                        "onNavigate" -> "(Screen) -> Unit"
                        else -> {
                            environment.logger.error("Unsupported assisted parameter $name", constructor)
                            return@forEach
                        }
                    }
                    "$name: $type"
                }
                codeGenerator.createNewFile(
                    dependencies = Dependencies(false, requireNotNull(component.containingFile)),
                    packageName = FACTORIES,
                    fileName = route.factory
                ).bufferedWriter().use { writer ->
                    writer.appendLine("package $FACTORIES")
                    writer.appendLine()
                    if ("componentContext" in parameters) {
                        writer.appendLine("import com.arkivanov.decompose.ComponentContext")
                    }
                    if ("screen" in parameters || "onNavigate" in parameters) {
                        writer.appendLine("import $SCREEN")
                    }
                    if ("host" in parameters) {
                        writer.appendLine("import $NAVIGATION.ScreenHost")
                    }
                    writer.appendLine()
                    writer.appendLine("@dagger.assisted.AssistedFactory")
                    writer.appendLine("fun interface ${route.factory} {")
                    writer.appendLine("    operator fun invoke(")
                    arguments.forEach { writer.appendLine("        $it,") }
                    writer.appendLine("    ): ${component.qualifiedName!!.asString()}")
                    writer.appendLine("}")
                }
            }
    }

    private fun generateProvider(
        resolver: Resolver,
        screen: KSClassDeclaration,
        root: KSClassDeclaration
    ) {
        val factories = screen.routes().associateWith { route ->
            val factory = resolver.getClassDeclarationByName("$FACTORIES.${route.factory}")
            if (factory == null) {
                environment.logger.error("Missing ScreenComponent for Screen.${route.route}", root)
                return
            }
            factory.getDeclaredFunctions().single { it.simpleName.asString() == "invoke" }
        }

        codeGenerator.createNewFile(
            dependencies = Dependencies(true, requireNotNull(root.containingFile)),
            packageName = ROOT,
            fileName = "ChildProvider"
        ).bufferedWriter().use { writer ->
            writer.appendLine("package $ROOT")
            writer.appendLine()
            writer.appendLine("import com.arkivanov.decompose.ComponentContext")
            writer.appendLine("import $SCREEN")
            writer.appendLine("import $NAVIGATION.ScreenComponent")
            writer.appendLine("import $NAVIGATION.ScreenHost")
            writer.appendLine("import $FACTORIES.*")
            writer.appendLine()
            writer.appendLine("class ChildProvider @javax.inject.Inject constructor(")
            factories.keys.forEach {
                writer.appendLine("    private val ${it.variable}: ${it.factory},")
            }
            writer.appendLine(") {")
            writer.appendLine("    fun createChild(")
            writer.appendLine("        host: ScreenHost,")
            writer.appendLine("        config: Screen,")
            writer.appendLine("        componentContext: ComponentContext")
            writer.appendLine("    ): ScreenComponent = when (config) {")
            factories.forEach { [route, factory] ->
                writer.appendLine("        is Screen.${route.route} -> ${route.variable}(")
                factory.parameters.forEach { parameter ->
                    val name = parameter.name!!.asString()
                    val value = when (name) {
                        "screen" -> "config"
                        "onGoBack" -> "host::navigateBack"
                        "onNavigate" -> "if (config.replaceOnNavigate) host::replaceTo else host::navigateTo"
                        else -> name
                    }
                    writer.appendLine("            $name = $value,")
                }
                writer.appendLine("        )")
            }
            writer.appendLine("    }")
            writer.appendLine("}")
        }
    }

    private fun KSClassDeclaration.routes() = getSealedSubclasses().sortedBy { it.route }.toList()

    private fun List<KSClassDeclaration>.sources(screen: KSClassDeclaration): Array<KSFile> =
        (this + screen).mapNotNull { it.containingFile }.distinct().toTypedArray()

    private val KSClassDeclaration.route
        get() = qualifiedName!!.asString().removePrefix("$SCREEN.")

    private val KSClassDeclaration.factory
        get() = "${route.replace('.', '_')}ScreenFactory"

    private val KSClassDeclaration.variable
        get() = factory.replaceFirstChar { it.lowercase() }

    private companion object {
        const val URI = "android.net.Uri"
        const val NAVIGATION = "com.t8rin.imagetoolbox.core.ui.utils.navigation"
        const val SCREEN = "$NAVIGATION.Screen"
        const val FACTORIES = "$NAVIGATION.factories"
        const val PRESENTATION = "com.t8rin.imagetoolbox.feature.root.presentation"
        const val ROOT = "$PRESENTATION.components.navigation"
    }
}