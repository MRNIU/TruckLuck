// Copyright The TruckLuck Contributors

package com.mrniu.truckluck.content.lan

import com.mrniu.truckluck.core.Difficulty
import com.mrniu.truckluck.core.Options
import com.mrniu.truckluck.core.Rider
import com.mrniu.truckluck.core.Road
import com.mrniu.truckluck.core.Vehicle
import java.io.Closeable
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import kotlin.random.Random

internal const val VERSION = 0x544C0002
private const val TIMEOUT_MS = 5000
// 90 Hz 下约 110 ms。满窗时让房主暂停推进，不跳过判定帧。
private const val MAX_IN_FLIGHT = 10
internal const val ROOM_PORT = 41786

/** 只接受点分十进制的局域网地址。回环用于两个模拟器之间的端口转发。 */
internal fun localAddress(text: String): InetAddress? {
    val parts = text.split('.')
    if (parts.size != 4 || parts.any { it.length !in 1..3 || it.any { ch -> ch !in '0'..'9' } }) return null
    val bytes = parts.map { it.toInt().takeIf { n -> n in 0..255 }?.toByte() ?: return null }.toByteArray()
    return InetAddress.getByAddress(bytes).takeIf { it.isSiteLocalAddress || it.isLoopbackAddress }
}

internal sealed interface Notice {
    data class Listening(val address: String, val code: Int, val port: Int) : Notice
    data class Start(val options: Options, val seed: Int, val rival: Rider) : Notice
    data class Step(val delta: Int) : Notice
    data class Frame(val host: Int, val guest: Int, val ms: Int, val last: Boolean) : Notice
    data object Finished : Notice
    data object Disconnected : Notice
}

/**
 * 每个房间一条 TCP 连接。房主发送本帧判定前两人的车道和经过时间，客机回复一次换道或 0。
 * TCP 保序，房主独立收发，以有界队列将每次回复对应到最早未确认的帧。
 * 末帧须等客机主线程核对判定，房主再发出结算确认。
 */
