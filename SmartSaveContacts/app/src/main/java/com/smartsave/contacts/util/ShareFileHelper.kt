package com.smartsave.contacts.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.smartsave.contacts.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Writes generated VCF/CSV text to the app's cache dir and hands back a
 * share [Intent] using a content:// URI (required on modern Android — a raw
 * file:// URI would be blocked by FileUriExposedException).
 */
object ShareFileHelper {
    /** suspend + Dispatchers.IO: the file write was previously synchronous on
     * whatever thread the caller's coroutine happened to be on (usually Main),
     * which could visibly jank or ANR when exporting hundreds of contacts. */
    suspend fun shareAsFile(
        context: Context,
        content: String,
        fileName: String,
        mimeType: String,
    ) {
        val uri =
            withContext(Dispatchers.IO) {
                val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
                val file = File(exportsDir, fileName)
                file.writeText(content)
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            }

        val intent =
            Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.share_chooser_title)))
    }
}
