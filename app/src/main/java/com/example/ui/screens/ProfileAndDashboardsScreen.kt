package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AddHomeWork
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.ListingDraft
import com.example.data.LocalDisplayPrefs
import com.example.geo.IkotAbasiGeofence
import com.example.model.BoundaryVersion
import com.example.model.CurrencyDisplay
import com.example.model.ModerationReport
import com.example.model.PropertyListing
import com.example.model.UserProfile
import com.example.model.formatCurrency
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LocalIkotGlassTokens
import com.example.ui.theme.MonochromeBadge
import com.example.ui.theme.ThemeMode

@Composable
fun ProfileAndDashboardsScreen(
    userEmail: String,
    userDisplayName: String,
    isAdmin: Boolean,
    userProfile: UserProfile?,
    displayPrefs: LocalDisplayPrefs,
    savedDraft: ListingDraft,
    ownerListings: List<PropertyListing>,
    allCatalog: List<PropertyListing>,
    adminAllListings: List<PropertyListing>,
    reports: List<ModerationReport>,
    activeBoundary: BoundaryVersion?,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetReducedMotion: (Boolean) -> Unit,
    onSetHighContrast: (Boolean) -> Unit,
    onSetCompactDensity: (Boolean) -> Unit,
    onSetCurrency: (CurrencyDisplay) -> Unit,
    onUpdateRoleAndAgency: (role: String, displayName: String, agencyName: String, requestVerification: Boolean) -> Unit,
    onOpenListingWizard: () -> Unit,
    onUpdateListingAvailability: (listingId: String, status: String) -> Unit,
    onModerateListing: (listingId: String, modStatus: String, verTier: String, featured: Boolean) -> Unit,
    onResolveReport: (reportId: String, status: String, note: String) -> Unit,
    onSeedOfficialCatalog: () -> Unit,
    onSignOut: () -> Unit
) {
    val tokens = LocalIkotGlassTokens.current
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabTitles = if (isAdmin) {
        listOf("Profile & Prefs", "Owner Studio", "Admin Console")
    } else {
        listOf("Profile & Prefs", "Owner Studio", "Governance")
    }

    var editableName by remember(userProfile?.displayName, userDisplayName) {
        mutableStateOf(userProfile?.displayName?.ifBlank { userDisplayName } ?: userDisplayName)
    }
    var editableAgency by remember(userProfile?.agencyName) {
        mutableStateOf(userProfile?.agencyName ?: "")
    }
    var selectedRole by remember(userProfile?.role) {
        mutableStateOf(userProfile?.role ?: "seeker")
    }

    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        TabRow(
            selectedTabIndex = selectedTab,
            modifier = Modifier.widthIn(max = 1040.dp).fillMaxWidth()
        ) {
            tabTitles.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title, maxLines = 1) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    // Profile & Account Mode
                    item {
                        LiquidGlassCard(
                            modifier = Modifier.widthIn(max = 900.dp).fillMaxWidth(),
                            elevated = true
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = editableName.ifBlank { "Knart Member" },
                                            style = MaterialTheme.typography.headlineSmall
                                        )
                                        Text(
                                            text = userEmail.ifBlank { "Signed in with Google" },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    MonochromeBadge(
                                        text = (userProfile?.verificationStatus ?: "unverified").uppercase(),
                                        icon = Icons.Filled.VerifiedUser,
                                        inverted = userProfile?.verificationStatus == "verified"
                                    )
                                }

                                OutlinedTextField(
                                    value = editableName,
                                    onValueChange = { editableName = it },
                                    label = { Text("Display Name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Text("Workspace Role Mode", style = MaterialTheme.typography.labelLarge)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(listOf("seeker", "owner", "agent")) { r ->
                                        FilterChip(
                                            selected = selectedRole == r,
                                            onClick = { selectedRole = r },
                                            label = { Text(r.replaceFirstChar { it.uppercase() }) }
                                        )
                                    }
                                }

                                if (selectedRole == "agent") {
                                    OutlinedTextField(
                                        value = editableAgency,
                                        onValueChange = { editableAgency = it },
                                        label = { Text("Agency Name (optional)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            onUpdateRoleAndAgency(selectedRole, editableName, editableAgency, false)
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Save Profile")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onUpdateRoleAndAgency(selectedRole, editableName, editableAgency, true)
                                        },
                                        border = BorderStroke(1.dp, tokens.hairline)
                                    ) {
                                        Text("Request Verification")
                                    }
                                }
                            }
                        }
                    }

                    // Theme, Accessibility, Currency & Density
                    item {
                        LiquidGlassCard(modifier = Modifier.widthIn(max = 900.dp).fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("Appearance & Accessibility", style = MaterialTheme.typography.titleMedium)

                                Text("Monochrome Theme Mode", style = MaterialTheme.typography.labelLarge)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(ThemeMode.entries) { mode ->
                                        FilterChip(
                                            selected = displayPrefs.themeMode == mode,
                                            onClick = { onSetThemeMode(mode) },
                                            label = { Text(mode.label) }
                                        )
                                    }
                                }

                                Text("Display Currency (NGN Default)", style = MaterialTheme.typography.labelLarge)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(CurrencyDisplay.entries) { curr ->
                                        FilterChip(
                                            selected = displayPrefs.currency == curr,
                                            onClick = { onSetCurrency(curr) },
                                            label = { Text("${curr.code} (${curr.symbol})") }
                                        )
                                    }
                                }

                                ToggleRow(
                                    label = "Reduced Motion (Disable spring/press scaling)",
                                    checked = displayPrefs.reducedMotion,
                                    onCheckedChange = onSetReducedMotion
                                )
                                ToggleRow(
                                    label = "High-Contrast Monochrome Borders",
                                    checked = displayPrefs.highContrast,
                                    onCheckedChange = onSetHighContrast
                                )
                                ToggleRow(
                                    label = "Compact Card Density",
                                    checked = displayPrefs.compactDensity,
                                    onCheckedChange = onSetCompactDensity
                                )

                                OutlinedButton(
                                    onClick = onSignOut,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("sign_out_button"),
                                    border = BorderStroke(1.dp, tokens.hairline)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Sign Out")
                                }
                            }
                        }
                    }

                    // About KNART HOMES
                    item {
                        LiquidGlassCard(modifier = Modifier.widthIn(max = 900.dp).fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("About KNART HOMES", style = MaterialTheme.typography.titleMedium)
                                    MonochromeBadge(text = "v${BuildConfig.VERSION_NAME}")
                                }
                                Text(
                                    text = "KNART HOMES is the verified monochrome property marketplace for Ikot Abasi LGA, Akwa Ibom State, Nigeria — featuring transparent move-in pricing, geofenced listings, and direct owner enquiries.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Version ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) • ${BuildConfig.APPLICATION_ID}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                1 -> {
                    // Owner / Agent Studio
                    item {
                        LiquidGlassCard(
                            modifier = Modifier.widthIn(max = 900.dp).fillMaxWidth(),
                            elevated = true
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Owner & Agent Listing Studio", style = MaterialTheme.typography.titleLarge)
                                        Text(
                                            text = "Publish geofenced listings in Ikot Abasi LGA, manage drafts, and track enquiry conversion.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Button(
                                    onClick = onOpenListingWizard,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("open_listing_wizard_button")
                                ) {
                                    Icon(Icons.Filled.AddHomeWork, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        if (savedDraft.hasSavedDraft) "Resume Unfinished Draft (Step ${savedDraft.currentStep + 1})"
                                        else "Create New Ikot Abasi Listing"
                                    )
                                }
                            }
                        }
                    }

                    // Analytics Card + Community Demand Bar Chart
                    item {
                        val metricsSource = if (ownerListings.isNotEmpty()) ownerListings else allCatalog
                        val totalViews = metricsSource.sumOf { it.viewCount }
                        val totalEnquiries = metricsSource.sumOf { it.enquiryCount }
                        val conversionPct = if (totalViews > 0) (totalEnquiries * 100.0 / totalViews) else 0.0

                        LiquidGlassCard(modifier = Modifier.widthIn(max = 900.dp).fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("Ikot Abasi Insights & Demand", style = MaterialTheme.typography.titleMedium)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    MetricTile("Total Views", totalViews.toString(), Modifier.weight(1f))
                                    MetricTile("Enquiries", totalEnquiries.toString(), Modifier.weight(1f))
                                    MetricTile("Conversion", "${"%.1f".format(conversionPct)}%", Modifier.weight(1f))
                                }

                                val communityTotals = remember(metricsSource) {
                                    metricsSource.groupBy { it.community }
                                        .mapValues { (_, list) -> list.sumOf { it.viewCount }.coerceAtLeast(10L) }
                                        .entries
                                        .sortedByDescending { it.value }
                                        .take(5)
                                }
                                if (communityTotals.isNotEmpty()) {
                                    Text(
                                        text = "Views by Ikot Abasi Community (Aggregated)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    val maxVal = communityTotals.maxOf { it.value }.toFloat().coerceAtLeast(1f)
                                    val barColor = MaterialTheme.colorScheme.primary
                                    val trackColor = tokens.hairline
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        communityTotals.forEach { (comm, count) ->
                                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(comm, style = MaterialTheme.typography.bodySmall)
                                                    Text("$count views", style = MaterialTheme.typography.labelSmall)
                                                }
                                                Canvas(modifier = Modifier.fillMaxWidth().height(8.dp)) {
                                                    drawRoundRect(
                                                        color = trackColor,
                                                        size = Size(size.width, size.height),
                                                        cornerRadius = CornerRadius(4f, 4f)
                                                    )
                                                    drawRoundRect(
                                                        color = barColor,
                                                        topLeft = Offset.Zero,
                                                        size = Size(size.width * (count / maxVal), size.height),
                                                        cornerRadius = CornerRadius(4f, 4f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // My Submitted Listings
                    item {
                        Column(
                            modifier = Modifier.widthIn(max = 900.dp).fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("My Properties (${ownerListings.size})", style = MaterialTheme.typography.titleMedium)
                            if (ownerListings.isEmpty()) {
                                LiquidGlassCard {
                                    Text(
                                        text = "You haven't published any listings yet. Tap 'Create New Ikot Abasi Listing' above to submit your first property.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                ownerListings.forEach { item ->
                                    LiquidGlassCard {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                MonochromeBadge(text = item.moderationStatus.uppercase(), inverted = true)
                                                MonochromeBadge(text = item.availabilityStatus.uppercase())
                                            }
                                            Text(item.title, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                text = "${formatCurrency(item.priceNgn, displayPrefs.currency)} • ${item.community}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                items(listOf("available", "reserved", "let", "sold", "paused")) { status ->
                                                    FilterChip(
                                                        selected = item.availabilityStatus == status,
                                                        onClick = { onUpdateListingAvailability(item.id, status) },
                                                        label = { Text(status.replaceFirstChar { it.uppercase() }) }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // Admin Console / Boundary Provenance
                    item {
                        LiquidGlassCard(
                            modifier = Modifier.widthIn(max = 900.dp).fillMaxWidth(),
                            elevated = true
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Filled.AdminPanelSettings, contentDescription = null)
                                    Text(
                                        text = if (isAdmin) "Admin Moderation & Boundary Console" else "Ikot Abasi Boundary & Governance",
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                }
                                Text(
                                    text = "Active Boundary: ${activeBoundary?.versionTag ?: IkotAbasiGeofence.ACTIVE_BOUNDARY_VERSION} (${IkotAbasiGeofence.lgaPolygon.size} vertices)",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = "Source: ${activeBoundary?.source ?: IkotAbasiGeofence.BOUNDARY_SOURCE}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                if (isAdmin) {
                                    Button(
                                        onClick = onSeedOfficialCatalog,
                                        modifier = Modifier.fillMaxWidth().testTag("admin_seed_catalog_button")
                                    ) {
                                        Text("Seed / Refresh 8 Official Ikot Abasi Properties")
                                    }
                                }
                            }
                        }
                    }

                    if (isAdmin) {
                        item {
                            Column(
                                modifier = Modifier.widthIn(max = 900.dp).fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Moderation Queue (${adminAllListings.size})", style = MaterialTheme.typography.titleMedium)
                                adminAllListings.forEach { item ->
                                    LiquidGlassCard {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                MonochromeBadge(text = item.moderationStatus.uppercase(), inverted = true)
                                                MonochromeBadge(text = item.verificationTier.uppercase())
                                            }
                                            Text(item.title, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                text = "${item.community} • Owner: ${item.ownerName}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                item {
                                                    Button(onClick = {
                                                        onModerateListing(item.id, "approved", "property_inspected", item.featured)
                                                    }) { Text("Approve & Inspect") }
                                                }
                                                item {
                                                    OutlinedButton(onClick = {
                                                        onModerateListing(item.id, item.moderationStatus, item.verificationTier, !item.featured)
                                                    }) { Text(if (item.featured) "Unfeature" else "Feature") }
                                                }
                                                item {
                                                    OutlinedButton(onClick = {
                                                        onModerateListing(item.id, "rejected", "none", false)
                                                    }) { Text("Reject") }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Column(
                            modifier = Modifier.widthIn(max = 900.dp).fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Submitted Reports (${reports.size})", style = MaterialTheme.typography.titleMedium)
                            if (reports.isEmpty()) {
                                LiquidGlassCard {
                                    Text(
                                        text = "No active moderation reports.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                reports.forEach { rep ->
                                    LiquidGlassCard {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                MonochromeBadge(text = rep.reason.uppercase(), inverted = true)
                                                MonochromeBadge(text = rep.status.uppercase())
                                            }
                                            Text(rep.listingTitle, style = MaterialTheme.typography.titleSmall)
                                            Text(rep.details, style = MaterialTheme.typography.bodySmall)
                                            if (isAdmin && rep.status == "open") {
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Button(onClick = {
                                                        onResolveReport(rep.id, "resolved", "Reviewed and actioned by KNART HOMES moderation.")
                                                    }) { Text("Resolve") }
                                                    OutlinedButton(onClick = {
                                                        onResolveReport(rep.id, "dismissed", "No policy violation confirmed.")
                                                    }) { Text("Dismiss") }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun MetricTile(label: String, value: String, modifier: Modifier = Modifier) {
    LiquidGlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(12.dp)
    ) {
        Text(value, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
