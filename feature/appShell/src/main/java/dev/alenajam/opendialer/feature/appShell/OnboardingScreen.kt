package dev.alenajam.opendialer.feature.appShell

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimatedContentApi
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.slideInHorizontal
import androidx.compose.animation.slideOutHorizontal
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.pointerinput.pointerInput
import androidx.compose.foundation.pointerinput.detectTapGestures
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalReduceMotion
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import dev.alenajam.opendialer.core.common.PermissionUtils
import dev.alenajam.opendialer.core.common.SharedPreferenceHelper
import dev.alenajam.opendialer.core.common.telecom.SharedPreferencesCallScreeningPreferences
import dev.alenajam.opendialer.core.common.ui.AppIcon
import dev.alenajam.opendialer.core.common.ui.ContactAvatar
import dev.alenajam.opendialer.core.common.ui.ContactAvatarShape
import dev.alenajam.opendialer.core.common.ui.ExpressiveButton
import dev.alenajam.opendialer.core.common.ui.ExpressiveIconButton
import dev.alenajam.opendialer.core.common.ui.ExpressiveMotion
import dev.alenajam.opendialer.core.common.ui.ExpressiveOutlinedButton
import dev.alenajam.opendialer.core.common.ui.LocalAppIcons
import dev.alenajam.opendialer.core.common.ui.LocalContactAvatarShape
import dev.alenajam.opendialer.core.common.ui.rememberContactAvatarShape
import dev.alenajam.opendialer.core.common.ui.contactAvatarShape

private const val PAGE_WELCOME = 0
private const val PAGE_PERMISSIONS = 1
private const val PAGE_DEFAULT_DIALER = 2
private const val PAGE_CALL_SCREENING = 3
private const val PAGE_AVATAR_SHAPE = 4
private const val PAGE_READY = 5

private val PAGE_TITLES = intArrayOf(
    R.string.onboarding_welcome_title,
    R.string.onboarding_permissions_title,
    R.string.onboarding_default_dialer_title,
    R.string.onboarding_call_screening_title,
    R.string.onboarding_avatar_shape_title,
    R.string.onboarding_ready_title,
)

