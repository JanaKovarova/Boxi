package com.example.boxi.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.boxi.data.BarcodeUtils
import com.example.boxi.ui.components.BarcodeCameraView
import com.google.mlkit.vision.barcode.common.Barcode

// hlavna obrazovka appky - zobrazuje kamerovy nahlad a po naskenovani ponuku akcii
// dostava navController aby mohla sama navigovat na dalsie obrazovky
@Composable
fun ScannerScreen(navController: NavController) {

    // STAV - naskenovany kod produktu
    // null = pouzivatel este nic nenaskenoval, kamera bezi
    // "ABC123" = produkt bol naskednovany, zobrazia sa tlacidla
    // "by remember" zabezpeci ze stav prezije rekompozicie UI
    // "mutableStateOf" povie Compose: ked sa tato hodnota zmeni, prekresli UI
    // "<String?>" = moze obsahovat String alebo null (? = nullable typ)
    var scannedCode by remember { mutableStateOf<String?>(null) }

    // Box = kontajner ktory sklada prvky na seba (ako vrstvy)
    // fillMaxSize = zaberie celu obrazovku
    Box(modifier = Modifier.fillMaxSize()) {

        // VRSTVA 1 (pozadie) - zivy nahlad kamery
        // fillMaxSize = kamera zaberie celu obrazovku
        // enabled = kamera je aktivna len ked este nic nebolo naskednovane
        //   ked scannedCode != null, enabled = false -> kamera ignoruje dalsie kody
        // onBarcodeDetected = callback ktory sa zavola ked kamera zachyti kod
        BarcodeCameraView(
            modifier = Modifier.fillMaxSize(),
            enabled = (scannedCode == null),
            onBarcodeDetected = { barcode ->

                // zaujimaju nas len EAN-13 ciarove kody produktov
                // QR kody pouzivame pre krabice, tie tu ignorujeme
                if (barcode.format == Barcode.FORMAT_EAN_13) {

                    // rawValue = surovy string z naskednovaneho kodu, napr. "8594013011234"
                    // ?: "" = ak by rawValue bolo null, pouzij prazdny retazec
                    val ean = barcode.rawValue ?: ""

                    // BarcodeUtils prekonvertuje EAN cislo na nas interny kod produktu
                    // napr. "8594013011234" -> "301123"
                    // tymto priradenim sa zmeni stav -> Compose prekreli UI
                    scannedCode = BarcodeUtils.extractInternalCode(ean)
                }
            }
        )

        // VRSTVA 2 (popredie) - meni sa podla stavu scannedCode
        if (scannedCode == null) {

            // STAV: este nic nenaskednovane
            // zobrazime pokyn pre pouzivatela ako pruh hore
            Text(
                text = "Namierte kameru na ciarovy kod produktu",
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.TopCenter)  // prilepene na vrch obrazovky
                    .fillMaxWidth()              // na celu sirku
                    .background(Color(0x99000000)) // polopriesvitne cierne pozadie
                    .padding(16.dp)              // vnutorne odsadenie textu
            )

        } else {

            // STAV: produkt bol naskednovany
            // zobrazime panel s kodom a tlacidlami dole
            // Column = prvky poukladane vertikalne pod sebou
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter) // prilepene na spodok obrazovky
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp), // 12dp medzera medzi prvkami
                horizontalAlignment = Alignment.CenterHorizontally // prvky vycentrovane
            ) {

                // popis nad kodom
                Text(text = "Naskedovany produkt", fontSize = 14.sp, color = Color.Gray)

                // samotny naskenovany kod - zobrazeny velkym pismom
                // !! = "viem ze scannedCode nie je null" (non-null assertion)
                Text(
                    text = scannedCode!!,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                // TLACIDLO: prijem produktu na sklad
                // navigate zostavuje route string priamo s hodnotou scannedCode
                // napr. "receive/ABC123" -> NavHost otvori ReceiveScreen
                Button(
                    onClick = { navController.navigate("receive/${scannedCode}") },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Prijem") }

                // TLACIDLO: vydaj produktu zo skladu
                Button(
                    onClick = { navController.navigate("dispatch/${scannedCode}") },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Vydaj") }
                // LINK: resetuje stav a zapne kameru znova
                // nie je to Button ale klikatelny Text
                // scannedCode = null -> Compose prekreli UI -> vratime sa do stavu kamery
                Text(
                    text = "Skenovat iny produkt",
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .clickable { scannedCode = null } // reset stavu
                        .padding(8.dp)
                )
            }
        }
    }
}