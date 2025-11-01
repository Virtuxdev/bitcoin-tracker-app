package com.price.monitor

import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.google.accompanist.pager.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.net.URL
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 🔹 Activa modo inmersivo total (oculta barra de estado y de navegación)
        window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        or View.SYSTEM_UI_FLAG_FULLSCREEN
                        or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                )

        setContent {
            CryptoPager()
        }
    }
}

@OptIn(ExperimentalPagerApi::class)
@Composable
fun CryptoPager() {
    val cryptos = listOf(
        Crypto("BC2", "bitcoinii", Color(0xFFFF5722), R.drawable.bc2),
        Crypto("Bitcoin", "bitcoin", Color(0xFFFFA500), R.drawable.bitcoin),
        Crypto("Ethereum", "ethereum", Color(0xFF627EEA), R.drawable.ethereum)

    )

    val pagerState = rememberPagerState()

    Box(modifier = Modifier.fillMaxSize()) {
        HorizontalPager(
            count = cryptos.size,
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            CryptoPage(crypto = cryptos[page])
        }

        HorizontalPagerIndicator(
            pagerState = pagerState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
            activeColor = Color.White,
            inactiveColor = Color.Gray
        )
    }
}

data class Crypto(
    val name: String,
    val id: String,
    val color: Color,
    val iconRes: Int
)

class PriceViewModel : ViewModel() {
    private val _price = MutableStateFlow<Double?>(null)
    val price = _price.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    private var fetchJob: Job? = null

    fun fetchPrice(coin: String) {
        fetchJob?.cancel()
        fetchJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                val response =
                    URL("https://api.coingecko.com/api/v3/simple/price?ids=$coin&vs_currencies=usd").readText()
                val json = JSONObject(response)
                val newPrice = json.getJSONObject(coin).getDouble("usd")
                withContext(Dispatchers.Main) {
                    _price.value = newPrice
                    _error.value = null
                }
            } catch (e: Exception) {
                if (_price.value == null) {
                    withContext(Dispatchers.Main) {
                        _error.value = "Error al obtener datos"
                    }
                }
            }
        }
    }
}

@Composable
fun CryptoPage(crypto: Crypto) {
    val viewModel = remember { PriceViewModel() }

    val price by viewModel.price.collectAsState()
    val error by viewModel.error.collectAsState()
    var chartData by remember { mutableStateOf<List<Entry>>(emptyList()) }
    var percentChange by remember { mutableStateOf<Double?>(null) }
    var lastManualUpdate by remember { mutableStateOf(0L) }

    suspend fun updateData() {
        try {
            viewModel.fetchPrice(crypto.id)
            val chartResponse = withContext(Dispatchers.IO) {
                val url =
                    "https://api.coingecko.com/api/v3/coins/${crypto.id}/market_chart?vs_currency=usd&days=1"
                URL(url).readText()
            }

            val pricesArray = JSONObject(chartResponse).getJSONArray("prices")
            val entries = mutableListOf<Entry>()
            val step = pricesArray.length() / 100
            for (i in 0 until pricesArray.length() step step.coerceAtLeast(1)) {
                val item = pricesArray.getJSONArray(i)
                val value = item.getDouble(1).toFloat()
                entries.add(Entry(i.toFloat(), value))
            }

            chartData = entries
            if (entries.size > 1) {
                val first = entries.first().y
                val last = entries.last().y
                percentChange = ((last - first) / first * 100).toDouble()
            }
        } catch (e: Exception) {
            println("⚠️ Error al actualizar ${crypto.name}: ${e.message}")
        }
    }

    // 🔁 Actualización automática cada 60 segundos
    LaunchedEffect(crypto.id) {
        while (true) {
            updateData()
            delay(60_000)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(16.dp)
    ) {
        // 🔘 Botón de actualización manual (arriba derecha)
        IconButton(
            onClick = {
                val now = System.currentTimeMillis()
                if (now - lastManualUpdate > 3000) { // Evita spam
                    lastManualUpdate = now
                    CoroutineScope(Dispatchers.Main).launch { updateData() }
                }
            },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .size(36.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = "Actualizar",
                tint = Color.White
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(top = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 🔹 Nombre + icono
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = crypto.iconRes),
                    contentDescription = crypto.name,
                    modifier = Modifier.size(42.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = crypto.name,
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // 🔹 Precio + variación porcentual
            if (price != null || error != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    when {
                        price != null -> Text(
                            text = "$${"%,.0f".format(price)}",
                            color = crypto.color,
                            fontSize = 56.sp,
                            fontWeight = FontWeight.ExtraBold
                        )

                        error != null -> Text(
                            text = error ?: "",
                            color = Color.Red,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )

                        else -> CircularProgressIndicator(color = Color.White)
                    }

                    percentChange?.let { change ->
                        val color = if (change >= 0) Color(0xFF00C853) else Color(0xFFFF1744)
                        val symbol = if (change >= 0) "▲" else "▼"
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "$symbol ${"%.2f".format(change)}%",
                            color = color,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // 🔹 Gráfico minimalista
            if (chartData.isNotEmpty()) {
                AndroidView(
                    factory = { ctx ->
                        LineChart(ctx).apply {
                            setTouchEnabled(false)
                            setPinchZoom(false)
                            setScaleEnabled(false)
                            axisLeft.isEnabled = false
                            axisRight.isEnabled = false
                            xAxis.isEnabled = false
                            description.isEnabled = false
                            legend.isEnabled = false
                            setDrawGridBackground(false)
                            setBackgroundColor(android.graphics.Color.BLACK)
                            setViewPortOffsets(0f, 0f, 0f, 0f)
                        }
                    },
                    update = { chart ->
                        val lineColor = crypto.color.hashCode()
                        val dataSet = LineDataSet(chartData, null).apply {
                            color = lineColor
                            setDrawCircles(false)
                            lineWidth = 3.5f
                            mode = LineDataSet.Mode.CUBIC_BEZIER
                            setDrawValues(false)
                            setDrawFilled(true)
                            fillDrawable = GradientDrawable(
                                GradientDrawable.Orientation.TOP_BOTTOM,
                                intArrayOf(
                                    lineColor and 0x55FFFFFF,
                                    android.graphics.Color.TRANSPARENT
                                )
                            )
                            highLightColor = lineColor
                        }
                        chart.data = LineData(dataSet)
                        chart.animateX(700)
                        chart.invalidate()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                )
            }
        }
    }
}

