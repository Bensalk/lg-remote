package com.bensalk.lgremote.tv

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * One live connection to one LG webOS TV.
 *
 * Main socket: JSON requests ("ssap://...") on wss://TV:3001, or ws://TV:3000 on older TVs.
 * Pointer socket: a second socket the TV hands out for buttons, pointer moves, clicks and scrolling.
 */
class TvConnection(private val http: OkHttpClient, val host: String) {

    private val ids = AtomicInteger(1)
    private val pending = ConcurrentHashMap<String, CompletableDeferred<JSONObject>>()
    private val subscriptions = ConcurrentHashMap<String, (JSONObject) -> Unit>()
    private val handshake = Channel<JSONObject>(Channel.UNLIMITED)
    private val pointerLock = Mutex()

    @Volatile private var main: WebSocket? = null
    @Volatile private var pointer: WebSocket? = null
    @Volatile private var closed = false

    @Volatile var isOpen: Boolean = false
        private set

    /** Called once if the TV drops the connection after it was set up. */
    @Volatile var onClosed: (() -> Unit)? = null

    var osVersion: String? = null
        private set

    // ---------------------------------------------------------------- connect

    /**
     * Opens the connection and pairs. Returns the client key to save.
     * [onPrompt] is called when the TV shows its "Allow this device?" prompt.
     */
    suspend fun connect(clientKey: String?, onPrompt: () -> Unit): String {
        val socket = openMain("wss://$host:3001")
            ?: openMain("ws://$host:3000")
            ?: throw IOException("Can't reach the TV at $host")
        main = socket
        isOpen = true

        // "hello" tells us the webOS version. Older TVs may not answer; that's fine.
        socket.send(
            JSONObject().put("id", Handshake.HELLO_ID).put("type", "hello")
                .put("payload", JSONObject()).toString(),
        )
        val hello = withTimeoutOrNull(4_000) { receiveHandshake(Handshake.HELLO_ID) }
        osVersion = hello?.optJSONObject("payload")?.optString("deviceOSReleaseVersion")
            ?.takeIf { it.isNotBlank() }

        var response = register(clientKey, signed = true)
        if (response.optString("type") == "error") {
            // Newer firmware rejects the signed manifest: try unsigned.
            response = register(clientKey, signed = false)
        }
        if (response.optString("type") == "error") {
            throw TvCommandException(response.optString("error").ifBlank { "The TV refused the connection" })
        }
        if (response.optString("type") == "response" &&
            response.optJSONObject("payload")?.optString("pairingType") == "PROMPT"
        ) {
            onPrompt()
            response = withTimeoutOrNull(120_000) { receiveHandshake(Handshake.REGISTER_ID) }
                ?: throw TvCommandException("No answer on the TV. Try again and press Allow.")
            if (response.optString("type") == "error") {
                throw TvCommandException("The TV did not allow this phone. Try again and press Allow.")
            }
        }
        val key = response.optJSONObject("payload")?.optString("client-key")
            ?.takeIf { it.isNotBlank() } ?: clientKey
        if (response.optString("type") != "registered" || key.isNullOrBlank()) {
            throw TvCommandException("Pairing failed. Try again.")
        }
        return key
    }

    private suspend fun register(clientKey: String?, signed: Boolean): JSONObject {
        val socket = main ?: throw IOException("Not connected")
        if (!socket.send(Handshake.registerMessage(clientKey, signed))) throw IOException("Connection lost")
        return withTimeoutOrNull(10_000) { receiveHandshake(Handshake.REGISTER_ID) }
            ?: throw TvCommandException("The TV didn't answer. Is it switched on?")
    }

    private suspend fun receiveHandshake(id: String): JSONObject {
        while (true) {
            val message = handshake.receive()
            if (message.optString("id") == id) return message
            // Some TVs answer "hello" without echoing the id.
            if (id == Handshake.HELLO_ID && message.optString("type") == "hello") return message
        }
    }

