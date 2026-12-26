package com.daniebeler.pfpixelix.ui.composables.tip_jar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.daniebeler.pfpixelix.domain.service.tipjar.TipJarProducts
import com.daniebeler.pfpixelix.domain.service.tipjar.TipProduct
import com.daniebeler.pfpixelix.ui.composables.widgets.ScreenScaffold
import com.daniebeler.pfpixelix.ui.navigation.AppNavigator
import dev.zacsweers.metrox.viewmodel.metroViewModel
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import pixelix.app.generated.resources.Res
import pixelix.app.generated.resources.tip_cappuccino
import pixelix.app.generated.resources.tip_espresso
import pixelix.app.generated.resources.tip_jar
import pixelix.app.generated.resources.tip_jar_desc
import pixelix.app.generated.resources.tip_jar_failed
import pixelix.app.generated.resources.tip_jar_headline
import pixelix.app.generated.resources.tip_jar_load_error
import pixelix.app.generated.resources.tip_jar_note
import pixelix.app.generated.resources.tip_jar_pending
import pixelix.app.generated.resources.tip_jar_retry
import pixelix.app.generated.resources.tip_jar_signature
import pixelix.app.generated.resources.tip_jar_thank_you
import pixelix.app.generated.resources.tip_jar_title
import pixelix.app.generated.resources.tip_pizza

@Composable
fun TipJarComposable(
    navController: AppNavigator,
    viewModel: TipJarViewModel = metroViewModel(key = "tip-jar-viewmodel-key")
) {
    val state = viewModel.state

    ScreenScaffold(
        title = stringResource(Res.string.tip_jar_title), navController = navController
    ) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(bottom = 60.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth().padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Spacer(Modifier.height(72.dp))

                Box(
                    modifier = Modifier.size(84.dp).clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = vectorResource(Res.drawable.tip_jar),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(40.dp)
                    )
                }

                Text(
                    text = stringResource(Res.string.tip_jar_headline),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                PersonalNoteCard()

                Spacer(Modifier.height(12.dp))

                state.message?.let { TipJarMessageCard(it) }

                when {
                    state.isLoading -> CircularProgressIndicator(Modifier.padding(24.dp))

                    state.loadError -> {
                        Text(
                            text = stringResource(Res.string.tip_jar_load_error),
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                        TextButton(onClick = { viewModel.loadProducts() }) {
                            Text(stringResource(Res.string.tip_jar_retry))
                        }
                    }

                    else -> state.products.forEach { product ->
                        TipProductCard(
                            product = product,
                            isPurchasing = state.purchasingProductId == product.id,
                            enabled = state.purchasingProductId == null,
                            onClick = { viewModel.purchase(product) }
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                Text(
                    text = stringResource(Res.string.tip_jar_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun PersonalNoteCard() {
    Column(
        modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Text(
            text = stringResource(Res.string.tip_jar_desc),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "— " + stringResource(Res.string.tip_jar_signature),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            fontStyle = FontStyle.Italic,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.End,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private fun tipIcon(productId: String): DrawableResource = when (productId) {
    TipJarProducts.ESPRESSO -> Res.drawable.tip_espresso
    TipJarProducts.CAPPUCCINO -> Res.drawable.tip_cappuccino
    TipJarProducts.PIZZA -> Res.drawable.tip_pizza
    else -> Res.drawable.tip_jar
}

@Composable
private fun TipProductCard(
    product: TipProduct,
    isPurchasing: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Box(
                modifier = Modifier.size(44.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = vectorResource(tipIcon(product.id)),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(
                    text = product.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (product.description.isNotBlank()) {
                    Text(
                        text = product.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (isPurchasing) {
                CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
            } else {
                Box(
                    modifier = Modifier.clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = product.displayPrice,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun TipJarMessageCard(message: TipJarMessage) {
    val text = when (message) {
        TipJarMessage.ThankYou -> stringResource(Res.string.tip_jar_thank_you)
        TipJarMessage.Pending -> stringResource(Res.string.tip_jar_pending)
        is TipJarMessage.Failed -> stringResource(Res.string.tip_jar_failed)
    }
    val isError = message is TipJarMessage.Failed
    Box(
        modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium)
            .background(
                if (isError) MaterialTheme.colorScheme.errorContainer
                else MaterialTheme.colorScheme.primaryContainer
            )
            .padding(16.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = if (isError) MaterialTheme.colorScheme.onErrorContainer
            else MaterialTheme.colorScheme.onPrimaryContainer,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
