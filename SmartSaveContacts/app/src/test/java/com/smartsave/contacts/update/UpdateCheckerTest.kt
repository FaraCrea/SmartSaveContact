package com.smartsave.contacts.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {
    @Test
    fun `compares dotted versions numerically and ignores flavor suffix`() {
        assertTrue(UpdateChecker.isNewer("1.10.0", "1.9.3"))
        assertTrue(UpdateChecker.isNewer("1.1.1", "1.1.0-full"))
        assertFalse(UpdateChecker.isNewer("1.1.0", "1.1.0-full"))
        assertFalse(UpdateChecker.isNewer("1.0.9", "1.1.0"))
        assertTrue(UpdateChecker.isNewer("2", "1.9.9"))
    }

    private fun release(
        tag: String = "v1.2.0",
        draft: Boolean = false,
    ) = """
        {"tag_name":"$tag","draft":$draft,"prerelease":false,"body":"Fitur baru",
         "assets":[
          {"name":"SmartSave-commercial-v1.2.0.apk","size":10,"browser_download_url":"https://x/commercial.apk"},
          {"name":"SmartSave-full-v1.2.0.apk","size":20,"browser_download_url":"https://x/full.apk"},
          {"name":"SmartSave-full-v1.2.0.apk.sha256","size":5,"browser_download_url":"https://x/full.sha256"}
         ]}
        """.trimIndent()

    @Test
    fun `picks the apk matching the installed flavor and its checksum`() {
        val info = UpdateChecker.parseRelease(release(), flavor = "full")!!

        assertEquals("1.2.0", info.versionName)
        assertEquals("https://x/full.apk", info.apkUrl)
        assertEquals("https://x/full.sha256", info.sha256Url)
        assertEquals(20L, info.apkSizeBytes)
    }

    @Test
    fun `ignores drafts and releases without an apk for this flavor`() {
        assertNull(UpdateChecker.parseRelease(release(draft = true), flavor = "full"))
        assertNull(UpdateChecker.parseRelease(release(), flavor = "accessibilityOnly"))
    }
}
