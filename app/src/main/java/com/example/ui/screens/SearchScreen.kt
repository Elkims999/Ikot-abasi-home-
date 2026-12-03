package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.geo.IkotAbasiGeofence
import com.example.model.CurrencyDisplay
import com.example.model.FavouriteEntry
import com.example.model.PropertyListing
import com.example.model.SearchFilterState
import com.example.model.SortOrder
import com.example.ui.components.IkotAbasiMapCanvas
import com.example.ui.components.PaginationBar
import com.example.ui.components.PropertyCard
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LocalIkotGlassTokens
import com.example.viewmodel.PaginatedListingsResult
import kotlinx.coroutines.delay

@Composable
fun SearchScreen(
    filterState: SearchFilterState,
    paginatedResult: PaginatedListingsResult,
    allCatalog: List<PropertyListing>,
    recentSearches: List<String>,
    favourites: Map<String, FavouriteEntry>,
    compareIds: List<String>,
    currency: CurrencyDisplay,
    compactDensity: Boolean,
    initialMapView: Boolean = false,
    onQueryChange: (String) -> Unit,
    onUpdateFilter: ((SearchFilterState) -> SearchFilterState) -> Unit,
    onClearAllFilters: () -> Unit,
    onPrevPage: () -> Unit,
    onNextPage: () -> Unit,
    onOpenListing: (PropertyListing) -> Unit,
    onToggleFavourite: (PropertyListing) -> Unit,
    onToggleCompare: (String) -> Unit
) {
    val tokens = LocalIkotGlassTokens.current
    var rawInput by remember(filterState.query) { mutableStateOf(filterState.query) }
    var showFilters by remember { mutableStateOf(false) }
    var showMap by remember(initialMapView) { mutableStateOf(initialMapView) }
    var selectedMapPinId by remember { mutableStateOf<String?>(null) }

    // Debounced search input
    LaunchedEffect(rawInput) {
        if (rawInput != filterState.query) {
            delay(220)
            onQueryChange(rawInput)
        }
    }

    val nlSuggestions = remember {
        listOf(
            "2 bed flat waterfront",
            "Duplex in Ibekwe",
            "Plot in Edemeya",
            "Shortlet Marina",
            "Commercial junction"
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 700.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(
                    modifier = Modifier.widthIn(max = 1040.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Explore Ikot Abasi", style = MaterialTheme.typography.headlineMedium)
                            Text(
                                text = "${paginatedResult.totalCount} geofenced results",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { showFilters = !showFilters },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("toggle_filters_button"),
                                border = BorderStroke(1.dp, tokens.hairline)
                            ) {
                                Icon(Icons.Filled.FilterList, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Filters")
                            }
                            OutlinedButton(
                                onClick = { showMap = !showMap },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("toggle_map_view_button"),
                                border = BorderStroke(1.dp, tokens.hairline)
                            ) {
                                Icon(
                                    imageVector = if (showMap) Icons.Filled.ViewList else Icons.Filled.Map,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (showMap) "List" else "Map")
                            }
                        }
                    }

                    OutlinedTextField(
                        value = rawInput,
                        onValueChange = { rawInput = it },
                        placeholder = { Text("Search keywords, e.g. \"2 bed flat waterfront\"") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (rawInput.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        rawInput = ""
                                        onQueryChange("")
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_screen_input")
                    )

                    // Natural-language & recent suggestions
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(recentSearches + nlSuggestions.filter { it !in recentSearches }) { hint ->
                            FilterChip(
                                selected = rawInput.equals(hint, ignoreCase = true),
                                onClick = {
                                    rawInput = hint
                                    onQueryChange(hint)
                                },
                                label = { Text(hint) }
                            )
                        }
                    }

                    // Active Filter Chips + Clear All
                    val hasActiveFilters = filterState.purpose != null ||
                        filterState.propertyType != null ||
                        filterState.community != null ||
                        filterState.minBedrooms > 0 ||
                        filterState.furnishing != null ||
                        filterState.verifiedOnly ||
                        filterState.query.isNotBlank()

                    if (hasActiveFilters) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            filterState.purpose?.let { p ->
                                item {
                                    FilterChip(
                                        selected = true,
                                        onClick = { onUpdateFilter { it.copy(purpose = null) } },
                                        label = { Text("Purpose: ${p.uppercase()}") },
                                        trailingIcon = { Icon(Icons.Filled.Close, null, Modifier.size(14.dp)) }
                                    )
                                }
                            }
                            filterState.propertyType?.let { t ->
                                item {
                                    FilterChip(
                                        selected = true,
                                        onClick = { onUpdateFilter { it.copy(propertyType = null) } },
                                        label = { Text(t) },
                                        trailingIcon = { Icon(Icons.Filled.Close, null, Modifier.size(14.dp)) }
                                    )
                                }
                            }
                            filterState.community?.let { c ->
                                item {
                                    FilterChip(
                                        selected = true,
                                        onClick = { onUpdateFilter { it.copy(community = null) } },
                                        label = { Text(c) },
                                        trailingIcon = { Icon(Icons.Filled.Close, null, Modifier.size(14.dp)) }
                                    )
                                }
                            }
                            if (filterState.minBedrooms > 0) {
                                item {
                                    FilterChip(
                                        selected = true,
                                        onClick = { onUpdateFilter { it.copy(minBedrooms = 0) } },
                                        label = { Text("${filterState.minBedrooms}+ Beds") },
                                        trailingIcon = { Icon(Icons.Filled.Close, null, Modifier.size(14.dp)) }
                                    )
                                }
                            }
                            if (filterState.verifiedOnly) {
                                item {
                                    FilterChip(
                                        selected = true,
                                        onClick = { onUpdateFilter { it.copy(verifiedOnly = false) } },
                                        label = { Text("Verified Only") },
                                        trailingIcon = { Icon(Icons.Filled.Close, null, Modifier.size(14.dp)) }
                                    )
                                }
                            }
                            item {
                                OutlinedButton(
                                    onClick = {
                                        rawInput = ""
                                        onClearAllFilters()
                                    },
                                    modifier = Modifier.testTag("clear_all_filters_button")
                                ) {
                                    Text("Clear all")
                                }
                            }
                        }
                    }

                    // Expandable Filters Panel
                    AnimatedVisibility(visible = showFilters) {
                        LiquidGlassCard(elevated = true) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("Transaction Purpose", style = MaterialTheme.typography.labelLarge)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(listOf(null to "All", "rent" to "Rent", "sale" to "Sale", "shortlet" to "Shortlet", "lease" to "Lease")) { (v, lbl) ->
                                        FilterChip(
                                            selected = filterState.purpose == v,
                                            onClick = { onUpdateFilter { it.copy(purpose = v) } },
                                            label = { Text(lbl) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                            )
                                        )
                                    }
                                }

                                Text("Property Type", style = MaterialTheme.typography.labelLarge)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(listOf(null, "Duplex", "Apartment", "House", "Land", "Commercial")) { type ->
                                        FilterChip(
                                            selected = filterState.propertyType == type,
                                            onClick = { onUpdateFilter { it.copy(propertyType = type) } },
                                            label = { Text(type ?: "All Types") }
                                        )
                                    }
                                }

                                Text("Ikot Abasi Community", style = MaterialTheme.typography.labelLarge)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    item {
                                        FilterChip(
                                            selected = filterState.community == null,
                                            onClick = { onUpdateFilter { it.copy(community = null) } },
                                            label = { Text("All Wards") }
                                        )
                                    }
                                    items(IkotAbasiGeofence.communities) { comm ->
                                        FilterChip(
                                            selected = filterState.community == comm.name,
                                            onClick = { onUpdateFilter { it.copy(community = comm.name) } },
                                            label = { Text(comm.name) }
                                        )
                                    }
                                }

                                Text("Minimum Bedrooms & Sort", style = MaterialTheme.typography.labelLarge)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(listOf(0, 1, 2, 3, 4)) { beds ->
                                        FilterChip(
                                            selected = filterState.minBedrooms == beds,
                                            onClick = { onUpdateFilter { it.copy(minBedrooms = beds) } },
                                            label = { Text(if (beds == 0) "Any" else "$beds+ Beds") }
                                        )
                                    }
                                }

                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(SortOrder.entries) { sort ->
                                        FilterChip(
                                            selected = filterState.sortOrder == sort,
                                            onClick = { onUpdateFilter { it.copy(sortOrder = sort) } },
                                            label = { Text(sort.label) }
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Verified Listings Only", style = MaterialTheme.typography.bodyMedium)
                                    Switch(
                                        checked = filterState.verifiedOnly,
                                        onCheckedChange = { checked ->
                                            onUpdateFilter { it.copy(verifiedOnly = checked) }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (showMap) {
                item {
                    Column(
                        modifier = Modifier.widthIn(max = 1040.dp).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val mapListings = paginatedResult.items.ifEmpty { allCatalog }
                        IkotAbasiMapCanvas(
                            listings = mapListings,
                            selectedListingId = selectedMapPinId,
                            height = 340.dp,
                            onListingPinTapped = { item ->
                                selectedMapPinId = item.id
                            }
                        )
                        val selectedItem = mapListings.firstOrNull { it.id == selectedMapPinId } ?: mapListings.firstOrNull()
                        if (selectedItem != null) {
                            PropertyCard(
                                listing = selectedItem,
                                currency = currency,
                                isFavourite = favourites.containsKey(selectedItem.id),
                                isCompared = selectedItem.id in compareIds,
                                compact = true,
                                onOpenDetail = { onOpenListing(selectedItem) },
                                onToggleFavourite = { onToggleFavourite(selectedItem) },
                                onToggleCompare = { onToggleCompare(selectedItem.id) }
                            )
                        }
                    }
                }
            } else if (paginatedResult.items.isEmpty()) {
                item {
                    LiquidGlassCard(
                        modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SearchOff,
                                contentDescription = null,
                                modifier = Modifier.size(44.dp)
                            )
                            Text("No matching properties in Ikot Abasi", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Try broadening your bedroom count, clearing community filters, or searching \"Ibekwe\" or \"Marina\".",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = {
                                    rawInput = ""
                                    onClearAllFilters()
                                }
                            ) {
                                Text("Reset All Filters")
                            }
                        }
                    }
                }
            } else {
                item {
                    Column(
                        modifier = Modifier.widthIn(max = 1040.dp).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (isWide) {
                            paginatedResult.items.chunked(2).forEach { rowItems ->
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
            }
        }
    }
}
