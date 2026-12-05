package com.bensalk.lgremote.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bensalk.lgremote.tv.TvManager
import com.bensalk.lgremote.ui.components.LocalHaptics
import com.bensalk.lgremote.ui.components.TvIcon
import com.bensalk.lgremote.ui.components.tick
import com.bensalk.lgremote.ui.theme.Lg

/** Inputs and every app installed on the TV, with their real icons. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppsScreen() {
    val state by TvManager.state.collectAsState()
    val settings by TvManager.settings.collectAsState()
    val view = LocalView.current
    val haptics = LocalHaptics.current
    var query by remember { mutableStateOf("") }

    LaunchedEffect(state.connected) {
        if (state.connected && state.apps.isEmpty()) TvManager.refreshApps()
        if (state.connected && state.inputs.isEmpty()) TvManager.refreshInputs()
    }

    val apps = state.apps.filter { query.isBlank() || it.title.contains(query.trim(), ignoreCase = true) }
    val recentIds = remember(state.connected) { TvManager.recentApps() }
    val recentApps = remember(recentIds, state.apps) { recentIds.mapNotNull { id -> state.apps.find { it.id == id } } }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(88.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (recentApps.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text("Recent", color = Lg.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
            items(recentApps, key = { "recent_" + it.id }) { app ->
                Column(
                    Modifier
                        .combinedClickable(
                            onClick = { view.tick(haptics); TvManager.launch(app.id) },
                            onLongClick = { view.tick(haptics); TvManager.togglePin(app.id) },
                        )
                        .padding(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    TvIcon(app.icon, app.title, Modifier.size(72.dp))
                    Spacer(Modifier.height(6.dp))
                    Text(app.title, color = Lg.Text, fontSize = 12.sp, maxLines = 2,
                        overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                }
            }
        }

        if (state.inputs.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text("Inputs", color = Lg.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
            items(state.inputs, key = { "in_" + it.id }) { input ->
                Column(
                    Modifier
                        .background(Lg.Surface, RoundedCornerShape(16.dp))
                        .combinedClickable(onClick = {
                            view.tick(haptics)
                            TvManager.switchInput(input)
                        })
                        .padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    TvIcon(input.icon, input.label, Modifier.size(44.dp))
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(7.dp).background(if (input.connected) Lg.Green else Lg.Faint, CircleShape))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            input.label, color = Lg.Text, fontSize = 12.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Apps", color = Lg.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { TvManager.refreshApps() }) {
                        Icon(Icons.Filled.Refresh, "Reload apps", tint = Lg.Dim)
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search apps") },
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Tap to open on the TV. Long-press to pin it to the remote.",
                    color = Lg.Faint,
                    fontSize = 12.sp,
                )
            }
        }

        if (state.apps.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    if (state.connected) "Loading apps…" else "Connect to your TV to see its apps.",
                    color = Lg.Dim,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(vertical = 20.dp),
                )
            }
        }

        items(apps, key = { "app_" + it.id }) { app ->
            val pinned = app.id in settings.pinnedApps
            Column(
                Modifier
                    .combinedClickable(
                        onClick = {
                            view.tick(haptics)
                            TvManager.launch(app.id)
                        },
                        onLongClick = {
                            view.tick(haptics)
                            TvManager.togglePin(app.id)
                        },
                    )
                    .padding(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box {
                    TvIcon(app.icon, app.title, Modifier.size(72.dp))
                    if (pinned) {
                        Box(
                            Modifier
                                .align(Alignment.TopEnd)
                                .size(22.dp)
                                .background(Lg.Red, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.PushPin, "Pinned", tint = Lg.Text, modifier = Modifier.size(13.dp))
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    app.title,
                    color = Lg.Text,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
