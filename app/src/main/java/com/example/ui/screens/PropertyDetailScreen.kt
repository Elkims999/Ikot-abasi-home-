package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.geo.GeoPoint
import com.example.model.AvailabilityStatus
import com.example.model.CurrencyDisplay
import com.example.model.ListingPurpose
import com.example.model.PropertyListing
import com.example.model.VerificationTier
import com.example.model.conditionDisplayLabel
import com.example.model.formatCurrency
import com.example.model.frequencyLabel
import com.example.model.furnishingLabel
import com.example.ui.components.IkotAbasiMapCanvas
import com.example.ui.components.PropertyMediaImage
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LocalIkotGlassTokens
import com.example.ui.theme.MonochromeBadge
import com.example.ui.theme.MonochromeDivider

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PropertyDetailScreen(
    listing: PropertyListing,
    currency: CurrencyDisplay,
    isFavourite: Boolean,
    isCompared: Boolean,
    onBack: () -> Unit,
    onRecordView: () -> Unit,
    onToggleFavourite: () -> Unit,
    onToggleCompare: () -> Unit,
    onSendEnquiry: (type: String, message: String, date: String, window: String) -> Unit,
    onSubmitReport: (reason: String, details: String) -> Unit
) {
    BackHandler(onBack = onBack)

    LaunchedEffect(listing.id) {
        onRecordView()
    }

    val context = LocalContext.current
    val tokens = LocalIkotGlassTokens.current
    val galleryKeys = remember(listing.imageKey) {
        listOf(listing.imageKey, "apartment", "duplex").distinct()
    }
    val pagerState = rememberPagerState(pageCount = { galleryKeys.size })

    var showEnquiryDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }

    val verification = VerificationTier.fromRaw(listing.verificationTier)
    val availability = AvailabilityStatus.fromRaw(listing.availabilityStatus)
    val purposeLabel = ListingPurpose.fromRaw(listing.purpose).label

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("detail_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = "Property Details",
                    style = MaterialTheme.typography.titleMedium
                )
                Row {
                    IconButton(
                        onClick = {
                            val shareText = "${listing.title} — ${formatCurrency(listing.priceNgn, currency)}${frequencyLabel(listing.rentFrequency)} in ${listing.community}, Ikot Abasi (KNART HOMES)"
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                putExtra(Intent.EXTRA_TEXT, shareText)
                                type = "text/plain"
                            }
                            try {
                                context.startActivity(Intent.createChooser(sendIntent, "Share Ikot Abasi Listing"))
                            } catch (_: ActivityNotFoundException) {
                                // No share target installed on device
                            }
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = "Share listing")
                    }
                    IconButton(
                        onClick = onToggleFavourite,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("detail_fav_button")
                    ) {
                        Icon(
                            imageVector = if (isFavourite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Save property"
                        )
                    }
                }
            }
        },
        bottomBar = {
            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                shape = RoundedCornerShape(18.dp),
                elevated = true,
                contentPadding = PaddingValues(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = formatCurrency(listing.priceNgn, currency) + frequencyLabel(listing.rentFrequency),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Move-in est: ${formatCurrency(listing.totalMoveInCostNgn(), currency)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { showEnquiryDialog = true },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("detail_enquire_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Enquire / View")
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Swipeable Gallery
            item {
                Column(
                    modifier = Modifier.widthIn(max = 900.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp)
                            .clip(RoundedCornerShape(22.dp))
                    ) {
                        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                            PropertyMediaImage(
                                imageKey = galleryKeys[page],
                                contentDescription = "${listing.title} photo ${page + 1}",
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        MonochromeBadge(
                            text = "${pagerState.currentPage + 1} / ${galleryKeys.size}",
                            inverted = true,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(12.dp)
                        )
                    }
                }
            }

            // Title, Badges, Location
            item {
                LiquidGlassCard(modifier = Modifier.widthIn(max = 900.dp).fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MonochromeBadge(text = purposeLabel.uppercase(), inverted = true)
                            MonochromeBadge(text = listing.propertyType.uppercase())
                            MonochromeBadge(text = availability.label)
                            MonochromeBadge(
                                text = verification.label,
                                icon = if (verification != VerificationTier.NONE) Icons.Filled.Verified else null
                            )
                        }

                        Text(text = listing.title, style = MaterialTheme.typography.headlineMedium)

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (listing.approximateOnly) {
                                    "Approximate area: ${listing.community}, Ikot Abasi (exact address shared after owner confirmation)"
                                } else {
                                    "${listing.addressText} • ${listing.community}"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Text(
                            text = "Listed by ${listing.ownerName} (${listing.ownerRole.replaceFirstChar { it.uppercase() }}) • ${listing.viewCount} views",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Transparent Move-In Fee Breakdown
            item {
                LiquidGlassCard(
                    modifier = Modifier.widthIn(max = 900.dp).fillMaxWidth(),
                    elevated = true
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Transparent Pricing & Fee Breakdown", style = MaterialTheme.typography.titleMedium)
                        FeeRow("Base Price (${listing.rentFrequency})", formatCurrency(listing.priceNgn, currency))
                        FeeRow("Agency Fee", formatCurrency(listing.agencyFeeNgn, currency))
                        FeeRow("Refundable Caution Deposit", formatCurrency(listing.cautionFeeNgn, currency))
                        FeeRow("Service Charge", formatCurrency(listing.serviceChargeNgn, currency))
                        MonochromeDivider(modifier = Modifier.fillMaxWidth())
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Estimated Move-In Total", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text(
                                text = formatCurrency(listing.totalMoveInCostNgn(), currency),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }

            // Specifications & Amenities
            item {
                LiquidGlassCard(modifier = Modifier.widthIn(max = 900.dp).fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Specifications & Features", style = MaterialTheme.typography.titleMedium)
                        FeeRow("Bedrooms / Bathrooms", "${listing.bedrooms} Beds / ${listing.bathrooms} Baths")
                        FeeRow("Furnishing", furnishingLabel(listing.furnishing))
                        FeeRow("Condition", conditionDisplayLabel(listing.conditionLabel))
                        FeeRow("Price Terms", if (listing.priceNegotiable) "Negotiable" else "Fixed")
                        FeeRow("Geofence Boundary", listing.boundaryVersion)

                        if (listing.amenities.isNotEmpty()) {
                            Text("Amenities", style = MaterialTheme.typography.labelLarge)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listing.amenities.forEach { amenity ->
                                    MonochromeBadge(text = amenity)
                                }
                            }
                        }

                        Text("Description", style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = listing.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Location Map & Actions (Compare, Report)
            item {
                Column(
                    modifier = Modifier.widthIn(max = 900.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IkotAbasiMapCanvas(
                        listings = listOf(listing),
                        selectedPin = GeoPoint(listing.latitude, listing.longitude),
                        selectedListingId = listing.id,
                        height = 200.dp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onToggleCompare,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("detail_compare_button"),
                            border = BorderStroke(1.dp, tokens.hairline)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isCompared) "In Comparison" else "Compare")
                        }

                        OutlinedButton(
                            onClick = { showReportDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("detail_report_button"),
                            border = BorderStroke(1.dp, tokens.hairline)
                        ) {
                            Icon(Icons.Filled.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Report Listing")
                        }
                    }
                }
            }
        }
    }

    if (showEnquiryDialog) {
        EnquiryAndViewingDialog(
            listingTitle = listing.title,
            onDismiss = { showEnquiryDialog = false },
            onSubmit = { type, msg, date, window ->
                onSendEnquiry(type, msg, date, window)
                showEnquiryDialog = false
            }
        )
    }

    if (showReportDialog) {
        ReportListingDialog(
            listingTitle = listing.title,
            onDismiss = { showReportDialog = false },
            onSubmit = { reason, details ->
                onSubmitReport(reason, details)
                showReportDialog = false
            }
        )
    }
}

@Composable
private fun FeeRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun EnquiryAndViewingDialog(
    listingTitle: String,
    onDismiss: () -> Unit,
    onSubmit: (type: String, message: String, date: String, window: String) -> Unit
) {
    var enquiryType by remember { mutableStateOf("viewing") }
    var message by remember { mutableStateOf("Hello, I would like to confirm availability and inspect this property in Ikot Abasi.") }
    var preferredDate by remember { mutableStateOf("Saturday, 14 Dec") }
    var preferredWindow by remember { mutableStateOf("Morning (9am - 12pm)") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Enquire & Request Viewing") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(listingTitle, style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("viewing" to "Viewing", "availability" to "Availability", "negotiation" to "Offer").forEach { (v, lbl) ->
                        FilterChip(
                            selected = enquiryType == v,
                            onClick = { enquiryType = v },
                            label = { Text(lbl) }
                        )
                    }
                }
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Message to owner/agent") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                if (enquiryType == "viewing") {
                    OutlinedTextField(
                        value = preferredDate,
                        onValueChange = { preferredDate = it },
                        label = { Text("Preferred Date") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = preferredWindow,
                        onValueChange = { preferredWindow = it },
                        label = { Text("Preferred Time Window") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.Warning, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Safety: Do not pay deposits before inspecting the property and documents.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(enquiryType, message, preferredDate, preferredWindow) },
                enabled = message.trim().length >= 3
            ) {
                Text("Send Enquiry")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun ReportListingDialog(
    listingTitle: String,
    onDismiss: () -> Unit,
    onSubmit: (reason: String, details: String) -> Unit
) {
    var reason by remember { mutableStateOf("wrong_price") }
    var details by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Report Listing") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(listingTitle, style = MaterialTheme.typography.labelLarge)
                listOf(
                    "scam" to "Suspected Scam / Fraud",
                    "wrong_price" to "Wrong Price / Hidden Fees",
                    "unavailable" to "Already Let / Sold",
                    "outside_ikot_abasi" to "Outside Ikot Abasi LGA",
                    "impersonation" to "Unauthorised Agent / Owner"
                ).forEach { (code, label) ->
                    FilterChip(
                        selected = reason == code,
                        onClick = { reason = code },
                        label = { Text(label) }
                    )
                }
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    label = { Text("Evidence or explanation (min 5 chars)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(reason, details) },
                enabled = details.trim().length >= 5
            ) {
                Text("Submit Report")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
