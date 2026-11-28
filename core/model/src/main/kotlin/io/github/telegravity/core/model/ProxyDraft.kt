package io.github.telegravity.core.model

/** Proxy mode being edited. Mirrors the [ProxyConfig] variants one-to-one. */
enum class ProxyMode {
    DIRECT,
    SOCKS5,
    MTPROTO
}

/**
 * Editable form of a proxy choice. Text fields stay strings until the draft is validated and
 * converted with [toConfig], so a partially typed port never reaches the domain.
 */
data class ProxyDraft(
    val mode: ProxyMode = ProxyMode.DIRECT,
    val host: String = "",
    val port: String = "",
    val username: String = "",
    val password: String = "",
    val secret: String = ""
) {
    fun toConfig(): ProxyConfig = when (mode) {
        ProxyMode.DIRECT -> ProxyConfig.Direct
        ProxyMode.SOCKS5 -> ProxyConfig.Socks5(
            host = host.trim(),
            port = port.toIntOrNull() ?: 0,
            username = username.takeIf { it.isNotBlank() },
            password = password.takeIf { it.isNotBlank() }
        )
        ProxyMode.MTPROTO -> ProxyConfig.MtProto(
            host = host.trim(),
            port = port.toIntOrNull() ?: 0,
            secret = secret.trim()
        )
    }

    companion object {
        fun from(config: ProxyConfig): ProxyDraft = when (config) {
            ProxyConfig.Direct -> ProxyDraft()
            is ProxyConfig.Socks5 -> ProxyDraft(
                mode = ProxyMode.SOCKS5,
                host = config.host,
                port = config.port.takeIf { it > 0 }?.toString().orEmpty(),
                username = config.username.orEmpty(),
                password = config.password.orEmpty()
            )
            is ProxyConfig.MtProto -> ProxyDraft(
                mode = ProxyMode.MTPROTO,
                host = config.host,
                port = config.port.takeIf { it > 0 }?.toString().orEmpty(),
                secret = config.secret
            )
        }
    }
}
