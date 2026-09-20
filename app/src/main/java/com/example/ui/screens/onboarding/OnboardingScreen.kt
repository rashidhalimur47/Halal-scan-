package com.example.ui.screens.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.with
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.GoldAccent

data class OnboardingPageData(
    val title: String,
    val description: String,
    val illustrationType: IllustrationType
)

enum class IllustrationType {
    SCANNER,
    AI_DEEP_SEARCH,
    OFFLINE_DIRECTORY
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    var currentPage by remember { mutableStateOf(0) }
    val pages = remember {
        listOf(
            OnboardingPageData(
                title = "Instant Halal Scanning",
                description = "Scan food barcodes directly with your device's camera. Instantly identify Halal status with comprehensive ingredients breakdown.",
                illustrationType = IllustrationType.SCANNER
            ),
            OnboardingPageData(
                title = "AI-Powered Deep Search",
                description = "Deeply analyze product ingredients using server-side Gemini AI. Detect complex additives, hidden derivatives, and cross-contamination.",
                illustrationType = IllustrationType.AI_DEEP_SEARCH
            ),
            OnboardingPageData(
                title = "Comprehensive Directory",
                description = "Access an offline database of common food additives and view detailed rulings according to major Sunni schools of jurisprudence.",
                illustrationType = IllustrationType.OFFLINE_DIRECTORY
            )
        )
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("onboarding_screen_scaffold"),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.surface,
                            MaterialTheme.colorScheme.surface,
                            EmeraldPrimary.copy(alpha = 0.08f)
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Skip Button Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (currentPage < pages.size - 1) {
                        Text(
                            text = "Skip",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = EmeraldPrimary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onFinished() }
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("onboarding_skip_button")
                        )
                    }
                }

                // Illustration & Text Slider Container with custom crossfade
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = currentPage,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(400)) with fadeOut(animationSpec = tween(400))
                        },
                        modifier = Modifier.testTag("onboarding_pager")
                    ) { pageIndex ->
                        val page = pages[pageIndex]
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // High fidelity illustration
                            Box(
                                modifier = Modifier
                                    .size(260.dp)
                                    .padding(bottom = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                when (page.illustrationType) {
                                    IllustrationType.SCANNER -> ScannerIllustration()
                                    IllustrationType.AI_DEEP_SEARCH -> AiIllustration()
                                    IllustrationType.OFFLINE_DIRECTORY -> DirectoryIllustration()
                                }
                            }

                            // Content Details
                            Text(
                                text = page.title,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            )

                            Text(
                                text = page.description,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                                textAlign = TextAlign.Center,
                                lineHeight = 22.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp)
                            )
                        }
                    }
                }

                // Bottom Action & Indicator Area
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Page Indicator Dots
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 32.dp)
                    ) {
                        pages.forEachIndexed { index, _ ->
                            val isSelected = index == currentPage
                            val width by animateDpAsState(
                                targetValue = if (isSelected) 24.dp else 8.dp,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                            )
                            val color by animateColorAsState(
                                targetValue = if (isSelected) EmeraldPrimary else MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                            )
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .height(8.dp)
                                    .width(width)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                        }
                    }

                    // Bottom Navigation Button
                    Button(
                        onClick = {
                            if (currentPage < pages.size - 1) {
                                currentPage++
                            } else {
                                onFinished()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("onboarding_next_button")
                    ) {
                        Text(
                            text = if (currentPage == pages.size - 1) "Get Started" else "Next",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ScannerIllustration() {
    val infiniteTransition = rememberInfiniteTransition()
    
    // Laser scan animation
    val laserY by infiniteTransition.animateFloat(
        initialValue = 0.05f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(2500, easing = EaseInOutQuad),
            repeatMode = RepeatMode.Reverse
        )
    )

    // Floating animation for the hover phone screen
    val floatY by infiniteTransition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        // 1. Ambient Glow Backdrop
        Box(
            modifier = Modifier
                .size(200.dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            EmeraldSoft.copy(alpha = 0.18f),
                            Color.Transparent
                        )
                    )
                )
        )

        // 2. Underlying Product Box Mockup
        Box(
            modifier = Modifier
                .size(130.dp, 180.dp)
                .offset(x = (-15).dp, y = 10.dp)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White, Color(0xFFF8FAFC))
                    ),
                    shape = RoundedCornerShape(12.dp)
                )
                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                .padding(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxSize()) {
                // Product Header Badge Mock
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.7f)
                        .height(14.dp)
                        .background(EmeraldSoft.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
                )
                
                // Simulated Barcode inside the package
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    val offsets = listOf(0.05f, 0.15f, 0.22f, 0.32f, 0.45f, 0.52f, 0.62f, 0.72f, 0.85f, 0.92f)
                    val widths = listOf(0.04f, 0.06f, 0.03f, 0.08f, 0.03f, 0.06f, 0.08f, 0.03f, 0.05f, 0.04f)
                    for (i in offsets.indices) {
                        drawRoundRect(
                            color = Color(0xFF475569),
                            topLeft = Offset(offsets[i] * w, 0f),
                            size = Size(widths[i] * w, h),
                            cornerRadius = CornerRadius(2f, 2f)
                        )
                    }
                }

                // Product footer text mock
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.5f)
                        .height(10.dp)
                        .background(Color(0xFFCBD5E1), RoundedCornerShape(3.dp))
                )
            }
        }

        // 3. Hovering Scanner Viewfinder Screen (Glassmorphic look)
        Box(
            modifier = Modifier
                .size(140.dp, 190.dp)
                .offset(x = 15.dp, y = floatY.dp)
                .background(
                    color = Color.White.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(16.dp)
                )
                .border(
                    width = 2.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(EmeraldPrimary, EmeraldPrimary.copy(alpha = 0.2f))
                    ),
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(12.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Interactive Camera Corner Markers inside viewfinder
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val bounds = 12.dp.toPx()
                    val strokeW = 2.5.dp.toPx()
                    val cornerL = 16.dp.toPx()

                    // Top-Left corner
                    drawArc(
                        color = EmeraldPrimary,
                        startAngle = 180f,
                        sweepAngle = 90f,
                        useCenter = false,
                        topLeft = Offset(0f, 0f),
                        size = Size(bounds * 2, bounds * 2),
                        style = Stroke(strokeW)
                    )
                    // Top-Right corner
                    drawArc(
                        color = EmeraldPrimary,
                        startAngle = 270f,
                        sweepAngle = 90f,
                        useCenter = false,
                        topLeft = Offset(size.width - bounds * 2, 0f),
                        size = Size(bounds * 2, bounds * 2),
                        style = Stroke(strokeW)
                    )
                    // Bottom-Left corner
                    drawArc(
                        color = EmeraldPrimary,
                        startAngle = 90f,
                        sweepAngle = 90f,
                        useCenter = false,
                        topLeft = Offset(0f, size.height - bounds * 2),
                        size = Size(bounds * 2, bounds * 2),
                        style = Stroke(strokeW)
                    )
                    // Bottom-Right corner
                    drawArc(
                        color = EmeraldPrimary,
                        startAngle = 0f,
                        sweepAngle = 90f,
                        useCenter = false,
                        topLeft = Offset(size.width - bounds * 2, size.height - bounds * 2),
                        size = Size(bounds * 2, bounds * 2),
                        style = Stroke(strokeW)
                    )
                }

                // Floating "HALAL" Check Badge inside the scanner frame
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = 20.dp)
                        .background(EmeraldPrimary, RoundedCornerShape(20.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        // Tiny Checkmark
                        Canvas(modifier = Modifier.size(10.dp)) {
                            val w = size.width
                            val h = size.height
                            val checkPath = androidx.compose.ui.graphics.Path().apply {
                                moveTo(w * 0.15f, h * 0.5f)
                                lineTo(w * 0.45f, h * 0.8f)
                                lineTo(w * 0.85f, h * 0.2f)
                            }
                            drawPath(
                                path = checkPath,
                                color = Color.White,
                                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "HALAL",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                // Laser Line overlay
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val laserYPos = size.height * laserY
                    
                    // Laser Beam
                    drawLine(
                        color = EmeraldSoft,
                        start = Offset(0f, laserYPos),
                        end = Offset(size.width, laserYPos),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    // Glow Gradient
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                EmeraldSoft.copy(alpha = 0.25f),
                                Color.Transparent
                            )
                        ),
                        topLeft = Offset(0f, laserYPos),
                        size = Size(size.width, 24.dp.toPx())
                    )
                }
            }
        }
    }
}

