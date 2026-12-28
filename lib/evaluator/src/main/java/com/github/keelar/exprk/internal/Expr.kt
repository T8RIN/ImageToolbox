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

package com.github.keelar.exprk.internal

import java.math.BigDecimal

internal sealed class Expr {

    abstract fun <R> accept(visitor: ExprVisitor<R>): R

}

internal class AssignExpr(
    val name: Token,
    val value: Expr
) : Expr() {

    override fun <R> accept(visitor: ExprVisitor<R>): R {
        return visitor.visitAssignExpr(this)
    }

}

internal class LogicalExpr(
    val left: Expr,
    val operator: Token,
    val right: Expr
) : Expr() {

    override fun <R> accept(visitor: ExprVisitor<R>): R {
        return visitor.visitLogicalExpr(this)
    }

}

internal class BinaryExpr(
    val left: Expr,
    val operator: Token,
    val right: Expr
) : Expr() {

    override fun <R> accept(visitor: ExprVisitor<R>): R {
        return visitor.visitBinaryExpr(this)
    }

}

internal class UnaryExpr(
    val operator: Token,
    val right: Expr
) : Expr() {

    override fun <R> accept(visitor: ExprVisitor<R>): R {
        return visitor.visitUnaryExpr(this)
    }

}

internal class CallExpr(
    val name: String,
    val arguments: List<Expr>
) : Expr() {

    override fun <R> accept(visitor: ExprVisitor<R>): R {
        return visitor.visitCallExpr(this)
    }

}

internal class LiteralExpr(val value: BigDecimal) : Expr() {

    override fun <R> accept(visitor: ExprVisitor<R>): R {
        return visitor.visitLiteralExpr(this)
    }

}

internal class VariableExpr(val name: Token) : Expr() {

    override fun <R> accept(visitor: ExprVisitor<R>): R {
        return visitor.visitVariableExpr(this)
    }

}

internal class GroupingExpr(val expression: Expr) : Expr() {

    override fun <R> accept(visitor: ExprVisitor<R>): R {
        return visitor.visitGroupingExpr(this)
    }

}

internal interface ExprVisitor<out R> {

    fun visitAssignExpr(expr: AssignExpr): R

    fun visitLogicalExpr(expr: LogicalExpr): R

    fun visitBinaryExpr(expr: BinaryExpr): R

    fun visitUnaryExpr(expr: UnaryExpr): R

    fun visitCallExpr(expr: CallExpr): R

    fun visitLiteralExpr(expr: LiteralExpr): R

    fun visitVariableExpr(expr: VariableExpr): R

    fun visitGroupingExpr(expr: GroupingExpr): R

}