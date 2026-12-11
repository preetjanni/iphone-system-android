package com.preetjani.iphonesystem.util

import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

fun hasPermission(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

/**
 * Returns (granted, requestAction). Re-checks on every recomposition so
 * returning from system settings updates the UI.
 */
@Composable
fun rememberPermissionState(permission: String): Pair<Boolean, () -> Unit> {
    val context = LocalContext.current
    var granted by remember(permission) { mutableStateOf(hasPermission(context, permission)) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { result -> granted = result }
    if (!granted && hasPermission(context, permission)) granted = true
    return granted to { launcher.launch(permission) }
}

@Composable
fun rememberPermissionsState(permissions: List<String>): Pair<Boolean, () -> Unit> {
    val context = LocalContext.current
    var granted by remember(permissions) {
        mutableStateOf(permissions.all { hasPermission(context, it) })
    }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result -> granted = result.values.all { it } }
    if (!granted && permissions.all { hasPermission(context, it) }) granted = true
    return granted to { launcher.launch(permissions.toTypedArray()) }
}
