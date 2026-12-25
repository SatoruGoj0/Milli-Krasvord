package az.sozxana.app.data

import android.content.Context
import az.sozxana.app.domain.engine.ScoringEngine
import az.sozxana.app.domain.model.AppSnapshot
import az.sozxana.app.domain.model.StoredWallet
import az.sozxana.app.domain.model.WalletTransaction
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.time.Instant

class LocalStorage(context: Context) {
    private val stateFile = File(context.filesDir, "sozxana_state_v2.json")
    private val tmpFile = File(context.filesDir, "sozxana_state_v2.json.tmp")
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun defaultSnapshot(): AppSnapshot = AppSnapshot(
        wallet = StoredWallet(
            balance = ScoringEngine.INITIAL_COINS,
            transactions = listOf(
                WalletTransaction(
                    id = "tx_welcome",
                    idempotencyKey = "welcome_bonus_v1",
                    amount = ScoringEngine.INITIAL_COINS,
                    reason = "Xoş gəlmisiniz bonusu",
                    timestampIso = Instant.now().toString()
                )
            )
        )
    )

    fun load(): AppSnapshot {
        if (!stateFile.exists()) return defaultSnapshot()
        return runCatching {
            json.decodeFromString<AppSnapshot>(stateFile.readText(Charsets.UTF_8))
        }.getOrElse { defaultSnapshot() }
    }

    @Synchronized
    fun save(snapshot: AppSnapshot) {
        runCatching {
            tmpFile.writeText(json.encodeToString(snapshot), Charsets.UTF_8)
            if (tmpFile.exists()) {
                if (stateFile.exists()) stateFile.delete()
                tmpFile.renameTo(stateFile)
            }
        }
    }
}
