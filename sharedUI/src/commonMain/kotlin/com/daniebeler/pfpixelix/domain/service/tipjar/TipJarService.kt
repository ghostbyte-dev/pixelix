package com.daniebeler.pfpixelix.domain.service.tipjar

/** A consumable in-app purchase that is used as a one-time tip. */
data class TipProduct(
    val id: String,
    val title: String,
    val description: String,
    val displayPrice: String
)

sealed interface TipPurchaseResult {
    data object Success : TipPurchaseResult
    data object Cancelled : TipPurchaseResult
    /** E.g. "Ask to Buy": the purchase has to be approved before it completes. */
    data object Pending : TipPurchaseResult
    data class Failed(val message: String?) : TipPurchaseResult
}

interface TipJarService {
    suspend fun loadProducts(): List<TipProduct>
    suspend fun purchase(productId: String): TipPurchaseResult
}

object TipJarProducts {
    /** Product ids as configured in App Store Connect (consumables). */
    val ids = listOf(
        "com.daniebeler.pfpixelix.tip.small",
        "com.daniebeler.pfpixelix.tip.medium",
        "com.daniebeler.pfpixelix.tip.large"
    )
}

/** Set by the platforms that support in-app tips (currently only iOS). */
object TipJarServiceHolder {
    var service: TipJarService? = null
}
