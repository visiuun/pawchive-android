package pw.pawchive.app.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdaterVersionTest {
    @Test fun newerVersionsAreDetected() {
        assertTrue(Updater.isNewer("1.2.0", "1.1.0"))
        assertTrue(Updater.isNewer("1.10.0", "1.9.2"))
        assertTrue(Updater.isNewer("2.0", "1.9.9"))
        assertTrue(Updater.isNewer("1.1.1", "1.1"))
    }

    @Test fun sameOrOlderIsNotAnUpdate() {
        assertFalse(Updater.isNewer("1.1.0", "1.1.0"))
        assertFalse(Updater.isNewer("1.1", "1.1.0"))
        assertFalse(Updater.isNewer("1.0.1", "1.1.0"))
        assertFalse(Updater.isNewer("1.1.0-beta", "1.1.0"))
    }
}
