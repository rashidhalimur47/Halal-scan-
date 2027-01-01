package com.example.ui.screens.profile

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PhonelinkRing
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import com.example.ui.components.SkeuoButton
import com.example.ui.components.SkeuoIconButton
import com.example.ui.components.SkeuoOutlinedButton
import com.example.ui.components.SkeuoTextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material3.HorizontalDivider
import com.example.model.UserProfile
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MatteBorderSubtle
import com.example.ui.theme.MatteCardSurface
import com.example.ui.theme.MatteSlateSurface
import com.example.ui.viewmodel.ProfileViewModel

@Composable
fun DietaryProfileScreen(
    viewModel: ProfileViewModel,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (onBack != null) {
        BackHandler(onBack = onBack)
    }

    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    var showResetDialog by remember { mutableStateOf(false) }
    var isFiqhGuideExpanded by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize().testTag("dietary_profile_screen"),
        containerColor = Color.Transparent,
        topBar = {
            SettingsTopBar(onBack = onBack)
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Hadith & Core Principle Banner
            IslamicHadithHeaderCard()

            // 2. Islamic Fiqh School (Madhhab) Selection
            FiqhSchoolSelectionCard(
                selectedSchool = userProfile.fiqhSchool,
                onSelectSchool = { viewModel.changeFiqhSchool(it) }
            )

            // 3. Islamic Scrutiny Option (Strict vs Standard Doubtful items)
            IslamicScrutinyCard(
                userProfile = userProfile,
                onToggleStrict = { viewModel.toggleStrictMashbuh(it) },
                isFiqhGuideExpanded = isFiqhGuideExpanded,
                onToggleFiqhGuide = { isFiqhGuideExpanded = !isFiqhGuideExpanded }
            )

            // 4. Allergen Alerts Configuration
            AllergenAlertsCard(
                userProfile = userProfile,
                viewModel = viewModel
            )

            // 5. Lifestyle & Offline Priority Preferences
            LifestyleAndOfflineCard(
                userProfile = userProfile,
                onToggleVegan = { viewModel.toggleVegan(it) },
                onToggleVegetarian = { viewModel.toggleVegetarian(it) },
                onToggleOfflinePriority = { viewModel.toggleOfflinePriority(it) }
            )

            // 6. Scanner Experience (Vibration & Sound Feedback)
            ScannerPreferencesCard(
                userProfile = userProfile,
                onToggleVibration = { viewModel.toggleVibration(it) },
                onToggleSound = { viewModel.toggleSound(it) }
            )

            // 4. Skeuomorphic Reset Button
            SkeuoOutlinedButton(
                onClick = { showResetDialog = true },
                shape = RoundedCornerShape(50),
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                depth = 1.5.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Restore,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Reset All Preferences to Default",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(60.dp))
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Restore,
                        contentDescription = null,
                        tint = GoldAccent,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Reset Preferences?",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                }
            },
            text = {
                Text(
                    text = "All scan and scrutiny preferences will be restored to standard defaults.",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                SkeuoButton(
                    onClick = {
                        viewModel.resetToDefaults()
                        showResetDialog = false
                    },
                    containerColor = EmeraldPrimary,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(50),
                    depth = 2.dp
                ) {
                    Text("Yes, Reset", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                SkeuoTextButton(
                    onClick = { showResetDialog = false },
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ) {
                    Text("Cancel")
                }
            },
            shape = RoundedCornerShape(20.dp),
            containerColor = MaterialTheme.colorScheme.surface
        )
    }
}

@Composable
private fun SettingsTopBar(onBack: (() -> Unit)? = null) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MatteSlateSurface
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) {
                    SkeuoIconButton(
                        onClick = onBack,
                        isDarkSurface = true,
                        containerColor = Color(0xFF1B2E3C),
                        contentColor = Color.White,
                        capSize = 40.dp,
                        modifier = Modifier.testTag("dietary_profile_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                } else {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(EmeraldContainer)
                            .border(1.dp, EmeraldPrimary.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Dietary Profile",
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                }
                Column {
                    Text(
                        text = "Dietary & Fiqh Profile",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Fiqh Rules, Allergens & Offline Preferences",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            HorizontalDivider(thickness = 1.dp, color = MatteBorderSubtle)
        }
    }
}

@Composable
private fun IslamicHadithHeaderCard() {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = GoldContainer,
        border = androidx.compose.foundation.BorderStroke(1.dp, GoldLight.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Shield,
                contentDescription = null,
                tint = GoldLight,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "« دَعْ مَا يَرِيبُكَ إِلَى مَا لَا يَرِيبُكَ »",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFDE68A),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "\"Leave that which makes you doubt for that which does not make you doubt.\"",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFFF1F5F9),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "— Prophet Muhammad (Sunan an-Nasa'i 5711)",
                fontSize = 11.sp,
                color = GoldLight,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun IslamicScrutinyCard(
    userProfile: UserProfile,
    onToggleStrict: (Boolean) -> Unit,
    isFiqhGuideExpanded: Boolean,
    onToggleFiqhGuide: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MatteCardSurface),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (userProfile.strictMashbuhAsHaram) EmeraldPrimary.copy(alpha = 0.55f) else MatteBorderSubtle,
                RoundedCornerShape(16.dp)
            )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(EmeraldContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Gavel,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Doubtful Ingredient Scrutiny",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Mashbuh (Ambiguous Origin) Additives",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (userProfile.strictMashbuhAsHaram) EmeraldContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Treat Doubtful (Mashbuh) as Haram",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Automatically flags ambiguous additives (E471, uncertified Gelatin) as Haram to ensure absolute certainty.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 15.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Switch(
                        checked = userProfile.strictMashbuhAsHaram,
                        onCheckedChange = onToggleStrict,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = EmeraldPrimary,
                            checkedTrackColor = EmeraldContainer,
                            checkedBorderColor = EmeraldPrimary
                        ),
                        modifier = Modifier.testTag("strict_mashbuh_switch")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onToggleFiqhGuide() }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Why do some E-codes have differing rulings?",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = EmeraldPrimary
                        )
                    }
                    val rotation by animateFloatAsState(targetValue = if (isFiqhGuideExpanded) 180f else 0f, label = "arrow_rot")
                    Icon(
                        imageVector = Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier
                            .size(18.dp)
                            .rotate(rotation)
                    )
                }
            }

            AnimatedVisibility(visible = isFiqhGuideExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                            RoundedCornerShape(12.dp)
                        )
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FiqhDetailItem(
                        title = "E471 (Mono- and Diglycerides)",
                        description = "Halal if sourced from 100% vegetable oils. Doubtful/prohibited if derived from animal fats."
                    )
                    FiqhDetailItem(
                        title = "Gelatin",
                        description = "Halal if sourced from fish or Islamically slaughtered bovine. Prohibited if from porcine (pig)."
                    )
                    FiqhDetailItem(
                        title = "E120 (Carmine / Cochineal Dye)",
                        description = "Crimson dye extracted from insects. Prohibited in Hanafi jurisprudence; debated in others."
                    )
                }
            }
        }
    }
}

