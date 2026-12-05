package com.bensalk.lgremote.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bensalk.lgremote.tv.TvManager
import com.bensalk.lgremote.ui.components.IconKey
import com.bensalk.lgremote.ui.theme.Lg

/** The TV's channel list (needs an aerial or cable on the TV). */
@Composable
fun ChannelsScreen() {
    val state by TvManager.state.collectAsState()
    var query by remember { mutableStateOf("") }
    val favourites = remember { mutableStateSetOf<String>().also { it.addAll(TvManager.favouriteChannels()) } }

    LaunchedEffect(state.connected) {
        if (state.connected && !state.channelsLoaded) TvManager.loadChannels()
    }

    val channels = state.channels.filter {
        query.isBlank() || it.name.contains(query.trim(), ignoreCase = true) || it.number.startsWith(query.trim())
    }
    val favChannels = if (query.isBlank()) state.channels.filter { it.id in favourites } else emptyList()

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        item {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconKey(Icons.Filled.KeyboardArrowDown, "Channel down", { TvManager.channelDown() }, size = 48.dp, repeat = true)
                    Spacer(Modifier.width(10.dp))
                    IconKey(Icons.Filled.KeyboardArrowUp, "Channel up", { TvManager.channelUp() }, size = 48.dp, repeat = true)
                    Spacer(Modifier.width(14.dp))
                    Text("Channels", color = Lg.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { TvManager.loadChannels() }) {
                        Icon(Icons.Filled.Refresh, "Reload channels", tint = Lg.Dim)
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search by name or number") },
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                when {
                    !state.connected -> Hint("Connect to your TV to see its channels.")
                    !state.channelsLoaded -> Hint("Loading channels…")
                    state.channelsError != null -> Hint(state.channelsError!!)
                    state.channels.isEmpty() -> Hint("No channels found on the TV.")
                }
            }
        }
        if (favChannels.isNotEmpty()) {
            item {
                Text("Favourites", color = Lg.Accent, fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 2.dp))
            }
            items(favChannels, key = { "fav_" + it.id }) { channel ->
                ChannelRow(channel, channel.id == state.currentChannelId, true) {
                    val nowFav = TvManager.toggleFavouriteChannel(channel.id)
                    if (nowFav) favourites.add(channel.id) else favourites.remove(channel.id)
                }
            }
            item { Text("All channels", color = Lg.Accent, fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)) }
        }
        items(channels, key = { "ch_" + it.id }) { channel ->
            ChannelRow(channel, channel.id == state.currentChannelId, channel.id in favourites) {
                val nowFav = TvManager.toggleFavouriteChannel(channel.id)
                if (nowFav) favourites.add(channel.id) else favourites.remove(channel.id)
            }
        }
    }
}

@Composable
private fun ChannelRow(channel: com.bensalk.lgremote.tv.TvChannel, current: Boolean, fav: Boolean, onToggleFav: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(if (current) Lg.Key else Lg.Surface, RoundedCornerShape(14.dp))
            .clickable { TvManager.openChannel(channel) }
            .padding(start = 16.dp, top = 14.dp, bottom = 14.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(channel.number, color = if (current) Lg.Accent else Lg.Dim, fontSize = 15.sp,
            fontWeight = FontWeight.Bold, modifier = Modifier.width(64.dp))
        Text(channel.name, color = Lg.Text, fontSize = 15.sp, maxLines = 1,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (current) Text("Watching", color = Lg.Accent, fontSize = 12.sp)
        IconButton(onClick = onToggleFav) {
            Icon(
                if (fav) Icons.Filled.Star else Icons.Outlined.StarOutline,
                "Favourite",
                tint = if (fav) Lg.Amber else Lg.Faint,
            )
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, color = Lg.Dim, fontSize = 14.sp, modifier = Modifier.padding(vertical = 16.dp))
}
