package dev.alenajam.opendialer.feature.appShell

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import dev.alenajam.opendialer.core.common.PermissionUtils
import dev.alenajam.opendialer.core.common.telecom.SharedPreferencesCallScreeningPreferences
import dev.alenajam.opendialer.core.common.ui.AppIcon
import dev.alenajam.opendialer.core.common.ui.AppHorizontalDivider
import dev.alenajam.opendialer.core.common.ui.AppSwitch
import dev.alenajam.opendialer.core.common.ui.AvatarShapeGridPicker
import dev.alenajam.opendialer.core.common.ui.AvatarShapeStore
import dev.alenajam.opendialer.core.common.ui.ContactAvatarShape
import dev.alenajam.opendialer.core.common.ui.ExpressiveButton
import dev.alenajam.opendialer.core.common.ui.ExpressiveMotion
import dev.alenajam.opendialer.core.common.ui.ExpressiveTextButton
import dev.alenajam.opendialer.core.common.ui.IconSource
import dev.alenajam.opendialer.core.common.ui.LocalAppIcons
import dev.alenajam.opendialer.core.common.ui.LocalReduceMotion
import dev.alenajam.opendialer.core.common.ui.expressivePressScale
import dev.alenajam.opendialer.core.common.ui.rememberContactAvatarShape
import kotlinx.coroutines.launch

private const val PAGE_WELCOME = 0
private const val PAGE_PERMISSIONS = 1
private const val PAGE_DEFAULT_DIALER = 2
private const val PAGE_CALL_SCREENING = 3
private const val PAGE_AVATAR_SHAPE = 4
private const val PAGE_READY = 5
private const val PAGE_COUNT = 6

