package com.example

import com.example.data.model.AppLanguage
import com.example.data.model.AppThemeMode
import com.example.data.model.FulfillmentMethod
import com.example.data.model.OrderStatus
import com.example.data.remote.CatalogDefaults
import com.example.ui.i18n.stringsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun catalogDefaults_containsAllTwelvePlatformsAndCompliantServices() {
        assertEquals(12, CatalogDefaults.platforms.size)
        val expectedSlugs = setOf(
            "tiktok", "telegram", "instagram", "youtube", "facebook",
            "x", "snapchat", "twitch", "discord", "spotify", "pinterest", "linkedin"
        )
        assertEquals(expectedSlugs, CatalogDefaults.platforms.map { it.slug }.toSet())
        assertTrue(CatalogDefaults.services.isNotEmpty())
        assertTrue(CatalogDefaults.services.all { it.minQuantity >= 1 && it.maxQuantity >= it.minQuantity })
    }

    @Test
    fun bilingualStrings_supportEnglishAndAmharic() {
        val en = stringsFor(AppLanguage.EN)
        val am = stringsFor(AppLanguage.AM)
        assertEquals("BOOSTORA", en.brandName)
        assertTrue(am.navHome.isNotBlank() && am.navHome != en.navHome)
        assertTrue(am.signInWithGoogle.isNotBlank())
    }

    @Test
    fun modelEnums_parseSafely() {
        assertEquals(AppLanguage.AM, AppLanguage.fromCode("am"))
        assertEquals(AppLanguage.EN, AppLanguage.fromCode("unknown"))
        assertEquals(AppThemeMode.LIGHT, AppThemeMode.fromCode("light"))
        assertEquals(OrderStatus.REFUNDED, OrderStatus.fromValue("Refunded"))
        assertEquals(FulfillmentMethod.OFFICIAL_LINK, FulfillmentMethod.fromKey("official_link"))
    }
}
