package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.ui.components.AureliaCard
import com.example.ui.components.AureliaTopBar
import com.example.ui.navigation.*
import com.example.ui.theme.LocalAureliaStrings
import com.example.ui.viewmodel.AureliaViewModel

private data class ExploreEntry(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val route: Any
)

@Composable
fun ExploreScreen(
    vm: AureliaViewModel,
    onNavigate: (Any) -> Unit
) {
    val s = LocalAureliaStrings.current
    val fashionCount by vm.fashionItems.collectAsState()
    val cycleCount by vm.cycles.collectAsState()
    val exerciseCount by vm.exercises.collectAsState()
    val mealCount by vm.meals.collectAsState()
    val txCount by vm.transactions.collectAsState()
    val memCount by vm.memories.collectAsState()
    val fileCount by vm.personalFiles.collectAsState()
    val savedTravel by vm.savedTravelPlaces.collectAsState()

    val entries = listOf(
        ExploreEntry(s.styleStudio, "${fashionCount.size} wardrobe items • Outfit Studio", Icons.Default.Checkroom, StyleStudioRoute),
        ExploreEntry(s.travelSuggestions, "${savedTravel.size} saved • Mood & Search Guide", Icons.Default.FlightTakeoff, TravelRoute),
        ExploreEntry(s.healthCare, "${cycleCount.size} cycle logs • Private Wellness", Icons.Default.Favorite, HealthCareRoute),
        ExploreEntry(s.exercise, "${exerciseCount.size} workouts • Timer & Media", Icons.Default.FitnessCenter, ExerciseRoute),
        ExploreEntry(s.nutrition, "${mealCount.size} meals • Water & Shopping List", Icons.Default.Restaurant, NutritionRoute),
        ExploreEntry(s.wallet, "${txCount.size} transactions • Budgets & Goals", Icons.Default.AccountBalanceWallet, WalletRoute),
        ExploreEntry(s.memory, "${memCount.size} memories • Scrapbook Albums", Icons.Default.PhotoLibrary, MemoryRoute),
        ExploreEntry(s.personalSpace, "${fileCount.count { !it.isTrashed }} files • Notes & Voice Recorder", Icons.Default.FolderSpecial, PersonalSpaceRoute),
        ExploreEntry(s.backupRestore, "Export JSON • Validate & Restore", Icons.Default.Backup, BackupRestoreRoute),
        ExploreEntry(s.profile, "Local Display Name & Photo", Icons.Default.AccountCircle, ProfileRoute),
        ExploreEntry(s.settings, "Reminders, Themes, Bangla/English & Storage", Icons.Default.Settings, SettingsRoute)
    )

    Column(modifier = Modifier.fillMaxSize()) {
        AureliaTopBar(title = s.allModules, subtitle = s.offlinePrivateBadge)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(entries) { entry ->
                AureliaCard(onClick = { onNavigate(entry.route) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(entry.icon, contentDescription = entry.title, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.title, style = MaterialTheme.typography.titleMedium)
                            Text(entry.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null)
                    }
                }
            }
        }
    }
}
