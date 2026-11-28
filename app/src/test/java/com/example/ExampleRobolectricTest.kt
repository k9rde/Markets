package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.auth.isCloudSignInConfigured
import com.example.auth.isFirebaseAvailable
import com.example.auth.safeFirebaseAuth
import com.example.data.AppUpdateService
import com.example.data.IraqiFxService
import com.example.data.local.GUEST_USER_ID
import com.example.data.local.GuestInventoryDatabase
import com.example.data.local.LocalInventoryRepository
import com.example.model.InventoryItem
import com.example.model.ProductCategory
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

    @Test
    fun `read string from context matches Aswaqi`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("أسواقي", appName)
    }

    @Test
    fun `firebase guards and MainActivity launch do not crash without FirebaseApp`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        FirebaseApp.getApps(context).toList().forEach { app ->
            runCatching { app.delete() }
        }
        if (FirebaseApp.getApps(context).isEmpty()) {
            val available = isFirebaseAvailable(context)
            if (!available) {
                assertNull(safeFirebaseAuth(context))
                assertFalse(isCloudSignInConfigured(context))
            }
        }
        val controller = Robolectric.buildActivity(MainActivity::class.java).create()
        assertNotNull(controller.get())
        controller.destroy()
    }

    @Test
    fun `guest room repository inserts and reads inventory item`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = GuestInventoryDatabase.getInstance(context)
        val repo = LocalInventoryRepository(db)
        val item = InventoryItem(
            name = "حليب طازج اختبار",
            barcode = "628100199999",
            category = ProductCategory.DAIRY.name,
            unit = "عبوة",
            quantity = 10L,
            minStock = 3L,
            costPrice = 1000.0,
            sellingPrice = 1500.0,
            productionDateMillis = 1_700_000_000_000L,
            expirationDateMillis = 1_800_000_000_000L
        )
        val addRes = repo.addItem(item)
        assertTrue(addRes.isSuccess)
        val loaded = repo.observeInventoryItems(GUEST_USER_ID).first()
        assertTrue(loaded.any { it.barcode == "628100199999" })
    }

    @Test
    fun `iraqi fx parser handles json and html fallback`() {
        val service = IraqiFxService()
        val jsonQuote = service.parseFxJsonPayload(
            """{"asOf":"2026-11-28","data":{"parallel":{"sell":151000,"buy":150000}}}"""
        )
        assertEquals(151000.0, jsonQuote.sellRatePer100, 0.01)
        assertEquals(150000.0, jsonQuote.buyRatePer100, 0.01)

        val htmlQuote = service.parseFxHtmlFallback(
            """<html><script>{"parallel":{"sell":1525,"buy":1515},"asOf":"2026-11-28"}</script></html>"""
        )
        assertEquals(152500.0, htmlQuote.sellRatePer100, 0.01)
    }

    @Test
    fun `app update version comparator detects newer versions accurately`() {
        assertTrue(AppUpdateService.isNewerVersion("v1.1.0", "1.0"))
        assertFalse(AppUpdateService.isNewerVersion("v1.1.0", "1.1.0"))
        assertTrue(AppUpdateService.isNewerVersion("v1.2.0", "1.1.0"))
        assertTrue(AppUpdateService.isNewerVersion("v2.0", "1.9.9"))
        assertFalse(AppUpdateService.isNewerVersion("v1.0.9", "1.1.0"))
    }

    @Test
    fun `app update parser extracts apk asset and arabic changelog bullets`() {
        val service = AppUpdateService()
        val sampleJson = """
            {
              "tag_name": "v1.2.0",
              "name": "أسواقي — Markets v1.2.0",
              "published_at": "2026-11-28T10:00:00Z",
              "body": "### ما تم إضافته وتحديثه\n- ميزة التحديث المباشر من داخل التطبيق\n- تحسين سرعة الماسح الضوئي\n### التثبيت على أندرويد\n- حمّل ملف APK من الأسفل",
              "assets": [
                {
                  "name": "Aswaqi-Markets.apk",
                  "browser_download_url": "https://github.com/k9rde/Markets/releases/download/v1.2.0/Aswaqi-Markets.apk",
                  "size": 14500000
                }
              ]
            }
        """.trimIndent()

        val release = service.parseReleaseJson(sampleJson)
        assertNotNull(release)
        release!!
        assertEquals("v1.2.0", release.tagName)
        assertEquals("1.2.0", release.versionName)
        assertEquals("https://github.com/k9rde/Markets/releases/download/v1.2.0/Aswaqi-Markets.apk", release.apkDownloadUrl)
        assertEquals(14500000L, release.apkSizeBytes)
        assertEquals("2026-11-28", release.publishedDate)
        assertEquals(
            listOf(
                "ميزة التحديث المباشر من داخل التطبيق",
                "تحسين سرعة الماسح الضوئي"
            ),
            release.changelogLines
        )
    }
}
