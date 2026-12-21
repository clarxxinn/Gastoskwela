package com.clarxxinn.gastoskwela

import android.app.Activity
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import com.clarxxinn.gastoskwela.data.Allowance
import com.clarxxinn.gastoskwela.data.Expense
import com.clarxxinn.gastoskwela.data.GastoskwelaDatabase
import com.clarxxinn.gastoskwela.utils.MoneyUtils
import com.clarxxinn.gastoskwela.views.CategoryGrid
import java.io.File
import java.time.Duration
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w380dp-h818dp-mdpi")
class GastoskwelaScreensTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val db get() = GastoskwelaDatabase.getDatabase(context)
    private val main get() = shadowOf(Looper.getMainLooper())

    private fun await(condition: () -> Boolean) {
        repeat(350) {
            main.idleFor(Duration.ofMillis(20))
            if (condition()) return
            Thread.sleep(10)
        }
        error("Screen did not reach the expected state")
    }

    private fun Bitmap.save(name: String) {
        File("build/gastoskwela/$name.png").apply {
            parentFile?.mkdirs()
            outputStream().use { compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    private fun capture(content: ViewGroup, name: String): Bitmap {
        main.idleFor(Duration.ofMillis(500))
        val root = content.getChildAt(0)
        root.setPadding(0, 0, 0, 0)
        fun exact(n: Int) = View.MeasureSpec.makeMeasureSpec(n, View.MeasureSpec.EXACTLY)
        val width = root.resources.configuration.screenWidthDp
        val height = root.resources.configuration.screenHeightDp
        root.measure(exact(width), exact(height))
        root.layout(0, 0, width, height)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(root.context.getColor(R.color.background))
        root.draw(Canvas(bitmap))
        bitmap.save(name)
        assertTrue(name, root.width == width && root.height == height)
        return bitmap
    }

    private fun Activity.screen(name: String) = capture(findViewById(android.R.id.content), name)

    private fun editor(name: String) {
        await { ShadowDialog.getLatestDialog()?.isShowing == true }
        val dialog = ShadowDialog.getLatestDialog()
        capture(dialog.findViewById(android.R.id.content), name)
        dialog.dismiss()
        main.idle()
    }

    @Test
    fun logoFillsCanvasWithTransparentCorners() {
        val size = 512
        val logo = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        requireNotNull(context.getDrawable(R.drawable.ic_brand)).apply {
            setBounds(0, 0, size, size)
            draw(Canvas(logo))
        }
        for (edge in listOf(0, size - 1)) {
            assertEquals(0, logo.getPixel(edge, 0))
            assertEquals(0, logo.getPixel(edge, size - 1))
            assertEquals(context.getColor(R.color.sun), logo.getPixel(edge, size / 2))
            assertEquals(context.getColor(R.color.sun), logo.getPixel(size * 3 / 4, edge))
        }
        logo.save("gastoskwela-logo")
    }

    @Test
    fun launcherArtworkFitsAdaptiveAndThemedIcons() {
        val yellow = context.getColor(R.color.sun)
        val icon = context.getDrawable(R.mipmap.ic_launcher) as AdaptiveIconDrawable
        val surface = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888)
        icon.setBounds(0, 0, 192, 192)
        icon.draw(Canvas(surface))
        assertEquals(yellow, surface.getPixel(96, 8))
        assertEquals(yellow, surface.getPixel(8, 96))
        // The eyes and nose must remain visible inside the adaptive icon mask.
        val navy = 0xff071d39.toInt()
        assertEquals(navy, surface.getPixel(65, 116))
        assertEquals(navy, surface.getPixel(118, 131))
        assertEquals(navy, surface.getPixel(87, 131))

        val themed = requireNotNull(icon.monochrome)
        val bitmap = Bitmap.createBitmap(432, 432, Bitmap.Config.ARGB_8888)
        themed.setBounds(0, 0, 432, 432)
        themed.draw(Canvas(bitmap))
        var pixels = 0
        for (x in 0 until 432) for (y in 0 until 432) {
            if (bitmap.getPixel(x, y) ushr 24 == 0) continue
            pixels++
            val dx = x - 215.5
            val dy = y - 215.5
            assertTrue("Themed icon outside safe area at ($x, $y)", dx * dx + dy * dy <= 132 * 132)
        }
        assertTrue(pixels > 1000)
    }

    private fun renderSplash(size: Int): Bitmap {
        val result = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        requireNotNull(context.getDrawable(R.drawable.ic_gastoskwela_splash)).apply {
            setBounds(0, 0, size, size)
            draw(Canvas(result))
        }
        return result
    }

    @Test
    @Config(qualifiers = "w380dp-h818dp-xxhdpi")
    fun splashFitsSmallAndFullSizeSystemIcons() {
        // Launchers may supply smaller bounds than the standard 288dp splash canvas.
        for (size in listOf(216, 288, 324, 432, 486, 576, 720, 864)) {
            val splash = renderSplash(size)
            if (size == 486) {
                val preview = Bitmap.createBitmap(912, 2026, Bitmap.Config.ARGB_8888)
                preview.eraseColor(context.getColor(R.color.purple_primary))
                Canvas(preview).drawBitmap(splash, (preview.width - size) / 2f, (preview.height - size) / 2f, null)
                preview.save("splash-compact")
            }
            val center = (size - 1) / 2.0
            val radius = size / 3.0
            var left = size
            var right = 0
            var namePixels = 0
            for (y in 0 until size) for (x in 0 until size) {
                val pixel = splash.getPixel(x, y)
                if (pixel ushr 24 == 0) continue
                val dx = x - center
                val dy = y - center
                if (dx * dx + dy * dy > radius * radius) {
                    error("Splash cropped at ($x, $y) on a ${size}px canvas")
                }
                if (y > size * .66 && pixel == android.graphics.Color.WHITE) {
                    namePixels++
                    left = minOf(left, x)
                    right = maxOf(right, x)
                }
            }
            assertTrue("Missing wordmark at ${size}px", namePixels > size * size / 200)
            assertTrue("Incomplete wordmark at ${size}px", left < size * .29 && right > size * .71)
            // Sample the eyes and nose below the cap to catch partial portraits.
            fun checkFeature(x: Double, y: Double) {
                assertEquals("Missing kitten detail at ${size}px", 0xff071d39.toInt(),
                    splash.getPixel((size * x).toInt(), (size * y).toInt()))
            }
            checkFeature(.422, .45)
            checkFeature(.553, .484)
            checkFeature(.481, .492)
        }
    }

    @Test
    fun launchAndSetup() {
        val splash = renderSplash(288)
        // Rounded square corners extend beyond the inscribed circle.
        assertEquals(context.getColor(R.color.sun), splash.getPixel(95, 74))
        assertEquals(0, splash.getPixel(81, 60))
        val launch = Bitmap.createBitmap(380, 818, Bitmap.Config.ARGB_8888)
        launch.eraseColor(context.getColor(R.color.purple_primary))
        Canvas(launch).drawBitmap(splash, 46f, 265f, null)
        launch.save("01")
        Robolectric.buildActivity(OnboardingActivity::class.java).setup().use {
            val activity = it.get()
            repeat(3) { index ->
                val screen = activity.screen("0${index + 2}")
                val poster = activity.findViewById<View>(R.id.imgOnboarding)
                // Check the cap in the poster, excluding the separate logo in the header.
                val area = android.graphics.Rect()
                poster.getDrawingRect(area)
                activity.findViewById<ViewGroup>(android.R.id.content).offsetDescendantRectToMyCoords(poster, area)
                val hasCap = (area.top until area.bottom step 4).any { y ->
                    (area.left until area.right step 4).any { x -> screen.getPixel(x, y) == 0xff684ce6.toInt() }
                }
                assertTrue("Missing kitten on onboarding page ${index + 1}", hasCap)
                activity.findViewById<View>(R.id.btnOnboardingNext).performClick()
            }
            assertEquals(AllowanceSetupActivity::class.java.name, shadowOf(activity).nextStartedActivity.component?.className)
        }
        runBlocking(Dispatchers.IO) { db.clearAllTables() }
        Robolectric.buildActivity(AllowanceSetupActivity::class.java).setup().use {
            val activity = it.get()
            activity.screen("05")
            activity.findViewById<View>(R.id.cardCustom).performClick()
            activity.findViewById<View>(R.id.btnSetupNext).performClick()
            await { activity.findViewById<View>(R.id.etSetupSource).isShown }
            activity.screen("06")
        }
    }

    @Test
    fun dashboardAndAllTransactionScreens() {
        val now = LocalDate.now()
        runBlocking(Dispatchers.IO) {
            db.clearAllTables()
            val records = listOf(
                Triple("Lunch at the canteen", 85, "Food"), Triple("Jeepney ride", 20, "Transportation"),
                Triple("Photocopies", 15, "School Supplies"), Triple("Mobile data", 50, "Load/Internet"),
                Triple("Merienda", 60, "Food"), Triple("Lab materials", 165, "Projects"),
                Triple("Iced coffee", 65, "Food"), Triple("Notebook", 85, "School Supplies"),
                Triple("Tricycle ride", 45, "Transportation"), Triple("Snacks", 95, "Groceries"),
                Triple("Bus fare", 75, "Transportation")
            )
            val ages = listOf(0L, 0L, 0L, 1L, 1L, 2L, 3L, 4L, 4L, 5L, 6L)
            records.indices.reversed().forEach { i ->
                val (name, amount, category) = records[i]
                db.expenseDao().insertExpense(Expense(amountCentavos = amount * 100L, category = category,
                    date = now.minusDays(ages[i]).toString(), description = name, paymentMethod = if (i in 2..3) "GCash" else "Cash"))
            }
            db.allowanceDao().insertAllowance(Allowance(amountCentavos = 150000, source = "Weekly baon", date = now.minusDays(4).toString()))
            db.allowanceDao().insertAllowance(Allowance(amountCentavos = 50000, source = "Extra allowance", date = now.minusDays(6).toString()))
        }
        Robolectric.buildActivity(MainActivity::class.java).setup().use {
            val activity = it.get()
            fun click(id: Int) = activity.findViewById<View>(id).performClick()
            fun checkAmount(id: Int, cents: Long) = await {
                activity.findViewById<TextView>(id)?.text?.toString() == MoneyUtils.format(cents)
            }
            checkAmount(R.id.tvHomeBalance, 124000)
            activity.screen("07")
            click(R.id.eye)
            assertEquals("₱••••", activity.findViewById<TextView>(R.id.tvHomeBalance).text.toString())
            click(R.id.eye)
            activity.selectTab(R.id.nav_expenses)
            await { activity.findViewById<View>(R.id.expenseRow) != null && activity.findViewById<View>(R.id.etSearchExpenses) != null }
            activity.screen("08")
            click(R.id.expenseRow)
            editor("10")
            activity.selectTab(R.id.nav_allowance)
            checkAmount(R.id.tvHomeBalance, 124000)
            await { activity.findViewById<View>(R.id.expenseRow) != null }
            activity.screen("11")
            click(R.id.btnAddAllowance)
            editor("12")
            click(R.id.expenseRow)
            editor("13")
            click(R.id.tabAllowanceHistory)
            checkAmount(R.id.tvHistoryBalance, 124000)
            activity.screen("14")
            activity.selectTab(R.id.nav_reports)
            checkAmount(R.id.tvReportTotalExpenses, 76000)
            activity.screen("15")
            click(R.id.year)
            val thisYear = listOf(12000L, 11000L, 16500L, 6500L, 13000L, 9500L, 7500L).take(now.dayOfYear).sum()
            checkAmount(R.id.tvReportTotalExpenses, thisYear)
            click(R.id.btnReportMonth)
            checkAmount(R.id.tvReportTotalExpenses, 76000)
            click(R.id.btnReportPeriod)
            checkAmount(R.id.tvReportTotalExpenses, 12000)
            click(R.id.periodPrev)
            checkAmount(R.id.tvReportTotalExpenses, 11000)
            click(R.id.week)
            activity.findViewById<ViewGroup>(R.id.categoryLegendContainer).getChildAt(0).performClick()
            await { activity.findViewById<android.widget.CompoundButton>(R.id.chipFood)?.isChecked == true }
        }
        Robolectric.buildActivity(AddExpenseActivity::class.java).setup().use { it.get().screen("09") }
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp-night-mdpi")
    fun compactHomeAndQuickAddStayLightWithSystemNightMode() {
        assertEquals(Configuration.UI_MODE_NIGHT_YES,
            context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK)
        runBlocking(Dispatchers.IO) { db.clearAllTables() }
        Robolectric.buildActivity(MainActivity::class.java).setup().use {
            val activity = it.get()
            await { activity.findViewById<View>(R.id.quickAdd) != null }
            assertLightPalette(activity)
            activity.screen("compact")
            val quick = activity.findViewById<ViewGroup>(R.id.quickAdd)
            (quick.getChildAt(0) as ViewGroup).getChildAt(2).performClick()
            val intent = shadowOf(activity).nextStartedActivity
            assertEquals("School Supplies", intent.getStringExtra(AddExpenseActivity.EXTRA_CATEGORY))
            Robolectric.buildActivity(AddExpenseActivity::class.java, intent).setup().use { form ->
                assertLightPalette(form.get())
                form.get().screen("school")
                val grid = form.get().findViewById<CategoryGrid>(R.id.categories)
                assertEquals("School Supplies", grid.category)
                grid.category = "Projects"
                form.recreate()
                assertLightPalette(form.get())
                assertEquals("Projects", form.get().findViewById<CategoryGrid>(R.id.categories).category)
            }
        }
    }

    private fun assertLightPalette(activity: Activity) {
        assertEquals(0xfffff9ed.toInt(), activity.getColor(R.color.background))
        assertEquals(0xff25233c.toInt(), activity.getColor(R.color.text_primary))
        val attrs = activity.obtainStyledAttributes(intArrayOf(
            android.R.attr.isLightTheme, android.R.attr.forceDarkAllowed
        ))
        try {
            assertTrue(attrs.getBoolean(0, false))
            assertTrue(!attrs.getBoolean(1, true))
        } finally {
            attrs.recycle()
        }
    }
}
