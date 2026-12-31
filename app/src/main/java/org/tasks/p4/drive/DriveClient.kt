package org.tasks.p4.drive

import android.accounts.Account
import android.accounts.AccountManager
import android.accounts.AuthenticatorException
import android.accounts.OperationCanceledException
import android.content.Context
import android.net.Uri
import android.os.Bundle
import org.json.JSONArray
import org.json.JSONObject
import org.tasks.gtasks.GoogleAccountManager
import org.tasks.p4.P4App
import timber.log.Timber
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

enum class DriveProblem { NETWORK, LOGIN, NOT_REGISTERED, NO_SPACE, DAMAGED, OTHER }

class DriveException(val problem: DriveProblem, details: String) : IOException("$problem: $details")

/** A copy stored on Google Drive. */
data class RemoteCopy(
    val id: String,
    val size: Long,
    val md5: String,
    val automatic: Boolean,
    val time: Long,
    /** Name and version of the app that made the copy, or empty before to do [p4] 0.9. */
    val app: String,
) {
    constructor(json: JSONObject) : this(
        id = json.getString("id"),
        size = json.optLong("size"),
        md5 = json.optString("md5Checksum"),
        automatic = json.optJSONObject("appProperties")?.optString("kind") == "auto",
        time = json.optJSONObject("appProperties")?.optLong("time") ?: 0L,
        app = json.optJSONObject("appProperties")?.optString("app").orEmpty(),
    )
}

/**
 * p4 fork: the few calls to Google Drive that the copies need. With the "drive.file" permission
 * the app sees nothing but its own files. All methods block.
 */
class DriveClient(context: Context, accountName: String) {
    private val accounts = AccountManager.get(context.applicationContext)
    private val account = Account(accountName, GoogleAccountManager.ACCOUNT_TYPE)

    /** The most recent first. */
    fun list(): List<RemoteCopy> {
        val folder = findFolder() ?: return emptyList()
        return query("'$folder' in parents and trashed = false and mimeType != '$FOLDER_TYPE'")
            .map { RemoteCopy(it) }
            .sortedByDescending { it.time }
    }

    /** Uploads a copy and compares what Google Drive received with the local file. */
    fun upload(file: File, name: String, automatic: Boolean, time: Long, onProgress: (Int) -> Unit) {
        val folder = findFolder()
            ?: json(
                "POST",
                "$API/drive/v3/files?fields=id",
                JSONObject().put("name", FOLDER_NAME).put("mimeType", FOLDER_TYPE),
            ).getString("id")
        val metadata = JSONObject()
            .put("name", name)
            .put("parents", JSONArray().put(folder))
            .put(
                "appProperties",
                JSONObject()
                    .put("kind", if (automatic) "auto" else "manual")
                    .put("time", time.toString())
                    .put("app", P4App.LABEL),
            )
        val target = send("POST", "$API/upload/drive/v3/files?uploadType=resumable&fields=$FILE_FIELDS", metadata)
            .use { it.getHeaderField("Location") }
            ?: throw DriveException(DriveProblem.OTHER, "No upload address")
        var md5 = ""
        val remote = (URL(target).openConnection() as HttpURLConnection).use { connection ->
            connection.connectTimeout = 15_000
            connection.readTimeout = 60_000
            connection.requestMethod = "PUT"
            connection.doOutput = true
            connection.setFixedLengthStreamingMode(file.length())
            connection.setRequestProperty("Content-Type", "application/zip")
            file.inputStream().use { input ->
                connection.outputStream.use { md5 = copy(input, it, file.length(), onProgress) }
            }
            throwOnError(connection)
            RemoteCopy(readJson(connection))
        }
        if (remote.size != file.length() || remote.md5 != md5) {
            trash(remote)
            throw DriveException(DriveProblem.DAMAGED, "Size or checksum mismatch")
        }
    }

    fun download(remote: RemoteCopy, file: File) {
        val md5 = send("GET", "$API/drive/v3/files/${Uri.encode(remote.id)}?alt=media", null).use { connection ->
            connection.inputStream.use { input -> file.outputStream().use { copy(input, it) } }
        }
        if (md5 != remote.md5) {
            throw DriveException(DriveProblem.DAMAGED, "Checksum mismatch")
        }
    }

    /** Moves a copy to the trash of Google Drive, where it can still be recovered for a while. */
    fun trash(remote: RemoteCopy) {
        // HttpURLConnection has no PATCH method.
        json("POST", "$API/drive/v3/files/${Uri.encode(remote.id)}?fields=id", JSONObject().put("trashed", true), "PATCH")
    }

    private fun findFolder(): String? =
        query("name = '$FOLDER_NAME' and trashed = false and mimeType = '$FOLDER_TYPE'")
            .firstOrNull()
            ?.getString("id")

