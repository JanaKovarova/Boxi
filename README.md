# Boxi

Android aplikácia na evidenciu skladu s real-time synchronizáciou medzi
zariadeniami. Umožňuje rýchly príjem, výdaj a presun tovaru pomocou
skenovania čiarových a QR kódov priamo z kamery telefónu.

Ide o projekt určený pre firmu kde momentálne pracujem, na uľahčenie nudného
a zdĺhavého chystania vratky tovaru.

Projekt vznikol ako semestrálna práca v rámci predmetu **VAMZ**
(Vývoj aplikácií pre mobilné zariadenia) na Fakulte riadenia a informatiky
Žilinskej univerzity v Žiline.


## O projekte

Boxi rieši problém ručného vedenia skladovej evidencie konkrétneho obchodu
kde momentálne pracujem. Pomocou jedného telefónu s kamerou vie pracovník
zaevidovať príjem,výdaj alebo presun tovaru za
niekoľko sekúnd. Všetky zmeny sa okamžite synchronizujú medzi všetkými
zariadeniami pripojenými k tomu istému skladu.


## Funkcie

- Skenovanie čiarových kódov EAN-13 priamo z kamery telefónu
- Skenovanie QR kódov pre identifikáciu krabíc a regálov
- Príjem tovaru – pridanie kusov do konkrétnej krabice
- Výdaj tovaru – odpísanie kusov z konkrétnej krabice
- Presun tovaru medzi krabicami (atomická Firestore transakcia)
- Vyhľadávanie produktov s automatickými návrhmi pri písaní
- Real-time synchronizácia stavu skladu medzi všetkými zariadeniami


## Použité technológie

| Oblasť                | Technológia                              |
|-----------------------|------------------------------------------|
| Jazyk                 | Kotlin 2.2                               |
| UI framework          | Jetpack Compose, Material 3              |
| Architektúra          | MVVM s `ViewModel` a `StateFlow`         |
| Navigácia             | Navigation Compose                       |
| Kamera a skenovanie   | CameraX + ML Kit Barcode Scanning        |
| Databáza              | Firebase Firestore (real-time, NoSQL)    |
| Asynchrónne operácie  | Kotlin Coroutines, Flow                  |
| Testovanie            | JUnit 4, kotlinx-coroutines-test, Turbine, Compose Testing |


## Architektúra

Aplikácia používa trojvrstvovú **MVVM** štruktúru:

```
UI (Compose)  →  ViewModel (StateFlow)  →  Repository (Firestore)
```

- **UI vrstva** (`ui/screens/`, `ui/components/`) – Jetpack Compose obrazovky
  bez biznis logiky, ktoré reagujú výhradne na stav.
- **ViewModel** (`ui/BoxiViewModel.kt`) – jeden zdielaný `ViewModel` drží stav
  pre všetky obrazovky a vystavuje ho cez `StateFlow`. Vďaka tomu majú všetky
  obrazovky konzistentný pohľad na sklad.
- **Dátová vrstva** (`data/`) – `StockRepository` zaobaľuje komunikáciu
  s Firestore. S ViewModel-om komunikuje cez interface `StockSource`, čo
  umožňuje testovanie s in-memory implementáciou bez skutočnej databázy.


## Testovanie

Projekt obsahuje:

- **15 JVM unit testov** pre `BarcodeUtils` a `BoxiViewModel`
  (JUnit 4 + kotlinx-coroutines-test + Turbine)
- **3 Compose UI testy** pre statické obrazovky

```bash
./gradlew test                    # JVM unit testy
./gradlew connectedAndroidTest    # UI testy (potrebuje emulátor)
```


## Spustenie projektu

1. Naklonuj repozitár:

   ```bash
   git clone https://github.com/JanaKovarova/Boxi.git
   cd Boxi
   ```

2. Pridaj vlastný Firebase config:

   - Vytvor projekt v [Firebase Console](https://console.firebase.google.com/)
   - Pridaj Android aplikáciu s package menom `com.example.boxi`
   - Stiahni `google-services.json` a vlož ho do `app/` priečinka
   - V sekcii **Firestore Database** vytvor databázu

3. Otvor projekt v Android Studio (Hedgehog alebo novšie) a synchronizuj Gradle.

4. Spusti aplikáciu na zariadení alebo emulátore s Androidom 7.0+ (API 24).


## Štruktúra projektu

```
app/src/main/java/com/example/boxi/
├── MainActivity.kt              Vstupný bod, povolenie kamery
├── data/
│   ├── BarcodeUtils.kt          EAN-13 → 6-miestny interný kód
│   ├── StockEntry.kt            Dátový model jedného záznamu
│   ├── StockSource.kt           Interface pre repository
│   └── StockRepository.kt       Firestore implementácia
└── ui/
    ├── BoxiNavigation.kt        Navigačný graf aplikácie
    ├── BoxiViewModel.kt         Zdielaný stav cez StateFlow
    ├── components/              Znovupoužiteľné komponenty
    │   ├── BarcodeCamera.kt     Kamera + ML Kit skenovanie
    │   └── BoxiHeader.kt        Hlavička detailových obrazoviek
    ├── screens/                 Jednotlivé obrazovky
    │   ├── ScennerScreen.kt
    │   ├── ReceiveScreen.kt
    │   ├── DispatchScreen.kt
    │   ├── FixScreen.kt
    │   ├── SearchScreen.kt
    │   └── InfoScreen.kt
    └── theme/                   Farby, typografia, Material 3 téma
```


## Autorka

**Jana Kovárová**
Fakulta riadenia a informatiky, Žilinská univerzita v Žiline
