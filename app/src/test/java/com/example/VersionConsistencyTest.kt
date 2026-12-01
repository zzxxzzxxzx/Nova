package com.example

import org.junit.Assert.assertEquals
import org.junit.Test

class VersionConsistencyTest {

    @Test
    fun `build config reflects bumped application version`() {
        assertEquals(20, BuildConfig.VERSION_CODE)
        assertEquals("2.8.0", BuildConfig.VERSION_NAME)
    }
}
