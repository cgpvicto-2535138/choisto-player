package com.choisto.player.data.network

import com.choisto.player.data.network.dto.SubsonicEnvelope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.Inet4Address
import java.net.NetworkInterface

/** A Subsonic/Navidrome server found on the local network. */
data class DiscoveredServer(
    val url: String,          // e.g. http://192.168.1.20:4533
    val host: String,         // 192.168.1.20
    val type: String?,        // "navidrome" when the server reports it
    val serverVersion: String?,
) {
    /** Human label, e.g. "Navidrome 0.52.5" or just the host when the type is unknown. */
    val label: String
        get() = when {
            type != null && serverVersion != null -> "${type.replaceFirstChar { it.uppercase() }} $serverVersion"
            type != null -> type.replaceFirstChar { it.uppercase() }
            else -> "Serveur Subsonic"
        }
}

/**
 * Discovers Navidrome servers on the local Wi-Fi by probing every host of the device's /24
 * subnet on the Subsonic port. Navidrome does not advertise via mDNS, so an active scan of the
 * Subsonic `ping` endpoint is the reliable way to find it. The unauthenticated ping still returns
 * a `subsonic-response` envelope (an auth error), which is enough to identify a server.
 */
class NavidromeDiscovery(
    private val client: OkHttpClient,
    private val json: Json,
) {
    /** Emits each server as it is found; completes when the whole subnet has been probed. */
    fun discover(port: Int = DEFAULT_PORT): Flow<DiscoveredServer> = channelFlow {
        val subnets = localIpv4Subnets()
        if (subnets.isEmpty()) return@channelFlow

        val gate = Semaphore(MAX_PARALLEL)
        for (subnet in subnets) {
            for (lastOctet in 1..254) {
                val ip = "$subnet.$lastOctet"
                launch(Dispatchers.IO) {
                    gate.withPermit {
                        probe(ip, port)?.let { send(it) }
                    }
                }
            }
        }
    }

    /** Single-host probe. Returns a server only when the host answers a Subsonic envelope. */
    private fun probe(ip: String, port: Int): DiscoveredServer? {
        val baseUrl = "http://$ip:$port"
        val pingUrl = "$baseUrl/rest/ping.view" +
            "?c=${SubsonicConstants.CLIENT_NAME}&v=${SubsonicConstants.PROTOCOL_VERSION}&f=json"
        return try {
            client.newCall(Request.Builder().url(pingUrl).build()).execute().use { resp ->
                val body = resp.body?.string() ?: return null
                if (!body.contains("subsonic-response")) return null
                val response = runCatching {
                    json.decodeFromString<SubsonicEnvelope>(body).response
                }.getOrNull()
                DiscoveredServer(
                    url = baseUrl,
                    host = ip,
                    type = response?.type,
                    serverVersion = response?.serverVersion ?: response?.version,
                )
            }
        } catch (_: Exception) {
            // Closed port / timeout / non-HTTP host: not a server, ignore.
            null
        }
    }

    /** "a.b.c" prefixes of the device's IPv4 interfaces that sit on a /24 (or tighter) LAN. */
    private fun localIpv4Subnets(): List<String> = try {
        NetworkInterface.getNetworkInterfaces().asSequence()
            .filter { it.isUp && !it.isLoopback }
            .flatMap { it.interfaceAddresses.asSequence() }
            .mapNotNull { ia ->
                val addr = ia.address
                if (addr is Inet4Address && ia.networkPrefixLength >= 24) {
                    addr.hostAddress?.substringBeforeLast('.')
                } else {
                    null
                }
            }
            .distinct()
            .toList()
    } catch (_: Exception) {
        emptyList()
    }

    companion object {
        const val DEFAULT_PORT = 4533
        private const val MAX_PARALLEL = 40
    }
}
