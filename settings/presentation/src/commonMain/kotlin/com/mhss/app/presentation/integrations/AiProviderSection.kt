package com.mhss.app.presentation.integrations

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mhss.app.domain.gemininano.GeminiNanoStatus
import com.mhss.app.preferences.PrefsConstants
import com.mhss.app.preferences.domain.model.AiProvider
import com.mhss.app.preferences.domain.model.PrefsKey
import com.mhss.app.preferences.domain.model.customUrlEnabledPrefsKey
import com.mhss.app.preferences.domain.model.customUrlPrefsKey
import com.mhss.app.preferences.domain.model.keyPrefsKey
import com.mhss.app.preferences.domain.model.modelPrefsKey
import com.mhss.app.presentation.integrations.components.AiDropdownOfflineBadge
import com.mhss.app.presentation.integrations.components.AiProviderOption
import com.mhss.app.presentation.integrations.components.AiToolsSwitch
import com.mhss.app.presentation.integrations.components.CustomURLSection
import com.mhss.app.presentation.integrations.components.GeminiNanoSettingsContent
import com.mhss.app.presentation.integrations.components.SavableTextField
import com.mhss.app.ui.Res
import com.mhss.app.ui.ai
import com.mhss.app.ui.ai_provider
import com.mhss.app.ui.api_key
import com.mhss.app.ui.base_url
import com.mhss.app.ui.enable_ai_tools_description
import com.mhss.app.ui.insecure_url_warning
import com.mhss.app.ui.model
import com.mhss.app.ui.theme.MyBrainTheme
import com.mhss.app.util.permissions.Permission
import com.mhss.app.util.permissions.rememberPermissionState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun AiProviderSection(
    getAiProvider: () -> Flow<AiProvider>,
    getStringSetting: (PrefsKey<String>, String) -> Flow<String>,
    getBooleanSetting: (PrefsKey<Boolean>, Boolean) -> Flow<Boolean>,
    getGeminiNanoStatus: () -> Flow<GeminiNanoStatus>,
    onEvent: (IntegrationsEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val provider by getAiProvider().collectAsStateWithLifecycle(AiProvider.None)
    val aiEnabled = provider != AiProvider.None
    val localNetworkPermissionState = rememberPermissionState(Permission.LOCAL_NETWORK)
    val aiToolsEnabled by getBooleanSetting(
        PrefsKey.BooleanKey(PrefsConstants.AI_TOOLS_ENABLED_KEY),
        false
    ).collectAsStateWithLifecycle(false)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(12.dp),
        shape = RoundedCornerShape(25.dp),
        elevation = CardDefaults.cardElevation(8.dp)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(Res.string.ai),
                    style = MaterialTheme.typography.titleLarge
                )
                Switch(
                    checked = aiEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled) {
                            localNetworkPermissionState.refresh()
                            if (!localNetworkPermissionState.isGranted) {
                                localNetworkPermissionState.launchRequest()
                            }
                        }
                        onEvent(IntegrationsEvent.ToggleAiProvider(enabled))
                    }
                )
            }
            AnimatedVisibility(aiEnabled) {
                Column {
                    Spacer(Modifier.height(12.dp))
                    ProviderSelector(
                        selected = provider,
                        onSelected = { selected ->
                            onEvent(IntegrationsEvent.SelectProvider(selected))
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                    val providerSettings = AiProvider.entries.associateWith { entry ->
                        entry.collectPreferences(
                            getStringSetting = getStringSetting,
                            getBooleanSetting = getBooleanSetting
                        )
                    }
                    ProviderSettingsContent(
                        provider = provider,
                        settings = providerSettings[provider],
                        geminiNanoStatusFlow = getGeminiNanoStatus,
                        onEvent = onEvent
                    )
                    val toolsAvailable = if (provider == AiProvider.GeminiNano) {
                        val nanoStatus by getGeminiNanoStatus().collectAsStateWithLifecycle(GeminiNanoStatus.Checking)
                        (nanoStatus as? GeminiNanoStatus.Ready)?.supportsTools == true
                    } else {
                        true
                    }
                    if (toolsAvailable) {
                        AiToolsSwitch(
                            checked = aiToolsEnabled,
                            onCheck = { onEvent(IntegrationsEvent.ToggleAiTools(it)) }
                        )
                        Text(
                            text = stringResource(Res.string.enable_ai_tools_description),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProviderSelector(
    selected: AiProvider,
    onSelected: (AiProvider) -> Unit,
    modifier: Modifier = Modifier
) {
    val options = remember { AiProviderOption.entries }
    var expanded by remember { mutableStateOf(false) }
    val selectedOption = options.firstOrNull { it.provider == selected } ?: options.first()
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
                .fillMaxWidth(),
            value = stringResource(selectedOption.labelRes),
            onValueChange = {},
            readOnly = true,
            shape = RoundedCornerShape(16.dp),
            label = { Text(text = stringResource(Res.string.ai_provider)) },
            leadingIcon = { Icon(painter = painterResource(selectedOption.iconRes), contentDescription = null) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            colors = ExposedDropdownMenuDefaults.textFieldColors()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(option.labelRes),
                                style = MaterialTheme.typography.bodyLarge
                            )
                            if (option.provider == AiProvider.GeminiNano) {
                                Spacer(Modifier.width(6.dp))
                                AiDropdownOfflineBadge()
                            }
                        }
                    },
                    leadingIcon = { Icon(painter = painterResource(option.iconRes), contentDescription = null) },
                    onClick = {
                        expanded = false
                        onSelected(option.provider)
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                )
            }
        }
    }
}

private data class ProviderPreferences(
    val key: String = "",
    val model: String = "",
    val useCustomUrl: Boolean = false,
    val customUrl: String = ""
)

@Composable
private fun AiProvider.collectPreferences(
    getStringSetting: (PrefsKey<String>, String) -> Flow<String>,
    getBooleanSetting: (PrefsKey<Boolean>, Boolean) -> Flow<Boolean>
): ProviderPreferences {
    val key = keyPrefsKey?.let { pref ->
        getStringSetting(pref, "").collectAsStateWithLifecycle("").value
    } ?: ""
    val modelDefault = defaultModel.orEmpty()
    val model = modelPrefsKey?.let { pref ->
        getStringSetting(pref, modelDefault).collectAsStateWithLifecycle(modelDefault).value
    } ?: modelDefault
    val customUrlDefault = defaultBaseUrl.orEmpty()
    val customUrlEnabled = customUrlEnabledPrefsKey?.let { pref ->
        getBooleanSetting(pref, false).collectAsStateWithLifecycle(false).value
    } ?: false
    val customUrl = customUrlPrefsKey?.let { pref ->
        getStringSetting(pref, customUrlDefault).collectAsStateWithLifecycle(customUrlDefault).value
    } ?: customUrlDefault

    return ProviderPreferences(
        key = key,
        model = model,
        useCustomUrl = customUrlEnabled,
        customUrl = customUrl
    )
}

@Composable
private fun ProviderSettingsContent(
    provider: AiProvider,
    settings: ProviderPreferences?,
    geminiNanoStatusFlow: () -> Flow<GeminiNanoStatus>,
    onEvent: (IntegrationsEvent) -> Unit
) {
    if (provider == AiProvider.None || settings == null) return
    if (provider == AiProvider.GeminiNano) {
        GeminiNanoSettingsContent(
            selectedMode = settings.model,
            statusFlow = geminiNanoStatusFlow,
            onEvent = onEvent
        )
        return
    }
    provider.keyPref?.let {
        SavableTextField(
            text = settings.key,
            infoURL = provider.keyInfoUrl,
            label = stringResource(Res.string.api_key),
            onSave = { onEvent(IntegrationsEvent.UpdateApiKey(provider, it)) }
        )
        Spacer(Modifier.height(8.dp))
    }
    SavableTextField(
        text = settings.model,
        infoURL = provider.modelsInfoUrl,
        label = stringResource(Res.string.model),
        onSave = { onEvent(IntegrationsEvent.UpdateModel(provider, it)) }
    )
    if (provider.supportsCustomUrl &&
        provider.customUrlPrefsKey != null &&
        (provider.customUrlEnabledPrefsKey != null || provider.requiresCustomUrl)
    ) {
        Spacer(Modifier.height(4.dp))
        val showCustomUrl = settings.useCustomUrl || provider.requiresCustomUrl
        val warning =
            if (showCustomUrl && !provider.isLocalProvider && settings.customUrl.startsWith(
                    "http://",
                    true
                )
            ) {
                stringResource(Res.string.insecure_url_warning)
            } else null
        CustomURLSection(
            enabled = showCustomUrl,
            url = settings.customUrl,
            label = stringResource(Res.string.base_url),
            showCheckbox = !provider.requiresCustomUrl,
            warningText = warning,
            onSave = { onEvent(IntegrationsEvent.UpdateCustomURL(provider, it)) },
            onEnable = { onEvent(IntegrationsEvent.ToggleCustomURL(provider, it)) }
        )
    }
}

@Preview(showBackground = true)
@Composable
fun AiProviderSectionPreview() {
    MyBrainTheme {
        val providerFlow = flowOf(AiProvider.OpenAI)
        val stringSetting: (PrefsKey<String>, String) -> Flow<String> = { _, default ->
            flowOf(default)
        }
        val booleanSetting: (PrefsKey<Boolean>, Boolean) -> Flow<Boolean> = { _, _ ->
            flowOf(true)
        }

        AiProviderSection(
            getAiProvider = { providerFlow },
            getStringSetting = stringSetting,
            getBooleanSetting = booleanSetting,
            getGeminiNanoStatus = { flowOf(GeminiNanoStatus.Unsupported()) },
            onEvent = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun AiProviderSectionEnabledPreview() {
    MyBrainTheme {
        val providerFlow = flowOf(AiProvider.GeminiNano)
        val stringSetting: (PrefsKey<String>, String) -> Flow<String> = { _, default ->
            flowOf(default)
        }
        val booleanSetting: (PrefsKey<Boolean>, Boolean) -> Flow<Boolean> = { _, _ ->
            flowOf(true)
        }

        AiProviderSection(
            getAiProvider = { providerFlow },
            getStringSetting = stringSetting,
            getBooleanSetting = booleanSetting,
            getGeminiNanoStatus = { flowOf(GeminiNanoStatus.Downloadable(0.2f, true)) },
            onEvent = {}
        )
    }
}
