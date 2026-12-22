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
    val quantized = QuantizerCelebi.quantize(pixels, 8)
    // The value the released JVM artifact returns for these pixels.
    check("quantize matches the JVM", quantized == mapOf(0xFF987F76.toInt() to 1000), quantized.map { (argb, count) -> hex(argb) + "=" + count })
    val ranked = Score.score(quantized)
    check("score ranks colours", ranked.isNotEmpty(), ranked.map(::hex))

    if (failures == 0) println("SMOKE PASSED") else { println("SMOKE FAILED ($failures)"); throw IllegalStateException("smoke failed") }
}
