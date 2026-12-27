package com.example.ui.fashion

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.GarmentSlotSelection
import com.example.ui.theme.LocalAureliaPalette
import java.io.File

/**
 * Displays a strict top-to-bottom fashion outfit composition:
 *   1. UPPER (Shirt / Blouse / T-Shirt / Top / Jacket / Cardigan / Sweater / Dress / Three-Piece)
 *   2. LOWER (Pants / Trousers / Jeans / Skirt)
 *   3. SHOES (Shoes & Footwear)
 * Plus optional ACCESSORY (Bag / Scarf / Hijab) positioned cleanly beside the vertical column.
 */
@Composable
fun CompleteOutfitComposition(
    slots: Map<OutfitSlot, GarmentSlotSelection>,
    onSelectSlotClothing: (OutfitSlot) -> Unit,
    onCustomizeSlotColor: (OutfitSlot) -> Unit,
    onRemoveSlot: (OutfitSlot) -> Unit,
    modifier: Modifier = Modifier,
    interactive: Boolean = true,
    showPieceSummary: Boolean = !interactive
) {
    val palette = LocalAureliaPalette.current
    val upper = slots[OutfitSlot.UPPER]
    val lower = slots[OutfitSlot.LOWER]
    val shoes = slots[OutfitSlot.SHOES]
    val accessory = slots[OutfitSlot.ACCESSORY]

    val isFullLengthUpper = upper != null && (
        upper.silhouette.startsWith("DRESS") ||
            upper.silhouette.startsWith("THREE_PIECE") ||
            upper.silhouette.startsWith("TRADITIONAL_ANARKALI") ||
            upper.silhouette.startsWith("TRADITIONAL_SAREE")
        )

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, palette.signaturePinkBorder)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            palette.signaturePinkSurface.copy(alpha = 0.65f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(14.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, palette.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp, horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        // Main vertical outfit stack: UPPER -> LOWER -> SHOES
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 30.dp, height = 8.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(palette.signaturePinkBorder.copy(alpha = 0.45f))
                            )

                            // 1. UPPER PART
                            if (upper != null) {
                                GarmentPreviewFigure(
                                    selection = upper,
                                    modifier = Modifier
                                        .size(144.dp)
                                        .clickable(enabled = interactive) { onCustomizeSlotColor(OutfitSlot.UPPER) }
                                        .testTag("outfit_preview_upper")
                                )
                            } else if (interactive) {
                                EmptyMannequinSlotHint(
                                    label = "Tap to pick Top / Jacket / Dress",
                                    modifier = Modifier
                                        .height(98.dp)
                                        .fillMaxWidth(0.76f)
                                        .clickable { onSelectSlotClothing(OutfitSlot.UPPER) }
                                )
                            }

                            // 2. LOWER PART
                            if (lower != null) {
                                GarmentPreviewFigure(
                                    selection = lower,
                                    modifier = Modifier
                                        .size(140.dp)
                                        .clickable(enabled = interactive) { onCustomizeSlotColor(OutfitSlot.LOWER) }
                                        .testTag("outfit_preview_lower")
                                )
                            } else if (interactive && !isFullLengthUpper) {
                                EmptyMannequinSlotHint(
                                    label = "Tap to pick Pants / Jeans / Skirt",
                                    modifier = Modifier
                                        .height(80.dp)
                                        .fillMaxWidth(0.72f)
                                        .clickable { onSelectSlotClothing(OutfitSlot.LOWER) }
                                )
                            }

                            // 3. SHOES
                            if (shoes != null) {
                                GarmentPreviewFigure(
                                    selection = shoes,
                                    modifier = Modifier
                                        .size(92.dp)
                                        .clickable(enabled = interactive) { onCustomizeSlotColor(OutfitSlot.SHOES) }
                                        .testTag("outfit_preview_shoes")
                                )
                            } else if (interactive) {
                                EmptyMannequinSlotHint(
                                    label = "+ Shoes",
                                    modifier = Modifier
                                        .height(52.dp)
                                        .width(126.dp)
                                        .clickable { onSelectSlotClothing(OutfitSlot.SHOES) }
                                )
                            }
                        }

                        // Side column for Bag / Accessory beside the vertical outfit stack
                        if (accessory != null || interactive) {
                            Column(
                                modifier = Modifier
                                    .width(96.dp)
                                    .padding(start = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                if (accessory != null) {
                                    GarmentPreviewFigure(
                                        selection = accessory,
                                        modifier = Modifier
                                            .size(86.dp)
                                            .clickable(enabled = interactive) { onCustomizeSlotColor(OutfitSlot.ACCESSORY) }
                                            .testTag("outfit_preview_accessory")
                                    )
                                    Text(
                                        text = accessory.category.substringBefore(" "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                } else {
                                    EmptyMannequinSlotHint(
                                        label = "+ Bag /\nScarf",
                                        modifier = Modifier
                                            .size(76.dp)
                                            .clickable { onSelectSlotClothing(OutfitSlot.ACCESSORY) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Compact piece names & selected colors legend for Saved Outfits preview
                if (showPieceSummary && slots.isNotEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        OutfitSlot.entries.forEach { slot ->
                            val sel = slots[slot] ?: return@forEach
                            val hexLabel = String.format("#%06X", 0xFFFFFFL and sel.customColorHex)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(Color(sel.customColorHex))
                                        .border(1.dp, palette.cardBorder, CircleShape)
                                )
                                Text(
                                    text = "${slot.label}: ${sel.name}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = hexLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Independent Per-Item Controls (Choose + Color + Remove for EVERY slot)
                if (interactive) {
                    OutfitSlot.entries.forEach { slot ->
                        val item = slots[slot]
                        OutfitSlotControlRow(
                            slot = slot,
                            selection = item,
                            onSelectClothing = { onSelectSlotClothing(slot) },
                            onCustomizeColor = { onCustomizeSlotColor(slot) },
                            onRemove = { onRemoveSlot(slot) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GarmentPreviewFigure(
    selection: GarmentSlotSelection,
    modifier: Modifier = Modifier
) {
    if (selection.imageUri.isNotBlank() && File(selection.imageUri).exists()) {
        AsyncImage(
            model = File(selection.imageUri),
            contentDescription = selection.name,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, LocalAureliaPalette.current.cardBorder, RoundedCornerShape(16.dp))
        )
    } else {
        GarmentIllustration(
            selection = selection,
            modifier = modifier
        )
    }
}

@Composable
private fun EmptyMannequinSlotHint(
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = LocalAureliaPalette.current.softChipBg.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, LocalAureliaPalette.current.cardBorder),
        modifier = modifier
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun OutfitSlotControlRow(
    slot: OutfitSlot,
    selection: GarmentSlotSelection?,
    onSelectClothing: () -> Unit,
    onCustomizeColor: () -> Unit,
    onRemove: () -> Unit
) {
    val palette = LocalAureliaPalette.current
    val isUploadedPhoto = selection != null && selection.imageUri.isNotBlank() && File(selection.imageUri).exists()

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, palette.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.softChipBg,
                modifier = Modifier.size(48.dp)
            ) {
                if (selection != null) {
                    GarmentPreviewFigure(selection = selection, modifier = Modifier.fillMaxSize().padding(3.dp))
                } else {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.Checkroom,
                            contentDescription = slot.label,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = slot.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = selection?.name ?: "Not selected",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (selection != null) {
                    Text(
                        text = if (isUploadedPhoto) "${selection.category} • Uploaded Photo"
                        else "${selection.category} • ${String.format("#%06X", 0xFFFFFFL and selection.customColorHex)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }

            if (selection != null && !isUploadedPhoto) {
                OutlinedButton(
                    onClick = onCustomizeColor,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("slot_color_btn_${slot.id.lowercase()}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(Color(selection.customColorHex))
                            .border(1.dp, palette.cardBorder, CircleShape)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text("Color", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                }
            }

            FilledTonalButton(
                onClick = onSelectClothing,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.testTag("slot_pick_btn_${slot.id.lowercase()}")
            ) {
                Text(
                    text = if (selection == null) "Select" else "Change",
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    softWrap = false
                )
            }

            if (selection != null) {
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(34.dp).testTag("slot_remove_btn_${slot.id.lowercase()}")
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Remove ${slot.label}",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
