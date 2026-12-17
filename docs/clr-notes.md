# DotKt notes (workstream small-libs, MaterialKolor)

DotKt.Sdk.Mpp 0.9.37, net10.0, GitHub Actions ubuntu-latest.

- **Common sources cannot see CLR sources.** A shim a common file needs (here the `dev.drewhamilton.poko.Poko`
  annotation, normally from poko-annotations) must itself be tagged common (`DotKtCommon`), not live in `clrMain`.
- **No Poko compiler plugin**: `@Poko` classes keep identity equality/hashCode and the default toString.
- **Codegen bug (open)**: `QuantizerCelebi.quantize` → `QuantizerWsmeans.quantize` throws
  `System.InvalidCastException: Unable to cast object of type 'System.Double' to type 'System.Int32'` at
  `QuantizerWsmeans.kt:129` (`if (distanceToIndexMatrix[previousClusterIndex][j].distance >= 4 * previousDistance)`,
  where `distanceToIndexMatrix: Array<Array<Distance>>` and `Distance` is a private `Comparable<Distance>` class with
  `var distance = -1.0`). `tests/utilities-smoke` prints `probe ...` lines that narrow it to a minimal repro.
  Quay does not quantize (it uses Hct, SchemeTonalSpot, DynamicScheme, ColorSpec), so this does not block Quay.
- Everything else Quay needs works: HCT round trips, CAM16, contrast, blending, tonal-spot light/dark schemes
  through MaterialDynamicColors.
