package com.mhss.app.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.mhss.app.ui.ItemView
import com.mhss.app.ui.Res
import com.mhss.app.ui.components.PagingLoadState
import com.mhss.app.ui.components.common.SearchResultsLayout
import com.mhss.app.ui.components.PagingPlaceholder
import com.mhss.app.ui.invalid_url
import com.mhss.app.ui.navigation.Navigator
import com.mhss.app.ui.navigation.Screen
import com.mhss.app.ui.search_bookmarks
import com.mhss.app.ui.snackbar.LocalisedSnackbarHost
import com.mhss.app.ui.snackbar.showSnackbar
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun BookmarkSearchScreen(
    navigator: Navigator,
    viewModel: BookmarksViewModel = koinViewModel()
) {
    val bookmarks = viewModel.searchResults.collectAsLazyPagingItems()
    val state = viewModel.uiState
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    Scaffold(
        snackbarHost = { LocalisedSnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        var query by rememberSaveable { mutableStateOf("") }
        LaunchedEffect(query) { viewModel.onEvent(BookmarkEvent.SearchBookmarks(query)) }
        SearchResultsLayout(
            query = query,
            onQueryChange = { query = it },
            placeholder = stringResource(Res.string.search_bookmarks),
            modifier = Modifier.fillMaxSize().padding(paddingValues)
        ) { topPadding ->
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.padding(top = if (bookmarks.itemCount == 0) topPadding else 0.dp)) {
                    PagingLoadState(bookmarks)
                }
                if (state.bookmarksView == ItemView.LIST) {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = topPadding + 12.dp, bottom = 12.dp)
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
                                    }
                                )
                            } ?: PagingPlaceholder()
                        }
                    }
                } else {
                    LazyVerticalStaggeredGrid(
                        columns = StaggeredGridCells.Adaptive(150.dp),
                        verticalItemSpacing = 12.dp,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = topPadding + 12.dp, bottom = 12.dp)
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
                                        modifier = Modifier.animateItem()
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