@Composable
private fun FiqhDetailItem(title: String, description: String) {
    Column {
        Text(
            text = "• $title",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = description,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 15.sp,
            modifier = Modifier.padding(start = 10.dp, top = 2.dp)
        )
    }
}

@Composable
private fun ScannerPreferencesCard(
    userProfile: UserProfile,
    onToggleVibration: (Boolean) -> Unit,
    onToggleSound: (Boolean) -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MatteCardSurface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MatteBorderSubtle, RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(EmeraldContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PhonelinkRing,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Scanner & Feedback Options",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Haptic feedback and sound notifications",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            PreferenceSwitchItem(
                icon = Icons.Default.Vibration,
                title = "Haptic Vibration on Scan",
                description = "Gently vibrates device when barcode or ingredients are detected.",
                checked = userProfile.vibrationOnScan,
                onCheckedChange = onToggleVibration
            )

            Spacer(modifier = Modifier.height(6.dp))

            PreferenceSwitchItem(
                icon = Icons.AutoMirrored.Filled.VolumeUp,
                title = "Auditory Feedback Beep",
                description = "Plays a subtle tone upon displaying ingredient analysis.",
                checked = userProfile.soundOnScan,
                onCheckedChange = onToggleSound
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FiqhSchoolSelectionCard(
    selectedSchool: String,
    onSelectSchool: (String) -> Unit
) {
    val schools = listOf("Hanafi", "Shafi'i", "Maliki", "Hanbali")
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MatteCardSurface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MatteBorderSubtle, RoundedCornerShape(16.dp))
            .testTag("fiqh_school_selector")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(EmeraldContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MenuBook,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Islamic School of Thought (Madhhab)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Used by Shariah AI analysis and seafood/enzyme advisories",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                schools.forEach { school ->
                    val isSelected = selectedSchool.equals(school, ignoreCase = true)
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectSchool(school) },
                        label = {
                            Text(
                                text = school,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MatteSlateSurface,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            selectedContainerColor = EmeraldContainer,
                            selectedLabelColor = EmeraldPrimary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = MatteBorderSubtle,
                            selectedBorderColor = EmeraldPrimary
                        ),
                        modifier = Modifier.testTag("fiqh_chip_${school.lowercase()}")
                    )
                }
            }
        }
    }
}

