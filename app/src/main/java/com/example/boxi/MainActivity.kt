package com.example.boxi

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.example.boxi.ui.BoxiApp
import com.example.boxi.ui.theme.BoxiTheme

// dedi z ComponentActivity, vdaka comu ma zivotny cyklus, kontext, schopnost zobrazit ui atd.
class MainActivity : ComponentActivity() {

    // launcher pre ziadanie o povolenie kamery
    private val cameraPermissionLauncher = registerForActivityResult( // je moderne android api, ktore vie obsluhovat veci ako vyziadanie povolenia, otvorenie galerie alebo fotenie.
        ActivityResultContracts.RequestPermission() // hovori "chcem ziadat o jedno povolenie"
    ) { isGranted -> // lambda - co sa stane ked pouzivatel da povolit / zamietnut
        handlePermissionResult(isGranted)
    }

    // ON CREATE - prvy callback zivotneho cyklu
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // najprv si do premennej ulozime, ci povolenie mame
        val hasPermission: Boolean = hasCameraPermission()

        if (hasPermission) {
            // povolenie uz mame - rovno spustime appku
            startApp()
        } else {
            // povolenie nemame - spustime systemovy dialog
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // co spravit s odpovedou pouzivatela na dialog o povoleni. Spusti sa az ked pouzivatel klikne
    private fun handlePermissionResult(isGranted: Boolean) {
        if (isGranted) {
            // povolenie udelene - spustime appku
            startApp()
        } else {
            // povolenie zamietnute - zobrazime spravu a ukoncime appku
            showPermissionDeniedMessage()
            finish()
        }
    }

    // zobrazi kratku spravu pouzivatelovi
    private fun showPermissionDeniedMessage() {
        val message = "Kamera je potrebná pre skenovanie produktov a QR kódov"
        val toast = Toast.makeText(this, message, Toast.LENGTH_LONG)
        toast.show()
    }

    // skontroluje ci appka ma povolenie kamery
    private fun hasCameraPermission(): Boolean {
        val permissionStatus: Int = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA
        )
        return permissionStatus == PackageManager.PERMISSION_GRANTED
    }

    // spusti Compose UI
    private fun startApp() {
        // setContent {} je most medzi klasickou Android Activity a Jetpack Compose
        // — hovori systemu "obsah tejto activity su nasledujuce Composable funkcie".
        setContent {
            BoxiTheme {
                BoxiApp()
            }
        }
    }
}