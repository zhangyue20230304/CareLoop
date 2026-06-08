package com.pet.desktop.debug

import android.app.Activity
import android.os.Bundle
import android.util.Log
import android.widget.TextView
import com.pet.desktop.data.ai.ArkApiClient
import com.pet.desktop.data.ai.ArkPhotoPetGenerator
import com.pet.desktop.util.GeneratedSpriteSkinStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

class DebugGeneratePhotoPetActivity : Activity() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val statusView = TextView(this).apply {
            text = "Starting photo pet debug generation..."
            textSize = 16f
            setPadding(32, 64, 32, 32)
        }
        setContentView(statusView)

        val rawSkinId = intent.getStringExtra(EXTRA_SKIN_ID)
            ?: error("missing $EXTRA_SKIN_ID")
        val skinId = GeneratedSpriteSkinStore.selectedSkinId(rawSkinId)
        val normalizedId = skinId.removePrefix(GeneratedSpriteSkinStore.PREFIX)

        scope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    runGeneration(skinId, normalizedId) { message ->
                        Log.i(TAG, message)
                        launch(Dispatchers.Main) { statusView.text = message }
                    }
                }
                statusView.text = result
                Log.i(TAG, result)
            } catch (error: Throwable) {
                val message = "FAILED: ${error.message ?: error.javaClass.simpleName}"
                statusView.text = message
                Log.e(TAG, message, error)
            }
        }
    }

    private suspend fun runGeneration(
        skinId: String,
        normalizedId: String,
        onStatus: suspend (String) -> Unit
    ): String {
        val manifest = GeneratedSpriteSkinStore.loadManifest(this, skinId)
            ?: error("skin manifest not found: $skinId")
        val sourceName = manifest.sourcePhotoFile ?: error("skin has no source photo")
        val sourceFile = File(filesDir, "custom_skins/$normalizedId/$sourceName")
        val sourceBytes = sourceFile.readBytes()
        val mimeType = when (sourceFile.extension.lowercase(Locale.US)) {
            "png" -> "image/png"
            "webp" -> "image/webp"
            else -> "image/jpeg"
        }

        ArkPhotoPetGenerator(ArkApiClient(applicationContext)).generateIntoSkin(
            context = applicationContext,
            skinId = skinId,
            sourceBytes = sourceBytes,
            mimeType = mimeType,
            onStatus = onStatus
        )
        val updated = GeneratedSpriteSkinStore.loadManifest(this, skinId)
            ?: error("updated manifest not found")
        return "DONE status=${updated.generationStatus} animations=${updated.animations.keys.sorted()}"
    }

    companion object {
        private const val TAG = "PhotoPetDebug"
        private const val EXTRA_SKIN_ID = "skin_id"
    }
}
