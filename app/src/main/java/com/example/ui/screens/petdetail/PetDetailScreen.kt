package com.example.ui.screens.petdetail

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.LocalEffectiveLocale
import com.example.domain.model.AppSettings
import com.example.domain.model.PetProfile
import com.example.domain.model.capabilities
import com.example.domain.util.PetMetricsCalculator
import com.example.ui.components.CenteredMaxWidthColumn
import com.example.ui.components.PetAvatar
import com.example.ui.theme.PawLifeTokens

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PetDetailScreen(
    pet: PetProfile?,
    isActivePet: Boolean,
    settings: AppSettings,
    onBack: () -> Unit,
    onSetActive: (String) -> Unit,
    onEdit: (String) -> Unit,
    onDeleteConfirmed: (String) -> Unit,
    modifier: Modifier = Modifier,
    onOpenLife: ((String) -> Unit)? = null
) {
    val strings = LocalAppStrings.current
    val locale = LocalEffectiveLocale.current
    var showDeleteDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = pet?.name ?: strings.petDetailsTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("pet_detail_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.back
                        )
                    }
                },
                actions = {
                    if (pet != null) {
                        IconButton(
                            onClick = { onEdit(pet.id) },
                            modifier = Modifier.testTag("pet_detail_edit_button")
                        ) {
                            Icon(imageVector = Icons.Rounded.Edit, contentDescription = strings.edit)
                        }
                        IconButton(
                            onClick = { showDeleteDialog = true },
                            modifier = Modifier.testTag("pet_detail_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = strings.delete,
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        if (pet == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text(text = strings.notSet, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            return@Scaffold
        }

        val caps = remember(pet.species) { pet.species.capabilities() }
        val age = remember(pet.birthDateEpochMillis, pet.estimatedAgeMonths) {
            PetMetricsCalculator.calculateAge(pet.birthDateEpochMillis, pet.estimatedAgeMonths)
        }
        val lifeStage = remember(pet.species, age) {
            PetMetricsCalculator.resolveLifeStage(pet.species, age)
        }
        val ageText = strings.formatAge(age)
        val weightText = PetMetricsCalculator.formatWeight(pet.weightKg, settings.weightUnit)

        CenteredMaxWidthColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("pet_detail_screen"),
                contentPadding = PaddingValues(PawLifeTokens.SpaceMD),
                verticalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceMD)
            ) {
                if(onOpenLife!=null) item {
                    Button(onClick={onOpenLife(pet.id)},modifier=Modifier.fillMaxWidth().testTag("pet_life_button")) {
                        Text(com.example.core.i18n.LifeText.forLocale(locale).getValue("hub"))
                    }
                }
                // Header Summary Card
                item {
                    Card(
                        shape = RoundedCornerShape(PawLifeTokens.RadiusCardLarge),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(PawLifeTokens.SpaceLG),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            PetAvatar(
                                species = pet.species,
                                photoPath = pet.photoPath,
                                contentDescription = pet.name,
                                size = 112.dp,
                                cornerRadius = 28.dp
                            )
                            Spacer(modifier = Modifier.height(PawLifeTokens.SpaceMD))
                            Text(
                                text = pet.name,
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = buildString {
                                    append(strings.speciesLabel(pet.species))
                                    if (!pet.breed.isNullOrBlank()) {
                                        append(" • ")
                                        append(pet.breed)
                                    }
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(PawLifeTokens.SpaceMD))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceXS),
                                verticalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceXS)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(PawLifeTokens.RadiusPill),
                                    color = MaterialTheme.colorScheme.tertiaryContainer
                                ) {
                                    Text(
                                        text = strings.lifeStageLabel(lifeStage),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                                if (isActivePet) {
                                    Surface(
                                        shape = RoundedCornerShape(PawLifeTokens.RadiusPill),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = strings.activeBadge,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                }
                            }
                            if (!isActivePet) {
                                Spacer(modifier = Modifier.height(PawLifeTokens.SpaceMD))
                                OutlinedButton(
                                    onClick = { onSetActive(pet.id) },
                                    shape = RoundedCornerShape(PawLifeTokens.RadiusButton),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(PawLifeTokens.MinTouchTarget)
                                        .testTag("pet_detail_set_active_button")
                                ) {
                                    Text(text = strings.setAsActive)
                                }
                            }
                        }
                    }
                }

                // Identity Section
                item {
                    DetailSectionCard(
                        title = strings.sectionIdentity,
                        rows = buildList {
                            add(strings.fieldSpecies to strings.speciesLabel(pet.species))
                            if (caps.supportsBreed && !pet.breed.isNullOrBlank()) {
                                add(strings.fieldBreed to pet.breed)
                            }
                            if (caps.supportsSex) {
                                add(strings.fieldSex to strings.sexLabel(pet.sex))
                            }
                            add(strings.fieldAge to ageText)
                            pet.birthDateEpochMillis?.let {
                                add(
                                    strings.fieldBirthDate to PetMetricsCalculator.formatDate(
                                        it,
                                        settings.dateFormat,
                                        locale
                                    )
                                )
                            }
                            pet.adoptionDateEpochMillis?.let {
                                add(
                                    strings.fieldAdoptionDate to PetMetricsCalculator.formatDate(
                                        it,
                                        settings.dateFormat,
                                        locale
                                    )
                                )
                            }
                        }
                    )
                }

                // Physical & Care Section
                item {
                    val physicalRows = buildList {
                        if (caps.supportsWeight) {
                            add(strings.fieldWeight to (weightText ?: strings.notSet))
                        }
                        if (caps.supportsNeuteredStatus) {
                            add(strings.fieldNeutered to strings.neuteredLabel(pet.neuteredStatus))
                        }
                        if (caps.supportsMicrochip && !pet.microchipNumber.isNullOrBlank()) {
                            add(strings.fieldMicrochip to pet.microchipNumber)
                        }
                    }
                    if (physicalRows.isNotEmpty()) {
                        DetailSectionCard(
                            title = strings.sectionPhysicalCare,
                            rows = physicalRows
                        )
                    }
                }

                // Medical & Notes Section
                val medicalRows = buildList {
                    if (!pet.allergies.isNullOrBlank()) add(strings.fieldAllergies to pet.allergies)
                    if (!pet.chronicConditions.isNullOrBlank()) add(strings.fieldChronicConditions to pet.chronicConditions)
                    if (!pet.specialNotes.isNullOrBlank()) add(strings.fieldSpecialNotes to pet.specialNotes)
                }
                if (medicalRows.isNotEmpty()) {
                    item {
                        DetailSectionCard(
                            title = strings.sectionMedicalNotes,
                            rows = medicalRows
                        )
                    }
                }

                // Vet Section
                val vetRows = buildList {
                    if (!pet.veterinarianName.isNullOrBlank()) add(strings.fieldVetName to pet.veterinarianName)
                    if (!pet.veterinarianContact.isNullOrBlank()) add(strings.fieldVetContact to pet.veterinarianContact)
                }
                if (vetRows.isNotEmpty()) {
                    item {
                        DetailSectionCard(
                            title = strings.sectionVeterinarian,
                            rows = vetRows
                        )
                    }
                }

                // Metadata timestamps
                item {
                    DetailSectionCard(
                        title = strings.fieldUpdatedAt,
                        rows = listOf(
                            strings.fieldCreatedAt to PetMetricsCalculator.formatDate(
                                pet.createdAtEpochMillis,
                                settings.dateFormat,
                                locale
                            ),
                            strings.fieldUpdatedAt to PetMetricsCalculator.formatDate(
                                pet.updatedAtEpochMillis,
                                settings.dateFormat,
                                locale
                            )
                        )
                    )
                }

                item { Spacer(modifier = Modifier.height(PawLifeTokens.SpaceLG)) }
            }
        }
    }

    if (showDeleteDialog && pet != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(text = strings.deletePetTitle) },
            text = { Text(text = strings.deletePetMessage(pet.name)) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteConfirmed(pet.id)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_pet_button")
                ) {
                    Text(text = strings.delete)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteDialog = false },
                    modifier = Modifier.testTag("cancel_delete_pet_button")
                ) {
                    Text(text = strings.cancel)
                }
            }
        )
    }
}

@Composable
private fun DetailSectionCard(
    title: String,
    rows: List<Pair<String, String>>
) {
    Card(
        shape = RoundedCornerShape(PawLifeTokens.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(PawLifeTokens.SpaceMD)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(PawLifeTokens.SpaceXS))
            rows.forEachIndexed { index, (label, value) ->
                if (index > 0) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(vertical = PawLifeTokens.SpaceXS)
                    )
                }
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