@OptIn(ExperimentalAnimatedContentApi::class, ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(
    onComplete: () -> Unit,
    isDefaultPhoneApp: Boolean,
    hasFullScreenIntentAccess: Boolean,
    onSetAsDefault: () -> Unit,
    onEnableFullScreenIntent: () -> Unit,
) {
    val context = LocalContext.current
    val appName = stringResource(R.string.app_name)
    val icons = LocalAppIcons.current
    val screening = SharedPreferencesCallScreeningPreferences(context)

    var page by remember { mutableStateOf(PAGE_WELCOME) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val allGranted = results.values.all { it == PackageManager.PERMISSION_GRANTED }
        if (allGranted) {
            permissionGranted = true
        }
    }
    var permissionGranted by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        permissionGranted = PermissionUtils.hasContactsPermission(context) &&
            PermissionUtils.hasRecentsPermission(context) &&
            PermissionUtils.hasMakeCallPermission(context)
    }

    val canGrant = !permissionGranted

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(PAGE_TITLES[page])) },
                colors = androidx.compose.material3.TopAppBarDefaults.mediumTopAppBarColors(
                    containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface
                ),
                actions = {
                    if (page != PAGE_READY) {
                        ExpressiveOutlinedButton(
                            onClick = { onComplete() },
                            modifier = Modifier.padding(end = 8.dp),
                        ) {
                            Text(text = stringResource(R.string.onboarding_skip))
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AnimatedContent(
                targetState = page,
                transitionSpec = {
                    if (targetState > currentState) {
                        slideInHorizontal(initialOffsetX = { it.size.width }) +
                            slideOutHorizontal(targetOffsetX = { -it.size.width / 3f })
                    } else {
                        slideInHorizontal(initialOffsetX = { -it.size.width / 3f }) +
                            slideOutHorizontal(targetOffsetX = { it.size.width })
                    }
                },
            ) { targetPage ->
                when (targetPage) {
                    PAGE_WELCOME -> WelcomePage(appName = appName)
                    PAGE_PERMISSIONS -> PermissionsPage(
                        granted = permissionGranted,
                        canGrant = canGrant,
                        onGrant = {
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.READ_CONTACTS,
                                    Manifest.permission.WRITE_CONTACTS,
                                    Manifest.permission.READ_CALL_LOG,
                                    Manifest.permission.WRITE_CALL_LOG,
                                    Manifest.permission.CALL_PHONE,
                                    Manifest.permission.READ_PHONE_STATE
                                )
                            )
                        },
                    )
                    PAGE_DEFAULT_DIALER -> DefaultDialerPage(
                        isDefault = isDefaultPhoneApp,
                        hasFullScreen = hasFullScreenIntentAccess,
                        onSetAsDefault = onSetAsDefault,
                        onEnableFullScreen = onEnableFullScreenIntent,
                    )
                    PAGE_CALL_SCREENING -> CallScreeningPage(
                        enabled = screening.isBlockUnknownCallersEnabled(),
                        onEnabledChange = { screening.setBlockUnknownCallersEnabled(it) },
                    )
                    PAGE_AVATAR_SHAPE -> AvatarShapePage()
                    PAGE_READY -> ReadyPage(appName = appName)
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
            ) {
                (0..PAGE_READY).forEach { index ->
                    PageDot(selected = index == page)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (page > PAGE_WELCOME) {
                    ExpressiveOutlinedButton(
                        onClick = { page = page - 1 },
                    ) {
                        Text(text = stringResource(R.string.onboarding_back))
                    }
                } else {
                    Spacer(modifier = Modifier.width(80.dp))
                }

                if (page == PAGE_READY) {
                    ExpressiveButton(
                        onClick = { onComplete() },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = stringResource(R.string.onboarding_get_started))
                    }
                } else {
                    ExpressiveButton(
                        onClick = { page = page + 1 },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = stringResource(R.string.onboarding_next))
                    }
                }
            }
        }
    }

    BackHandler { onComplete() }
}

@Composable
private fun WelcomePage(appName: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.onboarding_welcome_title),
            style = androidx.compose.material3.MaterialTheme.typography.headlineMedium,
            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.onboarding_welcome_body),
            style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun PermissionsPage(
    granted: Boolean,
    canGrant: Boolean,
    onGrant: () -> Unit,
) {
    val context = LocalContext.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.onboarding_permissions_title),
            style = androidx.compose.material3.MaterialTheme.typography.headlineMedium,
            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.onboarding_permissions_body),
            style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(24.dp))
        PermissionChip(
            label = stringResource(R.string.onboarding_permission_contacts),
            granted = PermissionUtils.hasContactsPermission(context),
        )
        PermissionChip(
            label = stringResource(R.string.onboarding_permission_call_log),
            granted = PermissionUtils.hasRecentsPermission(context),
        )
        PermissionChip(
            label = stringResource(R.string.onboarding_permission_phone),
            granted = PermissionUtils.hasMakeCallPermission(context),
        )
        Spacer(modifier = Modifier.height(24.dp))
        ExpressiveButton(
            onClick = onGrant,
            enabled = canGrant,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(
                    if (granted) R.string.onboarding_permission_granted else R.string.onboarding_grant_permissions
                )
            )
        }
    }
}

@Composable
private fun DefaultDialerPage(
    isDefault: Boolean,
    hasFullScreen: Boolean,
    onSetAsDefault: () -> Unit,
    onEnableFullScreen: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.onboarding_default_dialer_title),
            style = androidx.compose.material3.MaterialTheme.typography.headlineMedium,
            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.onboarding_default_dialer_body),
            style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(24.dp))
        PermissionChip(
            label = stringResource(R.string.setup_default_phone_title, LocalContext.current.getString(R.string.app_name)),
            granted = isDefault,
        )
        PermissionChip(
            label = stringResource(R.string.setup_full_screen_title),
            granted = hasFullScreen,
        )
        Spacer(modifier = Modifier.height(24.dp))
        if (!isDefault) {
            ExpressiveButton(
                onClick = onSetAsDefault,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(R.string.onboarding_set_default_dialer))
            }
        }
        if (!hasFullScreen) {
            Spacer(modifier = Modifier.height(12.dp))
            ExpressiveOutlinedButton(
                onClick = onEnableFullScreen,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(R.string.setup_full_screen_action))
            }
        }
    }
}

