package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Bathtub
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.AvailabilityStatus
import com.example.model.CurrencyDisplay
import com.example.model.ListingPurpose
import com.example.model.PropertyListing
import com.example.model.VerificationTier
import com.example.model.formatCurrency
import com.example.model.frequencyLabel
import com.example.model.furnishingLabel
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LocalIkotGlassTokens
import com.example.ui.theme.MonochromeBadge

fun listingDrawableRes(imageKey: String): Int = when (imageKey.lowercase()) {
    "hero" -> R.drawable.img_hero_ikot_abasi
    "apartment" -> R.drawable.img_prop_apartment
    "land" -> R.drawable.img_prop_land
    else -> R.drawable.img_prop_duplex
}

@Composable
fun PropertyMediaImage(
    imageKey: String,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    if (imageKey.startsWith("content://") || imageKey.startsWith("http")) {
        AsyncImage(
            model = imageKey,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = ContentScale.Crop,
            error = painterResource(id = R.drawable.img_prop_duplex),
            placeholder = painterResource(id = R.drawable.img_prop_duplex)
        )
    } else {
        Image(
            painter = painterResource(id = listingDrawableRes(imageKey)),
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = ContentScale.Crop
        )
    }
}

@Composable
fun PropertyCard(
    listing: PropertyListing,
    currency: CurrencyDisplay,
    isFavourite: Boolean,
    isCompared: Boolean,
    compact: Boolean = false,
    onOpenDetail: () -> Unit,
    onToggleFavourite: () -> Unit,
    onToggleCompare: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalIkotGlassTokens.current
    val purposeLabel = ListingPurpose.fromRaw(listing.purpose).label
    val verification = VerificationTier.fromRaw(listing.verificationTier)
    val availability = AvailabilityStatus.fromRaw(listing.availabilityStatus)

    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("property_card_${listing.id}"),
        onClick = onOpenDetail,
        contentPadding = PaddingValues(0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) 156.dp else 196.dp)
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
        ) {
            PropertyMediaImage(
                imageKey = listing.imageKey,
                contentDescription = "${listing.title} in ${listing.community}",
                modifier = Modifier.fillMaxSize()
            )
            // Subtle monochrome bottom scrim for badge contrast
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.28f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.62f)
                            )
                        )
                    )
            )

            // Top-left purpose & verification chips
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MonochromeBadge(
                    text = purposeLabel.uppercase(),
                    inverted = true
                )
                if (verification != VerificationTier.NONE) {
                    MonochromeBadge(
                        text = verification.label,
                        icon = if (verification == VerificationTier.PROPERTY_INSPECTED) {
                            Icons.Filled.Verified
                        } else {
                            Icons.Outlined.Shield
                        }
                    )
                }
            }

            // Top-right independent Favourite & Compare controls (>=48dp touch targets)
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = onToggleCompare,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("compare_btn_${listing.id}")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isCompared) tokens.badgeBg else Color.Black.copy(alpha = 0.56f),
                        contentColor = if (isCompared) tokens.badgeFg else Color.White,
                        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.4f)),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                                contentDescription = if (isCompared) "Remove from comparison" else "Add to comparison",
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onToggleFavourite,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("fav_btn_${listing.id}")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isFavourite) tokens.badgeBg else Color.Black.copy(alpha = 0.56f),
                        contentColor = if (isFavourite) tokens.badgeFg else Color.White,
                        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.4f)),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isFavourite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = if (isFavourite) "Remove from saved" else "Save property",
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }

            // Bottom-left price & frequency overlay
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = formatCurrency(listing.priceNgn, currency) + frequencyLabel(listing.rentFrequency),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                if (listing.priceNegotiable) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "NEGOTIABLE",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
        }

        Column(
            modifier = Modifier.padding(if (compact) 12.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = listing.propertyType.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                MonochromeBadge(
                    text = availability.label,
                    inverted = availability == AvailabilityStatus.AVAILABLE
                )
            }

            Text(
                text = listing.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${listing.community}, Ikot Abasi",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (listing.bedrooms > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bed,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${listing.bedrooms} Beds",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                if (listing.bathrooms > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bathtub,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${listing.bathrooms} Baths",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Text(
                    text = furnishingLabel(listing.furnishing),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun PaginationBar(
    currentPage: Int,
    totalPages: Int,
    totalCount: Int,
    hasPrev: Boolean,
    hasNext: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalIkotGlassTokens.current
    LiquidGlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onPrev,
                enabled = hasPrev,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("pagination_prev_button"),
                border = BorderStroke(1.dp, if (hasPrev) MaterialTheme.colorScheme.primary else tokens.hairline),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Previous page",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Previous")
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Page ${currentPage + 1} of $totalPages",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$totalCount listings",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedButton(
                onClick = onNext,
                enabled = hasNext,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("pagination_next_button"),
                border = BorderStroke(1.dp, if (hasNext) MaterialTheme.colorScheme.primary else tokens.hairline),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
            ) {
                Text("Next")
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Next page",
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
