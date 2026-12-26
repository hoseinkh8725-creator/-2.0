package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AppRadii
import com.example.ui.theme.AppSpacing
import com.example.ui.theme.SmartCalendarThemeExtras
import com.example.util.toPersianDigits

private data class OnboardingStepData(
    val icon: ImageVector,
    val title: String,
    val description: String,
    val tipIcon: ImageVector,
    val tipText: String
)

private val ONBOARDING_STEPS = listOf(
    OnboardingStepData(
        icon = Icons.Filled.EditCalendar,
        title = "ثبت سریع و دقیق رویدادها",
        description = "رویدادهای خود را با تاریخ شمسی، ساعت شروع و پایان، مکان و اولویت بالا ثبت کنید و هنگام تداخل زمانی پیشنهاد زمان آزاد دریافت کنید.",
        tipIcon = Icons.Filled.TipsAndUpdates,
        tipText = "می‌توانید از قالب‌های آماده برای ثبت سریع‌تر جلسات و تمرین‌ها استفاده کنید."
    ),
    OnboardingStepData(
        icon = Icons.Filled.Schedule,
        title = "نمودار زمانی و خط زمان حال",
        description = "موقعیت لحظه‌ای خود را با خط زمان حال روی نمودار روزانه ببینید، بازه‌های آزاد را بشناسید و با یک لمس به زمان اکنون برگردید.",
        tipIcon = Icons.Filled.MyLocation,
        tipText = "خط زمان حال هر دقیقه به‌صورت خودکار به‌روز می‌شود و فقط برای روز جاری نمایش داده می‌شود."
    ),
    OnboardingStepData(
        icon = Icons.Filled.CalendarMonth,
        title = "تقویم شمسی با نشانگر دوگانه",
        description = "هنگام مرور روزهای دیگر در تقویم ماهانه یا هفتگی، روز انتخاب‌شده با رنگ اصلی و روز امروز با حاشیه ظریف مشخص می‌ماند تا امروز را گم نکنید.",
        tipIcon = Icons.Filled.Today,
        tipText = "با لمس دوباره روز امروز، نشانگرها در یک نقطه هم‌تراز می‌شوند."
    ),
    OnboardingStepData(
        icon = Icons.Filled.Category,
        title = "مدیریت پویای دسته‌بندی‌ها",
        description = "دسته‌بندی‌های دلخواه خود را بسازید یا حذف کنید تا رویدادها و فیلترهای تقویم دقیقاً مطابق سبک کاری شما مرتب شوند.",
        tipIcon = Icons.Filled.Settings,
        tipText = "هر زمان بخواهید می‌توانید از بخش تنظیمات > راهنمای استفاده دوباره این راهنما را ببینید."
    )
)

@Composable
fun OnboardingScreen(
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = SmartCalendarThemeExtras.colors
    var currentStep by remember { mutableIntStateOf(0) }
    val step = ONBOARDING_STEPS[currentStep]
    val isLastStep = currentStep == ONBOARDING_STEPS.lastIndex

    BackHandler {
        if (currentStep > 0) {
            currentStep -= 1
        } else {
            onFinish()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = AppSpacing.PageMargin, vertical = AppSpacing.Lg),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Header: Step counter + Skip button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(AppRadii.Full))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "مرحله ${(currentStep + 1).toPersianDigits()} از ${ONBOARDING_STEPS.size.toPersianDigits()}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(AppRadii.Full))
                    .clickable(onClick = onFinish)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("onboarding_skip_button")
            ) {
                Text(
                    text = "رد کردن",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Main Animated Step Content
        AnimatedContent(
            targetState = currentStep,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "onboarding_step_content",
            modifier = Modifier.weight(1f)
        ) { idx ->
            val current = ONBOARDING_STEPS[idx]
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 380.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Gradient Icon Badge
                Box(
                    modifier = Modifier
                        .size(112.dp)
                        .shadow(elevation = 10.dp, shape = RoundedCornerShape(AppRadii.Xl))
                        .clip(RoundedCornerShape(AppRadii.Xl))
                        .background(extended.headerGradient(MaterialTheme.colorScheme.primary)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = current.icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(52.dp)
                    )
                }

                Spacer(modifier = Modifier.height(AppSpacing.Lg))

                Text(
                    text = current.title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(AppSpacing.CardGap))

                Text(
                    text = current.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(AppSpacing.Lg))

                // Tip Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(AppRadii.Lg),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(AppSpacing.Md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.CardGap)
                    ) {
                        Icon(
                            imageVector = current.tipIcon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = current.tipText,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Bottom Controls: Dots + Prev / Next / Finish buttons
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.Md),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.Sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ONBOARDING_STEPS.indices.forEach { idx ->
                    val dotWidth by animateDpAsState(
                        targetValue = if (idx == currentStep) 24.dp else 8.dp,
                        label = "dot_width"
                    )
                    Box(
                        modifier = Modifier
                            .width(dotWidth)
                            .height(8.dp)
                            .clip(RoundedCornerShape(AppRadii.Full))
                            .background(
                                if (idx == currentStep) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline
                            )
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.Sm)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(AppRadii.Md))
                        .clickable(enabled = currentStep > 0) {
                            if (currentStep > 0) currentStep -= 1
                        }
                        .testTag("onboarding_prev_button"),
                    shape = RoundedCornerShape(AppRadii.Md),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(
                        alpha = if (currentStep > 0) 1f else 0.45f
                    )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "قبلی",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface.copy(
                                alpha = if (currentStep > 0) 1f else 0.5f
                            )
                        )
                    }
                }

                Button(
                    onClick = {
                        if (isLastStep) onFinish() else currentStep += 1
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag(if (isLastStep) "onboarding_finish_button" else "onboarding_next_button"),
                    shape = RoundedCornerShape(AppRadii.Md),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(
                        text = if (isLastStep) "شروع استفاده" else "مرحله بعدی",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }
    }
}
