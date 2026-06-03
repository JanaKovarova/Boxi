package com.example.boxi.data

import android.util.Log
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.toObject
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlin.collections.emptyList

/**
 * Repozitár pre prácu so skladovými záznamami vo Firebase Firestore.
 *
 * Tu sa odohráva celá komunikácia s databázou - prijem, výdaj, presun tovaru
 * a real-time sledovanie zmien. UI vrstva (ViewModel a obrazovky) o Firestore
 * vôbec nevie, vidí len suspend funkcie a Flow.
 *
 * Štruktúra v databáze:
 * - kolekcia "stock"
 * - ID dokumentu: "{productCode}_{boxCode}", napr. "301123_KRABICA-A1"
 * - polia dokumentu: productCode, boxCode, quantity, lastUpdated
 *
 * Vďaka kompozitnému ID je každá kombinácia produkt + krabica unikátna,
 * čo zjednodušuje aktualizácie - nemusíme nič vyhľadávať, vieme priamo
 * pristúpiť k správnemu dokumentu.
 *
 * @author Jana Kovárová
 */
class StockRepository : StockSource {
    private val db = FirebaseFirestore.getInstance()
    private val stockCollection = db.collection("stock")

    /**
     * Skombinuje kód produktu a kód krabice do jedného reťazca, ktorý slúži
     * ako ID dokumentu vo Firestore.
     */
    private fun makeId(productCode: String, boxCode: String): String {
        return "${productCode}_${boxCode}"
    }

    /**
     * Real-time sledovanie celého obsahu skladu.
     *
     * Vracia [Flow], ktorý vždy vyšle aktuálny zoznam všetkých záznamov.
     * Pri každej zmene v databáze (z akéhokoľvek zariadenia) sa flow
     * automaticky aktualizuje - vďaka tomu vidia všetky telefóny ten istý sklad.
     *
     * Pri chybe (napr. výpadok siete) sa pošle prázdny zoznam a pokračuje sa ďalej.
     * Listener sa odregistruje automaticky cez [awaitClose] keď flow už nikto
     * nesleduje (napr. keď používateľ zatvorí appku).
     */
    override fun observeAllStock(): Flow<List<StockEntry>> = callbackFlow {
        val listener = stockCollection.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.e("Boxi", "Chyba pri počúvaní databázy", error)
                trySend(emptyList())
                return@addSnapshotListener
            }
            val zoznam = snapshot?.documents
                ?.mapNotNull { it.toObject<StockEntry>() }
                ?: emptyList()
            trySend(zoznam)
        }
        //ked sa appka zatvori prestane pocuvat
        awaitClose { listener.remove() }
    }

    /**
     * Príjem tovaru - pripočíta 1 kus do danej krabice.
     *
     * Použivame [FieldValue.increment] namiesto klasického čítaj-zvyš-zapíš,
     * lebo to je atomická operácia priamo na strane Firestore. Inak by sa pri
     * dvoch súčasných príjmoch z dvoch telefónov mohlo stať, že by sa jeden
     * stratil.
     *
     * [SetOptions.merge] zabezpečí, že ak dokument ešte neexistuje, vytvorí sa,
     * a ak existuje, ostatné polia (productCode, boxCode) sa neprepíšu.
     *
     * @param productCode 6-miestny kód produktu
     * @param boxCode kód krabice z QR
     */
    override suspend fun receiveItem(productCode: String, boxCode: String) {
        val data = mapOf(
            "productCode" to productCode,
            "boxCode" to boxCode,
            "quantity" to FieldValue.increment(1),   //automaticky pripocita 1
            "lastUpdated" to System.currentTimeMillis()
        )
        //hovori databaze ze chod do kolekcie stock a najdi dokument s tymto ID
        stockCollection.document(makeId(productCode, boxCode))
            .set(data, SetOptions.merge())
            .await()
    }

    /**
     * Výdaj tovaru - odoberie 1 kus z danej krabice.
     *
     * Ak je v krabici už len 1 ks, celý záznam sa vymaže - nechceme v databáze
     * držať záznamy s nulovým stavom. Inak sa quantity len zníži o 1.
     *
     * @param productCode 6-miestny kód produktu
     * @param boxCode kód krabice z QR
     * @return true ak výdaj prebehol, false ak produkt v danej krabici neexistuje
     */
    override suspend fun dispatchItem(productCode: String, boxCode: String): Boolean {
        //najdeme konkretny zaznam podla produktu a krabice
        val reference = stockCollection.document(makeId(productCode, boxCode))
        val record = reference.get().await().toObject<StockEntry>()
            ?: return false  //ak produkt neexistuje v tejto krabici

        return if (record.quantity <= 1) {
            //posledny kus = vymazeme cely zaznam
            reference.delete().await()
            true
        } else {
            //odpocitame 1
            reference.update(
                mapOf(
                    "quantity" to FieldValue.increment(-1),
                    "lastUpdated" to System.currentTimeMillis()
                )
            ).await()
            true
        }
    }

    /**
     * Presun časti zásoby zo starej krabice do novej.
     *
     * Celá operácia beží vo Firestore transakcii - buď sa podarí kompletne,
     * alebo sa neudeje vôbec. Bez transakcie by sa v prípade pádu siete medzi
     * dvomi zápismi mohlo stať, že kusy by zmizli zo starej krabice a do novej
     * by sa nepripočítali (alebo naopak).
     *
     * Logika:
     * 1. Skontrolujeme či stará krabica existuje a má dosť kusov.
     * 2. Do novej krabice pripočítame požadované množstvo (alebo vytvoríme nový záznam).
     * 3. Ak v starej krabici niečo ostane, znížime quantity. Ak nie, dokument vymažeme.
     *
     * @param productCode kód produktu, ktorý sa presúva
     * @param oldBox kód krabice odkiaľ sa berie
     * @param newBox kód krabice kam sa presúva (musí byť iný ako oldBox)
     * @param quantity koľko kusov presunúť
     * @return true ak presun prebehol úspešne, false ak nastala akákoľvek chyba
     */
    override suspend fun fixLocation(
        productCode: String,
        oldBox: String,
        newBox: String,
        quantity: Int
    ): Boolean {
        if (oldBox == newBox) return false

        val oldRef = stockCollection.document(makeId(productCode, oldBox))
        val newRef = stockCollection.document(makeId(productCode, newBox))

        return try {
            db.runTransaction { transaction ->
                val oldSnapshot = transaction.get(oldRef)
                val newSnapshot = transaction.get(newRef)

                if (!oldSnapshot.exists()) throw Exception("Stará krabica neexistuje")

                val oldQty = oldSnapshot.getLong("quantity")?.toInt() ?: 0
                if (quantity > oldQty) throw Exception("Nedostatok kusov v krabici")

                val existingQty = newSnapshot.getLong("quantity")?.toInt() ?: 0
                val remainingQty = oldQty - quantity

                transaction.set(
                    newRef,
                    mapOf(
                        "productCode" to productCode,
                        "boxCode" to newBox,
                        "quantity" to (existingQty + quantity),
                        "lastUpdated" to System.currentTimeMillis()
                    )
                )

                if (remainingQty > 0) {
                    transaction.update(
                        oldRef,
                        mapOf(
                            "quantity" to remainingQty,
                            "lastUpdated" to System.currentTimeMillis()
                        )
                    )
                } else {
                    transaction.delete(oldRef)
                }
            }.await()
            true
        } catch (e: Exception) {
            Log.e("Boxi", "fixLocation zlyhalo: ${e.message}", e)
            false
        }
    }

}
