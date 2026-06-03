package com.example.boxi.data

import kotlinx.coroutines.flow.Flow

/**
 * Abstrakcia nad zdrojom skladových dát.
 *
 * Existuje len kvôli testovaniu - ViewModel pôvodne komunikoval priamo so
 * [StockRepository] (a teda s Firestore), čo by v testoch znamenalo potrebu
 * skutočného Firebase. Vďaka tomuto interface vieme v testoch podstrčiť
 * jednoduchý fake, ktorý drží dáta len v pamäti.
 *
 * Produkčná implementácia je [StockRepository] (Firestore), testovacia
 * implementácia žije v `src/test/.../FakeStockSource.kt`.
 *
 * @author Jana Kovárová
 */
interface StockSource {
    fun observeAllStock(): Flow<List<StockEntry>>
    suspend fun receiveItem(productCode: String, boxCode: String)
    suspend fun dispatchItem(productCode: String, boxCode: String): Boolean
    suspend fun fixLocation(
        productCode: String,
        oldBox: String,
        newBox: String,
        quantity: Int
    ): Boolean
}
