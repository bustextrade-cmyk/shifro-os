package com.shifro.os.vpn

/**
 * Точка расширения под xray-core / sing-box.
 * Сейчас — каркас: поднимает Android VPN-интерфейс (protect),
 * реальный прокси-движок подключается сюда позже.
 */
interface TunnelEngine {
    fun start(profile: NodeProfile): Result<Unit>
    fun stop()
    val running: Boolean
}

class StubTunnelEngine : TunnelEngine {
    @Volatile
    override var running: Boolean = false
        private set

    override fun start(profile: NodeProfile): Result<Unit> {
        // TODO: загрузить native core и скормить profile.raw
        running = true
        return Result.success(Unit)
    }

    override fun stop() {
        running = false
    }
}
