package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val displayName: String = "",
    val photoUri: String = "",
    val bioNote: String = "",
    val age: String = ""
)

@Serializable
@Entity(
    tableName = "reminders",
    indices = [Index("triggerAtMillis"), Index("sourceModule"), Index("status")]
)
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val triggerAtMillis: Long,
    val repeatRule: String = "NONE", // NONE, DAILY, WEEKLY, MONTHLY, YEARLY
    val sourceModule: String = "CUSTOM", // HEALTH, EXERCISE, NUTRITION, WALLET, CALENDAR, TASKS, CARE, CUSTOM
    val sourceId: Long? = null,
    val status: String = "UPCOMING", // UPCOMING, COMPLETED, MISSED, SNOOZED, DISMISSED
    val priority: String = "MEDIUM", // LOW, MEDIUM, HIGH
    val isEnabled: Boolean = true,
    val snoozeCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "tasks",
    indices = [Index("dueMillis"), Index("status"), Index("category")]
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val category: String = "Personal",
    val priority: String = "MEDIUM", // LOW, MEDIUM, HIGH
    val dueMillis: Long,
    val status: String = "PENDING", // PENDING, COMPLETED, OVERDUE, CANCELLED
    val repeatRule: String = "NONE",
    val subtasksJson: String = "[]", // JSON list of SubtaskItem
    val attachmentUri: String = "",
    val sourceModule: String = "",
    val sourceId: Long? = null,
    val reminderId: Long? = null,
    val completedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
data class SubtaskItem(
    val id: String,
    val title: String,
    val isDone: Boolean = false
)

@Serializable
@Entity(
    tableName = "calendar_events",
    indices = [Index("dateMillis"), Index("category")]
)
data class CalendarEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val dateMillis: Long,
    val startHour: Int = 9,
    val startMinute: Int = 0,
    val endHour: Int = 10,
    val endMinute: Int = 0,
    val isAllDay: Boolean = false,
    val category: String = "Personal", // Birthday, Anniversary, Appointment, Travel, Special, Personal
    val colorHex: Long = 0xFFE05297,
    val imageUri: String = "",
    val notes: String = "",
    val isYearlyRecurring: Boolean = false,
    val linkedTaskId: Long? = null,
    val reminderId: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "calendar_day_stickers")
data class CalendarDayStickerEntity(
    @PrimaryKey val dayKey: String,
    val stickerId: String
)

@Serializable
@Entity(
    tableName = "menstrual_cycles",
    indices = [Index("startDateMillis")]
)
data class MenstrualCycleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startDateMillis: Long,
    val endDateMillis: Long? = null,
    val cycleLengthDays: Int = 28,
    val periodDurationDays: Int = 5,
    val flowLevel: String = "MEDIUM", // LIGHT, MEDIUM, HEAVY
    val painLevel: Int = 2, // 0..5
    val mood: String = "Calm",
    val symptomsCsv: String = "",
    val notes: String = ""
)

@Serializable
@Entity(
    tableName = "health_logs",
    indices = [Index("dayKey")]
)
data class HealthLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dayKey: String,
    val symptomsCsv: String = "",
    val mood: String = "Balanced",
    val painLevel: Int = 0,
    val sleepQuality: String = "Good",
    val sleepHours: Float = 7.5f,
    val weightKg: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "health_care_items")
data class HealthCareItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // HYGIENE, MEDICINE, APPOINTMENT, GOAL
    val title: String,
    val scheduleText: String = "",
    val dateMillis: Long = System.currentTimeMillis(),
    val notes: String = "",
    val isCompleted: Boolean = false,
    val reminderId: Long? = null
)

@Serializable
@Entity(tableName = "exercise_items")
data class ExerciseItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String = "Daily Workout",
    val description: String = "",
    val durationMinutes: Int = 20,
    val sets: Int = 3,
    val reps: Int = 12,
    val restSeconds: Int = 45,
    val difficulty: String = "Moderate",
    val scheduledDaysCsv: String = "Mon,Wed,Fri",
    val notes: String = "",
    val mediaUrisJson: String = "[]", // JSON list of MediaAttachmentRef
    val completedCount: Int = 0,
    val streakDays: Int = 0,
    val lastCompletedMillis: Long? = null,
    val reminderId: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
