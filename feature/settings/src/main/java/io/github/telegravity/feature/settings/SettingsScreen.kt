package io.github.telegravity.feature.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.R as DsR
import io.github.telegravity.core.designsystem.component.GravityCard
import io.github.telegravity.core.designsystem.component.GravityConfirmDialog
import io.github.telegravity.core.designsystem.component.GravityHeaderAction
import io.github.telegravity.core.designsystem.component.GravityPageBody
import io.github.telegravity.core.designsystem.component.GravityPageHeader
import io.github.telegravity.core.designsystem.component.GravitySelect
import io.github.telegravity.core.designsystem.component.GravitySelectOption
import io.github.telegravity.core.designsystem.component.GravitySwitch
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravityDimens
import io.github.telegravity.core.designsystem.theme.GravityLayout
import io.github.telegravity.core.designsystem.theme.GravityMetrics
import io.github.telegravity.core.designsystem.theme.GravityShapes
import io.github.telegravity.core.designsystem.theme.GravitySpacing
import io.github.telegravity.core.designsystem.theme.currentGravityMetrics
import io.github.telegravity.core.model.AppLanguage

/**
 * Settings entry: a labeled category list, and either a side-by-side detail on wide layouts or
 * a category page on compact ones. Focus starts on the active category and Back leaves a
 * compact detail before the screen.
 */
@Composable
fun SettingsScreen(
    onSignedOut: () -> Unit,
    modifier: Modifier = Modifier,
    appVersion: String = "",
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.signedOut) {
        if (state.signedOut) {
            onSignedOut()
        }
    }

    SettingsContent(
        state = state,
        viewModel = viewModel,
        appVersion = appVersion,
        modifier = modifier
    )
}

@Composable
fun SettingsContent(
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier,
    appVersion: String = ""
) {
    val metrics = currentGravityMetrics(railVisible = true)
    BoxWithConstraints(modifier.fillMaxSize()) {
        val bodyWidth = maxWidth - metrics.contentHorizontalPadding * 2
        val split = GravityLayout.settingsCanSplit(bodyWidth.value.toInt(), LocalDensity.current.fontScale)
        SettingsPane(state, viewModel, appVersion, metrics.copy(settingsSplit = split))
    }
}

@Composable
private fun SettingsPane(
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    appVersion: String,
    metrics: GravityMetrics
) {
    var active by rememberSaveable { mutableStateOf(SettingsCategory.ACCOUNTS) }
    var detailOpen by rememberSaveable { mutableStateOf(false) }
    var detailFocused by remember { mutableStateOf(false) }
    val categoryFocus = remember { FocusRequester() }
    val detailFirstFocus = remember { FocusRequester() }
    val appearanceFocus = rememberSaveable { mutableStateOf(APPEARANCE_FIRST_OPTION) }

    LaunchedEffect(active, detailOpen, metrics.settingsSplit) {
        withFrameNanos { }
        if (detailOpen) {
            detailFirstFocus.requestFocus()
        } else {
            categoryFocus.requestFocus()
        }
    }
    val leaveDetail = {
        detailOpen = false
        if (metrics.settingsSplit) {
            categoryFocus.requestFocus()
        }
        Unit
    }
    BackHandler(enabled = if (metrics.settingsSplit) detailFocused else detailOpen, onBack = leaveDetail)

    val enter: (SettingsCategory) -> Unit = { category ->
        if (metrics.settingsSplit && detailOpen && category == active) {
            detailFirstFocus.requestFocus()
        }
        active = category
        detailOpen = true
    }

    SettingsLayout(
        active = active,
        detailOpen = detailOpen,
        metrics = metrics,
        state = state,
        viewModel = viewModel,
        appVersion = appVersion,
        categoryFocus = categoryFocus,
        detailFirstFocus = detailFirstFocus,
        appearanceFocus = appearanceFocus,
        onEnter = enter,
        onLeaveDetail = leaveDetail,
        onDetailFocusChanged = { focused ->
            detailFocused = focused
            if (focused && active == SettingsCategory.APPEARANCE) detailOpen = true
        }
    )

    BackHandler(
        enabled = active == SettingsCategory.CONNECTION && state.proxyEditor.editing &&
            if (metrics.settingsSplit) detailFocused else detailOpen
    ) {
        viewModel.proxyEditor.close()
    }
    ConfirmationDialogs(state = state, viewModel = viewModel)
}

