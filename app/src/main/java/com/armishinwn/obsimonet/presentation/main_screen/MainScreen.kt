package com.armishinwn.obsimonet.presentation.main_screen

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.armishinwn.obsimonet.R
import com.armishinwn.obsimonet.common.MonetScheme
import com.armishinwn.obsimonet.engine.MonetPaletteProvider
import com.armishinwn.obsimonet.presentation.main_screen.components.AboutCard
import com.armishinwn.obsimonet.presentation.main_screen.components.HowToUseSheet
import com.armishinwn.obsimonet.presentation.main_screen.components.ObsiMonetTopAppBar
import com.armishinwn.obsimonet.presentation.main_screen.components.PaletteCard
import com.armishinwn.obsimonet.presentation.main_screen.components.SettingsCard
import com.armishinwn.obsimonet.presentation.main_screen.components.ThemeActionCard
import com.armishinwn.obsimonet.presentation.main_screen.components.VaultCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun MainScreen(
    viewModel: MainScreenViewModel,
    onOpenImagePalette: () -> Unit,
    onEditPalette: (Int) -> Unit,
) {
    val context = LocalContext.current
    val vaultState by viewModel.vaultState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val allPalettes by viewModel.allPalettes.collectAsStateWithLifecycle()
    val selectedPaletteId by viewModel.selectedPaletteId.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showGuideSheet by remember { mutableStateOf(false) }

    var systemSnapshot by remember { mutableStateOf(MonetPaletteProvider.readSystemSnapshot(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        systemSnapshot = MonetPaletteProvider.readSystemSnapshot(context)
        viewModel.refreshVaultState()
    }

    val vaultPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) {
            viewModel.onVaultSelected(uri)
        }
    }

    val exportChooserTitle = stringResource(R.string.theme_export_chooser)
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
                is UiEvent.ShareCss -> {
                    context.startActivity(Intent.createChooser(event.intent, exportChooserTitle))
                }
                is UiEvent.PromptSelectVault -> {
                    vaultPickerLauncher.launch(null)
                }
            }
        }
    }

    if (showGuideSheet) {
        HowToUseSheet(onDismiss = { showGuideSheet = false })
    }

    val selectedCustomPalette = remember(allPalettes, selectedPaletteId) {
        allPalettes.find { it.id == selectedPaletteId }
    }
    val activePaletteLabel = selectedCustomPalette?.name
        ?: stringResource(R.string.palette_card_system_label)

    // Compute expected CSS off main thread to verify whether the vault snippet is up to date
    val expectedCss by produceState<String?>(
        initialValue = null,
        selectedCustomPalette,
        systemSnapshot,
        settings,
    ) {
        value = withContext(Dispatchers.Default) {
            viewModel.computeExpectedCss(context, systemSnapshot, selectedCustomPalette, settings)
        }
    }

    val syncStatus = remember(vaultState, expectedCss) {
        viewModel.computeSyncStatus(vaultState, expectedCss)
    }

    val dualPreview = remember(selectedCustomPalette, systemSnapshot, settings) {
        val isSystem = selectedCustomPalette == null
        val seed = selectedCustomPalette?.argbColor ?: systemSnapshot.seedArgb
        val scheme = selectedCustomPalette?.let { MonetScheme.fromName(it.scheme) }
            ?: MonetScheme.TONAL_SPOT
        MonetPaletteProvider.buildDualPreview(
            seedArgb = seed,
            scheme = scheme,
            contrastLevel = settings.contrastLevel.value,
            isAmoled = settings.isAmoled,
            systemSnapshot = if (isSystem) systemSnapshot else null,
        )
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            ObsiMonetTopAppBar(
                scrollBehavior = scrollBehavior,
                onOpenGuide = { showGuideSheet = true },
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        LazyVerticalStaggeredGrid(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            columns = StaggeredGridCells.Adaptive(400.dp),
            contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
        ) {
            item(key = "vault") {
                VaultCard(
                    vaultState = vaultState,
                    onSelectVault = { vaultPickerLauncher.launch(null) },
                    onDisconnectVault = { viewModel.disconnectVault() },
                )
            }

            item(key = "theme_action") {
                ThemeActionCard(
                    vaultState = vaultState,
                    syncStatus = syncStatus,
                    snippetFileName = settings.snippetFileName,
                    activePaletteLabel = activePaletteLabel,
                    preview = dualPreview,
                    isBusy = isBusy,
                    onInjectClick = { viewModel.injectIntoVault(context) },
                    onActivateConfirm = { viewModel.activateSnippetInVault(context) },
                    onExportClick = { viewModel.exportCss(context) },
                )
            }

            item(key = "palette") {
                PaletteCard(
                    systemSnapshot = systemSnapshot,
                    allPalettes = allPalettes,
                    selectedPaletteId = selectedPaletteId,
                    onSelectPalette = { viewModel.selectPalette(it) },
                    onDeletePalette = { viewModel.deletePalette(it) },
                    onEditPalette = { onEditPalette(it.id) },
                    onOpenImagePalette = onOpenImagePalette,
                )
            }

            item(key = "settings") {
                SettingsCard(
                    settings = settings,
                    onAmoledChange = { viewModel.setAmoled(it) },
                    onContrastChange = { viewModel.setContrastLevel(it) },
                    onSnippetNameChange = { viewModel.setSnippetName(it) },
                )
            }

            item(key = "about") {
                AboutCard(onOpenGuide = { showGuideSheet = true })
            }
        }
    }
}
