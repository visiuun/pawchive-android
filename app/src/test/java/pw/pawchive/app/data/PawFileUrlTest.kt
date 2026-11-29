package pw.pawchive.app.data

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** File shapes below are copied verbatim from live /api/v1 responses. */
class PawFileUrlTest {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true; coerceInputValues = true; explicitNulls = false }
    private fun file(s: String) = json.decodeFromString(PawFile.serializer(), s)

    @Test fun storageServerFileUsesServerDataUrl() {
        val f = file("""{"name":"Bakugo 2 (6 to 10).mp4","path":"/2dd/ee/ddeef1c0184e1ecb36e88949abdc74477339978a65d25e5959f73c2054de63e0.mp4","server":"https://n4.pawchive.pw"}""")
        val expected = "https://n4.pawchive.pw/data/2dd/ee/ddeef1c0184e1ecb36e88949abdc74477339978a65d25e5959f73c2054de63e0.mp4?f=Bakugo%202%20%286%20to%2010%29.mp4"
        assertTrue(f.isVideo)
        assertEquals(expected, f.downloadUrl)
        assertEquals(expected, f.streamUrl)
        assertTrue(f.canPlay)
    }

    @Test fun serverImageFullAndThumb() {
        val f = file("""{"name":"Aqua - Konosuba_01.png","path":"/2cb/b0/cbb07da0111608f0ff59e5b7de0bff8055f624b6281d57dc1d73e9972aa596b7.png","server":"https://n4.pawchive.pw"}""")
        assertEquals("https://n4.pawchive.pw/data/2cb/b0/cbb07da0111608f0ff59e5b7de0bff8055f624b6281d57dc1d73e9972aa596b7.png?f=Aqua%20-%20Konosuba_01.png", f.fullUrl)
        // The site drops the leading storage flag digit for thumbnails.
        assertEquals("https://img.pawchive.pw/thumbnail/data/cb/b0/cbb07da0111608f0ff59e5b7de0bff8055f624b6281d57dc1d73e9972aa596b7.png", f.thumbUrl)
    }

    @Test fun deferredHlsVideo() {
        val f = file("""{"name":"792963735.mp4","deferred":true,"temp_url":"https://t2.pawchive.pw/v/c876f56fc97b1c0b/master.m3u8?e=1795930610&s=b896","temp_download_url":"https://t2.pawchive.pw/d/c876f56fc97b1c0b/792963735.mp4?e=1795930610&s=e7cf","temp_expires":"2026-12-29T00:00:00+00:00"}""")
        assertTrue(f.isVideo)
        assertTrue(f.isHls)
        assertEquals("https://t2.pawchive.pw/v/c876f56fc97b1c0b/master.m3u8?e=1795930610&s=b896", f.streamUrl)
        assertEquals("https://t2.pawchive.pw/d/c876f56fc97b1c0b/792963735.mp4?e=1795930610&s=e7cf", f.downloadUrl)
    }

    @Test fun deferredArchiveIsNotAVideoAndDownloadsFromTempUrl() {
        val f = file("""{"name":"[Extra] Wife 50 - Haruhime Sanjouno.zip","deferred":true,"temp_url":"https://t4.pawchive.pw/f/3feef87c2a7d11f9/%5BExtra%5D%20Wife%2050%20-%20Haruhime%20Sanjouno.zip?e=1795930611&s=3cab","temp_expires":"2026-12-13T00:00:00+00:00"}""")
        assertFalse(f.isVideo)
        assertFalse(f.isHls)
        assertFalse(f.canPlay)
        assertEquals("https://t4.pawchive.pw/f/3feef87c2a7d11f9/%5BExtra%5D%20Wife%2050%20-%20Haruhime%20Sanjouno.zip?e=1795930611&s=3cab", f.downloadUrl)
    }

    @Test fun deferredPreviewImagePrefersFullTempFile() {
        val f = file("""{"name":"(1).png","path":"/75/9a/759a0f6e79c97e4f39a2e4e0334b47f959e510d38d6ea7bf0dd0b0bcb810ab15.png","preview_only":true,"temp_url":"https://t3.pawchive.pw/f/245fa868270da537/%281%29.png?e=1&s=2","temp_expires":"2026-12-13T00:00:00+00:00"}""")
        assertTrue(f.isImage)
        assertFalse(f.isVideo)
        assertEquals("https://t3.pawchive.pw/f/245fa868270da537/%281%29.png?e=1&s=2", f.fullUrl)
        assertEquals("https://img.pawchive.pw/thumbnail/data/75/9a/759a0f6e79c97e4f39a2e4e0334b47f959e510d38d6ea7bf0dd0b0bcb810ab15.png", f.thumbUrl)
    }

    @Test fun previewOnlyImageFallsBackToThumbnail() {
        val f = file("""{"name":"1 .webp","path":"/5e/be/5ebea1c1603f4570aae93ede7e4998d17dd2786db82074dda19b42b097b47727.webp","preview_only":true}""")
        assertEquals("https://img.pawchive.pw/thumbnail/data/5e/be/5ebea1c1603f4570aae93ede7e4998d17dd2786db82074dda19b42b097b47727.webp", f.fullUrl)
    }

    @Test fun previewOnlyNonImageHasNoBrokenUrl() {
        // The thumbnail host 404s for non-images, so don't offer a download that will fail.
        val f = file("""{"name":"clip.mp4","path":"/ab/cd/abcd.mp4","preview_only":true}""")
        assertNull(f.downloadUrl)
        assertFalse(f.canPlay)
    }

    @Test fun audioIsPlayable() {
        val f = file("""{"name":"final.wav","path":"/2ce/74/ce74.wav","server":"https://n3.pawchive.pw"}""")
        assertTrue(f.isAudio)
        assertTrue(f.canPlay)
        assertEquals("https://n3.pawchive.pw/data/2ce/74/ce74.wav?f=final.wav", f.streamUrl)
    }

    @Test fun fancardUsesThumbnailHost() {
        val f = json.decodeFromString(Fancard.serializer(), """{"id":8649,"user_id":"37736420","file_id":8649,"price":"1000","hash":"b804011ce50cbf64750c71b20c0e59ae2baf7a6994f4684a301ea97a0ba06d96","mime":"image/webp","ext":".webp","size":33406}""")
        assertEquals("https://img.pawchive.pw/thumbnail/data/b8/04/b804011ce50cbf64750c71b20c0e59ae2baf7a6994f4684a301ea97a0ba06d96.webp", f.url)
    }

    @Test fun postThumbnailSkipsNonImageMainFile() {
        val p = json.decodeFromString(Post.serializer(), """{"id":"1","user":"u","service":"patreon",
            "file":{"name":"a.mp4","path":"/2dd/ee/ddee.mp4","server":"https://n4.pawchive.pw"},
            "attachments":[{"name":"b.jpg","path":"/29b/2b/9b2b.jpg","server":"https://n4.pawchive.pw"}]}""")
        assertEquals("https://img.pawchive.pw/thumbnail/data/9b/2b/9b2b.jpg", p.thumbUrl)
    }
}