data class MediaAttachmentRef(
    val uri: String,
    val displayName: String,
    val mimeType: String
)

@Serializable
@Entity(
    tableName = "meals",
    indices = [Index("dayKey"), Index("category")]
)
data class MealEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String = "Breakfast", // Breakfast, Morning Snacks, Lunch, Evening Snacks, Dinner, Custom
    val foodItems: String,
    val quantity: String = "",
    val portionNotes: String = "",
    val scheduledHour: Int = 8,
    val scheduledMinute: Int = 0,
    val dayKey: String,
    val chartName: String = "Daily Food Chart",
    val notes: String = "",
    val mediaUrisJson: String = "[]",
    val isCompleted: Boolean = false,
    val isFavorite: Boolean = false,
    val reminderId: Long? = null
)

@Serializable
@Entity(tableName = "water_logs")
data class WaterLogEntity(
    @PrimaryKey val dayKey: String,
    val consumedMl: Int = 0,
    val goalMl: Int = 2000,
    val unit: String = "ml" // ml, glass, oz
)

@Serializable
@Entity(
    tableName = "wallet_transactions",
    indices = [Index("dateMillis"), Index("category"), Index("isIncome")]
)
data class WalletTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amountString: String, // BigDecimal string for exact money precision
    val isIncome: Boolean,
    val category: String,
    val dateMillis: Long,
    val paymentMethod: String = "Cash",
    val notes: String = "",
    val receiptUri: String = "",
    val isRecurring: Boolean = false,
    val recurringInterval: String = "NONE", // NONE, WEEKLY, MONTHLY
    val isProjected: Boolean = false,
    val reminderId: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "budgets",
    indices = [Index("monthKey")]
)
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String, // "TOTAL" for monthly budget or specific expense category
    val limitAmountString: String,
    val monthKey: String
)

@Serializable
@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val targetAmountString: String,
    val savedAmountString: String = "0.00",
    val deadlineMillis: Long? = null,
    val notes: String = ""
)

