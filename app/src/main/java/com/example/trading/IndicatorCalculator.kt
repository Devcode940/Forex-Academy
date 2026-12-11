package com.example.trading

import kotlin.math.pow
import kotlin.math.sqrt

data class BollingerBandsResult(
    val upper: List<Double?>,
    val middle: List<Double?>,
    val lower: List<Double?>
)

data class MacdResult(
    val macdLine: List<Double?>,
    val signalLine: List<Double?>,
    val histogram: List<Double?>
)

object IndicatorCalculator {

    fun calculateEma(candles: List<Candle>, period: Int): List<Double?> {
        if (candles.isEmpty() || period <= 0) return emptyList()
        val result = MutableList<Double?>(candles.size) { null }
        if (candles.size < period) return result

        var sum = 0.0
        for (i in 0 until period) {
            sum += candles[i].close
        }
        var ema = sum / period
        result[period - 1] = ema

        val multiplier = 2.0 / (period + 1)
        for (i in period until candles.size) {
            ema = (candles[i].close - ema) * multiplier + ema
            result[i] = ema
        }
        return result
    }

    fun calculateBollingerBands(
        candles: List<Candle>,
        period: Int = 20,
        stdDevMultiplier: Double = 2.0
    ): BollingerBandsResult {
        val size = candles.size
        val upper = MutableList<Double?>(size) { null }
        val middle = MutableList<Double?>(size) { null }
        val lower = MutableList<Double?>(size) { null }

        if (size < period) return BollingerBandsResult(upper, middle, lower)

        for (i in (period - 1) until size) {
            val window = candles.subList(i - period + 1, i + 1)
            val mean = window.sumOf { it.close } / period
            val variance = window.sumOf { (it.close - mean).pow(2) } / period
            val stdDev = sqrt(variance)
            middle[i] = mean
            upper[i] = mean + stdDevMultiplier * stdDev
            lower[i] = mean - stdDevMultiplier * stdDev
        }
        return BollingerBandsResult(upper, middle, lower)
    }

    fun calculateRsi(candles: List<Candle>, period: Int = 14): List<Double?> {
        val size = candles.size
        val result = MutableList<Double?>(size) { null }
        if (size <= period) return result

        var gainSum = 0.0
        var lossSum = 0.0
        for (i in 1..period) {
            val change = candles[i].close - candles[i - 1].close
            if (change >= 0) gainSum += change else lossSum -= change
        }

        var avgGain = gainSum / period
        var avgLoss = lossSum / period
        result[period] = if (avgLoss == 0.0) 100.0 else 100.0 - (100.0 / (1.0 + avgGain / avgLoss))

        for (i in (period + 1) until size) {
            val change = candles[i].close - candles[i - 1].close
            val gain = if (change > 0) change else 0.0
            val loss = if (change < 0) -change else 0.0

            avgGain = (avgGain * (period - 1) + gain) / period
            avgLoss = (avgLoss * (period - 1) + loss) / period

            result[i] = if (avgLoss == 0.0) 100.0 else 100.0 - (100.0 / (1.0 + avgGain / avgLoss))
        }
        return result
    }

    fun calculateMacd(
        candles: List<Candle>,
        fastPeriod: Int = 12,
        slowPeriod: Int = 26,
        signalPeriod: Int = 9
    ): MacdResult {
        val size = candles.size
        val fastEma = calculateEma(candles, fastPeriod)
        val slowEma = calculateEma(candles, slowPeriod)

        val macdLine = MutableList<Double?>(size) { null }
        for (i in 0 until size) {
            val f = fastEma[i]
            val s = slowEma[i]
            if (f != null && s != null) {
                macdLine[i] = f - s
            }
        }

        val signalLine = MutableList<Double?>(size) { null }
        val histogram = MutableList<Double?>(size) { null }

        val validMacdIndices = macdLine.indices.filter { macdLine[it] != null }
        if (validMacdIndices.size >= signalPeriod) {
            val firstValidStart = validMacdIndices[signalPeriod - 1]
            var sum = 0.0
            for (k in 0 until signalPeriod) {
                sum += macdLine[validMacdIndices[k]]!!
            }
            var signalEma = sum / signalPeriod
            signalLine[firstValidStart] = signalEma
            histogram[firstValidStart] = macdLine[firstValidStart]!! - signalEma

            val multiplier = 2.0 / (signalPeriod + 1)
            for (idx in (firstValidStart + 1) until size) {
                val m = macdLine[idx] ?: continue
                signalEma = (m - signalEma) * multiplier + signalEma
                signalLine[idx] = signalEma
                histogram[idx] = m - signalEma
            }
        }

        return MacdResult(macdLine, signalLine, histogram)
    }
}
