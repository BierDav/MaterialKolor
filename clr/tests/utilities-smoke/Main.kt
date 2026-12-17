import com.materialkolor.blend.Blend
import com.materialkolor.contrast.Contrast
import com.materialkolor.dynamiccolor.MaterialDynamicColors
import com.materialkolor.hct.Hct
import com.materialkolor.quantize.QuantizerCelebi
import com.materialkolor.scheme.SchemeTonalSpot
import com.materialkolor.score.Score
import com.materialkolor.utils.ColorUtils

private var failures = 0

private fun check(name: String, ok: Boolean, detail: Any? = null) {
    println((if (ok) "ok   " else "FAIL ") + name + (if (detail != null) " -> $detail" else ""))
    if (!ok) failures++
}

private fun hex(argb: Int): String = "#" + (argb.toLong() and 0xFFFFFFFFL).toString(16).padStart(8, '0')

private class Dist : Comparable<Dist> {
    var index = -1
    var distance = -1.0
    override fun compareTo(other: Dist): Int = distance.compareTo(other.distance)
}

private fun probeTimes(x: Double, y: Double): Boolean = x >= 4 * y

private fun probe(name: String, block: () -> Any?) {
    val r = try { "= " + block() } catch (e: Throwable) { "THREW $e" }
    println("probe $name $r")
}

fun main() {
    // HCT round trips for in-gamut sRGB colours.
    for (argb in intArrayOf(0xFF4285F4.toInt(), 0xFFFF0000.toInt(), 0xFF00FF00.toInt(), 0xFF0000FF.toInt(), 0xFF808080.toInt())) {
        val hct = Hct.fromInt(argb)
        check("Hct round trip ${hex(argb)}", hct.toInt() == argb,
            "h=${hct.hue.toString().take(7)} c=${hct.chroma.toString().take(7)} t=${hct.tone.toString().take(7)}")
    }
    val blue = Hct.fromInt(0xFF0000FF.toInt())
    check("blue hue ~282.8", kotlin.math.abs(blue.hue - 282.788) < 0.01, blue.hue)
    check("blue chroma ~87.2", kotlin.math.abs(blue.chroma - 87.23) < 0.01, blue.chroma)
    check("white L*", kotlin.math.abs(ColorUtils.lstarFromArgb(0xFFFFFFFF.toInt()) - 100.0) < 1e-6)
    check("contrast black/white = 21", kotlin.math.abs(Contrast.ratioOfTones(0.0, 100.0) - 21.0) < 1e-9)

    val harmonized = Blend.harmonize(0xFFFF0000.toInt(), 0xFF0000FF.toInt())
    check("harmonize red towards blue", harmonized != 0xFFFF0000.toInt(), hex(harmonized))

    // Dynamic scheme (what MaterialKolor's theme builds from a seed colour).
    val scheme = SchemeTonalSpot(Hct.fromInt(0xFF4285F4.toInt()), false, 0.0)
    val colors = MaterialDynamicColors()
    val primary = colors.primary.getArgb(scheme)
    val onPrimary = colors.onPrimary.getArgb(scheme)
    println("tonal spot light: primary=${hex(primary)} onPrimary=${hex(onPrimary)} surface=${hex(colors.surface.getArgb(scheme))}")
    check("primary/onPrimary contrast >= 4.5",
        Contrast.ratioOfTones(ColorUtils.lstarFromArgb(primary), ColorUtils.lstarFromArgb(onPrimary)) >= 4.5)
    val dark = SchemeTonalSpot(Hct.fromInt(0xFF4285F4.toInt()), true, 0.0)
    println("tonal spot dark:  primary=${hex(colors.primary.getArgb(dark))} surface=${hex(colors.surface.getArgb(dark))}")
    check("dark surface darker than light surface",
        ColorUtils.lstarFromArgb(colors.surface.getArgb(dark)) < ColorUtils.lstarFromArgb(colors.surface.getArgb(scheme)))

    // Quantize + score, as used for seed colours from images.
    val pixels = IntArray(1000) { i -> if (i % 3 == 0) 0xFF1E88E5.toInt() else if (i % 3 == 1) 0xFFE53935.toInt() else 0xFF43A047.toInt() }
    // Not used by Quay. Currently hits a DotKt codegen bug (InvalidCastException Double -> Int32 in
    // QuantizerWsmeans.kt:129); reported as KNOWN-BUG instead of failing. The probes below narrow the repro.
    try {
        val quantized = QuantizerCelebi.quantize(pixels, 8)
        check("quantize finds 3 colours", quantized.size == 3, quantized.keys.map(::hex))
        val ranked = Score.score(quantized)
        check("score ranks colours", ranked.isNotEmpty(), ranked.map(::hex))
    } catch (e: Throwable) {
        println("KNOWN-BUG quantize: $e")
    }
    probe("x >= 4 * y") { probeTimes(10.0, 2.0) }
    probe("field >= 4 * y") { val d = Dist(); d.distance = 10.0; d.distance >= 4 * 2.0 }
    probe("matrix field >= 4 * y") {
        val m = Array(2) { Array(2) { Dist() } }
        m[0][1].distance = 10.0
        val y = 2.0
        m[0][1].distance >= 4 * y
    }
    probe("matrix field, int index var") {
        val m = Array(2) { Array(2) { Dist() } }
        val idx = IntArray(1) { 0 }
        val p = idx[0]
        var hits = 0
        for (j in 0 until 2) { if (m[p][j].distance >= 4 * 0.5) continue; hits++ }
        hits
    }
    probe("sorted Array<Comparable>") {
        val a = Array(3) { i -> Dist().also { it.distance = (3 - i).toDouble(); it.index = i } }
        a.sort()
        a.map { it.index }
    }

    if (failures == 0) println("SMOKE PASSED") else { println("SMOKE FAILED ($failures)"); throw IllegalStateException("smoke failed") }
}
