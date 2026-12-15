package com.younes.ypharma

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.younes.ypharma.data.DeviceDb
import com.younes.ypharma.data.OfflineBundle
import com.younes.ypharma.data.StaticCatalog
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The download itself, on a device, with the network on.
 *
 * Everything else we run is offline by design: the emulator walk turns the radio off so the screens
 * it photographs are the ones a phone without a connection sees. That means the 20.4 MiB fetch, the
 * xz decode and the file swap have only ever run on a server, never in the app. This test is the
 * one place they run for real: a fresh install with no database, the real host, the real decoder,
 * then a search answered from the file that arrived.
 *
 * The leaflet pack is left out on purpose. It is 301 MiB, it uses the same code path with the other
 * decoder, and pulling it would make this test slow enough that nobody runs it.
 */
@RunWith(AndroidJUnit4::class)
class DbDownloadDeviceTest {

    private val ctx get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun downloadsTheStaticAndChangingFilesThenSearchesFromThem() = runBlocking {
        // A fresh install has nothing: the seed that used to ship inside the APK is gone.
        assertFalse(
            "a fresh install must not already have a database",
            DeviceDb.hasDatabase(ctx, DeviceDb.Part.Static),
        )
        assertNull("OfflineBundle must answer null, not crash, with no file", OfflineBundle.search("panadol", null))

        val parts = listOf(DeviceDb.Part.Static, DeviceDb.Part.Changing)
        val progress = ArrayList<String>()
        val results = DeviceDb.syncAll(
            ctx = ctx,
            parts = parts,
            onPart = { i, n, p -> progress.add("part $i/$n ${p.key}") },
            onProgress = { _, done, total -> if (done == total && total > 0) progress.add("done ${total}B") },
        )

        assertEquals("one result per file", parts.size, results.size)
        for (r in results) {
            assertTrue(
                "file ${r.part.key} did not arrive: check=${r.check} download=${r.download}",
                r.download is DeviceDb.Download.Ready,
            )
            assertTrue("file ${r.part.key} is not on disk", DeviceDb.hasDatabase(ctx, r.part))
        }

        val products = DeviceDb.productCount(ctx)
        assertTrue("the downloaded catalogue is empty", products > 50_000)

        // The search path the screens use, reading the file that just arrived.
        OfflineBundle.reset()
        OfflineBundle.load(ctx)
        assertTrue("OfflineBundle loaded no rows", OfflineBundle.size > 50_000)
        val bundleRows = OfflineBundle.search("panadol", null)
        assertNotNull("OfflineBundle.search answered null with a database present", bundleRows)
        assertTrue(
            "searching panadol against the downloaded file found nothing",
            bundleRows!!.isNotEmpty(),
        )
        assertTrue(
            "the rows do not look like panadol: " + bundleRows.take(3).map { it.tradeNameEn },
            bundleRows.any { it.tradeNameEn.contains("panadol", true) || it.tradeNameAr.orEmpty().contains("بانادول") },
        )

        // The newer reader, on the same file.
        val staticRows = StaticCatalog.search(ctx, "panadol", null)
        assertNotNull("StaticCatalog.search answered null with a database present", staticRows)
        assertTrue("StaticCatalog found nothing for panadol", staticRows!!.isNotEmpty())

        // A second run must not fetch anything again: the files on disk already match their versions.
        val again = DeviceDb.syncAll(ctx = ctx, parts = parts)
        for (r in again) {
            assertTrue(
                "the second run should have found ${r.part.key} up to date, got ${r.check}",
                r.check is DeviceDb.Check.UpToDate,
            )
            assertEquals("the second run downloaded ${r.part.key} again", null, r.download)
        }

        // The UI proof restarts the app offline. Persist the same public guest setting as the
        // sign-in screen's Continue as Guest button; there is no test user or signed-in identity.
        assertTrue(ctx.getSharedPreferences("yp_guest", android.content.Context.MODE_PRIVATE)
            .edit().putBoolean("guest", true).commit())

        // What the run did, in the log, so a failure can be read without the device.
        println("DB-DOWNLOAD-DEVICE ok: products=" + products + " bundleRows=" + bundleRows.size +
            " staticRows=" + staticRows.size + " steps=" + progress)
    }
}
