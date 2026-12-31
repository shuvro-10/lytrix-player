package com.musicplayer.lytrix.ui.screens.trash

import android.app.Activity
import android.app.RecoverableSecurityException
import android.content.ContentValues
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

@Composable
fun PremiumTrashConfirmDialog(
    uris: List<Uri>,
    onConfirm: () -> Unit,
    onTrashedBySystem: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                (onTrashedBySystem ?: onConfirm)()
            } else {
                onConfirm()
            }
        }
        onDismiss()
    }

    val itemCount = uris.size.coerceAtLeast(1)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.errorContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(Modifier.height(16.dp))

                Text(
                    text = if (itemCount == 1) "Move to Trash?" else "Move $itemCount items to Trash?",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = "You can restore deleted files within 30 days from Settings > Recently Deleted.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(22.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = onDismiss,
                        shape = CircleShape,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Text("Cancel", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    }

                    Button(
                        onClick = {
                            val contentUris = uris.filter { it.scheme.equals("content", ignoreCase = true) }
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && contentUris.isNotEmpty()) {
                                try {
                                    val pi = MediaStore.createTrashRequest(context.contentResolver, contentUris, true)
                                    launcher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                    onConfirm()
                                    onDismiss()
                                }
                            } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q && contentUris.isNotEmpty()) {
                                try {
                                    var allSuccess = true
                                    contentUris.forEach { uri ->
                                        val values = ContentValues().apply { put(MediaStore.MediaColumns.IS_TRASHED, 1) }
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
                                    if (e is RecoverableSecurityException) {
                                        launcher.launch(IntentSenderRequest.Builder(e.userAction.actionIntent.intentSender).build())
                                    } else {
                                        onConfirm()
                                        onDismiss()
                                    }
                                }
                            } else {
                                onConfirm()
                                onDismiss()
                            }
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Text("Move", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }
        }
    }
}
