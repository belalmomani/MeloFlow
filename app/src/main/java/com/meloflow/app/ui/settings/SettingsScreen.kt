package com.meloflow.app.ui.settings

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.meloflow.app.R
import com.meloflow.app.ui.components.ConfirmDialog

private enum class PrivacyAction { WATCH_HISTORY, SEARCH_HISTORY, RECOMMENDATIONS }

@Composable
fun SettingsScreen(
    onEditPreferences: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    var pending by remember { mutableStateOf<PrivacyAction?>(null) }

    @Composable
    fun Row(labelRes: Int, onClick: () -> Unit) {
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 16.dp)
        )
    }

    // TODO(later): theme override, language, download quality default.
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text(stringResource(R.string.nav_settings), style = MaterialTheme.typography.headlineSmall)
        Row(R.string.settings_edit_prefs, onEditPreferences)
        Row(R.string.settings_clear_watch) { pending = PrivacyAction.WATCH_HISTORY }
        Row(R.string.settings_clear_search) { pending = PrivacyAction.SEARCH_HISTORY }
        Row(R.string.settings_reset_recs) { pending = PrivacyAction.RECOMMENDATIONS }
    }

    pending?.let { action ->
        ConfirmDialog(
            title = stringResource(R.string.settings_confirm_title),
            body = stringResource(R.string.settings_confirm_body),
            onConfirm = {
                when (action) {
                    PrivacyAction.WATCH_HISTORY -> viewModel.clearWatchHistory()
                    PrivacyAction.SEARCH_HISTORY -> viewModel.clearSearchHistory()
                    PrivacyAction.RECOMMENDATIONS -> viewModel.resetRecommendations()
                }
                Toast.makeText(context, R.string.settings_done, Toast.LENGTH_SHORT).show()
            },
            onDismiss = { pending = null }
        )
    }
}
