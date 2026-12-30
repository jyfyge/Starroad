package com.kelsuita.starroad

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

@Stable
internal class BackInterceptor {
    private val handlers = mutableStateListOf<() -> Unit>()

    val isActive: Boolean get() = handlers.isNotEmpty()

    fun push(handler: () -> Unit) {
        handlers.add(handler)
    }

    fun remove(handler: () -> Unit) {
        handlers.remove(handler)
    }

    fun intercept(): Boolean {
        val handler = handlers.lastOrNull() ?: return false
        handler()
        return true
    }
}

internal val LocalBackInterceptor = compositionLocalOf<BackInterceptor?> { null }

@Composable
internal fun InterceptBack(enabled: Boolean, onBack: () -> Unit) {
    val interceptor = LocalBackInterceptor.current ?: return
    val lifecycleOwner = LocalLifecycleOwner.current
    var isResumed by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, _ ->
            isResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val latestOnBack by rememberUpdatedState(onBack)
    DisposableEffect(interceptor, enabled, isResumed) {
        if (!enabled || !isResumed) return@DisposableEffect onDispose {}
        val handler: () -> Unit = { latestOnBack() }
        interceptor.push(handler)
        onDispose { interceptor.remove(handler) }
    }
}
