package com.mhss.app.presentation

import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.mhss.app.ui.components.PagingLoadState
import com.mhss.app.ui.components.common.SearchResultsLayout
import com.mhss.app.ui.components.PagingPlaceholder

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.mhss.app.ui.Res
import com.mhss.app.ui.navigation.Screen
import com.mhss.app.ui.search_diary
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun DiarySearchScreen(
    navController: NavHostController,
    viewModel: DiaryViewModel = koinViewModel()
) {
    val entries = viewModel.searchResults.collectAsLazyPagingItems()
    var query by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(query) { viewModel.onEvent(DiaryEvent.SearchEntries(query)) }
    SearchResultsLayout(
        query = query,
        onQueryChange = { query = it },
        placeholder = stringResource(Res.string.search_diary),
        modifier = Modifier.fillMaxSize().padding(WindowInsets.statusBars.asPaddingValues())
    ) { topPadding ->
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.padding(top = if (entries.itemCount == 0) topPadding else 0.dp)) {
                PagingLoadState(entries)
            }
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = topPadding + 12.dp, bottom = 12.dp)
            ) {
                items(entries.itemCount, key = entries.itemKey { it.id }) { index ->
                    entries[index]?.let { entry ->
                        DiaryEntryItem(
                            entry = entry,
                            onClick = {
                                navController.navigate(
                                    Screen.DiaryDetailScreen(
                                        entry.id
                                    )
                                )
                            }
                        )
                    } ?: PagingPlaceholder()
                }
            }
        }
    }
}