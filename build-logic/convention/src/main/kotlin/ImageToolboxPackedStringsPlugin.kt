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

import com.android.build.api.instrumentation.AsmClassVisitorFactory
import com.android.build.api.instrumentation.ClassContext
import com.android.build.api.instrumentation.ClassData
import com.android.build.api.instrumentation.InstrumentationParameters
import com.android.build.api.instrumentation.InstrumentationScope
import com.android.build.api.variant.AndroidComponentsExtension
import com.android.build.api.variant.DeviceTest
import com.android.build.api.variant.Variant
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.objectweb.asm.ClassVisitor
import org.objectweb.asm.MethodVisitor
import org.objectweb.asm.Opcodes

class ImageToolboxPackedStringsPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        target.extensions.getByType(AndroidComponentsExtension::class.java).onVariants { variant ->
            variant.components.filter { it is Variant || it is DeviceTest }.forEach { component ->
                component.instrumentation.transformClassesWith(
                    PackedStringsVisitorFactory::class.java,
                    InstrumentationScope.PROJECT
                ) {}
            }
        }
    }
}

private const val PACKED = "com/t8rin/imagetoolbox/core/resources/PackedStringsKt"
private const val CONTEXT = "android/content/Context"
private const val RESOURCES = "android/content/res/Resources"
private const val COMPOSER = "Landroidx/compose/runtime/Composer;I"

abstract class PackedStringsVisitorFactory :
    AsmClassVisitorFactory<InstrumentationParameters.None> {

    override fun isInstrumentable(classData: ClassData): Boolean =
        !classData.className.startsWith(PACKED.replace('/', '.'))

    override fun createClassVisitor(
        classContext: ClassContext,
        nextClassVisitor: ClassVisitor
    ): ClassVisitor = object : ClassVisitor(Opcodes.ASM9, nextClassVisitor) {
        override fun visitMethod(
            access: Int,
            name: String,
            descriptor: String,
            signature: String?,
            exceptions: Array<out String>?
        ): MethodVisitor = object : MethodVisitor(
            Opcodes.ASM9,
            super.visitMethod(access, name, descriptor, signature, exceptions)
        ) {
            override fun visitMethodInsn(
                opcode: Int,
                owner: String,
                name: String,
                descriptor: String,
                isInterface: Boolean
            ) {
                if (opcode == Opcodes.INVOKESTATIC && name == "stringResource" &&
                    owner == "androidx/compose/ui/res/StringResources_androidKt" &&
                    (descriptor == "(I$COMPOSER)Ljava/lang/String;" ||
                            descriptor == "(I[Ljava/lang/Object;$COMPOSER)Ljava/lang/String;")
                ) {
                    return super.visitMethodInsn(
                        opcode,
                        PACKED,
                        "packedStringResource",
                        descriptor,
                        false
                    )
                }

                if (opcode == Opcodes.INVOKEVIRTUAL && name == "getString" &&
                    (descriptor == "(I)Ljava/lang/String;" ||
                            descriptor == "(I[Ljava/lang/Object;)Ljava/lang/String;")
                ) {
                    val receiver = when (owner) {
                        CONTEXT, RESOURCES -> owner
                        else -> {
                            val parents =
                                classContext.loadClassData(owner.replace('/', '.'))?.superClasses
                            when {
                                parents == null -> null
                                "android.content.Context" in parents -> CONTEXT
                                "android.content.res.Resources" in parents -> RESOURCES
                                else -> null
                            }
                        }
                    }
                    if (receiver != null) {
                        // The original receiver becomes the first argument. Stack frames stay valid.
                        return super.visitMethodInsn(
                            Opcodes.INVOKESTATIC,
                            PACKED,
                            "getPackedString",
                            "(L$receiver;${descriptor.drop(1)}",
                            false
                        )
                    }
                }
                super.visitMethodInsn(opcode, owner, name, descriptor, isInterface)
            }
        }
    }
}