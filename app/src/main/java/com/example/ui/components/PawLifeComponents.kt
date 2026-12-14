package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.brand.BrandConfig
import com.example.core.i18n.LocalAppStrings
import com.example.domain.model.PetProfile
import com.example.domain.model.PetSpecies
import com.example.domain.model.WeightUnit
import com.example.domain.util.PetMetricsCalculator
import com.example.ui.theme.PawLifeTokens
import java.io.File

@Composable
fun PawLifeLogo(
    modifier: Modifier = Modifier,
    iconSize: Dp = 28.dp,
    showWordmark: Boolean = true,
    wordmarkStyle: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.titleLarge
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(iconSize + 10.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Image(
                    painter = painterResource(id = BrandConfig.logoRes),
                    contentDescription = BrandConfig.brandName,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        if (showWordmark) {
            Spacer(modifier = Modifier.width(PawLifeTokens.SpaceXS))
            Text(
                text = BrandConfig.brandName,
                style = wordmarkStyle.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PetAvatar(
    species: PetSpecies,
    photoPath: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 72.dp,
    cornerRadius: Dp = 20.dp
) {
    val fileExists = remember(photoPath) {
        !photoPath.isNullOrBlank() && File(photoPath).exists()
    }
    val shape = RoundedCornerShape(cornerRadius)
    val bg = MaterialTheme.colorScheme.secondaryContainer
    val primaryTint = MaterialTheme.colorScheme.primary
    val accentTint = MaterialTheme.colorScheme.tertiary

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(bg)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (fileExists && photoPath != null) {
            AsyncImage(
                model = File(photoPath),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            SpeciesVectorIllustration(
                species = species,
                primaryColor = primaryTint,
                accentColor = accentTint,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(size * 0.18f)
            )
        }
    }
}

/**
 * Clean, original geometric vector silhouettes for all 8 supported species.
 * Ensures zero copyright issues and polished presentation when no user photo is set.
 */
@Composable
fun SpeciesVectorIllustration(
    species: PetSpecies,
    primaryColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f

        when (species) {
            PetSpecies.DOG -> {
                // Soft floppy ears + friendly face + nose
                drawRoundRect(
                    color = accentColor.copy(alpha = 0.85f),
                    topLeft = Offset(w * 0.12f, h * 0.24f),
                    size = Size(w * 0.20f, h * 0.42f),
                    cornerRadius = CornerRadius(w * 0.10f)
                )
                drawRoundRect(
                    color = accentColor.copy(alpha = 0.85f),
                    topLeft = Offset(w * 0.68f, h * 0.24f),
                    size = Size(w * 0.20f, h * 0.42f),
                    cornerRadius = CornerRadius(w * 0.10f)
                )
                drawCircle(
                    color = primaryColor,
                    radius = w * 0.30f,
                    center = Offset(cx, cy * 1.05f)
                )
                drawCircle(color = Color.White, radius = w * 0.04f, center = Offset(w * 0.41f, h * 0.48f))
                drawCircle(color = Color.White, radius = w * 0.04f, center = Offset(w * 0.59f, h * 0.48f))
                drawOval(
                    color = accentColor,
                    topLeft = Offset(w * 0.43f, h * 0.55f),
                    size = Size(w * 0.14f, h * 0.10f)
                )
            }
            PetSpecies.CAT -> {
                // Pointed cat ears + round head + whiskers
                val leftEar = Path().apply {
                    moveTo(w * 0.22f, h * 0.44f)
                    lineTo(w * 0.24f, h * 0.15f)
                    lineTo(w * 0.43f, h * 0.32f)
                    close()
                }
                val rightEar = Path().apply {
                    moveTo(w * 0.78f, h * 0.44f)
                    lineTo(w * 0.76f, h * 0.15f)
                    lineTo(w * 0.57f, h * 0.32f)
                    close()
                }
                drawPath(leftEar, color = primaryColor)
                drawPath(rightEar, color = primaryColor)
                drawCircle(color = primaryColor, radius = w * 0.30f, center = Offset(cx, h * 0.56f))
                drawCircle(color = accentColor, radius = w * 0.05f, center = Offset(cx, h * 0.60f))
                drawCircle(color = Color.White, radius = w * 0.038f, center = Offset(w * 0.40f, h * 0.52f))
                drawCircle(color = Color.White, radius = w * 0.038f, center = Offset(w * 0.60f, h * 0.52f))
            }
            PetSpecies.BIRD -> {
                // Perched minimalist bird silhouette
                drawCircle(color = primaryColor, radius = w * 0.24f, center = Offset(w * 0.45f, h * 0.42f))
                drawOval(
                    color = primaryColor,
                    topLeft = Offset(w * 0.30f, h * 0.42f),
                    size = Size(w * 0.44f, h * 0.34f)
                )
                val beak = Path().apply {
                    moveTo(w * 0.22f, h * 0.39f)
                    lineTo(w * 0.10f, h * 0.44f)
                    lineTo(w * 0.24f, h * 0.48f)
                    close()
                }
                drawPath(beak, color = accentColor)
                drawCircle(color = Color.White, radius = w * 0.035f, center = Offset(w * 0.38f, h * 0.38f))
            }
            PetSpecies.RABBIT -> {
                // Tall rabbit ears + gentle round head
                drawOval(
                    color = primaryColor,
                    topLeft = Offset(w * 0.30f, h * 0.08f),
                    size = Size(w * 0.15f, h * 0.42f)
                )
                drawOval(
                    color = primaryColor,
                    topLeft = Offset(w * 0.55f, h * 0.08f),
                    size = Size(w * 0.15f, h * 0.42f)
                )
                drawCircle(color = primaryColor, radius = w * 0.27f, center = Offset(cx, h * 0.63f))
                drawCircle(color = accentColor, radius = w * 0.045f, center = Offset(cx, h * 0.65f))
                drawCircle(color = Color.White, radius = w * 0.035f, center = Offset(w * 0.41f, h * 0.58f))
                drawCircle(color = Color.White, radius = w * 0.035f, center = Offset(w * 0.59f, h * 0.58f))
            }
            PetSpecies.HAMSTER -> {
                // Round ears + chubby cheeks
                drawCircle(color = accentColor, radius = w * 0.11f, center = Offset(w * 0.27f, h * 0.28f))
                drawCircle(color = accentColor, radius = w * 0.11f, center = Offset(w * 0.73f, h * 0.28f))
                drawOval(
                    color = primaryColor,
                    topLeft = Offset(w * 0.18f, h * 0.26f),
                    size = Size(w * 0.64f, h * 0.56f)
                )
                drawCircle(color = Color.White, radius = w * 0.038f, center = Offset(w * 0.40f, h * 0.49f))
                drawCircle(color = Color.White, radius = w * 0.038f, center = Offset(w * 0.60f, h * 0.49f))
                drawCircle(color = accentColor, radius = w * 0.045f, center = Offset(cx, h * 0.57f))
            }
            PetSpecies.FISH -> {
                // Minimal fish body + tail fin
                val tail = Path().apply {
                    moveTo(w * 0.68f, cy)
                    lineTo(w * 0.90f, h * 0.28f)
                    lineTo(w * 0.90f, h * 0.72f)
                    close()
                }
                drawPath(tail, color = accentColor)
                drawOval(
                    color = primaryColor,
                    topLeft = Offset(w * 0.12f, h * 0.28f),
                    size = Size(w * 0.62f, h * 0.44f)
                )
                drawCircle(color = Color.White, radius = w * 0.045f, center = Offset(w * 0.28f, h * 0.46f))
            }
            PetSpecies.TURTLE -> {
                // Domed shell + gentle head
                drawCircle(color = accentColor, radius = w * 0.12f, center = Offset(w * 0.80f, h * 0.55f))
                drawArc(
                    color = primaryColor,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(w * 0.14f, h * 0.26f),
                    size = Size(w * 0.58f, h * 0.66f)
                )
                drawLine(
                    color = accentColor,
                    start = Offset(w * 0.24f, h * 0.66f),
                    end = Offset(w * 0.24f, h * 0.76f),
                    strokeWidth = w * 0.08f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = accentColor,
                    start = Offset(w * 0.58f, h * 0.66f),
                    end = Offset(w * 0.58f, h * 0.76f),
                    strokeWidth = w * 0.08f,
                    cap = StrokeCap.Round
                )
            }
            PetSpecies.OTHER -> {
                // Minimalist paw mark
                drawCircle(color = primaryColor, radius = w * 0.09f, center = Offset(w * 0.26f, h * 0.36f))
                drawCircle(color = primaryColor, radius = w * 0.095f, center = Offset(w * 0.43f, h * 0.23f))
                drawCircle(color = primaryColor, radius = w * 0.095f, center = Offset(w * 0.61f, h * 0.25f))
                drawCircle(color = accentColor, radius = w * 0.085f, center = Offset(w * 0.76f, h * 0.40f))
                drawOval(
                    color = primaryColor,
                    topLeft = Offset(w * 0.30f, h * 0.46f),
                    size = Size(w * 0.40f, h * 0.34f)
                )
            }
        }
    }
}

@Composable
fun CenteredMaxWidthColumn(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = PawLifeTokens.MaxContentWidth)
        ) {
            content()
        }
    }
}

@Composable
fun PhaseTwoModulePlaceholderScreen(
    icon: ImageVector,
    title: String,
    body: String,
    badgeText: String,
    modifier: Modifier = Modifier,
    testTag: String = "phase2_placeholder"
) {
    CenteredMaxWidthColumn(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = PawLifeTokens.SpaceXL, vertical = PawLifeTokens.SpaceXL)
                .testTag(testTag),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(88.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(PawLifeTokens.SpaceLG))
            Surface(
                shape = RoundedCornerShape(PawLifeTokens.RadiusPill),
                color = MaterialTheme.colorScheme.tertiaryContainer
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.padding(horizontal = PawLifeTokens.SpaceMD, vertical = 6.dp)
                )
            }
            Spacer(modifier = Modifier.height(PawLifeTokens.SpaceMD))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(PawLifeTokens.SpaceXS))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 400.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PetSwitcherSheet(
    pets: List<PetProfile>,
    activePetId: String?,
    weightUnit: WeightUnit,
    onSelectPet: (String) -> Unit,
    onAddPet: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = PawLifeTokens.SpaceLG)
                .padding(bottom = PawLifeTokens.SpaceXL)
        ) {
            Text(
                text = strings.selectActivePetTitle,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(PawLifeTokens.SpaceMD))
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceXS),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(pets, key = { it.id }) { pet ->
                    val isActive = pet.id == activePetId
                    val ageText = strings.formatAge(
                        PetMetricsCalculator.calculateAge(
                            pet.birthDateEpochMillis,
                            pet.estimatedAgeMonths
                        )
                    )
                    val weightText = PetMetricsCalculator.formatWeight(pet.weightKg, weightUnit)
                    Card(
                        shape = RoundedCornerShape(PawLifeTokens.RadiusCard),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isActive) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectPet(pet.id)
                                onDismiss()
                            }
                            .testTag("switch_pet_item_${pet.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(PawLifeTokens.SpaceSM),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PetAvatar(
                                species = pet.species,
                                photoPath = pet.photoPath,
                                contentDescription = pet.name,
                                size = 52.dp,
                                cornerRadius = 16.dp
                            )
                            Spacer(modifier = Modifier.width(PawLifeTokens.SpaceSM))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = pet.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val subtitle = buildString {
                                    append(strings.speciesLabel(pet.species))
                                    if (!pet.breed.isNullOrBlank()) {
                                        append(" • ")
                                        append(pet.breed)
                                    }
                                    if (ageText != strings.notSet) {
                                        append(" • ")
                                        append(ageText)
                                    }
                                    if (weightText != null) {
                                        append(" • ")
                                        append(weightText)
                                    }
                                }
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isActive) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = strings.activeBadge,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(PawLifeTokens.SpaceMD))
            OutlinedButton(
                onClick = {
                    onDismiss()
                    onAddPet()
                },
                shape = RoundedCornerShape(PawLifeTokens.RadiusButton),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(PawLifeTokens.MinTouchTarget)
                    .testTag("switcher_add_pet_button")
            ) {
                Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(PawLifeTokens.SpaceXS))
                Text(text = strings.addPet)
            }
        }
    }
}
