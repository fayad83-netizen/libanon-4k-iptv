package com.libanon4k.tv.data.phone

import com.libanon4k.tv.data.model.Playlist
import com.libanon4k.tv.data.model.PlaylistType
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import kotlin.concurrent.thread

/**
 * إدخال السيرفر من الهاتف: خادم ويب صغير يعمل داخل التطبيق أثناء فتح
 * شاشة «From Phone» فقط. التلفاز يعرض رمز QR ورابطاً على الشبكة المحلية،
 * والهاتف (على نفس Wi-Fi) يفتح الصفحة ويُدخل بيانات Xtream أو رابط M3U
 * بدل الكتابة بالريموت. الرابط يحمل رمزاً عشوائياً، والخادم يتوقف عند
 * مغادرة الشاشة. لا تُرسل أي بيانات خارج الشبكة المحلية.
 */
class PhoneEntryServer(
    private val onPlaylist: (Playlist) -> Boolean,
) {
    private var serverSocket: ServerSocket? = null
    @Volatile private var running = false

    val token: String = (100000..999999).random().toString()
    var port: Int = 0
        private set

    /** يبدأ الخادم ويعيد رابط الهاتف، أو null إن تعذّر (لا شبكة محلية) */
    fun start(): String? {
        val ip = localIpAddress() ?: return null
        val socket = runCatching { ServerSocket(8080) }
            .getOrElse { runCatching { ServerSocket(0) }.getOrNull() ?: return null }
        serverSocket = socket
        port = socket.localPort
        running = true
        thread(isDaemon = true, name = "phone-entry-server") {
            while (running) {
                val client = runCatching { socket.accept() }.getOrNull() ?: break
                thread(isDaemon = true) { handle(client) }
            }
        }
        return "http://$ip:$port/$token"
    }

    fun stop() {
        running = false
        runCatching { serverSocket?.close() }
        serverSocket = null
    }

    private fun handle(client: Socket) {
        client.use { sock ->
            sock.soTimeout = 15_000
            val reader = BufferedReader(InputStreamReader(sock.getInputStream(), Charsets.UTF_8))
            val requestLine = reader.readLine() ?: return
            val parts = requestLine.split(" ")
            if (parts.size < 2) return
            val method = parts[0]
            val path = parts[1].substringBefore('?')
            var contentLength = 0
            while (true) {
                val line = reader.readLine() ?: break
                if (line.isEmpty()) break
                if (line.startsWith("Content-Length:", ignoreCase = true)) {
                    contentLength = line.substringAfter(':').trim().toIntOrNull() ?: 0
                }
            }
            val out = sock.getOutputStream()
            fun respond(html: String) {
                val bytes = html.toByteArray(Charsets.UTF_8)
                out.write(
                    ("HTTP/1.1 200 OK\r\nContent-Type: text/html; charset=utf-8\r\n" +
                        "Content-Length: ${bytes.size}\r\nConnection: close\r\n\r\n").toByteArray()
                )
                out.write(bytes)
                out.flush()
            }
            if (path != "/$token") {
                respond(page("رابط غير صحيح", "<p>امسح رمز QR من شاشة التلفاز مرة أخرى.</p>"))
                return
            }
            if (method == "GET") {
                respond(formPage())
                return
            }
            if (method == "POST" && contentLength in 1..65_536) {
                val buf = CharArray(contentLength)
                var read = 0
                while (read < contentLength) {
                    val n = reader.read(buf, read, contentLength - read)
                    if (n < 0) break
                    read += n
                }
                val fields = parseForm(String(buf, 0, read))
                val playlist = playlistFrom(fields)
                val accepted = playlist != null && onPlaylist(playlist)
                respond(
                    if (accepted) page(
                        "تم الاستلام ✅",
                        "<p>وصلت البيانات إلى التلفاز. يمكنك إغلاق هذه الصفحة.</p>"
                    ) else page(
                        "بيانات ناقصة",
                        "<p>تحقق من الحقول ثم حاول مرة أخرى.</p><p><a href=\"/$token\">عودة</a></p>"
                    )
                )
            }
        }
    }

    private fun playlistFrom(f: Map<String, String>): Playlist? {
        val name = f["name"]?.trim().orEmpty().ifBlank { "My Playlist" }
        return when (f["kind"]) {
            "m3u" -> {
                val url = f["m3u"]?.trim().orEmpty()
                if (!url.startsWith("http")) null
                else Playlist(name = name, type = PlaylistType.M3U_URL, url = url, epgUrl = f["epg"]?.trim().orEmpty())
            }
            else -> {
                val server = f["server"]?.trim().orEmpty().trimEnd('/')
                val user = f["username"]?.trim().orEmpty()
                val pass = f["password"].orEmpty()
                if (!server.startsWith("http") || user.isBlank() || pass.isBlank()) null
                else Playlist(name = name, type = PlaylistType.XTREAM, url = server, username = user, password = pass)
            }
        }
    }

    private fun parseForm(body: String): Map<String, String> =
        body.split('&').mapNotNull { pair ->
            val i = pair.indexOf('=')
            if (i < 0) null else {
                val k = URLDecoder.decode(pair.substring(0, i), "UTF-8")
                val v = URLDecoder.decode(pair.substring(i + 1), "UTF-8")
                k to v
            }
        }.toMap()

    private fun page(title: String, bodyHtml: String): String = """
        <!DOCTYPE html><html lang="ar" dir="rtl"><head><meta charset="utf-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <title>LIBANON 4K IPTV</title>
        <style>body{font-family:sans-serif;background:#050d33;color:#fff;margin:0;padding:24px}
        h1{font-size:24px}label{display:block;margin:14px 0 6px}
        input,select{width:100%;padding:14px;font-size:17px;border-radius:10px;border:1px solid #3d4fb0;box-sizing:border-box}
        button{width:100%;padding:16px;font-size:19px;margin-top:22px;border:0;border-radius:12px;background:#d81f36;color:#fff;font-weight:bold}
        a{color:#9db4ff}.row{display:flex;gap:10px}.row label{flex:1;background:#101d5e;padding:12px;border-radius:10px;text-align:center}</style>
        </head><body><h1>$title</h1>$bodyHtml</body></html>
    """.trimIndent()

    private fun formPage(): String = page(
        "إدخال السيرفر — LIBANON 4K IPTV",
        """
        <form method="post" action="/$token">
          <label>اسم القائمة</label>
          <input name="name" placeholder="My Playlist">
          <div class="row">
            <label><input type="radio" name="kind" value="xtream" checked onchange="show('xtream')"> Xtream Codes</label>
            <label><input type="radio" name="kind" value="m3u" onchange="show('m3u')"> M3U URL</label>
          </div>
          <div id="xtream">
            <label>رابط السيرفر</label>
            <input name="server" placeholder="http://server:port" dir="ltr">
            <label>اسم المستخدم</label>
            <input name="username" dir="ltr">
            <label>كلمة المرور</label>
            <input name="password" type="password" dir="ltr">
          </div>
          <div id="m3u" style="display:none">
            <label>رابط M3U</label>
            <input name="m3u" placeholder="https://…" dir="ltr">
            <label>رابط EPG (اختياري)</label>
            <input name="epg" placeholder="https://…" dir="ltr">
          </div>
          <button type="submit">إرسال إلى التلفاز</button>
        </form>
        <script>function show(k){document.getElementById('xtream').style.display=k=='xtream'?'block':'none';
        document.getElementById('m3u').style.display=k=='m3u'?'block':'none';}</script>
        """.trimIndent()
    )

    companion object {
        /** عنوان IPv4 المحلي للتلفاز على Wi-Fi / Ethernet */
        fun localIpAddress(): String? = runCatching {
            NetworkInterface.getNetworkInterfaces().toList()
                .filter { it.isUp && !it.isLoopback }
                .flatMap { it.inetAddresses.toList() }
                .filterIsInstance<Inet4Address>()
                .firstOrNull { !it.isLoopbackAddress && !it.isLinkLocalAddress }
                ?.hostAddress
        }.getOrNull()
    }
}
