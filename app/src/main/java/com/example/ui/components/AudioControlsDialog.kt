package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.audio.AudioSettings
import com.example.i18n.tr
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Sky300
import com.example.ui.theme.Sky400
import com.example.ui.theme.SkyContainer
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate850
import com.example.ui.theme.Slate900
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AudioControlsDialog(
    settings: AudioSettings,
    onToggleUiSfx: (Boolean) -> Unit,
    onToggleLessonCues: (Boolean) -> Unit,
    onToggleVisualMusic: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Slate850,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = null,
                    tint = Sky400,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = tr("Звук і музика", "Sound & Music"),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AudioToggleRow(
                    icon = Icons.Filled.TouchApp,
                    title = tr("Звуки інтерфейсу", "UI Sound Effects"),
                    subtitle = tr(
                        "Тактильні кліки, XP, серія та перемоги",
                        "Tactile clicks, XP gains, streaks & victories"
                    ),
                    checked = settings.uiSfxEnabled,
                    onCheckedChange = onToggleUiSfx,
                    testTag = "audio_toggle_ui_sfx"
                )
                AudioToggleRow(
                    icon = Icons.Filled.NotificationsActive,
                    title = tr("Сигнали уваги в уроках", "Lesson Attention Cues"),
                    subtitle = tr(
                        "Переходи сцен, червоні баги та рішення",
                        "Scene transitions, red flags & solutions"
                    ),
                    checked = settings.lessonCuesEnabled,
                    onCheckedChange = onToggleLessonCues,
                    testTag = "audio_toggle_lesson_cues"
                )
                AudioToggleRow(
                    icon = Icons.Filled.MusicNote,
                    title = tr("Музика у візуалізаціях", "Visualizations Music"),
                    subtitle = tr(
                        "Спокійний coding lo-fi синтезатор (авто-притишення під озвучку)",
                        "Calm coding lo-fi synth (auto-ducks during voiceover)"
                    ),
                    checked = settings.visualMusicEnabled,
                    onCheckedChange = onToggleVisualMusic,
                    testTag = "audio_toggle_visual_music"
                )
                Text(
                    text = tr(
                        "Працює на 100% офлайн і автоматично зупиняється при згортанні додатку або дзвінку.",
                        "Works 100% offline and pauses automatically when minimized or during calls."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("audio_dialog_close_btn")
            ) {
                Text(
                    text = tr("Готово", "Done"),
                    color = Sky300,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}

@Composable
private fun AudioToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Slate900,
        border = BorderStroke(1.dp, if (checked) Sky400.copy(alpha = 0.45f) else Slate700),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (checked) Sky400 else TextMuted,
                modifier = Modifier.size(20.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Slate900,
                    checkedTrackColor = Emerald400,
                    uncheckedThumbColor = TextSecondary,
                    uncheckedTrackColor = Slate800,
                    uncheckedBorderColor = Slate700
                ),
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}
