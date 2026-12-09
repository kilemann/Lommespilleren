package no.kilemann.lommespilleren

import java.net.HttpURLConnection
import java.net.URL

/** «Se etter ny versjon»: spør GitHub om siste release. Bruker nett bare når du trykker. */
object Update {
    const val API = "https://api.github.com/repos/kilemann/Lommespilleren/releases/latest"
    const val APK = "https://github.com/kilemann/Lommespilleren/releases/latest/download/Lommespilleren.apk"

    /** Er [remote] (f.eks. «v0.5.0») nyere enn [local] («0.4.0»)? */
    fun isNewer(remote: String, local: String): Boolean {
        fun parts(v: String) = v.trim().removePrefix("v").split(".").map { it.toIntOrNull() ?: 0 } + listOf(0, 0, 0)
        val r = parts(remote); val l = parts(local)
        for (i in 0 until 3) if (r[i] != l[i]) return r[i] > l[i]
        return false
    }

    fun tagFrom(json: String): String? = Regex("\"tag_name\"\\s*:\\s*\"([^\"]+)\"").find(json)?.groupValues?.get(1)

    /** Henter siste versjon (f.eks. «v0.5.0»). Kjøres i bakgrunnen. */
    fun latestTag(): String? {
        val c = URL(API).openConnection() as HttpURLConnection
        return try {
            c.connectTimeout = 8000; c.readTimeout = 8000
            c.setRequestProperty("Accept", "application/vnd.github+json")
            c.setRequestProperty("User-Agent", "Lommespilleren")
            if (c.responseCode != 200) null else tagFrom(c.inputStream.bufferedReader().readText())
        } finally { c.disconnect() }
    }
}
