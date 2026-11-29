package com.tarang.elite.ui.coach

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.tarang.elite.TarangApp
import com.tarang.elite.data.ai.AiResult
import com.tarang.elite.data.ai.ChatTurn
import com.tarang.elite.data.ai.ClaudeClient
import com.tarang.elite.data.ai.CoachContext
import com.tarang.elite.data.ai.KeyVault
import com.tarang.elite.ui.components.SectionCard
import com.tarang.elite.ui.components.appViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CoachState(
    val turns: List<ChatTurn> = emptyList(),
    val sending: Boolean = false,
    val error: String? = null,
    val keyStatus: String? = null,
)

class CoachViewModel(
    private val claude: ClaudeClient,
    private val vault: KeyVault,
    private val context: CoachContext,
    private val screen: String,
) : ViewModel() {

    private val _state = MutableStateFlow(CoachState())
    val state: StateFlow<CoachState> = _state.asStateFlow()
    val maskedKey: StateFlow<String?> = vault.masked
    val model: String get() = vault.model

    fun send(text: String) {
        val question = text.trim()
        if (question.isBlank() || _state.value.sending) return
        val turns = _state.value.turns + ChatTurn("user", question)
        _state.update { it.copy(turns = turns, sending = true, error = null) }
        viewModelScope.launch {
            // Rebuilt each time so answers use the latest food, Garmin and check-in data.
            val system = SYSTEM + "\n\n" + context.build(screen)
            when (val r = claude.send(system, turns)) {
                is AiResult.Ok -> _state.update { it.copy(turns = turns + ChatTurn("assistant", r.text), sending = false) }
                is AiResult.Fail -> _state.update { it.copy(sending = false, error = r.message) }
            }
        }
    }

    fun saveKey(key: String) {
        val k = key.trim()
        if (!k.startsWith("sk-ant-")) {
            _state.update { it.copy(keyStatus = "That doesn't look like an Anthropic key (they start with sk-ant-).") }
            return
        }
        vault.save(k)
        testKey()
    }

    fun testKey() {
        _state.update { it.copy(keyStatus = "Testing…") }
        viewModelScope.launch {
            val r = claude.send("Reply with the single word OK.", listOf(ChatTurn("user", "ping")), maxTokens = 5)
            _state.update {
                it.copy(keyStatus = if (r is AiResult.Ok) "Key works ✓" else (r as AiResult.Fail).message)
            }
        }
    }

    fun removeKey() {
        vault.clear()
        _state.update { it.copy(keyStatus = "Key removed from this phone.") }
    }

    fun setModel(id: String) {
        vault.model = id
    }

    fun clearChat() = _state.update { CoachState(keyStatus = it.keyStatus) }

    companion object {
        private val SYSTEM = """
            You are the personal health and fitness coach inside Tarang's own app. Write in UK English.
            Be direct and honest, not a cheerleader. Keep answers short and scannable: a one-line answer first,
            then a few bullets if needed. Use the user's data below and say plainly when something is missing.
            Training advice must fit his weekly plan, today's recovery score and his home kit.
            Nutrition advice should suit homemade Gujarati/Indian food and his salt limit (he's monitoring blood pressure).
            You are not a doctor: don't diagnose. For chest pain, fainting, a home BP average of 135/85 or higher,
            or anything worrying, tell him to contact his GP (or NHS 111 / 999 if urgent).
            Plain text only — no markdown headings or tables.
        """.trimIndent()
    }
}

