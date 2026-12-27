package com.example.ui.fashion

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.GarmentSlotSelection
import com.example.ui.components.AureliaCard
import com.example.ui.components.AureliaTopBar
import com.example.ui.theme.LocalAureliaPalette
import com.example.ui.theme.LocalAureliaStrings
import android.graphics.Color as AndroidColor

data class NamedColorSwatch(
    val name: String,
    val hex: Long
)

object GarmentColorPalettes {
    val families: List<Pair<String, List<NamedColorSwatch>>> = listOf(
        "Standard" to listOf(
            NamedColorSwatch("Crimson", 0xFFD32F2F),
            NamedColorSwatch("Coral", 0xFFFF6F61),
            NamedColorSwatch("Marigold", 0xFFF4A93B),
            NamedColorSwatch("Emerald", 0xFF2E7D6B),
            NamedColorSwatch("Royal Blue", 0xFF2D5DA1),
            NamedColorSwatch("Orchid", 0xFFB8549A),
            NamedColorSwatch("Plum Wine", 0xFF7B2850),
            NamedColorSwatch("Teal", 0xFF2E7D7B)
        ),
        "Pastel" to listOf(
            NamedColorSwatch("Blush Pink", 0xFFF7C5D8),
            NamedColorSwatch("Petal Rose", 0xFFF4B6C2),
            NamedColorSwatch("Lavender", 0xFFCDB4F6),
            NamedColorSwatch("Powder Blue", 0xFFA4CBE8),
            NamedColorSwatch("Mint", 0xFFB8E6D1),
            NamedColorSwatch("Buttercream", 0xFFFDF0B8),
            NamedColorSwatch("Peach", 0xFFFAD0B4),
            NamedColorSwatch("Lilac Mist", 0xFFE9D8FC)
        ),
        "Light" to listOf(
            NamedColorSwatch("Snow White", 0xFFFFFFFF),
            NamedColorSwatch("Ivory", 0xFFF9F1E4),
            NamedColorSwatch("Pearl Cream", 0xFFF6EFE6),
            NamedColorSwatch("Champagne", 0xFFEADBC0),
            NamedColorSwatch("Rose Milk", 0xFFF5E6EE),
            NamedColorSwatch("Sky Mist", 0xFFE3F1FA),
            NamedColorSwatch("Sage Whisper", 0xFFE2F2E9),
            NamedColorSwatch("Oatmeal", 0xFFEEDCC8)
        ),
        "Dark" to listOf(
            NamedColorSwatch("Obsidian", 0xFF1F242D),
            NamedColorSwatch("Charcoal", 0xFF3E4554),
            NamedColorSwatch("Midnight Navy", 0xFF2B3A55),
            NamedColorSwatch("Forest", 0xFF1E4D3E),
            NamedColorSwatch("Burgundy", 0xFF631D38),
            NamedColorSwatch("Espresso", 0xFF4A342E),
            NamedColorSwatch("Plum Noir", 0xFF3E1F2E),
            NamedColorSwatch("Slate", 0xFF4F5461)
        ),
        "Neutral" to listOf(
            NamedColorSwatch("Sandstone", 0xFFD9C2A3),
            NamedColorSwatch("Camel", 0xFFCFA77E),
            NamedColorSwatch("Mocha", 0xFF8C6E63),
            NamedColorSwatch("Taupe", 0xFF8F817B),
            NamedColorSwatch("Latte", 0xFFD9C7B8),
            NamedColorSwatch("Mist Grey", 0xFFCFD8DC),
            NamedColorSwatch("Warm Ecru", 0xFFF3ECE0),
            NamedColorSwatch("Stone", 0xFFA9A29C)
        ),
        "Warm" to listOf(
            NamedColorSwatch("Terracotta", 0xFFC86D51),
            NamedColorSwatch("Apricot", 0xFFFCD6BA),
            NamedColorSwatch("Rosewood", 0xFFA64D69),
            NamedColorSwatch("Amber Gold", 0xFFE8BE68),
            NamedColorSwatch("Dusty Rose", 0xFFE4A5BA),
            NamedColorSwatch("Berry", 0xFFAE3D64)
        ),
        "Cool" to listOf(
            NamedColorSwatch("Seafoam", 0xFFAEE0CE),
            NamedColorSwatch("Indigo", 0xFF4B6587),
            NamedColorSwatch("Wisteria", 0xFFD9C3F7),
            NamedColorSwatch("Eucalyptus", 0xFF9AC5C1),
            NamedColorSwatch("Cerulean", 0xFF5D7EA3),
            NamedColorSwatch("Periwinkle", 0xFFC5B4E3)
        )
    )

