package com.pox.kernelmanager.data.model

/** Which kind of build something is. Everything but a release wears a badge. */
object BuildChannel {
    private val BADGES = setOf("alpha", "beta", "custom")
    private val SUFFIX = Regex("-Pox-v[0-9][0-9.]*-(alpha|beta|custom)")

    /** The badge for a channel a build declares, or null for a release. */
    fun badge(channel: String): String? = channel.takeIf { it in BADGES }?.uppercase()

    /**
     * The badge of a running kernel: its release string carries the channel,
     * and `pox_build` says it too.
     */
    fun kernelBadge(release: String, declared: String?): String? =
        badge(SUFFIX.find(release)?.groupValues?.get(1) ?: declared.orEmpty())
}