@Composable
fun OnboardingScreen(
    onComplete: () -> Unit,
    isDefaultPhoneApp: Boolean,
    hasFullScreenIntentAccess: Boolean,
    onSetAsDefault: () -> Unit,
    onEnableFullScreenIntent: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val reduceMotion = LocalReduceMotion.current
    val screening = remember(context) { SharedPreferencesCallScreeningPreferences(context) }

    val pagerState = rememberPagerState(initialPage = PAGE_WELCOME, pageCount = { PAGE_COUNT })

    var contactsGranted by remember { mutableStateOf(PermissionUtils.hasContactsPermission(context)) }
    var callLogGranted by remember { mutableStateOf(PermissionUtils.hasRecentsPermission(context)) }
    var phoneGranted by remember { mutableStateOf(PermissionUtils.hasMakeCallPermission(context)) }
    var notificationsGranted by remember { mutableStateOf(hasNotificationPermission(context)) }
    var permissionsRequested by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        permissionsRequested = true
        contactsGranted = PermissionUtils.hasContactsPermission(context)
        callLogGranted = PermissionUtils.hasRecentsPermission(context)
        phoneGranted = PermissionUtils.hasMakeCallPermission(context)
        notificationsGranted = hasNotificationPermission(context)
    }

    LaunchedEffect(Unit) {
        contactsGranted = PermissionUtils.hasContactsPermission(context)
        callLogGranted = PermissionUtils.hasRecentsPermission(context)
        phoneGranted = PermissionUtils.hasMakeCallPermission(context)
        notificationsGranted = hasNotificationPermission(context)
    }

    val needsNotificationsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val allPermissionsGranted = contactsGranted && callLogGranted && phoneGranted &&
        (!needsNotificationsPermission || notificationsGranted)

    val goToPage: (Int) -> Unit = { target ->
        scope.launch {
            val coerced = target.coerceIn(0, PAGE_COUNT - 1)
            if (reduceMotion) {
                pagerState.scrollToPage(coerced)
            } else {
                pagerState.animateScrollToPage(
                    page = coerced,
                    animationSpec = ExpressiveMotion.slowSpatial(),
                )
            }
        }
    }

    BackHandler(enabled = pagerState.currentPage > PAGE_WELCOME) {
        goToPage(pagerState.currentPage - 1)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface)
            .background(
                Brush.verticalGradient(
                    listOf(
                        colors.primaryContainer.copy(alpha = 0.24f),
                        Color.Transparent,
                        colors.tertiaryContainer.copy(alpha = 0.18f),
                    )
                )
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Top bar with subtle step indicator and non-blocking Skip action
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.surfaceContainerHigh.copy(alpha = 0.8f),
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                ) {
                    Text(
                        text = stringResource(
                            R.string.onboarding_step_label,
                            pagerState.currentPage + 1,
                            PAGE_COUNT,
                        ),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }

                AnimatedVisibility(
                    visible = pagerState.currentPage != PAGE_READY,
                    enter = fadeIn(if (reduceMotion) snap() else ExpressiveMotion.fastEffects()),
                    exit = fadeOut(if (reduceMotion) snap() else ExpressiveMotion.fastEffects()),
                ) {
                    ExpressiveTextButton(onClick = onComplete) {
                        Text(
                            text = stringResource(R.string.onboarding_skip),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                userScrollEnabled = true,
            ) { currentPage ->
                val isCurrent = pagerState.currentPage == currentPage
                when (currentPage) {
                    PAGE_WELCOME -> WelcomeStep(isVisible = isCurrent)
                    PAGE_PERMISSIONS -> PermissionsStep(
                        isVisible = isCurrent,
                        contactsGranted = contactsGranted,
                        callLogGranted = callLogGranted,
                        phoneGranted = phoneGranted,
                        notificationsGranted = notificationsGranted,
                        showNotifications = needsNotificationsPermission,
                        wasRequested = permissionsRequested,
                        allGranted = allPermissionsGranted,
                        onGrantClick = {
                            val requested = buildList {
                                add(Manifest.permission.READ_CONTACTS)
                                add(Manifest.permission.READ_CALL_LOG)
                                add(Manifest.permission.WRITE_CALL_LOG)
                                add(Manifest.permission.CALL_PHONE)
                                add(Manifest.permission.READ_PHONE_STATE)
                                add(Manifest.permission.ANSWER_PHONE_CALLS)
                                if (needsNotificationsPermission) {
                                    add(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            }.toTypedArray()
                            permissionLauncher.launch(requested)
                        },
                    )
                    PAGE_DEFAULT_DIALER -> DefaultDialerStep(
                        isVisible = isCurrent,
                        isDefaultPhoneApp = isDefaultPhoneApp,
                        hasFullScreenIntentAccess = hasFullScreenIntentAccess,
                        onSetAsDefault = onSetAsDefault,
                        onEnableFullScreenIntent = onEnableFullScreenIntent,
                    )
                    PAGE_CALL_SCREENING -> CallScreeningStep(
                        isVisible = isCurrent,
                        initialBlockUnknown = remember(screening) { screening.isBlockUnknownCallersEnabled() },
                        onToggleBlockUnknown = { enabled ->
                            screening.setBlockUnknownCallersEnabled(enabled)
                        },
                    )
                    PAGE_AVATAR_SHAPE -> AvatarShapeStep(
                        isVisible = isCurrent,
                    )
                    PAGE_READY -> ReadyStep(isVisible = isCurrent)
                }
            }

            // Bottom pill indicator + expressive navigation controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ExpandingPillIndicator(
                    pageCount = PAGE_COUNT,
                    currentPage = pagerState.currentPage,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (pagerState.currentPage > PAGE_WELCOME) {
                        val backInteraction = remember { MutableInteractionSource() }
                        Surface(
                            onClick = { goToPage(pagerState.currentPage - 1) },
                            interactionSource = backInteraction,
                            shape = RoundedCornerShape(50),
                            color = colors.surfaceContainerHigh,
                            contentColor = colors.onSurface,
                            tonalElevation = 0.dp,
                            shadowElevation = 0.dp,
                            modifier = Modifier
                                .height(56.dp)
                                .weight(0.42f)
                                .expressivePressScale(backInteraction, pressedScale = 0.94f),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = stringResource(R.string.onboarding_back),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                )
                            }
                        }
                    }

                    val isLastPage = pagerState.currentPage == PAGE_READY
                    ExpressiveButton(
                        onClick = {
                            if (isLastPage) {
                                onComplete()
                            } else {
                                goToPage(pagerState.currentPage + 1)
                            }
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary,
                        ),
                        modifier = Modifier
                            .height(56.dp)
                            .weight(if (pagerState.currentPage > PAGE_WELCOME) 0.58f else 1f),
                    ) {
                        Text(
                            text = stringResource(
                                if (isLastPage) R.string.onboarding_get_started else R.string.onboarding_next
                            ),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeStep(isVisible: Boolean) {
    val icons = LocalAppIcons.current
    val colors = MaterialTheme.colorScheme
    val appName = stringResource(R.string.app_name)

    StepScrollContainer {
        StaggeredEntrance(visible = isVisible, delayMillis = 0) {
            MorphingShapeAccent(
                shape = ContactAvatarShape.SCALLOPED.toShape(),
                containerColor = colors.primaryContainer,
                icon = icons.phoneFilled,
                iconTint = colors.onPrimaryContainer,
                sizeDp = 112,
                rotateSlowly = true,
            )
        }
        Spacer(Modifier.height(28.dp))
        StaggeredEntrance(visible = isVisible, delayMillis = 60) {
            EyebrowLabel(text = stringResource(R.string.onboarding_eyebrow_welcome))
        }
        Spacer(Modifier.height(10.dp))
        StaggeredEntrance(visible = isVisible, delayMillis = 100) {
            Text(
                text = stringResource(R.string.onboarding_title, appName),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-1.5).sp,
                ),
                color = colors.onSurface,
            )
        }
        Spacer(Modifier.height(16.dp))
        StaggeredEntrance(visible = isVisible, delayMillis = 150) {
            Text(
                text = stringResource(R.string.onboarding_welcome_body),
                style = MaterialTheme.typography.titleMedium.copy(lineHeight = 26.sp),
                color = colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PermissionsStep(
    isVisible: Boolean,
    contactsGranted: Boolean,
    callLogGranted: Boolean,
    phoneGranted: Boolean,
    notificationsGranted: Boolean,
    showNotifications: Boolean,
    wasRequested: Boolean,
    allGranted: Boolean,
    onGrantClick: () -> Unit,
) {
    val icons = LocalAppIcons.current
    val colors = MaterialTheme.colorScheme

    StepScrollContainer {
        StaggeredEntrance(visible = isVisible, delayMillis = 0) {
            MorphingShapeAccent(
                shape = ContactAvatarShape.CLOVER.toShape(),
                containerColor = colors.secondaryContainer,
                icon = icons.callScreening,
                iconTint = colors.onSecondaryContainer,
                sizeDp = 84,
            )
        }
        Spacer(Modifier.height(24.dp))
        StaggeredEntrance(visible = isVisible, delayMillis = 60) {
            EyebrowLabel(text = stringResource(R.string.onboarding_eyebrow_permissions))
        }
        Spacer(Modifier.height(8.dp))
        StaggeredEntrance(visible = isVisible, delayMillis = 100) {
            Text(
                text = stringResource(R.string.onboarding_permissions_title),
                style = MaterialTheme.typography.displayMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-1).sp,
                ),
                color = colors.onSurface,
            )
        }
        Spacer(Modifier.height(12.dp))
        StaggeredEntrance(visible = isVisible, delayMillis = 140) {
            Text(
                text = stringResource(R.string.onboarding_permissions_body),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(24.dp))
        StaggeredEntrance(visible = isVisible, delayMillis = 180) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colors.surfaceContainerLow,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    PermissionRow(
                        icon = icons.contacts,
                        label = stringResource(R.string.onboarding_permission_contacts),
                        granted = contactsGranted,
                        wasRequested = wasRequested,
                    )
                    AppHorizontalDivider(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        thickness = 0.5.dp,
                        color = colors.outlineVariant.copy(alpha = 0.45f),
                    )
                    PermissionRow(
                        icon = icons.recents,
                        label = stringResource(R.string.onboarding_permission_call_log),
                        granted = callLogGranted,
                        wasRequested = wasRequested,
                    )
                    AppHorizontalDivider(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        thickness = 0.5.dp,
                        color = colors.outlineVariant.copy(alpha = 0.45f),
                    )
                    PermissionRow(
                        icon = icons.phone,
                        label = stringResource(R.string.onboarding_permission_phone),
                        granted = phoneGranted,
                        wasRequested = wasRequested,
                    )
                    if (showNotifications) {
                        AppHorizontalDivider(
                            modifier = Modifier.padding(horizontal = 20.dp),
                            thickness = 0.5.dp,
                            color = colors.outlineVariant.copy(alpha = 0.45f),
                        )
                        PermissionRow(
                            icon = icons.info,
                            label = stringResource(R.string.onboarding_permission_notifications),
                            granted = notificationsGranted,
                            wasRequested = wasRequested,
                        )
                    }
                }
            }
        }
        if (!allGranted) {
            Spacer(Modifier.height(16.dp))
            StaggeredEntrance(visible = isVisible, delayMillis = 220) {
                ExpressiveButton(
                    onClick = onGrantClick,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_grant_permissions),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
            }
        }
    }
}

@Composable
private fun DefaultDialerStep(
    isVisible: Boolean,
    isDefaultPhoneApp: Boolean,
    hasFullScreenIntentAccess: Boolean,
    onSetAsDefault: () -> Unit,
    onEnableFullScreenIntent: () -> Unit,
) {
    val icons = LocalAppIcons.current
    val colors = MaterialTheme.colorScheme
    val appName = stringResource(R.string.app_name)

    StepScrollContainer {
        StaggeredEntrance(visible = isVisible, delayMillis = 0) {
            MorphingShapeAccent(
                shape = ContactAvatarShape.GEM.toShape(),
                containerColor = colors.tertiaryContainer,
                icon = icons.phoneFilled,
                iconTint = colors.onTertiaryContainer,
                sizeDp = 84,
            )
        }
        Spacer(Modifier.height(24.dp))
        StaggeredEntrance(visible = isVisible, delayMillis = 60) {
            EyebrowLabel(text = stringResource(R.string.onboarding_eyebrow_default_dialer))
        }
        Spacer(Modifier.height(8.dp))
        StaggeredEntrance(visible = isVisible, delayMillis = 100) {
            Text(
                text = stringResource(R.string.onboarding_default_dialer_title),
                style = MaterialTheme.typography.displayMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-1).sp,
                ),
                color = colors.onSurface,
            )
        }
        Spacer(Modifier.height(12.dp))
        StaggeredEntrance(visible = isVisible, delayMillis = 140) {
            Text(
                text = stringResource(R.string.onboarding_default_dialer_body),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(24.dp))
        StaggeredEntrance(visible = isVisible, delayMillis = 180) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ActionStatusCard(
                    title = stringResource(R.string.setup_default_phone_title, appName),
                    description = stringResource(R.string.setup_default_phone_description, appName),
                    actionLabel = stringResource(R.string.onboarding_set_default_dialer),
                    completed = isDefaultPhoneApp,
                    onClick = onSetAsDefault,
                )
                ActionStatusCard(
                    title = stringResource(R.string.setup_full_screen_title),
                    description = stringResource(R.string.setup_full_screen_description),
                    actionLabel = stringResource(R.string.setup_full_screen_action),
                    completed = hasFullScreenIntentAccess,
                    onClick = onEnableFullScreenIntent,
                )
            }
        }
    }
}

