# DotKt notes (workstream small-libs, MaterialKolor)

DotKt.Sdk.Mpp 0.9.41, net10.0, GitHub Actions ubuntu-latest.

- **Common sources cannot see CLR sources.** A shim a common file needs (here the `dev.drewhamilton.poko.Poko`
  annotation, normally from poko-annotations) must itself be tagged common (`DotKtCommon`), not live in `clrMain`.
- **No Poko compiler plugin**: `@Poko` classes keep identity equality/hashCode and the default toString.
- **Codegen bug (open in 0.9.41, worked around)**: arithmetic whose left operand is narrower than its result, used
  directly in a comparison, gets the left operand's type: `x >= 4 * y` with Doubles throws `InvalidCastException`
  (Double to Int32). `x >= y * 4` works. MCU has one such line, `QuantizerWsmeans.kt:129`;
  `clr/scripts/fetch-mcu-sources.sh` swaps its operands.
- Works in the smoke test: HCT round trips, CAM16, contrast, blending, tonal-spot light/dark schemes
  through MaterialDynamicColors, quantizing and scoring.
