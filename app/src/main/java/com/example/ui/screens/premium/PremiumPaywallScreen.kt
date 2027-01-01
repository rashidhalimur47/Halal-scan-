package com.example.ui.screens.premium

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.example.ui.components.SkeuoButton
import com.example.ui.components.SkeuoIconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.repository.BillingRepository
import com.example.ui.viewmodel.ScanViewModel
import com.example.ui.components.GlassBackground
import com.example.ui.components.GlassCard
import com.example.ui.components.Bubbly3DButton

enum class SelectedPlan {
    MONTHLY,
    YEARLY
}

@Composable
fun PremiumPaywallScreen(
    viewModel: ScanViewModel,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = remember(context) { context as? Activity }
    val isPremium by viewModel.isPremium.collectAsStateWithLifecycle()
    val subscriptionDetails by viewModel.billingRepository.subscriptionDetails.collectAsStateWithLifecycle()
    val billingError by viewModel.billingRepository.billingErrorMessage.collectAsStateWithLifecycle()

    var selectedPlan by remember { mutableStateOf(SelectedPlan.YEARLY) }

    // Fetch product details directly from Google Play Console server
    val monthlyProduct = subscriptionDetails.firstOrNull { it.productId == BillingRepository.SUB_MONTHLY }
    val yearlyProduct = subscriptionDetails.firstOrNull { it.productId == BillingRepository.SUB_YEARLY }
    val proProduct = subscriptionDetails.firstOrNull { it.productId == BillingRepository.SUB_PRO }

    // Dynamic offer extraction supporting both individual product IDs and base plans
    val monthlyOffer = monthlyProduct?.subscriptionOfferDetails?.firstOrNull()
        ?: proProduct?.subscriptionOfferDetails?.firstOrNull { it.basePlanId.contains("month", ignoreCase = true) }
        ?: proProduct?.subscriptionOfferDetails?.firstOrNull()

    val yearlyOffer = yearlyProduct?.subscriptionOfferDetails?.firstOrNull()
        ?: proProduct?.subscriptionOfferDetails?.firstOrNull { it.basePlanId.contains("year", ignoreCase = true) }
        ?: proProduct?.subscriptionOfferDetails?.lastOrNull()

    val monthlyFormattedPrice = monthlyOffer?.pricingPhases?.pricingPhaseList?.firstOrNull()?.formattedPrice
    val yearlyFormattedPrice = yearlyOffer?.pricingPhases?.pricingPhaseList?.firstOrNull()?.formattedPrice

    val monthlyDisplayPrice = monthlyFormattedPrice ?: "Loading..."
    val yearlyDisplayPrice = yearlyFormattedPrice ?: "Loading..."

    // Start fresh product query from Google Play Console when Paywall opens
    androidx.compose.runtime.LaunchedEffect(Unit) {
        viewModel.billingRepository.querySubscriptionProducts()
    }

    val scrollState = rememberScrollState()

    GlassBackground(
        modifier = modifier.fillMaxSize().testTag("premium_paywall_scaffold")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Subtle luxury ambient gradient background
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF0D3328).copy(alpha = 0.5f),
                                Color(0xFF081C1B).copy(alpha = 0.25f),
                                Color.Transparent
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Top Close Action Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Skeuomorphic circular close button
                    SkeuoIconButton(
                        onClick = onClose,
                        isDarkSurface = true,
                        containerColor = Color(0xFF1E293B),
                        contentColor = Color(0xFFE2E8F0),
                        capSize = 36.dp,
                        modifier = Modifier.testTag("close_paywall_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Smooth Scrollable Content Body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(scrollState)
                        .padding(horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(4.dp))

                    // 1. Refined Matte Pro Emblem
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF102420))
                            .border(1.dp, Color(0xFF10B981).copy(alpha = 0.42f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.WorkspacePremium,
                            contentDescription = "HalalScan Pro",
                            tint = Color(0xFFF59E0B),
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 2. Title & Subtitle
                    Text(
                        text = "HalalScan Pro",
                        color = Color(0xFFF1F5F9),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Verify your daily food with instant AI precision, deep Shariah rulings & unlimited scans",
                        color = Color(0xFF94A3B8),
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // 3. Free Trial & Value Badge Pill
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF0D2E25),
                        border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.36f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = Color(0xFF34D399),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "7-Day Free Trial Included • Cancel Anytime",
                                color = Color(0xFFA7F3D0),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // 4. Feature Highlights GlassCard
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 24.dp,
                        hasLeafBadge = true,
                        testTag = "pro_features_card"
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ProFeatureItem(
                                icon = Icons.Default.AutoAwesome,
                                iconBg = Color(0xFFFEF3C7),
                                iconTint = Color(0xFFD97706),
                                title = "Instant AI Ingredient Analysis",
                                description = "Snap ingredients on any packaging to detect non-Halal additives in seconds"
                            )

                            ProFeatureItem(
                                icon = Icons.Default.Science,
                                iconBg = Color(0xFFD1FAE5),
                                iconTint = Color(0xFF059669),
                                title = "E-Codes & Additives Encyclopedia",
                                description = "Thousands of additive origins with Halal, Haram & Mushbooh classifications"
                            )

                            ProFeatureItem(
                                icon = Icons.Default.HealthAndSafety,
                                iconBg = Color(0xFFE0F2FE),
                                iconTint = Color(0xFF0284C7),
                                title = "Hidden Haram & Gelatin Detection",
                                description = "Detects hidden animal enzymes, gelatin sources & cross-contaminations"
                            )

                            ProFeatureItem(
                                icon = Icons.Default.Bolt,
                                iconBg = Color(0xFFEDE9FE),
                                iconTint = Color(0xFF7C3AED),
                                title = "Unlimited Daily Barcode Scans",
                                description = "Zero daily scan restrictions with fast offline database lookup"
                            )

                            ProFeatureItem(
                                icon = Icons.Default.Shield,
                                iconBg = Color(0xFFCCFBF1),
                                iconTint = Color(0xFF0D9488),
                                title = "100% Ad-Free & Pure Experience",
                                description = "Clean, fast, distraction-free companion for conscious Muslim shoppers"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // 5. Subscription Plan Cards (Side-by-Side Balanced Cards)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Monthly Plan Card
                        PlanSelectionCard(
                            planName = "Monthly",
                            priceFormatted = monthlyDisplayPrice,
                            subtext = "/ month",
                            badgeText = null,
                            isSelected = selectedPlan == SelectedPlan.MONTHLY,
                            accentColor = Color(0xFF10B981),
                            onClick = { selectedPlan = SelectedPlan.MONTHLY },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("monthly_plan_card")
                        )

                        // Yearly Plan Card (Selected & Recommended)
                        PlanSelectionCard(
                            planName = "Yearly Plan",
                            priceFormatted = yearlyDisplayPrice,
                            subtext = "/ year (Save 35%)",
                            badgeText = "BEST VALUE",
                            isSelected = selectedPlan == SelectedPlan.YEARLY,
                            accentColor = Color(0xFF10B981),
                            onClick = { selectedPlan = SelectedPlan.YEARLY },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("yearly_plan_card")
                        )
                    }

                    // Error Messages
                    AnimatedVisibility(
                        visible = billingError != null,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        val message = billingError
                        if (message != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFEF4444).copy(alpha = 0.15f),
                                border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 10.dp)
                            ) {
                                Text(
                                    text = message,
                                    color = Color(0xFFFCA5A5),
                                    fontSize = 11.5.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }

                // 6. Bottom Sticky CTA Section
                Surface(
                    color = Color(0xFF0B141E),
                    border = BorderStroke(1.dp, Color(0xFF1E293B)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (isPremium) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFF10B981).copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, Color(0xFF10B981)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = Color(0xFF10B981),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Active HalalScan Pro Subscriber",
                                        color = Color(0xFF10B981),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            SkeuoButton(
                                onClick = {
                                    val manageIntent = Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://play.google.com/store/account/subscriptions?package=${context.packageName}")
                                    )
                                    try {
                                        context.startActivity(manageIntent)
                                    } catch (e: Exception) {
                                        try {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/account/subscriptions")))
                                        } catch (ignored: Exception) {}
                                    }
                                },
                                containerColor = Color(0xFF1E293B),
                                contentColor = Color.White,
                                shape = RoundedCornerShape(50),
                                depth = 2.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                            ) {
                                Text("Manage Subscription on Play Store", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                        } else {
                            SkeuoButton(
                                onClick = {
                                    val targetProduct = if (selectedPlan == SelectedPlan.YEARLY) {
                                        yearlyProduct ?: proProduct ?: monthlyProduct
                                    } else {
                                        monthlyProduct ?: proProduct ?: yearlyProduct
                                    }

                                    val targetOfferToken = if (selectedPlan == SelectedPlan.YEARLY) {
                                        yearlyOffer?.offerToken
                                    } else {
                                        monthlyOffer?.offerToken
                                    }

                                    if (activity != null && targetProduct != null) {
                                        viewModel.billingRepository.launchBillingFlow(activity, targetProduct, targetOfferToken)
                                    } else if (activity != null) {
                                        viewModel.billingRepository.querySubscriptionProducts()
                                        viewModel.billingRepository.setBillingError("Connecting to Google Play Store. Please try again.")
                                    } else {
                                        viewModel.billingRepository.setBillingError("Unable to initialize Google Play payment.")
                                    }
                                },
                                containerColor = Color(0xFF059669),
                                contentColor = Color.White,
                                shape = RoundedCornerShape(50),
                                depth = 2.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("upgrade_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.WorkspacePremium,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (selectedPlan == SelectedPlan.YEARLY) {
                                            "Start 7-Day Free Trial"
                                        } else {
                                            "Continue with Monthly Pro"
                                        },
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = Color(0xFF64748B),
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Secured by Google Play • Cancel anytime in Subscriptions",
                                color = Color(0xFF64748B),
                                fontSize = 10.5.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProFeatureItem(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    description: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Sleek dark matte icon chip with 1.dp hairline border
        Surface(
            shape = CircleShape,
            color = iconTint.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, iconTint.copy(alpha = 0.34f)),
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color(0xFFF1F5F9),
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = description,
                color = Color(0xFF94A3B8),
                fontSize = 11.5.sp,
                lineHeight = 15.sp
            )
        }
    }
}

@Composable
private fun PlanSelectionCard(
    planName: String,
    priceFormatted: String,
    subtext: String,
    badgeText: String?,
    isSelected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor by animateColorAsState(
        if (isSelected) Color(0xFF10B981) else Color(0xFF1F303B),
        label = "border_color"
    )
    val cardBg by animateColorAsState(
        if (isSelected) Color(0xFF0E2620) else Color(0xFF0F1B23),
        label = "card_bg"
    )
    val borderWidth by animateDpAsState(
        if (isSelected) 1.5.dp else 1.dp,
        label = "border_width"
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        border = BorderStroke(borderWidth, borderColor),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (badgeText != null) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF059669),
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    Text(
                        text = badgeText,
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(16.dp))
            }

            Text(
                text = planName,
                color = if (isSelected) Color(0xFFF8FAFC) else Color(0xFF94A3B8),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(3.dp))

            Text(
                text = priceFormatted,
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = subtext,
                color = if (isSelected) Color(0xFF34D399) else Color(0xFF64748B),
                fontSize = 10.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}
