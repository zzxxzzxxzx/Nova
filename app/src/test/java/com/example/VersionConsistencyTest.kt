package com.example

import org.junit.Assert.assertEquals
import org.junit.Test

class VersionConsistencyTest {

    @Test
    fun `build config reflects bumped application version`() {
        assertEquals(31, BuildConfig.VERSION_CODE)
        assertEquals("3.1.0", BuildConfig.VERSION_NAME)
    }
}
