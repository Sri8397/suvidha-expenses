package com.just_sri.suvidha.expenses.ui.screens

import androidx.compose.ui.Modifier
import com.just_sri.suvidha.expenses.ui.components.HelpText
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.*
import com.just_sri.suvidha.expenses.data.RelaySettings
import com.just_sri.suvidha.expenses.ui.AppViewModel
import com.just_sri.suvidha.expenses.ui.components.ConfirmDialog
import com.just_sri.suvidha.expenses.ui.components.InputField
import com.just_sri.suvidha.expenses.ui.components.LedgerRow
import com.just_sri.suvidha.expenses.ui.components.PageColumn
import com.just_sri.suvidha.expenses.ui.components.PageHeader
import com.just_sri.suvidha.expenses.ui.components.PageList
import com.just_sri.suvidha.expenses.ui.components.Panel
import com.just_sri.suvidha.expenses.ui.components.SecondaryButton
import com.just_sri.suvidha.expenses.ui.theme.Danger
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

@Composable
internal fun RelaysScreen(model: AppViewModel, back: () -> Unit) {
    var newRelay by rememberSaveable { mutableStateOf("") }
    var testing by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<Map<String, Long?>>(emptyMap()) }
    var confirmReset by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun runTest() {
        if (testing) return
        testing = true
        results = emptyMap()
        scope.launch {
            try {
                results = coroutineScope { model.relays.map { url -> async { url to model.probeRelay(url) } }.awaitAll().toMap() }
            } finally { testing = false }
        }
    }
    fun addRelay() {
        if (adding) return
        val url: String? = RelaySettings.normalize(newRelay)
        if (url == null || url in model.relays || model.relays.size >= RelaySettings.MAX_RELAYS) {
            model.addRelay(newRelay)?.let { model.message = it }
            return
        }
        adding = true
        scope.launch {
            try {
                val latency: Long? = model.probeRelay(url)
                if (latency == null) {
                    model.message = "Couldn't reach $url. Check the address and try again."
                    return@launch
                }
                val addError: String? = model.addRelay(url)
                if (addError == null) { newRelay = ""; results = mapOf(url to latency) } else model.message = addError
            } finally { adding = false }
        }
    }
    PageColumn {
        PageHeader("Relay servers", back)
        PageList {
            item { HelpText("Relays carry encrypted messages and can't read them. Friends need one relay in common.") }
            item { Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                InputField(newRelay, { newRelay = it.take(200) }, "wss://relay.example.com", modifier = Modifier.weight(1f))
                TextButton({ addRelay() }, enabled = !adding && newRelay.isNotBlank()) { Text(if (adding) "Checking…" else "Add") }
            } }
            item { Panel { model.relays.forEachIndexed { i, url ->
                val probed = url in results
                val latency: Long? = results[url]
                val status: String = when {
                    testing -> "Testing…"
                    !probed -> if (url in RelaySettings.DEFAULT_URLS) "Default" else "Custom"
                    latency == null -> "Not reachable"
                    else -> "Reachable · $latency ms"
                }
                LedgerRow(url, status, avatar = false, divider = i < model.relays.lastIndex,
                    trailing = { TextButton({ model.removeRelay(url)?.let { model.message = it }; results = results - url }) { Text("Remove", color = Danger, fontSize = 12.sp) } })
            } } }
            item { SecondaryButton(if (testing) "Testing…" else "Test connections", { runTest() }, enabled = !testing) }
            if (model.relaysCustomized) item { TextButton({ confirmReset = true }) { Text("Restore default relays") } }
        }
    }
    if (confirmReset) ConfirmDialog("Restore default relays?", "Your custom relays are replaced.", "Restore", { confirmReset = false }, {
        model.resetRelays(); results = emptyMap(); confirmReset = false
    })
}
