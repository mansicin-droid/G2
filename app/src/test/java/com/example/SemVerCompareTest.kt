package com.example

import com.example.data.GameSettings
import com.example.update.SemVerCompare
import com.example.update.UpdateCheckResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SemVerCompareTest {

    @Test
    fun `newer patch and minor versions return true`() {
        assertTrue(SemVerCompare.isNewerVersion("v1.0.1", "1.0.0"))
        assertTrue(SemVerCompare.isNewerVersion("v1.2.0", "1.1.9"))
        assertTrue(SemVerCompare.isNewerVersion("V2.0.0", "1.9.9"))
    }

    @Test
    fun `equal or older versions return false`() {
        assertFalse(SemVerCompare.isNewerVersion("v1.0.0", "1.0.0"))
        assertFalse(SemVerCompare.isNewerVersion("v1.0.0", "1.0.1"))
        assertFalse(SemVerCompare.isNewerVersion("", "1.0.0"))
    }

    @Test
    fun `auto update prompt respects toggle and skipped version tag`() {
        val defaultSettings = GameSettings()
        assertTrue(defaultSettings.autoUpdateEnabled)
        assertTrue(defaultSettings.shouldAutoPromptUpdate("v1.2.0"))
        assertFalse(defaultSettings.shouldAutoPromptUpdate(""))

        val skippedSettings = defaultSettings.copy(skippedUpdateTag = "v1.2.0")
        assertFalse(skippedSettings.shouldAutoPromptUpdate("v1.2.0"))
        assertTrue(skippedSettings.shouldAutoPromptUpdate("v1.2.1"))

        val disabledSettings = defaultSettings.copy(autoUpdateEnabled = false)
        assertFalse(disabledSettings.shouldAutoPromptUpdate("v1.2.1"))
    }

    @Test
    fun `update available preserves release page fallback url`() {
        val info = UpdateCheckResult.UpdateAvailable(
            versionTag = "v1.3.0",
            releaseNotes = "Yeni dünya!",
            apkAssetName = "app-release.apk",
            apkSizeBytes = 12_000_000L,
            targetUrl = "https://github.com/mansicin-droid/G/releases/download/v1.3.0/app-release.apk",
            releasePageUrl = "https://github.com/mansicin-droid/G/releases/tag/v1.3.0"
        )
        assertEquals("v1.3.0", info.versionTag)
        assertTrue(info.targetUrl.endsWith(".apk"))
        assertTrue(info.releasePageUrl.contains("/releases/"))
    }
}