private fun suggestions(screen: String): List<String> = when (screen) {
    "fuel" -> listOf("How's my salt today?", "What should I eat tonight to hit protein?", "Low-salt Gujarati dinner ideas")
    "train" -> listOf("Should I swap today to the home session?", "Make my Tuesday less leg-heavy", "Is my week balanced?")
    "progress" -> listOf("How was my last 2 weeks?", "Am I sleeping enough?", "What's my biggest lever right now?")
    "mind" -> listOf("Help me wind down tonight", "I'm stressed, what helps quickly?", "How's my mood trending?")
    else -> listOf("How hard should I train today?", "Why is my recovery where it is?", "What should I focus on today?")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CoachScreen(screen: String, onBack: () -> Unit) {
    val viewModel = appViewModel(key = "coach_$screen") { app: TarangApp ->
        CoachViewModel(app.container.claude, app.container.keyVault, app.container.coachContext, screen)
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val masked by viewModel.maskedKey.collectAsStateWithLifecycle()
    var input by rememberSaveable { mutableStateOf("") }
    var showSettings by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(state.turns.size, state.sending) {
        val count = state.turns.size + if (state.sending) 1 else 0
        if (count > 0) listState.animateScrollToItem(count - 1)
    }

    if (showSettings) {
        KeySettingsDialog(
            masked = masked,
            status = state.keyStatus,
            currentModel = viewModel.model,
            onSave = viewModel::saveKey,
            onTest = viewModel::testKey,
            onRemove = viewModel::removeKey,
            onModel = viewModel::setModel,
            onDismiss = { showSettings = false },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Coach")
                        Text("Knows your plan, food, Garmin & check-in", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") } },
                actions = {
                    if (state.turns.isNotEmpty()) TextButton(onClick = viewModel::clearChat) { Text("New") }
                    IconButton(onClick = { showSettings = true }) { Icon(Icons.Rounded.Key, contentDescription = "API key & model") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding(),
        ) {
            if (masked == null) {
                Box(Modifier.weight(1f).padding(18.dp)) {
                    KeySetup(status = state.keyStatus, onSave = viewModel::saveKey)
                }
                return@Column
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (state.turns.isEmpty()) {
                    item {
                        Text("Ask anything about your training, food, sleep or recovery.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(10.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            suggestions(screen).forEach { s -> AssistChip(onClick = { viewModel.send(s) }, label = { Text(s) }) }
                        }
                    }
                }
                items(state.turns) { t -> Bubble(t) }
                if (state.sending) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                            Text("  Thinking…", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                state.error?.let { e ->
                    item { Text(e, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("Ask your coach…") },
                    maxLines = 4,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = {
                        viewModel.send(input)
                        input = ""
                    },
                    enabled = input.isNotBlank() && !state.sending,
                ) { Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = MaterialTheme.colorScheme.primary) }
            }
        }
    }
}

@Composable
private fun Bubble(turn: ChatTurn) {
    val mine = turn.role == "user"
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = if (mine) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.widthIn(max = 320.dp),
        ) {
            SelectionContainer {
                Text(turn.text.replace("**", ""), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
            }
        }
    }
}

@Composable
private fun KeySetup(status: String?, onSave: (String) -> Unit) {
    var key by rememberSaveable { mutableStateOf("") }
    SectionCard(title = "Connect Claude", icon = Icons.Rounded.Key) {
        Text(
            "Paste an Anthropic API key once. It's encrypted with your phone's secure hardware storage and only ever shown as its last 4 characters.",
            style = MaterialTheme.typography.bodySmall,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "1. Go to console.anthropic.com → API keys → Create key\n2. Set a monthly spend limit under Billing → Limits\n3. Paste the key here",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = key,
            onValueChange = { key = it.trim() },
            label = { Text("sk-ant-…") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        Button(onClick = { onSave(key); key = "" }, enabled = key.length > 20, modifier = Modifier.fillMaxWidth()) { Text("Save key securely") }
        status?.let { Text(it, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp)) }
    }
}

@Composable
private fun KeySettingsDialog(
    masked: String?,
    status: String?,
    currentModel: String,
    onSave: (String) -> Unit,
    onTest: () -> Unit,
    onRemove: () -> Unit,
    onModel: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var newKey by rememberSaveable { mutableStateOf("") }
    var model by remember { mutableStateOf(currentModel) }
    var confirmRemove by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("AI settings") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Key: ${masked ?: "none saved"}", style = MaterialTheme.typography.titleSmall)
                if (masked != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onTest) { Text("Test") }
                        OutlinedButton(onClick = { confirmRemove = true }) { Text("Remove", color = MaterialTheme.colorScheme.error) }
                    }
                }
                if (confirmRemove) {
                    Text("Remove the key from this phone? You can paste a new one any time.", style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = { onRemove(); confirmRemove = false }) { Text("Yes, remove it", color = MaterialTheme.colorScheme.error) }
                }
                OutlinedTextField(
                    value = newKey,
                    onValueChange = { newKey = it.trim() },
                    label = { Text(if (masked == null) "Paste key" else "Replace with new key") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                )
                TextButton(onClick = { onSave(newKey); newKey = "" }, enabled = newKey.length > 20) { Text("Save key") }
                status?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                Text("Model", style = MaterialTheme.typography.titleSmall)
                KeyVault.MODELS.forEach { (id, label) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = model == id, onClick = { model = id; onModel(id) })
                        Text(label, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
    )
}
