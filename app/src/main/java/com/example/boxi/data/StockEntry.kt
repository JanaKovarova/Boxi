package com.example.boxi.data

//Skladovy zaznam

data class StockEntry(
    val productCode: String = "",   // 6-miestny interny kod produktu
    val boxCode: String = "",       // kod krabice z QR
    val quantity: Int = 0,          // kvantita produktu
    val lastUpdated: Long = 0L      // posledna zmena zaznamu (ms)
)
