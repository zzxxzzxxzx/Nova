package com.example.security

import android.net.Uri

object PrivacyUrlCleaner {

    private val TRACKING_PARAMS = setOf(
        "utm_source",
        "utm_medium",
        "utm_campaign",
        "utm_term",
        "utm_content",
        "utm_id",
        "utm_source_platform",
        "fbclid",
        "gclid",
        "gclsrc",
        "dclid",
        "msclkid",
        "twclid",
        "igshid",
        "mc_eid",
        "yclid",
        "_hsenc",
        "_hsmi",
        "mkt_tok"
    )

    fun cleanUrl(rawUrl: String): String {
        if (!rawUrl.startsWith("http://", ignoreCase = true) && !rawUrl.startsWith("https://", ignoreCase = true)) {
            return rawUrl
        }
        val uri = runCatching { Uri.parse(rawUrl) }.getOrNull() ?: return rawUrl
        if (uri.queryParameterNames.isEmpty()) return rawUrl

        val hasTrackingParams = uri.queryParameterNames.any { TRACKING_PARAMS.contains(it.lowercase()) }
        if (!hasTrackingParams) return rawUrl

        val builder = uri.buildUpon().clearQuery()
        for (param in uri.queryParameterNames) {
            if (!TRACKING_PARAMS.contains(param.lowercase())) {
                for (value in uri.getQueryParameters(param)) {
                    builder.appendQueryParameter(param, value)
                }
            }
        }
        return builder.build().toString()
    }
}
