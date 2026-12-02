package com.example

import org.junit.Assert.assertEquals
import org.junit.Test

class VersionConsistencyTest {

    @Test
    fun `build config reflects bumped application version`() {
        assertEquals(30, BuildConfig.VERSION_CODE)
        assertEquals("2.15.1", BuildConfig.VERSION_NAME)
    }
}
