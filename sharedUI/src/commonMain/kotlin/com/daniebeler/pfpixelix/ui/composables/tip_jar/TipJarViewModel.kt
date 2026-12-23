package com.daniebeler.pfpixelix.ui.composables.tip_jar

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.daniebeler.pfpixelix.di.AppScope
import com.daniebeler.pfpixelix.domain.service.tipjar.TipJarServiceHolder
import com.daniebeler.pfpixelix.domain.service.tipjar.TipProduct
import com.daniebeler.pfpixelix.domain.service.tipjar.TipPurchaseResult
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

data class TipJarState(
    val isLoading: Boolean = true,
    val products: List<TipProduct> = emptyList(),
    val loadError: Boolean = false,
    val purchasingProductId: String? = null,
    val message: TipJarMessage? = null
)

sealed interface TipJarMessage {
    data object ThankYou : TipJarMessage
    data object Pending : TipJarMessage
    data class Failed(val details: String?) : TipJarMessage
}

@ViewModelKey
@ContributesIntoMap(AppScope::class, binding<ViewModel>())
@Inject
class TipJarViewModel : ViewModel() {
    private val service = TipJarServiceHolder.service

    var state by mutableStateOf(TipJarState())
        private set

    init {
        loadProducts()
    }

    fun loadProducts() {
        val service = service ?: run {
            state = TipJarState(isLoading = false, loadError = true)
            return
        }
        state = state.copy(isLoading = true, loadError = false)
        viewModelScope.launch {
            state = try {
                val products = service.loadProducts()
                state.copy(isLoading = false, products = products, loadError = products.isEmpty())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                state.copy(isLoading = false, loadError = true)
            }
        }
    }

    fun purchase(product: TipProduct) {
        val service = service ?: return
        if (state.purchasingProductId != null) return
        state = state.copy(purchasingProductId = product.id, message = null)
        viewModelScope.launch {
            val message = when (val result = service.purchase(product.id)) {
                TipPurchaseResult.Success -> TipJarMessage.ThankYou
                TipPurchaseResult.Pending -> TipJarMessage.Pending
                TipPurchaseResult.Cancelled -> null
                is TipPurchaseResult.Failed -> TipJarMessage.Failed(result.message)
            }
            state = state.copy(purchasingProductId = null, message = message)
        }
    }
}
