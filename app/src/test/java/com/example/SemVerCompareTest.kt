package com.example

import com.example.update.SemVerCompare
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SemVerCompareTest {

    @Test
    fun `newer patch and minor versions return true`() {
        assertTrue(SemVerCompare.isNewerVersion("v1.0.1", "1.0.0"))
        assertTrue(SemVerCompare.isNewerVersion("v1.2.0", "1.1.9"))
        assertTrue(SemVerCompare.isNewerVersion("V2.0.0", "1.9.9"))
    }

    @Test
    fun `equal or older versions return false`() {
        assertFalse(SemVerCompare.isNewerVersion("v1.0.0", "1.0.0"))
        assertFalse(SemVerCompare.isNewerVersion("v1.0.0", "1.0.1"))
        assertFalse(SemVerCompare.isNewerVersion("", "1.0.0"))
    }
}
