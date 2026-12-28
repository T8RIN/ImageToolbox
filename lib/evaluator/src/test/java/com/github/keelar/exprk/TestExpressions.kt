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

package com.github.keelar.exprk

import org.junit.Test
import java.math.BigDecimal
import kotlin.test.assertEquals

class TestExpressions {

    @Test
    fun `test that scientific notation BigDecimals are parsed and equivalent to the plain representation`() {
        val expr = Expressions()
        val scival = BigDecimal("1E+7")
        expr.define("SCIVAL", scival)
        assertEquals(scival.toPlainString(), expr.eval("SCIVAL").toPlainString())
    }

    @Test
    fun `test Scanner will scan scientific form correctly`() {
        val expr = Expressions()
        assertEquals(BigDecimal("1e+7").toPlainString(), expr.eval("1E+7").toPlainString())
        assertEquals(BigDecimal("1e-7").toPlainString(), expr.eval("1E-7").toPlainString())
        assertEquals(BigDecimal(".101e+2").toPlainString(), expr.eval(".101e+2").toPlainString())
        assertEquals(BigDecimal(".123e2").toPlainString(), expr.eval(".123e2").toPlainString())
        assertEquals(
            BigDecimal("3212.123e-2").toPlainString(),
            expr.eval("3212.123e-2").toPlainString()
        )
    }

    @Test
    fun `test normal expression`() {
        val expr = Expressions()
        assertEquals(
            BigDecimal(".123e2").add(BigDecimal("3212.123e-2")).toPlainString(),
            expr.eval(".123e2+3212.123e-2").toPlainString()
        )
        assertEquals(
            BigDecimal("1e+7").minus(BigDecimal("52132e-2")).toPlainString(),
            expr.eval("1E+7-52132e-2").toPlainString()
        )
    }

    @Test
    fun `test is functions are ignore case`() {
        val expr = Expressions()
        assertEquals(
            listOf(BigDecimal.ONE.negate(), BigDecimal.ZERO, BigDecimal.ONE).minOrNull(),
            expr.eval("mIN(-1,0,1)")
        )

        assertEquals(
            listOf(BigDecimal.ONE.negate(), BigDecimal.ZERO, BigDecimal.ONE).maxOrNull(),
            expr.eval("MaX(-1,0,1)")
        )
    }

    @Test
    fun `test is variables are ignore case`() {
        val expr = Expressions()
        assertEquals(BigDecimal(Math.PI.toString()), expr.eval("pI"))
        assertEquals(BigDecimal(Math.E.toString()), expr.eval("E"))
    }
}