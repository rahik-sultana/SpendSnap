package com.example.expensetracker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class SmartIconResolverTest {

    @Test
    fun suggestCategory_mapsUniversityFeeToEducation() {
        assertEquals(Category.EDUCATION, SmartIconResolver.suggestCategory("University fee"))
        assertEquals(Category.EDUCATION, SmartIconResolver.suggestCategory("Semester tuition"))
    }

    @Test
    fun suggestCategory_mapsCommonKeywords() {
        assertEquals(Category.TRANSPORT, SmartIconResolver.suggestCategory("Uber ride to office"))
        assertEquals(Category.FOOD, SmartIconResolver.suggestCategory("Morning coffee"))
        assertEquals(Category.BILLS, SmartIconResolver.suggestCategory("DESCO electricity bill"))
        assertEquals(Category.HEALTH, SmartIconResolver.suggestCategory("Doctor medicine"))
        assertNull(SmartIconResolver.suggestCategory("   "))
        assertNull(SmartIconResolver.suggestCategory("Random xyz item"))
    }

    @Test
    fun matchLocal_matchesUniversityFeeToEducationIcon() {
        val match = SmartIconResolver.matchLocal("University fee", Category.FOOD)
        assertNotNull(match)
        assertEquals(R.drawable.ic_cat_education, match!!.iconRes)
    }

    @Test
    fun banglishPhrases_matchExpectedCategoryAndIcon() {
        assertEquals(Category.FOOD, SmartIconResolver.suggestCategory("Dupurer Khawa"))
        assertEquals(Category.FOOD, SmartIconResolver.suggestCategory("Rater khabar"))
        assertEquals(Category.BILLS, SmartIconResolver.suggestCategory("Basa vara"))
        assertEquals(Category.HEALTH, SmartIconResolver.suggestCategory("Daktar dekhano"))
        assertEquals(Category.EDUCATION, SmartIconResolver.suggestCategory("Boi kena"))
        assertEquals(Category.SHOPPING, SmartIconResolver.suggestCategory("Jama kena"))

        val lunchMatch = SmartIconResolver.matchLocal("Dupurer Khawa", Category.OTHER)
        assertNotNull(lunchMatch)
        assertEquals(R.drawable.ic_cat_food, lunchMatch!!.iconRes)
    }

    @Test
    fun parseAiClassification_parsesValidAndIgnoresInvalidJson() {
        val valid = SmartIconResolver.parseAiClassification(
            """```json {"category":"BILLS","keyword":"home"} ```"""
        )
        assertNotNull(valid)
        assertEquals(Category.BILLS, valid!!.category)
        assertEquals("home", valid.keyword)

        assertNull(SmartIconResolver.parseAiClassification("not json"))
        assertNull(SmartIconResolver.parseAiClassification("""{"category":"INCOME","keyword":""}"""))
    }
}
