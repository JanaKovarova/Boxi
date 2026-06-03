package com.example.boxi.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * In-memory implementacia [StockSource] pre testy.
 *
 * Drzi cely "sklad" v jednom MutableStateFlow, takze v teste vieme:
 *  - na zaciatku nastavit pociatocny stav (`emit(...)`),
 *  - zavolat metodu na ViewModeli a overit ci sa state spravne aktualizoval.
 *
 * Spravame sa rovnako ako StockRepository (rovnake ID = productCode + boxCode,
 * pri pripocte sa vytvori novy zaznam ak este nie je, atd.), ale bez akejkolvek
 * siete - testy bezia stabilne a rychlo.
 *
 * @author Jana Kovárová
 */
class FakeStockSource(
    initial: List<StockEntry> = emptyList()
) : StockSource {

    private val state = MutableStateFlow(initial)

    /** Pre testy - moznost rucne nastavit obsah skladu. */
    fun emit(entries: List<StockEntry>) {
        state.value = entries
    }

    override fun observeAllStock(): Flow<List<StockEntry>> = state.asStateFlow()

    override suspend fun receiveItem(productCode: String, boxCode: String) {
        val current = state.value
        val existing = current.find { it.productCode == productCode && it.boxCode == boxCode }
        val updated = if (existing == null) {
            current + StockEntry(productCode, boxCode, 1, System.currentTimeMillis())
        } else {
            current.map {
                if (it.productCode == productCode && it.boxCode == boxCode) it.copy(quantity = it.quantity + 1)
                else it
            }
        }
        state.value = updated
    }

    override suspend fun dispatchItem(productCode: String, boxCode: String): Boolean {
        val current = state.value
        val existing = current.find { it.productCode == productCode && it.boxCode == boxCode }
            ?: return false

        state.value = if (existing.quantity <= 1) {
            current.filterNot { it.productCode == productCode && it.boxCode == boxCode }
        } else {
            current.map {
                if (it.productCode == productCode && it.boxCode == boxCode) it.copy(quantity = it.quantity - 1)
                else it
            }
        }
        return true
    }

    override suspend fun fixLocation(
        productCode: String,
        oldBox: String,
        newBox: String,
        quantity: Int
    ): Boolean {
        if (oldBox == newBox) return false
        val current = state.value
        val source = current.find { it.productCode == productCode && it.boxCode == oldBox } ?: return false
        if (quantity > source.quantity) return false

        // Najprv odpocitame zo starej krabice
        var updated = current.map {
            if (it.productCode == productCode && it.boxCode == oldBox) it.copy(quantity = it.quantity - quantity)
            else it
        }.filterNot { it.quantity <= 0 }

        // Potom pripocitame do novej (alebo ju vytvorime)
        val target = updated.find { it.productCode == productCode && it.boxCode == newBox }
        updated = if (target == null) {
            updated + StockEntry(productCode, newBox, quantity, System.currentTimeMillis())
        } else {
            updated.map {
                if (it.productCode == productCode && it.boxCode == newBox) it.copy(quantity = it.quantity + quantity)
                else it
            }
        }
        state.value = updated
        return true
    }
}
