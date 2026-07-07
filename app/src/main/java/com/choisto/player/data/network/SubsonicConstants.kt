package com.choisto.player.data.network

object SubsonicConstants {
    /** Subsonic protocol version we claim. 1.16.1 is what Navidrome reports. */
    const val PROTOCOL_VERSION = "1.16.1"

    /** Client identifier sent as the `c` parameter. */
    const val CLIENT_NAME = "Choisto"

    /** Dummy base URL for Retrofit; the real host is injected by [SubsonicAuthInterceptor]. */
    const val PLACEHOLDER_BASE_URL = "http://localhost/"
}
