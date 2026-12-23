package com.hermes.android.ui.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hermes.android.R
import com.hermes.android.ui.viewmodel.ChatConnectionState
import com.hermes.android.ui.viewmodel.ChatUiState
import com.hermes.android.ui.viewmodel.ModelPickerViewModel

/**
 * Gauge glyph for the composer's model button (Material "Speed" path; the app
 * ships only material-icons-core, so it is built here instead of adding the
 * multi-megabyte extended icon set for one glyph).
 */
private val GaugeIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "Gauge",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).addPath(
        pathData = addPathNodes(
            "M20.38,8.57l-1.23,1.85a8,8 0,0 1,-0.22 7.58L5.07,18A8,8 0,0 1,15.58 6.85l1.85,-1.23" +
                "A10,10 0,0 0,3.35 19a2,2 0,0 0,1.72 1h13.85a2,2 0,0 0,1.74 -1,10 10,0 0,0 -0.27,-10.44z" +
                "M10.59,15.41a2,2 0,0 0,2.83 0l5.66,-8.49 -8.49,5.66a2,2 0,0 0,0 2.83z",
        ),
        fill = SolidColor(Color.Black),
    ).build()
}

/**
 * The composer's model button: a gauge glyph, the running model's short name
 * and, when reasoning is on, its effort ("Sonnet · High"). The gauge alone
 * would read as "speed/effort" only, so the model name always rides with it:
 * the user sees what they are talking to without opening the sheet. No fill of
 * its own, secondary text colour, so it never outweighs the conversation.
 * Tap opens the model sheet (starred, providers, effort).
 */
@Composable
internal fun ComposerModelButton(activeModel: String?, reasoningLevel: String? = null, onClick: () -> Unit) {
    val modelLabel = activeModel?.takeIf { it.isNotBlank() }?.let(::shortModelName) ?: stringResource(R.string.model)
    val effortLabel = reasoningLevel?.takeIf { it.isNotBlank() && it != "none" }?.let { reasoningLevelLabel(it) }
    val label = if (effortLabel != null) "$modelLabel \u00B7 $effortLabel" else modelLabel
    val description = stringResource(R.string.change_model)
    Row(
        modifier = Modifier
            .widthIn(max = 200.dp)
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClickLabel = description, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = "$description: $label" }
            .padding(start = 8.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            GaugeIcon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
    }
}

/**
 * The chat's model picker wiring, kept out of ChatScreen: follows the open
 * chat's session.info, loads the catalogue when the sheet opens, and shows
 * switch notices, the confirm dialog and the sheet.
 */
@Composable
internal fun ChatModelPicker(
    viewModel: ModelPickerViewModel,
    chat: ChatUiState,
    showSheet: Boolean,
    snackbarHostState: SnackbarHostState,
    onReasoningLevelChange: (String) -> Unit,
    onDismissSheet: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(chat.sessionInfoSeq) {
        chat.sessionModel?.let { viewModel.onSessionModel(chat.activeSessionId, it, chat.sessionProvider) }
    }
    // The first fetch runs when the view model is built — on a cold start that is
    // before Hermes is up, so it fails and the sheet stays empty. Refetch once the
    // gateway is reachable, and when the chat's live session appears or changes
    // (its running model, not config.yaml's default, is what the sheet must show).
    val connected = chat.connectionState == ChatConnectionState.Connected
    LaunchedEffect(showSheet, chat.activeSessionId, connected) {
        if (showSheet || (connected && state.models.isEmpty() && !state.isLoading)) {
            viewModel.load(chat.activeSessionId)
        }
    }
    LaunchedEffect(state.notice) {
        state.notice?.let { notice ->
            // Clear AFTER showing: clearing changes this effect's key and would cancel the snackbar.
            snackbarHostState.showSnackbar(message = notice, duration = SnackbarDuration.Short)
            viewModel.clearNotice()
        }
    }

    state.confirm?.let { ModelSwitchConfirmDialog(it, viewModel::confirmSwitch, viewModel::dismissConfirm) }

    if (showSheet) {
        ModelPickerSheet(
            models = state.models,
            favorites = state.favorites,
            activeModel = state.activeModel,
            activeProvider = state.activeProvider,
            reasoningLevel = chat.reasoningLevel,
            isLoading = state.isLoading,
            onSelectModel = {
                viewModel.select(it, chat.activeSessionId, chat.activeSessionKey)
                onDismissSheet()
            },
            onToggleFavorite = viewModel::toggleFavorite,
            onReasoningLevelChange = onReasoningLevelChange,
            onDismiss = onDismissSheet,
        )
    }
}
