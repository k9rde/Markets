package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.example.auth.isCloudSignInConfigured
import com.example.auth.isFirebaseAvailable
import com.example.auth.safeFirebaseAuth
import com.example.data.ApkInstallStatus
import com.example.data.AppUpdateService
import com.example.data.IraqiFxService
import com.example.data.SettingsRepository
import com.example.data.local.GUEST_USER_ID
import com.example.data.local.GuestInventoryDatabase
import com.example.data.local.LocalInventoryRepository
import com.example.model.InventoryItem
import com.example.model.ProductCategory
import com.example.model.StockActionType
import com.example.ui.MainAppScaffold
import com.example.ui.theme.MarketInventoryTheme
import com.example.utils.NumberInputUtils
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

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
        assertTrue(AppUpdateService.isNewerVersion("v1.1.0", "1.0", remoteVersionCode = 0L, currentVersionCode = 1L))
        assertFalse(AppUpdateService.isNewerVersion("v1.1.0", "1.1.0", remoteVersionCode = 4L, currentVersionCode = 4L))
        assertTrue(AppUpdateService.isNewerVersion("v1.1.0", "1.1.0", remoteVersionCode = 5L, currentVersionCode = 4L))
        assertTrue(AppUpdateService.isNewerVersion("v1.2.0", "1.1.0", remoteVersionCode = 0L, currentVersionCode = 1L))
        assertTrue(AppUpdateService.isNewerVersion("v2.0", "1.9.9", remoteVersionCode = 0L, currentVersionCode = 1L))
        assertFalse(AppUpdateService.isNewerVersion("v1.0.9", "1.1.0", remoteVersionCode = 10L, currentVersionCode = 4L))
    }

    @Test
    fun `app update parser parses version json manifest and cache buster query`() {
        assertEquals(
            "https://k9rde.github.io/Markets/version.json?t=123456",
            AppUpdateService.appendCacheBuster("https://k9rde.github.io/Markets/version.json", 123456L)
        )
        assertEquals(
            "https://k9rde.github.io/Markets/?v=1.2.1&t=789",
            AppUpdateService.appendCacheBuster("https://k9rde.github.io/Markets/?v=1.2.1", 789L)
        )

        val service = AppUpdateService()
        val manifestJson = """
            {
              "versionCode": 5,
              "versionName": "1.2.2",
              "tagName": "v1.2.2",
              "apkFileName": "markets.apk",
              "apkDownloadUrl": "https://k9rde.github.io/Markets/markets.apk",
              "fallbackApkUrl": "https://github.com/k9rde/Markets/releases/latest/download/markets.apk",
              "apkSizeBytes": 16200000,
              "publishedDate": "2026-12-13",
              "changelog": [
                "تحسين الأداء بسرعة 120Hz",
                "دعم التحكم بشفافية الزجاج"
              ]
            }
        """.trimIndent()

        val release = service.parseVersionJsonManifest(manifestJson)
        assertNotNull(release)
        release!!
        assertEquals(5L, release.versionCode)
        assertEquals("1.2.2", release.versionName)
        assertEquals("v1.2.2", release.tagName)
        assertEquals("markets.apk", release.apkFileName)
        assertEquals("https://k9rde.github.io/Markets/markets.apk", release.apkDownloadUrl)
        assertEquals("https://github.com/k9rde/Markets/releases/latest/download/markets.apk", release.fallbackApkUrl)
        assertEquals(16200000L, release.apkSizeBytes)
        assertEquals("2026-12-13", release.publishedDate)
        assertEquals(listOf("تحسين الأداء بسرعة 120Hz", "دعم التحكم بشفافية الزجاج"), release.changelogLines)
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

    @Test
    fun `NumberInputUtils normalizes Arabic-Indic and Persian digits and decimal separators`() {
        assertEquals("123456", NumberInputUtils.filterIntegerInput("١٢٣٤٥٦"))
        assertEquals("7890", NumberInputUtils.filterIntegerInput("۷۸۹۰"))
        assertNull(NumberInputUtils.filterIntegerInput("١٢a"))

        assertEquals("1500.75", NumberInputUtils.filterDecimalInput("١٥٠٠٫٧٥"))
        assertEquals("42.5", NumberInputUtils.filterDecimalInput("۴۲,۵"))
        assertNull(NumberInputUtils.filterDecimalInput("12.345"))

        assertEquals(1500.75, NumberInputUtils.parseDoubleOrNull("١٥٠٠٫٧٥")!!, 0.001)
        assertEquals(250L, NumberInputUtils.parseLongOrNull("٢٥٠"))
        assertNull(NumberInputUtils.parseDoubleOrNull("."))
    }

    @Test
    fun `app update archive compatibility detects signature mismatch and version downgrade`() {
        val pkg = "com.aistudio.marketinventory.kqxmrw"
        assertEquals(
            ApkInstallStatus.COMPATIBLE,
            AppUpdateService.evaluateArchiveCompatibility(
                expectedPackageName = pkg,
                archivePackageName = pkg,
                archiveVersionCode = 1005L,
                installedVersionCode = 1004L,
                archiveCertSha256 = "ABC123",
                installedCertSha256 = "abc123"
            )
        )
        assertEquals(
            ApkInstallStatus.SIGNATURE_MISMATCH,
            AppUpdateService.evaluateArchiveCompatibility(
                expectedPackageName = pkg,
                archivePackageName = pkg,
                archiveVersionCode = 1005L,
                installedVersionCode = 1004L,
                archiveCertSha256 = "DEAD",
                installedCertSha256 = "BEEF"
            )
        )
        assertEquals(
            ApkInstallStatus.VERSION_DOWNGRADE,
            AppUpdateService.evaluateArchiveCompatibility(
                expectedPackageName = pkg,
                archivePackageName = pkg,
                archiveVersionCode = 100L,
                installedVersionCode = 1004L,
                archiveCertSha256 = "ABC",
                installedCertSha256 = "ABC"
            )
        )
        assertEquals(
            ApkInstallStatus.VERSION_DOWNGRADE,
            AppUpdateService.evaluateArchiveCompatibility(
                expectedPackageName = pkg,
                archivePackageName = pkg,
                archiveVersionCode = 1004L,
                installedVersionCode = 1004L,
                archiveCertSha256 = "ABC",
                installedCertSha256 = "ABC"
            )
        )
        assertEquals(
            ApkInstallStatus.PACKAGE_MISMATCH,
            AppUpdateService.evaluateArchiveCompatibility(
                expectedPackageName = pkg,
                archivePackageName = "com.other.app",
                archiveVersionCode = 1005L,
                installedVersionCode = 1004L,
                archiveCertSha256 = "ABC",
                installedCertSha256 = "ABC"
            )
        )
    }

    @Test
    fun `local repository uses stored quantity for audit log diffs`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = GuestInventoryDatabase.getInstance(context)
        val repo = LocalInventoryRepository(db)
        val item = InventoryItem(
            name = "تمر اختبار",
            barcode = "628100188888",
            category = ProductCategory.SWEETS.name,
            unit = "علبة",
            quantity = 20L,
            minStock = 4L,
            costPrice = 1000.0,
            sellingPrice = 1500.0,
            productionDateMillis = 1_700_000_000_000L,
            expirationDateMillis = 1_800_000_000_000L
        )
        assertTrue(repo.addItem(item).isSuccess)
        val saved = repo.observeInventoryItems(GUEST_USER_ID).first()
            .first { it.barcode == "628100188888" }

        assertTrue(repo.adjustStockQuantity(saved, 25L, StockActionType.STOCK_IN, "توريد").isSuccess)
        // Pass stale 'saved' (qty 20) again while DB now has 25 -> diff should be -5 (from 25 -> 20), not 0!
        assertTrue(repo.adjustStockQuantity(saved, 20L, StockActionType.STOCK_OUT, "صرف").isSuccess)

        val logs = repo.observeAuditLogs(GUEST_USER_ID).first()
            .filter { it.itemId == saved.id && it.actionType == StockActionType.STOCK_OUT.name }
        assertTrue(logs.isNotEmpty())
        assertEquals(25L, logs.first().previousQty)
        assertEquals(-5L, logs.first().difference)
    }

    @Test
    fun `circular search button is displayed at bottom right on home screen and opens search`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val settingsRepository = SettingsRepository(context)

        composeTestRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MarketInventoryTheme(darkTheme = true) {
                    MainAppScaffold(
                        currentUserId = GUEST_USER_ID,
                        settingsRepository = settingsRepository,
                        isGuestMode = true
                    )
                }
            }
        }

        val searchButton = composeTestRule.onNodeWithTag("floating_circular_search_button")
        searchButton.assertIsDisplayed()

        val navDashboard = composeTestRule.onNodeWithTag("nav_dashboard")
        navDashboard.assertIsDisplayed()

        val searchBounds = searchButton.getUnclippedBoundsInRoot()
        val navBounds = navDashboard.getUnclippedBoundsInRoot()
        assertTrue(
            "Expected search button on bottom-right to the right of nav bar: search=$searchBounds, nav=$navBounds",
            searchBounds.left >= navBounds.right
        )

        searchButton.performClick()
        composeTestRule.onNodeWithText("البحث الفوري في المخزون").assertIsDisplayed()
    }
}
