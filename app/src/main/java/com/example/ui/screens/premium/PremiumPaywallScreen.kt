package com.example.ui.screens.premium

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.repository.BillingRepository
import com.example.ui.viewmodel.ScanViewModel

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
    var isRestoring by remember { mutableStateOf(false) }
    var restoreFeedbackMessage by remember { mutableStateOf<String?>(null) }
    var isRestoreSuccess by remember { mutableStateOf(false) }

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

    val monthlyDisplayPrice = if (monthlyFormattedPrice != null) "$monthlyFormattedPrice / mo" else "Fetching..."
    val yearlyDisplayPrice = if (yearlyFormattedPrice != null) "$yearlyFormattedPrice / yr" else "Fetching..."

    Surface(
        modifier = modifier.fillMaxSize(),
        color = Color(0xFF090D16)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // --- TOP BAR ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(42.dp)
                        .background(Color(0xFF1E293B).copy(alpha = 0.7f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Close",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF1E293B).copy(alpha = 0.8f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.3f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "👑",
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "HALALSCAN PRO",
                            color = Color(0xFFF59E0B),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp
                        )
                    }
                }

                TextButton(
                    onClick = {
                        if (!isRestoring) {
                            isRestoring = true
                            restoreFeedbackMessage = null
                            viewModel.billingRepository.restorePurchases { success, msg ->
                                isRestoring = false
                                isRestoreSuccess = success
                                restoreFeedbackMessage = msg
                            }
                        }
                    },
                    enabled = !isRestoring
                ) {
                    if (isRestoring) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = Color(0xFFF59E0B),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = "Restore",
                            color = Color(0xFF94A3B8),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // --- SCROLLABLE CONTENT ---
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                // Hero Crown & Glow Box
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(80.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .background(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color(0xFFF59E0B).copy(alpha = 0.35f),
                                        Color(0xFF10B981).copy(alpha = 0.15f),
                                        Color.Transparent
                                    )
                                ),
                                shape = CircleShape
                            )
                    )
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF131C2E),
                        border = androidx.compose.foundation.BorderStroke(2.dp, Color(0xFFF59E0B)),
                        shadowElevation = 10.dp,
                        modifier = Modifier.size(62.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "👑",
                                fontSize = 30.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Title & Subtitle with generous line height and centered balance
                Text(
                    text = "Unlock Unlimited Halal Integrity",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    lineHeight = 28.sp,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Scan anytime without daily limits. Powered by deep Shariah AI & instant packaging OCR.",
                    color = Color(0xFF94A3B8),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 19.sp,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(22.dp))

                // Feature List Card
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF1E293B)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        PaywallFeatureItem(
                            icon = Icons.Default.LockOpen,
                            iconTint = Color(0xFF10B981),
                            title = "Unlimited Daily Scans",
                            subtitle = "No 3/day restrictions. Scan unlimited barcodes & foods anytime."
                        )
                        PaywallFeatureItem(
                            icon = Icons.Default.Bolt,
                            iconTint = Color(0xFFF59E0B),
                            title = "Lightning-Fast OCR Ingredients",
                            subtitle = "Snap packaging text and detect hidden E-codes in milliseconds."
                        )
                        PaywallFeatureItem(
                            icon = Icons.Default.HealthAndSafety,
                            iconTint = Color(0xFF38BDF8),
                            title = "Deep Shariah & Additive Cross-Check",
                            subtitle = "Multi-madhab Shariah rulings & non-halal cross contamination checks."
                        )
                        PaywallFeatureItem(
                            icon = Icons.Default.Shield,
                            iconTint = Color(0xFFA855F7),
                            title = "100% Ad-Free & Priority Server Speed",
                            subtitle = "Pure, private experience with maximum server bandwidth."
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Section Title
                Text(
                    text = "SELECT YOUR PLAN",
                    color = Color(0xFF64748B),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, bottom = 8.dp)
                )

                // Plan Cards (Yearly & Monthly)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Yearly Card (Best Value)
                    PlanSelectionCard(
                        title = "Yearly Plan",
                        price = yearlyDisplayPrice,
                        badge = "BEST VALUE (SAVE 35%)",
                        badgeColor = Color(0xFFF59E0B),
                        isSelected = selectedPlan == SelectedPlan.YEARLY,
                        onClick = { selectedPlan = SelectedPlan.YEARLY },
                        modifier = Modifier.weight(1f)
                    )

                    // Monthly Card
                    PlanSelectionCard(
                        title = "Monthly Plan",
                        price = monthlyDisplayPrice,
                        badge = "FLEXIBLE",
                        badgeColor = Color(0xFF10B981),
                        isSelected = selectedPlan == SelectedPlan.MONTHLY,
                        onClick = { selectedPlan = SelectedPlan.MONTHLY },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Restore Feedback Banner
                AnimatedVisibility(
                    visible = restoreFeedbackMessage != null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    restoreFeedbackMessage?.let { msg ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isRestoreSuccess) Color(0xFF10B981).copy(alpha = 0.15f) else Color(0xFF3B82F6).copy(alpha = 0.15f),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isRestoreSuccess) Color(0xFF10B981) else Color(0xFF3B82F6)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isRestoreSuccess) Icons.Default.CheckCircle else Icons.Default.Shield,
                                    contentDescription = null,
                                    tint = if (isRestoreSuccess) Color(0xFF10B981) else Color(0xFF38BDF8),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = msg,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                }

                // Billing Error Banner
                AnimatedVisibility(
                    visible = billingError != null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    billingError?.let { err ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFEF4444).copy(alpha = 0.12f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = err,
                                    color = Color(0xFFFCA5A5),
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = { viewModel.billingRepository.clearBillingError() }
                                ) {
                                    Text("Dismiss", color = Color(0xFF94A3B8), fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }

            // --- BOTTOM FIXED ACTION BAR ---
            Surface(
                color = Color(0xFF0F172A),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF1E293B)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (isPremium) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF10B981).copy(alpha = 0.15f),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF10B981)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = Color(0xFF10B981),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "You are currently a HalalScan Pro Subscriber!",
                                        color = Color(0xFF10B981),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    val manageIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/account/subscriptions?package=${context.packageName}"))
                                    try {
                                        context.startActivity(manageIntent)
                                    } catch (e: Exception) {
                                        try {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/account/subscriptions")))
                                        } catch (ignored: Exception) {}
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF334155)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text("Manage / Cancel on Google Play", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                        }
                    } else {
                        Button(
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
                                    viewModel.billingRepository.setBillingError("Connecting to Google Play Store. Please check internet connection.")
                                } else {
                                    viewModel.billingRepository.setBillingError("Unable to initialize Google Play payment. Activity window is not attached.")
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selectedPlan == SelectedPlan.YEARLY) Color(0xFFF59E0B) else Color(0xFF10B981)
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = if (selectedPlan == SelectedPlan.YEARLY) Color.Black else Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (selectedPlan == SelectedPlan.YEARLY) {
                                        "Upgrade to Pro Yearly"
                                    } else {
                                        "Upgrade to Pro Monthly"
                                    },
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selectedPlan == SelectedPlan.YEARLY) Color.Black else Color.White
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Auto-renews via Google Play. Cancel anytime in Play Store Subscriptions.",
                        color = Color(0xFF64748B),
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 15.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun PaywallFeatureItem(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = iconTint.copy(alpha = 0.12f),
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
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = Color(0xFF94A3B8),
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }
    }
}

@Composable
private fun PlanSelectionCard(
    title: String,
    price: String,
    badge: String,
    badgeColor: Color,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) Color(0xFF1E293B) else Color(0xFF0F172A),
        border = androidx.compose.foundation.BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) badgeColor else Color(0xFF334155)
        ),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Badge
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = badgeColor.copy(alpha = 0.18f),
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                Text(
                    text = badge,
                    color = badgeColor,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            Text(
                text = title,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = price,
                color = if (isSelected) badgeColor else Color(0xFFCBD5E1),
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Checkmark Circle
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) badgeColor else Color(0xFF334155)),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}
