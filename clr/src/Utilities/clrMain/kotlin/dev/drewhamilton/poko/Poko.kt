package dev.drewhamilton.poko

// Upstream compiles with the Poko compiler plugin, which generates equals/hashCode/toString for @Poko classes
// (only hct.ViewingConditions). The plugin is not available for kotc, so the annotation is declared here without
// effect: on the CLR, ViewingConditions keeps identity equality. Nothing in the library compares them.
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.SOURCE)
internal annotation class Poko {
    @Target(AnnotationTarget.PROPERTY)
    @Retention(AnnotationRetention.SOURCE)
    annotation class ReadArrayContent
}
