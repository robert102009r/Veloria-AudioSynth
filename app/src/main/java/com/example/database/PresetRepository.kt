package com.example.database

import kotlinx.coroutines.flow.Flow

class PresetRepository(private val presetDao: PresetDao) {
    val allPresets: Flow<List<Preset>> = presetDao.getAllPresets()

    suspend fun insertPreset(preset: Preset) {
        presetDao.insertPreset(preset)
    }

    suspend fun deletePreset(preset: Preset) {
        presetDao.deletePreset(preset)
    }

    suspend fun getCount(): Int {
        return presetDao.getCount()
    }
}