    private fun query(query: String): List<JSONObject> {
        val files = mutableListOf<JSONObject>()
        var page: String? = null
        do {
            val uri = Uri.parse("$API/drive/v3/files").buildUpon()
                .appendQueryParameter("q", query)
                .appendQueryParameter("orderBy", "createdTime")
                .appendQueryParameter("pageSize", "200")
                .appendQueryParameter("fields", "nextPageToken,files($FILE_FIELDS)")
                .apply { page?.let { appendQueryParameter("pageToken", it) } }
                .build()
            val answer = json("GET", uri.toString(), null)
            val array = answer.getJSONArray("files")
            for (i in 0 until array.length()) files.add(array.getJSONObject(i))
            page = answer.optString("nextPageToken").takeIf { it.isNotEmpty() }
        } while (page != null)
        return files
    }

    private fun token(): String {
        val bundle = try {
            accounts.getAuthToken(account, SCOPE, Bundle(), false, null, null).result
        } catch (e: AuthenticatorException) {
            // Google Play services does not know the package name and signature of this app.
            throw DriveException(DriveProblem.NOT_REGISTERED, e.message.orEmpty())
        } catch (e: OperationCanceledException) {
            throw DriveException(DriveProblem.LOGIN, "Canceled")
        } catch (e: SecurityException) {
            throw DriveException(DriveProblem.LOGIN, e.message.orEmpty())
        }
        return bundle.getString(AccountManager.KEY_AUTHTOKEN)?.takeIf { it.isNotEmpty() }
            ?: throw DriveException(DriveProblem.LOGIN, "No token")
    }

    private fun json(method: String, url: String, body: JSONObject?, override: String? = null): JSONObject =
        send(method, url, body, override).use { readJson(it) }

    private fun send(
        method: String,
        url: String,
        body: JSONObject?,
        override: String? = null,
        retry: Boolean = true,
    ): HttpURLConnection {
        val token = token()
        val started = System.currentTimeMillis()
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        connection.requestMethod = method
        connection.setRequestProperty("Authorization", "Bearer $token")
        override?.let { connection.setRequestProperty("X-HTTP-Method-Override", it) }
        if (body != null) {
            val bytes = body.toString().toByteArray()
            connection.doOutput = true
            connection.setFixedLengthStreamingMode(bytes.size)
            connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            connection.outputStream.use { it.write(bytes) }
        }
        val code = connection.responseCode
        Timber.d("${override ?: method} ${url.substringBefore('?').substringBeforeLast('/')} -> $code, ${System.currentTimeMillis() - started} ms")
        if (code == HttpURLConnection.HTTP_UNAUTHORIZED && retry) {
            // The token kept by Android has expired: ask for a new one.
            connection.disconnect()
            accounts.invalidateAuthToken(GoogleAccountManager.ACCOUNT_TYPE, token)
            return send(method, url, body, override, retry = false)
        }
        throwOnError(connection)
        return connection
    }

    private fun throwOnError(connection: HttpURLConnection) {
        val code = connection.responseCode
        if (code in 200..299) return
        val details = try {
            connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
        } catch (e: IOException) {
            ""
        }
        connection.disconnect()
        throw DriveException(problem(code, details), "HTTP $code")
    }

    private fun readJson(connection: HttpURLConnection) =
        JSONObject(connection.inputStream.bufferedReader().use { it.readText() })

    private inline fun <T> HttpURLConnection.use(block: (HttpURLConnection) -> T): T =
        try {
            block(this)
        } finally {
            disconnect()
        }

    companion object {
        private const val API = "https://www.googleapis.com"
        private const val SCOPE = "oauth2:https://www.googleapis.com/auth/drive.file"
        private const val FOLDER_TYPE = "application/vnd.google-apps.folder"
        private const val FOLDER_NAME = "to do [p4] backups"
        private const val FILE_FIELDS = "id,name,size,md5Checksum,createdTime,appProperties"

        internal fun problem(code: Int, details: String): DriveProblem = when {
            "storageQuotaExceeded" in details -> DriveProblem.NO_SPACE
            "accessNotConfigured" in details || "SERVICE_DISABLED" in details -> DriveProblem.NOT_REGISTERED
            code == 429 || code >= 500 || "ateLimitExceeded" in details -> DriveProblem.NETWORK
            code == 401 || code == 403 -> DriveProblem.LOGIN
            else -> DriveProblem.OTHER
        }

        /** Returns the MD5 checksum of the copied bytes, which is the one that Google Drive publishes. */
        private fun copy(
            input: InputStream,
            output: OutputStream,
            total: Long = 0,
            onProgress: (Int) -> Unit = {},
        ): String {
            val digest = MessageDigest.getInstance("MD5")
            val buffer = ByteArray(64 * 1024)
            var copied = 0L
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                output.write(buffer, 0, count)
                digest.update(buffer, 0, count)
                copied += count
                if (total > 0) onProgress((copied * 100 / total).toInt())
            }
            return digest.digest().joinToString("") { "%02x".format(it) }
        }
    }
}
