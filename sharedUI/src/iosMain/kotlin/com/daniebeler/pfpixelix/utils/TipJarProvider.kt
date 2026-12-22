package com.daniebeler.pfpixelix.utils

import com.daniebeler.pfpixelix.domain.service.tipjar.TipJarProducts
import com.daniebeler.pfpixelix.domain.service.tipjar.TipJarService
import com.daniebeler.pfpixelix.domain.service.tipjar.TipProduct
import com.daniebeler.pfpixelix.domain.service.tipjar.TipPurchaseResult
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/** Product data handed over from StoreKit (Swift). */
class TipJarProductInfo(
    val id: String,
    val title: String,
    val productDescription: String,
    val displayPrice: String
)

interface TipJarProductsCallback {
    fun onResult(products: List<TipJarProductInfo>, error: String?)
}

interface TipJarPurchaseCallback {
    /** status: one of the TipJarPurchaseStatus constants */
    fun onResult(status: String, error: String?)
}

object TipJarPurchaseStatus {
    const val SUCCESS = "success"
    const val CANCELLED = "cancelled"
    const val PENDING = "pending"
    const val FAILED = "failed"
}

/** Implemented in Swift with StoreKit 2 (SwiftTipJarProvider). */
interface TipJarProvider {
    fun loadProducts(productIds: List<String>, callback: TipJarProductsCallback)
    fun purchase(productId: String, callback: TipJarPurchaseCallback)
}

object TipJarProviderHolder {
    var provider: TipJarProvider? = null
}

class IosTipJarService(private val provider: TipJarProvider) : TipJarService {

    override suspend fun loadProducts(): List<TipProduct> = suspendCancellableCoroutine { cont ->
        provider.loadProducts(TipJarProducts.ids, object : TipJarProductsCallback {
            override fun onResult(products: List<TipJarProductInfo>, error: String?) {
                if (!cont.isActive) return
                if (error != null && products.isEmpty()) {
                    cont.resumeWith(Result.failure(IllegalStateException(error)))
                } else {
                    cont.resume(products.map {
                        TipProduct(it.id, it.title, it.productDescription, it.displayPrice)
                    })
                }
            }
        })
    }

    override suspend fun purchase(productId: String): TipPurchaseResult =
        suspendCancellableCoroutine { cont ->
            provider.purchase(productId, object : TipJarPurchaseCallback {
                override fun onResult(status: String, error: String?) {
                    if (!cont.isActive) return
                    cont.resume(
                        when (status) {
                            TipJarPurchaseStatus.SUCCESS -> TipPurchaseResult.Success
                            TipJarPurchaseStatus.CANCELLED -> TipPurchaseResult.Cancelled
                            TipJarPurchaseStatus.PENDING -> TipPurchaseResult.Pending
                            else -> TipPurchaseResult.Failed(error)
                        }
                    )
                }
            })
        }
}
