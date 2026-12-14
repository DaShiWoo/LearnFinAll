package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.update.UpdateLockState
import com.example.data.update.UpdateUrlValidator
import com.example.i18n.tr
import com.example.ui.theme.Amber400
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.Sky300
import com.example.ui.theme.Sky400
import com.example.ui.theme.SkyContainer
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate850
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Non-dismissible full-screen mandatory update gate.
 * Completely replaces the app content and consumes the Back gesture so users cannot bypass
 * a detected update even after restarting the app offline.
 */
@Composable
fun UpdateRequiredScreen(
    state: UpdateLockState.Blocked,
    onRetryCheck: () -> Unit,
    onUpdateClick: (() -> Boolean)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    // Consume back button so the mandatory update lock cannot be bypassed
    BackHandler(enabled = true) { }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Slate950, Slate900, Slate950)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp)
            .testTag("mandatory_update_lock_screen"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Slate850,
            border = BorderStroke(1.2.dp, Sky400.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(SkyContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.SystemUpdate,
                        contentDescription = tr("Потрібне оновлення", "Update Required"),
                        tint = Sky400,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Text(
                    text = tr("Потрібне оновлення", "Update Required"),
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = tr(
                        "Доступна нова версія FinData Gym (${state.requiredVersionName}). Щоб продовжити роботу з додатком, будь ласка, встановіть оновлення.",
                        "A new version of FinData Gym (${state.requiredVersionName}) is available. Please install the update to continue using the app."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                // Version delta pill
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Slate900,
                    border = BorderStroke(1.dp, Slate700),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = tr("Поточна версія", "Current Version"),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                            Text(
                                text = "v${state.currentVersionName} (${state.currentVersionCode})",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = tr("Обов’язкова версія", "Required Version"),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                            Text(
                                text = "v${state.requiredVersionName} (${state.requiredVersionCode})",
                                style = MaterialTheme.typography.labelLarge,
                                color = Sky300,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (state.releaseNotes.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Slate900.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, Slate700.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = tr("Що нового:", "What's New:"),
                                style = MaterialTheme.typography.labelMedium,
                                color = Sky300,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = state.releaseNotes,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }

                if (state.isOfflineNow) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AmberContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, Amber400.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mandatory_update_offline_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CloudOff,
                                contentDescription = tr("Немає інтернету", "No internet"),
                                tint = Amber400,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = tr(
                                    "Оновлення було виявлено раніше. Увімкніть інтернет, щоб оновити додаток і розблокувати доступ.",
                                    "An update was detected earlier. Connect to the internet to update the app and unlock access."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                        }
                    }
                }

                if (!state.statusHint.isNullOrBlank()) {
                    Text(
                        text = state.statusHint,
                        style = MaterialTheme.typography.labelMedium,
                        color = Amber400,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Button(
                    onClick = {
                        val launchedNative = onUpdateClick?.invoke() ?: false
                        if (!launchedNative) {
                            openSafeStoreUrl(context, state.storeUrl)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Sky400,
                        contentColor = Slate950
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("mandatory_update_open_store_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.SystemUpdate,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = tr("Оновити додаток", "Update App"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onRetryCheck,
                    enabled = !state.isChecking,
                    border = BorderStroke(1.dp, Slate700),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("mandatory_update_retry_btn")
                ) {
                    if (state.isChecking) {
                        CircularProgressIndicator(
                            color = Sky400,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (state.isChecking) tr("Перевіряємо...", "Checking...") else tr("Перевірити ще раз", "Check Again"),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                }
            }
        }
    }
}

private fun openSafeStoreUrl(context: Context, rawUrl: String) {
    val safeUrl = UpdateUrlValidator.resolveSafeStoreUrl(
        candidate = rawUrl,
        fallback = UpdateUrlValidator.defaultPlayStoreUrl(context.packageName)
    )
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        runCatching {
            val fallbackIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse(UpdateUrlValidator.defaultPlayStoreUrl(context.packageName))
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallbackIntent)
        }
    }
}
