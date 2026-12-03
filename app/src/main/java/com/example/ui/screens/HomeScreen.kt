package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.filled.AddHomeWork
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.geo.IkotAbasiGeofence
import com.example.model.CurrencyDisplay
import com.example.model.FavouriteEntry
import com.example.model.PropertyListing
import com.example.ui.components.IkotAbasiMapCanvas
import com.example.ui.components.PaginationBar
import com.example.ui.components.PropertyCard
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LocalIkotGlassTokens
import com.example.ui.theme.MonochromeBadge
import com.example.viewmodel.PaginatedListingsResult

@Composable
fun HomeScreen(
    allListings: List<PropertyListing>,
    paginatedResult: PaginatedListingsResult,
    favourites: Map<String, FavouriteEntry>,
    compareIds: List<String>,
    currency: CurrencyDisplay,
    compactDensity: Boolean,
    onSearchSubmit: (query: String, purpose: String?, type: String?) -> Unit,
    onOpenListing: (PropertyListing) -> Unit,
    onToggleFavourite: (PropertyListing) -> Unit,
    onToggleCompare: (String) -> Unit,
    onPrevPage: () -> Unit,
    onNextPage: () -> Unit,
    onOpenListProperty: () -> Unit,
    onOpenMapExplorer: () -> Unit
) {
    val tokens = LocalIkotGlassTokens.current
    var heroQuery by remember { mutableStateOf("") }
    var heroPurpose by remember { mutableStateOf<String?>(null) }
    var heroType by remember { mutableStateOf<String?>(null) }
    var expandedFaqIndex by remember { mutableStateOf<Int?>(0) }

    val featuredListings = remember(allListings) {
        allListings.filter { it.featured }.ifEmpty { allListings.take(4) }
    }

    val faqs = remember {
        listOf(
            "Why are only Ikot Abasi properties listed?" to
                "Every pin is validated server-side and locally against the 17-vertex Ikot Abasi LGA polygon (${IkotAbasiGeofence.ACTIVE_BOUNDARY_VERSION}). Out-of-boundary coordinates are automatically blocked.",
            "What do the verification badges mean?" to
                "ID Verified confirms the publisher's identity review. Inspected & Verified means a physical site check occurred. Badges never replace your own legal title search.",
            "Are agency and caution fees shown upfront?" to
                "Yes. Every listing breaks down base rent/price, agency fee, refundable caution deposit, and service charge into a transparent move-in estimate."
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 700.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Hero Banner + Search Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_ikot_abasi),
                        contentDescription = "Ikot Abasi waterfront residence",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.38f),
                                        Color.Black.copy(alpha = 0.72f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .widthIn(max = 1040.dp)
                            .padding(horizontal = 16.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MonochromeBadge(
                            text = "IKOT ABASI LGA • AKWA IBOM",
                            icon = Icons.Filled.LocationOn,
                            inverted = true
                        )
                        Text(
                            text = "Find verified homes & land in Ikot Abasi.",
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color.White
                        )
                        Text(
                            text = "Transparent fees, strict LGA geofencing, and direct owner enquiries.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.86f)
                        )
                    }
                }
            }

            // Hero Search Panel
            item {
                LiquidGlassCard(
                    modifier = Modifier
                        .widthIn(max = 1040.dp)
                        .padding(horizontal = 16.dp),
                    elevated = true
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(null to "All", "rent" to "Rent", "sale" to "Buy", "shortlet" to "Shortlet").forEach { (value, label) ->
                                FilterChip(
                                    selected = heroPurpose == value,
                                    onClick = { heroPurpose = value },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                            }
                        }

                        OutlinedTextField(
                            value = heroQuery,
                            onValueChange = { heroQuery = it },
                            placeholder = { Text("Try \"2 bed flat waterfront\" or \"Ibekwe\"") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_search_input")
                        )

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf("Duplex", "Apartment", "House", "Land", "Commercial")) { type ->
                                FilterChip(
                                    selected = heroType == type,
                                    onClick = { heroType = if (heroType == type) null else type },
                                    label = { Text(type) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onSearchSubmit(heroQuery, heroPurpose, heroType) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("home_search_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Search Ikot Abasi")
                            }
                            OutlinedButton(
                                onClick = onOpenListProperty,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("home_list_property_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, tokens.hairline)
                            ) {
                                Icon(Icons.Filled.AddHomeWork, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("List")
                            }
                        }
                    }
                }
            }

            // Featured Showcase
            item {
                Column(
                    modifier = Modifier
                        .widthIn(max = 1040.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Featured in Ikot Abasi",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        MonochromeBadge(text = "${featuredListings.size} CURATED")
                    }

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(featuredListings, key = { "feat_${it.id}" }) { listing ->
                            PropertyCard(
                                listing = listing,
                                currency = currency,
                                isFavourite = favourites.containsKey(listing.id),
                                isCompared = listing.id in compareIds,
                                compact = true,
                                onOpenDetail = { onOpenListing(listing) },
                                onToggleFavourite = { onToggleFavourite(listing) },
                                onToggleCompare = { onToggleCompare(listing.id) },
                                modifier = Modifier.width(292.dp)
                            )
                        }
                    }
                }
            }

            // Latest Properties Grid (6 cards per page + Next/Previous Pagination)
            item {
                Column(
                    modifier = Modifier
                        .widthIn(max = 1040.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Latest Verified Properties",
                                style = MaterialTheme.typography.headlineSmall
                            )
                            Text(
                                text = "Showing ${paginatedResult.items.size} of ${paginatedResult.totalCount} Ikot Abasi listings",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (isWide) {
                        val rows = paginatedResult.items.chunked(2)
                        rows.forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowItems.forEach { listing ->
                                    PropertyCard(
                                        listing = listing,
                                        currency = currency,
                                        isFavourite = favourites.containsKey(listing.id),
                                        isCompared = listing.id in compareIds,
                                        compact = compactDensity,
                                        onOpenDetail = { onOpenListing(listing) },
                                        onToggleFavourite = { onToggleFavourite(listing) },
                                        onToggleCompare = { onToggleCompare(listing.id) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (rowItems.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    } else {
                        paginatedResult.items.forEach { listing ->
                            PropertyCard(
                                listing = listing,
                                currency = currency,
                                isFavourite = favourites.containsKey(listing.id),
                                isCompared = listing.id in compareIds,
                                compact = compactDensity,
                                onOpenDetail = { onOpenListing(listing) },
                                onToggleFavourite = { onToggleFavourite(listing) },
                                onToggleCompare = { onToggleCompare(listing.id) }
                            )
                        }
                    }

                    PaginationBar(
                        currentPage = paginatedResult.currentPage,
                        totalPages = paginatedResult.totalPages,
                        totalCount = paginatedResult.totalCount,
                        hasPrev = paginatedResult.hasPrev,
                        hasNext = paginatedResult.hasNext,
                        onPrev = onPrevPage,
                        onNext = onNextPage
                    )
                }
            }

            // Live Ikot Abasi Map Preview
            item {
                Column(
                    modifier = Modifier
                        .widthIn(max = 1040.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Ikot Abasi Boundary Map",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        OutlinedButton(
                            onClick = onOpenMapExplorer,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("Open Map View")
                        }
                    }

                    IkotAbasiMapCanvas(
                        listings = allListings,
                        height = 220.dp,
                        onListingPinTapped = onOpenListing
                    )
                }
            }

            // Trust & Safety Guidance + FAQ Accordion
            item {
                Column(
                    modifier = Modifier
                        .widthIn(max = 1040.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LiquidGlassCard {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Security,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Safety Notice for Renters & Buyers",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "Never pay inspection fees, caution deposits, or rent before physically visiting the property in Ikot Abasi and verifying ownership documents.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Text(
                        text = "Frequently Asked Questions",
                        style = MaterialTheme.typography.headlineSmall
                    )

                    faqs.forEachIndexed { index, (question, answer) ->
                        val expanded = expandedFaqIndex == index
                        LiquidGlassCard(
                            onClick = { expandedFaqIndex = if (expanded) null else index }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = question,
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = if (expanded) "Collapse" else "Expand"
                                )
                            }
                            AnimatedVisibility(visible = expanded) {
                                Text(
                                    text = answer,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
