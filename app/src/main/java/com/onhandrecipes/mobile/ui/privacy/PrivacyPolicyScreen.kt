package com.onhandrecipes.mobile.ui.privacy

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.onhandrecipes.mobile.R
import com.onhandrecipes.mobile.ui.components.Kicker

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrivacyPolicyScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("privacy_policy_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("privacy_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.privacy_policy_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
                    .testTag("privacy_policy_scroll"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.surfaceContainer,
                                        MaterialTheme.colorScheme.surface,
                                    ),
                                ),
                            )
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
                            .padding(20.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Policy,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Kicker(stringResource(R.string.privacy_policy_kicker))
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Your recipes stay on your device",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.privacy_policy_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(14.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            PolicyBadge("Room Local DB", MaterialTheme.colorScheme.tertiary)
                            PolicyBadge("No Account Required", MaterialTheme.colorScheme.secondary)
                            PolicyBadge("No Ads or Trackers", MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                item {
                    PolicySectionCard(
                        icon = Icons.Outlined.Storage,
                        accent = MaterialTheme.colorScheme.tertiary,
                        kicker = "On-Device Storage",
                        title = "Local Room Database",
                        bullets = listOf(
                            "Recently viewed recipes and recipe catalog snapshots are cached locally in an on-device SQLite Room database (onhand_recipes.db) so you can browse without an internet connection.",
                            "Your bookmarked My Favorites recipes and offline recipe copies are stored solely inside your device's local Room database.",
                            "Custom cookbooks, theme preferences, and grocery list items are persisted privately on-device and are never uploaded to external developer servers.",
                        ),
                    )
                }

                item {
                    PolicySectionCard(
                        icon = Icons.Outlined.Lock,
                        accent = MaterialTheme.colorScheme.secondary,
                        kicker = "Data Collection",
                        title = "Zero Personal Data & No Tracking",
                        bullets = listOf(
                            "OnHand Recipes does not require registration, login, or personal profile information such as your name, email address, phone number, or precise location.",
                            "The app contains no third-party advertising SDKs, behavioral analytics trackers, or cross-app identifiers.",
                            "Built-in kitchen countdown timers run transiently in memory during your cooking session and do not record or transmit usage telemetry.",
                        ),
                    )
                }

                item {
                    PolicySectionCard(
                        icon = Icons.Outlined.Wifi,
                        accent = MaterialTheme.colorScheme.secondary,
                        kicker = "Network Activity",
                        title = "Live Recipe & Image Requests",
                        bullets = listOf(
                            "When you browse Discover, search by ingredients, or open an uncached recipe online, the app fetches public recipe pages and images over encrypted HTTPS from onhandrecipes.blog.",
                            "Search terms are sent only to retrieve matching recipes and are not linked to a user identity.",
                        ),
                    )
                }

                item {
                    PolicySectionCard(
                        icon = Icons.Outlined.Vibration,
                        accent = MaterialTheme.colorScheme.primary,
                        kicker = "Permissions",
                        title = "Least-Privilege Device Access",
                        bullets = listOf(
                            "Internet & Network State: Used strictly to download public recipes and check connectivity before falling back to your local Room cache.",
                            "Vibrate: Used only to provide an optional gentle haptic cue when a kitchen countdown timer finishes.",
                            "No camera, microphone, location, contacts, or shared media storage permissions are requested.",
                        ),
                    )
                }

                item {
                    PolicySectionCard(
                        icon = Icons.Outlined.DeleteOutline,
                        accent = MaterialTheme.colorScheme.tertiary,
                        kicker = "Your Controls",
                        title = "Backups & Data Deletion",
                        bullets = listOf(
                            "If Android Auto Backup is enabled on your device, your local Room database and saved cookbooks may be backed up privately to your own Google Drive backup.",
                            "You can clear your Recently Viewed Room cache anytime with one tap from Discover or Saved, remove individual favorites or cookbooks, or erase all local data via Android App Info > Clear storage or by uninstalling.",
                        ),
                    )
                }

                item {
                    Text(
                        text = "Effective November 2026 · OnHand Recipes (MobOnhand)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun PolicyBadge(label: String, accent: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun PolicySectionCard(
    icon: ImageVector,
    accent: Color,
    kicker: String,
    title: String,
    bullets: List<String>,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            .padding(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Kicker(kicker, color = accent)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            bullets.forEach { line ->
                Row(verticalAlignment = Alignment.Top) {
                    Box(
                        modifier = Modifier
                            .padding(top = 7.dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(accent),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