@Composable
private fun SettingsLayout(
    active: SettingsCategory,
    detailOpen: Boolean,
    metrics: GravityMetrics,
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    appVersion: String,
    categoryFocus: FocusRequester,
    detailFirstFocus: FocusRequester,
    appearanceFocus: MutableState<String>,
    onEnter: (SettingsCategory) -> Unit,
    onLeaveDetail: () -> Unit,
    onDetailFocusChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        GravityPageHeader(
            title = stringResource(R.string.settings_title),
            iconRes = DsR.drawable.gravity_ic_settings,
            titleModifier = Modifier.testTag("settings_title")
        )
        GravityPageBody(metrics) {
            Spacer(Modifier.height(GravitySpacing.md))
            if (metrics.settingsSplit) {
                Row(modifier = Modifier.fillMaxSize()) {
                    Column(modifier = Modifier.weight(0.34f)) {
                        CategoryList(active = active, activeFocus = categoryFocus, onEnter = onEnter)
                    }
                    Spacer(Modifier.width(GravitySpacing.lg))
                    DetailPane(
                        category = active,
                        state = state,
                        viewModel = viewModel,
                        appVersion = appVersion,
                        firstFocus = detailFirstFocus,
                        appearanceFocus = appearanceFocus,
                        onBack = null,
                        modifier = Modifier
                            .weight(0.66f)
                            .onFocusChanged { onDetailFocusChanged(it.hasFocus) }
                            .focusGroup()
                    )
                }
            } else if (detailOpen) {
                DetailPane(
                    category = active,
                    state = state,
                    viewModel = viewModel,
                    appVersion = appVersion,
                    firstFocus = detailFirstFocus,
                    appearanceFocus = appearanceFocus,
                    onBack = onLeaveDetail,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                CategoryList(active = active, activeFocus = categoryFocus, onEnter = onEnter)
            }
        }
    }
}

