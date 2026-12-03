package dev.alenajam.opendialer.feature.calls.widget

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceComposable
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProviders as GlanceColorProviders
import androidx.glance.layout.Alignment
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.RowScope
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.material3.ColorProviders
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import dev.alenajam.opendialer.core.common.PermissionUtils
import dev.alenajam.opendialer.core.common.ui.backgroundDark
import dev.alenajam.opendialer.core.common.ui.backgroundLight
import dev.alenajam.opendialer.core.common.ui.onBackgroundDark
import dev.alenajam.opendialer.core.common.ui.onBackgroundLight
import dev.alenajam.opendialer.core.common.ui.onPrimaryContainerDark
import dev.alenajam.opendialer.core.common.ui.onPrimaryContainerLight
import dev.alenajam.opendialer.core.common.ui.onSurfaceDark
import dev.alenajam.opendialer.core.common.ui.onSurfaceLight
import dev.alenajam.opendialer.core.common.ui.onSurfaceVariantDark
import dev.alenajam.opendialer.core.common.ui.onSurfaceVariantLight
import dev.alenajam.opendialer.core.common.ui.outlineDark
import dev.alenajam.opendialer.core.common.ui.outlineLight
import dev.alenajam.opendialer.core.common.ui.primaryContainerDark
import dev.alenajam.opendialer.core.common.ui.primaryContainerLight
import dev.alenajam.opendialer.core.common.ui.primaryDark
import dev.alenajam.opendialer.core.common.ui.primaryLight
import dev.alenajam.opendialer.core.common.ui.secondaryContainerDark
import dev.alenajam.opendialer.core.common.ui.secondaryContainerLight
import dev.alenajam.opendialer.core.common.ui.secondaryDark
import dev.alenajam.opendialer.core.common.ui.secondaryLight
import dev.alenajam.opendialer.core.common.ui.surfaceDark
import dev.alenajam.opendialer.core.common.ui.surfaceLight
import dev.alenajam.opendialer.core.common.ui.surfaceVariantDark
import dev.alenajam.opendialer.core.common.ui.surfaceVariantLight
import dev.alenajam.opendialer.core.common.ui.tertiaryContainerDark
import dev.alenajam.opendialer.core.common.ui.tertiaryContainerLight
import dev.alenajam.opendialer.core.common.ui.tertiaryDark
import dev.alenajam.opendialer.core.common.ui.tertiaryLight
import dev.alenajam.opendialer.data.contacts.DialerContactEntity
import dev.alenajam.opendialer.data.contacts.FavoriteContactsData
import dev.alenajam.opendialer.feature.calls.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Home-screen speed dial for starred contacts.
 *
 * Reads the same starred-contacts query as the in-app favorites strip so both surfaces stay in
 * sync, and hands calls to [SpeedDialCallActivity] which reuses the remembered-SIM placement
 * logic instead of asking Telecom for an arbitrary account.
 */
class FavoritesSpeedDialWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val favorites = withContext(Dispatchers.IO) { loadFavorites(context) }
        provideContent {
            GlanceTheme(colors = SpeedDialColors) {
                FavoritesWidgetContent(favorites)
            }
        }
    }

    private fun loadFavorites(context: Context): List<WidgetFavorite> {
        if (!PermissionUtils.hasContactsPermission(context)) return emptyList()
        return runCatching {
            FavoriteContactsData.getCursor(context.contentResolver)?.use { cursor ->
                FavoriteContactsData.getData(cursor)
            }.orEmpty()
        }.getOrDefault(emptyList())
            .filter { it.starred == 1 && it.number.isNotBlank() }
            .distinctBy { it.id }
            .take(MAX_FAVORITES)
            .map { contact -> contact.toWidgetFavorite(context) }
    }

    private fun DialerContactEntity.toWidgetFavorite(context: Context): WidgetFavorite =
        WidgetFavorite(
            id = dataId,
            name = name,
            number = number,
            photo = photoUri?.let { loadPhoto(context, it) },
        )

    private fun loadPhoto(context: Context, uri: String): Bitmap? = runCatching {
        val parsed = Uri.parse(uri)
        val bounds = context.contentResolver.openInputStream(parsed)?.use { stream ->
            BitmapFactory.Options().apply {
                inJustDecodeBounds = true
                BitmapFactory.decodeStream(stream, null, this)
            }
        } ?: return null
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight)
        }
        context.contentResolver.openInputStream(parsed)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        }
    }.getOrNull()

    private fun sampleSizeFor(width: Int, height: Int): Int {
        var sample = 1
        val target = AVATAR_PIXELS * 2
        while (width / sample > target && height / sample > target) {
            sample *= 2
        }
        return sample
    }
}

