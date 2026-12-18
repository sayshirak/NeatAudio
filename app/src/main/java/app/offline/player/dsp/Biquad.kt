package app.offline.player.dsp

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

internal data class BiquadCoeffs(
    val b0: Double,
    val b1: Double,
    val b2: Double,
    val a1: Double,
    val a2: Double,
) {
    fun magnitude(freqHz: Double, sampleRate: Double): Double {
        val w = 2.0 * PI * freqHz / sampleRate
        val cos1 = cos(w)
        val sin1 = sin(w)
        val cos2 = cos(2.0 * w)
        val sin2 = sin(2.0 * w)
        val numRe = b0 + b1 * cos1 + b2 * cos2
        val numIm = -(b1 * sin1 + b2 * sin2)
        val denRe = 1.0 + a1 * cos1 + a2 * cos2
        val denIm = -(a1 * sin1 + a2 * sin2)
        val den = denRe * denRe + denIm * denIm
        if (den <= 1e-18) return 1.0
        return sqrt((numRe * numRe + numIm * numIm) / den)
    }
}

internal class Biquad {
    private var b0 = 1.0
    private var b1 = 0.0
    private var b2 = 0.0
    private var a1 = 0.0
    private var a2 = 0.0
    private var z1 = 0.0
    private var z2 = 0.0

    fun set(coeffs: BiquadCoeffs) {
        b0 = coeffs.b0
        b1 = coeffs.b1
        b2 = coeffs.b2
        a1 = coeffs.a1
        a2 = coeffs.a2
    }

    fun reset() {
        z1 = 0.0
        z2 = 0.0
    }

    fun process(input: Double): Double {
        val output = b0 * input + z1
        z1 = b1 * input - a1 * output + z2
        z2 = b2 * input - a2 * output
        return if (output.isFinite()) output else 0.0
    }
}

internal object Rbj {
    fun lowShelf(sampleRate: Double, freqHz: Double, gainDb: Double, slope: Double = 1.0): BiquadCoeffs {
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = omega(sampleRate, freqHz)
        val cosw = cos(w0)
        val sinw = sin(w0)
        val alpha = sinw / 2.0 * sqrt((a + 1.0 / a) * (1.0 / slope - 1.0) + 2.0)
        val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
        return normalize(
            b0 = a * ((a + 1.0) - (a - 1.0) * cosw + twoSqrtAAlpha),
            b1 = 2.0 * a * ((a - 1.0) - (a + 1.0) * cosw),
            b2 = a * ((a + 1.0) - (a - 1.0) * cosw - twoSqrtAAlpha),
            a0 = (a + 1.0) + (a - 1.0) * cosw + twoSqrtAAlpha,
            a1 = -2.0 * ((a - 1.0) + (a + 1.0) * cosw),
            a2 = (a + 1.0) + (a - 1.0) * cosw - twoSqrtAAlpha,
        )
    }

    fun highShelf(sampleRate: Double, freqHz: Double, gainDb: Double, slope: Double = 1.0): BiquadCoeffs {
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = omega(sampleRate, freqHz)
        val cosw = cos(w0)
        val sinw = sin(w0)
        val alpha = sinw / 2.0 * sqrt((a + 1.0 / a) * (1.0 / slope - 1.0) + 2.0)
        val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
        return normalize(
            b0 = a * ((a + 1.0) + (a - 1.0) * cosw + twoSqrtAAlpha),
            b1 = -2.0 * a * ((a - 1.0) + (a + 1.0) * cosw),
            b2 = a * ((a + 1.0) + (a - 1.0) * cosw - twoSqrtAAlpha),
            a0 = (a + 1.0) - (a - 1.0) * cosw + twoSqrtAAlpha,
            a1 = 2.0 * ((a - 1.0) - (a + 1.0) * cosw),
            a2 = (a + 1.0) - (a - 1.0) * cosw - twoSqrtAAlpha,
        )
    }

    fun peaking(sampleRate: Double, freqHz: Double, gainDb: Double, q: Double): BiquadCoeffs {
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = omega(sampleRate, freqHz)
        val cosw = cos(w0)
        val alpha = sin(w0) / (2.0 * q)
        return normalize(
            b0 = 1.0 + alpha * a,
            b1 = -2.0 * cosw,
            b2 = 1.0 - alpha * a,
            a0 = 1.0 + alpha / a,
            a1 = -2.0 * cosw,
            a2 = 1.0 - alpha / a,
        )
    }

    private fun omega(sampleRate: Double, freqHz: Double): Double {
        val nyquist = sampleRate * 0.5
        val clamped = freqHz.coerceIn(10.0, nyquist * 0.45)
        return 2.0 * PI * clamped / sampleRate
    }

    private fun normalize(b0: Double, b1: Double, b2: Double, a0: Double, a1: Double, a2: Double): BiquadCoeffs {
        val safe = if (a0 == 0.0 || !a0.isFinite()) 1.0 else a0
        return BiquadCoeffs(b0 / safe, b1 / safe, b2 / safe, a1 / safe, a2 / safe)
    }
}
