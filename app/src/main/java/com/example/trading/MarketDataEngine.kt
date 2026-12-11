package com.example.trading

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

object MarketDataEngine {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
        .build()

    private val timeFormat = SimpleDateFormat("HH:mm", Locale.US)

    /**
     * Fetches real ECB spot FX rates (no API key required) to anchor virtual market prices
     * to current real-world rates when network is available.
     */
    suspend fun fetchLiveSpotRates(): Map<ForexPair, Double> = withContext(Dispatchers.IO) {
        val result = mutableMapOf<ForexPair, Double>()
        try {
            val req = Request.Builder()
                .url("https://api.frankfurter.app/latest?from=USD&to=EUR,GBP,JPY,AUD,CAD")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext result
                val body = resp.body?.string() ?: return@withContext result
                val rates = JSONObject(body).optJSONObject("rates") ?: return@withContext result

                val usdPerEur = rates.optDouble("EUR", 0.0)
                if (usdPerEur > 0.0) result[ForexPair.EUR_USD] = 1.0 / usdPerEur

                val usdPerGbp = rates.optDouble("GBP", 0.0)
                if (usdPerGbp > 0.0) result[ForexPair.GBP_USD] = 1.0 / usdPerGbp

                val jpyPerUsd = rates.optDouble("JPY", 0.0)
                if (jpyPerUsd > 0.0) result[ForexPair.USD_JPY] = jpyPerUsd

                val usdPerAud = rates.optDouble("AUD", 0.0)
                if (usdPerAud > 0.0) result[ForexPair.AUD_USD] = 1.0 / usdPerAud

                val cadPerUsd = rates.optDouble("CAD", 0.0)
                if (cadPerUsd > 0.0) result[ForexPair.USD_CAD] = cadPerUsd
            }
        } catch (_: Exception) {
            // Gracefully fall back to baseline FX prices when offline or sandboxed
        }
        result
    }

    fun generateInitialCandles(
        pair: ForexPair,
        timeframe: Timeframe,
        anchorPrice: Double = pair.basePrice,
        count: Int = 90
    ): List<Candle> {
        val seed = pair.ordinal * 997 + timeframe.ordinal * 31 + 42
        val rng = Random(seed)
        val stepVol = pair.volatilityFactor * timeframe.volatilityScale
        val nowMs = System.currentTimeMillis()
        val tfMs = timeframe.minutes * 60_000L

        // Walk backwards from anchorPrice so the latest candle closes right at anchorPrice
        val rawCloses = DoubleArray(count)
        rawCloses[count - 1] = anchorPrice
        for (i in (count - 2) downTo 0) {
            val wave = sin(i * 0.22) * stepVol * 0.45
            val noise = (rng.nextDouble() - 0.5) * stepVol * 1.9
            rawCloses[i] = max(pair.pipSize * 10, rawCloses[i + 1] - wave - noise)
        }

        val candles = ArrayList<Candle>(count)
        for (i in 0 until count) {
            val open = if (i == 0) rawCloses[0] - (rng.nextDouble() - 0.5) * stepVol else rawCloses[i - 1]
            val close = rawCloses[i]
            val bodyHigh = max(open, close)
            val bodyLow = min(open, close)
            val upperWick = rng.nextDouble() * stepVol * 0.85
            val lowerWick = rng.nextDouble() * stepVol * 0.85
            val high = bodyHigh + upperWick
            val low = max(pair.pipSize * 5, bodyLow - lowerWick)
            val volume = (120f + rng.nextFloat() * 480f) + abs((close - open) / stepVol).toFloat() * 220f
            val ts = nowMs - (count - 1 - i) * tfMs
            candles.add(
                Candle(
                    index = i,
                    timestampLabel = timeFormat.format(Date(ts)),
                    open = open,
                    high = high,
                    low = low,
                    close = close,
                    volume = volume
                )
            )
        }
        return candles
    }

    fun generateNextTick(
        pair: ForexPair,
        timeframe: Timeframe,
        currentCandles: List<Candle>,
        tickCounter: Int,
        rng: Random = Random.Default
    ): List<Candle> {
        if (currentCandles.isEmpty()) return currentCandles
        val mutable = currentCandles.toMutableList()
        val last = mutable.last()
        val stepVol = pair.volatilityFactor * timeframe.volatilityScale * 0.35

        // Mean-reverting + momentum micro-tick
        val drift = sin(tickCounter * 0.17 + pair.ordinal) * stepVol * 0.25
        val impulse = (rng.nextDouble() - 0.495) * stepVol * 1.35
        val newClose = max(pair.pipSize * 10, last.close + drift + impulse)

        // Open a fresh candle every 10 ticks so traders watch candles form and close live
        if (tickCounter > 0 && tickCounter % 10 == 0) {
            val nextIdx = last.index + 1
            val tsLabel = timeFormat.format(Date(System.currentTimeMillis()))
            val freshCandle = Candle(
                index = nextIdx,
                timestampLabel = tsLabel,
                open = last.close,
                high = max(last.close, newClose),
                low = min(last.close, newClose),
                close = newClose,
                volume = 40f + rng.nextFloat() * 80f
            )
            mutable.add(freshCandle)
            if (mutable.size > 160) {
                mutable.removeAt(0)
            }
        } else {
            val updatedLast = last.copy(
                high = max(last.high, newClose),
                low = min(last.low, newClose),
                close = newClose,
                volume = last.volume + rng.nextFloat() * 25f
            )
            mutable[mutable.lastIndex] = updatedLast
        }
        return mutable
    }
}
