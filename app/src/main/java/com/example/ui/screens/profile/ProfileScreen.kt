package com.example.ui.screens.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalAppStrings
import com.example.domain.model.AppSettings
import com.example.domain.model.PetProfile
import com.example.domain.util.PetMetricsCalculator
import com.example.ui.components.CenteredMaxWidthColumn
import com.example.ui.components.PetAvatar
import com.example.ui.theme.PawLifeTokens

@Composable
fun ProfileScreen(
    pets: List<PetProfile>,
    activePetId: String?,
    settings: AppSettings,
    onSelectActivePet: (String) -> Unit,
    onViewPetDetails: (String) -> Unit,
    onAddPet: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current

    CenteredMaxWidthColumn(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("profile_screen"),
            contentPadding = PaddingValues(
                horizontal = PawLifeTokens.SpaceMD,
                vertical = PawLifeTokens.SpaceMD
            ),
            verticalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceSM)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.myPetsTitle,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = strings.petsCountLabel(pets.size),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceXS)) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp
                        ) {
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier
                                    .size(PawLifeTokens.MinTouchTarget)
                                    .testTag("profile_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = strings.settingsTitle
                                )
                            }
                        }
                        FilledTonalButton(
                            onClick = onAddPet,
                            shape = RoundedCornerShape(PawLifeTokens.RadiusButton),
                            modifier = Modifier
                                .height(PawLifeTokens.MinTouchTarget)
                                .testTag("profile_add_pet_button")
                        ) {
                            Icon(imageVector = Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = strings.addPet, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            if (pets.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(PawLifeTokens.RadiusCardLarge),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = PawLifeTokens.SpaceMD)
                            .testTag("profile_empty_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(PawLifeTokens.SpaceXL),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.size(72.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Pets,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(PawLifeTokens.SpaceMD))
                            Text(
                                text = strings.noPetsProfileTitle,
                                style = MaterialTheme.typography.titleLarge,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(PawLifeTokens.SpaceXS))
                            Text(
                                text = strings.noPetsProfileBody,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(PawLifeTokens.SpaceLG))
                            Button(
                                onClick = onAddPet,
                                shape = RoundedCornerShape(PawLifeTokens.RadiusButton),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(PawLifeTokens.MinTouchTarget)
                                    .testTag("profile_empty_add_button")
                            ) {
                                Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(PawLifeTokens.SpaceXS))
                                Text(text = strings.createFirstPet)
                            }
                        }
                    }
                }
            } else {
                items(pets, key = { it.id }) { pet ->
                    val isActive = pet.id == activePetId
                    val age = remember(pet.birthDateEpochMillis, pet.estimatedAgeMonths) {
                        PetMetricsCalculator.calculateAge(pet.birthDateEpochMillis, pet.estimatedAgeMonths)
                    }
                    val ageText = strings.formatAge(age)
                    val weightText = PetMetricsCalculator.formatWeight(pet.weightKg, settings.weightUnit)

                    Card(
                        shape = RoundedCornerShape(PawLifeTokens.RadiusCard),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = PawLifeTokens.CardElevationSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onViewPetDetails(pet.id) }
                            .testTag("profile_pet_card_${pet.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(PawLifeTokens.SpaceMD),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PetAvatar(
                                species = pet.species,
                                photoPath = pet.photoPath,
                                contentDescription = pet.name,
                                size = 64.dp,
                                cornerRadius = 18.dp
                            )
                            Spacer(modifier = Modifier.width(PawLifeTokens.SpaceMD))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceXS)
                                ) {
                                    Text(
                                        text = pet.name,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (isActive) {
                                        Surface(
                                            shape = RoundedCornerShape(PawLifeTokens.RadiusPill),
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = strings.activeBadge,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = buildString {
                                        append(strings.speciesLabel(pet.species))
                                        if (!pet.breed.isNullOrBlank()) {
                                            append(" • ")
                                            append(pet.breed)
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val metricsLine = listOfNotNull(
                                    ageText.takeIf { it != strings.notSet },
                                    weightText
                                ).joinToString(" • ")
                                if (metricsLine.isNotEmpty()) {
                                    Text(
                                        text = metricsLine,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (!isActive) {
                                IconButton(
                                    onClick = { onSelectActivePet(pet.id) },
                                    modifier = Modifier
                                        .size(PawLifeTokens.MinTouchTarget)
                                        .testTag("profile_activate_${pet.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = strings.setAsActive,
                                        tint = MaterialTheme.colorScheme.outline
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = strings.viewDetails,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(PawLifeTokens.SpaceLG)) }
        }
    }
}