@Serializable
@Entity(tableName = "memory_albums")
data class MemoryAlbumEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val occasion: String = "Personal Memories",
    val coverUri: String = "",
    val isDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "memories",
    foreignKeys = [
        ForeignKey(
            entity = MemoryAlbumEntity::class,
            parentColumns = ["id"],
            childColumns = ["albumId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("albumId"), Index("dateMillis")]
)
data class MemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val albumId: Long,
    val title: String,
    val description: String = "",
    val dateMillis: Long,
    val occasion: String = "Special Moments",
    val locationText: String = "",
    val mediaUrisJson: String = "[]",
    val tagsCsv: String = "",
    val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "personal_folders")
data class PersonalFolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String = "Category",
    val description: String = "",
    val coverUri: String = "",
    val iconName: String = "FOLDER",
    val colorHex: Long = 0xFF9C6ADE,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "personal_notes",
    foreignKeys = [
        ForeignKey(
            entity = PersonalFolderEntity::class,
            parentColumns = ["id"],
            childColumns = ["folderId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("folderId")]
)
data class PersonalNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val folderId: Long,
    val title: String,
    val content: String,
    val tagsCsv: String = "",
    val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "personal_files",
    foreignKeys = [
        ForeignKey(
            entity = PersonalFolderEntity::class,
            parentColumns = ["id"],
            childColumns = ["folderId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("folderId"), Index("isTrashed")]
)
data class PersonalFileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val folderId: Long,
    val displayName: String,
    val localPath: String,
    val mimeType: String,
    val sizeBytes: Long = 0L,
    val isFavorite: Boolean = false,
    val isTrashed: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val lastOpenedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "voice_recordings",
    indices = [Index("folderId")]
)
data class VoiceRecordingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val folderId: Long? = null,
    val title: String,
    val localPath: String,
    val durationMs: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "wardrobe_collections")
data class WardrobeCollectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val coverUri: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val lastModifiedMillis: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "fashion_items")
data class FashionItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val collectionId: Long? = null,
    val name: String,
    val category: String, // Shirts, T-shirts, Tops, Pants, Jeans, Skirts, Dresses, Hijabs, Scarves, Shoes, Bags, Jewellery, Accessories
    val color: String = "Pastel Pink",
    val size: String = "M",
    val season: String = "All Season",
    val imageUri: String = "",
    val swatchHex: Long = 0xFFF4B6C2,
    val description: String = "",
    val notes: String = "",
    val isFavorite: Boolean = false,
    val isAvailable: Boolean = true,
    val wearCount: Int = 0,
    val lastWornAt: Long? = null,
    val sourceLabel: String = "Wardrobe"
)

@Serializable
data class GarmentSlotSelection(
    val slot: String, // UPPER, LOWER, SHOES, ACCESSORY
    val catalogDesignId: String = "",
    val wardrobeItemId: Long? = null,
    val name: String,
    val category: String,
    val silhouette: String = "CLASSIC_SHIRT",
    val neckline: String = "COLLAR",
    val sleeveStyle: String = "LONG",
    val hemStyle: String = "STRAIGHT",
    val pattern: String = "SOLID",
    val detailStyle: String = "BUTTONS",
    val imageUri: String = "",
    val customColorHex: Long = 0xFFF4B6C2,
    val originalColorHex: Long = 0xFFF4B6C2,
    val trimColorHex: Long = 0xFF3E1F2E
)

@Serializable
@Entity(tableName = "outfit_projects")
data class OutfitProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val occasion: String = "Casual",
    val dateMillis: Long = System.currentTimeMillis(),
    val notes: String = "",
    val itemIdsJson: String = "[]",
    val slotsJson: String = "[]",
    val previewImagePath: String = "",
    val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val lastModifiedMillis: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "saved_travel_places")
data class SavedTravelPlaceEntity(
    @PrimaryKey val destinationId: String,
    val name: String,
    val country: String,
    val moodId: String,
    val isBangladesh: Boolean,
    val savedAtMillis: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "travel_plans",
    indices = [Index("startDateMillis"), Index("priority")]
)
data class TravelPlanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val planName: String,
    val destinationName: String,
    val country: String = "",
    val destinationType: String = "Beach",
    val description: String = "",
    val startDateMillis: Long = System.currentTimeMillis(),
    val endDateMillis: Long = System.currentTimeMillis(),
    val priority: String = "MEDIUM", // LOW, MEDIUM, HIGH
    val estimatedBudget: String = "",
    val travelersCount: Int = 1,
    val accommodationDetails: String = "",
    val transportationDetails: String = "",
    val placesToVisitJson: String = "[]",
    val personalNotes: String = "",
    val coverImagePath: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "trusted_contacts")
data class TrustedContactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String,
    val relationship: String = "Family",
    val priority: Int = 1,
    val notes: String = ""
)

@Serializable
@Entity(tableName = "safe_journeys")
data class SafeJourneyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val destination: String,
    val expectedArrivalMillis: Long,
    val startedAtMillis: Long = System.currentTimeMillis(),
    val status: String = "ACTIVE", // ACTIVE, CHECKED_IN, COMPLETED, CANCELLED, MISSED_CHECKIN
    val lastCheckInMillis: Long? = null,
    val notes: String = ""
)

@Serializable
@Entity(tableName = "sos_logs")
data class SosLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMillis: Long = System.currentTimeMillis(),
    val latitude: Double? = null,
    val longitude: Double? = null,
    val accuracyMeters: Float? = null,
    val messageText: String,
    val isTestMode: Boolean = false,
    val statusNote: String = ""
)
