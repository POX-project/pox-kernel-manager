package com.pox.kernelmanager.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RootVariantTest {
    private fun asset(name: String) = ReleaseAsset(name = name, browser_download_url = "https://x/$name")

    private fun release(tag: String, vararg names: String, prerelease: Boolean = false) =
        GithubRelease(tag_name = tag, prerelease = prerelease, assets = names.map { asset(it) })

    @Test
    fun picksTheNewestStableReleaseWithBothFiles() {
        val releases = listOf(
            release("v3-rc", "Pox-begonia-root.zip", "Pox-begonia-root.zip.sha256", prerelease = true),
            release("v2", "Pox-begonia-root.zip"),
            release("v1", "Pox-begonia-root.zip", "Pox-begonia-root.zip.sha256")
        )
        assertEquals("v1", findRootAsset(releases, RootVariant.KSU, "begonia")?.releaseTag)
        // All three root solutions come out of the one root zip.
        assertEquals("v1", findRootAsset(releases, RootVariant.APATCH, "begonia")?.releaseTag)
        assertNull(findRootAsset(releases, RootVariant.VANILLA, "begonia"))
        assertEquals("Pox-begonia-root-apatch.zip", RootVariant.APATCH.savedName("begonia"))
    }

    @Test
    fun rejectsTextThatIsNotADigest() {
        val digest = "a".repeat(64)
        assertEquals(digest, parseSha256("$digest  Pox-begonia-root.zip\n"))
        assertNull(parseSha256("Not Found"))
    }

    @Test
    fun tellsFolkPatchFromAPatch() {
        assertEquals(RootVariant.FOLKPATCH, RootVariant.running(RootProvider.APATCH, setOf("me.yuki.folk")))
        assertEquals(RootVariant.APATCH, RootVariant.running(RootProvider.APATCH, setOf("me.bmax.apatch")))
        assertNull(RootVariant.running(RootProvider.MAGISK, emptySet()))
    }
}
