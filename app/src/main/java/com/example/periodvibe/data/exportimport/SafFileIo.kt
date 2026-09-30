package com.example.periodvibe.data.exportimport

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader

/**
 * SAF 文件读写（JSON/CSV 两条导出导入通道共用）。
 * 此前 DataExportImportService 与 CsvExportImportService 各持一份
 * openOutputStream/openInputStream 样板，收敛至此。
 */
object SafFileIo {

    /** 将字符串内容写入 SAF uri；失败返回 false */
    suspend fun writeText(context: Context, uri: Uri, content: String): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val outputStream = context.contentResolver.openOutputStream(uri)
                    ?: return@withContext false
                outputStream.use { stream ->
                    stream.write(content.toByteArray(Charsets.UTF_8))
                }
                true
            } catch (e: Exception) {
                e.printStackTrace()
                false
            }
        }

    /** 读取 uri 全文（UTF-8）；失败返回 null */
    suspend fun readText(context: Context, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            try {
                context.contentResolver.openInputStream(uri)?.use { inputStream ->
                    inputStream.bufferedReader(Charsets.UTF_8).readText()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }

    /** 逐行读取（保留 CSV 复合文件按行分段解析的行为）；失败返回 null */
    suspend fun readLines(context: Context, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            try {
                val content = StringBuilder()
                context.contentResolver.openInputStream(uri)?.use { inputStream ->
                    BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8)).use { reader ->
                        reader.lineSequence().forEach { line ->
                            content.appendLine(line)
                        }
                    }
                }
                content.toString()
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }
}
