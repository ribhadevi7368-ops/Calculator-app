package com.example

import com.example.math.AngleMode
import com.example.math.EvalErrorType
import com.example.math.EvalResult
import com.example.math.MathEvaluator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MathEvaluatorTest {

    private fun evalRaw(expr: String, mode: AngleMode = AngleMode.DEG): String {
        val result = MathEvaluator.evaluate(expr, mode)
        assertTrue("Expected success for '$expr' but got $result", result is EvalResult.Success)
        return (result as EvalResult.Success).rawValue
    }

    private fun evalError(expr: String, mode: AngleMode = AngleMode.DEG): EvalErrorType {
        val result = MathEvaluator.evaluate(expr, mode)
        assertTrue("Expected error for '$expr' but got $result", result is EvalResult.Error)
        return (result as EvalResult.Error).type
    }

    @Test
    fun basicArithmetic_respectsPrecedence() {
        assertEquals("14", evalRaw("2+3×4"))
        assertEquals("20", evalRaw("(2+3)×4"))
        assertEquals("0.3", evalRaw("0.1+0.2"))
        assertEquals("105", evalRaw("1.05×100"))
        assertEquals("-3", evalRaw("5−8"))
    }

    @Test
    fun percentage_usesSmartCalculatorSemantics() {
        assertEquals("220", evalRaw("200+10%"))
        assertEquals("180", evalRaw("200−10%"))
        assertEquals("20", evalRaw("200×10%"))
        assertEquals("0.5", evalRaw("50%"))
    }

    @Test
    fun implicitMultiplication_andAutoCloseParens() {
        assertEquals("14", evalRaw("2(3+4)"))
        assertEquals("45", evalRaw("(2+3)(4+5)"))
        assertEquals("10", evalRaw("2(5"))
        assertEquals("6", evalRaw("3!"))
        assertEquals("1", evalRaw("0!"))
    }

    @Test
    fun trig_respectsDegAndRadModes() {
        assertEquals("0", evalRaw("sin(180)", AngleMode.DEG))
        assertEquals("1", evalRaw("sin(90)", AngleMode.DEG))
        assertEquals("0", evalRaw("cos(90)", AngleMode.DEG))
        assertEquals("1", evalRaw("tan(45)", AngleMode.DEG))
        assertEquals("1", evalRaw("sin(π÷2)", AngleMode.RAD))
        assertEquals("-1", evalRaw("cos(π)", AngleMode.RAD))
    }

    @Test
    fun errors_areDetectedProperly() {
        assertEquals(EvalErrorType.DIVIDE_BY_ZERO, evalError("10÷0"))
        assertEquals(EvalErrorType.DOMAIN, evalError("√(−4)"))
        assertEquals(EvalErrorType.DOMAIN, evalError("ln(0)"))
        assertEquals(EvalErrorType.DOMAIN, evalError("tan(90)", AngleMode.DEG))
        assertEquals(EvalErrorType.OVERFLOW, evalError("200!"))
    }
}