@Composable
private fun AllergenAlertsCard(
    userProfile: UserProfile,
    viewModel: ProfileViewModel
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MatteCardSurface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MatteBorderSubtle, RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(EmeraldContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.HealthAndSafety,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Personal Allergen Alerts",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Flags allergens even on Halal products",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    SkeuoTextButton(
                        onClick = { viewModel.enableAllCommonAllergens() },
                        contentColor = EmeraldPrimary
                    ) {
                        Text("All", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    SkeuoTextButton(
                        onClick = { viewModel.clearAllAllergens() },
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ) {
                        Text("Clear", fontSize = 12.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            AllergenToggleRow("Peanuts", userProfile.avoidPeanuts, "allergen_peanuts_switch") { viewModel.togglePeanuts(it) }
            AllergenToggleRow("Gluten / Wheat", userProfile.avoidGluten, "allergen_gluten_switch") { viewModel.toggleGluten(it) }
            AllergenToggleRow("Dairy / Milk / Lactose", userProfile.avoidDairy, "allergen_dairy_switch") { viewModel.toggleDairy(it) }
            AllergenToggleRow("Soy / Soya", userProfile.avoidSoy, "allergen_soy_switch") { viewModel.toggleSoy(it) }
            AllergenToggleRow("Eggs / Albumin", userProfile.avoidEggs, "allergen_eggs_switch") { viewModel.toggleEggs(it) }
            AllergenToggleRow("Fish", userProfile.avoidFish, "allergen_fish_switch") { viewModel.toggleFish(it) }
            AllergenToggleRow("Shellfish / Crustaceans", userProfile.avoidShellfish, "allergen_shellfish_switch") { viewModel.toggleShellfish(it) }
            AllergenToggleRow("Tree Nuts (Almonds, Hazelnuts, etc.)", userProfile.avoidTreeNuts, "allergen_treenuts_switch") { viewModel.toggleTreeNuts(it) }
        }
    }
}

@Composable
private fun AllergenToggleRow(
    label: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = EmeraldPrimary,
                checkedTrackColor = EmeraldContainer
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun LifestyleAndOfflineCard(
    userProfile: UserProfile,
    onToggleVegan: (Boolean) -> Unit,
    onToggleVegetarian: (Boolean) -> Unit,
    onToggleOfflinePriority: (Boolean) -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MatteCardSurface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MatteBorderSubtle, RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            PreferenceSwitchItem(
                icon = Icons.Default.Eco,
                title = "Vegan Filter",
                description = "Alerts if dairy, eggs, honey, gelatin, or animal derivatives appear.",
                checked = userProfile.isVegan,
                onCheckedChange = onToggleVegan
            )
            Spacer(modifier = Modifier.height(6.dp))
            PreferenceSwitchItem(
                icon = Icons.Default.Eco,
                title = "Vegetarian Filter",
                description = "Alerts on meat, gelatin, animal rennet, or animal fat derivatives.",
                checked = userProfile.isVegetarian,
                onCheckedChange = onToggleVegetarian
            )
            Spacer(modifier = Modifier.height(6.dp))
            PreferenceSwitchItem(
                icon = Icons.Default.CloudOff,
                title = "Offline-First Priority",
                description = "Prefer cached local scan history when available before querying remote APIs.",
                checked = userProfile.offlinePriority,
                onCheckedChange = onToggleOfflinePriority
            )
        }
    }
}

@Composable
private fun PreferenceSwitchItem(
    icon: ImageVector,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = description,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 14.sp
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = EmeraldPrimary,
                checkedTrackColor = EmeraldContainer
            )
        )
    }
}
