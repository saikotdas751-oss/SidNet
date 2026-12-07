package com.sidnet.app.data.network

import com.sidnet.app.domain.model.SpeedServer

/**
 * Public, free, no-account speed test endpoints (HTTPS only).
 *
 * - Cloudflare: supports download AND upload, nearest edge location automatically.
 * - Hetzner: public download test files in several regions. They have no upload endpoint,
 *   so uploads for those servers go to Cloudflare (the result screen says so).
 *
 * "Auto" pings every server and picks the one with the lowest latency that answers.
 * Endpoints are third-party and can change; edit this list if one ever stops working.
 */
object SpeedServers {

    val cloudflare = SpeedServer(
        id = "cloudflare",
        name = "Cloudflare",
        location = "Nearest edge location",
        pingUrl = "https://speed.cloudflare.com/__down?bytes=0",
        pingWithHead = false,
        downloadUrl = "https://speed.cloudflare.com/__down?bytes={bytes}",
        uploadUrl = "https://speed.cloudflare.com/__up",
    )

    private fun hetzner(id: String, host: String, city: String) = SpeedServer(
        id = id,
        name = "Hetzner $city",
        location = city,
        pingUrl = "https://$host/100MB.bin",
        pingWithHead = true,
        downloadUrl = "https://$host/100MB.bin",
        uploadUrl = null,
    )

    val all: List<SpeedServer> = listOf(
        cloudflare,
        hetzner("hetzner_sin", "sin-speed.hetzner.com", "Singapore"),
        hetzner("hetzner_hel", "hel1-speed.hetzner.com", "Helsinki"),
        hetzner("hetzner_fsn", "fsn1-speed.hetzner.com", "Falkenstein"),
        hetzner("hetzner_ash", "ash-speed.hetzner.com", "Ashburn"),
    )

    fun byId(id: String): SpeedServer? = all.firstOrNull { it.id == id }
}
