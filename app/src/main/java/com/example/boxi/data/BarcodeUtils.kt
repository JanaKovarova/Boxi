package com.example.boxi.data

object BarcodeUtils {
    fun extractInternalCode(eanCode: String): String {
        return if (eanCode.length >= 12) {
            eanCode.substring(6, 12)
        } else {
            //vratime cely kod ked je kratsi ako 12
            eanCode
        }
    }

}