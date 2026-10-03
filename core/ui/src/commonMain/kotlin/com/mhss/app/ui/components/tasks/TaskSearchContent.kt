package com.mhss.app.ui.components.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import com.mhss.app.domain.model.Task
import com.mhss.app.ui.Res
import com.mhss.app.ui.components.PagingLoadState
import com.mhss.app.ui.components.common.SearchResultsLayout
import com.mhss.app.ui.components.PagingPlaceholder
import com.mhss.app.ui.search_tasks
import org.jetbrains.compose.resources.stringResource

@Composable
fun TaskSearchContent(
    tasks: LazyPagingItems<Task>,
    modifier: Modifier = Modifier,
    onQueryChange: (String) -> Unit,
    onTaskClick: (Task) -> Unit,
    onCompleteTask: (Task) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(query) { onQueryChange(query) }
    SearchResultsLayout(
        query = query,
        onQueryChange = { query = it },
        placeholder = stringResource(Res.string.search_tasks),
        modifier = modifier
    ) { topPadding ->
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.padding(top = if (tasks.itemCount == 0) topPadding else 0.dp)) {
                PagingLoadState(tasks)
            }
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(top = topPadding + 8.dp, bottom = 12.dp)
            ) {
                items(tasks.itemCount, key = tasks.itemKey { it.id }) { index ->
                    tasks[index]?.let { task ->
                        TaskCard(
                            task = task,
                            onComplete = {
                                onCompleteTask(task)
                            },
                            onClick = {
                                onTaskClick(task)
                            },
                        )
                    } ?: PagingPlaceholder(Modifier.padding(horizontal = 8.dp))
                }
            }
        }
    }
}
