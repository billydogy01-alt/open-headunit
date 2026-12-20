package com.andrerinas.openheadunit.utils

import android.content.Context
import android.net.LocalSocket
import android.net.LocalSocketAddress
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Mac-to-radio link for the T8, which has no USB port and no Wi-Fi adb: a small HTTP server on the
 * local network, guarded by a code shown on the radio's screen. Runs as this app, never as root.
 *
 * GET /diag, /log, /probe, /sh?cmd=..., each with code=... (tools/t8/t8.sh remote does the curl).
 */
object T8Remote {
    const val PORT = 8765
    private const val PREFS = "t8_profile"
    private const val KEY_CODE = "remote-code"
    private const val KEY_USED = "remote-used"
    private const val MAX_FAILS = 10
    private const val MAX_OUTPUT = 512 * 1024
    private const val SHELL_TIMEOUT_MS = 30_000L
    private const val ALPHABET = "abcdefghjkmnpqrstuvwxyz23456789" // no look-alikes: read off a car screen

    private var started = false
    @Volatile private var fails = 0
    @Volatile private var bannerShown = false

    internal class Request(val path: String, val params: Map<String, String>)

    /** "GET /sh?cmd=ls%20-l&code=x HTTP/1.1" -> path and decoded query; null for anything else. */
    internal fun parse(requestLine: String): Request? {
        val parts = requestLine.trim().split(' ')
        if (parts.size < 2 || parts[0] != "GET") return null
        val target = parts[1]
        val path = target.substringBefore('?')
        val query = if ('?' in target) target.substringAfter('?') else ""
        val params = query.split('&').filter { '=' in it }.associate {
            decode(it.substringBefore('=')) to decode(it.substringAfter('='))
        }
        return Request(path, params)
    }

    private fun decode(s: String): String = try { URLDecoder.decode(s, "UTF-8") } catch (e: IllegalArgumentException) { s }

    internal fun codeMatches(given: String?, code: String): Boolean =
        given != null && MessageDigest.isEqual(given.toByteArray(), code.toByteArray())

    internal fun newCode(random: SecureRandom = SecureRandom()): String =
        (1..8).map { ALPHABET[random.nextInt(ALPHABET.length)] }.joinToString("")

    /** Same code on every start, so it only has to be read off the screen once. */
    fun code(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return prefs.getString(KEY_CODE, null) ?: newCode().also { prefs.edit().putString(KEY_CODE, it).apply() }
    }

    @Synchronized
    fun start(context: Context) {
        if (started) return
        started = true
        val app = context.applicationContext
        val code = code(app)
        Thread({ serve(app, code) }, "T8Remote").apply { isDaemon = true }.start()
    }

