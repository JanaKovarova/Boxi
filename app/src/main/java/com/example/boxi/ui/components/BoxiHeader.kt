package com.example.boxi.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// BOXIHEADER - znovupouzitelny hlavickovy panel
// pouziva sa na obrazovkach Prijem a Vydaj
// dostava dva parametre:
// title = text nazvu obrazovky ktory sa zobrazi v hlavicke
// onBack = funkcia ktora sa zavola po kliknuti na sipku spat, co presne sa stane po kliknuti nevie - to rozhoduje kazda obrazovka sama
@Composable
fun BoxiHeader(title: String, onBack: () -> Unit) {

    // Surface = oranzovy pаs cez celu sirku obrazovky
    // color = primary = hlavna farba znacky (oranzova) definovana v BoxiTheme
    Surface(
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth()  // roztiahne sa na celu sirku
    ) {
        // Row = prvky poukladane horizontalne vedla seba (sipka | nazov)
        // verticalAlignment = oba prvky zarovnane na stred vysky
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
        ) {

            // TLACIDLO SPAT - sipka vlavo
            // po kliknuti zavola onBack lambdu ktoru dostalo zvonka
            // napr. { navController.popBackStack() } = vrat sa na predoslu obrazovku
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Spät",  // popis
                    tint = MaterialTheme.colorScheme.onPrimary  // biela farba ikony na oranzovom pozadi
                )
            }

            // NAZOV OBRAZOVKY - text vedla sipky
            // title parameter urcuje co sa zobrazi, napr. "Prijem tovaru"
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onPrimary,  // biela farba textu na oranzovom pozadi
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 8.dp)  // medzera medzi sipkou a textom
            )
        }
    }
}