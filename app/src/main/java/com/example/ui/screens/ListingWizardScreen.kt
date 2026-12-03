package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ListingDraft
import com.example.geo.GeoPoint
import com.example.geo.GeofenceCheckResult
import com.example.geo.IkotAbasiGeofence
import com.example.model.CurrencyDisplay
import com.example.model.formatCurrency
import com.example.ui.components.IkotAbasiMapCanvas
import com.example.ui.components.PropertyMediaImage
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LocalIkotGlassTokens
import com.example.ui.theme.MonochromeBadge

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ListingWizardScreen(
    initialDraft: ListingDraft,
    currency: CurrencyDisplay,
    onBack: () -> Unit,
    onSaveDraft: (ListingDraft) -> Unit,
    onValidateGeofence: (Double, Double) -> GeofenceCheckResult,
    onSubmitListing: (ListingDraft, () -> Unit) -> Unit
) {
    val tokens = LocalIkotGlassTokens.current
    var draft by remember(initialDraft.hasSavedDraft) { mutableStateOf(initialDraft) }
    var latInput by remember(draft.latitude) { mutableStateOf("%.5f".format(draft.latitude)) }
    var lngInput by remember(draft.longitude) { mutableStateOf("%.5f".format(draft.longitude)) }
    var priceInput by remember { mutableStateOf(if (draft.priceNgn > 0L) draft.priceNgn.toString() else "850000") }
    var agencyInput by remember { mutableStateOf(draft.agencyFeeNgn.toString()) }
    var cautionInput by remember { mutableStateOf(draft.cautionFeeNgn.toString()) }
    var serviceInput by remember { mutableStateOf(draft.serviceChargeNgn.toString()) }
    var authorizedConfirmed by remember { mutableStateOf(false) }

    val stepTitles = listOf("Category", "Ikot Abasi Pin", "Pricing & Fees", "Specs & Media", "Review & Submit")

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            draft = draft.copy(imageKey = uri.toString())
        }
    }

    // Auto-save draft whenever draft state updates
    LaunchedEffect(draft) {
        if (draft.title.isNotBlank() || draft.addressText.isNotBlank() || draft.currentStep > 0) {
            onSaveDraft(draft)
        }
    }

    BackHandler {
        if (draft.currentStep > 0) {
            draft = draft.copy(currentStep = draft.currentStep - 1)
        } else {
            onBack()
        }
    }

    val geoCheck = remember(draft.latitude, draft.longitude) {
        onValidateGeofence(draft.latitude, draft.longitude)
    }

    val completenessChecks = listOf(
        draft.title.trim().length >= 5,
        draft.description.trim().length >= 10,
        draft.addressText.trim().length >= 3,
        geoCheck.isInside,
        (priceInput.toLongOrNull() ?: 0L) > 0L
    )
    val completenessRatio = completenessChecks.count { it }.toFloat() / completenessChecks.size.toFloat()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (draft.currentStep > 0) draft = draft.copy(currentStep = draft.currentStep - 1)
                            else onBack()
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("List Property in Ikot Abasi", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Step ${draft.currentStep + 1} of 5 • ${stepTitles[draft.currentStep]}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    MonochromeBadge(text = "${(completenessRatio * 100).toInt()}%")
                }
                LinearProgressIndicator(
                    progress = { (draft.currentStep + 1) / 5f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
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
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    OutlinedButton(
                        onClick = {
                            if (draft.currentStep > 0) draft = draft.copy(currentStep = draft.currentStep - 1)
                            else onBack()
                        },
                        modifier = Modifier.height(48.dp),
                        border = BorderStroke(1.dp, tokens.hairline)
                    ) {
                        Text(if (draft.currentStep == 0) "Exit (Saved)" else "Back")
                    }

                    if (draft.currentStep < 4) {
                        Button(
                            onClick = {
                                val nextStep = draft.currentStep + 1
                                draft = draft.copy(
                                    currentStep = nextStep,
                                    priceNgn = priceInput.toLongOrNull() ?: draft.priceNgn,
                                    agencyFeeNgn = agencyInput.toLongOrNull() ?: 0L,
                                    cautionFeeNgn = cautionInput.toLongOrNull() ?: 0L,
                                    serviceChargeNgn = serviceInput.toLongOrNull() ?: 0L
                                )
                            },
                            enabled = !(draft.currentStep == 1 && !geoCheck.isInside),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("wizard_next_button")
                        ) {
                            Text("Continue")
                        }
                    } else {
                        Button(
                            onClick = {
                                val finalDraft = draft.copy(
                                    priceNgn = priceInput.toLongOrNull() ?: 0L,
                                    agencyFeeNgn = agencyInput.toLongOrNull() ?: 0L,
                                    cautionFeeNgn = cautionInput.toLongOrNull() ?: 0L,
                                    serviceChargeNgn = serviceInput.toLongOrNull() ?: 0L
                                )
                                onSubmitListing(finalDraft, onBack)
                            },
                            enabled = authorizedConfirmed && completenessChecks.all { it },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("wizard_submit_button")
                        ) {
                            Text("Submit Listing")
                        }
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
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(
                    modifier = Modifier.widthIn(max = 820.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (draft.currentStep) {
                        0 -> {
                            LiquidGlassCard {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text("Property Type & Purpose", style = MaterialTheme.typography.titleLarge)
                                    Text("Listing Purpose", style = MaterialTheme.typography.labelLarge)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(listOf("rent", "sale", "shortlet", "lease")) { p ->
                                            FilterChip(
                                                selected = draft.purpose == p,
                                                onClick = {
                                                    val defaultFreq = when (p) {
                                                        "sale" -> "one_time"
                                                        "shortlet" -> "nightly"
                                                        else -> "yearly"
                                                    }
                                                    draft = draft.copy(purpose = p, rentFrequency = defaultFreq)
                                                },
                                                label = { Text(p.replaceFirstChar { it.uppercase() }) }
                                            )
                                        }
                                    }

                                    Text("Property Category", style = MaterialTheme.typography.labelLarge)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(listOf("Duplex", "Apartment", "House", "Land", "Commercial")) { t ->
                                            FilterChip(
                                                selected = draft.propertyType == t,
                                                onClick = { draft = draft.copy(propertyType = t) },
                                                label = { Text(t) }
                                            )
                                        }
                                    }

                                    OutlinedTextField(
                                        value = draft.title,
                                        onValueChange = { draft = draft.copy(title = it) },
                                        label = { Text("Listing Headline (5–120 chars)") },
                                        placeholder = { Text("e.g. Newly Built 3-Bed Bungalow in Ibekwe") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("wizard_title_input")
                                    )

                                    OutlinedTextField(
                                        value = draft.description,
                                        onValueChange = { draft = draft.copy(description = it) },
                                        label = { Text("Detailed Description (10+ chars)") },
                                        placeholder = { Text("Describe compound, power, water, access road, and title...") },
                                        minLines = 3,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("wizard_description_input")
                                    )
                                }
                            }
                        }

                        1 -> {
                            LiquidGlassCard {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text("Ikot Abasi LGA Geofence Pin", style = MaterialTheme.typography.titleLarge)
                                    Text(
                                        text = "Select an Ikot Abasi community or tap the map to place your pin. Coordinates outside Ikot Abasi LGA are automatically rejected.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(IkotAbasiGeofence.communities) { comm ->
                                            FilterChip(
                                                selected = draft.community == comm.name,
                                                onClick = {
                                                    draft = draft.copy(
                                                        community = comm.name,
                                                        latitude = comm.center.latitude,
                                                        longitude = comm.center.longitude
                                                    )
                                                    latInput = "%.5f".format(comm.center.latitude)
                                                    lngInput = "%.5f".format(comm.center.longitude)
                                                },
                                                label = { Text(comm.name) }
                                            )
                                        }
                                    }

                                    IkotAbasiMapCanvas(
                                        selectedPin = GeoPoint(draft.latitude, draft.longitude),
                                        interactivePinPicker = true,
                                        height = 240.dp,
                                        onPinPicked = { pt ->
                                            val result = onValidateGeofence(pt.latitude, pt.longitude)
                                            draft = draft.copy(
                                                latitude = pt.latitude,
                                                longitude = pt.longitude,
                                                community = if (result.isInside) result.nearestCommunity.name else draft.community
                                            )
                                            latInput = "%.5f".format(pt.latitude)
                                            lngInput = "%.5f".format(pt.longitude)
                                        }
                                    )

                                    // Accessible keyboard coordinate entry + outside boundary test button
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = latInput,
                                            onValueChange = { str ->
                                                latInput = str
                                                str.toDoubleOrNull()?.let { draft = draft.copy(latitude = it) }
                                            },
                                            label = { Text("Latitude") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = lngInput,
                                            onValueChange = { str ->
                                                lngInput = str
                                                str.toDoubleOrNull()?.let { draft = draft.copy(longitude = it) }
                                            },
                                            label = { Text("Longitude") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    LiquidGlassCard(
                                        elevated = true,
                                        contentPadding = PaddingValues(12.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (geoCheck.isInside) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                                                contentDescription = null
                                            )
                                            Text(
                                                text = geoCheck.message,
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
                                            )
                                        }
                                    }

                                    OutlinedTextField(
                                        value = draft.addressText,
                                        onValueChange = { draft = draft.copy(addressText = it) },
                                        label = { Text("Street / Landmark inside Ikot Abasi") },
                                        placeholder = { Text("e.g. Plot 14, Hospital Road, Ibekwe") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("wizard_address_input")
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Show approximate area only publicly",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        Switch(
                                            checked = draft.approximateOnly,
                                            onCheckedChange = { draft = draft.copy(approximateOnly = it) }
                                        )
                                    }
                                }
                            }
                        }

                        2 -> {
                            LiquidGlassCard {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text("Transparent Pricing & Fees (NGN)", style = MaterialTheme.typography.titleLarge)

                                    OutlinedTextField(
                                        value = priceInput,
                                        onValueChange = { priceInput = it.filter(Char::isDigit) },
                                        label = { Text("Base Price (₦)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("wizard_price_input")
                                    )

                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(listOf("yearly", "monthly", "nightly", "one_time")) { freq ->
                                            FilterChip(
                                                selected = draft.rentFrequency == freq,
                                                onClick = { draft = draft.copy(rentFrequency = freq) },
                                                label = { Text(freq.replace("_", " ")) }
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Price is negotiable", style = MaterialTheme.typography.bodyMedium)
                                        Switch(
                                            checked = draft.priceNegotiable,
                                            onCheckedChange = { draft = draft.copy(priceNegotiable = it) }
                                        )
                                    }

                                    OutlinedTextField(
                                        value = agencyInput,
                                        onValueChange = { agencyInput = it.filter(Char::isDigit) },
                                        label = { Text("Agency Fee (₦)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = cautionInput,
                                        onValueChange = { cautionInput = it.filter(Char::isDigit) },
                                        label = { Text("Refundable Caution Deposit (₦)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = serviceInput,
                                        onValueChange = { serviceInput = it.filter(Char::isDigit) },
                                        label = { Text("Service Charge (₦)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    val totalMoveIn = (priceInput.toLongOrNull() ?: 0L) +
                                        (agencyInput.toLongOrNull() ?: 0L) +
                                        (cautionInput.toLongOrNull() ?: 0L) +
                                        (serviceInput.toLongOrNull() ?: 0L)

                                    MonochromeBadge(
                                        text = "Estimated Move-In Total: ${formatCurrency(totalMoveIn, currency)}",
                                        inverted = true
                                    )
                                }
                            }
                        }

                        3 -> {
                            LiquidGlassCard {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text("Specifications, Amenities & Media", style = MaterialTheme.typography.titleLarge)

                                    if (draft.propertyType != "Land" && draft.propertyType != "Commercial") {
                                        Text("Bedrooms", style = MaterialTheme.typography.labelLarge)
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            items((1..6).toList()) { count ->
                                                FilterChip(
                                                    selected = draft.bedrooms == count,
                                                    onClick = { draft = draft.copy(bedrooms = count) },
                                                    label = { Text("$count") }
                                                )
                                            }
                                        }

                                        Text("Bathrooms", style = MaterialTheme.typography.labelLarge)
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            items((1..6).toList()) { count ->
                                                FilterChip(
                                                    selected = draft.bathrooms == count,
                                                    onClick = { draft = draft.copy(bathrooms = count) },
                                                    label = { Text("$count") }
                                                )
                                            }
                                        }
                                    }

                                    Text("Furnishing", style = MaterialTheme.typography.labelLarge)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(listOf("unfurnished", "partially_furnished", "furnished")) { f ->
                                            FilterChip(
                                                selected = draft.furnishing == f,
                                                onClick = { draft = draft.copy(furnishing = f) },
                                                label = { Text(f.replace("_", " ")) }
                                            )
                                        }
                                    }

                                    OutlinedTextField(
                                        value = draft.amenitiesCsv,
                                        onValueChange = { draft = draft.copy(amenitiesCsv = it) },
                                        label = { Text("Amenities (comma-separated)") },
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    Text("Property Cover Photo", style = MaterialTheme.typography.labelLarge)
                                    PropertyMediaImage(
                                        imageKey = draft.imageKey,
                                        contentDescription = "Selected property cover preview",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(170.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                    )

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                photoPickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                            modifier = Modifier.weight(1f),
                                            border = BorderStroke(1.dp, tokens.hairline)
                                        ) {
                                            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Pick Device Photo")
                                        }
                                    }

                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(listOf("duplex", "apartment", "hero", "land")) { preset ->
                                            FilterChip(
                                                selected = draft.imageKey == preset,
                                                onClick = { draft = draft.copy(imageKey = preset) },
                                                label = { Text("Preset: $preset") }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        4 -> {
                            val totalMoveIn = (priceInput.toLongOrNull() ?: 0L) +
                                (agencyInput.toLongOrNull() ?: 0L) +
                                (cautionInput.toLongOrNull() ?: 0L) +
                                (serviceInput.toLongOrNull() ?: 0L)

                            LiquidGlassCard(elevated = true) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Visitor Preview & Authorization", style = MaterialTheme.typography.titleLarge)
                                    PropertyMediaImage(
                                        imageKey = draft.imageKey,
                                        contentDescription = draft.title,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(160.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        MonochromeBadge(text = draft.purpose.uppercase(), inverted = true)
                                        MonochromeBadge(text = draft.propertyType)
                                        MonochromeBadge(text = draft.community)
                                    }
                                    Text(
                                        text = draft.title.ifBlank { "Untitled Property (add at least 5 characters)" },
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Base: ${formatCurrency(priceInput.toLongOrNull() ?: 0L, currency)} • Move-in: ${formatCurrency(totalMoveIn, currency)}",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Text(
                                        text = if (geoCheck.isInside) geoCheck.message else "Invalid location outside Ikot Abasi LGA.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = authorizedConfirmed,
                                            onCheckedChange = { authorizedConfirmed = it },
                                            modifier = Modifier.testTag("wizard_authority_checkbox")
                                        )
                                        Text(
                                            text = "I confirm I am authorized to advertise this property in Ikot Abasi LGA and that fees shown are accurate.",
                                            style = MaterialTheme.typography.bodySmall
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
}
