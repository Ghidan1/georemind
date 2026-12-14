package com.ahmed.georemind.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** When a place should notify. Stored as its [name]. */
enum class TriggerType { ENTER, EXIT, BOTH }

/** Simple place icon categories (drawn as emoji-free glyphs in the UI). */
enum class PlaceIcon { SHOP, PHARMACY, HOME, WORK, OTHER }

@Entity(tableName = "places")
data class Place(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val radiusMeters: Float = 250f,
    val triggerType: String = TriggerType.ENTER.name,
    val isActive: Boolean = true,
    val iconType: String = PlaceIcon.SHOP.name,
    /** True: stays active after firing. False: one-shot, deactivates after trigger. */
    val recurring: Boolean = true,
    /** Epoch millis of the last notification shown for this place (cooldown). */
    val lastNotifiedAt: Long = 0L,
    /** Epoch millis of the last ENTER notification (passing-by filter). */
    val lastEnterNotifiedAt: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
) {
    val trigger: TriggerType
        get() = runCatching { TriggerType.valueOf(triggerType) }.getOrDefault(TriggerType.ENTER)
    val icon: PlaceIcon
        get() = runCatching { PlaceIcon.valueOf(iconType) }.getOrDefault(PlaceIcon.OTHER)
}

@Entity(
    tableName = "reminder_items",
    foreignKeys = [
        ForeignKey(
            entity = Place::class,
            parentColumns = ["id"],
            childColumns = ["placeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("placeId")]
)
data class ReminderItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val placeId: Long,
    val text: String,
    val isDone: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

data class PlaceWithCounts(
    val place: Place,
    val pendingCount: Int,
    val firstPendingText: String?
)

@Dao
interface PlaceDao {
    @Query("SELECT * FROM places ORDER BY createdAt DESC")
    fun observePlaces(): Flow<List<Place>>

    @Query("SELECT * FROM places WHERE isActive = 1")
    suspend fun activePlaces(): List<Place>

    @Query("SELECT * FROM places WHERE id = :id")
    suspend fun placeById(id: Long): Place?

    @Query("SELECT * FROM places WHERE id = :id")
    fun observePlace(id: Long): Flow<Place?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(place: Place): Long

    @Update
    suspend fun update(place: Place)

    @Delete
    suspend fun delete(place: Place)

    @Query("UPDATE places SET isActive = :active WHERE id = :id")
    suspend fun setActive(id: Long, active: Boolean)

    @Query("UPDATE places SET lastNotifiedAt = :at WHERE id = :id")
    suspend fun setLastNotified(id: Long, at: Long)

    @Query("UPDATE places SET lastNotifiedAt = :at, lastEnterNotifiedAt = :at WHERE id = :id")
    suspend fun setLastEnterNotified(id: Long, at: Long)
}

@Dao
interface ReminderItemDao {
    @Query("SELECT * FROM reminder_items WHERE placeId = :placeId ORDER BY isDone ASC, createdAt ASC")
    fun observeItems(placeId: Long): Flow<List<ReminderItem>>

    @Query("SELECT * FROM reminder_items WHERE placeId = :placeId AND isDone = 0 ORDER BY createdAt ASC")
    suspend fun pendingItems(placeId: Long): List<ReminderItem>

    @Query("SELECT * FROM reminder_items WHERE isDone = 0 ORDER BY createdAt ASC")
    fun observeAllPending(): Flow<List<ReminderItem>>

    @Insert
    suspend fun insert(item: ReminderItem): Long

    @Update
    suspend fun update(item: ReminderItem)

    @Delete
    suspend fun delete(item: ReminderItem)

    @Query("UPDATE reminder_items SET isDone = 1 WHERE placeId = :placeId AND isDone = 0")
    suspend fun markAllDone(placeId: Long)
}

@Database(entities = [Place::class, ReminderItem::class], version = 2, exportSchema = false)
abstract class GeoDatabase : RoomDatabase() {
    abstract fun placeDao(): PlaceDao
    abstract fun itemDao(): ReminderItemDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE places ADD COLUMN recurring INTEGER NOT NULL DEFAULT 1"
                )
            }
        }

        @Volatile private var instance: GeoDatabase? = null

        fun get(context: Context): GeoDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    GeoDatabase::class.java,
                    "georemind.db"
                ).addMigrations(MIGRATION_1_2).build().also { instance = it }
            }
    }
}
