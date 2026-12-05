package com.bensalk.lgremote.tv

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress

/**
 * Turns the TV on by sending a "magic packet" to its network card.
 * The TV must have "Mobile TV On" / "Turn on via Wi-Fi" switched on.
 */
object WakeOnLan {

    fun parseMac(mac: String): ByteArray? {
        val hex = mac.filter { it.isLetterOrDigit() }
        if (hex.length != 12) return null
        return try {
            ByteArray(6) { i -> hex.substring(i * 2, i * 2 + 2).toInt(16).toByte() }
        } catch (ignored: NumberFormatException) {
            null
        }
    }

    /** Returns true if at least one packet was sent. */
    suspend fun wake(macs: List<String>, tvHost: String?): Boolean = withContext(Dispatchers.IO) {
        val packets = macs.mapNotNull { parseMac(it) }.map { mac ->
            ByteArray(6 + 16 * 6).also { data ->
                for (i in 0 until 6) data[i] = 0xFF.toByte()
                for (rep in 0 until 16) System.arraycopy(mac, 0, data, 6 + rep * 6, 6)
            }
        }
        if (packets.isEmpty()) return@withContext false

        val targets = mutableListOf("255.255.255.255")
        // The TV's own network broadcast address, e.g. 192.168.1.255
        tvHost?.split('.')?.takeIf { it.size == 4 }?.let { targets += "${it[0]}.${it[1]}.${it[2]}.255" }

        var sent = 0
        try {
            DatagramSocket().use { socket ->
                socket.broadcast = true
                repeat(3) {
                    for (target in targets) {
                        val address = try {
                            InetAddress.getByName(target)
                        } catch (ignored: Exception) {
                            null
                        } ?: continue
                        for (packet in packets) {
                            for (port in intArrayOf(9, 7)) {
                                try {
                                    socket.send(DatagramPacket(packet, packet.size, address, port))
                                    sent++
                                } catch (ignored: Exception) {
                                }
                            }
                        }
                    }
                    delay(100)
                }
            }
        } catch (ignored: Exception) {
        }
        sent > 0
    }
}