@Composable
private fun CallScreeningStep(
    isVisible: Boolean,
    initialBlockUnknown: Boolean,
    onToggleBlockUnknown: (Boolean) -> Unit,
) {
    val icons = LocalAppIcons.current
    val colors = MaterialTheme.colorScheme
    var blockUnknown by remember { mutableStateOf(initialBlockUnknown) }
    val interactionSource = remember { MutableInteractionSource() }

    StepScrollContainer {
        StaggeredEntrance(visible = isVisible, delayMillis = 0) {
            MorphingShapeAccent(
                shape = ContactAvatarShape.VERY_SUNNY.toShape(),
                containerColor = colors.primaryContainer,
                icon = icons.blockedNumbers,
                iconTint = colors.onPrimaryContainer,
                sizeDp = 84,
            )
        }
        Spacer(Modifier.height(24.dp))
        StaggeredEntrance(visible = isVisible, delayMillis = 60) {
            EyebrowLabel(text = stringResource(R.string.onboarding_eyebrow_call_screening))
        }
        Spacer(Modifier.height(8.dp))
        StaggeredEntrance(visible = isVisible, delayMillis = 100) {
            Text(
                text = stringResource(R.string.onboarding_call_screening_title),
                style = MaterialTheme.typography.displayMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-1).sp,
                ),
                color = colors.onSurface,
            )
        }
        Spacer(Modifier.height(12.dp))
        StaggeredEntrance(visible = isVisible, delayMillis = 140) {
            Text(
                text = stringResource(R.string.onboarding_call_screening_body),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(24.dp))
        StaggeredEntrance(visible = isVisible, delayMillis = 180) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colors.surfaceContainerLow,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .expressivePressScale(interactionSource, pressedScale = 0.985f)
                    .clip(RoundedCornerShape(24.dp))
                    .toggleable(
                        value = blockUnknown,
                        role = Role.Switch,
                        interactionSource = interactionSource,
                        indication = LocalIndication.current,
                        onValueChange = { enabled ->
                            blockUnknown = enabled
                            onToggleBlockUnknown(enabled)
                        },
                    ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.onboarding_enable_call_screening),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.onSurface,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.onboarding_enable_call_screening_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    AppSwitch(checked = blockUnknown, onCheckedChange = null)
                }
            }
        }
    }
}

