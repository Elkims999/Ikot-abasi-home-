package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CurrencyDisplay
import com.example.model.FavouriteEntry
import com.example.model.PropertyListing
import com.example.model.VerificationTier
import com.example.model.formatCurrency
import com.example.model.furnishingLabel
import com.example.ui.components.PropertyCard
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LocalIkotGlassTokens
import com.example.ui.theme.MonochromeBadge
import com.example.ui.theme.MonochromeDivider

@Composable
fun SavedAndCompareScreen(
    allListings: List<PropertyListing>,
    favourites: Map<String, FavouriteEntry>,
    compareIds: List<String>,
    currency: CurrencyDisplay,
    compactDensity: Boolean,
    onOpenListing: (PropertyListing) -> Unit,
    onToggleFavourite: (PropertyListing) -> Unit,
    onUpdateFavouriteDetails: (listingId: String, folder: String, note: String) -> Unit,
    onToggleCompare: (String) -> Unit,
    onExploreClick: () -> Unit
) {
    val tokens = LocalIkotGlassTokens.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedFolder by remember { mutableStateOf("All") }
    var editingNoteFor by remember { mutableStateOf<FavouriteEntry?>(null) }

    val savedListings = remember(allListings, favourites, selectedFolder) {
        allListings.filter { listing ->
            val entry = favourites[listing.id]
            entry != null && (selectedFolder == "All" || entry.shortlistFolder == selectedFolder)
        }
    }
    val comparedListings = remember(allListings, compareIds) {
        allListings.filter { it.id in compareIds }
    }

    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        TabRow(
            selectedTabIndex = selectedTab,
            modifier = Modifier.widthIn(max = 1040.dp).fillMaxWidth()
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Saved (${favourites.size})") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Compare (${comparedListings.size}/3)") }
            )
        }

        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    LazyRow(
                        modifier = Modifier.widthIn(max = 1040.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(listOf("All", "Saved", "Visit this week", "Maybe later")) { folder ->
                            FilterChip(
                                selected = selectedFolder == folder,
                                onClick = { selectedFolder = folder },
                                label = { Text(folder) }
                            )
                        }
                    }
                }

                if (savedListings.isEmpty()) {
                    item {
                        LiquidGlassCard(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Filled.FavoriteBorder, contentDescription = null, modifier = Modifier.size(40.dp))
                                Text("No properties in '$selectedFolder'", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Tap the heart icon on any Ikot Abasi listing to save it and add private viewing notes.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(onClick = onExploreClick) {
                                    Text("Browse Ikot Abasi")
                                }
                            }
                        }
                    }
                } else {
                    items(savedListings, key = { it.id }) { listing ->
                        val favEntry = favourites[listing.id]
                        Column(
                            modifier = Modifier.widthIn(max = 1040.dp).fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PropertyCard(
                                listing = listing,
                                currency = currency,
                                isFavourite = true,
                                isCompared = listing.id in compareIds,
                                compact = compactDensity,
                                onOpenDetail = { onOpenListing(listing) },
                                onToggleFavourite = { onToggleFavourite(listing) },
                                onToggleCompare = { onToggleCompare(listing.id) }
                            )
                            if (favEntry != null) {
                                LiquidGlassCard(contentPadding = PaddingValues(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            MonochromeBadge(text = "Folder: ${favEntry.shortlistFolder}")
                                            if (favEntry.privateNote.isNotBlank()) {
                                                Text(
                                                    text = "Note: ${favEntry.privateNote}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(top = 4.dp)
                                                )
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = { editingNoteFor = favEntry },
                                            border = BorderStroke(1.dp, tokens.hairline)
                                        ) {
                                            Icon(Icons.Filled.EditNote, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Folder / Note")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (comparedListings.isEmpty()) {
                    item {
                        LiquidGlassCard(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = null, modifier = Modifier.size(40.dp))
                                Text("Side-by-Side Comparison", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Select up to 3 listings using the compare arrows icon to evaluate rent, move-in fees, community, and verification side-by-side.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(onClick = onExploreClick) {
                                    Text("Select Properties")
                                }
                            }
                        }
                    }
                } else {
                    item {
                        LiquidGlassCard(modifier = Modifier.widthIn(max = 1040.dp).fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("Property Comparison Matrix", style = MaterialTheme.typography.titleLarge)
                                CompareMatrixRow("Property", comparedListings.map { it.title })
                                MonochromeDivider(modifier = Modifier.fillMaxWidth())
                                CompareMatrixRow("Community", comparedListings.map { it.community })
                                CompareMatrixRow("Base Price", comparedListings.map { formatCurrency(it.priceNgn, currency) })
                                CompareMatrixRow("Move-In Total", comparedListings.map { formatCurrency(it.totalMoveInCostNgn(), currency) })
                                CompareMatrixRow("Beds / Baths", comparedListings.map { "${it.bedrooms} / ${it.bathrooms}" })
                                CompareMatrixRow("Furnishing", comparedListings.map { furnishingLabel(it.furnishing) })
                                CompareMatrixRow("Verification", comparedListings.map { VerificationTier.fromRaw(it.verificationTier).label })

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    comparedListings.forEach { item ->
                                        OutlinedButton(
                                            onClick = { onToggleCompare(item.id) },
                                            modifier = Modifier.weight(1f),
                                            border = BorderStroke(1.dp, tokens.hairline)
                                        ) {
                                            Text("Remove", maxLines = 1)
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

    editingNoteFor?.let { entry ->
        var folder by remember(entry.listingId) { mutableStateOf(entry.shortlistFolder) }
        var note by remember(entry.listingId) { mutableStateOf(entry.privateNote) }
        AlertDialog(
            onDismissRequest = { editingNoteFor = null },
            title = { Text("Shortlist & Private Note") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("Saved", "Visit this week", "Maybe later")) { f ->
                            FilterChip(selected = folder == f, onClick = { folder = f }, label = { Text(f) })
                        }
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Private note (visible only to you)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateFavouriteDetails(entry.listingId, folder, note)
                    editingNoteFor = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingNoteFor = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun CompareMatrixRow(label: String, values: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            values.forEach { v ->
                Text(
                    text = v,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
