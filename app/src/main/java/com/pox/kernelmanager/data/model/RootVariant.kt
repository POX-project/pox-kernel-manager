package com.pox.kernelmanager.data.model

/** Root flavors published for every Pox kernel release. */
enum class RootVariant(
    val id: String,
    val label: String,
    val summary: String,
    /** The manager app the installer leaves in /data/local/tmp. */
    val managerApk: String? = null
) {
    VANILLA("vanilla", "No root", "Plain Core Pox kernel"),
    APATCH("apatch", "APatch", "Patches the boot image during the install", "APatch.apk"),
    FOLKPATCH("folkpatch", "FolkPatch", "APatch fork with its own manager", "FolkPatch.apk"),
    KSU("ksu", "BakaSU (KernelSU)", "Root built into the kernel", "BakaSU.apk");

    /**
     * A release ships two zips: vanilla, and one root zip that installs
     * whichever solution it is asked for. Must match the kernel's build scripts.
     */
    fun assetName(codename: String): String =
        if (this == VANILLA) "Pox-$codename-vanilla.zip" else "Pox-$codename-root.zip"

    /** For flashing by hand, where the file name is how the root zip learns the choice. */
    fun savedName(codename: String): String =
        if (this == VANILLA) assetName(codename) else "Pox-$codename-root-$id.zip"

    companion object {
        /** The flavor in use, or null when the probe cannot tell. */
        fun running(provider: RootProvider, packages: Set<String>): RootVariant? = when (provider) {
            RootProvider.APATCH -> if ("me.yuki.folk" in packages) FOLKPATCH else APATCH
            RootProvider.BAKASU, RootProvider.KERNELSU -> KSU
            RootProvider.ROOTLESS -> VANILLA
            else -> null
        }
    }
}

data class RootAsset(
    val releaseTag: String,
    val zip: ReleaseAsset,
    val checksum: ReleaseAsset
)

/**
 * The newest stable release that ships both the flavor's zip and its checksum.
 * A zip without a checksum is never offered, because it would be flashed unverified.
 */
fun findRootAsset(
    releases: List<GithubRelease>,
    variant: RootVariant,
    codename: String
): RootAsset? {
    val name = variant.assetName(codename)
    return releases.asSequence()
        .filterNot { it.prerelease }
        .mapNotNull { release ->
            val zip = release.assets.firstOrNull { it.name == name }
            val checksum = release.assets.firstOrNull { it.name == "$name.sha256" }
            if (zip != null && checksum != null) RootAsset(release.tag_name, zip, checksum) else null
        }
        .firstOrNull()
}

/** Reads the digest out of `sha256sum` output, or null if it is not one. */
fun parseSha256(text: String): String? =
    text.trim().substringBefore(' ').lowercase()
        .takeIf { it.length == 64 && it.all { c -> c in "0123456789abcdef" } }
