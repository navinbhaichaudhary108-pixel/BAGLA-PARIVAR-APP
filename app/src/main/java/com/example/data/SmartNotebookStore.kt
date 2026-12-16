package com.example.data

import android.content.Context
import org.json.JSONArray
import java.io.File

/**
 * File-backed local persistence for "બગલા સ્માર્ટ નોટબુક" so large PDFs, OCR transcripts,
 * grounded chat histories, and 9 Studio outputs save cleanly offline without SharedPreferences limits.
 */
class SmartNotebookStore(context: Context) {

    private val storageFile: File = File(context.applicationContext.filesDir, FILE_NAME)

    fun loadNotebooks(): List<SmartNotebook> = runCatching {
        if (!storageFile.exists()) return emptyList()
        val raw = storageFile.readText(Charsets.UTF_8)
        if (raw.isBlank()) return emptyList()
        val arr = JSONArray(raw)
        buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { add(SmartNotebook.fromJson(it)) }
            }
        }.sortedByDescending { it.updatedAtMillis }
    }.getOrDefault(emptyList())

    fun saveNotebooks(list: List<SmartNotebook>) {
        runCatching {
            val arr = JSONArray()
            list.sortedByDescending { it.updatedAtMillis }.forEach { nb ->
                arr.put(nb.toJson())
            }
            val tmpFile = File(storageFile.parentFile, "$FILE_NAME.tmp")
            tmpFile.writeText(arr.toString(), Charsets.UTF_8)
            if (storageFile.exists()) storageFile.delete()
            tmpFile.renameTo(storageFile)
        }
    }

    companion object {
        private const val FILE_NAME = "bagla_smart_notebooks_v1.json"
    }
}
