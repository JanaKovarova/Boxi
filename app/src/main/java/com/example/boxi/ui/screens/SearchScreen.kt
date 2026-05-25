package com.example.boxi.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.boxi.ui.BoxiViewModel

// SEARCHSCREEN - obrazovka vyhladavania produktov
// pouzivatel zada 6-miestny interny kod a aplikacia zobrazi
// kde sa produkt nachadza a kolko kusov je na sklade
// nema navController - z tejto obrazovky sa nikam nenaviguje
@Composable
fun SearchScreen(viewModel: BoxiViewModel) {

    // STAV Z VIEWMODELU
    // collectAsStateWithLifecycle = Compose sleduje tieto hodnoty
    // a automaticky prekresluje UI pri kazdej zmene

    // searchCode = text ktory pouzivatel prave pise do policka
    val searchCode by viewModel.input.collectAsStateWithLifecycle()

    // results = zaznamy ktore presne zodpovedaju zadanemu kodu
    val results by viewModel.searchResults.collectAsStateWithLifecycle()

    // allStock = cely sklad - potrebujeme ho pre navrhy
    val allStock by viewModel.allStock.collectAsStateWithLifecycle()

    // totalQuantity = sucet kusov zo vsetkych krabic kde sa produkt nachadza
    // napr. 2 ks v Krabica-A1 + 1 ks v Krabica-B1 = 3 ks celkovo
    // sumOf = kotlin funkcia ktora scita hodnoty podla zadanej vlastnosti
    val totalQuantity = results.sumOf { it.quantity }

    // NAVRHY - zoznam kodov podobnych tomu co pouzivatel pise
    // napr. ked pise "12", zobrazia sa vsetky kody obsahujuce "12": "123456", "512345"...
    val suggestions = allStock
        .map { it.productCode }       // zo vsetkych zaznamov vytiahneme len kody
        .distinct()                   // odstranime duplicity (produkt moze byt vo viac krabiciach)
        .filter { code ->
            code.contains(searchCode) && code != searchCode // obsahuje napisany text...ale nie je presna zhoda (tie zobrazi results)
        }
        .sorted()                     // zoradime abecedne pre prehladnost

    // exactMatch = true ak zadany kod presne zodpoveda nejakemu produktu v sklade
    // pouzivame ho pre rozhodnutie ci zobrazit vysledky alebo navrhy
    val exactMatch = results.isNotEmpty()

    // LazyColumn = scrollovatelny zoznam ktory renderuje len viditelne prvky
    // vhodny ked nevieme kolko riadkov bude (navrhy mozu byt 0 az N)
    // Arrangement.spacedBy = medzera medzi jednotlivymi prvkami
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {

        // item {} = jeden pevny prvok v LazyColumn (nie zo zoznamu)
        item {
            Text(
                text = "Hľadanie tovaru",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        // VYHLADAVACIE POLICKO
        item {
            OutlinedTextField(
                value = searchCode,
                // pri kazdej zmene zavolame ViewModel - ten filtruje len cislice a max 6 znakov
                onValueChange = { viewModel.onInputChange(it) },
                label = { Text("Interný kód produktu") },
                singleLine = true,
                // keyboardType = Number = na mobile sa zobrazi ciselna klavesnica
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // when blok rozhodne co zobrazit
        // kontroluje sa zhora nadol, prva splnena podmienka vyhrva
        when {

            // STAV 1: policko je prazdne - zobraz navod
            searchCode.isBlank() -> {
                item {
                    Text(
                        text = "Zadajte kód produktu pre vyhľadanie.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            // STAV 2: presna zhoda - zobraz vysledky kde sa produkt nachadza
            exactMatch -> {
                item {
                    // celkovy pocet kusov na sklade
                    Text(
                        text = "Celkovo na sklade: $totalQuantity ks",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(text = "Umiestnenie:", fontWeight = FontWeight.Bold)
                }
                // items {} = dynamicky zoznam - jeden Card pre kazdu krabicu
                items(results) { entry ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(entry.boxCode)           // nazov krabice napr. "Krabica-A1"
                            Text("${entry.quantity} ks")  // pocet kusov v tej krabici
                        }
                    }
                }
            }

            // STAV 3: ziadne navrhy ani vysledky - produkt neexistuje
            suggestions.isEmpty() -> {
                item {
                    Text(
                        text = "Produkt $searchCode sa na sklade nenachádza.",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // STAV 4: su navrhy ale nie presna zhoda - zobraz klikatelny zoznam navrhov
            // pouzivatel este pise a moze si vybrat z podobnych kodov
            else -> {
                item {
                    Text(
                        text = "${suggestions.size} produktov zacinaju na \"$searchCode\":",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
                // kazdy navrhnuty kod je klikatelna karta
                items(suggestions) { code ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            // klik na kartu = vyplni policko tym kodom
                            // to zmeni searchCode -> when sa prehodnosti -> STAV 2 sa zobrazi
                            .clickable { viewModel.onInputChange(code) },
                        colors = CardDefaults.cardColors(
                            // surfaceVariant = mierne odlisna farba od pozadia pre vizualne odlisenie
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Text(
                            text = code,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            fontSize = 16.sp
                        )
                    }
                }
            }
        }
    }
}