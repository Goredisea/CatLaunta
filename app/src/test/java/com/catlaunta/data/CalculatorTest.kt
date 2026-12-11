package com.catlaunta.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalculatorTest {

    @Test
    fun evaluatesBasicArithmetic() {
        assertEquals("4", Calculator.evaluate("2+2"))
        assertEquals("7", Calculator.evaluate("2*3+1"))
        assertEquals("14", Calculator.evaluate("2+3*4"))
    }

    @Test
    fun evaluatesParenthesesAndDecimals() {
        assertEquals("20", Calculator.evaluate("(2+3)*4"))
        assertEquals("2.5", Calculator.evaluate("10/4"))
        assertEquals("1", Calculator.evaluate(".5*2"))
    }

    @Test
    fun handlesUnaryMinusPercentAndPower() {
        assertEquals("-3", Calculator.evaluate("-5+2"))
        assertEquals("0.5", Calculator.evaluate("50%"))
        assertEquals("8", Calculator.evaluate("2^3"))
        assertEquals("1", Calculator.evaluate("10 % 3"))
    }

    @Test
    fun rejectsInvalidExpressions() {
        assertNull(Calculator.evaluate("hello"))
        assertNull(Calculator.evaluate("1/0"))
        assertNull(Calculator.evaluate("2+"))
        assertNull(Calculator.evaluate("(2+3"))
        assertNull(Calculator.evaluate("42"))
        assertNull(Calculator.evaluate(""))
        assertNull(Calculator.evaluate("2a+2"))
    }
}
