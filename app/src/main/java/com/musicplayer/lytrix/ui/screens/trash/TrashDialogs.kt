package com.musicplayer.lytrix.ui.screens.trash

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import com.musicplayer.lytrix.R

@Composable
fun PremiumTrashConfirmDialog(
    uris: List<android.net.Uri>,
    onConfirm: () -> Unit,
    onTrashedBySystem: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val launcher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                (onTrashedBySystem ?: onConfirm)()
            } else {
                onConfirm()
            }
        }
        onDismiss()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        AndroidView(
            factory = { ctx ->
                val view = android.view.LayoutInflater.from(ctx).inflate(R.layout.dialog_trash_confirm, null)
                
                view.findViewById<android.widget.Button>(R.id.btnCancel).setOnClickListener {
                    onDismiss()
                }
                
                view.findViewById<android.widget.Button>(R.id.btnConfirm).setOnClickListener {
                    val contentUris = uris.filter { it.scheme.equals("content", ignoreCase = true) }
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R && contentUris.isNotEmpty()) {
                        try {
                            val pi = android.provider.MediaStore.createTrashRequest(context.contentResolver, contentUris, true)
                            launcher.launch(androidx.activity.result.IntentSenderRequest.Builder(pi.intentSender).build())
                        } catch (e: Exception) {
                            e.printStackTrace()
                            onConfirm()
                            onDismiss()
                        }
                    } else if (android.os.Build.VERSION.SDK_INT == android.os.Build.VERSION_CODES.Q && contentUris.isNotEmpty()) {
                        try {
                            var allSuccess = true
                            contentUris.forEach { uri ->
                                val values = android.content.ContentValues().apply { put(android.provider.MediaStore.MediaColumns.IS_TRASHED, 1) }
                                if (context.contentResolver.update(uri, values, null, null) <= 0) {
                                    allSuccess = false
                                }
                            }
                            if (allSuccess) {
                                (onTrashedBySystem ?: onConfirm)()
                                onDismiss()
                            } else {
                                onConfirm()
                                onDismiss()
                            }
                        } catch (e: Exception) {
                            if (e is android.app.RecoverableSecurityException) {
                                launcher.launch(androidx.activity.result.IntentSenderRequest.Builder(e.userAction.actionIntent.intentSender).build())
                            } else {
                                onConfirm()
                                onDismiss()
                            }
                        }
                    } else {
                        onConfirm()
                        onDismiss()
                    }
                }
                
                view
            },
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .clip(RoundedCornerShape(16.dp))
        )
    }
}
