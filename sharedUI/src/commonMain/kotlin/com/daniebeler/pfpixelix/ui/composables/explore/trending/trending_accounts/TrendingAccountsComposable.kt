package com.daniebeler.pfpixelix.ui.composables.explore.trending.trending_accounts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.daniebeler.pfpixelix.domain.service.platform.PlatformFeatures
import com.daniebeler.pfpixelix.ui.composables.MaxWidthTopBar
import com.daniebeler.pfpixelix.ui.composables.explore.trending.TrendingRange
import com.daniebeler.pfpixelix.ui.composables.states.EmptyState
import com.daniebeler.pfpixelix.ui.composables.states.EmptyStateComposable
import com.daniebeler.pfpixelix.ui.composables.states.ErrorComposable
import com.daniebeler.pfpixelix.ui.composables.states.LoadingComposable
import com.daniebeler.pfpixelix.ui.composables.widgets.CustomPullToRefreshBox
import com.daniebeler.pfpixelix.ui.composables.widgets.InfiniteListHandler
import com.daniebeler.pfpixelix.ui.navigation.AppNavigator
import dev.zacsweers.metrox.viewmodel.metroViewModel
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import pixelix.app.generated.resources.Res
import pixelix.app.generated.resources.daily
import pixelix.app.generated.resources.datetime
import pixelix.app.generated.resources.monthly
import pixelix.app.generated.resources.no_trending_profiles
import pixelix.app.generated.resources.yearly

@Composable
fun TrendingAccountsComposable(
    navController: AppNavigator,
    viewModel: TrendingAccountsViewModel = metroViewModel(key = "trending-accounts-key")
) {

    val calendarIcon = vectorResource(Res.drawable.datetime)
    val lazyListState = rememberLazyListState()

    val dailyLabel = stringResource(Res.string.daily)
    val monthlyLabel = stringResource(Res.string.monthly)
    val yearlyLabel = stringResource(Res.string.yearly)

    CustomPullToRefreshBox(
        isRefreshing = viewModel.trendingAccountsState.isRefreshing,
        onRefresh = { viewModel.getTrendingAccountsState(true) },
        animatedBox = true,
        enabled = PlatformFeatures.supportsPullToRefresh
    ) {
        LazyColumn(
            state = lazyListState,
            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
            contentPadding = PaddingValues(top = 32.dp, bottom = 72.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
            content = {
                if (viewModel.capabilities.value.trending.supportsMultipleProfileTimeRanges) {
                    item {
                        MaxWidthTopBar(hasBackground = false) {
                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                val alignment: Alignment = if (maxWidth < 600.dp) Alignment.Center else Alignment.CenterStart
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = alignment
                                ) {
                                    ButtonGroup(overflowIndicator = { Text(dailyLabel) }) {
                                        toggleableItem(
                                            checked = viewModel.timeRange == TrendingRange.DAILY,
                                            onCheckedChange = { viewModel.changeTimeRange(TrendingRange.DAILY) },
                                            label = dailyLabel,
                                            icon = {
                                                if (viewModel.timeRange == TrendingRange.DAILY) {
                                                    Icon(
                                                        imageVector = calendarIcon, contentDescription = ""
                                                    )
                                                }
                                            })

                                        toggleableItem(
                                            checked = viewModel.timeRange == TrendingRange.MONTHLY,
                                            onCheckedChange = { viewModel.changeTimeRange(TrendingRange.MONTHLY) },
                                            label = monthlyLabel,
                                            icon = {
                                                if (viewModel.timeRange == TrendingRange.MONTHLY) {
                                                    Icon(
                                                        imageVector = calendarIcon, contentDescription = ""
                                                    )
                                                }
                                            })

                                        toggleableItem(
                                            checked = viewModel.timeRange == TrendingRange.YEARLY,
                                            onCheckedChange = { viewModel.changeTimeRange(TrendingRange.YEARLY) },
                                            label = yearlyLabel,
                                            icon = {
                                                if (viewModel.timeRange == TrendingRange.YEARLY) {
                                                    Icon(
                                                        imageVector = calendarIcon, contentDescription = ""
                                                    )
                                                }
                                            })
                                    }
                                }
                            }
                        }
                    }
                }

                items(viewModel.trendingAccountsState.trendingAccounts, key = {
                    it.id
                }) {
                    Box(modifier = Modifier.widthIn(max = 800.dp).fillMaxWidth()) {
                        TrendingAccountElement(
                            account = it, navController = navController
                        )
                    }
                }
            })
        if (viewModel.trendingAccountsState.trendingAccounts.isEmpty()) {
            if (viewModel.trendingAccountsState.isLoading && !viewModel.trendingAccountsState.isRefreshing) {
                LoadingComposable()
            }

            if (viewModel.trendingAccountsState.error.isNotEmpty()) {
                ErrorComposable(
                    message = viewModel.trendingAccountsState.error,
                    modifier = Modifier.fillMaxSize().padding(36.dp, 20.dp)
                )
            }

            if (!viewModel.trendingAccountsState.isLoading && viewModel.trendingAccountsState.error.isEmpty()) {
                EmptyStateComposable(EmptyState(heading = stringResource(Res.string.no_trending_profiles)))
            }
        }
    }

    InfiniteListHandler(
        lazyListState = lazyListState
    ) {
        viewModel.getTrendingAccountsPaginated()
    }
}