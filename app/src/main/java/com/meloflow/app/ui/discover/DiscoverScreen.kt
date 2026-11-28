package com.meloflow.app.ui.discover

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meloflow.app.R
import com.meloflow.app.domain.model.MediaItem
import com.meloflow.app.ui.components.MediaCardWithActions

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiscoverScreen(
    onPlay: (MediaItem, List<MediaItem>) -> Unit,
    viewModel: DiscoverViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isArabic = LocalConfiguration.current.locales[0].language == "ar"

    Column(Modifier.fillMaxSize()) {
        Text(
            stringResource(R.string.nav_discover),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(16.dp)
        )
        FlowRow(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            state.genres.forEach { genre ->
                FilterChip(
                    selected = genre.id == state.selectedId,
                    onClick = { viewModel.select(genre) },
                    label = { Text(if (isArabic) genre.labelAr else genre.labelEn) }
                )
            }
        }
        when (val results = state.results) {
            DiscoverResults.Idle -> Hint(R.string.discover_hint)
            DiscoverResults.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
            DiscoverResults.Error -> Column(
                Modifier.fillMaxWidth().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(stringResource(R.string.home_error), style = MaterialTheme.typography.bodyLarge)
                Button(onClick = viewModel::retry) { Text(stringResource(R.string.home_retry)) }
            }
            is DiscoverResults.Items -> if (results.items.isEmpty()) {
                Hint(R.string.search_no_results)
            } else {
                LazyColumn(Modifier.fillMaxSize().padding(top = 8.dp)) {
                    items(results.items, key = { it.id }) { item ->
                        MediaCardWithActions(item, onPlay = { onPlay(item, results.items) })
                    }
                }
            }
        }
    }
}

@Composable
private fun Hint(@androidx.annotation.StringRes res: Int) {
    Text(
        stringResource(res),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth().padding(24.dp)
    )
}
