package com.example.boxi.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.boxi.data.StockEntry
import com.example.boxi.data.StockRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BoxiViewModel : ViewModel(){
    // ViewModel appky Boxi
    // Uchovava stav celej appky (zoznam skladu, text vyhladavania) a obsahuje
    // funkcie, ktore reaguju na akcie pouzivatela (prijem, vydaj, oparava, vyhladanie).
    // Ale pracu s databazou nechava na repositoru
    private val repository = StockRepository()


    // cely sklad = realtime z Firebase

    val allStock: StateFlow<List<StockEntry>> =
        repository.observeAllStock()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
                )

    // vyhladavanie

    private val _input = MutableStateFlow("")
    val input: StateFlow<String> = _input.asStateFlow()

    fun onInputChange(newText: String) {
        //z kodu povolime len cislice. 6-miestny kod
        _input.value = newText.filter { it.isDigit() }.take(6)
    }

    /*
    * Vysledky vyhladavania - zaznamy ktorych kod produktu sa zhoduje so zadanym textom,
    * aktualizuje sa priebezne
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

    //Akcie nad skladom

    // PRIJEM: prida 1 kus produktu do krabice. Po dokonceni zavola onDone.
    fun receive(productCode: String, boxCode: String, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.receiveItem(productCode, boxCode)
            onDone()
        }
    }

    /*
    * VYDAJ: odoberie 1 kus produktu zo skladu.
    * onDone dostane true ak sa podarilo, false ak produkt na sklade nebol.
    */
    fun dispatch(productCode: String, boxCode: String, onDone: (success: Boolean) -> Unit) {
        viewModelScope.launch {
            val success = repository.dispatchItem(productCode, boxCode)
            onDone(success)
        }
    }

}