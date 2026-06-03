package com.example.boxi.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.boxi.data.StockEntry
import com.example.boxi.data.StockRepository
import com.example.boxi.data.StockSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel celej appky Boxi.
 *
 * Drží stav, ktorý zdielajú všetky obrazovky (sklad, vyhľadávanie) a vystavuje
 * funkcie pre akcie používateľa (príjem, výdaj, oprava). Samotnú prácu s
 * databázou nechávame na [StockRepository] - ViewModel je len prostredník
 * medzi UI a dátovou vrstvou.
 *
 * Životný cyklus rieši Android - rovnaký inštancia ViewModelu prežije rotáciu
 * obrazovky a vďaka tomu UI vie obnoviť svoj stav bez prerušenia.
 *
 * Prečo jeden ViewModel pre celú appku a nie pre každú obrazovku zvlášť:
 * sklad je jedna spoločná entita, ktorú vidia všetky obrazovky naraz, takže
 * by nemalo zmysel mať viac kópií toho istého StateFlow.
 *
 * @author Jana Kovárová
 */
class BoxiViewModel(
    // Repository sa berie cez konstruktor aby sme v testoch mohli podstrcit fake.
    // Defaultna hodnota = realny StockRepository, takze produkcny kod sa nemusi menit.
    private val repository: StockSource = StockRepository()
) : ViewModel() {

    /**
     * Celý obsah skladu - real-time z Firestore.
     *
     * Pretvárame [Flow] z repozitára na [StateFlow] cez [stateIn], aby:
     * - viac kolektorov (obrazoviek) zdielalo jeden listener na databázu
     * - pri stratení posledného odberateľa sa po 5 sekundách listener
     *   automaticky odhlásil (šetríme batériu a sieť)
     * - každá obrazovka pri otvorení hneď dostala posledný známy stav
     */
    val allStock: StateFlow<List<StockEntry>> =
        repository.observeAllStock()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )

    // === Vyhľadávanie ===

    /** Interný držiteľ textu vo vyhľadávacom poli - meniteľný iba zvnútra ViewModelu. */
    private val _input = MutableStateFlow("")

    /** Verejne dostupný (read-only) text vo vyhľadávacom poli. */
    val input: StateFlow<String> = _input.asStateFlow()

    /**
     * Reakcia na zmenu textu vo vyhľadávacom poli.
     *
     * Z používateľovho vstupu odfiltrujeme všetko okrem číslic a obmedzíme
     * dĺžku na 6 znakov - kódy produktu su číselné a 6-miestne. Toto bráni
     * tomu aby používateľ napísal nejaké haluze čo by aj tak nikdy neviedli
     * k zhode.
     */
    fun onInputChange(newText: String) {
        //z kodu povolime len cislice. 6-miestny kod
        _input.value = newText.filter { it.isDigit() }.take(6)
    }

    /**
     * Výsledky vyhľadávania - aktualizujú sa pri zmene textu aj pri zmene skladu.
     *
     * Použivame [combine] aby sa nový zoznam prepočítal vždy keď sa zmení
     * jedna z dvoch zdrojových premenných (sklad alebo vyhľadávací text).
     * Pri prázdnom texte vraciame prázdny zoznam - inak by sa zobrazil celý sklad,
     * čo nie je užitočné.
     */
    val searchResults: StateFlow<List<StockEntry>> =
        combine(allStock, _input) { warehouse, searchCode ->
            if (searchCode.isBlank()) {
                emptyList()
            } else {
                warehouse.filter { it.productCode == searchCode }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // === Akcie nad skladom ===

    /**
     * Príjem - pridá 1 kus produktu do krabice.
     *
     * Spúšťame v [viewModelScope] aby sa coroutine zrušila keď ViewModel
     * skončí svoj život (napr. užívateľ zavrie appku počas zápisu).
     *
     * @param onDone callback ktorý sa zavolá keď je zápis dokončený - obrazovka
     *               cez neho prepne na potvrdzujúci ekrán
     */
    fun receive(productCode: String, boxCode: String, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.receiveItem(productCode, boxCode)
            onDone()
        }
    }

    /**
     * Výdaj - odoberie 1 kus produktu zo skladu.
     *
     * @param onDone dostane `true` ak sa podaril, `false` ak produkt v tej krabici nebol
     */
    fun dispatch(productCode: String, boxCode: String, onDone: (success: Boolean) -> Unit) {
        viewModelScope.launch {
            val success = repository.dispatchItem(productCode, boxCode)
            onDone(success)
        }
    }

    /**
     * Oprava umiestnenia - presunie kusy produktu zo starej krabice do novej.
     *
     * @param onDone dostane `true` pri úspešnom presune, inak `false`
     *               (napr. ak je v starej krabici málo kusov alebo sú obe rovnaké)
     */
    fun fixLocation(
        productCode: String,
        oldBox: String,
        newBox: String,
        quantity: Int,
        onDone: (success: Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val success = repository.fixLocation(productCode, oldBox, newBox, quantity)
            onDone(success)
        }
    }

}