    val multiShadeRamps: List<Pair<String, List<Long>>> = listOf(
        "Rose & Pink Shades" to listOf(0xFFFEE5EA, 0xFFF7C5D8, 0xFFF4B6C2, 0xFFE898B5, 0xFFD96D98, 0xFFA64D69, 0xFF7B2850),
        "Lavender & Violet Shades" to listOf(0xFFF3EBF9, 0xFFE9D8FC, 0xFFCDB4F6, 0xFFB08EE8, 0xFF8C5FD0, 0xFF673E9B, 0xFF45276E),
        "Blue & Denim Shades" to listOf(0xFFE3F1FA, 0xFFC7E2F6, 0xFFA4CBE8, 0xFF7EA6CC, 0xFF5D7EA3, 0xFF394867, 0xFF24314A),
        "Mint & Green Shades" to listOf(0xFFE5F6EE, 0xFFB8E6D1, 0xFFA3D4BC, 0xFF77B89A, 0xFF489477, 0xFF2E7D6B, 0xFF1B4F43),
        "Cream & Brown Shades" to listOf(0xFFFFFBF4, 0xFFF6EFE6, 0xFFEADBC0, 0xFFD9C2A3, 0xFFCFA77E, 0xFF8C6E63, 0xFF4A342E)
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GarmentColorCustomizerScreen(
    selection: GarmentSlotSelection,
    recentColors: List<Long>,
    onColorSelected: (Long) -> Unit,
    onDone: () -> Unit
) {
    val s = LocalAureliaStrings.current
    val palette = LocalAureliaPalette.current

    var activeColorHex by remember(selection.catalogDesignId, selection.slot) {
        mutableStateOf(selection.customColorHex)
    }
    var selectedFamilyTab by remember { mutableStateOf("Pastel") }
    var hexInput by remember(activeColorHex) {
        mutableStateOf(String.format("#%06X", (0xFFFFFFL and activeColorHex)))
    }
    var hexError by remember { mutableStateOf<String?>(null) }

    // HSV sliders synchronized with activeColorHex
    val hsv = remember(activeColorHex) {
        FloatArray(3).also { AndroidColor.colorToHSV(activeColorHex.toInt(), it) }
    }
    var hue by remember(activeColorHex) { mutableFloatStateOf(hsv[0]) }
    var sat by remember(activeColorHex) { mutableFloatStateOf(hsv[1]) }
    var value by remember(activeColorHex) { mutableFloatStateOf(hsv[2]) }

    fun applyNewColor(hex: Long) {
        val normalized = (0xFF000000L or (hex and 0x00FFFFFFL))
        activeColorHex = normalized
        onColorSelected(normalized)
    }

    val livePreviewSelection = selection.copy(customColorHex = activeColorHex)
    val familyTabs = GarmentColorPalettes.families.map { it.first } + listOf("Multi-Shade", "Custom")

    Column(modifier = Modifier.fillMaxSize()) {
        AureliaTopBar(
            title = s.customizeColor,
            subtitle = "${selection.name} • ${selection.category}",
            onBack = onDone,
            actions = {
                TextButton(
                    onClick = onDone,
                    modifier = Modifier.testTag("color_picker_done_btn")
                ) {
                    Text("Done", fontWeight = FontWeight.Bold)
                }
            }
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("garment_color_customizer"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Live Garment Illustration Preview (stays visible as user changes colors!)
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = palette.signaturePinkSurface),
                    border = BorderStroke(1.dp, palette.signaturePinkBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, palette.cardBorder),
                            modifier = Modifier.size(144.dp)
                        ) {
                            GarmentIllustration(
                                selection = livePreviewSelection,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(10.dp)
                                    .testTag("color_picker_live_garment")
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = selection.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(Color(activeColorHex))
                                        .border(1.5.dp, palette.cardBorder, CircleShape)
                                )
                                Text(
                                    text = String.format("#%06X", (0xFFFFFFL and activeColorHex)),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.testTag("active_garment_hex_label")
                                )
                            }
                            OutlinedButton(
                                onClick = { applyNewColor(selection.originalColorHex) },
                                modifier = Modifier.testTag("reset_garment_color_btn")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Reset Original", maxLines = 1, softWrap = false)
                            }
                            Button(
                                onClick = onDone,
                                modifier = Modifier.fillMaxWidth().testTag("apply_garment_color_btn")
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Apply to Outfit", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }

            // Recently Used Colors
            if (recentColors.isNotEmpty()) {
                item {
                    AureliaCard {
                        Text("Recently Used Colors", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(recentColors) { colorHex ->
                                ColorDotOption(
                                    hex = colorHex,
                                    selected = (colorHex and 0xFFFFFFL) == (activeColorHex and 0xFFFFFFL),
                                    onClick = { applyNewColor(colorHex) },
                                    tag = "recent_color_${String.format("%06X", 0xFFFFFFL and colorHex)}"
                                )
                            }
                        }
                    }
                }
            }

            // Palette Category Filter Strip
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(familyTabs) { tab ->
                        FilterChip(
                            selected = selectedFamilyTab == tab,
                            onClick = { selectedFamilyTab = tab },
                            label = { Text(tab) },
                            modifier = Modifier.testTag("palette_tab_${tab.lowercase().replace(" ", "_")}")
                        )
                    }
                }
            }

            when (selectedFamilyTab) {
                "Multi-Shade" -> {
                    items(GarmentColorPalettes.multiShadeRamps) { (familyName, shades) ->
                        AureliaCard {
                            Text(familyName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                shades.forEach { hex ->
                                    ColorDotOption(
                                        hex = hex,
                                        selected = (hex and 0xFFFFFFL) == (activeColorHex and 0xFFFFFFL),
                                        onClick = { applyNewColor(hex) },
                                        tag = "swatch_${String.format("%06X", 0xFFFFFFL and hex)}"
                                    )
                                }
                            }
                        }
                    }
                }

                "Custom" -> {
                    item {
                        AureliaCard {
                            Text("Custom Color Mixer", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))

                            Text("Hue", style = MaterialTheme.typography.labelMedium)
                            Slider(
                                value = hue,
                                onValueChange = {
                                    hue = it
                                    val c = AndroidColor.HSVToColor(floatArrayOf(hue, sat, value))
                                    applyNewColor(c.toLong() and 0xFFFFFFFFL)
                                },
                                valueRange = 0f..360f
                            )

                            Text("Saturation", style = MaterialTheme.typography.labelMedium)
                            Slider(
                                value = sat,
                                onValueChange = {
                                    sat = it
                                    val c = AndroidColor.HSVToColor(floatArrayOf(hue, sat, value))
                                    applyNewColor(c.toLong() and 0xFFFFFFFFL)
                                },
                                valueRange = 0f..1f
                            )

                            Text("Brightness", style = MaterialTheme.typography.labelMedium)
                            Slider(
                                value = value,
                                onValueChange = {
                                    value = it
                                    val c = AndroidColor.HSVToColor(floatArrayOf(hue, sat, value))
                                    applyNewColor(c.toLong() and 0xFFFFFFFFL)
                                },
                                valueRange = 0.08f..1f
                            )

                            Spacer(Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = hexInput,
                                    onValueChange = {
                                        hexInput = it.uppercase()
                                        hexError = null
                                    },
                                    label = { Text("Hex Color (#RRGGBB)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("hex_color_input")
                                )
                                Button(
                                    onClick = {
                                        val cleaned = hexInput.trim().removePrefix("#")
                                        if (cleaned.length == 6 && cleaned.all { it in '0'..'9' || it in 'A'..'F' }) {
                                            val parsed = 0xFF000000L or cleaned.toLong(16)
                                            applyNewColor(parsed)
                                            hexError = null
                                        } else {
                                            hexError = "Enter 6 hex digits (e.g. #E85D9A)"
                                        }
                                    },
                                    modifier = Modifier.testTag("apply_hex_btn")
                                ) {
                                    Text("Set")
                                }
                            }
                            hexError?.let {
                                Spacer(Modifier.height(4.dp))
                                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                else -> {
                    val swatches = GarmentColorPalettes.families.find { it.first == selectedFamilyTab }?.second
                        ?: GarmentColorPalettes.families.first().second
                    item {
                        AureliaCard {
                            Text("$selectedFamilyTab Shades", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                swatches.forEach { swatch ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .width(74.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { applyNewColor(swatch.hex) }
                                            .padding(4.dp)
                                            .testTag("swatch_${swatch.name.lowercase().replace(" ", "_")}")
                                    ) {
                                        val isSel = (swatch.hex and 0xFFFFFFL) == (activeColorHex and 0xFFFFFFL)
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(Color(swatch.hex))
                                                .border(
                                                    width = if (isSel) 3.dp else 1.dp,
                                                    color = if (isSel) MaterialTheme.colorScheme.primary else palette.cardBorder,
                                                    shape = CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isSel) {
                                                val iconTint = if (Color(swatch.hex).toArgb().let {
                                                        AndroidColor.red(it) * 0.299 + AndroidColor.green(it) * 0.587 + AndroidColor.blue(it) * 0.114
                                                    } > 165
                                                ) Color(0xFF2D1622) else Color.White
                                                Icon(Icons.Default.Check, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = swatch.name,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1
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

@Composable
private fun ColorDotOption(
    hex: Long,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    val palette = LocalAureliaPalette.current
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(Color(hex))
            .border(
                width = if (selected) 3.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else palette.cardBorder,
                shape = CircleShape
            )
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            val lum = (Color(hex).red * 0.299f + Color(hex).green * 0.587f + Color(hex).blue * 0.114f)
            Icon(
                Icons.Default.Check,
                contentDescription = null,
                tint = if (lum > 0.65f) Color(0xFF2D1622) else Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