@Composable
fun AiIllustration() {
    val infiniteTransition = rememberInfiniteTransition()

    // Gentle floating animations for diagnostic pills
    val pill1Y by infiniteTransition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        )
    )

    val pill2Y by infiniteTransition.animateFloat(
        initialValue = 4f,
        targetValue = -4f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        )
    )

    val pill3Y by infiniteTransition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        )
    )

    // Center Core Glow pulse
    val coreScale by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = EaseInOutQuad),
            repeatMode = RepeatMode.Reverse
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        // Connections Lines (Drawn behind pills)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2
            val cy = size.height / 2

            // Draw link rays to pill coordinates
            val p1 = Offset(cx - 65.dp.toPx(), cy - 50.dp.toPx())
            val p2 = Offset(cx + 70.dp.toPx(), cy + 10.dp.toPx())
            val p3 = Offset(cx - 50.dp.toPx(), cy + 65.dp.toPx())

            val strokeW = 1.5.dp.toPx()
            drawLine(EmeraldPrimary.copy(alpha = 0.25f), Offset(cx, cy), p1, strokeWidth = strokeW)
            drawLine(EmeraldPrimary.copy(alpha = 0.25f), Offset(cx, cy), p2, strokeWidth = strokeW)
            drawLine(EmeraldPrimary.copy(alpha = 0.25f), Offset(cx, cy), p3, strokeWidth = strokeW)
        }

        // 1. Central "Gemini AI Core" Glow Globe
        Box(
            modifier = Modifier
                .size(90.dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            GoldAccent.copy(alpha = 0.15f),
                            Color.Transparent
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp * coreScale)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(EmeraldPrimary.copy(alpha = 0.3f), Color.Transparent)
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(EmeraldPrimary, GoldAccent)
                        ),
                        shape = CircleShape
                    )
            ) {
                // Internal high-contrast core
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .background(Color.White, CircleShape)
                        .align(Alignment.Center)
                )
            }
        }

        // 2. Floating Pill 1: "Lecithin: Safe"
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = 10.dp, y = (40.dp.value + pill1Y).dp)
                .background(Color.White, RoundedCornerShape(12.dp))
                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(6.dp).background(Color(0xFF22C55E), CircleShape))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Lecithin: Safe", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
            }
        }

        // 3. Floating Pill 2: "E471: Doubtful"
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = (-10).dp, y = (20.dp.value + pill2Y).dp)
                .background(Color.White, RoundedCornerShape(12.dp))
                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(6.dp).background(GoldAccent, CircleShape))
                Spacer(modifier = Modifier.width(6.dp))
                Text("E471: Doubtful", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
            }
        }

        // 4. Floating Pill 3: "Gelatin: Pork"
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = 20.dp, y = ((-30).dp.value + pill3Y).dp)
                .background(Color.White, RoundedCornerShape(12.dp))
                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(6.dp).background(Color(0xFFEF4444), CircleShape))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Gelatin: Haram", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
            }
        }
    }
}