@Composable
private fun CategoryList(active: SettingsCategory, activeFocus: FocusRequester, onEnter: (SettingsCategory) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(GravityColors.Surface, GravityShapes.card)
            .verticalScroll(rememberScrollState())
            .padding(GravitySpacing.xs),
        verticalArrangement = Arrangement.spacedBy(GravitySpacing.xs)
    ) {
        SettingsCategory.entries.forEach { category ->
            GravityCard(
                onClick = { onEnter(category) },
                selected = category == active,
                background = Color.Transparent,
                contentPadding = PaddingValues(GravitySpacing.sm),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (category == active) Modifier.focusRequester(activeFocus) else Modifier)
                    .testTag("settings_category_${category.name.lowercase()}")
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(GravitySpacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.width(3.dp).height(GravitySpacing.lg)
                            .background(
                                if (category == active) GravityColors.Accent else Color.Transparent,
                                GravityShapes.pill
                            )
                    )
                    Icon(
                        painter = painterResource(category.iconRes),
                        contentDescription = null,
                        tint = if (category == active) GravityColors.Accent else GravityColors.TextSecondary,
                        modifier = Modifier.width(GravityDimens.iconSize)
                    )
                    Text(
                        text = stringResource(category.labelRes),
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (category == active) GravityColors.Accent else GravityColors.TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailPane(
    category: SettingsCategory,
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    appVersion: String,
    firstFocus: FocusRequester,
    appearanceFocus: MutableState<String>,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxSize().testTag("settings_detail")) {
        DetailHeader(category = category, onBack = onBack)
        Spacer(Modifier.height(GravitySpacing.md))
        DetailContent(
            category = category,
            state = state,
            viewModel = viewModel,
            appVersion = appVersion,
            firstFocus = firstFocus,
            appearanceFocus = appearanceFocus,
            modifier = Modifier.fillMaxWidth().weight(1f)
        )
    }
}

@Composable
private fun DetailContent(
    category: SettingsCategory,
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    appVersion: String,
    firstFocus: FocusRequester,
    appearanceFocus: MutableState<String>,
    modifier: Modifier = Modifier
) {
    val readOnly = category == SettingsCategory.PRIVACY || category == SettingsCategory.ABOUT
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .then(if (readOnly) Modifier.focusRequester(firstFocus).focusable() else Modifier)
    ) {
        when (category) {
            SettingsCategory.ACCOUNTS -> {
                AccountSection(state)
                AccountsSection(
                    accounts = state.accounts,
                    onSwitch = viewModel::switchAccount,
                    onAdd = viewModel::addAccount,
                    onRequestRemove = viewModel::requestRemoveAccount,
                    onConfirmRemove = viewModel::confirmRemoveAccount,
                    onCancelRemove = viewModel::cancelRemoveAccount,
                    inlineConfirmation = false,
                    firstFocus = firstFocus
                )
                LogoutSection(state, viewModel)
            }
            SettingsCategory.APPEARANCE -> AppearanceSection(
                appearance = state.appearance,
                firstFocus = firstFocus,
                focusedOption = appearanceFocus.value,
                onOptionFocused = { appearanceFocus.value = it },
                onChange = viewModel::changeAppearance
            )
            SettingsCategory.LANGUAGE -> LanguageSection(state.language, viewModel, firstFocus)
            SettingsCategory.CONNECTION -> ProxySection(
                proxy = state.proxy,
                editor = state.proxyEditor,
                onOpen = { viewModel.proxyEditor.open(state.proxy) },
                onClose = viewModel.proxyEditor::close,
                onEdit = viewModel.proxyEditor::edit,
                onSave = viewModel.proxyEditor::save,
                onTest = viewModel.proxyEditor::test,
                firstFocus = firstFocus
            )
            SettingsCategory.STORAGE -> StorageSection(state, viewModel, firstFocus)
            SettingsCategory.PLAYBACK -> PlaybackSection(
                resumePlayback = state.resumePlayback,
                onSetResumePlayback = viewModel::setResumePlayback,
                firstFocus = firstFocus
            )
            SettingsCategory.PRIVACY -> {
                SectionTitle(stringResource(R.string.settings_privacy_title))
                Text(
                    text = stringResource(R.string.settings_privacy_body),
                    modifier = Modifier.testTag("settings_privacy_body"),
                    style = MaterialTheme.typography.bodyLarge,
                    color = GravityColors.TextSecondary
                )
            }
            SettingsCategory.ABOUT -> AboutSection(appVersion)
        }
        state.error?.let {
            Spacer(Modifier.height(GravitySpacing.md))
            GravityCard(onClick = viewModel::dismissError, modifier = Modifier.testTag("settings_error")) {
                Text(
                    text = stringResource(R.string.settings_error),
                    style = MaterialTheme.typography.bodyLarge,
                    color = GravityColors.Error
                )
            }
        }
    }
}

/** The category title, with a Back control on the compact page form. */
@Composable
private fun DetailHeader(category: SettingsCategory, onBack: (() -> Unit)?) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) {
            GravityHeaderAction(
                label = stringResource(R.string.settings_back),
                iconRes = DsR.drawable.gravity_ic_back,
                onClick = onBack,
                modifier = Modifier.testTag("settings_back")
            )
        } else {
            Icon(
                painter = painterResource(category.iconRes),
                contentDescription = null,
                tint = GravityColors.Accent,
                modifier = Modifier.width(GravityDimens.iconSize)
            )
        }
        Spacer(Modifier.width(GravitySpacing.sm))
        Text(
            text = stringResource(category.labelRes),
            modifier = Modifier
                .weight(1f)
                .semantics { heading() }
                .testTag("settings_detail_title"),
            style = MaterialTheme.typography.headlineLarge,
            color = GravityColors.TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * One confirmation dialog for cache clearing, account removal and sign-out. Cancel holds the
 * initial focus, and a running operation disables both actions so it cannot be submitted twice.
 */
@Composable
private fun ConfirmationDialogs(state: SettingsUiState, viewModel: SettingsViewModel) {
    when {
        state.confirmingClearCache -> GravityConfirmDialog(
            title = stringResource(R.string.settings_clear_cache_title),
            body = stringResource(R.string.settings_clear_cache_body),
            confirmLabel = stringResource(R.string.settings_clear_cache_confirm),
            cancelLabel = stringResource(R.string.settings_clear_cache_cancel),
            onConfirm = viewModel::confirmClearCache,
            onCancel = viewModel::cancelClearCache,
            confirmTag = "settings_clear_cache_confirm",
            cancelTag = "settings_clear_cache_cancel",
            running = state.clearingCache,
            runningLabel = stringResource(R.string.settings_clearing_cache)
        )
        state.confirmingLogout -> GravityConfirmDialog(
            title = stringResource(R.string.settings_logout_title),
            body = stringResource(R.string.settings_logout_confirm_body),
            confirmLabel = stringResource(R.string.settings_logout_confirm),
            cancelLabel = stringResource(R.string.settings_logout_cancel),
            onConfirm = viewModel::confirmLogout,
            onCancel = viewModel::cancelLogout,
            confirmTag = "settings_logout_confirm",
            cancelTag = "settings_logout_cancel",
            running = state.loggingOut,
            runningLabel = stringResource(R.string.settings_logging_out)
        )
        state.accounts.confirmingRemove -> GravityConfirmDialog(
            title = stringResource(R.string.settings_accounts_remove_title),
            body = stringResource(
                R.string.settings_accounts_remove_confirm_body,
                slotNumber(state.accounts.removeTarget ?: state.accounts.activeSlot)
            ),
            confirmLabel = stringResource(R.string.settings_accounts_remove_confirm),
            cancelLabel = stringResource(R.string.settings_accounts_remove_cancel),
            onConfirm = viewModel::confirmRemoveAccount,
            onCancel = viewModel::cancelRemoveAccount,
            confirmTag = "settings_accounts_remove_confirm",
            cancelTag = "settings_accounts_remove_cancel",
            running = state.accounts.removing,
            runningLabel = stringResource(R.string.settings_accounts_removing)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StorageSection(state: SettingsUiState, viewModel: SettingsViewModel, firstFocus: FocusRequester?) {
    SectionTitle(stringResource(R.string.settings_storage_title))
    Text(
        text = stringResource(R.string.settings_storage_hint),
        style = MaterialTheme.typography.bodyLarge,
        color = GravityColors.TextSecondary
    )
    Spacer(Modifier.height(GravitySpacing.md))
    Text(
        text = stringResource(R.string.settings_cache_limit_title),
        style = MaterialTheme.typography.titleMedium,
        color = GravityColors.TextPrimary
    )
    Spacer(Modifier.height(GravitySpacing.xs))
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(GravitySpacing.sm),
        verticalArrangement = Arrangement.spacedBy(GravitySpacing.xs)
    ) {
        CACHE_LIMIT_OPTIONS.forEachIndexed { index, mib ->
            ChoiceOption(
                label = stringResource(R.string.settings_cache_limit_option, mib),
                selected = state.cacheLimitMiB == mib,
                tag = "settings_cache_limit_$mib",
                focusRequester = firstFocus.takeIf { index == 0 },
                onClick = { viewModel.setCacheLimit(mib) }
            )
        }
    }
    Text(
        text = stringResource(R.string.settings_cache_limit_hint),
        style = MaterialTheme.typography.bodyLarge,
        color = GravityColors.TextSecondary
    )
    Spacer(Modifier.height(GravitySpacing.md))
    GravityCard(
        onClick = viewModel::requestClearCache,
        enabled = !state.clearingCache,
        modifier = Modifier.testTag("settings_clear_cache")
    ) {
        Text(
            text = stringResource(
                if (state.clearingCache) {
                    R.string.settings_clearing_cache
                } else {
                    R.string.settings_clear_cache
                }
            ),
            style = MaterialTheme.typography.titleMedium,
            color = GravityColors.TextPrimary
        )
    }
    if (state.cacheCleared) {
        Spacer(Modifier.height(GravitySpacing.xs))
        Text(
            text = stringResource(R.string.settings_cache_cleared),
            modifier = Modifier.testTag("settings_cache_cleared"),
            style = MaterialTheme.typography.bodyLarge,
            color = GravityColors.Accent
        )
    }
}

/**
 * The player reads this before every start, so turning resume off opens the next media at the
 * beginning without deleting recorded progress.
 */
@Composable
internal fun PlaybackSection(
    resumePlayback: Boolean,
    onSetResumePlayback: (Boolean) -> Unit,
    firstFocus: FocusRequester? = null
) {
    GravitySwitch(
        label = stringResource(R.string.settings_playback_resume),
        checked = resumePlayback,
        onCheckedChange = onSetResumePlayback,
        modifier = Modifier.testTag("settings_playback_resume")
            .then(if (firstFocus != null) Modifier.focusRequester(firstFocus) else Modifier)
    )
    Spacer(Modifier.height(GravitySpacing.sm))
    Text(
        text = stringResource(R.string.settings_playback_resume_hint),
        style = MaterialTheme.typography.bodyLarge,
        color = GravityColors.TextSecondary
    )
}

@Composable
private fun AboutSection(appVersion: String) {
    SectionTitle(stringResource(R.string.settings_about_title))
    Text(
        text = stringResource(R.string.settings_about_body),
        modifier = Modifier.testTag("settings_about_body"),
        style = MaterialTheme.typography.bodyLarge,
        color = GravityColors.TextSecondary
    )
    if (appVersion.isNotBlank()) {
        Spacer(Modifier.height(GravitySpacing.sm))
        Text(
            text = stringResource(R.string.settings_about_version, appVersion),
            modifier = Modifier.testTag("settings_about_version"),
            style = MaterialTheme.typography.bodyLarge,
            color = GravityColors.TextPrimary
        )
    }
    Spacer(Modifier.height(GravitySpacing.sm))
    Text(
        text = stringResource(R.string.settings_about_notices),
        modifier = Modifier.testTag("settings_about_notices"),
        style = MaterialTheme.typography.bodyLarge,
        color = GravityColors.TextSecondary
    )
}

@Composable
private fun LanguageSection(language: AppLanguage, viewModel: SettingsViewModel, firstFocus: FocusRequester? = null) {
    GravitySelect(
        label = stringResource(R.string.settings_language_title),
        selectedValue = language,
        options = listOf(
            GravitySelectOption(
                AppLanguage.SYSTEM,
                stringResource(R.string.settings_language_system),
                "settings_language_system"
            ),
            GravitySelectOption(
                AppLanguage.ENGLISH,
                stringResource(R.string.settings_language_english),
                "settings_language_english"
            ),
            GravitySelectOption(
                AppLanguage.RUSSIAN,
                stringResource(R.string.settings_language_russian),
                "settings_language_russian"
            )
        ),
        onSelect = viewModel::setLanguage,
        modifier = Modifier.testTag("settings_language_select")
            .then(if (firstFocus != null) Modifier.focusRequester(firstFocus) else Modifier)
    )
}

@Composable
internal fun ChoiceOption(
    label: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
    focusRequester: FocusRequester? = null
) {
    GravityCard(
        onClick = onClick,
        // Colour alone must not carry the selection for TalkBack, so publish it as state.
        modifier = Modifier
            .testTag(tag)
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .semantics { this.selected = selected }
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (selected) GravityColors.Accent else GravityColors.TextPrimary
        )
    }
}

@Composable
internal fun SectionTitle(text: String) {
    Spacer(Modifier.height(GravitySpacing.lg))
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = GravityColors.TextSecondary
    )
    Spacer(Modifier.height(GravitySpacing.xs))
}

private val CACHE_LIMIT_OPTIONS = listOf(256, 512, 1024, 2048)
