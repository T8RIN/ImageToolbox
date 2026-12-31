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

package com.t8rin.imagetoolbox

import com.android.build.api.instrumentation.AsmClassVisitorFactory
import com.android.build.api.instrumentation.ClassContext
import com.android.build.api.instrumentation.ClassData
import com.android.build.api.instrumentation.InstrumentationParameters
import org.objectweb.asm.ClassVisitor
import org.objectweb.asm.MethodVisitor
import org.objectweb.asm.Opcodes

private const val LOADER_CLASS =
    "com.t8rin.imagetoolbox.app.presentation.components.utils.NativeLibraries"
private val loaderOwner = LOADER_CLASS.replace('.', '/')

abstract class ReleaseAssetsVisitorFactory :
    AsmClassVisitorFactory<InstrumentationParameters.None> {

    override fun isInstrumentable(classData: ClassData): Boolean =
        classData.className != LOADER_CLASS && !classData.className.startsWith("$LOADER_CLASS\$")

    override fun createClassVisitor(
        classContext: ClassContext,
        nextClassVisitor: ClassVisitor
    ): ClassVisitor = object : ClassVisitor(Opcodes.ASM9, nextClassVisitor) {
        private val pdfBox = classContext.currentClassData.className ==
                "com.tom_roush.pdfbox.android.PDFBoxResourceLoader"
        private var redirected = false

        override fun visitEnd() {
            check(!pdfBox || redirected) { "PDFBox no longer opens CMaps via AssetManager.open" }
            super.visitEnd()
        }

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
                if (opcode == Opcodes.INVOKESTATIC && owner == "java/lang/System" &&
                    name == "loadLibrary" && descriptor == "(Ljava/lang/String;)V"
                ) {
                    return super.visitMethodInsn(opcode, loaderOwner, name, descriptor, false)
                }
                if (pdfBox && opcode == Opcodes.INVOKEVIRTUAL &&
                    owner == "android/content/res/AssetManager" && name == "open" &&
                    descriptor == "(Ljava/lang/String;)Ljava/io/InputStream;"
                ) {
                    redirected = true
                    return super.visitMethodInsn(
                        Opcodes.INVOKESTATIC,
                        "com/t8rin/imagetoolbox/app/presentation/components/functions/InitPdfBoxKt",
                        "openPdfAsset",
                        "(L$owner;${descriptor.drop(1)}",
                        false
                    )
                }
                super.visitMethodInsn(opcode, owner, name, descriptor, isInterface)
            }
        }
    }
}