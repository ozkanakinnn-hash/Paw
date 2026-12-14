package com.example.ui.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.brand.BrandConfig
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.CloudText
import com.example.core.i18n.LocalEffectiveLocale
import com.example.core.i18n.LocalizationRegistry
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppSettings
import com.example.domain.model.DateFormatPreference
import com.example.domain.model.ThemeMode
import com.example.domain.model.TimeFormatPreference
import com.example.domain.model.WeightUnit
import com.example.ui.components.CenteredMaxWidthColumn
import com.example.ui.theme.PawLifeTokens
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onUpdateLanguage: (AppLanguage) -> Unit,
    onUpdateThemeMode: (ThemeMode) -> Unit,
    onUpdateWeightUnit: (WeightUnit) -> Unit,
    onUpdateDateFormat: (DateFormatPreference) -> Unit,
    onUpdateTimeFormat: (TimeFormatPreference) -> Unit,
    onDeleteAllData: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenCloud: (() -> Unit)? = null
) {
    val strings = LocalAppStrings.current
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showDeleteAllDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.settingsTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.back
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        CenteredMaxWidthColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("settings_screen"),
                contentPadding = PaddingValues(PawLifeTokens.SpaceMD),
                verticalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceMD)
            ) {
                if(onOpenCloud!=null) item {
                    Card(modifier=Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.primaryContainer)) {
                        TextButton(onClick=onOpenCloud,modifier=Modifier.fillMaxWidth().padding(8.dp)) {
                            Text(CloudText.forLocale(LocalEffectiveLocale.current).getValue("title"),style=MaterialTheme.typography.titleMedium)
                        }
                    }
                }
                // Section: General (Language & Theme)
                item {
                    SettingsSectionCard(title = strings.settingsSectionGeneral) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showLanguageDialog = true }
                                .padding(vertical = PawLifeTokens.SpaceXS)
                                .testTag("settings_language_row"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(PawLifeTokens.SpaceSM))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.settingLanguage,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = if (settings.language == AppLanguage.SYSTEM) {
                                        strings.settingLanguageSystem
                                    } else {
                                        settings.language.nativeLabel
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.padding(vertical = PawLifeTokens.SpaceXS)
                        )

                        Text(
                            text = strings.settingTheme,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(modifier = Modifier.height(PawLifeTokens.SpaceXS))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceXS),
                            verticalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceXS)
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                val label = when (mode) {
                                    ThemeMode.SYSTEM -> strings.themeSystem
                                    ThemeMode.LIGHT -> strings.themeLight
                                    ThemeMode.DARK -> strings.themeDark
                                }
                                FilterChip(
                                    selected = settings.themeMode == mode,
                                    onClick = { onUpdateThemeMode(mode) },
                                    label = { Text(text = label) },
                                    modifier = Modifier.testTag("settings_theme_${mode.storageKey}")
                                )
                            }
                        }
                    }
                }

                item { com.example.ui.screens.care.NotificationSettings() }

                // Section: Units & Formatting
                item {
                    SettingsSectionCard(title = strings.settingsSectionUnitsFormat) {
                        Text(
                            text = strings.settingWeightUnit,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(modifier = Modifier.height(PawLifeTokens.SpaceXS))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceXS),
                            verticalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceXS)
                        ) {
                            FilterChip(
                                selected = settings.weightUnit == WeightUnit.KG,
                                onClick = { onUpdateWeightUnit(WeightUnit.KG) },
                                label = { Text(text = strings.unitKilograms) },
                                modifier = Modifier.testTag("settings_unit_kg")
                            )
                            FilterChip(
                                selected = settings.weightUnit == WeightUnit.LB,
                                onClick = { onUpdateWeightUnit(WeightUnit.LB) },
                                label = { Text(text = strings.unitPounds) },
                                modifier = Modifier.testTag("settings_unit_lb")
                            )
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.padding(vertical = PawLifeTokens.SpaceSM)
                        )

                        Text(
                            text = strings.settingDateFormat,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(modifier = Modifier.height(PawLifeTokens.SpaceXS))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceXS),
                            verticalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceXS)
                        ) {
                            DateFormatPreference.entries.forEach { pref ->
                                FilterChip(
                                    selected = settings.dateFormat == pref,
                                    onClick = { onUpdateDateFormat(pref) },
                                    label = { Text(text = pref.patternExample) },
                                    modifier = Modifier.testTag("settings_date_${pref.storageKey}")
                                )
                            }
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.padding(vertical = PawLifeTokens.SpaceSM)
                        )

                        Text(
                            text = strings.settingTimeFormat,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(modifier = Modifier.height(PawLifeTokens.SpaceXS))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceXS),
                            verticalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceXS)
                        ) {
                            FilterChip(
                                selected = settings.timeFormat == TimeFormatPreference.HOUR_24,
                                onClick = { onUpdateTimeFormat(TimeFormatPreference.HOUR_24) },
                                label = { Text(text = strings.time24Hour) },
                                modifier = Modifier.testTag("settings_time_24h")
                            )
                            FilterChip(
                                selected = settings.timeFormat == TimeFormatPreference.HOUR_12,
                                onClick = { onUpdateTimeFormat(TimeFormatPreference.HOUR_12) },
                                label = { Text(text = strings.time12Hour) },
                                modifier = Modifier.testTag("settings_time_12h")
                            )
                        }
                    }
                }

                // Section: Local Data Management
                item {
                    SettingsSectionCard(title = strings.settingsSectionData) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showDeleteAllDialog = true }
                                .padding(vertical = PawLifeTokens.SpaceXS)
                                .testTag("settings_delete_all_button"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteForever,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.width(PawLifeTokens.SpaceSM))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.settingDeleteAllData,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = strings.settingDeleteAllDataSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Section: About
                item {
                    SettingsSectionCard(title = strings.settingsSectionAbout) {
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(PawLifeTokens.SpaceSM))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.settingAboutTitle,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = strings.settingAboutBody,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(PawLifeTokens.SpaceSM))
                                Text(
                                    text = "${strings.settingVersionLabel}: ${BrandConfig.appVersionName} (${BrandConfig.appPhaseLabel})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(PawLifeTokens.SpaceLG)) }
            }
        }
    }

    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = { Text(text = strings.settingLanguage) },
            text = {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(LocalizationRegistry.supportedLanguages.size) { index ->
                        val lang = LocalizationRegistry.supportedLanguages[index]
                        val selected = settings.language == lang
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onUpdateLanguage(lang)
                                    showLanguageDialog = false
                                }
                                .padding(vertical = 8.dp, horizontal = 4.dp)
                                .testTag("settings_lang_option_${lang.code}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = {
                                    onUpdateLanguage(lang)
                                    showLanguageDialog = false
                                }
                            )
                            Spacer(modifier = Modifier.width(PawLifeTokens.SpaceXS))
                            Text(
                                text = if (lang == AppLanguage.SYSTEM) {
                                    strings.settingLanguageSystem
                                } else {
                                    lang.nativeLabel
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f)
                            )
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) {
                    Text(text = strings.close)
                }
            }
        )
    }

    if (showDeleteAllDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAllDialog = false },
            title = { Text(text = strings.deleteAllConfirmTitle) },
            text = { Text(text = strings.deleteAllConfirmMessage) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteAllDialog = false
                        onDeleteAllData()
                        scope.launch {
                            snackbarHostState.showSnackbar(strings.dataClearedMessage)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_all_data_button")
                ) {
                    Text(text = strings.deleteAllConfirmButton)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteAllDialog = false },
                    modifier = Modifier.testTag("cancel_delete_all_data_button")
                ) {
                    Text(text = strings.cancel)
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceXS)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.primary
        )
        Card(
            shape = RoundedCornerShape(PawLifeTokens.RadiusCard),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(PawLifeTokens.SpaceMD)
            ) {
                content()
            }
        }
    }
}
