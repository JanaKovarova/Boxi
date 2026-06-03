package com.example.boxi.data

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Unit testy pre [BarcodeUtils].
 *
 * Toto su klasicke JVM unit testy - neziadny Android, neziadny Firebase,
 * spustaju sa rychlo priamo z `./gradlew test`. Idealny prvy krok do testovania,
 * lebo BarcodeUtils je cista funkcia bez zavislosti.
 *
 * @author Jana Kovárová
 */
class BarcodeUtilsTest {

    @Test
    fun `z 13-miestneho EAN kodu vyextrahuje 6-miestny interny kod`() {
        // Beriem znaky na poziciach 6..11 (0-indexovane), teda "301123"
        val result = BarcodeUtils.extractInternalCode("8594013011234")
        assertEquals("301123", result)
    }

    @Test
    fun `funguje aj pre presne 12-miestny vstup`() {
        // 12 znakov je hranicna hodnota - vetva "length >= 12" sa stale aplikuje.
        val result = BarcodeUtils.extractInternalCode("123456789012")
        assertEquals("789012", result)
    }

    @Test
    fun `pri kratsom vstupe vrati cely povodny retazec`() {
        // Poistka aby appka nespadla na nestandardnom vstupe.
        val result = BarcodeUtils.extractInternalCode("12345")
        assertEquals("12345", result)
    }

    @Test
    fun `prazdny vstup vrati prazdny retazec`() {
        assertEquals("", BarcodeUtils.extractInternalCode(""))
    }

    @Test
    fun `dlhsie kody nez 13 znakov sa stale spracuju (vezme sa znak 6 az 11)`() {
        // ML Kit by 13-miestnejsi EAN nemal vratit, ale pre istotu testujeme
        // ze sa funkcia nezbablje ked dostane dlhsi vstup.
        val result = BarcodeUtils.extractInternalCode("99999999999999999")
        assertEquals("999999", result)
    }
}
