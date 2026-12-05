package com.shifro.os.vpn

data class NodeProfile(
    val kind: String,
    val name: String,
    val host: String,
    val port: Int,
    val raw: String
)

object SubscriptionParser {
    fun parse(raw: String): NodeProfile? {
        val text = raw.trim()
        if (text.isEmpty()) return null

        if (text.startsWith("http://", true) || text.startsWith("https://", true)) {
            val host = text.removePrefix("https://").removePrefix("http://").substringBefore('/')
            return NodeProfile("subscription", "Подписка Шифро.Ком", host, 443, text)
        }

        if (!text.startsWith("vless://", true)) return null
        return try {
            val hash = text.indexOf('#')
            val name = if (hash >= 0) {
                java.net.URLDecoder.decode(text.substring(hash + 1), "UTF-8")
            } else "VLESS"
            val main = (if (hash >= 0) text.substring(0, hash) else text)
                .removePrefix("vless://").removePrefix("VLESS://")
            val at = main.indexOf('@')
            if (at < 0) return null
            val hostPort = main.substring(at + 1).substringBefore('?')
            val host = hostPort.substringBefore(':').trim('[', ']')
            val port = hostPort.substringAfter(':', "443").toIntOrNull() ?: 443
            NodeProfile("vless", name, host, port, text)
        } catch (_: Exception) {
            null
        }
    }
}
