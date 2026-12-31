package com.armishinwn.obsimonet.presentation.main_screen.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ToggleOn
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.armishinwn.obsimonet.R
import com.armishinwn.obsimonet.engine.DualModePreview
import com.armishinwn.obsimonet.engine.PreviewSwatch
import com.armishinwn.obsimonet.vault.VaultState

enum class ThemeSyncStatus {
    NO_VAULT,
    NOT_INJECTED,
    OUTDATED,
    NEEDS_ACTIVATION,
    UP_TO_DATE,
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemeActionCard(
    vaultState: VaultState,
    syncStatus: ThemeSyncStatus,
    snippetFileName: String,
    activePaletteLabel: String,
    preview: DualModePreview,
    isBusy: Boolean,
    onInjectClick: () -> Unit,
    onActivateConfirm: () -> Unit,
    onExportClick: () -> Unit,
) {
    val isVaultReady = vaultState is VaultState.Ready
    val alreadyInstalled = (vaultState as? VaultState.Ready)?.snippetInstalled == true
    var showActivateWarning by remember { mutableStateOf(false) }

    if (showActivateWarning) {
        AlertDialog(
            onDismissRequest = { showActivateWarning = false },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                )
            },
            title = { Text(stringResource(R.string.activate_dialog_title)) },
            text = {
                Text(stringResource(R.string.activate_dialog_message, snippetFileName))
            },
            confirmButton = {
                Button(
                    onClick = {
                        showActivateWarning = false
                        onActivateConfirm()
                    },
                    shape = RoundedCornerShape(50),
                ) {
                    Text(stringResource(R.string.activate_dialog_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showActivateWarning = false }) {
                    Text(stringResource(R.string.palette_card_delete_cancel))
                }
            },
        )
    }

    BasicCard(
        title = R.string.theme_card_title,
        icon = Icons.Outlined.AutoAwesome,
        trailing = {
            StatusBadge(
                syncStatus = syncStatus,
                activePaletteLabel = activePaletteLabel,
            )
        },
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = stringResource(R.string.theme_card_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Live Light & Dark Obsidian mini-preview
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ObsidianMiniPreview(
                label = stringResource(R.string.theme_preview_light),
                swatch = preview.light,
                isLight = true,
                modifier = Modifier.weight(1f),
            )
            ObsidianMiniPreview(
                label = stringResource(R.string.theme_preview_dark),
                swatch = preview.dark,
                isLight = false,
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onInjectClick,
                enabled = !isBusy,
                shape = RoundedCornerShape(50),
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Icon(
                        imageVector = if (syncStatus == ThemeSyncStatus.UP_TO_DATE) {
                            Icons.Rounded.CheckCircle
                        } else {
                            Icons.Outlined.Download
                        },
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(
                        when {
                            syncStatus == ThemeSyncStatus.UP_TO_DATE -> R.string.theme_reinject_button
                            alreadyInstalled -> R.string.theme_reinject_button
                            else -> R.string.theme_inject_button
                        }
                    ),
                )
            }

            FilledTonalButton(
                onClick = {
                    if (isVaultReady) {
                        showActivateWarning = true
                    } else {
                        onInjectClick()
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(50),
            ) {
                Icon(
                    imageVector = Icons.Outlined.ToggleOn,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.theme_activate_button))
            }

            OutlinedButton(
                onClick = onExportClick,
                enabled = !isBusy,
                shape = RoundedCornerShape(50),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Share,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.theme_export_button))
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = if (isVaultReady) {
                stringResource(R.string.theme_inject_hint, snippetFileName)
            } else {
                stringResource(R.string.theme_inject_need_vault)
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun StatusBadge(
    syncStatus: ThemeSyncStatus,
    activePaletteLabel: String,
) {
    when (syncStatus) {
        ThemeSyncStatus.UP_TO_DATE -> {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = stringResource(R.string.theme_status_up_to_date),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }

        ThemeSyncStatus.NEEDS_ACTIVATION -> {
            Text(
                text = stringResource(R.string.theme_status_needs_activation),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.secondaryContainer)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }

        ThemeSyncStatus.OUTDATED -> {
            Text(
                text = stringResource(R.string.theme_status_outdated),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.errorContainer)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }

        ThemeSyncStatus.NOT_INJECTED, ThemeSyncStatus.NO_VAULT -> {
            Text(
                text = activePaletteLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.tertiaryContainer)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun ObsidianMiniPreview(
    label: String,
    swatch: PreviewSwatch,
    isLight: Boolean,
    modifier: Modifier = Modifier,
) {
    val borderColor = if (isLight) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.12f)
    val mutedText = if (isLight) Color(0xFF3E3D42) else Color(0xFFD2CFD6)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(swatch.surface)
            .border(1.dp, borderColor, RoundedCornerShape(22.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = swatch.primary,
            )
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(swatch.tertiary),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(swatch.surfaceContainer)
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.72f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(swatch.primary),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(mutedText.copy(alpha = 0.45f)),
            )
            Box(
                modifier = Modifier
                    .width(42.dp)
                    .height(10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(swatch.secondaryContainer),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
                .clip(RoundedCornerShape(50))
                .background(swatch.barBg)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            repeat(4) { idx ->
                Box(
                    modifier = Modifier
                        .size(if (idx == 1) 10.dp else 6.dp)
                        .clip(CircleShape)
                        .background(
                            if (idx == 1) swatch.primary else swatch.onPrimary.copy(alpha = 0.45f)
                        ),
                )
            }
        }
    }
}
