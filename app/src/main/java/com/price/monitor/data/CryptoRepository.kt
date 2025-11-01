package com.price.monitor.data


import com.price.monitor.model.CryptoPrice
import org.json.JSONObject
import java.net.URL

object CryptoRepository {
    fun fetchPrices(vsCurrency: String = "usd", cryptos: List<String>): List<CryptoPrice> {
        val joined = cryptos.joinToString(",")
        val url = "https://api.coingecko.com/api/v3/simple/price?ids=$joined&vs_currencies=$vsCurrency"

        val response = URL(url).readText()
        val json = JSONObject(response)
        val list = mutableListOf<CryptoPrice>()

        for (id in cryptos) {
            val price = json.getJSONObject(id).getDouble(vsCurrency)
            list.add(CryptoPrice(id.replaceFirstChar { it.uppercase() }, id, price))
        }
        return list
    }
}