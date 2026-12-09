package com.example.data.network

import java.net.URI
import java.util.Locale

object UrlCanonicalizer {

    private val trackingParams = setOf(
        "utm_source", "utm_medium", "utm_campaign", "utm_term", "utm_content",
        "utm_id", "fbclid", "gclid", "dclid", "yclid", "mc_cid", "mc_eid",
        "ref", "ref_src", "si", "igshid", "spm", "mkt_tok"
    )

    fun canonicalize(rawUrl: String, stripTracking: Boolean = true): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return ""
        return try {
            val uri = URI(trimmed)
            val scheme = (uri.scheme ?: "https").lowercase(Locale.US)
            val host = (uri.host ?: "").lowercase(Locale.US).removePrefix("www.")
            val path = (uri.rawPath ?: "").let { p ->
                if (p.length > 1 && p.endsWith("/")) p.dropLast(1) else p
            }
            val rawQuery = uri.rawQuery
            val cleanQuery = if (!rawQuery.isNullOrBlank()) {
                rawQuery.split("&")
                    .filter { param ->
                        if (param.isBlank()) return@filter false
                        if (!stripTracking) return@filter true
                        val key = param.substringBefore("=").lowercase(Locale.US)
                        key !in trackingParams && !key.startsWith("utm_")
                    }
                    .sorted()
                    .joinToString("&")
            } else {
                ""
            }
            val portPart = if (uri.port != -1 && uri.port != 80 && uri.port != 443) ":${uri.port}" else ""
            buildString {
                append(scheme)
                append("://")
                append(host)
                append(portPart)
                append(path)
                if (cleanQuery.isNotEmpty()) {
                    append("?")
                    append(cleanQuery)
                }
            }
        } catch (_: Exception) {
            trimmed.substringBefore("#")
        }
    }

    fun extractDomain(url: String): String {
        return try {
            val uri = URI(url.trim())
            (uri.host ?: "local.cache").lowercase(Locale.US).removePrefix("www.")
        } catch (_: Exception) {
            "local.cache"
        }
    }
}
