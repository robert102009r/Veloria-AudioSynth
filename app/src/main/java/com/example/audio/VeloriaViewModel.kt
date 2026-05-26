package com.example.audio

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.database.AppDatabase
import com.example.database.Preset
import com.example.database.PresetRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

class VeloriaViewModel(
    application: Application,
    private val repository: PresetRepository
) : AndroidViewModel(application) {

    // --- State flows ---
    private val _resolution = MutableStateFlow(50)
    val resolution: StateFlow<Int> = _resolution.asStateFlow()

    private val _baseFreq = MutableStateFlow(110f)
    val baseFreq: StateFlow<Float> = _baseFreq.asStateFlow()

    private val _maxFreq = MutableStateFlow(660f)
    val maxFreq: StateFlow<Float> = _maxFreq.asStateFlow()

    private val _durationPerRow = MutableStateFlow(0.15f)
    val durationPerRow: StateFlow<Float> = _durationPerRow.asStateFlow()

    private val _waveType = MutableStateFlow("SINE") // SINE, TRIANGLE, SQUARE, SAWTOOTH
    val waveType: StateFlow<String> = _waveType.asStateFlow()

    private val _coeffX1 = MutableStateFlow(1.0f)
    val coeffX1: StateFlow<Float> = _coeffX1.asStateFlow()

    private val _coeffY1 = MutableStateFlow(1.0f)
    val coeffY1: StateFlow<Float> = _coeffY1.asStateFlow()

    private val _coeffX2 = MutableStateFlow(0.5f)
    val coeffX2: StateFlow<Float> = _coeffX2.asStateFlow()

    private val _coeffY2 = MutableStateFlow(1.5f)
    val coeffY2: StateFlow<Float> = _coeffY2.asStateFlow()

    private val _noiseIntensity = MutableStateFlow(0.0f)
    val noiseIntensity: StateFlow<Float> = _noiseIntensity.asStateFlow()

    private val _seed = MutableStateFlow(42L)
    val seed: StateFlow<Long> = _seed.asStateFlow()

    // 2D matrix structure
    private val _densityMatrix = MutableStateFlow<Array<FloatArray>>(emptyArray())
    val densityMatrix: StateFlow<Array<FloatArray>> = _densityMatrix.asStateFlow()

    // Active playing state bindings
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _playingRowIndex = MutableStateFlow(-1)
    val playingRowIndex: StateFlow<Int> = _playingRowIndex.asStateFlow()

    private val _oscilloscopeWave = MutableStateFlow(FloatArray(512))
    val oscilloscopeWave: StateFlow<FloatArray> = _oscilloscopeWave.asStateFlow()

    // Active loaded custom preset
    private val _selectedPresetId = MutableStateFlow<Int?>(null)
    val selectedPresetId: StateFlow<Int?> = _selectedPresetId.asStateFlow()

    // Room persistence bindings
    val presets: StateFlow<List<Preset>> = repository.allPresets
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val synthesizer = VeloriaSynthesizer(
        onRowPlaying = { row ->
            _playingRowIndex.value = row
        },
        onBufferSynthesized = { wave ->
            _oscilloscopeWave.value = wave
        }
    )

    init {
        // Build initial matrix
        regenerateMatrix()
        // Synchronize initial synthesizer state
        syncSynthesizer()

        // Populate mock/default presets in Room if table is empty
        viewModelScope.launch {
            if (repository.getCount() == 0) {
                insertDefaultPresets()
            }
        }
    }

    private fun regenerateMatrix() {
        val matrix = VeloriaSimulation.generateDensityMatrix(
            resolution = _resolution.value,
            coeffX1 = _coeffX1.value,
            coeffY1 = _coeffY1.value,
            coeffX2 = _coeffX2.value,
            coeffY2 = _coeffY2.value,
            noiseIntensity = _noiseIntensity.value,
            seed = _seed.value
        )
        _densityMatrix.value = matrix

        // If playing, start/restart is handled dynamically. The audio synthesis reads the
        // matrix reference. If matrix dimension changes, we might need to restart.
        if (isPlaying.value) {
            synthesizer.stopPlayback()
            synthesizer.startPlayback(_densityMatrix.value, _playingRowIndex.value.coerceAtLeast(0) % _resolution.value)
        }
    }

    private fun syncSynthesizer() {
        synthesizer.baseFreq = _baseFreq.value
        synthesizer.maxFreq = _maxFreq.value
        synthesizer.durationPerRow = _durationPerRow.value
        synthesizer.waveType = _waveType.value
    }

    fun togglePlayback() {
        if (_isPlaying.value) {
            synthesizer.stopPlayback()
            _isPlaying.value = false
            _playingRowIndex.value = -1
            _oscilloscopeWave.value = FloatArray(512)
        } else {
            _isPlaying.value = true
            syncSynthesizer()
            synthesizer.startPlayback(_densityMatrix.value, 0)
        }
    }

    fun stopPlayback() {
        if (_isPlaying.value) {
            synthesizer.stopPlayback()
            _isPlaying.value = false
            _playingRowIndex.value = -1
            _oscilloscopeWave.value = FloatArray(512)
        }
    }

    override fun onCleared() {
        super.onCleared()
        synthesizer.stopPlayback()
    }

    // --- State setters that trigger real-time updates ---

    fun updateResolution(newVal: Int) {
        val safeVal = newVal.coerceIn(20, 100)
        _resolution.value = safeVal
        _selectedPresetId.value = null
        regenerateMatrix()
    }

    fun updateFreqRange(base: Float, max: Float) {
        _baseFreq.value = base
        _maxFreq.value = max
        _selectedPresetId.value = null
        syncSynthesizer()
    }

    fun updateDurationPerRow(duration: Float) {
        _durationPerRow.value = duration.coerceIn(0.05f, 0.5f)
        _selectedPresetId.value = null
        syncSynthesizer()
    }

    fun updateWaveType(type: String) {
        _waveType.value = type
        _selectedPresetId.value = null
        syncSynthesizer()
    }

    fun updateFormulaCoefficients(cx1: Float, cy1: Float, cx2: Float, cy2: Float) {
        _coeffX1.value = cx1
        _coeffY1.value = cy1
        _coeffX2.value = cx2
        _coeffY2.value = cy2
        _selectedPresetId.value = null
        regenerateMatrix()
    }

    fun updateNoiseIntensity(noise: Float) {
        _noiseIntensity.value = noise.coerceIn(0f, 0.5f)
        _selectedPresetId.value = null
        regenerateMatrix()
    }

    fun rollSeed() {
        _seed.value = Random.nextLong(1000)
        _selectedPresetId.value = null
        regenerateMatrix()
    }

    fun loadPreset(preset: Preset) {
        _selectedPresetId.value = preset.id

        // Store parameter updates
        _resolution.value = preset.resolution
        _baseFreq.value = preset.baseFreq
        _maxFreq.value = preset.maxFreq
        _durationPerRow.value = preset.durationPerRow
        _waveType.value = preset.waveType
        _coeffX1.value = preset.coeffX1
        _coeffY1.value = preset.coeffY1
        _coeffX2.value = preset.coeffX2
        _coeffY2.value = preset.coeffY2
        _noiseIntensity.value = preset.noiseIntensity

        // Settle synthesizer configuration state
        syncSynthesizer()
        // Regenerate simulated density grid
        regenerateMatrix()
    }

    fun savePreset(name: String) {
        viewModelScope.launch {
            val p = Preset(
                name = name.takeIf { it.isNotBlank() } ?: "Custom Preset",
                resolution = _resolution.value,
                baseFreq = _baseFreq.value,
                maxFreq = _maxFreq.value,
                durationPerRow = _durationPerRow.value,
                waveType = _waveType.value,
                coeffX1 = _coeffX1.value,
                coeffY1 = _coeffY1.value,
                coeffX2 = _coeffX2.value,
                coeffY2 = _coeffY2.value,
                noiseIntensity = _noiseIntensity.value,
                isDefault = false
            )
            repository.insertPreset(p)
        }
    }

    fun deletePreset(preset: Preset) {
        if (_selectedPresetId.value == preset.id) {
            _selectedPresetId.value = null
        }
        viewModelScope.launch {
            repository.deletePreset(preset)
        }
    }

    private suspend fun insertDefaultPresets() {
        // 1. Classic Veloria
        repository.insertPreset(
            Preset(
                name = "Classic Veloria",
                resolution = 50,
                baseFreq = 110f,
                maxFreq = 660f,
                durationPerRow = 0.15f,
                waveType = "SINE",
                coeffX1 = 1.0f,
                coeffY1 = 1.0f,
                coeffX2 = 0.5f,
                coeffY2 = 1.5f,
                noiseIntensity = 0.0f,
                isDefault = true
            )
        )

        // 2. Cosmic Resonance
        repository.insertPreset(
            Preset(
                name = "Cosmic Resonance",
                resolution = 60,
                baseFreq = 80f,
                maxFreq = 880f,
                durationPerRow = 0.20f,
                waveType = "SINE",
                coeffX1 = 2.0f,
                coeffY1 = 0.5f,
                coeffX2 = 1.5f,
                coeffY2 = 2.5f,
                noiseIntensity = 0.02f,
                isDefault = true
            )
        )

        // 3. Electric Nebula
        repository.insertPreset(
            Preset(
                name = "Electric Nebula",
                resolution = 55,
                baseFreq = 150f,
                maxFreq = 1100f,
                durationPerRow = 0.10f,
                waveType = "SAWTOOTH",
                coeffX1 = 1.2f,
                coeffY1 = 2.0f,
                coeffX2 = 0.6f,
                coeffY2 = 0.8f,
                noiseIntensity = 0.08f,
                isDefault = true
            )
        )

        // 4. Sub-Harmonic Abyss
        repository.insertPreset(
            Preset(
                name = "Sub-Harmonic Abyss",
                resolution = 40,
                baseFreq = 55f,
                maxFreq = 220f,
                durationPerRow = 0.25f,
                waveType = "TRIANGLE",
                coeffX1 = 0.5f,
                coeffY1 = 0.5f,
                coeffX2 = 0.2f,
                coeffY2 = 0.3f,
                noiseIntensity = 0.0f,
                isDefault = true
            )
        )
    }

    // ViewModel factory instance generator
    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(VeloriaViewModel::class.java)) {
                val db = AppDatabase.getDatabase(application)
                val repo = PresetRepository(db.presetDao())
                return VeloriaViewModel(application, repo) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