    private suspend fun openMain(url: String): WebSocket? {
        val opened = CompletableDeferred<WebSocket?>()
        val listener = object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                opened.complete(webSocket)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                if (webSocket === main) handleMessage(text)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                if (!opened.isCompleted) opened.complete(null)
                if (webSocket === main) dropped()
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
                if (webSocket === main) dropped()
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                if (webSocket === main) dropped()
            }
        }
        val socket = http.newWebSocket(Request.Builder().url(url).build(), listener)
        val result = withTimeoutOrNull(6_000) { opened.await() }
        if (result == null) socket.cancel()
        return result
    }

    private fun handleMessage(text: String) {
        val message = try {
            JSONObject(text)
        } catch (e: JSONException) {
            return
        }
        val id = message.optString("id")
        when {
            id == Handshake.HELLO_ID || id == Handshake.REGISTER_ID ||
                message.optString("type") == "hello" -> handshake.trySend(message)
            pending.containsKey(id) -> pending.remove(id)?.complete(message)
            subscriptions.containsKey(id) -> {
                if (message.optString("type") != "error") {
                    val payload = message.optJSONObject("payload") ?: return
                    try {
                        subscriptions[id]?.invoke(payload)
                    } catch (ignored: Exception) {
                        // A bad update must not break the connection.
                    }
                }
            }
        }
    }

    private fun dropped() {
        if (!isOpen && closed) return
        val wasOpen = isOpen
        isOpen = false
        failPending()
        handshake.close(IOException("Connection closed"))
        pointer?.cancel()
        pointer = null
        if (wasOpen && !closed) onClosed?.invoke()
    }

    private fun failPending() {
        val waiting = pending.values.toList()
        pending.clear()
        waiting.forEach { it.completeExceptionally(IOException("Connection closed")) }
    }

    fun close() {
        closed = true
        isOpen = false
        pointer?.close(1000, null)
        pointer = null
        main?.close(1000, "bye")
        main = null
        failPending()
        handshake.close()
        subscriptions.clear()
    }

    // ---------------------------------------------------------------- requests

    /** Sends a request and waits for the answer. Throws if the TV refuses. */
    suspend fun request(uri: String, payload: JSONObject? = null, timeoutMs: Long = 8_000): JSONObject {
        val socket = main?.takeIf { isOpen } ?: throw IOException("Not connected")
        val id = "req_${ids.getAndIncrement()}"
        val answer = CompletableDeferred<JSONObject>()
        pending[id] = answer
        val message = JSONObject().put("type", "request").put("id", id).put("uri", fullUri(uri))
        if (payload != null) message.put("payload", payload)
        if (!socket.send(message.toString())) {
            pending.remove(id)
            throw IOException("Connection lost")
        }
        val response = try {
            withTimeout(timeoutMs) { answer.await() }
        } finally {
            pending.remove(id)
        }
        if (response.optString("type") == "error") {
            throw TvCommandException(response.optString("error").ifBlank { "The TV refused that" })
        }
        val result = response.optJSONObject("payload") ?: JSONObject()
        if (result.has("returnValue") && !result.optBoolean("returnValue", true)) {
            throw TvCommandException(result.optString("errorText").ifBlank { "The TV refused that" })
        }
        return result
    }

    /** Asks the TV to send updates (volume, current app...) whenever they change. */
    fun subscribe(uri: String, payload: JSONObject? = null, onUpdate: (JSONObject) -> Unit) {
        val socket = main?.takeIf { isOpen } ?: return
        val id = "sub_${ids.getAndIncrement()}"
        subscriptions[id] = onUpdate
        val message = JSONObject().put("type", "subscribe").put("id", id).put("uri", fullUri(uri))
        if (payload != null) message.put("payload", payload)
        if (!socket.send(message.toString())) subscriptions.remove(id)
    }

    private fun fullUri(uri: String) = if (uri.contains("://")) uri else "ssap://$uri"

    // ---------------------------------------------------------------- pointer socket

    /** Opens the pointer/button socket if it isn't open yet. */
    suspend fun ensurePointer(): Boolean = pointerLock.withLock {
        if (pointer != null) return@withLock true
        val path = request("com.webos.service.networkinput/getPointerInputSocket")
            .optString("socketPath")
        if (path.isBlank()) return@withLock false
        val opened = CompletableDeferred<WebSocket?>()
        val socket = http.newWebSocket(
            Request.Builder().url(path).build(),
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    opened.complete(webSocket)
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    if (!opened.isCompleted) opened.complete(null)
                    if (pointer === webSocket) pointer = null
                }

                override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                    webSocket.close(1000, null)
                    if (pointer === webSocket) pointer = null
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    if (pointer === webSocket) pointer = null
                }
            },
        )
        val result = withTimeoutOrNull(5_000) { opened.await() }
        if (result == null) {
            socket.cancel()
            false
        } else {
            pointer = result
            true
        }
    }

    val pointerReady: Boolean get() = pointer != null

    /** Sends straight away if the pointer socket is open. Returns false if it isn't. */
    fun pointerSend(text: String): Boolean = pointer?.send(text) ?: false

    suspend fun button(name: String): Boolean {
        val text = "type:button\nname:$name\n\n"
        if (pointerSend(text)) return true
        return ensurePointer() && pointerSend(text)
    }
}
