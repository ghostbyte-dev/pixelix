package com.daniebeler.pfpixelix.ui.composables.explore.trending.trending_posts

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.daniebeler.pfpixelix.ui.composables.MaxWidthTopBar
import com.daniebeler.pfpixelix.ui.composables.explore.trending.TrendingRange
import com.daniebeler.pfpixelix.ui.composables.widgets.InfinitePostsList
import com.daniebeler.pfpixelix.ui.navigation.AppNavigator
import dev.zacsweers.metrox.viewmodel.metroViewModel
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import pixelix.app.generated.resources.Res
import pixelix.app.generated.resources.daily
import pixelix.app.generated.resources.datetime
import pixelix.app.generated.resources.monthly
import pixelix.app.generated.resources.yearly

@Composable
fun TrendingPostsComposable(
    navController: AppNavigator,
    viewModel: TrendingPostsViewModel = metroViewModel(key = "trending-posts")
) {
    val calendarIcon = vectorResource(Res.drawable.datetime)

    val dailyLabel = stringResource(Res.string.daily)
    val monthlyLabel = stringResource(Res.string.monthly)
    val yearlyLabel = stringResource(Res.string.yearly)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        InfinitePostsList(
            items = viewModel.trendingState.trendingPosts,
            isLoading = viewModel.trendingState.isLoading,
            isRefreshing = viewModel.trendingState.isRefreshing,
            error = viewModel.trendingState.error,
            endReached = viewModel.trendingState.endReached,
            view = viewModel.view,
            changeView = { viewModel.changeView(it) },
            isFirstItemLarge = true,
            itemGetsDeleted = { },
            getItemsPaginated = { viewModel.getTrendingPostsPaginated() },
            onRefresh = { viewModel.getTrendingPosts(true) },
            navController = navController,
            postGetsUpdated = { },
            contentPaddingTop = 32.dp,
            contentPaddingBottom = 80.dp,
            before = {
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
                                            Icon(imageVector = calendarIcon, contentDescription = "")
                                        }
                                    })

                                toggleableItem(
                                    checked = viewModel.timeRange == TrendingRange.MONTHLY,
                                    onCheckedChange = { viewModel.changeTimeRange(TrendingRange.MONTHLY) },
                                    label = monthlyLabel,
                                    icon = {
                                        if (viewModel.timeRange == TrendingRange.MONTHLY) {
                                            Icon(imageVector = calendarIcon, contentDescription = "")
                                        }
                                    })

                                toggleableItem(
                                    checked = viewModel.timeRange == TrendingRange.YEARLY,
                                    onCheckedChange = { viewModel.changeTimeRange(TrendingRange.YEARLY) },
                                    label = yearlyLabel,
                                    icon = {
                                        if (viewModel.timeRange == TrendingRange.YEARLY) {
                                            Icon(imageVector = calendarIcon, contentDescription = "")
                                        }
                                    })
                            }
                        }
                    }
                }
            })
    }
}