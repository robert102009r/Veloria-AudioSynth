package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.VeloriaViewModel
import com.example.database.Preset
import com.example.ui.theme.MyApplicationTheme
import kotlin.math.abs

class MainActivity : ComponentActivity() {
    private val viewModel: VeloriaViewModel by viewModels {
        VeloriaViewModel.Factory(application)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                VeloriaSonifierScreen(viewModel = viewModel)
            }
        }
    }

    override fun onPause() {
        super.onPause()
        // Gracefully pause synthesis output when app goes out of focus
        viewModel.stopPlayback()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VeloriaSonifierScreen(viewModel: VeloriaViewModel) {
    // Collect simulated matrix & audio states
    val matrix by viewModel.densityMatrix.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val playingRowIndex by viewModel.playingRowIndex.collectAsState()
    val csvWave by viewModel.oscilloscopeWave.collectAsState()

    // Parameter states from ViewModel
    val resolution by viewModel.resolution.collectAsState()
    val baseFreq by viewModel.baseFreq.collectAsState()
    val maxFreq by viewModel.maxFreq.collectAsState()
    val durationPerRow by viewModel.durationPerRow.collectAsState()
    val waveType by viewModel.waveType.collectAsState()
    val noiseIntensity by viewModel.noiseIntensity.collectAsState()
    val seed by viewModel.seed.collectAsState()

    // Formula states
    val cx1 by viewModel.coeffX1.collectAsState()
    val cy1 by viewModel.coeffY1.collectAsState()
    val cx2 by viewModel.coeffX2.collectAsState()
    val cy2 by viewModel.coeffY2.collectAsState()

    // Database state presets
    val presetList by viewModel.presets.collectAsState()
    val selectedPresetId by viewModel.selectedPresetId.collectAsState()

    // UI overlays & Dialog triggers
    var showInfoDialog by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var presetNameInput by remember { mutableStateOf("") }

    // Sophisticated Dark Color Palette
    val deepSpaceBg = Color(0xFF1A1C1E)      // Dark coal background
    val obsidianSurface = Color(0xFF2B2930)  // Deep muted warm dark surface
    val neonCyan = Color(0xFFD0BCFF)         // Sophisticated primary lavender
    val neonMagenta = Color(0xFF381E72)      // Deep complementary primary dark indigo
    val neonAmber = Color(0xFFCCC2DC)        // Elegant secondary tone
    val mutedPurple = Color(0xFF49454F)      // Refined dark contrast border/inactive color

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Veloria Studio",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = FontFamily.SansSerif,
                            color = Color(0xFFE2E2E6),
                            letterSpacing = (-0.5).sp
                        )
                        Text(
                            text = "45 THz Signal Interference Simulation",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.SansSerif,
                            color = neonCyan.copy(alpha = 0.7f)
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showInfoDialog = true },
                        modifier = Modifier.testTag("info_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Show Science Information",
                            tint = neonCyan
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = deepSpaceBg,
                    titleContentColor = Color.White
                )
            )
        },
        containerColor = deepSpaceBg
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(deepSpaceBg)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            
            // --- DECK 1: THE VISUAL SCREEN (Matrix & Oscilloscope Side-by-Side or Stacked) ---
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                colors = CardDefaults.cardColors(containerColor = obsidianSurface),
                shape = RoundedCornerShape(24.dp),
                border = borderBrush()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "QUANTUM DENSITY SPECTRUM",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = Color(0xFFE2E2E6),
                        modifier = Modifier
                            .align(Alignment.Start)
                            .padding(bottom = 12.dp)
                    )

                    // Spatial Matrix Rendering Frame with Sophisticated Depth Layering
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.2f)
                            .clip(RoundedCornerShape(16.dp))
                            .drawBehind {
                                // Draw linear base background gradient
                                drawRect(
                                    brush = Brush.linearGradient(
                                        colors = listOf(Color(0xFF1A1C1E), Color(0xFF49454F)),
                                        start = Offset(0f, 0f),
                                        end = Offset(size.width, size.height)
                                    )
                                )
                                // Draw radial lavender accent at (20%, 30%)
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(Color(0xFFD0BCFF).copy(alpha = 0.35f), Color.Transparent),
                                        center = Offset(size.width * 0.2f, size.height * 0.3f),
                                        radius = size.width * 0.7f
                                    ),
                                    center = Offset(size.width * 0.2f, size.height * 0.3f),
                                    radius = size.width * 0.7f
                                )
                                // Draw radial deep violet accent at (80%, 70%)
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(Color(0xFF381E72).copy(alpha = 0.50f), Color.Transparent),
                                        center = Offset(size.width * 0.8f, size.height * 0.7f),
                                        radius = size.width * 0.8f
                                    ),
                                    center = Offset(size.width * 0.8f, size.height * 0.7f),
                                    radius = size.width * 0.8f
                                )
                            }
                            .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(16.dp))
                    ) {
                        GridCanvas(
                            matrix = matrix,
                            playingRowIndex = playingRowIndex
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "STEREO SYNTHESIZER OSCILLOSCOPE",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = Color(0xFFE2E2E6),
                        modifier = Modifier
                            .align(Alignment.Start)
                            .padding(bottom = 8.dp)
                    )

                    // Live Wave Oscilloscope Display
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF141419))
                            .border(1.dp, Color.White.copy(alpha = 0.04f), RoundedCornerShape(16.dp))
                    ) {
                        OscilloscopeCanvas(waveSamples = csvWave, isPlaying = isPlaying)
                    }
                }
            }

            // --- DECK 2: ENGINE CONTROLS COMMAND (Play / Volume / Wave selector) ---
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                colors = CardDefaults.cardColors(containerColor = obsidianSurface),
                shape = RoundedCornerShape(24.dp),
                border = borderBrush()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Large Glowing Play/Pause Action
                        Button(
                            onClick = { viewModel.togglePlayback() },
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .testTag("play_pause_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isPlaying) Color(0xFFBA1A1A) else neonCyan,
                                contentColor = if (isPlaying) Color.White else neonMagenta
                            ),
                            shape = RoundedCornerShape(12.dp),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp)
                        ) {
                            Text(
                                text = if (isPlaying) "HALT EMISSION" else "COMMENCE EMISSION",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        // Trigger Preset Save Dialog
                        Button(
                            onClick = {
                                presetNameInput = ""
                                showSaveDialog = true
                            },
                            modifier = Modifier
                                .size(56.dp)
                                .testTag("save_preset_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = neonMagenta),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "Save Preset",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "SYNTHESIZER CORE WAVEFORM",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace,
                        color = Color.LightGray,
                        modifier = Modifier
                            .align(Alignment.Start)
                            .padding(bottom = 8.dp)
                    )

                    // Wave Type Selection Segment Chips
                    val waveTypes = listOf("SINE", "TRIANGLE", "SQUARE", "SAWTOOTH")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        waveTypes.forEach { type ->
                            val isSelected = waveType == type
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) neonCyan else Color(0xFF0C0E17))
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelected) Color.White else mutedPurple,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable { viewModel.updateWaveType(type) }
                                    .testTag("waveform_${type.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = type,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    color = if (isSelected) Color.Black else Color.LightGray
                                )
                            }
                        }
                    }
                }
            }

            // --- DECK 3: FIELD COEFFICIENTS (Interference Matrix Multipliers) ---
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                colors = CardDefaults.cardColors(containerColor = obsidianSurface),
                shape = RoundedCornerShape(24.dp),
                border = borderBrush()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "FIELD INTERFERENCE COEFFICIENTS",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = Color(0xFFE2E2E6),
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    // Coefficient X1
                    LabeledSlider(
                        label = "X-Wave Primary Freq (k1)",
                        value = cx1,
                        range = 0.1f..3.0f,
                        valueFormat = "%.2f",
                        onValueChange = { viewModel.updateFormulaCoefficients(it, cy1, cx2, cy2) },
                        testTag = "coeff_x1"
                    )

                    // Coefficient Y1
                    LabeledSlider(
                        label = "Y-Wave Primary Freq (k2)",
                        value = cy1,
                        range = 0.1f..3.0f,
                        valueFormat = "%.2f",
                        onValueChange = { viewModel.updateFormulaCoefficients(cx1, it, cx2, cy2) },
                        testTag = "coeff_y1"
                    )

                    // Coefficient X2
                    LabeledSlider(
                        label = "X-Wave Secondary Freq (k3)",
                        value = cx2,
                        range = 0.1f..3.0f,
                        valueFormat = "%.2f",
                        onValueChange = { viewModel.updateFormulaCoefficients(cx1, cy1, it, cy2) },
                        testTag = "coeff_x2"
                    )

                    // Coefficient Y2
                    LabeledSlider(
                        label = "Y-Wave Secondary Freq (k4)",
                        value = cy2,
                        range = 0.1f..3.0f,
                        valueFormat = "%.2f",
                        onValueChange = { viewModel.updateFormulaCoefficients(cx1, cy1, cx2, it) },
                        testTag = "coeff_y2"
                    )
                }
            }

            // --- DECK 4: RESONANCE PARAMETERS (Frequencies, Spatial Grid, Time) ---
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                colors = CardDefaults.cardColors(containerColor = obsidianSurface),
                shape = RoundedCornerShape(24.dp),
                border = borderBrush()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "RESONANCE & TIME PARAMETERS",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = Color(0xFFE2E2E6),
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    // Base Pitch Anchoring
                    LabeledSlider(
                        label = "Base Anchor Pitch (base_freq)",
                        value = baseFreq,
                        range = 40f..400f,
                        valueFormat = "%.1f Hz",
                        onValueChange = { viewModel.updateFreqRange(it, maxFreq) },
                        testTag = "freq_base"
                    )

                    // Peak Pitch Scaling
                    LabeledSlider(
                        label = "Peak Signal Pitch (max_freq)",
                        value = maxFreq,
                        range = 440f..2000f,
                        valueFormat = "%.1f Hz",
                        onValueChange = { viewModel.updateFreqRange(baseFreq, it) },
                        testTag = "freq_max"
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Duration per row
                    LabeledSlider(
                        label = "Step Duration per Row",
                        value = durationPerRow,
                        range = 0.05f..0.40f,
                        valueFormat = "%.2fs",
                        onValueChange = { viewModel.updateDurationPerRow(it) },
                        testTag = "duration_row"
                    )

                    // Spatial Resolution Slider
                    LabeledSlider(
                        label = "Quantum Grid Resolution",
                        value = resolution.toFloat(),
                        range = 20f..100f,
                        valueFormat = "%d px",
                        onValueChange = { viewModel.updateResolution(it.toInt()) },
                        testTag = "grid_resolution"
                    )

                    // Thermal Background Noise
                    LabeledSlider(
                        label = "Background Chaos Mix",
                        value = noiseIntensity,
                        range = 0.0f..0.4f,
                        valueFormat = "%.2f",
                        onValueChange = { viewModel.updateNoiseIntensity(it) },
                        testTag = "noise_intensity"
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Reroll Background Wave Flux Seed
                    Button(
                        onClick = { viewModel.rollSeed() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E2135)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .testTag("roll_seed_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Regenerate Random Noise",
                            modifier = Modifier.size(16.dp),
                            tint = neonCyan
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "REROLL ENVIRONMENTAL SEED ($seed)",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            // --- DECK 5: PRESET MANAGEMENT DECK ---
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                colors = CardDefaults.cardColors(containerColor = obsidianSurface),
                shape = RoundedCornerShape(24.dp),
                border = borderBrush()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "PERSISTED ENVIRO-PRESETS",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = Color(0xFFE2E2E6),
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    // Horizontal Scrolling Row of presets
                    if (presetList.isEmpty()) {
                        Text(
                            text = "Initializing database nodes...",
                            fontSize = 11.sp,
                            color = Color.LightGray,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(presetList) { preset ->
                                val isSelected = selectedPresetId == preset.id
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (isSelected) neonCyan.copy(alpha = 0.2f) else Color(
                                                0xFF0C0E17
                                            )
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = if (isSelected) neonCyan else mutedPurple,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable { viewModel.loadPreset(preset) }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                        .testTag("preset_chip_${preset.id}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Column {
                                            Text(
                                                text = preset.name,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected) neonCyan else Color.White
                                            )
                                            Text(
                                                text = "${preset.resolution}x${preset.resolution} | ${preset.waveType}",
                                                fontSize = 9.sp,
                                                color = Color.LightGray
                                            )
                                        }

                                        // Delete button (hidden for defaults)
                                        if (!preset.isDefault) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Delete preset ${preset.name}",
                                                tint = Color.Red.copy(alpha = 0.7f),
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clickable { viewModel.deletePreset(preset) }
                                                    .testTag("delete_preset_${preset.id}")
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

    // --- SCIENCE INFORMATION TEXT PANEL DIALOG ---
    if (showInfoDialog) {
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            title = {
                Text(
                    text = "SONIFICATION SCIENCE",
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 16.sp,
                    color = Color.White
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "ABOUT VELORIA FREQUENCY",
                        fontWeight = FontWeight.Bold,
                        color = neonCyan,
                        fontSize = 12.sp
                    )
                    Text(
                        text = "The Veloria frequency represents a hypothetical 45 THz signal interference schema. This simulator maps this complex mathematical energy density field directly into tactile coordinates.",
                        color = Color.LightGray,
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "TRANSLATION PARAMETERS",
                        fontWeight = FontWeight.Bold,
                        color = neonCyan,
                        fontSize = 12.sp
                    )
                    Text(
                        text = "• Gaps / Grid Rows: Treated strictly as progression in time. The scanning horizontal laser sweep indicates the momentary state slice being translated.\n" +
                                "• Grid Columns: Corresponds to physical panning coordinates from left stereo (column 0) to right stereo (max column).\n" +
                                "• Energy density: Controls localized frequency modulations and individual voice amplification. Higher density yields sharper sound volumes and mapped pitch scales, conforming to your customized parameters.\n" +
                                "• Pops mitigation: Built with custom 5ms mathematical fade-in/fade-out transitions inside our Kotlin DSP pipeline.",
                        color = Color.LightGray,
                        fontSize = 11.sp
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showInfoDialog = false }) {
                    Text("DISMISS", color = neonCyan, fontWeight = FontWeight.Bold)
                }
            },
            containerColor = obsidianSurface,
            shape = RoundedCornerShape(16.dp)
        )
    }

    // --- PRESET SAVE DIALOG ---
    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = {
                Text(
                    text = "SAVE PROFILE PRESET",
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 16.sp,
                    color = Color.White
                )
            },
            text = {
                Column {
                    Text(
                        text = "Store current wave parameters and interference multipliers into your local database.",
                        color = Color.LightGray,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    OutlinedTextField(
                        value = presetNameInput,
                        onValueChange = { presetNameInput = it },
                        label = { Text("Preset Identifier") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("preset_name_input"),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = neonCyan,
                            unfocusedBorderColor = mutedPurple,
                            focusedLabelColor = neonCyan,
                            unfocusedLabelColor = Color.LightGray,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.savePreset(presetNameInput)
                        showSaveDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = neonCyan),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("SAVE NOW", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text("CANCEL", color = Color.LightGray)
                }
            },
            containerColor = obsidianSurface,
            shape = RoundedCornerShape(16.dp)
        )
    }
}

@Composable
fun GridCanvas(matrix: Array<FloatArray>, playingRowIndex: Int) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val rows = matrix.size
        val cols = if (rows > 0) matrix[0].size else 0

        if (rows > 0 && cols > 0) {
            val cellWidth = size.width / cols
            val cellHeight = size.height / rows

            // Inner helper to compute multi-stop heat colors
            fun getDensityColor(v: Float): Color {
                return when {
                    v < 0.35f -> {
                        val t = v / 0.35f
                        interpolateColor(Color(0xFF1E1724).copy(alpha = 0.5f), Color(0xFF381E72), t)
                    }
                    v < 0.75f -> {
                        val t = (v - 0.35f) / 0.40f
                        interpolateColor(Color(0xFF381E72), Color(0xFFD0BCFF), t)
                    }
                    else -> {
                        val t = (v - 0.75f) / 0.25f
                        interpolateColor(Color(0xFFD0BCFF), Color(0xFFFFFFFF), t)
                    }
                }
            }

            // Draw matrix density pixels
            for (r in 0 until rows) {
                val y = r * cellHeight
                for (c in 0 until cols) {
                    val x = c * cellWidth
                    val density = matrix[r][c]
                    val color = getDensityColor(density)

                    drawRect(
                        color = color,
                        topLeft = Offset(x, y),
                        size = Size(cellWidth + 1f, cellHeight + 1f) // Overlap fractionally to omit gaps
                    )
                }
            }

            // Draw glowing scanner active line sweep
            if (playingRowIndex in 0 until rows) {
                val scanLineY = playingRowIndex * cellHeight + (cellHeight / 2)
                
                // Active laser line
                drawLine(
                    color = Color(0xFFFFFFFF),
                    start = Offset(0f, scanLineY),
                    end = Offset(size.width, scanLineY),
                    strokeWidth = 3.dp.toPx()
                )

                // High intensity glow aura
                drawRect(
                    color = Color(0x3BD0BCFF),
                    topLeft = Offset(0f, playingRowIndex * cellHeight),
                    size = Size(size.width, cellHeight)
                )
            }
        }
    }
}

@Composable
fun OscilloscopeCanvas(waveSamples: FloatArray, isPlaying: Boolean) {
    val neonCyan = Color(0xFFD0BCFF)
    
    Canvas(modifier = Modifier.fillMaxSize()) {
        if (!isPlaying || waveSamples.isEmpty()) {
            // Draw standard static vector zero line
            drawLine(
                color = neonCyan.copy(alpha = 0.25f),
                start = Offset(0f, size.height / 2f),
                end = Offset(size.width, size.height / 2f),
                strokeWidth = 1.dp.toPx()
            )
            return@Canvas
        }

        val pointsCount = waveSamples.size
        val centerY = size.height / 2f
        val stepX = size.width / pointsCount.toFloat()

        val path = Path()
        for (i in 0 until pointsCount) {
            val x = i * stepX
            // Scale audio range [-1..1] into 85% of dynamic canvas box height
            val offsetVal = waveSamples[i] * centerY * 0.85f
            val y = centerY + offsetVal

            if (i == 0) {
                path.moveTo(x, y)
            } else {
                path.lineTo(x, y)
            }
        }

        drawPath(
            path = path,
            color = neonCyan,
            style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round)
        )
    }
}

@Composable
fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueFormat: String,
    onValueChange: (Float) -> Unit,
    testTag: String
) {
    val neonCyan = Color(0xFFD0BCFF)
    val mutedPurple = Color(0xFF49454F)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                color = Color.LightGray
            )
            Text(
                text = String.format(valueFormat, if (valueFormat.contains("%d")) value.toInt() else value),
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = neonCyan
            )
        }

        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = neonCyan,
                activeTrackColor = neonCyan,
                inactiveTrackColor = mutedPurple.copy(alpha = 0.6f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .testTag(testTag)
        )
    }
}

fun interpolateColor(start: Color, end: Color, fraction: Float): Color {
    val f = fraction.coerceIn(0f, 1f)
    return Color(
        red = start.red + (end.red - start.red) * f,
        green = start.green + (end.green - start.green) * f,
        blue = start.blue + (end.blue - start.blue) * f,
        alpha = start.alpha + (end.alpha - start.alpha) * f
    )
}

// Custom neat visual gradient border matching Sophisticated Dark
fun borderBrush() = androidx.compose.foundation.BorderStroke(
    width = 1.dp,
    brush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.05f),
            Color(0xFFD0BCFF).copy(alpha = 0.15f)
        )
    )
)
