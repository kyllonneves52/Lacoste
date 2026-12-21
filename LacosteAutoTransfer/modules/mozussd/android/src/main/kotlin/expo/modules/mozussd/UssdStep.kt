package expo.modules.mozussd

/**
 * One response step in a multi-stage USSD flow.
 * Kept as Kotlin source so the mozussd module can resolve it during Kotlin compilation.
 */
data class UssdStep(
    val input: String,
    val expect: String? = null
)
