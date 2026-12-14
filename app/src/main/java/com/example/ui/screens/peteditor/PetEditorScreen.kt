package com.example.ui.screens.peteditor

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.LocalEffectiveLocale
import com.example.core.validation.ValidationError
import com.example.domain.model.DateFormatPreference
import com.example.domain.model.NeuteredStatus
import com.example.domain.model.PetSex
import com.example.domain.model.PetSpecies
import com.example.domain.model.WeightUnit
import com.example.domain.model.capabilities
import com.example.domain.repository.MediaErrorReason
import com.example.domain.util.PetMetricsCalculator
import com.example.ui.components.CenteredMaxWidthColumn
import com.example.ui.components.PetAvatar
import com.example.ui.theme.PawLifeTokens

private enum class ActiveDatePicker {
    NONE,
    BIRTH_DATE,
    ADOPTION_DATE
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PetEditorScreen(
    viewModel: PetEditorViewModel,
    dateFormatPreference: DateFormatPreference,
    onCancel: () -> Unit,
    onSaved: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val locale = LocalEffectiveLocale.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var activeDatePicker by remember { mutableStateOf(ActiveDatePicker.NONE) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                viewModel.onPhotoPicked(uri)
            }
        }
    )

    BackHandler {
        viewModel.onCancel(onCancel)
    }

    val caps = remember(state.species) { state.species.capabilities() }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (state.isEditing) strings.editPetTitle else strings.createPetTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = { viewModel.onCancel(onCancel) },
                        modifier = Modifier.testTag("pet_editor_cancel_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.cancel
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = { viewModel.savePet(onSaved) },
                        enabled = !state.isSaving && !state.isProcessingPhoto,
                        modifier = Modifier.testTag("pet_editor_top_save_button")
                    ) {
                        Text(text = strings.save)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        if (!state.isInitialized) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        CenteredMaxWidthColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("pet_editor_screen"),
                contentPadding = PaddingValues(PawLifeTokens.SpaceMD),
                verticalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceMD)
            ) {
                // Photo section
                item {
                    Surface(
                        shape = RoundedCornerShape(PawLifeTokens.RadiusCard),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(PawLifeTokens.SpaceMD),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                PetAvatar(
                                    species = state.species,
                                    photoPath = state.photoPath,
                                    contentDescription = state.name.ifBlank { strings.speciesLabel(state.species) },
                                    size = 104.dp,
                                    cornerRadius = 26.dp
                                )
                                if (state.isProcessingPhoto) {
                                    CircularProgressIndicator(modifier = Modifier.size(32.dp))
                                }
                            }
                            Spacer(modifier = Modifier.height(PawLifeTokens.SpaceSM))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceXS),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    enabled = !state.isProcessingPhoto,
                                    shape = RoundedCornerShape(PawLifeTokens.RadiusButton),
                                    modifier = Modifier
                                        .height(PawLifeTokens.MinTouchTarget)
                                        .testTag("pet_editor_pick_photo_button")
                                ) {
                                    Icon(imageVector = Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (state.photoPath != null) strings.changePhoto else strings.addPhoto,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (state.photoPath != null) {
                                    OutlinedButton(
                                        onClick = viewModel::onRemovePhoto,
                                        enabled = !state.isProcessingPhoto,
                                        shape = RoundedCornerShape(PawLifeTokens.RadiusButton),
                                        modifier = Modifier
                                            .height(PawLifeTokens.MinTouchTarget)
                                            .testTag("pet_editor_remove_photo_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = strings.removePhoto,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            state.mediaError?.let { reason ->
                                Spacer(modifier = Modifier.height(PawLifeTokens.SpaceXS))
                                Text(
                                    text = when (reason) {
                                        MediaErrorReason.UNSUPPORTED_TYPE -> strings.errMediaUnsupported
                                        MediaErrorReason.FILE_TOO_LARGE -> strings.errMediaTooLarge
                                        MediaErrorReason.CORRUPT_IMAGE -> strings.errMediaCorrupt
                                        MediaErrorReason.READ_FAILED -> strings.errMediaReadFailed
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }

                // Name & Species (Required)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceSM)) {
                        OutlinedTextField(
                            value = state.name,
                            onValueChange = viewModel::onNameChanged,
                            label = { Text("${strings.fieldName} *") },
                            isError = state.nameError != null,
                            supportingText = state.nameError?.let { err ->
                                {
                                    Text(
                                        text = when (err) {
                                            ValidationError.NameRequired -> strings.errNameRequired
                                            ValidationError.NameTooLong -> strings.errNameTooLong
                                            else -> ""
                                        }
                                    )
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(PawLifeTokens.RadiusButton),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pet_editor_name_input")
                        )

                        Text(
                            text = "${strings.fieldSpecies} *",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceXS),
                            verticalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceXS)
                        ) {
                            PetSpecies.entries.forEach { sp ->
                                FilterChip(
                                    selected = state.species == sp,
                                    onClick = { viewModel.onSpeciesChanged(sp) },
                                    label = { Text(text = strings.speciesLabel(sp)) },
                                    modifier = Modifier.testTag("species_chip_${sp.storageKey}")
                                )
                            }
                        }
                    }
                }

                // Breed & Sex
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceSM)) {
                        if (caps.supportsBreed) {
                            OutlinedTextField(
                                value = state.breed,
                                onValueChange = viewModel::onBreedChanged,
                                label = { Text("${strings.fieldBreed} (${strings.optional})") },
                                singleLine = true,
                                shape = RoundedCornerShape(PawLifeTokens.RadiusButton),
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Next
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pet_editor_breed_input")
                            )
                        }

                        if (caps.supportsSex) {
                            Text(
                                text = strings.fieldSex,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceXS),
                                verticalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceXS)
                            ) {
                                PetSex.entries.forEach { sex ->
                                    FilterChip(
                                        selected = state.sex == sex,
                                        onClick = { viewModel.onSexChanged(sex) },
                                        label = { Text(text = strings.sexLabel(sex)) },
                                        modifier = Modifier.testTag("sex_chip_${sex.storageKey}")
                                    )
                                }
                            }
                        }
                    }
                }

                // Dates & Age
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceSM)) {
                        DateSelectorRow(
                            label = strings.fieldBirthDate,
                            dateMillis = state.birthDateEpochMillis,
                            dateFormatPreference = dateFormatPreference,
                            errorText = if (state.birthDateError == ValidationError.BirthDateInFuture) {
                                strings.errBirthDateFuture
                            } else null,
                            onPickClick = { activeDatePicker = ActiveDatePicker.BIRTH_DATE },
                            onClearClick = { viewModel.onBirthDateChanged(null) },
                            testTag = "pet_editor_birth_date_button"
                        )

                        if (state.birthDateEpochMillis == null) {
                            OutlinedTextField(
                                value = state.estimatedAgeMonthsText,
                                onValueChange = viewModel::onEstimatedAgeChanged,
                                label = { Text(strings.fieldEstimatedAgeMonths) },
                                placeholder = { Text(strings.ageInputHint) },
                                isError = state.estimatedAgeError != null,
                                supportingText = {
                                    Text(
                                        text = if (state.estimatedAgeError != null) {
                                            strings.errEstimatedAgeInvalid
                                        } else {
                                            strings.birthDateOrEstimatedNote
                                        }
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(PawLifeTokens.RadiusButton),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Next
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pet_editor_estimated_age_input")
                            )
                        }

                        DateSelectorRow(
                            label = strings.fieldAdoptionDate,
                            dateMillis = state.adoptionDateEpochMillis,
                            dateFormatPreference = dateFormatPreference,
                            errorText = when (state.adoptionDateError) {
                                ValidationError.AdoptionDateInFuture -> strings.errAdoptionDateFuture
                                ValidationError.AdoptionBeforeBirth -> strings.errAdoptionBeforeBirth
                                else -> null
                            },
                            onPickClick = { activeDatePicker = ActiveDatePicker.ADOPTION_DATE },
                            onClearClick = { viewModel.onAdoptionDateChanged(null) },
                            testTag = "pet_editor_adoption_date_button"
                        )
                    }
                }

                // Weight, Neutered, Microchip (Species-aware)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceSM)) {
                        if (caps.supportsWeight) {
                            val unitLabel = if (state.weightUnit == WeightUnit.KG) "kg" else "lb"
                            OutlinedTextField(
                                value = state.weightText,
                                onValueChange = viewModel::onWeightChanged,
                                label = { Text("${strings.fieldWeight} ($unitLabel)") },
                                isError = state.weightError != null,
                                supportingText = state.weightError?.let { err ->
                                    {
                                        Text(
                                            text = when (err) {
                                                ValidationError.WeightInvalidNumber -> strings.errWeightInvalid
                                                ValidationError.WeightOutOfRange -> strings.errWeightRange
                                                else -> ""
                                            }
                                        )
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(PawLifeTokens.RadiusButton),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Decimal,
                                    imeAction = ImeAction.Next
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pet_editor_weight_input")
                            )
                        }

                        if (caps.supportsNeuteredStatus) {
                            Text(
                                text = strings.fieldNeutered,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceXS),
                                verticalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceXS)
                            ) {
                                listOf(
                                    NeuteredStatus.UNKNOWN,
                                    NeuteredStatus.YES,
                                    NeuteredStatus.NO
                                ).forEach { status ->
                                    FilterChip(
                                        selected = state.neuteredStatus == status,
                                        onClick = { viewModel.onNeuteredStatusChanged(status) },
                                        label = { Text(text = strings.neuteredLabel(status)) },
                                        modifier = Modifier.testTag("neutered_chip_${status.storageKey}")
                                    )
                                }
                            }
                        }

                        if (caps.supportsMicrochip) {
                            OutlinedTextField(
                                value = state.microchipNumber,
                                onValueChange = viewModel::onMicrochipChanged,
                                label = { Text("${strings.fieldMicrochip} (${strings.optional})") },
                                singleLine = true,
                                shape = RoundedCornerShape(PawLifeTokens.RadiusButton),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pet_editor_microchip_input")
                            )
                        }
                    }
                }

                // Allergies, Chronic Conditions, Vet Info, Special Notes
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceSM)) {
                        OutlinedTextField(
                            value = state.allergies,
                            onValueChange = viewModel::onAllergiesChanged,
                            label = { Text("${strings.fieldAllergies} (${strings.optional})") },
                            shape = RoundedCornerShape(PawLifeTokens.RadiusButton),
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pet_editor_allergies_input")
                        )
                        OutlinedTextField(
                            value = state.chronicConditions,
                            onValueChange = viewModel::onChronicConditionsChanged,
                            label = { Text("${strings.fieldChronicConditions} (${strings.optional})") },
                            shape = RoundedCornerShape(PawLifeTokens.RadiusButton),
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pet_editor_chronic_input")
                        )
                        OutlinedTextField(
                            value = state.veterinarianName,
                            onValueChange = viewModel::onVetNameChanged,
                            label = { Text("${strings.fieldVetName} (${strings.optional})") },
                            singleLine = true,
                            shape = RoundedCornerShape(PawLifeTokens.RadiusButton),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pet_editor_vet_name_input")
                        )
                        OutlinedTextField(
                            value = state.veterinarianContact,
                            onValueChange = viewModel::onVetContactChanged,
                            label = { Text("${strings.fieldVetContact} (${strings.optional})") },
                            singleLine = true,
                            shape = RoundedCornerShape(PawLifeTokens.RadiusButton),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pet_editor_vet_contact_input")
                        )
                        OutlinedTextField(
                            value = state.specialNotes,
                            onValueChange = viewModel::onSpecialNotesChanged,
                            label = { Text("${strings.fieldSpecialNotes} (${strings.optional})") },
                            shape = RoundedCornerShape(PawLifeTokens.RadiusButton),
                            minLines = 3,
                            maxLines = 5,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pet_editor_notes_input")
                        )
                    }
                }

                // Primary Save CTA at Bottom
                item {
                    Spacer(modifier = Modifier.height(PawLifeTokens.SpaceXS))
                    Button(
                        onClick = { viewModel.savePet(onSaved) },
                        enabled = !state.isSaving && !state.isProcessingPhoto,
                        shape = RoundedCornerShape(PawLifeTokens.RadiusButton),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("pet_editor_save_button")
                    ) {
                        Text(text = strings.save, style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(modifier = Modifier.height(PawLifeTokens.SpaceXL))
                }
            }
        }
    }

    if (activeDatePicker != ActiveDatePicker.NONE) {
        val initialMillis = when (activeDatePicker) {
            ActiveDatePicker.BIRTH_DATE -> state.birthDateEpochMillis
            ActiveDatePicker.ADOPTION_DATE -> state.adoptionDateEpochMillis
            ActiveDatePicker.NONE -> null
        }
        val nowMillis = remember { System.currentTimeMillis() }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    return utcTimeMillis <= nowMillis
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = { activeDatePicker = ActiveDatePicker.NONE },
            confirmButton = {
                TextButton(
                    onClick = {
                        val selected = datePickerState.selectedDateMillis
                        when (activeDatePicker) {
                            ActiveDatePicker.BIRTH_DATE -> viewModel.onBirthDateChanged(selected)
                            ActiveDatePicker.ADOPTION_DATE -> viewModel.onAdoptionDateChanged(selected)
                            ActiveDatePicker.NONE -> Unit
                        }
                        activeDatePicker = ActiveDatePicker.NONE
                    }
                ) {
                    Text(text = strings.confirm)
                }
            },
            dismissButton = {
                TextButton(onClick = { activeDatePicker = ActiveDatePicker.NONE }) {
                    Text(text = strings.cancel)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun DateSelectorRow(
    label: String,
    dateMillis: Long?,
    dateFormatPreference: DateFormatPreference,
    errorText: String?,
    onPickClick: () -> Unit,
    onClearClick: () -> Unit,
    testTag: String
) {
    val strings = LocalAppStrings.current
    val locale = LocalEffectiveLocale.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceXS)
        ) {
            OutlinedButton(
                onClick = onPickClick,
                shape = RoundedCornerShape(PawLifeTokens.RadiusButton),
                modifier = Modifier
                    .weight(1f)
                    .height(PawLifeTokens.MinTouchTarget)
                    .testTag(testTag)
            ) {
                Icon(imageVector = Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (dateMillis != null) {
                        PetMetricsCalculator.formatDate(dateMillis, dateFormatPreference, locale)
                    } else {
                        strings.pickDate
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (dateMillis != null) {
                IconButton(
                    onClick = onClearClick,
                    modifier = Modifier.size(PawLifeTokens.MinTouchTarget)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = strings.clearDate
                    )
                }
            }
        }
        if (errorText != null) {
            Text(
                text = errorText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}