@Composable
private fun AvatarShapeStep(isVisible: Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val selectedShape = rememberContactAvatarShape(context)

    StepScrollContainer {
        StaggeredEntrance(visible = isVisible, delayMillis = 0) {
            EyebrowLabel(text = stringResource(R.string.onboarding_eyebrow_avatar_shape))
        }
        Spacer(Modifier.height(8.dp))
        StaggeredEntrance(visible = isVisible, delayMillis = 60) {
            Text(
                text = stringResource(R.string.onboarding_avatar_shape_title),
                style = MaterialTheme.typography.displayMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-1).sp,
                ),
                color = colors.onSurface,
            )
        }
        Spacer(Modifier.height(10.dp))
        StaggeredEntrance(visible = isVisible, delayMillis = 100) {
            Text(
                text = stringResource(R.string.onboarding_avatar_shape_body),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(20.dp))
        StaggeredEntrance(visible = isVisible, delayMillis = 140) {
            AvatarShapeGridPicker(
                selectedShape = selectedShape,
                showLivePreview = true,
                onShapeSelected = { shape ->
                    scope.launch { AvatarShapeStore.setShape(context, shape) }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ReadyStep(isVisible: Boolean) {
    val icons = LocalAppIcons.current
    val colors = MaterialTheme.colorScheme

    StepScrollContainer {
        StaggeredEntrance(visible = isVisible, delayMillis = 0) {
            MorphingShapeAccent(
                shape = ContactAvatarShape.SUNNY.toShape(),
                containerColor = colors.primaryContainer,
                icon = icons.check,
                iconTint = colors.onPrimaryContainer,
                sizeDp = 112,
                rotateSlowly = true,
            )
        }
        Spacer(Modifier.height(28.dp))
        StaggeredEntrance(visible = isVisible, delayMillis = 60) {
            EyebrowLabel(text = stringResource(R.string.onboarding_eyebrow_ready))
        }
        Spacer(Modifier.height(10.dp))
        StaggeredEntrance(visible = isVisible, delayMillis = 100) {
            Text(
                text = stringResource(R.string.onboarding_ready_title),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-1.5).sp,
                ),
                color = colors.onSurface,
            )
        }
        Spacer(Modifier.height(16.dp))
        StaggeredEntrance(visible = isVisible, delayMillis = 150) {
            Text(
                text = stringResource(R.string.onboarding_ready_body),
                style = MaterialTheme.typography.titleMedium.copy(lineHeight = 26.sp),
                color = colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StepScrollContainer(
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.Start,
    ) {
        content()
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun EyebrowLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelLarge.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.1.sp,
        ),
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun MorphingShapeAccent(
    shape: Shape,
    containerColor: Color,
    icon: IconSource,
    iconTint: Color,
    sizeDp: Int,
    rotateSlowly: Boolean = false,
) {
    val reduceMotion = LocalReduceMotion.current
    val infiniteTransition = rememberInfiniteTransition(label = "onboardingAccent")
    val rotation by if (!reduceMotion && rotateSlowly) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 22000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "accentRotation",
        )
    } else {
        remember { mutableStateOf(0f) }
    }
    val breath by if (!reduceMotion) {
        infiniteTransition.animateFloat(
            initialValue = 0.97f,
            targetValue = 1.03f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2600),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "accentBreath",
        )
    } else {
        remember { mutableStateOf(1f) }
    }

    Box(
        modifier = Modifier.size(sizeDp.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    rotationZ = rotation
                    scaleX = breath
                    scaleY = breath
                }
                .clip(shape)
                .background(containerColor),
        )
        AppIcon(
            icon = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size((sizeDp * 0.42f).dp),
        )
    }
}

@Composable
private fun StaggeredEntrance(
    visible: Boolean,
    delayMillis: Int,
    content: @Composable () -> Unit,
) {
    val reduceMotion = LocalReduceMotion.current
    if (reduceMotion) {
        content()
        return
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(
            animationSpec = tween(durationMillis = 360, delayMillis = delayMillis)
        ) + slideInVertically(
            animationSpec = tween(durationMillis = 420, delayMillis = delayMillis),
            initialOffsetY = { it / 4 },
        ),
        exit = fadeOut(snap()),
    ) {
        content()
    }
}

@Composable
private fun ExpandingPillIndicator(
    pageCount: Int,
    currentPage: Int,
) {
    val reduceMotion = LocalReduceMotion.current
    val colors = MaterialTheme.colorScheme

    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(pageCount) { index ->
            val selected = index == currentPage
            val width by animateDpAsState(
                targetValue = if (selected) 28.dp else 8.dp,
                animationSpec = if (reduceMotion) snap() else ExpressiveMotion.jellySpatial(),
                label = "pillIndicatorWidth",
            )
            val color by animateColorAsState(
                targetValue = if (selected) colors.primary else colors.outlineVariant,
                animationSpec = if (reduceMotion) snap() else ExpressiveMotion.fastEffects(),
                label = "pillIndicatorColor",
            )
            Box(
                modifier = Modifier
                    .height(8.dp)
                    .width(width)
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}

@Composable
private fun PermissionRow(
    icon: IconSource,
    label: String,
    granted: Boolean,
    wasRequested: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    val statusText = when {
        granted -> stringResource(R.string.onboarding_permission_granted)
        wasRequested -> stringResource(R.string.onboarding_permission_denied)
        else -> stringResource(R.string.onboarding_permission_needed)
    }
    val statusContainer = when {
        granted -> colors.primaryContainer
        wasRequested -> colors.errorContainer
        else -> colors.surfaceContainerHighest
    }
    val statusContent = when {
        granted -> colors.onPrimaryContainer
        wasRequested -> colors.onErrorContainer
        else -> colors.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (granted) colors.primaryContainer else colors.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            AppIcon(
                icon = icon,
                contentDescription = null,
                tint = if (granted) colors.onPrimaryContainer else colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = colors.onSurface,
            modifier = Modifier.weight(1f),
        )
        Surface(
            shape = RoundedCornerShape(50),
            color = statusContainer,
            contentColor = statusContent,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
        ) {
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun ActionStatusCard(
    title: String,
    description: String,
    actionLabel: String,
    completed: Boolean,
    onClick: () -> Unit,
) {
    val icons = LocalAppIcons.current
    val colors = MaterialTheme.colorScheme
    val containerColor = if (completed) colors.primaryContainer else colors.surfaceContainerLow
    val contentColor = if (completed) colors.onPrimaryContainer else colors.onSurface
    val bodyColor = if (completed) colors.onPrimaryContainer.copy(alpha = 0.85f) else colors.onSurfaceVariant

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = contentColor,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = bodyColor,
                    )
                }
                if (completed) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(colors.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        AppIcon(
                            icon = icons.check,
                            contentDescription = stringResource(R.string.setup_step_complete),
                            tint = colors.onPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            if (!completed) {
                ExpressiveButton(
                    onClick = onClick,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.height(48.dp),
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
            }
        }
    }
}

private fun hasNotificationPermission(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }
