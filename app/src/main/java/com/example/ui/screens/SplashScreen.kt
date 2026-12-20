package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.ImageCodec
import com.example.ui.theme.CoralRed
import com.example.ui.theme.DeepPlum
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.PastelGreen
import com.example.ui.theme.PastelPurple
import com.example.ui.theme.PastelYellow
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.SunnyYellow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SplashScreen(
    customLogoBase64: String? = null,
    customSplashBase64: String? = null,
    onSplashFinished: () -> Unit
) {
    val logoScale = remember { Animatable(0.72f) }
    val logoAlpha = remember { Animatable(0f) }
    val titleAlpha = remember { Animatable(0f) }
    val subtitleAlpha = remember { Animatable(0f) }
    val screenFade = remember { Animatable(1f) }

    val infiniteTransition = rememberInfiniteTransition(label = "particles")
    val phase = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "particlePhase"
    )

    LaunchedEffect(Unit) {
        launch { logoAlpha.animateTo(1f, tween(450, easing = FastOutSlowInEasing)) }
        launch { logoScale.animateTo(1f, tween(600, easing = FastOutSlowInEasing)) }
        delay(260)
        launch { titleAlpha.animateTo(1f, tween(420)) }
        delay(200)
        launch { subtitleAlpha.animateTo(1f, tween(380)) }
        delay(950)
        screenFade.animateTo(0f, tween(260))
        onSplashFinished()
    }

    val splashBitmap = remember(customSplashBase64) { ImageCodec.decodeBase64ToImageBitmap(customSplashBase64) }
    val logoBitmap = remember(customLogoBase64) { ImageCodec.decodeBase64ToImageBitmap(customLogoBase64) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(screenFade.value)
            .background(
                Brush.linearGradient(
                    colors = listOf(PureWhite, PastelPurple, PastelYellow, PastelGreen)
                )
            )
    ) {
        if (splashBitmap != null) {
            Image(
                bitmap = splashBitmap,
                contentDescription = null,
                modifier = Modifier.fillMaxSize().alpha(0.14f),
                contentScale = ContentScale.Crop
            )
        }

        // Playful pastel light particles in Purple, Green, Yellow & Coral Red
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(RoyalPurple.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(w * 0.5f, h * 0.40f),
                    radius = w * 0.50f
                ),
                center = Offset(w * 0.5f, h * 0.40f),
                radius = w * 0.50f
            )
            val p = phase.value
            val points = listOf(
                Triple(0.18f, 0.22f, RoyalPurple),
                Triple(0.82f, 0.25f, EmeraldGreen),
                Triple(0.24f, 0.68f, SunnyYellow),
                Triple(0.76f, 0.64f, CoralRed),
                Triple(0.14f, 0.46f, EmeraldGreen),
                Triple(0.86f, 0.48f, RoyalPurple)
            )
            points.forEachIndexed { idx, (px, py, dotColor) ->
                val dx = cos(p + idx) * 14f
                val dy = sin(p + idx * 1.3f) * 18f
                drawCircle(
                    color = dotColor.copy(alpha = 0.40f),
                    radius = 6f + (idx % 3) * 3f,
                    center = Offset(w * px + dx, h * py + dy)
                )
            }
        }

        TextButton(
            onClick = onSplashFinished,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(12.dp)
                .testTag("skip_splash_button")
        ) {
            Text("Skip", color = RoyalPurple, fontWeight = FontWeight.SemiBold)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .scale(logoScale.value)
                    .alpha(logoAlpha.value)
                    .size(148.dp)
                    .clip(CircleShape)
                    .background(PureWhite)
                    .border(
                        width = 3.5.dp,
                        brush = Brush.sweepGradient(listOf(RoyalPurple, EmeraldGreen, SunnyYellow, CoralRed, RoyalPurple)),
                        shape = CircleShape
                    )
                    .padding(7.dp),
                contentAlignment = Alignment.Center
            ) {
                if (logoBitmap != null) {
                    Image(
                        bitmap = logoBitmap,
                        contentDescription = "Shree Abhimanyu Public Senior Secondary School Logo",
                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.school_logo),
                        contentDescription = "Shree Abhimanyu Public Senior Secondary School Logo",
                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            Text(
                text = "SHREE ABHIMANYU PUBLIC\nSENIOR SECONDARY SCHOOL",
                style = MaterialTheme.typography.headlineMedium.copy(
                    letterSpacing = 0.8.sp,
                    lineHeight = 31.sp
                ),
                color = DeepPlum,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(titleAlpha.value)
            )

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                modifier = Modifier.alpha(subtitleAlpha.value),
                shape = RoundedCornerShape(50),
                color = SoftLavender,
                border = BorderStroke(1.dp, RoyalPurple.copy(alpha = 0.25f))
            ) {
                Text(
                    text = "DIDWANA ROAD, JAYAL",
                    style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.4.sp),
                    color = RoyalPurple,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Director: Ravi Kulhari",
                style = MaterialTheme.typography.labelLarge,
                color = InkSecondary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.alpha(subtitleAlpha.value)
            )
        }
    }
}
