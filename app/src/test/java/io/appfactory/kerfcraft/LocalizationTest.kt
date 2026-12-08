package io.appfactory.kerfcraft

import android.content.Context
import android.view.View
import androidx.test.core.app.ApplicationProvider
import io.appfactory.kerfcraft.platform.AppLocaleManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [31])
class LocalizationTest {
    private val appContext: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun supportedLocalesContainAllThirteenLanguages() {
        val tags = AppLocaleManager.supportedLocales.map { it.languageTag }
        assertEquals(
            listOf("en", "es", "pt-BR", "fr", "de", "it", "ja", "ko", "zh-CN", "hi", "id", "tr", "ar"),
            tags,
        )
    }

    @Test
    fun normalizeSupportedTagHandlesLegacyIndonesianAndRegionFallbacks() {
        assertEquals("id", AppLocaleManager.normalizeSupportedTag("in"))
        assertEquals("id", AppLocaleManager.normalizeSupportedTag("in-ID"))
        assertEquals("pt-BR", AppLocaleManager.normalizeSupportedTag("pt"))
        assertEquals("zh-CN", AppLocaleManager.normalizeSupportedTag("zh_Hans_CN"))
        assertEquals("ar", AppLocaleManager.normalizeSupportedTag("ar-SA"))
        assertEquals("", AppLocaleManager.normalizeSupportedTag("xx-UNKNOWN"))
    }

    @Test
    fun arabicLocaleEnablesRtlLayoutDirectionAndLoadsTranslatedStrings() {
        val enContext = AppLocaleManager.createLocalizedContext(appContext, "en")
        val arContext = AppLocaleManager.createLocalizedContext(appContext, "ar")

        assertEquals(View.LAYOUT_DIRECTION_RTL, arContext.resources.configuration.layoutDirection)
        val enSettings = enContext.getString(R.string.nav_settings)
        val arSettings = arContext.getString(R.string.nav_settings)
        assertTrue(arSettings.isNotBlank())
        assertNotEquals(enSettings, arSettings)
    }

    @Test
    fun allTwelveTargetLocalesResolveCoreStringsWithoutFormatErrors() {
        val enSettings = AppLocaleManager.createLocalizedContext(appContext, "en").getString(R.string.nav_settings)
        for (locale in AppLocaleManager.supportedLocales.filter { it.languageTag != "en" }) {
            val localized = AppLocaleManager.createLocalizedContext(appContext, locale.languageTag)
            val appName = localized.getString(R.string.app_name)
            val settingsTitle = localized.getString(R.string.nav_settings)
            val langTitle = localized.getString(R.string.settings_language_title)
            val ripDesc = localized.getString(R.string.cut_desc_rip_strip, "Side")
            assertFalse("Blank app_name for ${locale.languageTag}", appName.isBlank())
            assertFalse("Blank nav_settings for ${locale.languageTag}", settingsTitle.isBlank())
            assertFalse("Blank settings_language_title for ${locale.languageTag}", langTitle.isBlank())
            assertTrue(
                "Missing formatted arg in cut_desc_rip_strip for ${locale.languageTag}",
                ripDesc.contains("Side"),
            )
            assertNotEquals("Untranslated nav_settings for ${locale.languageTag}", enSettings, settingsTitle)

            val introCta = localized.getString(R.string.cta_start_intro_7d, "$0.99")
            val introCycle = localized.getString(R.string.plan_intro_then_cycle, "$0.99", "$19.99/yr")
            val renewalIntro = localized.getString(R.string.sub_disclosure_renewal, "$0.99", "$19.99/yr")
            val renewalStd = localized.getString(R.string.sub_disclosure_renewal_standard, "$19.99/yr")
            val summaryLabel = localized.getString(R.string.sub_val_summary)
            assertTrue("Missing intro price in cta for ${locale.languageTag}", introCta.contains("$0.99"))
            assertTrue("Missing cycle price in plan for ${locale.languageTag}", introCycle.contains("$19.99/yr"))
            assertTrue(
                "Missing Google Play in intro disclosure for ${locale.languageTag}",
                renewalIntro.contains("Google Play"),
            )
            assertTrue(
                "Missing Google Play in std disclosure for ${locale.languageTag}",
                renewalStd.contains("Google Play"),
            )
            assertFalse("Blank sub_val_summary for ${locale.languageTag}", summaryLabel.isBlank())
            val bfVal = localized.getString(R.string.lumber_bf_value, 12.5)
            val estWeight = localized.getString(R.string.lumber_est_weight, 42.0)
            val previewBf = localized.getString(R.string.lumber_preview_bf, 6.0, 6.9)
            val tally = localized.getString(R.string.lumber_tally_summary, 6.9, "$62.10")
            val qtySuffix = localized.getString(R.string.part_quantity_suffix, "Ply", 4)
            assertTrue(bfVal.contains("BF") && estWeight.isNotBlank())
            assertTrue(previewBf.contains("BF") && qtySuffix.contains("Ply") && tally.contains("$62.10"))
        }
        val enSummary = AppLocaleManager.createLocalizedContext(appContext, "en").getString(R.string.sub_val_summary)
        assertNotEquals("Preview", enSummary)
    }
}
