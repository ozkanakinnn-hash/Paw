package com.example.ui.screens.onboarding

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.LocalizationRegistry
import com.example.domain.model.AppLanguage
import com.example.ui.components.PawLifeLogo
import com.example.ui.theme.PawLifeTokens
import kotlinx.coroutines.launch

private data class OnboardingPageData(
    val title: String,
    val body: String,
    val imageRes: Int
)

@Composable
fun OnboardingScreen(
    initialStep: Int,
    selectedLanguage: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    onStepChanged: (Int) -> Unit,
    onSkip: () -> Unit,
    onCreateFirstPet: () -> Unit,
    onContinueToApp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val pages = remember(strings) {
        listOf(
            OnboardingPageData(
                title = strings.onboardingTitle1,
                body = strings.onboardingBody1,
                imageRes = R.drawable.img_onboarding_life
            ),
            OnboardingPageData(
                title = strings.onboardingTitle2,
                body = strings.onboardingBody2,
                imageRes = R.drawable.img_onboarding_care
            ),
            OnboardingPageData(
                title = strings.onboardingTitle3,
                body = strings.onboardingBody3,
                imageRes = R.drawable.img_onboarding_memories
            ),
            OnboardingPageData(
                title = strings.onboardingTitle4,
                body = strings.onboardingBody4,
                imageRes = R.drawable.img_empty_pets_hero
            )
        )
    }

    val pagerState = rememberPagerState(
        initialPage = initialStep.coerceIn(0, pages.lastIndex),
        pageCount = { pages.size }
    )
    val scope = rememberCoroutineScope()
    var languageMenuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(pagerState.currentPage) {
        onStepChanged(pagerState.currentPage)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .testTag("onboarding_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = PawLifeTokens.MaxContentWidth)
                .padding(horizontal = PawLifeTokens.SpaceLG, vertical = PawLifeTokens.SpaceMD)
        ) {
            // Top bar: Brand + Language Selector + Skip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                PawLifeLogo(iconSize = 22.dp, wordmarkStyle = MaterialTheme.typography.titleMedium)

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box {
                        OutlinedButton(
                            onClick = { languageMenuExpanded = true },
                            shape = RoundedCornerShape(PawLifeTokens.RadiusPill),
                            modifier = Modifier
                                .height(40.dp)
                                .testTag("onboarding_language_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = strings.onboardingLanguageLabel,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (selectedLanguage == AppLanguage.SYSTEM) {
                                    strings.onboardingLanguageLabel
                                } else {
                                    selectedLanguage.code.uppercase()
                                },
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        DropdownMenu(
                            expanded = languageMenuExpanded,
                            onDismissRequest = { languageMenuExpanded = false }
                        ) {
                            LocalizationRegistry.supportedLanguages.forEach { lang ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (lang == AppLanguage.SYSTEM) {
                                                strings.settingLanguageSystem
                                            } else {
                                                lang.nativeLabel
                                            }
                                        )
                                    },
                                    onClick = {
                                        onLanguageSelected(lang)
                                        languageMenuExpanded = false
                                    },
                                    modifier = Modifier.testTag("onboarding_lang_${lang.code}")
                                )
                            }
                        }
                    }

                    if (pagerState.currentPage < pages.lastIndex) {
                        Spacer(modifier = Modifier.width(PawLifeTokens.SpaceXXS))
                        TextButton(
                            onClick = onSkip,
                            modifier = Modifier
                                .height(PawLifeTokens.MinTouchTarget)
                                .testTag("onboarding_skip_button")
                        ) {
                            Text(
                                text = strings.skip,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            // Pager Content
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { pageIndex ->
                val page = pages[pageIndex]
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = PawLifeTokens.SpaceMD),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(PawLifeTokens.RadiusCardLarge),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 360.dp)
                            .aspectRatio(4f / 3f)
                    ) {
                        Image(
                            painter = painterResource(id = page.imageRes),
                            contentDescription = page.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Spacer(modifier = Modifier.height(PawLifeTokens.SpaceXL))

                    Text(
                        text = page.title,
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = PawLifeTokens.SpaceXS)
                    )

                    Spacer(modifier = Modifier.height(PawLifeTokens.SpaceSM))

                    Text(
                        text = page.body,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .widthIn(max = 420.dp)
                            .padding(horizontal = PawLifeTokens.SpaceXS)
                    )
                }
            }

            // Page Indicators
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = PawLifeTokens.SpaceSM),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                pages.forEachIndexed { index, _ ->
                    val isSelected = index == pagerState.currentPage
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .height(8.dp)
                            .width(if (isSelected) 24.dp else 8.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.height(PawLifeTokens.SpaceXS))

            // Navigation Controls
            if (pagerState.currentPage == pages.lastIndex) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceXS),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = onCreateFirstPet,
                        shape = RoundedCornerShape(PawLifeTokens.RadiusButton),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("onboarding_create_pet_button")
                    ) {
                        Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(PawLifeTokens.SpaceXS))
                        Text(
                            text = strings.onboardingCreatePetCta,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceXS)
                    ) {
                        OutlinedButton(
                            onClick = {
                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                            },
                            shape = RoundedCornerShape(PawLifeTokens.RadiusButton),
                            modifier = Modifier
                                .height(PawLifeTokens.MinTouchTarget)
                                .testTag("onboarding_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = strings.back
                            )
                        }
                        OutlinedButton(
                            onClick = onContinueToApp,
                            shape = RoundedCornerShape(PawLifeTokens.RadiusButton),
                            modifier = Modifier
                                .weight(1f)
                                .height(PawLifeTokens.MinTouchTarget)
                                .testTag("onboarding_continue_button")
                        ) {
                            Text(
                                text = strings.onboardingContinueAppCta,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceSM),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (pagerState.currentPage > 0) {
                        OutlinedButton(
                            onClick = {
                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                            },
                            shape = RoundedCornerShape(PawLifeTokens.RadiusButton),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("onboarding_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = strings.back
                            )
                            Spacer(modifier = Modifier.width(PawLifeTokens.SpaceXXS))
                            Text(text = strings.back)
                        }
                    }
                    Button(
                        onClick = {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        },
                        shape = RoundedCornerShape(PawLifeTokens.RadiusButton),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("onboarding_next_button")
                    ) {
                        Text(
                            text = strings.next,
                            style = MaterialTheme.typography.labelLarge
                        )
                        Spacer(modifier = Modifier.width(PawLifeTokens.SpaceXS))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null
                        )
                    }
                }
            }
        }
    }
}
