package com.libanon4k.tv.data.db

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

/** قائمة تشغيل محفوظة محلياً */
@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String, // M3U_URL | M3U_FILE | XTREAM
    val url: String = "",
    val username: String = "",
    val password: String = "",
    val epgUrl: String = "",
    val addedAt: Long = System.currentTimeMillis(),
)

/** قناة / فيلم / مسلسل مفضّل */
@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val itemId: String,
    val itemType: String, // LIVE | MOVIE | SERIES
    val title: String,
    val posterUrl: String = "",
    val streamUrl: String = "",
    val addedAt: Long = System.currentTimeMillis(),
)

/** متابعة المشاهدة — يحفظ موضع التوقف بالمللي ثانية */
@Entity(tableName = "continue_watching")
data class ContinueWatchingEntity(
    @PrimaryKey val itemId: String,
    val itemType: String,
    val title: String,
    val posterUrl: String = "",
    val streamUrl: String,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val updatedAt: Long = System.currentTimeMillis(),
)

/** تصنيف مقفل برمز PIN */
@Entity(tableName = "locked_categories")
data class LockedCategoryEntity(
    @PrimaryKey val categoryId: String,
    val categoryName: String,
)

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists ORDER BY addedAt DESC")
    suspend fun getAll(): List<PlaylistEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: PlaylistEntity): Long

    @Delete
    suspend fun delete(item: PlaylistEntity)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorites ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<FavoriteEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE itemId = :id)")
    suspend fun exists(id: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE itemId = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM favorites")
    suspend fun deleteAll()
}

@Dao
interface ContinueWatchingDao {
    @Query("SELECT * FROM continue_watching ORDER BY updatedAt DESC LIMIT 20")
    fun observeAll(): Flow<List<ContinueWatchingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ContinueWatchingEntity)

    @Query("SELECT * FROM continue_watching WHERE itemId = :id")
    suspend fun getById(id: String): ContinueWatchingEntity?

    @Query("DELETE FROM continue_watching WHERE itemId = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM continue_watching")
    suspend fun deleteAll()
}

@Dao
interface LockedCategoryDao {
    @Query("SELECT * FROM locked_categories")
    fun observeAll(): Flow<List<LockedCategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: LockedCategoryEntity)

    @Query("DELETE FROM locked_categories WHERE categoryId = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT EXISTS(SELECT 1 FROM locked_categories WHERE categoryId = :id)")
    suspend fun exists(id: String): Boolean
}

@Database(
    entities = [PlaylistEntity::class, FavoriteEntity::class, ContinueWatchingEntity::class, LockedCategoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun playlistDao(): PlaylistDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun continueWatchingDao(): ContinueWatchingDao
    abstract fun lockedCategoryDao(): LockedCategoryDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        fun get(context: Context): AppDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "libanon4k.db",
            ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
        }
    }
}
