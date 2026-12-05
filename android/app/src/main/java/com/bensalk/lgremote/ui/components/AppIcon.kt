package com.bensalk.lgremote.ui.components

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bensalk.lgremote.tv.Http
import com.bensalk.lgremote.ui.theme.Lg
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request

/** Downloads app and input icons from the TV and keeps them in memory. */
object IconLoader {
    private val cache = LruCache<String, ImageBitmap>(120)

    fun cached(url: String): ImageBitmap? = cache.get(url)

    suspend fun load(url: String): ImageBitmap? = withContext(Dispatchers.IO) {
        cache.get(url)?.let { return@withContext it }
        // Some TVs serve icons only on the secure port.
        val candidates = mutableListOf(url)
        if (url.startsWith("http://") && url.contains(":3000/")) {
            candidates += url.replace("http://", "https://").replace(":3000/", ":3001/")
        }
        for (candidate in candidates) {
            val image = fetch(candidate)
            if (image != null) {
                cache.put(url, image)
                return@withContext image
            }
        }
        null
    }

    private fun fetch(url: String): ImageBitmap? = try {
        Http.fetchClient.newCall(Request.Builder().url(url).build()).execute().use { response ->
            val bytes = if (response.isSuccessful) response.body?.bytes() else null
            bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }?.asImageBitmap()
        }
    } catch (ignored: Exception) {
        null
    }
}

@Composable
fun TvIcon(url: String?, title: String, modifier: Modifier = Modifier) {
    val image by produceState(initialValue = url?.let { IconLoader.cached(it) }, url) {
        if (url != null && value == null) value = IconLoader.load(url)
    }
    val bitmap = image
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = modifier.clip(RoundedCornerShape(14.dp)),
        )
    } else {
        Box(
            modifier = modifier.clip(RoundedCornerShape(14.dp)).background(Lg.Key),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                title.take(1).uppercase(),
                color = Lg.Text,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
