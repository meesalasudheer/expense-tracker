package com.example.expensetracker.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatCentsTest {

    @Test
    fun positiveAmount_formatsWithDollarSign() {
        assertEquals("$10.00", formatCents(1000L))
    }

    @Test
    fun negativeAmount_formatsWithMinusPrefix() {
        assertEquals("-$10.00", formatCents(-1000L))
    }

    @Test
    fun zero_formatsAsZeroDollars() {
        assertEquals("$0.00", formatCents(0L))
    }

    @Test
    fun positiveCents_formatsCorrectly() {
        assertEquals("$0.01", formatCents(1L))
    }

    @Test
    fun negativeCents_formatsCorrectly() {
        assertEquals("-$0.01", formatCents(-1L))
    }

    @Test
    fun largeAmount_formatsWithCommas() {
        assertEquals("$1,000.00", formatCents(100_000L))
    }

    @Test
    fun largeNegativeAmount_formatsWithCommas() {
        assertEquals("-$1,000.00", formatCents(-100_000L))
    }

    @Test
    fun fractionalCents_formatsCorrectly() {
        assertEquals("$84.50", formatCents(8_450L))
    }

    @Test
    fun oneDollar_formatsCorrectly() {
        assertEquals("$1.00", formatCents(100L))
    }

    @Test
    fun ninetyNineCents_formatsCorrectly() {
        assertEquals("$0.99", formatCents(99L))
    }
}
