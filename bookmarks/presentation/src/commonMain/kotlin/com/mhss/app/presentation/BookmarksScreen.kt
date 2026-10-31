@file:OptIn(ExperimentalLayoutApi::class)

package com.mhss.app.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.mhss.app.preferences.domain.model.SortOrder
import com.mhss.app.preferences.domain.model.SortType
import com.mhss.app.ui.ItemView
import com.mhss.app.ui.Res
import com.mhss.app.ui.add_bookmark
import com.mhss.app.ui.bookmarks
import com.mhss.app.ui.bookmarks_img
import com.mhss.app.ui.components.PagingLoadState
import com.mhss.app.ui.components.PagingPlaceholder
import com.mhss.app.ui.components.common.CollectionSearchBar
import com.mhss.app.ui.components.common.LiquidFloatingActionButton
import com.mhss.app.ui.components.common.MyBrainAppBar
import com.mhss.app.ui.components.isEmpty
import com.mhss.app.ui.ic_add
import com.mhss.app.ui.invalid_url
import com.mhss.app.ui.navigation.Navigator
import com.mhss.app.ui.navigation.Screen
import com.mhss.app.ui.no_bookmarks_message
import com.mhss.app.ui.order_by
import com.mhss.app.ui.search_bookmarks
import com.mhss.app.ui.snackbar.showSnackbar
import com.mhss.app.ui.titleRes
import com.mhss.app.ui.view_as
import io.github.fletchmckee.liquid.rememberLiquidState
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.stringResource as cmpStringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun BookmarksScreen(
    navigator: Navigator,
    viewModel: BookmarksViewModel = koinViewModel()
) {
    val bookmarks = viewModel.bookmarks.collectAsLazyPagingItems()
    val uiState = viewModel.uiState
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var orderSettingsVisible by remember { mutableStateOf(false) }
    val liquidState = rememberLiquidState()
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState)},
        topBar = {
            MyBrainAppBar(
                title = stringResource(Res.string.bookmarks),
                onNavigateBack = navigator::goBack
            )
        },
        floatingActionButton = {
            LiquidFloatingActionButton(
                onClick = {
                    navigator.navigate(
                        Screen.BookmarkDetailScreen()
                    )
                },
                iconPainter = painterResource(Res.drawable.ic_add),
                contentDescription = stringResource(Res.string.add_bookmark),
                liquidState = liquidState
            )
        },
    ) { paddingValues ->
        if (bookmarks.isEmpty)
            NoBookmarksMessage()
        Column(Modifier.fillMaxSize().padding(paddingValues)) {
            CollectionSearchBar(
                label = stringResource(Res.string.search_bookmarks),
                filtersVisible = orderSettingsVisible,
                liquidState = liquidState,
                isScrolling = if (uiState.bookmarksView == ItemView.LIST) {
                    listState.isScrollInProgress
                } else {
                    gridState.isScrollInProgress
                },
                onSearchClick = { navigator.navigate(Screen.BookmarkSearchScreen) },
                onFiltersClick = { orderSettingsVisible = !orderSettingsVisible },
                modifier = Modifier.fillMaxSize()
            ) { barTopPadding ->
                val listTopPadding = if (orderSettingsVisible) 0.dp else barTopPadding
                Column(Modifier.fillMaxSize()) {
                    AnimatedVisibility(visible = orderSettingsVisible) {
                        Box(Modifier.padding(top = barTopPadding)) {
                            BookmarksSettingsSection(
                                uiState.bookmarksSortOrder,
                                uiState.bookmarksView,
                                onOrderChange = {
                                    viewModel.onEvent(BookmarkEvent.UpdateOrder(it))
                                },
                                onViewChange = {
                                    viewModel.onEvent(BookmarkEvent.UpdateView(it))
                                }
                            )
                        }
                    }
                    Box(
                        Modifier.padding(top = if (bookmarks.itemCount == 0 && !bookmarks.isEmpty && !orderSettingsVisible) barTopPadding else 0.dp)
                    ) {
                        PagingLoadState(bookmarks)
                    }
                    if (uiState.bookmarksView == ItemView.LIST) {
                        LazyColumn(
                            state = listState,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = listTopPadding + 8.dp, bottom = 96.dp)
                        ) {
                            items(bookmarks.itemCount, key = bookmarks.itemKey { it.id }) { index ->
                                bookmarks[index]?.let { bookmark ->
                                    BookmarkItem(
                                        bookmark = bookmark,
                                        onClick = {
                                            navigator.navigate(
                                                Screen.BookmarkDetailScreen(
                                                    bookmarkId = bookmark.id
                                                )
                                            )
                                        },
                                        onInvalidUrl = {
                                            scope.launch {
                                                snackbarHostState.showSnackbar(Res.string.invalid_url)
                                            }
                                        },
                                        modifier = Modifier.animateItem()
                                    )
                                } ?: PagingPlaceholder()
                            }
                        }
                    } else {
                        LazyVerticalGrid(
                            state = gridState,
                            columns = GridCells.Adaptive(150.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = listTopPadding + 8.dp, bottom = 96.dp)
                        ) {
                            items(bookmarks.itemCount, key = bookmarks.itemKey { it.id }) { index ->
                                bookmarks[index]?.let { bookmark ->
                                    key(bookmark.id) {
                                        BookmarkItem(
                                            bookmark = bookmark,
                                            onClick = {
                                                navigator.navigate(
                                                    Screen.BookmarkDetailScreen(
                                                        bookmarkId = bookmark.id
                                                    )
                                                )
                                            },
                                            onInvalidUrl = {
                                                scope.launch {
                                                    snackbarHostState.showSnackbar(Res.string.invalid_url)
                                                }
                                            },
                                            modifier = Modifier
                                                .animateItem()
                                                .heightIn(min = 220.dp)
                                        )
                                    }
                                } ?: PagingPlaceholder()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BookmarksSettingsSection(
    sortOrder: SortOrder,
    view: ItemView,
    onOrderChange: (SortOrder) -> Unit,
    onViewChange: (ItemView) -> Unit
) {
    val sortOrders = remember {
        listOf(
            SortOrder.DateModified(),
            SortOrder.DateCreated(),
            SortOrder.Alphabetical()
        )
    }
    val sortTypes = remember {
        listOf(
            SortType.ASC,
            SortType.DESC
        )
    }
    val views = remember {
        listOf(
            ItemView.LIST,
            ItemView.GRID
        )
    }
    Column(
        Modifier.background(color = MaterialTheme.colorScheme.background)
    ) {
        Text(
            text = stringResource(Res.string.order_by),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(start = 8.dp)
        )
        FlowRow(
            modifier = Modifier.padding(end = 8.dp)
        ) {
            sortOrders.forEach {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = sortOrder::class == it::class,
                        onClick = {
                            if (sortOrder != it)
                                onOrderChange(
                                    it.copyOrder(sortType = sortOrder.sortType)
                                )
                        }
                    )
                    Text(text = cmpStringResource(it.titleRes), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        HorizontalDivider()
        FlowRow {
            sortTypes.forEach {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = sortOrder.sortType == it,
                        onClick = {
                            if (sortOrder != it)
                                onOrderChange(
                                    sortOrder.copyOrder(it)
                                )
                        }
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = cmpStringResource(it.titleRes), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        HorizontalDivider()
        Text(
            text = stringResource(Res.string.view_as),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(start = 8.dp, top = 8.dp)
        )
        FlowRow {
            views.forEach {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = view.title == it.title,
                        onClick = {
                            if (view.title != it.title)
                                onViewChange(
                                    it
                                )
                        }
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = cmpStringResource(it.title), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
fun NoBookmarksMessage() {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(Res.string.no_bookmarks_message),
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(12.dp))
        Image(
            modifier = Modifier.size(125.dp),
            painter = painterResource(Res.drawable.bookmarks_img),
            contentDescription = stringResource(Res.string.no_bookmarks_message),
            alpha = 0.7f
        )
    }
}
