package com.armishinwn.obsimonet.presentation.main_screen.components

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.armishinwn.obsimonet.common.Constants
import com.armishinwn.obsimonet.common.MonetScheme
import com.armishinwn.obsimonet.data.local.PaletteEntity
import com.armishinwn.obsimonet.engine.MonetPaletteProvider
import com.armishinwn.obsimonet.engine.SystemDynamicSnapshot
import com.armishinwn.obsimonet.presentation.components.LabeledPaletteCircle
import com.armishinwn.obsimonet.presentation.components.PaletteCircle
import com.armishinwn.obsimonet.presentation.components.TonalPaletteStrips
import kotlinx.coroutines.launch

@Composable
fun PaletteCard(
    systemSnapshot: SystemDynamicSnapshot,
    allPalettes: List<PaletteEntity>,
    selectedPaletteId: Int,
    onSelectPalette: (Int) -> Unit,
    onDeletePalette: (PaletteEntity) -> Unit,
    onEditPalette: (PaletteEntity) -> Unit,
    onOpenImagePalette: () -> Unit,
) {
    val systemA1 = Color(systemSnapshot.accent1_600)
    val systemA2 = Color(systemSnapshot.accent2_600)
    val systemA3 = Color(systemSnapshot.accent3_600)

    var previewIsSystem by remember { mutableStateOf(false) }
    var previewEntity by remember { mutableStateOf<PaletteEntity?>(null) }
    val isShowingPreview = previewIsSystem || previewEntity != null

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    fun dismissPreview() {
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            previewIsSystem = false
            previewEntity = null
        }
    }

    var paletteToDelete by remember { mutableStateOf<PaletteEntity?>(null) }

    if (paletteToDelete != null) {
        AlertDialog(
            onDismissRequest = { paletteToDelete = null },
            title = { Text(stringResource(R.string.palette_card_delete_title)) },
            text = { Text(paletteToDelete!!.name) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeletePalette(paletteToDelete!!)
                        paletteToDelete = null
                        dismissPreview()
                    },
                ) {
                    Text(stringResource(R.string.palette_card_delete_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { paletteToDelete = null }) {
                    Text(stringResource(R.string.palette_card_delete_cancel))
                }
            },
        )
    }

    if (isShowingPreview) {
        val previewArgb = if (previewIsSystem) systemSnapshot.seedArgb else previewEntity!!.argbColor
        val previewName = if (previewIsSystem) {
            stringResource(R.string.palette_card_system_label)
        } else {
            previewEntity!!.name
        }
        val previewScheme = if (previewIsSystem) {
            MonetScheme.TONAL_SPOT
        } else {
            MonetScheme.fromName(previewEntity!!.scheme)
        }

        PalettePreviewSheet(
            sheetState = sheetState,
            previewArgb = previewArgb,
            previewName = previewName,
            previewScheme = previewScheme,
            isSystem = previewIsSystem,
            onDismiss = {
                previewIsSystem = false
                previewEntity = null
            },
            onApply = {
                onSelectPalette(if (previewIsSystem) Constants.SYSTEM_PALETTE_ID else previewEntity!!.id)
                dismissPreview()
            },
            onDelete = { paletteToDelete = previewEntity },
            onEdit = {
                val entity = previewEntity
                if (entity != null) {
                    onEditPalette(entity)
                    dismissPreview()
                }
            },
        )
    }

    BasicCard(
        title = R.string.palette_card_title,
        icon = Icons.Outlined.Palette,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LabeledPaletteCircle(
                topColor = systemA1,
                bottomLeftColor = systemA2,
                bottomRightColor = systemA3,
                isSelected = selectedPaletteId == Constants.SYSTEM_PALETTE_ID,
                onClick = { previewIsSystem = true },
                label = stringResource(R.string.palette_card_system_label),
            )

            allPalettes.forEach { palette ->
                val paletteScheme = remember(palette.scheme) { MonetScheme.fromName(palette.scheme) }
                val (a1, a2, a3) = remember(palette.argbColor, paletteScheme) {
                    MonetPaletteProvider.paletteExampleTriple(palette.argbColor, paletteScheme)
                }
                LabeledPaletteCircle(
                    topColor = a1,
                    bottomLeftColor = a2,
                    bottomRightColor = a3,
                    isSelected = selectedPaletteId == palette.id,
                    onClick = { previewEntity = palette },
                    label = palette.name,
                )
            }

            AddPaletteButton(onClick = onOpenImagePalette)
        }
    }
}

@Composable
private fun PalettePreviewSheet(
    sheetState: SheetState,
    previewArgb: Int,
    previewName: String,
    previewScheme: MonetScheme,
    isSystem: Boolean,
    onDismiss: () -> Unit,
    onApply: () -> Unit,
    onDelete: () -> Unit,
    onEdit: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            val (a1, a2, a3) = remember(previewArgb, previewScheme) {
                MonetPaletteProvider.paletteExampleTriple(previewArgb, previewScheme)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                PaletteCircle(
                    topColor = a1,
                    bottomLeftColor = a2,
                    bottomRightColor = a3,
                    circleSize = 64.dp,
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(previewName, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = if (isSystem) {
                            stringResource(R.string.palette_system_subtitle)
                        } else {
                            stringResource(previewScheme.labelRes)
                        },
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            val palettes = remember(previewArgb, previewScheme) {
                MonetPaletteProvider.getTonalPalettes(previewArgb, previewScheme)
            }
            TonalPaletteStrips(palettes = palettes)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!isSystem) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onDelete,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(50),
                        ) {
                            Text(stringResource(R.string.palette_card_delete_confirm))
                        }
                        OutlinedButton(
                            onClick = onEdit,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(50),
                        ) {
                            Text(stringResource(R.string.palette_card_edit))
                        }
                    }
                }
                Button(
                    onClick = onApply,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(50),
                ) {
                    Text(stringResource(R.string.palette_card_apply))
                }
            }
        }
    }
}

@Composable
private fun AddPaletteButton(onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(62.dp)
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = stringResource(R.string.palette_card_add_label),
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
        Text(
            text = stringResource(R.string.palette_card_add_label),
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
