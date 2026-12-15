package com.smartsave.contacts.sync

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import javax.inject.Inject

/**
 * Thin direct REST client for Sheets API v4 `values.append` — deliberately
 * avoids the heavy `google-api-client`/`google-api-services-sheets` libraries
 * since we only need one endpoint. See fitur-diferensiasi-riset-lanjutan.md
 * section C.4.
 */
class SheetsApiClient
    @Inject
    constructor() {
    suspend fun appendRows(
        accessToken: String,
        spreadsheetId: String,
        range: String = "A1",
        rows: List<List<String>>,
    ): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val encodedRange = URLEncoder.encode(range, "UTF-8")
                val url =
                    URL(
                        "https://sheets.googleapis.com/v4/spreadsheets/$spreadsheetId/values/" +
                            "$encodedRange:append?valueInputOption=RAW",
                    )

                val body =
                    JSONObject().apply {
                        put(
                            "values",
                            JSONArray().apply {
                                rows.forEach { row -> put(JSONArray().apply { row.forEach { put(it) } }) }
                            },
                        )
                    }

                val connection = (url.openConnection() as HttpURLConnection)
                connection.requestMethod = "POST"
                connection.setRequestProperty("Authorization", "Bearer $accessToken")
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                connection.doOutput = true
                connection.connectTimeout = 15_000
                connection.readTimeout = 30_000
                connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }

                val responseCode = connection.responseCode
                connection.disconnect()

                if (responseCode in 200..299) {
                    Result.success(Unit)
                } else {
                    Result.failure(IllegalStateException("Sheets API HTTP $responseCode"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}