    /** Text for the on-screen notice until the Mac has connected once; null after that. */
    fun bannerIfNeeded(context: Context): String? {
        if (bannerShown || !T8Profile.isAllwinnerT8()) return null
        if (context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_USED, false)) return null
        bannerShown = true
        val ips = runCatching { localIps() }.getOrDefault(emptyList()).ifEmpty { listOf("(pas de Wi-Fi)") }
        return "Liaison Mac (Claude) : adresse ${ips.joinToString(" ou ")}, port $PORT, code ${code(context)}"
    }

    private fun localIps(): List<String> = NetworkInterface.getNetworkInterfaces().toList()
        .filter { it.isUp && !it.isLoopback }
        .flatMap { it.inetAddresses.toList() }
        .filterIsInstance<Inet4Address>().filter { it.isSiteLocalAddress }.map { it.hostAddress ?: "" }.filter { it.isNotEmpty() }

    private fun serve(app: Context, code: String) {
        val server = try { ServerSocket(PORT) } catch (e: IOException) {
            AppLog.w("T8Remote: port $PORT unavailable: ${e.message}"); return
        }
        AppLog.i("T8Remote: listening on port $PORT")
        while (true) {
            val socket = try { server.accept() } catch (e: IOException) { AppLog.w("T8Remote: stopped: ${e.message}"); return }
            // one request at a time: a slow command delays the next one instead of piling up processes
            try { handle(app, code, socket) } catch (e: Exception) { AppLog.w("T8Remote: request failed: ${e.message}") }
            finally { runCatching { socket.close() } }
        }
    }

    private fun handle(app: Context, code: String, socket: Socket) {
        val peer = socket.inetAddress
        if (peer == null || !(peer.isSiteLocalAddress || peer.isLoopbackAddress)) return // local Wi-Fi only
        val line = readRequestLine(socket) ?: return
        val req = parse(line)
        val (status, body) = when {
            req == null -> "400 Bad Request" to "GET only\n"
            fails >= MAX_FAILS -> "403 Forbidden" to "Trop de codes faux : redémarre l'appli sur l'autoradio.\n"
            !codeMatches(req.params["code"], code) -> {
                fails++
                AppLog.w("T8Remote: wrong code from ${socket.inetAddress?.hostAddress} ($fails/$MAX_FAILS)")
                "401 Unauthorized" to "Code faux.\n"
            }
            else -> {
                app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_USED, true).apply()
                route(app, req)
            }
        }
        val bytes = body.toByteArray(Charsets.UTF_8)
        val out = socket.getOutputStream()
        out.write(("HTTP/1.0 $status\r\nContent-Type: text/plain; charset=utf-8\r\n" +
            "Content-Length: ${bytes.size}\r\nConnection: close\r\n\r\n").toByteArray(Charsets.UTF_8))
        out.write(bytes)
        out.flush()
    }

    /** First line, at most 2 KB and 3 s in total: a client that trickles bytes cannot hold the server. */
    private fun readRequestLine(socket: Socket): String? {
        val deadline = System.currentTimeMillis() + 3_000
        val input = socket.getInputStream()
        val line = ByteArrayOutputStream()
        while (line.size() < 2048) {
            val left = deadline - System.currentTimeMillis()
            if (left <= 0) return null
            socket.soTimeout = left.toInt()
            val b = try { input.read() } catch (e: java.net.SocketTimeoutException) { return null }
            if (b < 0 || b == '\n'.code) break
            line.write(b)
        }
        return line.toString("UTF-8")
    }

    private fun route(app: Context, req: Request): Pair<String, String> = when (req.path) {
        "/diag" -> "200 OK" to T8Profile.diagnostics(app) + "\n"
        "/log" -> "200 OK" to AppLog.recentLogSnapshot()
        "/probe" -> "200 OK" to probe()
        "/sh" -> req.params["cmd"]?.let {
            AppLog.i("T8Remote: sh ${it.take(120)}")
            "200 OK" to shell(it)
        } ?: ("400 Bad Request" to "cmd manquant\n")
        else -> "404 Not Found" to "Chemins : /diag /log /probe /sh?cmd=...\n"
    }

    /** Can this app reach the vendor Bluetooth module, the way ZLink does? Connects and closes, sends nothing. */
    internal fun probe(): String = buildString {
        for (name in listOf("goc_spp", "goc_rfcom", "zj_bt_socket")) {
            for ((ns, label) in listOf(LocalSocketAddress.Namespace.RESERVED to "reserved",
                    LocalSocketAddress.Namespace.FILESYSTEM to "file")) {
                val address = if (ns == LocalSocketAddress.Namespace.FILESYSTEM) "/dev/socket/$name" else name
                val socket = LocalSocket()
                val result = try { socket.connect(LocalSocketAddress(address, ns)); "OK" } catch (e: IOException) {
                    "refused (${e.message})"
                } finally { runCatching { socket.close() } }
                append("socket $label $address: $result\n")
            }
        }
        for (path in listOf("/dev/goc_serial", "/dev/rf_serial", "/dev/zj_bt_serial", "/dev/auto_serial",
                "/dev/ttyS1", "/dev/ttyS2", "/dev/ttyS3", "/dev/ttyS4")) {
            val f = File(path)
            if (f.exists()) append("node $path: read=${f.canRead()} write=${f.canWrite()}\n")
        }
    }

    private fun shell(cmd: String): String {
        val process = ProcessBuilder("sh", "-c", cmd).redirectErrorStream(true).start()
        runCatching { process.outputStream.close() } // no stdin: `cat` or `read` ends at once instead of at the timeout
        val out = ByteArrayOutputStream()
        val reader = Thread {
            runCatching {
                process.inputStream.use { input ->
                    val buf = ByteArray(8192)
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        synchronized(out) { if (out.size() < MAX_OUTPUT) out.write(buf, 0, minOf(n, MAX_OUTPUT - out.size())) }
                    }
                }
            }
        }
        reader.start()
        reader.join(SHELL_TIMEOUT_MS)
        val timedOut = reader.isAlive
        if (timedOut) {
            process.destroy()
            runCatching { process.inputStream.close() } // a grandchild may still hold the pipe: free the reader
        }
        reader.join(1_000)
        val exit = if (timedOut) "timeout ${SHELL_TIMEOUT_MS / 1000}s" else runCatching { process.waitFor().toString() }.getOrDefault("?")
        val text = synchronized(out) { out.toString("UTF-8") to (out.size() >= MAX_OUTPUT) }
        return text.first + (if (text.second) "\n[tronqué à ${MAX_OUTPUT / 1024} Ko]" else "") + "\n[exit $exit]\n"
    }
}
