package com.neontv.app

import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class Channel(val name: String, val url: String, val logo: String?, val group: String)

object M3uParser {
    val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private val attr = Regex("""([\w-]+)="([^"]*)"""")

    fun load(url: String): List<Channel> {
        val body = http.newCall(Request.Builder().url(url).header("User-Agent", "NeonTV/1.0").build())
            .execute().use { it.body?.string().orEmpty() }
        return parse(body)
    }

    fun parse(text: String): List<Channel> {
        val out = ArrayList<Channel>()
        var name = ""; var logo: String? = null; var group = "Outros"
        text.lineSequence().map { it.trim() }.forEach { line ->
            when {
                line.startsWith("#EXTINF", true) -> {
                    val a = attr.findAll(line).associate { it.groupValues[1].lowercase() to it.groupValues[2] }
                    name = line.substringAfterLast(",").trim().ifEmpty { a["tvg-name"] ?: "Canal" }
                    logo = a["tvg-logo"]?.takeIf { it.isNotBlank() }
                    group = a["group-title"]?.takeIf { it.isNotBlank() } ?: "Outros"
                }
                line.isNotEmpty() && !line.startsWith("#") -> {
                    out += Channel(name.ifEmpty { line }, line, logo, group)
                    name = ""; logo = null; group = "Outros"
                }
            }
        }
        return out
    }
}
