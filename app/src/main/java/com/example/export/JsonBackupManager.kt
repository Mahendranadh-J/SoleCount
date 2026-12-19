package com.example.export

import android.content.Context
import android.net.Uri
import com.example.data.LedgerSnapshot
import com.example.data.SoleCountBackupPayload
import com.squareup.moshi.Moshi

object JsonBackupManager {

    private val moshi: Moshi = Moshi.Builder().build()
    private val adapter = moshi.adapter(SoleCountBackupPayload::class.java).indent("  ")

    fun suggestedBackupFileName(monthSlug: String): String {
        return "SoleCount_Backup_${monthSlug}.json"
    }

    fun exportToUri(
        context: Context,
        uri: Uri,
        snapshot: LedgerSnapshot
    ) {
        val payload = SoleCountBackupPayload(
            schemaVersion = 1,
            exportedAtMillis = System.currentTimeMillis(),
            metadata = snapshot.metadata,
            items = snapshot.sizes
        )
        val json = adapter.toJson(payload)
        val stream = context.contentResolver.openOutputStream(uri)
            ?: throw IllegalStateException("Could not open backup destination.")
        stream.use { it.write(json.toByteArray(Charsets.UTF_8)) }
    }

    fun importFromUri(
        context: Context,
        uri: Uri
    ): LedgerSnapshot {
        val stream = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Could not open backup file.")
        val json = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        val parsed = adapter.fromJson(json)
            ?: throw IllegalArgumentException("Invalid SoleCount backup file.")
        require(parsed.metadata.activeMonth in 1..12) {
            "Backup file has invalid active month."
        }
        val normalized = parsed.items.filter { it.sizeUk in 5..12 && it.articleNumber.isNotBlank() && it.color.isNotBlank() }
        return LedgerSnapshot(
            sizes = normalized,
            metadata = parsed.metadata
        )
    }
}
