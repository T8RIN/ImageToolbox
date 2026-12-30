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
import com.google.devtools.ksp.processing.Dependencies
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.processing.SymbolProcessor
import com.google.devtools.ksp.processing.SymbolProcessorEnvironment
import com.google.devtools.ksp.processing.SymbolProcessorProvider
import com.google.devtools.ksp.symbol.ClassKind
import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.Modifier

internal class HelpContributorProcessor : SymbolProcessorProvider {
    override fun create(environment: SymbolProcessorEnvironment): SymbolProcessor =
        object : SymbolProcessor {
            override fun process(resolver: Resolver): List<KSAnnotated> {
                val contract = resolver.getClassDeclarationByName(CONTRIBUTOR)?.asStarProjectedType()
                    ?: return emptyList()

                for (file in resolver.getNewFiles()) {
                    for (declaration in file.declarations.filterIsInstance<KSClassDeclaration>()) {
                        if (declaration.classKind == ClassKind.INTERFACE ||
                            !contract.isAssignableFrom(declaration.asStarProjectedType())
                        ) continue

                        if (declaration.classKind != ClassKind.OBJECT || Modifier.PRIVATE in declaration.modifiers) {
                            environment.logger.error("HelpContributor requires a visible object", declaration)
                            continue
                        }

                        val packageName = file.packageName.asString()
                        val name = declaration.simpleName.asString()
                        val module = "${name}Module"
                        environment.codeGenerator.createNewFile(
                            dependencies = Dependencies(false, file),
                            packageName = packageName,
                            fileName = module
                        ).bufferedWriter().use { writer ->
                            writer.appendLine("package $packageName")
                            writer.appendLine()
                            writer.appendLine("import $CONTRIBUTOR")
                            writer.appendLine()
                            writer.appendLine("@dagger.Module")
                            writer.appendLine("@dagger.hilt.InstallIn(dagger.hilt.components.SingletonComponent::class)")
                            writer.appendLine("internal object $module {")
                            writer.appendLine("    @dagger.Provides")
                            writer.appendLine("    @dagger.multibindings.IntoSet")
                            writer.appendLine("    fun contributor(): HelpContributor = $name")
                            writer.appendLine("}")
                        }
                    }
                }
                return emptyList()
            }
        }

    private companion object {
        const val CONTRIBUTOR = "com.t8rin.imagetoolbox.core.ui.utils.help.HelpContributor"
    }
}