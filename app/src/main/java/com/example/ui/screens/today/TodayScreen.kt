package com.example.ui.screens.today

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.LocalEffectiveLocale
import com.example.domain.model.AppSettings
import com.example.domain.model.PetProfile
import com.example.domain.util.PetMetricsCalculator
import com.example.ui.components.CenteredMaxWidthColumn
import com.example.ui.components.PawLifeLogo
import com.example.ui.components.PetAvatar
import com.example.ui.components.PetSwitcherSheet
import com.example.ui.theme.PawLifeTokens
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodayScreen(
    pets: List<PetProfile>,
    activePet: PetProfile?,
    settings: AppSettings,
    onSelectActivePet: (String) -> Unit,
    onAddPet: () -> Unit,
    onEditPet: (String) -> Unit,
    onViewPetDetails: (String) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    careContent: (@Composable () -> Unit)? = null
) {
    val strings = LocalAppStrings.current
    val locale = LocalEffectiveLocale.current
    var showSwitcherSheet by remember { mutableStateOf(false) }

    val nowMillis = remember { System.currentTimeMillis() }
    val greeting = remember(strings) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when (hour) {
            in 5..11 -> strings.greetingMorning
            in 12..16 -> strings.greetingAfternoon
            in 17..21 -> strings.greetingEvening
            else -> strings.greetingNight
        }
    }
    val todayFormatted = remember(settings.dateFormat, locale) {
        PetMetricsCalculator.formatDate(nowMillis, settings.dateFormat, locale)
    }

    CenteredMaxWidthColumn(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("today_screen"),
            contentPadding = PaddingValues(
                horizontal = PawLifeTokens.SpaceMD,
                vertical = PawLifeTokens.SpaceMD
            ),
            verticalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceMD)
        ) {
            // Top Greeting Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        PawLifeLogo(
                            iconSize = 22.dp,
                            wordmarkStyle = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(PawLifeTokens.SpaceXS))
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = todayFormatted,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp
                    ) {
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .size(PawLifeTokens.MinTouchTarget)
                                .testTag("today_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = strings.settingsTitle,
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Active Pet Card OR Empty Welcome Card
            item {
                if (activePet != null) {
                    ActivePetHeroCard(
                        pet = activePet,
                        hasMultiplePets = pets.size > 1,
                        settings = settings,
                        onSwitchClick = { showSwitcherSheet = true },
                        onAddPetClick = onAddPet,
                        onCardClick = { onViewPetDetails(activePet.id) }
                    )
                } else {
                    EmptyHomePetCard(onCreateFirstPet = onAddPet)
                }
            }

            // Quick Actions (Strictly Phase 1 Working Actions)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceXS)) {
                    Text(
                        text = strings.quickActionsTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceXS),
                        verticalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceXS),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilledTonalButton(
                            onClick = onAddPet,
                            shape = RoundedCornerShape(PawLifeTokens.RadiusButton),
                            modifier = Modifier
                                .height(PawLifeTokens.MinTouchTarget)
                                .testTag("quick_action_add_pet")
                        ) {
                            Icon(imageVector = Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = strings.addPet, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (activePet != null) {
                            OutlinedButton(
                                onClick = { onEditPet(activePet.id) },
                                shape = RoundedCornerShape(PawLifeTokens.RadiusButton),
                                modifier = Modifier
                                    .height(PawLifeTokens.MinTouchTarget)
                                    .testTag("quick_action_edit_pet")
                            ) {
                                Icon(imageVector = Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = strings.editProfile, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { onViewPetDetails(activePet.id) },
                                shape = RoundedCornerShape(PawLifeTokens.RadiusButton),
                                modifier = Modifier
                                    .height(PawLifeTokens.MinTouchTarget)
                                    .testTag("quick_action_view_pet")
                            ) {
                                Icon(imageVector = Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = strings.viewDetails, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            if (careContent != null) { item { careContent() } } else {
            // Daily Care Empty Infrastructure Card (No fake tasks or percentages)
            item {
                PhaseInfrastructureCard(
                    sectionTitle = strings.dailyCareTitle,
                    icon = Icons.Outlined.Spa,
                    emptyTitle = strings.dailyCareEmptyTitle,
                    emptyBody = strings.dailyCareEmptyBody,
                    testTag = "today_daily_care_empty"
                )
            }

            // Upcoming Events Empty Infrastructure Card (No fake appointments)
            item {
                PhaseInfrastructureCard(
                    sectionTitle = strings.upcomingEventsTitle,
                    icon = Icons.Outlined.EventNote,
                    emptyTitle = strings.upcomingEventsEmptyTitle,
                    emptyBody = strings.upcomingEventsEmptyBody,
                    testTag = "today_upcoming_events_empty"
                )
            }

            }
            item { Spacer(modifier = Modifier.height(PawLifeTokens.SpaceMD)) }
        }
    }

    if (showSwitcherSheet) {
        PetSwitcherSheet(
            pets = pets,
            activePetId = activePet?.id,
            weightUnit = settings.weightUnit,
            onSelectPet = onSelectActivePet,
            onAddPet = onAddPet,
            onDismiss = { showSwitcherSheet = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActivePetHeroCard(
    pet: PetProfile,
    hasMultiplePets: Boolean,
    settings: AppSettings,
    onSwitchClick: () -> Unit,
    onAddPetClick: () -> Unit,
    onCardClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val age = remember(pet.birthDateEpochMillis, pet.estimatedAgeMonths) {
        PetMetricsCalculator.calculateAge(pet.birthDateEpochMillis, pet.estimatedAgeMonths)
    }
    val lifeStage = remember(pet.species, age) {
        PetMetricsCalculator.resolveLifeStage(pet.species, age)
    }
    val ageText = strings.formatAge(age)
    val weightText = PetMetricsCalculator.formatWeight(pet.weightKg, settings.weightUnit)

    Card(
        shape = RoundedCornerShape(PawLifeTokens.RadiusCardLarge),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = PawLifeTokens.CardElevationSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCardClick)
            .testTag("active_pet_card")
    ) {
        Column(modifier = Modifier.padding(PawLifeTokens.SpaceLG)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(PawLifeTokens.RadiusPill),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = strings.activePetLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = PawLifeTokens.SpaceSM, vertical = 4.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceXXS)) {
                    if (hasMultiplePets) {
                        FilledTonalButton(
                            onClick = onSwitchClick,
                            shape = RoundedCornerShape(PawLifeTokens.RadiusPill),
                            contentPadding = PaddingValues(horizontal = PawLifeTokens.SpaceSM, vertical = 0.dp),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("active_pet_switch_button")
                        ) {
                            Icon(imageVector = Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = strings.switchPet, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    OutlinedButton(
                        onClick = onAddPetClick,
                        shape = RoundedCornerShape(PawLifeTokens.RadiusPill),
                        contentPadding = PaddingValues(horizontal = PawLifeTokens.SpaceSM, vertical = 0.dp),
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("active_pet_add_button")
                    ) {
                        Icon(imageVector = Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = strings.add, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            Spacer(modifier = Modifier.height(PawLifeTokens.SpaceMD))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PetAvatar(
                    species = pet.species,
                    photoPath = pet.photoPath,
                    contentDescription = pet.name,
                    size = 92.dp,
                    cornerRadius = 24.dp
                )
                Spacer(modifier = Modifier.width(PawLifeTokens.SpaceMD))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = pet.name,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("active_pet_name")
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    val speciesAndBreed = buildString {
                        append(strings.speciesLabel(pet.species))
                        if (!pet.breed.isNullOrBlank()) {
                            append(" • ")
                            append(pet.breed)
                        }
                    }
                    Text(
                        text = speciesAndBreed,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(PawLifeTokens.SpaceMD))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceXS),
                verticalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceXS)
            ) {
                MetricChip(
                    label = strings.fieldAge,
                    value = ageText
                )
                if (weightText != null) {
                    MetricChip(
                        label = strings.fieldWeight,
                        value = weightText
                    )
                }
                MetricChip(
                    label = strings.fieldLifeStage,
                    value = strings.lifeStageLabel(lifeStage),
                    highlighted = true
                )
            }
        }
    }
}

@Composable
private fun MetricChip(
    label: String,
    value: String,
    highlighted: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(PawLifeTokens.RadiusButton),
        color = if (highlighted) {
            MaterialTheme.colorScheme.tertiaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        }
    ) {
        Column(
            modifier = Modifier.padding(horizontal = PawLifeTokens.SpaceSM, vertical = PawLifeTokens.SpaceXS)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlighted) {
                    MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = if (highlighted) {
                    MaterialTheme.colorScheme.onTertiaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
        }
    }
}

@Composable
private fun EmptyHomePetCard(onCreateFirstPet: () -> Unit) {
    val strings = LocalAppStrings.current
    Card(
        shape = RoundedCornerShape(PawLifeTokens.RadiusCardLarge),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = PawLifeTokens.CardElevationSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("empty_home_pet_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(PawLifeTokens.SpaceLG),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_pets_hero),
                contentDescription = strings.noPetHomeTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(PawLifeTokens.RadiusCard))
            )
            Spacer(modifier = Modifier.height(PawLifeTokens.SpaceMD))
            Text(
                text = strings.noPetHomeTitle,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(PawLifeTokens.SpaceXS))
            Text(
                text = strings.noPetHomeBody,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(PawLifeTokens.SpaceMD))
            Button(
                onClick = onCreateFirstPet,
                shape = RoundedCornerShape(PawLifeTokens.RadiusButton),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(PawLifeTokens.MinTouchTarget)
                    .testTag("empty_home_create_pet_button")
            ) {
                Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(PawLifeTokens.SpaceXS))
                Text(text = strings.createFirstPet)
            }
        }
    }
}

@Composable
private fun PhaseInfrastructureCard(
    sectionTitle: String,
    icon: ImageVector,
    emptyTitle: String,
    emptyBody: String,
    testTag: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceXS)) {
        Text(
            text = sectionTitle,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Card(
            shape = RoundedCornerShape(PawLifeTokens.RadiusCard),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(PawLifeTokens.SpaceMD),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(modifier = Modifier.width(PawLifeTokens.SpaceMD))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = emptyTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = emptyBody,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