internal class LanLink(
    private val options: Options,
    private val address: InetAddress? = null,
    private val code: Int = Random.nextInt(1000, 10_000),
    private val port: Int = ROOM_PORT,
    private val bindAddress: InetAddress? = null,
) : Closeable {
    val hosting = address == null
    private val notices = ArrayBlockingQueue<Notice>(32)
    private val frames = ArrayBlockingQueue<Notice.Frame>(2)
    private val steps = ArrayBlockingQueue<Int>(8)
    private val settled = CountDownLatch(1)
    @Volatile private var listener: ServerSocket? = null
    @Volatile private var peer: Socket? = null
    @Volatile private var closed = false

    fun poll(): Notice? = notices.poll()
    fun writable() = frames.remainingCapacity() > 0
    fun send(frame: Notice.Frame) = frames.add(frame)
    fun move(delta: Int) = steps.offer(delta)
    fun confirmResult() = settled.countDown()

    private val worker = thread(name = "TruckLuck-LAN", isDaemon = true) {
        try {
            val socket = if (hosting) listen() else connect()
            socket.use {
                it.soTimeout = TIMEOUT_MS
                it.tcpNoDelay = true
                val input = DataInputStream(it.getInputStream())
                val output = DataOutputStream(it.getOutputStream().buffered())
                if (hosting) host(input, output) else join(input, output)
            }
            notices.put(Notice.Finished)
        } catch (_: InterruptedException) {
            // 主线程离开房间。
        } catch (_: IOException) {
            disconnected()
        } catch (_: IllegalArgumentException) {
            disconnected()
        } catch (_: SecurityException) {
            disconnected()
        } finally {
            releaseSockets()
        }
    }

    private fun listen(): Socket {
        val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
        val ip = bindAddress ?: interfaces.sortedByDescending { it.name.startsWith("wlan") }
            .flatMap { it.inetAddresses.toList() }
            .firstOrNull { it is Inet4Address && it.isSiteLocalAddress }
            ?: InetAddress.getByAddress(byteArrayOf(127, 0, 0, 1))
        return ServerSocket().use { server ->
            listener = server
            if (closed) throw InterruptedException()
            server.reuseAddress = true
            server.bind(InetSocketAddress(ip, port), 1)
            notices.put(Notice.Listening(checkNotNull(ip.hostAddress), code, server.localPort))
            server.accept().also {
                peer = it
                if (closed) throw InterruptedException()
                require(it.inetAddress.isSiteLocalAddress || it.inetAddress.isLoopbackAddress)
            }
        }
    }

    private fun connect() = Socket().also {
        peer = it
        if (closed) throw InterruptedException()
        it.connect(InetSocketAddress(address, port), TIMEOUT_MS)
    }

    private fun host(input: DataInputStream, output: DataOutputStream) {
        require(input.readInt() == VERSION && input.readInt() == code)
        val rider = input.rider()
        val seed = Random.nextInt()
        output.writeInt(VERSION)
        output.writeInt(seed)
        output.writeByte(options.difficulty.ordinal)
        output.writeByte(options.vehicle?.ordinal ?: -1)
        output.writeByte(options.road.ordinal)
        output.writeByte(options.rider.ordinal)
        output.flush()
        notices.put(Notice.Start(options, seed, rider))
        val pending = ArrayBlockingQueue<Notice.Frame>(MAX_IN_FLIGHT)
        val sender = thread(name = "TruckLuck-frames", isDaemon = true) {
            try {
                while (!closed) {
                    val frame = frames.take()
                    pending.put(frame)
                    output.writeByte(frame.host)
                    output.writeByte(frame.guest)
                    output.writeByte(frame.ms)
                    output.writeBoolean(frame.last)
                    output.flush()
                    if (frame.last) break
                }
            } catch (_: InterruptedException) {
                // 读端退出时唤醒等待帧或窗口的发送线程。
            } catch (_: IOException) {
                releaseSockets() // 由读端统一报告断线。
            }
        }
        try {
            while (true) {
                val step = input.readByte().toInt()
                val frame = pending.poll() ?: throw IOException()
                require(step in -1..1)
                if (frame.last) {
                    require(step == 0)
                    sender.join()
                    output.writeByte(0)
                    output.flush()
                    return
                }
                if (step != 0) notices.put(Notice.Step(step))
            }
        } finally {
            sender.interrupt()
        }
    }

    private fun join(input: DataInputStream, output: DataOutputStream) {
        output.writeInt(VERSION)
        output.writeInt(code)
        output.writeByte(options.rider.ordinal)
        output.flush()
        require(input.readInt() == VERSION)
        val seed = input.readInt()
        val difficulty = requireNotNull(Difficulty.entries.getOrNull(input.readUnsignedByte()))
        val kind = input.readByte().toInt()
        require(kind in -1 until Vehicle.entries.size)
        val road = requireNotNull(Road.entries.getOrNull(input.readUnsignedByte()))
        val rules = options.copy(difficulty = difficulty, vehicle = Vehicle.entries.getOrNull(kind), road = road)
        notices.put(Notice.Start(rules, seed, input.rider()))
        while (!closed) {
            val host = input.readByte().toInt()
            val guest = input.readByte().toInt()
            val ms = input.readUnsignedByte()
            val last = input.readUnsignedByte().also { require(it <= 1) } == 1
            require(host in -1..1 && guest in -1..1 && ms in 1..100)
            notices.put(Notice.Frame(host, guest, ms, last))
            if (last) {
                if (!settled.await(TIMEOUT_MS.toLong(), TimeUnit.MILLISECONDS)) throw IOException()
                output.writeByte(0)
                output.flush()
                require(input.readByte().toInt() == 0)
                return
            }
            output.writeByte(steps.poll() ?: 0)
            output.flush()
        }
    }

    private fun DataInputStream.rider() = requireNotNull(Rider.entries.getOrNull(readUnsignedByte()))

    private fun disconnected() {
        if (!closed) {
            try {
                notices.put(Notice.Disconnected)
            } catch (_: InterruptedException) {
                // 关闭时不再通知场景。
            }
        }
    }

    private fun releaseSockets() {
        try {
            listener?.close()
        } catch (_: IOException) {
            // 已退出房间，仍需释放对端连接。
        }
        try {
            peer?.close()
        } catch (_: IOException) {
            // 连接已经不可用。
        }
    }

    override fun close() {
        closed = true
        releaseSockets()
        worker.interrupt()
    }
}
