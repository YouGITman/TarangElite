package com.tarang.elite.ui.cloud

import android.content.Intent
import android.net.Uri
import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tarang.elite.TarangApp
import com.tarang.elite.data.cloud.CloudBackup
import com.tarang.elite.data.cloud.CloudConfig
import com.tarang.elite.data.cloud.CloudResult
import com.tarang.elite.ui.components.IconTile
import com.tarang.elite.ui.components.SectionCard
import com.tarang.elite.ui.components.rememberFeedback
import com.tarang.elite.ui.theme.Cyan
import com.tarang.elite.ui.theme.Emerald
import com.tarang.elite.ui.theme.ScoreMid
import kotlinx.coroutines.launch

private enum class Confirm { RESTORE, REPLACE_CHOICE, SIGN_OUT }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloudScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as TarangApp
    val session = app.container.cloudSession
    val backup = app.container.cloudBackup
    val account by session.account.collectAsStateWithLifecycle()
    val status by backup.status.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val feedback = rememberFeedback()

    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var confirm by remember { mutableStateOf<Confirm?>(null) }

    fun runBackup(force: Boolean, overwrite: Boolean = false) {
        busy = true; message = null
        scope.launch {
            when (val r = backup.backup(force = force, overwrite = overwrite)) {
                is CloudResult.Ok -> feedback.success("Backed up. Safe in the cloud.")
                is CloudResult.Fail ->
                    if (r.message == CloudBackup.CLOUD_HAS_DATA) confirm = Confirm.REPLACE_CHOICE else message = r.message
            }
            busy = false
        }
    }

    fun runRestore() {
        busy = true; message = null
        scope.launch {
            when (val r = backup.restore()) {
                is CloudResult.Ok -> backup.restartApp()
                is CloudResult.Fail -> { message = r.message; busy = false }
            }
        }
    }

    when (confirm) {
        Confirm.RESTORE -> AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text("Restore from the cloud?") },
            text = { Text("Everything on this phone is replaced with your cloud backup, then Elite restarts. Your AI key stays as it is.") },
            confirmButton = { TextButton(onClick = { confirm = null; runRestore() }) { Text("Restore") } },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Cancel") } },
        )
        Confirm.REPLACE_CHOICE -> AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text("A backup already exists") },
            text = {
                Text(
                    "Your cloud account already holds Elite data. Restore it onto this phone (recommended for a new or reset phone), " +
                        "or replace it with what's on this phone.",
                )
            },
            confirmButton = { TextButton(onClick = { confirm = null; runRestore() }) { Text("Restore it") } },
            dismissButton = {
                TextButton(onClick = { confirm = null; runBackup(force = true, overwrite = true) }) {
                    Text("Replace with this phone", color = MaterialTheme.colorScheme.error)
                }
            },
        )
        Confirm.SIGN_OUT -> AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text("Sign out?") },
            text = { Text("Automatic backups stop. Your cloud copy and this phone's data are both kept.") },
            confirmButton = { TextButton(onClick = { confirm = null; session.signOut() }) { Text("Sign out") } },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Cancel") } },
        )
        null -> Unit
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Cloud backup") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val acc = account
            if (acc == null) {
                item { SignInCard(busy = busy, onBusy = { busy = it }, onMessage = { message = it }, afterSignIn = { runBackup(force = true) }) }
            } else {
                item {
                    SectionCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val ok = status.lastError == null && status.lastBackupAt > 0
                            IconTile(
                                if (ok) Icons.Rounded.CloudDone else if (status.lastError != null) Icons.Rounded.CloudOff else Icons.Rounded.CloudSync,
                                if (ok) Emerald else if (status.lastError != null) ScoreMid else Cyan,
                                size = 40,
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    if (status.lastBackupAt > 0) "Backed up " + ago(status.lastBackupAt) else "Not backed up yet",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(acc.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (busy || status.running) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                        }
                        if (status.records > 0) {
                            Text(
                                "${status.records} records · checked ${ago(status.lastCheckedAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 10.dp),
                            )
                        }
                        status.lastError?.takeIf { it != CloudBackup.CLOUD_HAS_DATA }?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = ScoreMid, modifier = Modifier.padding(top = 6.dp))
                        }
                        Text(
                            "Backs up automatically a couple of minutes after you leave the app, and every 6 hours. Only changes are uploaded.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 10.dp),
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(onClick = { runBackup(force = true) }, enabled = !busy, modifier = Modifier.fillMaxWidth().height(50.dp)) {
                            Text("Back up now")
                        }
                    }
                }
                item {
                    SectionCard {
                        Text("Online portal", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "See your dashboard, food diary, workouts and trends on any computer. Sign in with the same email and password.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                        FilledTonalButton(
                            onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(CloudConfig.PORTAL))) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open portal")
                        }
                        Text(
                            CloudConfig.PORTAL.removePrefix("https://"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
                item {
                    SectionCard {
                        Text("New or reset phone?", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Restore brings back your food diary, workouts, body readings, check-ins, programme, profile and settings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(onClick = { confirm = Confirm.RESTORE }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                            Text("Restore from cloud")
                        }
                    }
                }
                item {
                    TextButton(onClick = { confirm = Confirm.SIGN_OUT }, modifier = Modifier.fillMaxWidth()) { Text("Sign out") }
                }
            }
            message?.let { m ->
                item { Text(m, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
            }
            item {
                Text(
                    "Stored in your private Supabase database in London (UK). Only your login can read it. The AI key never leaves the phone.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SignInCard(busy: Boolean, onBusy: (Boolean) -> Unit, onMessage: (String?) -> Unit, afterSignIn: () -> Unit) {
    val app = LocalContext.current.applicationContext as TarangApp
    val session = app.container.cloudSession
    val scope = rememberCoroutineScope()
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var show by remember { mutableStateOf(false) }
    var info by remember { mutableStateOf<String?>(null) }
    val valid = email.contains('@') && password.length >= 8

    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(Icons.Rounded.CloudSync, Cyan, size = 40)
            Spacer(Modifier.width(12.dp))
            Column {
                Text("Back up to the cloud", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Keeps everything safe if you change phone, and powers the online portal.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = password, onValueChange = { password = it }, label = { Text("Password (8+ characters)") }, singleLine = true,
            visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            trailingIcon = {
                IconButton(onClick = { show = !show }) {
                    Icon(if (show) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, contentDescription = "Show password")
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        info?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = Emerald, modifier = Modifier.padding(top = 8.dp))
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    onBusy(true); onMessage(null); info = null
                    scope.launch {
                        when (val r = session.signIn(email, password)) {
                            is CloudResult.Ok -> { password = ""; onBusy(false); afterSignIn() }
                            is CloudResult.Fail -> { onMessage(r.message); onBusy(false) }
                        }
                    }
                },
                enabled = valid && !busy,
                modifier = Modifier.weight(1f).height(50.dp),
            ) { Text("Sign in") }
            OutlinedButton(
                onClick = {
                    onBusy(true); onMessage(null); info = null
                    scope.launch {
                        val r = session.signUp(email, password)
                        onBusy(false)
                        when (r) {
                            is CloudResult.Ok ->
                                if (r.value) info = "Check your inbox and tap the confirmation link, then come back and Sign in."
                                else afterSignIn()
                            is CloudResult.Fail -> onMessage(r.message)
                        }
                    }
                },
                enabled = valid && !busy,
                modifier = Modifier.weight(1f).height(50.dp),
            ) { Text("Create account") }
        }
    }
}

private fun ago(millis: Long): String =
    if (millis <= 0) "never"
    else DateUtils.getRelativeTimeSpanString(millis, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString().lowercase()
