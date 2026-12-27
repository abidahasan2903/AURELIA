package com.example.ui.fashion

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.FashionItemEntity
import com.example.data.local.GarmentSlotSelection
import com.example.ui.components.AureliaCard
import com.example.ui.components.AureliaTopBar
import com.example.ui.components.SectionHeader
import com.example.ui.theme.LocalAureliaPalette
import java.io.File

@Composable
fun SelectClothingForSlotScreen(
    slot: OutfitSlot,
    currentSelection: GarmentSlotSelection?,
    wardrobeItems: List<FashionItemEntity>,
    onPickDesign: (GarmentSlotSelection, openColorPicker: Boolean) -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalAureliaPalette.current
    val slotCategories = remember(slot) { GarmentCatalogRepository.categoriesForSlot(slot) }
    var selectedCategory by remember(slot) { mutableStateOf(slotCategories.first()) }
    var searchQuery by remember(slot) { mutableStateOf("") }

    val matchingDesigns = remember(selectedCategory, searchQuery) {
        GarmentCatalogRepository.designsForCategory(selectedCategory).filter { d ->
            searchQuery.isBlank() ||
                d.name.contains(searchQuery, true) ||
                d.defaultColorName.contains(searchQuery, true) ||
                d.description.contains(searchQuery, true)
        }
    }

    val matchingWardrobe = remember(wardrobeItems, slot, searchQuery) {
        wardrobeItems.filter { w ->
            GarmentCatalogRepository.slotForCategory(w.category) == slot &&
                (searchQuery.isBlank() || w.name.contains(searchQuery, true) || w.category.contains(searchQuery, true))
        }
    }

    Column(modifier = Modifier.fillMaxSize().testTag("slot_picker_screen_${slot.id.lowercase()}")) {
        AureliaTopBar(
            title = "Select ${slot.label}",
            subtitle = "${matchingDesigns.size} designs • ${matchingWardrobe.size} wardrobe items",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("slot_picker_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search style, fabric, or color") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("slot_design_search")
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(slotCategories) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) },
                            modifier = Modifier.testTag("slot_cat_${cat.lowercase().replace(" ", "_")}")
                        )
                    }
                }
            }

            if (matchingWardrobe.isNotEmpty()) {
                item {
                    SectionHeader(title = "From Your Wardrobe (${matchingWardrobe.size})")
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(matchingWardrobe, key = { it.id }) { item ->
                            val sel = GarmentCatalogRepository.fromWardrobeItem(item)
                            Card(
                                onClick = { onPickDesign(sel, false) },
                                shape = MaterialTheme.shapes.medium,
                                border = BorderStroke(1.dp, palette.cardBorder),
                                modifier = Modifier.width(142.dp)
                            ) {
                                Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    if (item.imageUri.isNotBlank() && File(item.imageUri).exists()) {
                                        AsyncImage(
                                            model = File(item.imageUri),
                                            contentDescription = item.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.size(84.dp).clip(RoundedCornerShape(12.dp))
                                        )
                                    } else {
                                        GarmentIllustration(selection = sel, modifier = Modifier.size(84.dp))
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(item.name, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(item.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(title = "$selectedCategory (${matchingDesigns.size} Designs)")
            }

            val pairs = matchingDesigns.chunked(2)
            items(pairs) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { design ->
                        val isCurrent = currentSelection?.catalogDesignId == design.id
                        DesignGridCard(
                            design = design,
                            selected = isCurrent,
                            onSelect = { onPickDesign(design.toSlotSelection(), false) },
                            onCustomize = { onPickDesign(design.toSlotSelection(), true) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }

            item { Spacer(Modifier.height(36.dp)) }
        }
    }
}

@Composable
private fun DesignGridCard(
    design: GarmentDesign,
    selected: Boolean,
    onSelect: () -> Unit,
    onCustomize: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAureliaPalette.current
    AureliaCard(
        modifier = modifier.testTag("design_card_${design.id}"),
        onClick = onSelect,
        borderColor = if (selected) MaterialTheme.colorScheme.primary else palette.cardBorder
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.softChipBg.copy(alpha = 0.4f)),
                contentAlignment = Alignment.Center
            ) {
                GarmentIllustration(
                    design = design,
                    modifier = Modifier.size(106.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = design.name,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = "${design.defaultColorName} • ${design.season}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilledTonalButton(
                    onClick = onSelect,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.weight(1f).testTag("pick_design_${design.id}")
                ) {
                    if (selected) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(3.dp))
                    }
                    Text(if (selected) "Selected" else "Pick", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                }
                OutlinedIconButton(
                    onClick = onCustomize,
                    modifier = Modifier.size(36.dp).testTag("pick_and_color_${design.id}")
                ) {
                    Icon(Icons.Default.Palette, contentDescription = "Pick & Customize Color", modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