@GlanceComposable
@Composable
private fun FavoritesWidgetContent(favorites: List<WidgetFavorite>) {
    val context = LocalContext.current
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.widgetBackground)
            .cornerRadius(24.dp)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
        horizontalAlignment = Alignment.Start,
    ) {
        Text(
            text = context.getString(R.string.favorites_widget_label),
            style = captionStyle(GlanceTheme.colors.onSurfaceVariant),
        )
        Spacer(modifier = GlanceModifier.height(8.dp))

        if (favorites.isEmpty()) {
            Text(
                text = context.getString(R.string.favorites_widget_empty),
                style = bodyStyle(GlanceTheme.colors.onSurfaceVariant),
                maxLines = 2,
            )
        } else {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                favorites.forEachIndexed { index, favorite ->
                    WidgetFavoriteItem(favorite = favorite, index = index)
                }
            }
        }
    }
}

@GlanceComposable
@Composable
private fun RowScope.WidgetFavoriteItem(
    favorite: WidgetFavorite,
    index: Int,
) {
    val context = LocalContext.current
    val callLabel = context.getString(R.string.favorites_widget_call, favorite.name)
    val callIntent = Intent(context, SpeedDialCallActivity::class.java)
        .putExtra(SpeedDialCallActivity.EXTRA_NUMBER, favorite.number)
        .setData(Uri.fromParts("tel", favorite.number, null))

    Column(
        modifier = GlanceModifier
            .defaultWeight()
            .padding(horizontal = 2.dp)
            .clickable(actionStartActivity(callIntent)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = GlanceModifier
                .size(AVATAR_SIZE)
                .cornerRadius(AVATAR_CORNER)
                .background(containerColor(GlanceTheme.colors, index)),
            contentAlignment = Alignment.Center,
        ) {
            val photo = favorite.photo
            if (photo != null) {
                Image(
                    provider = ImageProvider(photo),
                    contentDescription = callLabel,
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .cornerRadius(AVATAR_CORNER),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Text(
                    text = favorite.initial,
                    style = TextStyle(
                        color = onContainerColor(GlanceTheme.colors, index),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
            }
        }
        Spacer(modifier = GlanceModifier.height(6.dp))
        Text(
            text = favorite.name,
            modifier = GlanceModifier.fillMaxWidth(),
            style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            ),
            maxLines = 1,
        )
    }
}

private fun containerColor(colors: GlanceColorProviders, index: Int): ColorProvider =
    when (index % 3) {
        0 -> colors.primaryContainer
        1 -> colors.secondaryContainer
        else -> colors.tertiaryContainer
    }

private fun onContainerColor(colors: GlanceColorProviders, index: Int): ColorProvider =
    when (index % 3) {
        0 -> colors.onPrimaryContainer
        1 -> colors.onSecondaryContainer
        else -> colors.onTertiaryContainer
    }

private fun captionStyle(color: ColorProvider): TextStyle = TextStyle(
    color = color,
    fontSize = 12.sp,
    fontWeight = FontWeight.Medium,
)

private fun bodyStyle(color: ColorProvider): TextStyle = TextStyle(
    color = color,
    fontSize = 13.sp,
)

private val AVATAR_SIZE = 54.dp
private val AVATAR_CORNER = 17.dp
private const val AVATAR_PIXELS = 56
private const val MAX_FAVORITES = 4

private data class WidgetFavorite(
    val id: Long,
    val name: String,
    val number: String,
    val photo: Bitmap?,
) {
    val initial: String
        get() = name.trim().firstOrNull()?.uppercase() ?: "#"
}

private val SpeedDialColors = ColorProviders(
    light = lightColorScheme(
        primary = primaryLight,
        primaryContainer = primaryContainerLight,
        onPrimaryContainer = onPrimaryContainerLight,
        secondary = secondaryLight,
        secondaryContainer = secondaryContainerLight,
        tertiary = tertiaryLight,
        tertiaryContainer = tertiaryContainerLight,
        background = backgroundLight,
        onBackground = onBackgroundLight,
        surface = surfaceLight,
        onSurface = onSurfaceLight,
        surfaceVariant = surfaceVariantLight,
        onSurfaceVariant = onSurfaceVariantLight,
        outline = outlineLight,
    ),
    dark = darkColorScheme(
        primary = primaryDark,
        primaryContainer = primaryContainerDark,
        onPrimaryContainer = onPrimaryContainerDark,
        secondary = secondaryDark,
        secondaryContainer = secondaryContainerDark,
        tertiary = tertiaryDark,
        tertiaryContainer = tertiaryContainerDark,
        background = backgroundDark,
        onBackground = onBackgroundDark,
        surface = surfaceDark,
        onSurface = onSurfaceDark,
        surfaceVariant = surfaceVariantDark,
        onSurfaceVariant = onSurfaceVariantDark,
        outline = outlineDark,
    ),
)
