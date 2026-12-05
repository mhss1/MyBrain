package com.mhss.app.ui.components.notes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import com.mhss.app.domain.model.Note
import com.mhss.app.ui.ItemView
import com.mhss.app.ui.Res
import com.mhss.app.ui.components.PagingLoadState
import com.mhss.app.ui.components.common.SearchResultsLayout
import com.mhss.app.ui.components.PagingPlaceholder
import com.mhss.app.ui.search_notes
import org.jetbrains.compose.resources.stringResource

@Composable
fun NoteSearchContent(
    notes: LazyPagingItems<Note>,
    modifier: Modifier = Modifier,
    onQueryChange: (String) -> Unit,
    onNoteClick: (Note) -> Unit,
    view: ItemView,
) {
    var query by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(query) { onQueryChange(query) }
    SearchResultsLayout(
        query = query,
        onQueryChange = { query = it },
        placeholder = stringResource(Res.string.search_notes),
        modifier = modifier
    ) { topPadding ->
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.padding(top = if (notes.itemCount == 0) topPadding else 0.dp)) {
                PagingLoadState(notes)
            }
            if (view == ItemView.LIST) {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = topPadding + 12.dp, bottom = 12.dp)
                ) {
                    items(notes.itemCount, key = notes.itemKey { it.id }) { index ->
                        notes[index]?.let { note ->
                            NoteCard(
                                note = note,
                                onClick = {
                                    onNoteClick(note)
                                }
                            )
                        } ?: PagingPlaceholder()
                    }
                }
            } else {
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Adaptive(150.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = topPadding + 12.dp, bottom = 12.dp)
                ) {
                    items(notes.itemCount, key = notes.itemKey { it.id }) { index ->
                        notes[index]?.let { note ->
                            key(note.id) {
                                NoteCard(
                                    note = note,
                                    onClick = {
                                        onNoteClick(note)
                                    },
                                    modifier = Modifier.padding(bottom = 12.dp)
                                )
                            }
                        } ?: PagingPlaceholder(Modifier.padding(bottom = 12.dp))
                    }
                }
            }
        }
    }
}