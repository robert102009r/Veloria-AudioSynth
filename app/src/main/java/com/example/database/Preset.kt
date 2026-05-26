package com.example.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "presets")
data class Preset(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val resolution: Int,
    val baseFreq: Float,
    val maxFreq: Float,
    val durationPerRow: Float,
    val waveType: String, // SINE, TRIANGLE, SQUARE, SAWTOOTH
    val coeffX1: Float,
    val coeffY1: Float,
    val coeffX2: Float,
    val coeffY2: Float,
    val noiseIntensity: Float,
    val isDefault: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Dao
interface PresetDao {
    @Query("SELECT * FROM presets ORDER BY isDefault DESC, timestamp DESC")
    fun getAllPresets(): Flow<List<Preset>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPreset(preset: Preset)

    @Delete
    suspend fun deletePreset(preset: Preset)

    @Query("SELECT COUNT(*) FROM presets")
    suspend fun getCount(): Int
}
