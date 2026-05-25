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

// STOCKREPOSITORY - jedine miesto ktore komunikuje s Firebase Firestore
// ViewModel nepozna detaily prace s databazou, len vola funkcie repository
// Implementacia podla oficialnej dokumentacie Firebase Firestore pre Android:
//   Setup: https://firebase.google.com/docs/android/setup
//   Firestore CRUD + transakcie: https://firebase.google.com/docs/firestore
class StockRepository {

    // PRIPOJENIE K FIRESTORE
    // getInstance() vrati singleton instanciu Firestore pre tuto appku
    // konfiguracia (projekt, API kluc) je v google-services.json
    private val db = FirebaseFirestore.getInstance()

    // REFERENCIA NA KOLEKCIU "stock"
    // kolekcia = v Firestore ekvivalent tabulky v SQL databaze
    // vsetky skladove zaznamy su ulozene v tejto jednej kolekcii
    private val stockCollection = db.collection("stock")

    // POMOCNA FUNKCIA - vyrobi unikatne ID dokumentu
    // format: "productCode_boxCode" napr. "724538_KRABICA-A1"
    // Firestore nedovoli dva dokumenty s rovnakym ID
    // co automaticky zabrani duplicitnym zaznamom
    private fun makeId(productCode: String, boxCode: String): String {
        return "${productCode}_${boxCode}"
    }

    // REAL-TIME SYNCHRONIZACIA - sleduje celu kolekciu stock
    // vracia Flow = kotlin stream dat ktory vytvara novy zoznam pri kazdej zmene
    // ked ktokolvek zmeni sklad, vsetky telefony dostanu aktualizaciu okamzite
    fun observeAllStock(): Flow<List<StockEntry>> = callbackFlow {
        // callbackFlow = premostenie medzi starym callback API (Firebase)
        // a modernym Kotlin Flow API
        // Firebase pouziva callbacky (ako listener nizsie), nie coroutiny

        // addSnapshotListener = zaregistrujeme sa na odber zmien z Firestore
        // Firebase zavola tento callback VZDY ked sa nieco zmeni v kolekcii
        val listener = stockCollection.addSnapshotListener { snapshot, error ->

            // ak nastal error (napr. vypadol internet), posleme prazdny zoznam
            // appka zobrazi prazdny sklad miesto zamrznutia
            if (error != null) {
                Log.e("Boxi", "Chyba pri počúvaní databázy", error)
                trySend(emptyList())
                return@addSnapshotListener  // ukonci tento callback a cakaj na dalsi
            }

            // snapshot = vsetky dokumenty v kolekcii v danom okamihu
            // mapNotNull = pre kazdy dokument skus ho previest na StockEntry objekt. Dokumenty ktore sa nepodarilo previest sa ignoruju (null)
            // ?: emptyList() = ak snapshot neexistuje (napr. appka prave startuje), pouzij prazdny zoznam
            val zoznam = snapshot?.documents
                ?.mapNotNull { it.toObject<StockEntry>() }
                ?: emptyList()

            // trySend = posli novy zoznam vsetkym odberatelom tohto Flow
            // ViewModel ho dostane, StateFlow sa aktualizuje, obrazovky sa prekreslia
            trySend(zoznam)
        }

        // awaitClose = zavola sa ked nikto uz nepocuva tento Flow
        // (napr. pouzivatel zavrie appku alebo odide z obrazovky)
        // listener.remove() = odhlasime sa od Firebase - prestaneme dostavat aktualizacie
        // bez toho by listener bezal na pozadi aj po zatvoreni appky
        awaitClose { listener.remove() }
    }

    // PRIJEM TOVARU - zvysi pocet kusov produktu v krabici o 1
    // ak zaznam neexistuje, automaticky sa vytvori s quantity = 1
    // suspend = funkcia moze byt pozastavena (caka na Firebase) bez blokovania UI vlakna
    suspend fun receiveItem(productCode: String, boxCode: String) {

        // mapOf = vytvorime mapu kluc->hodnota ktoru Firestore ulozi ako dokument
        val data = mapOf(
            "productCode" to productCode,
            "boxCode" to boxCode,
            // FieldValue.increment(1) = Firebase pripocita 1 k aktualnej hodnote na serveri
            "quantity" to FieldValue.increment(1),
            "lastUpdated" to System.currentTimeMillis()  // unix timestamp v milisekundach
        )

        stockCollection
            .document(makeId(productCode, boxCode))  // najdi alebo vytvor dokument s tymto ID
            // SetOptions.merge() = ak dokument existuje, aktualizuj ho
            //                      ak neexistuje, vytvor ho s tymito hodnotami
            // bez merge() by set() vzdy prepisal cely dokument
            .set(data, SetOptions.merge())
            .await()  // await() = cakaj na dokoncenie Firebase operacie (coroutine)
    }

    // VYDAJ TOVARU - znizi pocet kusov produktu v krabici o 1
    // vracia true ak vydaj prebehol, false ak produkt v krabici nebol
    suspend fun dispatchItem(productCode: String, boxCode: String): Boolean {

        // referencia = "adresa" dokumentu v Firestore (este ho necitame, len smerujeme nan)
        val reference = stockCollection.document(makeId(productCode, boxCode))

        // get() = precitame aktualny dokument zo servera
        // toObject<StockEntry>() = prevedieme Firebase dokument na nas data class
        // ?: return false = ak dokument neexistuje (null), ukonci funkciu a vrat false
        val record = reference.get().await().toObject<StockEntry>()
            ?: return false

        return if (record.quantity <= 1) {

            // POSLEDNY KUS: vymazeme cely zaznam z databazy
            // nechceme zaznam s quantity = 0, to by znecistilo databazu
            reference.delete().await()
            true

        } else {

            // VIAC KUSOV: odpocitame 1 pomocou atomickej operacie
            // rovnaky princip ako pri prijme - increment so zapornym cislom
            reference.update(
                mapOf(
                    "quantity" to FieldValue.increment(-1),
                    "lastUpdated" to System.currentTimeMillis()
                )
            ).await()
            true
        }
    }
}