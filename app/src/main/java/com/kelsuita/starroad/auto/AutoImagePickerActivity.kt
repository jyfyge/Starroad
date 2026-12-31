package com.kelsuita.starroad.auto

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import com.kelsuita.starroad.data.DetailMediaAndFilterStore
import kotlinx.coroutines.launch

/**
 * Translucent bridge Activity that lets [AutoOverlayHost] (running inside AccessibilityService
 * without an ActivityResultRegistry) pick and compress a bill photo without losing overlay state.
 */
class AutoImagePickerActivity : ComponentActivity() {
    private var delivered = false

    private val picker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) {
            deliverAndFinish(null)
            return@registerForActivityResult
        }
        lifecycleScope.launch {
            val saved = DetailMediaAndFilterStore.copyAndCompressBillImage(applicationContext, uri)
            deliverAndFinish(saved)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            runCatching { picker.launch("image/*") }
                .onFailure { deliverAndFinish(null) }
        }
    }

    override fun onDestroy() {
        if (!delivered && isFinishing) {
            deliverAndFinish(null)
        }
        super.onDestroy()
    }

    private fun deliverAndFinish(relPath: String?) {
        if (delivered) return
        delivered = true
        val cb = pendingCallback
        pendingCallback = null
        cb?.invoke(relPath)
        finish()
    }

    companion object {
        @Volatile
        private var pendingCallback: ((String?) -> Unit)? = null

        fun launch(context: Context, onResult: (String?) -> Unit) {
            pendingCallback = onResult
            val intent = Intent(context, AutoImagePickerActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
            }
            runCatching { context.startActivity(intent) }.onFailure {
                pendingCallback = null
                onResult(null)
            }
        }
    }
}
