package com.br1ansouza.chromix

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateTest {
    @Test fun comparesNumericVersions() {
        assertTrue(newerVersion("1.2.0", "v1.10.0"))
        assertTrue(newerVersion("1.2", "1.2.1"))
        assertTrue(newerVersion("1.9.9", "v2.0"))
        assertFalse(newerVersion("1.2.0", "v1.2"))
        assertFalse(newerVersion("1.2.0", "v1.1.9"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnexpectedTags() {
        newerVersion("1.2.0", "v1.3.0-beta")
    }
}
