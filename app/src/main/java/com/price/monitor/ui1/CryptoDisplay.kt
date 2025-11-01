package com.price.monitor.ui1


import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.price.monitor.data.CryptoRepository
import com.price.monitor.model.CryptoPrice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay

@Composable
fun CryptoDisplay() {
    var prices by remember { mutableStateOf<List<CryptoPrice>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        while (true) {
            try {
                val data = withContext(Dispatchers.IO) {
                    CryptoRepository.fetchPrices(
                        vsCurrency = "usd",
                        cryptos = listOf("bitcoin", "ethereum", "solana", "dogecoin")
                    )
                }
                prices = data
                error = null
            } catch (e: Exception) {
                error = "Error al obtener precios"
            }
            delay(30000)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(24.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.align(Alignment.Center)
        ) {
            if (error != null) {
                Text(text = error!!, color = Color.Red)
            } else if (prices.isEmpty()) {
                Text("Cargando...", color = Color(0xFFFFA500))
            } else {
                prices.forEach { crypto ->
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(0.7f)
                    ) {
                        Text(
                            text = crypto.name.uppercase(),
                            color = Color(0xFFFFA500),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$${"%,.2f".format(crypto.price)}",
                            color = Color.White,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}