@Composable
private fun CallScreeningPage(
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.onboarding_call_screening_title),
            style = androidx.compose.material3.MaterialTheme.typography.headlineMedium,
            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.onboarding_call_screening_body),
            style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Switch(
                checked = enabled,
                onCheckedChange = onEnabledChange,
            )
            Text(
                text = stringResource(R.string.onboarding_enable_call_screening),
                style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun AvatarShapePage() {
    val context = LocalContext.current
    val currentShape = rememberContactAvatarShape(context)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.onboarding_avatar_shape_title),
            style = androidx.compose.material3.MaterialTheme.typography.headlineMedium,
            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.onboarding_avatar_shape_body),
            style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(20.dp))
        LazyColumn(
            modifier = Modifier.fillMaxWidth().height(140.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            items(
                items = ContactAvatarShape.entries,
                key = { it.name },
            ) { shape ->
                AvatarShapeOption(
                    shape = shape,
                    selected = shape == currentShape,
                    onClick = {
                        SharedPreferenceHelper.setAvatarShape(context = context, shape = shape)
                    },
                )
            }
        }
    }
}

@Composable
private fun AvatarShapeOption(
    shape: ContactAvatarShape,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val label = when (shape) {
        ContactAvatarShape.CIRCLE -> R.string.avatar_shape_circle
        ContactAvatarShape.SQUIRCLE -> R.string.avatar_shape_squircle
        ContactAvatarShape.SCALLOPED -> R.string.avatar_shape_scalloped
        ContactAvatarShape.CLOVER -> R.string.avatar_shape_clover
        ContactAvatarShape.PILL -> R.string.avatar_shape_pill
        ContactAvatarShape.GEM -> R.string.avatar_shape_gem
    }
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (selected || pressed) 1.06f else 1f,
        animationSpec = if (LocalReduceMotion.current) snap() else ExpressiveMotion.fastSpatial(),
    )

    Card(
        modifier = Modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .pointerInput(Unit) {
                detectTapGestures(onPress = { press -> pressed = press }, onClick = { onClick() })
            }
            .padding(horizontal = 4.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                androidx.compose.material3.MaterialTheme.colorScheme.primaryContainer
            } else {
                androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(44.dp).contactAvatarShape(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "A",
                    style = androidx.compose.material3.MaterialTheme.typography.titleMedium.copy(
                        fontSize = 20.sp,
                    ),
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = stringResource(label),
                    style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = shape.description,
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = stringResource(R.string.avatar_shape_selected),
                    tint = androidx.compose.material3.MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

@Composable
private fun ReadyPage(appName: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = null,
            modifier = Modifier.size(56.dp),
            tint = androidx.compose.material3.MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.onboarding_ready_title),
            style = androidx.compose.material3.MaterialTheme.typography.headlineMedium,
            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.onboarding_ready_body),
            style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun PermissionChip(label: String, granted: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier.size(10.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (granted) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier.size(6.dp),
                    tint = androidx.compose.material3.MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
        Text(
            text = label,
            style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = stringResource(
                if (granted) R.string.onboarding_permission_granted else R.string.onboarding_permission_needed
            ),
            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
            color = if (granted) {
                androidx.compose.material3.MaterialTheme.colorScheme.primary
            } else {
                androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

@Composable
private fun PageDot(selected: Boolean) {
    Row(
        modifier = Modifier.padding(horizontal = 4.dp).size(if (selected) 24.dp else 8.dp, 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.material3.Surface(
            modifier = Modifier.fillMaxSize(),
            shape = if (selected) RoundedCornerShape(12.dp) else RoundedCornerShape(4.dp),
            color = if (selected) {
                androidx.compose.material3.MaterialTheme.colorScheme.primary
            } else {
                androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.32f)
            },
        )
    }
}
