package com.bensalk.lgremote.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bensalk.lgremote.tv.ConnState
import com.bensalk.lgremote.tv.FoundTv
import com.bensalk.lgremote.tv.TvDiscovery
import com.bensalk.lgremote.tv.TvManager
import com.bensalk.lgremote.ui.theme.Lg

/** Finds TVs on the Wi-Fi and connects to one. */
@Composable
fun ConnectScreen(onBack: (() -> Unit)?) {
    val context = LocalContext.current
    val state by TvManager.state.collectAsState()
    var found by remember { mutableStateOf<List<FoundTv>>(emptyList()) }
    var scanning by remember { mutableStateOf(false) }
    var scanRound by remember { mutableIntStateOf(0) }
    var manualIp by remember { mutableStateOf(state.host ?: "") }
    val saved = remember(state.conn) { TvManager.savedTvs() }

    LaunchedEffect(scanRound) {
        scanning = true
        found = TvDiscovery.discover(context)
        scanning = false
    }

    val busy = state.conn == ConnState.CONNECTING || state.conn == ConnState.PAIRING

    Column(
        Modifier
            .fillMaxSize()
            .background(Lg.Bg)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Lg.Text)
                }
                Spacer(Modifier.width(4.dp))
            }
            Text("Connect your LG TV", color = Lg.Text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "Your phone and TV must be on the same Wi-Fi. Switch the TV on first.",
            color = Lg.Dim,
            fontSize = 14.sp,
        )

        if (busy || state.conn == ConnState.FAILED) {
            Spacer(Modifier.height(16.dp))
            StatusCard(
                text = when (state.conn) {
                    ConnState.CONNECTING -> "Connecting to ${state.tvName ?: state.host}…"
                    ConnState.PAIRING -> "Look at your TV and choose Allow / Accept"
                    else -> state.message ?: "Couldn't connect"
                },
                busy = busy,
                error = state.conn == ConnState.FAILED,
            )
        }

        Spacer(Modifier.height(24.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("TVs on your Wi-Fi", color = Lg.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            if (scanning) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = Lg.Accent)
            } else {
                IconButton(onClick = { scanRound++ }) {
                    Icon(Icons.Filled.Refresh, "Search again", tint = Lg.Dim)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        if (found.isEmpty() && !scanning) {
            Text(
                "No TV found yet. Make sure it's on, then tap refresh, or type its IP address below.",
                color = Lg.Dim,
                fontSize = 13.sp,
            )
        }
        found.forEach { tv ->
            TvRow(tv.name, tv.host, enabled = !busy) { TvManager.connect(tv.host, tv.name) }
        }

        val others = saved.filter { s -> found.none { it.host == s.host } }
        if (others.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            Text("Paired before", color = Lg.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            others.forEach { tv ->
                TvRow(tv.name, tv.host, enabled = !busy) { TvManager.connect(tv.host, tv.name) }
            }
        }

        Spacer(Modifier.height(24.dp))
        Text("Or type the TV's IP address", color = Lg.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(
            "On the TV: Settings → General → Network → Wi-Fi → Advanced settings.",
            color = Lg.Dim,
            fontSize = 12.sp,
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = manualIp,
                onValueChange = { manualIp = it.trim() },
                placeholder = { Text("192.168.1.37") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { if (manualIp.isNotBlank()) TvManager.connect(manualIp) }),
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(10.dp))
            Button(
                onClick = { TvManager.connect(manualIp) },
                enabled = manualIp.isNotBlank() && !busy,
                colors = ButtonDefaults.buttonColors(containerColor = Lg.Red),
                modifier = Modifier.height(56.dp),
            ) { Text("Connect") }
        }
        Spacer(Modifier.height(24.dp))
        Text(
            "Tip: if the TV has two Wi-Fi networks (2.4 GHz and 5 GHz), put the phone on the same one as the TV.",
            color = Lg.Faint,
            fontSize = 12.sp,
        )
    }
}

@Composable
private fun TvRow(name: String, host: String, enabled: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .background(Lg.Surface, RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(40.dp).background(Lg.Key, CircleShape),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Filled.Tv, null, tint = Lg.Text) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(name, color = Lg.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(host, color = Lg.Dim, fontSize = 12.sp)
        }
        Text("Connect", color = Lg.Accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun StatusCard(text: String, busy: Boolean, error: Boolean) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(if (error) Color3.ErrorBg else Lg.Surface, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (busy) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = Lg.Accent)
        Text(text, color = if (error) Color3.ErrorText else Lg.Text, fontSize = 14.sp)
    }
}

private object Color3 {
    val ErrorBg = androidx.compose.ui.graphics.Color(0xFF2D0E14)
    val ErrorText = androidx.compose.ui.graphics.Color(0xFFFF8A9B)
}
