package com.example

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class VersionConsistencyTest {

    private fun resolveProjectRoot(): File {
        var dir: File? = File(System.getProperty("user.dir") ?: ".")
        while (dir != null) {
            if (File(dir, "settings.gradle.kts").exists() && File(dir, "README.md").exists()) {
                return dir
            }
            dir = dir.parentFile
        }
        return File(".")
    }

    @Test
    fun `build config matches gradle file and README metadata`() {
        val root = resolveProjectRoot()
        val gradleText = File(root, "app/build.gradle.kts").readText()
        val readmeText = File(root, "README.md").readText()

        val gradleVersionName = Regex("""versionName\s*=\s*"([^"]+)"""")
            .find(gradleText)?.groupValues?.get(1)
        val gradleVersionCode = Regex("""versionCode\s*=\s*[^0-9]*([0-9]+)""")
            .find(gradleText)?.groupValues?.get(1)?.toIntOrNull()

        assertEquals(gradleVersionName, BuildConfig.VERSION_NAME)
        assertEquals(gradleVersionCode, BuildConfig.VERSION_CODE)
        assertTrue(
            "README.md should document v${BuildConfig.VERSION_NAME}",
            readmeText.contains("v${BuildConfig.VERSION_NAME}")
        )
        assertTrue(
            "README.md should document Build ${BuildConfig.VERSION_CODE}",
            readmeText.contains("Build `${BuildConfig.VERSION_CODE}`")
        )
    }
}
