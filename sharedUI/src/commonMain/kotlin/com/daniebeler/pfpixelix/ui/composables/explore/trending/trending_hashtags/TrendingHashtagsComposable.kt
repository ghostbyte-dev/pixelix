package com.daniebeler.pfpixelix.ui.composables.explore.trending.trending_hashtags

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import com.daniebeler.pfpixelix.ui.navigation.Destination
import com.daniebeler.pfpixelix.utils.StringFormat
import dev.zacsweers.metrox.viewmodel.metroViewModel
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import pixelix.app.generated.resources.Res
import pixelix.app.generated.resources.daily
import pixelix.app.generated.resources.datetime
import pixelix.app.generated.resources.monthly
import pixelix.app.generated.resources.no_trending_hashtags
import pixelix.app.generated.resources.posts
import pixelix.app.generated.resources.yearly

@Composable
fun TrendingHashtagsComposable(
    navController: AppNavigator,
    viewModel: TrendingHashtagsViewModel = metroViewModel(key = "trending-hashtags-key")
) {

    val calendarIcon = vectorResource(Res.drawable.datetime)
    val lazyListState = rememberLazyListState()

    val dailyLabel = stringResource(Res.string.daily)
    val monthlyLabel = stringResource(Res.string.monthly)
    val yearlyLabel = stringResource(Res.string.yearly)

    CustomPullToRefreshBox(
        isRefreshing = viewModel.trendingHashtagsState.isRefreshing,
        onRefresh = { viewModel.getTrendingHashtags(true) },
        animatedBox = true,
        enabled = PlatformFeatures.supportsPullToRefresh
    ) {
        LazyColumn(
            state = lazyListState,
            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
            contentPadding = PaddingValues(top = 32.dp, bottom = 72.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            content = {
                if (viewModel.capabilities.value.trending.supportsMultipleHashtagTimeRanges) {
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
                                                        imageVector = calendarIcon,
                                                        contentDescription = ""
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
                                                        imageVector = calendarIcon,
                                                        contentDescription = ""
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
                                                        imageVector = calendarIcon,
                                                        contentDescription = ""
                                                    )
                                                }
                                            })
                                    }
                                }
                            }
                        }
                    }
                }

                items(viewModel.trendingHashtagsState.trendingHashtags, key = {
                    if (!it.hashtag.isNullOrEmpty()) {
                        it.hashtag
                    } else {
                        it.name
                    }
                }) {
                    ExploreGridElement(
                        keyId = it.name,
                        title = "#${it.name}",
                        subtitle = it.postsCount?.let {
                            "${StringFormat.groupDigits(it)} ${pluralStringResource(Res.plurals.posts, it)}"
                        },
                        onClick = {
                            navController.navigate(Destination.HashtagTimeline(it.name))
                        },
                        fetcher = { tag -> viewModel.timelineService.getHashtagTimeline(tag, limit = 39) },
                        navController = navController
                    )
                }

                if (viewModel.trendingHashtagsState.isLoading && viewModel.trendingHashtagsState.trendingHashtags.isNotEmpty()) {
                    item {
                        LoadingComposable()
                    }
                }
            })

        if (viewModel.trendingHashtagsState.trendingHashtags.isEmpty()) {
            if (viewModel.trendingHashtagsState.isLoading && !viewModel.trendingHashtagsState.isRefreshing) {
                LoadingComposable()
            }

            if (viewModel.trendingHashtagsState.error.isNotEmpty()) {
                ErrorComposable(
                    message = viewModel.trendingHashtagsState.error,
                    modifier = Modifier.fillMaxSize().padding(36.dp, 20.dp)
                )
            }

            if (!viewModel.trendingHashtagsState.isLoading && viewModel.trendingHashtagsState.error.isEmpty()) {
                EmptyStateComposable(EmptyState(heading = stringResource(Res.string.no_trending_hashtags)))
            }
        }
    }

    InfiniteListHandler(
        lazyListState = lazyListState
    ) {
        viewModel.getTrendingHashtagsPaginated()
    }
}