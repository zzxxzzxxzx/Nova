package com.example.performance

import android.app.ActivityManager
import android.content.Context
import com.example.diagnostics.DiagnosticCategory
import com.example.diagnostics.DiagnosticSeverity
import com.example.diagnostics.NovaDiagnostics

enum class MemoryPressureLevel {
    NORMAL,
    MODERATE,
    CRITICAL
}

object AdaptiveMemoryManager {

    fun inspectMemoryPressure(context: Context): MemoryPressureLevel {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            ?: return MemoryPressureLevel.NORMAL
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)

        val totalMb = memInfo.totalMem / (1024 * 1024)
        val availMb = memInfo.availMem / (1024 * 1024)
        val percentFree = if (totalMb > 0) (availMb.toFloat() / totalMb.toFloat()) * 100f else 50f

        return when {
            memInfo.lowMemory || percentFree < 12f || availMb < 250 -> {
                NovaDiagnostics.log(
                    category = DiagnosticCategory.MEMORY_WARNING,
                    severity = DiagnosticSeverity.WARNING,
                    title = "High memory pressure detected",
                    detail = "Free RAM: ${availMb}MB (${percentFree.toInt()}%) lowMemory=${memInfo.lowMemory}"
                )
                MemoryPressureLevel.CRITICAL
            }
            percentFree < 22f || availMb < 500 -> MemoryPressureLevel.MODERATE
            else -> MemoryPressureLevel.NORMAL
        }
    }

    fun recommendedMaxWarmBackgroundTabs(context: Context): Int {
        return when (inspectMemoryPressure(context)) {
            MemoryPressureLevel.CRITICAL -> 1
            MemoryPressureLevel.MODERATE -> 3
            MemoryPressureLevel.NORMAL -> 6
        }
    }
}
