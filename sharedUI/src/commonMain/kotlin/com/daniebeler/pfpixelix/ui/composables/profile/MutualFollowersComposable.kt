package com.daniebeler.pfpixelix.ui.composables.profile

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.daniebeler.pfpixelix.domain.model.Account
import com.daniebeler.pfpixelix.ui.composables.custom_account.AccountListItem
import com.daniebeler.pfpixelix.ui.navigation.AppNavigator
import com.daniebeler.pfpixelix.ui.navigation.Destination
import org.jetbrains.compose.resources.stringResource
import pixelix.app.generated.resources.Res
import pixelix.app.generated.resources.and
import pixelix.app.generated.resources.followed_by
import pixelix.app.generated.resources.mutual_followers
import pixelix.app.generated.resources.other
import pixelix.app.generated.resources.others

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MutualFollowersComposable(
    mutualFollowersState: MutualFollowersState, navController: AppNavigator
) {

    val normalStyle = SpanStyle(color = MaterialTheme.colorScheme.onBackground)
    // Without explicit styles, Text underlines links
    val linkStyles = TextLinkStyles(
        SpanStyle(color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold)
    )

    var showBottomSheet by remember { mutableStateOf(false) }
    val sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)

    fun AnnotatedString.Builder.appendAccount(account: Account) {
        withLink(LinkAnnotation.Clickable("account", linkStyles) {
            navController.navigate(Destination.Profile(account.id, account.username))
        }) {
            append(account.username)
        }
    }

    if (mutualFollowersState.mutualFollowers.isNotEmpty()) {

        val listSize = mutualFollowersState.mutualFollowers.size

        val annotatedString = buildAnnotatedString {
            withStyle(style = normalStyle) {
                append(stringResource(Res.string.followed_by) + " ")
                val firstFollower = mutualFollowersState.mutualFollowers.first()
                appendAccount(firstFollower)

                if (listSize == 2) {
                    val secondFollower = mutualFollowersState.mutualFollowers[1]

                    append(" " + stringResource(Res.string.and) + " ")
                    appendAccount(secondFollower)
                }
                if (listSize > 2) {
                    val secondFollower = mutualFollowersState.mutualFollowers[1]

                    append(", ")
                    appendAccount(secondFollower)
                }

                if (listSize == 3) {
                    val thirdFollower = mutualFollowersState.mutualFollowers[2]

                    append(" " + stringResource(Res.string.and) + " ")
                    appendAccount(thirdFollower)
                }
                if (listSize > 3) {
                    val thirdFollower = mutualFollowersState.mutualFollowers[2]

                    append(", ")
                    appendAccount(thirdFollower)
                    append(" " + stringResource(Res.string.and) + " ")

                    withLink(LinkAnnotation.Clickable("others", linkStyles) { showBottomSheet = true }) {
                        append((listSize - 3).toString())
                        if (listSize == 4) {
                            append(" " + stringResource(Res.string.other))
                        } else {
                            append(" " + stringResource(Res.string.others))
                        }
                    }
                }

            }


        }

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
            Box {
                AsyncImage(
                    model = mutualFollowersState.mutualFollowers.first().avatar,
                    contentDescription = "",
                    modifier = Modifier.height(36.dp).width(36.dp).clip(CircleShape).border(
                        width = 2.dp,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.background
                    )
                )

                if (listSize > 1) {
                    Row {
                        Spacer(modifier = Modifier.width(18.dp))
                        AsyncImage(
                            model = mutualFollowersState.mutualFollowers[1].avatar,
                            contentDescription = "",
                            modifier = Modifier.height(36.dp).width(36.dp).clip(CircleShape).border(
                                width = 2.dp,
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.background
                            )
                        )
                    }
                }
                if (listSize > 2) {
                    Row {
                        Spacer(modifier = Modifier.width(36.dp))
                        AsyncImage(
                            model = mutualFollowersState.mutualFollowers[2].avatar,
                            contentDescription = "",
                            modifier = Modifier.height(36.dp).width(36.dp).clip(CircleShape).border(
                                width = 2.dp,
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.background
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Text(text = annotatedString, style = MaterialTheme.typography.bodyMedium)
        }

        if (showBottomSheet) {
            ModalBottomSheet(
                onDismissRequest = {
                    showBottomSheet = false
                }, sheetState = sheetState
            ) {
                val lazyListState = rememberLazyListState()

                LazyColumn(state = lazyListState, contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = 8.dp), content = {

                    item {
                        Text(
                            text = stringResource(Res.string.mutual_followers),
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                        )
                    }

                    itemsIndexed(mutualFollowersState.mutualFollowers, key = { _, it ->
                        it.id
                    }) { index, account ->
                        AccountListItem(
                            account = account,
                            relationship = null,
                            navController = navController,
                            index = index,
                            count = mutualFollowersState.mutualFollowers.size,
                            colors = ListItemDefaults.segmentedColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        )
                    }

                })
            }
        }
    }
}