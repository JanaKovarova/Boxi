package com.example.boxi.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.boxi.ui.BoxiViewModel
import com.example.boxi.ui.components.BarcodeCameraView
import com.example.boxi.ui.components.BoxQrScannerView
import com.example.boxi.ui.components.BoxiHeader
import com.google.mlkit.vision.barcode.common.Barcode
import kotlinx.coroutines.delay

// DISPATCHSCREEN - obrazovka vydaja tovaru zo skladu
// riadi vydaj v dvoch fazach: 1. zobraz krabice + skenuj, 2. zobraz vysledok
// parametre:
//   productCode = 6-miestny interni kod produktu (prisiel z ScannerScreen)
//   viewModel = zdielany stav appky - obsahuje funkciu dispatch()
//   navController = pre automaticky navrat spat po potvrdeni
@Composable
fun DispatchScreen(
    productCode: String,
    viewModel: BoxiViewModel,
    navController: NavController
) {
    // nacitame cely sklad - sledujeme zmeny v realnom case
    val inventory by viewModel.allStock.collectAsStateWithLifecycle()

    // vyfiltrujeme len krabice kde sa tento konkretny produkt nachadza
    val boxes = inventory.filter { it.productCode == productCode }

    // celkovy pocet kusov na sklade (sucet zo vsetkych krabic)
    val totalQuantity = boxes.sumOf { it.quantity }

    // STAVOVA PREMENNA - vysledok operacie vydaja
    // null = vydaj este neprebehol, cakame na skenovanie krabice
    // true = vydaj uspesny
    // false = vydaj neuspesny (produkt v tej krabici neexistuje)
    var result by remember { mutableStateOf<Boolean?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {

        // hlavickovy panel so sipkou spat a nazvom obrazovky
        BoxiHeader(title = "Vydaj tovaru") { navController.popBackStack() }

        // STAVOVY AUTOMAT - when blok rozhodne co zobrazit
        // kontroluje sa zhora nadol, prva splnena podmienka vyhrava
        when {

            // ==================== STAV 1: VYSLEDOK ====================
            // result nie je null = vydaj prebehol (uspesne alebo neuspesne)
            result != null -> {
                ResultScreen(
                    success = result!!,  // !! = vieme ze nie je null (sme v tejto vetve)
                    productCode = productCode
                )
                // automaticky navrat po 2.3 sekundach - pouzivatel stihne precitat vysledok
                LaunchedEffect(Unit) {
                    delay(2300)
                    navController.popBackStack()
                }
            }

            // ==================== STAV 2: PRODUKT NEEXISTUJE ====================
            // boxes je prazdny = produkt sa nenachadza v ziadnej krabici na sklade
            boxes.isEmpty() -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Produkt $productCode nie je na sklade.",
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // ==================== STAV 3: SKENOVANIE ====================
            // produkt existuje - zobrazime zoznam krabic a kameru
            else -> {
                Column(modifier = Modifier.fillMaxSize()) {

                    // ZOZNAM KRABIC - informacna cast navrchu
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Produkt $productCode - celkovo $totalQuantity ks",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Naskenujte krabicu, z ktorej chcete vybrat tovar:",
                            modifier = Modifier.padding(top = 8.dp)
                        )

                        // pre kazdu krabicu zobrazime riadok s kodom a poctom kusov
                        // forEach prechádza zoznam a pre kazdy zaznam vytvori Card
                        boxes.forEach { entry ->
                            Card(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(entry.boxCode)           // napr. "Krabica-A1"
                                    Text("${entry.quantity} ks")  // napr. "2 ks"
                                }
                            }
                        }
                    }

                    // KAMERA - zaberie zostatok priestoru pod zoznamom
                    // weight(1f) = vezmi vsetok zostatok vertikalneho priestoru
                    // po naskenovani zavola viewModel.dispatch() a nastavi result
                    BoxQrScannerView(
                        modifier = Modifier.fillMaxSize().weight(1f),
                        onBoxScanned = { boxCode ->
                            // dispatch znizi quantity v naskenovanej krabici o 1
                            // ak quantity dosiahne 0, zaznam sa vymaze
                            // success callback nastavi result -> when sa prehodnosti -> STAV 1
                            viewModel.dispatch(productCode, boxCode) { success ->
                                result = success
                            }
                        }
                    )
                }
            }
        }
    }
}

// RESULTSCREEN - zobrazi potvrdenie alebo chybu po vydaji
// je oznacena ako private = pouziva sa len vnutri tohto suboru
// parametre:
//   success = true zobrazi zelenu fajku, false zobrazi cervenu chybu
//   productCode = kod produktu pre spravu pouzivateli
@Composable
private fun ResultScreen(success: Boolean, productCode: String) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (success) {

            // USPECH - zelena fajka a potvrdzujuci text
            // 0xFF2E7D32 = tmava zelena (0xFF = plna nepriehladnost, 2E7D32 = RGB)
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = "Hotovo",
                tint = Color(0xFF2E7D32),
                modifier = Modifier.size(96.dp)
            )
            Text(
                text = "Tovar vydaný",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF2E7D32)
            )
            Text(
                text = "Z produktu $productCode bol odpísaný 1 kus.",
                textAlign = TextAlign.Center
            )

        } else {

            // NEUSPECH - cerveny text a popis chyby
            // 0xFFC62828 = tmava cervena farba
            // k tomu dochadza ked pouzivatel naskenuje krabicu kde produkt nie je
            Text(
                text = "Výdaj sa nepodaril",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFC62828)
            )
            Text(
                text = "Produkt $productCode sa v naskenovanej krabici nenachádza.",
                textAlign = TextAlign.Center
            )
        }
    }
}