@Composable
fun DirectoryIllustration() {
    val infiniteTransition = rememberInfiniteTransition()
    
    val floatOffsetDp by infiniteTransition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(2300, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        // Background Decorative Glow
        Box(
            modifier = Modifier
                .size(180.dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            EmeraldPrimary.copy(alpha = 0.05f),
                            Color.Transparent
                        )
                    )
                )
        )

        // 1. Stacked Rulings cards representing major Islamic Shariah standards (The base)
        Box(
            modifier = Modifier
                .size(150.dp, 130.dp)
                .offset(x = (-10).dp, y = 15.dp)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFFF1F5F9), Color(0xFFE2E8F0))
                    ),
                    shape = RoundedCornerShape(12.dp)
                )
                .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(12.dp))
                .padding(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Shariah Rules", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF475569))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(modifier = Modifier.background(EmeraldPrimary.copy(alpha = 0.15f), RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 3.dp)) {
                        Text("Quran", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                    }
                    Box(modifier = Modifier.background(GoldAccent.copy(alpha = 0.15f), RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 3.dp)) {
                        Text("Sunnah", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = GoldAccent)
                    }
                }
            }
        }

        // 2. Beautiful foreground Search Detail Card (Floating actively)
        Box(
            modifier = Modifier
                .size(160.dp, 120.dp)
                .offset(x = 15.dp, y = floatOffsetDp.dp)
                .background(Color.White, RoundedCornerShape(16.dp))
                .border(1.dp, EmeraldPrimary.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                .padding(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxSize()) {
                // Search Mock Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFF8FAFC), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🔍  E120", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF334155))
                }

                // Detail Result Mock
                Column {
                    Text("Carmine (E120)", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF1E293B))
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Ruling:", fontSize = 10.sp, color = Color(0xFF64748B))
                        Box(
                            modifier = Modifier
                                .background(Color(0xFFFEE2E2), RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("Haram", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFFEF4444))
                        }
                    }
                }
            }
        }
    }
}

private val SurfaceCardLightGradient = Color(0xFFF1F5F9)

