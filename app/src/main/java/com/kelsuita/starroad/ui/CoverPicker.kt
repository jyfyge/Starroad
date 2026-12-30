package com.kelsuita.starroad.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Cover image crop target matching the home/accounts hero card (~2.3:1). */
internal const val COVER_CROP_WIDTH = 1200
internal const val COVER_CROP_HEIGHT = 520

/**
 * Picks a cover image and hands it to the system crop UI at [COVER_CROP_WIDTH] x
 * [COVER_CROP_HEIGHT]. If the device has no crop activity, falls back to the original image.
 */
@Composable
internal fun rememberCoverCropPicker(onCoverReady: (Uri) -> Unit): ActivityResultLauncher<String> =
    rememberImageCropPicker(
        aspectX = COVER_CROP_WIDTH,
        aspectY = COVER_CROP_HEIGHT,
        outputWidth = COVER_CROP_WIDTH,
        outputHeight = COVER_CROP_HEIGHT,
        format = Bitmap.CompressFormat.JPEG,
        onImageReady = onCoverReady,
    )

/**
 * Picks a square avatar/icon image (1:1) and hands it to the system crop UI.
 * Falls back cleanly to the selected source URI when no system cropper exists.
 */
@Composable
internal fun rememberSquareImageCropPicker(
    outputSizePx: Int = 256,
    onImageReady: (Uri) -> Unit,
): ActivityResultLauncher<String> =
    rememberImageCropPicker(
        aspectX = 1,
        aspectY = 1,
        outputWidth = outputSizePx,
        outputHeight = outputSizePx,
        format = Bitmap.CompressFormat.PNG,
        onImageReady = onImageReady,
    )

@Composable
internal fun rememberImageCropPicker(
    aspectX: Int,
    aspectY: Int,
    outputWidth: Int,
    outputHeight: Int,
    format: Bitmap.CompressFormat = Bitmap.CompressFormat.PNG,
    onImageReady: (Uri) -> Unit,
): ActivityResultLauncher<String> {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentOnReady by rememberUpdatedState(onImageReady)
    var pendingSourceStr by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingStagePath by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingOutputPath by rememberSaveable { mutableStateOf<String?>(null) }

    val cropLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val source = pendingSourceStr?.let { runCatching { Uri.parse(it) }.getOrNull() }
        val stage = pendingStagePath?.let(::File)
        val output = pendingOutputPath?.let(::File)
        pendingSourceStr = null
        pendingStagePath = null
        pendingOutputPath = null
        stage?.delete()
        when {
            result.resultCode == Activity.RESULT_OK && output != null && output.isFile && output.length() > 0L ->
                currentOnReady(Uri.fromFile(output))
            result.resultCode == Activity.RESULT_OK && source != null ->
                currentOnReady(source)
            else -> output?.delete()
        }
    }

    return rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { source ->
        if (source != null) {
            scope.launch {
                val ext = if (format == Bitmap.CompressFormat.PNG) "png" else "jpg"
                val pair = withContext(Dispatchers.IO) { createCropFiles(context, source, ext) }
                if (pair == null) {
                    currentOnReady(source)
                } else {
                    val (stagedSource, output) = pair
                    pendingSourceStr = source.toString()
                    pendingStagePath = stagedSource.absolutePath
                    pendingOutputPath = output.absolutePath
                    val authority = "${context.packageName}.updates"
                    val sourceUri = FileProvider.getUriForFile(context, authority, stagedSource)
                    val outputUri = FileProvider.getUriForFile(context, authority, output)
                    val intent = buildCropIntent(
                        context = context,
                        source = sourceUri,
                        output = outputUri,
                        aspectX = aspectX,
                        aspectY = aspectY,
                        outputWidth = outputWidth,
                        outputHeight = outputHeight,
                        format = format,
                    )
                    try {
                        cropLauncher.launch(intent)
                    } catch (_: ActivityNotFoundException) {
                        pendingSourceStr = null
                        pendingStagePath = null
                        pendingOutputPath = null
                        stagedSource.delete()
                        output.delete()
                        currentOnReady(source)
                    } catch (_: SecurityException) {
                        pendingSourceStr = null
                        pendingStagePath = null
                        pendingOutputPath = null
                        stagedSource.delete()
                        output.delete()
                        currentOnReady(source)
                    }
                }
            }
        }
    }
}

private fun createCropFiles(context: Context, source: Uri, outExt: String): Pair<File, File>? = runCatching {
    val dir = File(context.cacheDir, "cover_crop").apply { mkdirs() }
    val cutoffMs = System.currentTimeMillis() - 10L * 60L * 1000L
    dir.listFiles()?.forEach { file ->
        if (file.lastModified() < cutoffMs) file.delete()
    }
    val stamp = System.currentTimeMillis()
    val srcExt = when (context.contentResolver.getType(source)?.lowercase()) {
        "image/png" -> "png"
        "image/webp" -> "webp"
        else -> "jpg"
    }
    val staged = File(dir, "src_$stamp.$srcExt")
    context.contentResolver.openInputStream(source)?.use { input ->
        staged.outputStream().use { out -> input.copyTo(out) }
    } ?: return null
    if (staged.length() <= 0L) {
        staged.delete()
        return null
    }
    val output = File(dir, "crop_$stamp.$outExt").apply { createNewFile() }
    staged to output
}.getOrNull()

private fun buildCropIntent(
    context: Context,
    source: Uri,
    output: Uri,
    aspectX: Int,
    aspectY: Int,
    outputWidth: Int,
    outputHeight: Int,
    format: Bitmap.CompressFormat,
): Intent =
    Intent("com.android.camera.action.CROP").apply {
        setDataAndType(source, "image/*")
        clipData = ClipData.newRawUri("", source)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        putExtra("crop", "true")
        putExtra("aspectX", aspectX)
        putExtra("aspectY", aspectY)
        putExtra("outputX", outputWidth)
        putExtra("outputY", outputHeight)
        putExtra("scale", true)
        putExtra("scaleUpIfNeeded", true)
        putExtra("return-data", false)
        putExtra("outputFormat", format.toString())
        putExtra("noFaceDetection", true)
        putExtra(MediaStore.EXTRA_OUTPUT, output)
        val candidates = context.packageManager.queryIntentActivities(this, 0)
        for (info in candidates) {
            val pkg = info.activityInfo?.packageName ?: continue
            try {
                context.grantUriPermission(pkg, source, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                context.grantUriPermission(
                    pkg,
                    output,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            } catch (_: SecurityException) {
            }
        }
    }
