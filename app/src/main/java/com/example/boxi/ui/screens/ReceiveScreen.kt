package com.example.boxi.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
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
import androidx.navigation.NavController
import com.example.boxi.ui.BoxiViewModel
import com.example.boxi.ui.components.BoxQrScannerView
import com.example.boxi.ui.components.BoxiHeader
import kotlinx.coroutines.delay

// RECEIVESCREEN - obrazovka prijmu tovaru do krabice
// riadi prijem v dvoch fazach: 1. skenuj krabicu, 2. zobraz potvrdenie
// parametre:
// productCode = 6-miestny interni kod produktu (prisiel z ScannerScreen)
// viewModel = zdielany stav appky - obsahuje funkciu receive()
// navController = pre automaticky navrat spat po potvrdeni
@Composable
fun ReceiveScreen(
    productCode: String,
    viewModel: BoxiViewModel,
    navController: NavController
) {
    // STAVOVA PREMENNA - kod krabice do ktorej bol tovar ulozeny
    // null = faza 1 (este skenujeme krabicu)
    // "KRABICA-A1" = faza 2 (prijem prebehol, zobrazujeme potvrdenie)
    var savedBox by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {

        // hlavickovy panel so sipkou spat a nazvom obrazovky
        BoxiHeader(title = "Príjem tovaru") { navController.popBackStack() }

        if (savedBox == null) {

            // ==================== FAZA 1: SKENOVANIE KRABICE ====================
            // pouzivatel namieri kameru na QR kod krabice
            // label zobrazuje pre ktory produkt robime prijem
            // weight(1f) = kamera zaberie cely zostatok priestoru pod hlavickou
            BoxQrScannerView(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                label = "Produkt: $productCode\nNaskenujte QR kód krabice",
                onBoxScanned = { boxCode ->
                    // po naskenovani krabice zavolame ViewModel
                    // viewModel.receive() zapise do Firebase: zvys quantity o 1
                    // az po uspesnom zapise do databazy nastavime savedBox
                    // savedBox = boxCode zmeni stav -> Compose prekresli UI -> faza 2
                    viewModel.receive(productCode, boxCode) { savedBox = boxCode }
                }
            )

        } else {

            // ==================== FAZA 2: POTVRDENIE ====================
            // prijem prebehol uspesne - zobrazime zelenu fajku a info spravu
            // savedBox je tu vzdy non-null (sme v else vetve)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // velka zelena fajka - 96dp je vizualne vyrazna velkost
                // 0xFF2E7D32 = hexadecimalny kod tmavej zelenej farby
                // 0xFF = plna nepriehladnost, 2E7D32 = RGB hodnota zelenej
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Hotovo",
                    tint = Color(0xFF2E7D32),
                    modifier = Modifier.size(96.dp)
                )

                // nadpis potvrdenia
                Text(
                    text = "Tovar prijatý",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF2E7D32)
                )

                // detail - ktory produkt do ktorej krabice
                // savedBox!! = vieme ze nie je null (sme v else vetve kde savedBox != null)
                Text(
                    text = "Produkt $productCode bol pridaný do krabice $savedBox.",
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // AUTOMATICKY NAVRAT - spusti sa hned ked sa zobrazi faza 2
            // LaunchedEffect(Unit) = spusti sa raz pri prvom zobrazeni tohto bloku
            // Unit = kluc efektu, Unit znamena "spusti sa len raz a neopakuj"
            LaunchedEffect(Unit) {
                delay(2300) // pockaj 2.3 sekundy aby pouzivatel stihol precitat
                navController.popBackStack() // vrat sa na ScannerScreen pripravenu na dalsi produkt
            }
        }
    }
}