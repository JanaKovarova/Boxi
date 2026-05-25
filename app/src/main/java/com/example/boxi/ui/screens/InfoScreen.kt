package com.example.boxi.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

//obrazovka info - informacie o appke + navod
@Composable
fun InfoScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(text = "Boxi", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text(text = "Verzia 1.0")

        Text(text = "O appke", fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
        Text(
            text = "Boxi je appka na evidenciu skladu. Umožnuje rýchly príjem, výdaj a opravu " +
                    "umiestnenia tovaru pomocou skenovania kódov cez kameru telefónu. " +
                    "Všetky zmeny sa okamžite synchronizujú medzi všetkými zariadeniami."
        )

        Text(text = "Ako sa používa", fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
        Text(
            text = "Skener - naskenujte čiarový kód produktu a vyberte akciu.\n\n" +
                    "Príjem - naskenujte QR kód krabice, pridá sa 1 kus.\n\n" +
                    "Výdaj - naskenujte krabicu, z ktorej chcete vydať tovar.\n\n" +
                    "Hľadanie - zobrazí kde a koľko kusov produktu je na sklade."
        )
    }
}