package com.example.boxi.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.boxi.ui.screens.DispatchScreen
import com.example.boxi.ui.screens.ReceiveScreen
import com.example.boxi.ui.screens.ScannerScreen
import com.example.boxi.ui.screens.SearchScreen
import com.example.boxi.ui.screens.InfoScreen

// Polozka spodnej navigacnej listy
// data class automaticky vytvori equals(), hashCode(), toString() a copy()
// private = pouziva sa len v tomto subore
private data class BottomNavItem(
    val route: String,      // retazec ktory identifikuje obrazovku, napr. "scanner"
    val label: String,      // text zobrazeny pod ikonou v liste
    val icon: ImageVector   // ikona z Material Icons kniznicy
)

// ZOZNAM POLOZIEK spodnej listy - tri hlavne obrazovky appky
// listOf() vytvori nemenitelny zoznam (read-only)
private val bottomNavItems = listOf(
    BottomNavItem("scanner", "Skener", Icons.Default.AddCircle),
    BottomNavItem("search", "Hladanie", Icons.Default.Search),
    BottomNavItem("info", "Info", Icons.Default.Info)
)

@Composable
fun BoxiApp() {

    // NAVCONTROLLER - mozog navigacie, pamata si kde pouzivatel je a kam moze ist
    // rememberNavController() zabezpeci ze controller prezije rekompozicie
    val navController = rememberNavController()

    // VIEWMODEL - vytvorime ho raz tu na vrchole a posielame do vsetkych obrazoviek
    // vdaka tomu vsetky obrazovky zdielaju ten istz stav a data
    // viewModel() automaticky zvladne zivotny cyklus
    val viewModel: BoxiViewModel = viewModel()

    // SLEDOVANIE AKTUALNEJ OBRAZOVKY
    // currentBackStackEntryAsState() vrati State objekt - Compose ho sleduje
    // a automaticky rekompozuje UI pri kazdom prechode na inu obrazovku
    val backStackEntry by navController.currentBackStackEntryAsState()

    // z backStackEntry vytiahneme len samotny retazec routy, napr. "scanner"
    val currentRoute = backStackEntry?.destination?.route

    // ZOBRAZENIE SPODNEJ LISTY len na hlavnych obrazovkach
    // bottomNavItems.map { it.route } vytvori zoznam ["scanner", "search", "info"]
    // operator "in" skontroluje, ci je currentRoute v tomto zozname
    val showBottomBar = currentRoute in bottomNavItems.map { it.route }

    // SCAFFOLD - zakladna kostra obrazovky
    // poskytuje "sloty" pre bottomBar, topBar
    // automaticky resi spravne odsadenie obsahu (innerPadding)
    Scaffold(
        bottomBar = {
            // spodnu listu zobrazujeme len ked sme na hlavnej obrazovke
            if (showBottomBar) {
                // NavigationBar = spodna navigacna lista
                NavigationBar {
                    // foreach cyklus - prejdeme kazdu polozku a vyrobime jej tlacidlo
                    bottomNavItems.forEach { item ->
                        NavigationBarItem(
                            // selected = ci je tato polozka aktualne aktivna
                            selected = currentRoute == item.route,

                            onClick = {
                                navController.navigate(item.route) {
                                    // popUpTo zabezpeci, ze pri prepinani tabuliek sa backstack nevrstvi donekonecna
                                    // vraciame sa vzdy na startovu obrazovku grafu
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true  // ulozime stav tab pred odchodom
                                    }
                                    // launchSingleTop = nevytvarat duplicitnu kopiu
                                    // ak uz sme na danej obrazovke
                                    launchSingleTop = true
                                    // restoreState = obnovi ulozeny stav ked sa vraciame
                                    restoreState = true
                                }
                            },

                            // ikona polozky
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            // text pod ikonou
                            label = { Text(item.label) }
                        )
                    }
                }
            }
        }

        // innerPadding dostaneme od Scaffoldu - obsahuje vysku bottom baru
        // musime ho aplikovat na NavHost, inak by obsah schoval pod listu
    ) { innerPadding ->

        // NAVHOST - kontajner pre vsetky obrazovky, riadi ktora je aktualne viditelna
        // startDestination = prva obrazovka po spusteni appky
        NavHost(
            navController = navController,
            startDestination = "scanner",
            modifier = Modifier.padding(innerPadding)
        ) {
            // JEDNODUCHE ROUTY - obrazovky bez parametrov

            // hlavna skenovacia obrazovka
            // dostava navController, pretoze sama moze navigovat dalej (napr. po skenovani)
            composable("scanner") {
                ScannerScreen(navController = navController)
            }

            // vyhladavacia obrazovka
            composable("search") {
                SearchScreen(viewModel = viewModel)
            }

            // informacna obrazovka
            composable("info") {
                InfoScreen()
            }

            // ROUTY S PARAMETRAMI - {productCode} je placeholder pre skutocnu hodnotu
            // navigujeme na ne napr. takto: navController.navigate("receive/ABC123")

            // obrazovka prijmu produktu
            composable("receive/{productCode}") { entry ->
                // z entry.arguments vytiahneme hodnotu parametra
                // ?: "" = ak by bol null, pouzijeme prazdny retazec ako zalohu
                val productCode = entry.arguments?.getString("productCode") ?: ""
                ReceiveScreen(
                    productCode = productCode,
                    viewModel = viewModel,
                    navController = navController
                )
            }

            // obrazovka vydaja produktu
            composable("dispatch/{productCode}") { entry ->
                val productCode = entry.arguments?.getString("productCode") ?: ""
                DispatchScreen(
                    productCode = productCode,
                    viewModel = viewModel,
                    navController = navController
                )
            }
        }
    }
}