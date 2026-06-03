package com.example.boxi.ui

import app.cash.turbine.test
import com.example.boxi.data.FakeStockSource
import com.example.boxi.data.StockEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Unit testy pre [BoxiViewModel].
 *
 * ViewModel testujeme s [FakeStockSource] namiesto skutocneho Firestore -
 * vsetko bezi v pamati a testy su rychle aj stabilne.
 *
 * Vysvetlenie dolezitych vecí:
 *  - `runTest` = JUnit nevie standardne pracovat s coroutines; runTest vie
 *    pockat na ich dokoncenie a posuvat virtualny cas.
 *  - `Dispatchers.setMain` = ViewModel pouziva viewModelScope, ktory pod kapotou
 *    bezi na Main dispatcheri. V JVM teste ale ziadny Main neexistuje, takze ho
 *    nahradime testovacim.
 *  - Turbine = pohodlne ziskanie hodnot z Flow v testoch (`awaitItem()`).
 *
 * @author Jana Kovárová
 */
@OptIn(ExperimentalCoroutinesApi::class)
class BoxiViewModelTest {

    // Volame setMain pred kazdym testom a resetMain po nom, aby sa testy
    // navzajom neovplyvnovali.
    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // ====================== INPUT FILTROVANIE ======================

    @Test
    fun `onInputChange povoli len cislice`() {
        val viewModel = BoxiViewModel(FakeStockSource())
        viewModel.onInputChange("ab12cd34")
        assertEquals("1234", viewModel.input.value)
    }

    @Test
    fun `onInputChange obmedzi vstup na maximalne 6 znakov`() {
        val viewModel = BoxiViewModel(FakeStockSource())
        viewModel.onInputChange("123456789")
        assertEquals("123456", viewModel.input.value)
    }

    @Test
    fun `onInputChange prazdny retazec ostane prazdny`() {
        val viewModel = BoxiViewModel(FakeStockSource())
        viewModel.onInputChange("")
        assertEquals("", viewModel.input.value)
    }

    // ====================== VYHLADAVANIE ======================

    @Test
    fun `searchResults pri prazdnom inpute vracia prazdny zoznam`() = runTest {
        val fake = FakeStockSource(
            initial = listOf(
                StockEntry(productCode = "301123", boxCode = "BOX-A", quantity = 5)
            )
        )
        val viewModel = BoxiViewModel(fake)

        viewModel.searchResults.test {
            assertEquals(emptyList<StockEntry>(), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `searchResults vrati len zaznamy s presne pasujucim productCode`() = runTest {
        val fake = FakeStockSource(
            initial = listOf(
                StockEntry(productCode = "301123", boxCode = "BOX-A", quantity = 5),
                StockEntry(productCode = "301123", boxCode = "BOX-B", quantity = 2),
                StockEntry(productCode = "999999", boxCode = "BOX-C", quantity = 1)
            )
        )
        val viewModel = BoxiViewModel(fake)

        viewModel.onInputChange("301123")

        viewModel.searchResults.test {
            // Prve item moze byt prazdny zoznam (initial value zo stateIn),
            // takze cakame az kym dostaneme zhodu.
            var current = awaitItem()
            while (current.isEmpty()) current = awaitItem()

            assertEquals(2, current.size)
            assertTrue(current.all { it.productCode == "301123" })
            cancelAndIgnoreRemainingEvents()
        }
    }

    // ====================== AKCIE NAD SKLADOM ======================

    @Test
    fun `receive prida 1 ks do prazdneho skladu`() = runTest {
        val fake = FakeStockSource()
        val viewModel = BoxiViewModel(fake)

        var done = false
        viewModel.receive("301123", "BOX-A") { done = true }

        assertTrue("callback sa nezavolal", done)
        val sklad = fake.observeAllStock()
        sklad.test {
            val stav = awaitItem()
            assertEquals(1, stav.size)
            assertEquals(1, stav.first().quantity)
            assertEquals("301123", stav.first().productCode)
            assertEquals("BOX-A", stav.first().boxCode)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `dispatch existujuceho produktu znizi pocet`() = runTest {
        val fake = FakeStockSource(
            initial = listOf(StockEntry("301123", "BOX-A", quantity = 3))
        )
        val viewModel = BoxiViewModel(fake)

        var result: Boolean? = null
        viewModel.dispatch("301123", "BOX-A") { result = it }

        assertEquals(true, result)
        fake.observeAllStock().test {
            assertEquals(2, awaitItem().first().quantity)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `dispatch neexistujuceho produktu vrati false`() = runTest {
        val viewModel = BoxiViewModel(FakeStockSource())

        var result: Boolean? = null
        viewModel.dispatch("301123", "BOX-A") { result = it }

        assertEquals(false, result)
    }

    @Test
    fun `fixLocation s rovnakou starou a novou krabicou zlyha`() = runTest {
        val fake = FakeStockSource(
            initial = listOf(StockEntry("301123", "BOX-A", quantity = 3))
        )
        val viewModel = BoxiViewModel(fake)

        var result: Boolean? = null
        viewModel.fixLocation("301123", "BOX-A", "BOX-A", 1) { result = it }

        assertFalse("presun do rovnakej krabice musi zlyhat", result!!)
    }

    @Test
    fun `fixLocation presunie zadany pocet kusov medzi krabicami`() = runTest {
        val fake = FakeStockSource(
            initial = listOf(StockEntry("301123", "BOX-A", quantity = 5))
        )
        val viewModel = BoxiViewModel(fake)

        var result: Boolean? = null
        viewModel.fixLocation("301123", "BOX-A", "BOX-B", 2) { result = it }

        assertEquals(true, result)
        fake.observeAllStock().test {
            val stav = awaitItem()
            val oldBox = stav.find { it.boxCode == "BOX-A" }
            val newBox = stav.find { it.boxCode == "BOX-B" }
            assertEquals(3, oldBox?.quantity)
            assertEquals(2, newBox?.quantity)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
