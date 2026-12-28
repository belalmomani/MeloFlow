package com.meloflow.app.ui.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meloflow.app.R
import com.meloflow.app.domain.model.MediaItem
import com.meloflow.app.ui.components.MediaCardWithActions

@Composable
fun SearchScreen(
    onPlay: (MediaItem, List<MediaItem>) -> Unit,
    viewModel: SearchViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = state.query,
            onValueChange = viewModel::onQueryChange,
            placeholder = { Text(stringResource(R.string.search_hint)) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (state.query.isNotEmpty()) {
                    IconButton(onClick = { viewModel.onQueryChange("") }) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.search_clear_text))
                    }
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { viewModel.submit() }),
            modifier = Modifier.fillMaxWidth().padding(16.dp)
        )

        val results = state.results
        when {
            state.showSuggestions -> TermList(
                terms = state.suggestions,
                onClick = viewModel::onSuggestionClick,
                onRemove = null
            )
            results is SearchResultsState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                CircularProgressIndicator()
            }
            results is SearchResultsState.Results -> ResultsList(results, onPlay)
            else -> RecentSearches(state.recent, viewModel)
        }
    }
}

@Composable
private fun ResultsList(results: SearchResultsState.Results, onPlay: (MediaItem, List<MediaItem>) -> Unit) {
    LazyColumn(Modifier.fillMaxSize()) {
        if (results.fromSavedItemsOnly) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(stringResource(R.string.search_offline_note), style = MaterialTheme.typography.bodyMedium)
                        results.errorDetail?.let {
                            Text(it, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
        if (results.items.isEmpty()) {
            item {
                Text(
                    stringResource(R.string.search_no_results),
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(results.items, key = { it.id }) { item ->
                MediaCardWithActions(item, onPlay = { onPlay(item, results.items) })
            }
        }
    }
}

@Composable
private fun RecentSearches(recent: List<String>, viewModel: SearchViewModel) {
    if (recent.isEmpty()) {
        Text(
            stringResource(R.string.search_idle_hint),
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.search_recent), style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = viewModel::clearHistory) { Text(stringResource(R.string.search_clear_history)) }
        }
        TermList(terms = recent, onClick = viewModel::onSuggestionClick, onRemove = viewModel::removeRecent)
    }
}

@Composable
private fun TermList(terms: List<String>, onClick: (String) -> Unit, onRemove: ((String) -> Unit)?) {
    LazyColumn(Modifier.fillMaxWidth()) {
        items(terms, key = { it }) { term ->
            Row(
                Modifier.fillMaxWidth().clickable { onClick(term) }.padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start
            ) {
                Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(12.dp))
                Text(term, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                if (onRemove != null) {
                    IconButton(onClick = { onRemove(term) }) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_remove))
                    }
                }
            }
        }
    }
}
