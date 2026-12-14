package com.example

import com.example.update.UpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {

    private val repo = "dono/repo"

    @Test fun compareVersions() {
        assertTrue(UpdateChecker.isNewer("2.1", "2.0"))
        assertTrue(UpdateChecker.isNewer("2.10", "2.9"))
        assertTrue(UpdateChecker.isNewer("3", "2.9.9"))
        assertFalse(UpdateChecker.isNewer("2.1", "2.1.0"))
        assertFalse(UpdateChecker.isNewer("2.0", "2.1"))
    }

    @Test fun newerRelease() {
        val u = UpdateChecker.fromLocation(repo, "https://github.com/dono/repo/releases/tag/v2.2", "2.1")!!
        assertEquals("2.2", u.version)
        assertEquals("https://github.com/dono/repo/releases/download/v2.2/Saldo-RU.apk", u.downloadUrl)
        assertEquals("https://github.com/dono/repo/releases/tag/v2.2", u.pageUrl)
    }

    @Test fun sameVersionOrNoReleaseIsIgnored() {
        assertNull(UpdateChecker.fromLocation(repo, "https://github.com/dono/repo/releases/tag/v2.1", "2.1"))
        // Sem versão publicada, o GitHub redireciona para a lista de versões.
        assertNull(UpdateChecker.fromLocation(repo, "https://github.com/dono/repo/releases", "2.1"))
        assertNull(UpdateChecker.fromLocation(repo, null, "2.1"))
    }
}
