package com.exemplo.calccaixas

import org.junit.Assert.assertEquals
import org.junit.Test

class ExpressionEvaluatorTest {
    private fun ev(s: String) = ExpressionEvaluator.evaluate(s)

    @Test fun basicas() {
        assertEquals(7.0, ev("1+2×3"), 1e-9)
        assertEquals(9.0, ev("(1+2)×3"), 1e-9)
        assertEquals(2.5, ev("5÷2"), 1e-9)
        assertEquals(-1.0, ev("2−3"), 1e-9)
        assertEquals(-10.0, ev("5×−2"), 1e-9)
    }

    @Test fun funcoes() {
        assertEquals(3.0, ev("√9"), 1e-9)
        assertEquals(6.0, ev("2√9"), 1e-9)
        assertEquals(25.0, ev("5²"), 1e-9)
        assertEquals(512.0, ev("2^3^2"), 1e-9)
        assertEquals(-4.0, ev("−2^2"), 1e-9)
    }

    @Test fun porcentagem() {
        assertEquals(220.0, ev("200+10%"), 1e-9)
        assertEquals(180.0, ev("200−10%"), 1e-9)
        assertEquals(20.0, ev("200×10%"), 1e-9)
        assertEquals(0.5, ev("50%"), 1e-9)
    }

    @Test fun previaTolerante() {
        assertEquals(275.0, ev("275+"), 1e-9)
        assertEquals(6.0, ev("2×(1+2"), 1e-9)
    }

    @Test fun formatacao() {
        assertEquals("0.3", ExpressionEvaluator.toExpr(0.1 + 0.2))
        assertEquals("1.234,5", ExpressionEvaluator.formatValue(1234.5))
        assertEquals("−5", ExpressionEvaluator.toExpr(-5.0))
        assertEquals(1e20, ev(ExpressionEvaluator.toExpr(1e20)), 1.0)
    }

    @Test(expected = CalcException::class) fun divisaoPorZero() { ev("5÷0") }
}
