@file:OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)

package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.provider.OpenableColumns
import android.net.Uri
import android.content.Intent
import java.io.File
import com.example.data.VoiceProfile
import com.example.network.VocalAnalysisResult
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

@Composable
fun RecordStudioScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableStateOf(0) }
    val voiceProfiles by viewModel.voiceProfiles.collectAsState()
    val isRecording by viewModel.isRecording.collectAsState()
    val recordingDuration by viewModel.recordingDurationSecs.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val recordedFile by viewModel.recordedFile.collectAsState()
    val analysisState by viewModel.analysisState.collectAsState()
    val lyricState by viewModel.lyricState.collectAsState()

    var showSongGenDialog by remember { mutableStateOf<VoiceProfile?>(null) }
    var showMorningSongDialog by remember { mutableStateOf<VoiceProfile?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Country-Rap ",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = StudioGold
                            )
                        )
                        Text(
                            text = "Vocal Lab",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Light,
                                color = StudioTextWhite
                            )
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { /* Info */ }) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "App Information",
                            tint = StudioTextGray
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = StudioBlack,
                    titleContentColor = StudioTextWhite
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = StudioDarkGray,
                contentColor = StudioTextGray,
                tonalElevation = 8.dp
            ) {
                NavigationBarItem(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    icon = { Icon(Icons.Default.Mic, contentDescription = "Vocal Booth") },
                    label = { Text("Vocal Booth") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = StudioGold,
                        selectedTextColor = StudioGold,
                        indicatorColor = StudioCardGray,
                        unselectedIconColor = StudioTextGray,
                        unselectedTextColor = StudioTextGray
                    ),
                    modifier = Modifier.testTag("nav_vocal_booth")
                )
                NavigationBarItem(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    icon = { Icon(Icons.Default.LibraryMusic, contentDescription = "Genre Guide") },
                    label = { Text("Genre Guide") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = StudioGold,
                        selectedTextColor = StudioGold,
                        indicatorColor = StudioCardGray,
                        unselectedIconColor = StudioTextGray,
                        unselectedTextColor = StudioTextGray
                    ),
                    modifier = Modifier.testTag("nav_genre_guide")
                )
                NavigationBarItem(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    icon = { Icon(Icons.Default.Folder, contentDescription = "Voice Vault") },
                    label = { Text("Voice Vault") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = StudioGold,
                        selectedTextColor = StudioGold,
                        indicatorColor = StudioCardGray,
                        unselectedIconColor = StudioTextGray,
                        unselectedTextColor = StudioTextGray
                    ),
                    modifier = Modifier.testTag("nav_voice_vault")
                )
                NavigationBarItem(
                    selected = activeTab == 3,
                    onClick = { activeTab = 3 },
                    icon = { Icon(Icons.Default.EmojiEvents, contentDescription = "Contest Arena") },
                    label = { Text("Arena") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = StudioGold,
                        selectedTextColor = StudioGold,
                        indicatorColor = StudioCardGray,
                        unselectedIconColor = StudioTextGray,
                        unselectedTextColor = StudioTextGray
                    ),
                    modifier = Modifier.testTag("nav_contest_arena")
                )
            }
        },
        containerColor = StudioBlack,
        modifier = modifier
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (activeTab) {
                0 -> VocalBoothTab(viewModel = viewModel)
                1 -> GenreGuideTab(viewModel = viewModel)
                2 -> VoiceVaultTab(
                    viewModel = viewModel,
                    profiles = voiceProfiles,
                    onGenerateSong = { profile -> showSongGenDialog = profile },
                    onGenerateMorningSong = { profile -> showMorningSongDialog = profile }
                )
                3 -> ContestArenaTab(viewModel = viewModel)
            }

            // Song Generation Dialog (lyrics & mixer dashboard)
            showSongGenDialog?.let { profile ->
                SongGenerationDialog(
                    profile = profile,
                    viewModel = viewModel,
                    onDismiss = {
                        viewModel.clearLyricState()
                        showSongGenDialog = null
                    }
                )
            }

            // Morning Song Generator Dialog
            showMorningSongDialog?.let { profile ->
                MorningSongGeneratorDialog(
                    profile = profile,
                    viewModel = viewModel,
                    onDismiss = {
                        viewModel.clearMorningSongState()
                        showMorningSongDialog = null
                    }
                )
            }
        }
    }
}

// --- TAB 1: VOCAL BOOTH (Recording & AI Recommendation) ---

@Composable
fun VocalBoothTab(viewModel: MainViewModel) {
    val artistName by viewModel.artistName.collectAsState()
    val isRecording by viewModel.isRecording.collectAsState()
    val recordingDuration by viewModel.recordingDurationSecs.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val recordedFile by viewModel.recordedFile.collectAsState()
    val analysisState by viewModel.analysisState.collectAsState()
    val selectedGenre by viewModel.selectedGenre.collectAsState()
    
    val bluetoothTrackVolume by viewModel.bluetoothTrackVolume.collectAsState()
    val micGainValue by viewModel.micGainValue.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Welcome Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioDarkGray),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Vocal Cloning Booth",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = StudioGold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Record a short 5-10 second sample of your natural singing or rapping voice. Our AI will analyze your timber, pace, and depth to recommend your optimal music genre!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = StudioTextGray
                    )
                }
            }
        }

        // Setup Panel
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioDarkGray),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "1. Setup Artist Profile",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = StudioTextWhite
                    )

                    OutlinedTextField(
                        value = artistName,
                        onValueChange = { viewModel.artistName.value = it },
                        label = { Text("Artist / Profile Name") },
                        placeholder = { Text("e.g. Lil Banjo, Outlaw Kid") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = StudioGold,
                            unfocusedBorderColor = StudioTextGray,
                            focusedTextColor = StudioTextWhite,
                            unfocusedTextColor = StudioTextWhite,
                            focusedLabelColor = StudioGold,
                            unfocusedLabelColor = StudioTextGray
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("artist_name_field")
                    )
                }
            }
        }

        // Selected Instrumental Backing Beat
        item {
            BackingBeatSelectorCard(viewModel = viewModel)
        }

        // Local Background Audio Track
        item {
            LocalBackgroundTrackCard(viewModel = viewModel)
        }

        // Recording Studio Deck
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioDarkGray),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "2. Capture Vocal Profile",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = StudioTextWhite,
                        modifier = Modifier.align(Alignment.Start)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Duration indicator
                    Text(
                        text = if (isRecording) {
                            String.format("RECORDING: %02d:%02d", recordingDuration / 60, recordingDuration % 60)
                        } else if (recordedFile != null) {
                            "SAMPLE READY"
                        } else {
                            "MICROPHONE READY"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (isRecording) StudioAccent else StudioGold,
                            fontFamily = FontFamily.Monospace
                        )
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Audio Visualizer
                    AudioVisualizer(isActive = isRecording || isPlaying)

                    Spacer(modifier = Modifier.height(16.dp))

                    // Visual Mixer Panel
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(StudioCardGray)
                            .padding(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "Studio Mixer Icon",
                                tint = StudioGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "STUDIO AUDIO MIXER",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = StudioTextWhite
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(12.dp))

                        // Sliders: Bluetooth Track Volume and Microphone Capture Input
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            // 1. Bluetooth stream volume slider
                            Column {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Bluetooth,
                                            contentDescription = null,
                                            tint = StudioAmber,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Bluetooth Track Volume",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = StudioTextWhite
                                        )
                                    }
                                    Text(
                                        text = "${(bluetoothTrackVolume * 100).toInt()}%",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = StudioGold
                                    )
                                }
                                Slider(
                                    value = bluetoothTrackVolume,
                                    onValueChange = { viewModel.bluetoothTrackVolume.value = it },
                                    valueRange = 0.0f..1.0f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = StudioGold,
                                        activeTrackColor = StudioGold,
                                        inactiveTrackColor = StudioTextGray.copy(alpha = 0.24f)
                                    ),
                                    modifier = Modifier
                                        .height(32.dp)
                                        .testTag("bluetooth_track_volume_slider")
                                )
                            }

                            // 2. Microphone Input / Gain slider
                            Column {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Mic,
                                            contentDescription = null,
                                            tint = StudioAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Mic Vocal Gain / Playback",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = StudioTextWhite
                                        )
                                    }
                                    Text(
                                        text = "${(micGainValue * 100).toInt()}%",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = StudioAccent
                                    )
                                }
                                Slider(
                                    value = micGainValue,
                                    onValueChange = { viewModel.micGainValue.value = it },
                                    valueRange = 0.0f..1.0f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = StudioAccent,
                                        activeTrackColor = StudioAccent,
                                        inactiveTrackColor = StudioTextGray.copy(alpha = 0.24f)
                                    ),
                                    modifier = Modifier
                                        .height(32.dp)
                                        .testTag("mic_gain_slider")
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Control Buttons Deck
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Play/Stop Playback Button
                        IconButton(
                            onClick = {
                                if (isPlaying) viewModel.stopPlayback() else viewModel.startPlayback()
                            },
                            enabled = recordedFile != null && !isRecording,
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = StudioCardGray,
                                contentColor = StudioGold,
                                disabledContainerColor = StudioBlack.copy(alpha = 0.5f),
                                disabledContentColor = StudioTextGray.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier
                                .size(56.dp)
                                .testTag("playback_button")
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "Stop Playback" else "Play Recording",
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        // Primary Recording Button
                        Button(
                            onClick = {
                                if (isRecording) viewModel.stopRecording() else viewModel.startRecording()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isRecording) StudioAccent else StudioGold,
                                contentColor = StudioBlack
                            ),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .height(64.dp)
                                .widthIn(min = 160.dp)
                                .testTag("record_toggle_button")
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
                                    contentDescription = null
                                )
                                Text(
                                    text = if (isRecording) "Stop" else "Record Voice",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // AI Genre Recommendation Panel
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioDarkGray),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "3. AI Vocal Analysis",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = StudioTextWhite
                    )

                    Button(
                        onClick = { viewModel.runVoiceAnalysis() },
                        enabled = recordedFile != null && !isRecording && !isPlaying,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StudioGold,
                            contentColor = StudioBlack
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("analyze_vocal_button")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null)
                            Text("AI Analyze Voice Profile", fontWeight = FontWeight.Bold)
                        }
                    }

                    // Display Analysis Result
                    AnimatedContent(
                        targetState = analysisState,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(300)) togetherWith fadeOut(animationSpec = tween(300))
                        },
                        label = "analysis_result"
                    ) { state ->
                        when (state) {
                            is AnalysisUiState.Idle -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Awaiting voice recording to analyze.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = StudioTextGray,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                            is AnalysisUiState.Loading -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(color = StudioGold)
                                    Text(
                                        text = "Gemini AI is analyzing vocal harmonics...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = StudioGold,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                            is AnalysisUiState.Success -> {
                                VocalAnalysisCard(
                                    result = state.result,
                                    selectedGenre = selectedGenre,
                                    onApplyGenre = { viewModel.applyRecommendation(it) }
                                )
                            }
                            is AnalysisUiState.Error -> {
                                Text(
                                    text = state.message,
                                    color = StudioAccent,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Save Voice ID Panel
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioDarkGray),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "4. Finalize Profile",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = StudioTextWhite
                    )

                    // Display selected style
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(StudioCardGray)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Selected Genre:",
                            style = MaterialTheme.typography.bodyMedium,
                            color = StudioTextGray
                        )
                        Text(
                            text = selectedGenre,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = StudioGold
                        )
                    }

                    Button(
                        onClick = { viewModel.saveVoiceProfile() },
                        enabled = artistName.isNotBlank() && recordedFile != null && !isRecording,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StudioAmber,
                            contentColor = StudioTextWhite
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("save_profile_button")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null)
                            Text("Process & Save Artist Voice ID", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// --- TAB 2: GENRE GUIDE ---

@Composable
fun GenreGuideTab(viewModel: MainViewModel) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Studio Genres Directory",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = StudioTextWhite
                )
                Text(
                    text = "Explore the full crossover spectrum. Pick your ideal delivery mode.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = StudioTextGray
                )
            }
        }

        items(viewModel.availableGenres) { genre ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioDarkGray),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, StudioCardGray),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    // Large icon avatar
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(StudioCardGray),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = genre.iconEmoji, fontSize = 28.sp)
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = genre.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = StudioGold
                        )

                        Text(
                            text = genre.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = StudioTextGray
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        // Beat Tag
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(StudioBlack)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = genre.characteristic,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = StudioAmber,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        }
    }
}

// --- TAB 3: VOICE ID VAULT ---

@Composable
fun VoiceVaultTab(
    viewModel: MainViewModel,
    profiles: List<VoiceProfile>,
    onGenerateSong: (VoiceProfile) -> Unit,
    onGenerateMorningSong: (VoiceProfile) -> Unit
) {
    val context = LocalContext.current
    if (profiles.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.FolderOpen,
                    contentDescription = null,
                    tint = StudioTextGray,
                    modifier = Modifier.size(64.dp)
                )
                Text(
                    text = "No Voice Profiles Saved",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = StudioTextWhite
                )
                Text(
                    text = "Head over to the Vocal Booth tab to record your first vocal model sample and save it!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = StudioTextGray,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Saved Voice IDs",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = StudioTextWhite
                )
                Text(
                    text = "Your personalized voice models database. Tap to play back raw voice, or compose new lyrics tailored to their profile.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = StudioTextGray
                )
            }
        }

        items(profiles) { profile ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioDarkGray),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, StudioCardGray),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("voice_profile_card_${profile.voiceId}")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = profile.profileName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = StudioTextWhite
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(StudioGold.copy(alpha = 0.15f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = profile.styleTag,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = StudioGold
                                    )
                                }
                                Text(
                                    text = "ID: ${profile.voiceId.takeLast(6)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioTextGray
                                )
                            }
                        }

                        // Share & Delete Buttons Row
                        Row {
                            IconButton(onClick = {
                                try {
                                    val localPath = profile.localFilePath
                                    if (localPath != null && File(localPath).exists()) {
                                        val file = File(localPath)
                                        val uri = androidx.core.content.FileProvider.getUriForFile(
                                            context,
                                            "${context.packageName}.fileprovider",
                                            file
                                        )
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "audio/*"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            putExtra(Intent.EXTRA_SUBJECT, "Voice ID Profile: ${profile.profileName}")
                                            putExtra(Intent.EXTRA_TEXT, "Listen to my Voice ID Profile: ${profile.profileName} (Style: ${profile.styleTag}) created in Country Rap Studio!")
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "Share Voice ID Audio & Profile"))
                                    } else {
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, "Voice ID Profile: ${profile.profileName}")
                                            putExtra(Intent.EXTRA_TEXT, "Check out my Voice ID Profile: ${profile.profileName}\nStyle: ${profile.styleTag}\nVoice ID: ${profile.voiceId}\nCreated in Country Rap Studio!")
                                        }
                                        context.startActivity(Intent.createChooser(intent, "Share Voice ID Profile Info"))
                                    }
                                } catch (e: Exception) {
                                    android.widget.Toast.makeText(context, "Error sharing profile: ${e.message}", android.widget.Toast.LENGTH_SHORT).show()
                                }
                            }) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "Share Profile",
                                    tint = StudioGold
                                )
                            }

                            IconButton(onClick = { viewModel.deleteProfile(profile.voiceId) }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete Profile",
                                    tint = StudioAccent.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Play back raw sample
                        if (profile.localFilePath != null) {
                            OutlinedButton(
                                onClick = { viewModel.playMockProfileRecording(profile) },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = StudioGold
                                ),
                                border = BorderStroke(1.dp, StudioCardGray),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                                    Text("Raw Vocal", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        // Generate Custom Song
                        Button(
                            onClick = { onGenerateSong(profile) },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StudioGold,
                                contentColor = StudioBlack
                            ),
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("generate_song_button_${profile.voiceId}")
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.MusicNote, contentDescription = null)
                                Text("Compose Song", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Daily Morning Song Button
                    Button(
                        onClick = { onGenerateMorningSong(profile) },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFF9800), // Sunrise Orange
                            contentColor = StudioBlack
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .testTag("generate_morning_song_button_${profile.voiceId}")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.WbSunny,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Create Daily Morning Song",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }
    }
}

// --- SUB-COMPONENTS & HELPERS ---

@Composable
fun AudioVisualizer(isActive: Boolean) {
    val barCount = 18
    val infiniteTransition = rememberInfiniteTransition(label = "visualizer_anim")
    
    val amplitudes = List(barCount) { index ->
        if (isActive) {
            infiniteTransition.animateFloat(
                initialValue = 0.1f,
                targetValue = Random.nextFloat().coerceIn(0.2f, 1.0f),
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = Random.nextInt(250, 450),
                        easing = LinearEasing
                    ),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "bar_$index"
            )
        } else {
            remember { mutableStateOf(0.1f) }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .background(StudioBlack, RoundedCornerShape(12.dp))
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        amplitudes.forEach { ampState ->
            val heightPercent = ampState.value
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(heightPercent)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                StudioGold,
                                StudioAmber
                            )
                        )
                    )
            )
        }
    }
}

@Composable
fun VocalAnalysisCard(
    result: VocalAnalysisResult,
    selectedGenre: String,
    onApplyGenre: (String) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = StudioBlack),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, StudioCardGray)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Top #1 Recommended Genre Fit:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = StudioTextGray
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(StudioGold)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = result.recommendedGenre,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = StudioBlack
                    )
                }
            }

            // Confidence Level
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Match confidence:",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioTextGray
                )
                LinearProgressIndicator(
                    progress = { result.confidence },
                    color = StudioGold,
                    trackColor = StudioCardGray,
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
                Text(
                    text = "${(result.confidence * 100).toInt()}%",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = StudioGold
                )
            }

            Divider(color = StudioCardGray)

            Text(
                text = result.analysis,
                style = MaterialTheme.typography.bodyMedium,
                color = StudioTextWhite,
                lineHeight = 20.sp
            )

            // Vocal Characteristics Tags
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                result.vocalTags.forEach { tag ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(StudioCardGray)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "#$tag",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = StudioTextGray
                        )
                    }
                }
            }

            // On-device Spectral Metrics Dashboard
            result.spectralMetrics?.let { metrics ->
                Spacer(modifier = Modifier.height(4.dp))
                SpectralMetricsDashboard(metrics = metrics)
            }

            Divider(color = StudioCardGray)

            // Top 3 Recommended Music Genres Component
            TopThreeGenresWidget(
                result = result,
                selectedGenre = selectedGenre,
                onApplyGenre = onApplyGenre
            )
        }
    }
}

@Composable
fun SpectralMetricsDashboard(metrics: com.example.audio.SpectralMetrics) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(StudioDarkGray)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Tune,
                contentDescription = null,
                tint = StudioGold,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "On-Device Spectral Characteristics",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = StudioTextWhite
            )
        }
        
        // 3 Rows of Metrics Layout
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Pitch Range / Register Card
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(StudioCardGray.copy(alpha = 0.5f))
                        .padding(8.dp)
                ) {
                    Text(
                        text = "Vocal Register & Range",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioTextGray
                    )
                    Text(
                        text = "${metrics.pitchHz.toInt()} Hz (${metrics.vocalRegister})",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = StudioTextWhite
                    )
                    Text(
                        text = "Range: ${metrics.pitchMinHz.toInt()}-${metrics.pitchMaxHz.toInt()} Hz",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioGold
                    )
                }
                
                // Delivery Cadence & Tempo Card
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(StudioCardGray.copy(alpha = 0.5f))
                        .padding(8.dp)
                ) {
                    Text(
                        text = "Cadence & Tempo",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioTextGray
                    )
                    Text(
                        text = "${metrics.tempoBpm} BPM",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = StudioTextWhite
                    )
                    Text(
                        text = metrics.vocalDeliveryStyle,
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioGold,
                        maxLines = 1
                    )
                }
            }

            // Vocal Timbre Description Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(StudioCardGray.copy(alpha = 0.5f))
                    .padding(8.dp)
            ) {
                Text(
                    text = "Vocal Timbre Quality",
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioTextGray
                )
                Text(
                    text = metrics.timbreDescription,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = StudioTextWhite
                )
            }
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Brightness
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(StudioCardGray.copy(alpha = 0.5f))
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tone Brightness",
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioTextGray
                        )
                        Text(
                            text = "${metrics.brightnessPercent}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = StudioGold
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { metrics.brightnessPercent / 100f },
                        color = StudioGold,
                        trackColor = StudioCardGray,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                    )
                }
                
                // Dynamics (Loudness & Dynamic Range)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(StudioCardGray.copy(alpha = 0.5f))
                        .padding(8.dp)
                ) {
                    Text(
                        text = "Loudness & Dynamics",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioTextGray
                    )
                    Text(
                        text = "${"%.1f".format(metrics.rmsEnergyDb)} dBFS (DR: ${"%.1f".format(metrics.dynamicRangeDb)} dB)",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = StudioTextWhite
                    )
                }
            }
        }
    }
}

@Composable
fun BackingBeatSelectorCard(viewModel: MainViewModel) {
    val selectedBeat by viewModel.vocalGuideBeatPlayer.selectedBeat.collectAsState()
    val isBeatPlaying by viewModel.vocalGuideBeatPlayer.isBeatPlaying.collectAsState()
    val headphonesConnected by viewModel.vocalGuideBeatPlayer.headphonesConnected.collectAsState()
    val playBeatDuringRecording by viewModel.playBeatDuringRecording.collectAsState()
    val availableBeats = remember { com.example.audio.VocalGuideBeatPlayer.getAvailableBeats() }

    // Periodically refresh headphone/earbuds connection status when this screen is active
    LaunchedEffect(Unit) {
        while (true) {
            viewModel.vocalGuideBeatPlayer.checkHeadphoneStatus()
            delay(1500)
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = StudioDarkGray),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = StudioGold
                    )
                    Text(
                        text = "1.5 Select Instrumental Backing Beat",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = StudioTextWhite
                    )
                }

                // Small live guide beat indicator
                if (isBeatPlaying) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(StudioAccent.copy(alpha = 0.2f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "BEAT ACTIVE",
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioAccent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Play Backing Beat Switch
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(StudioCardGray.copy(alpha = 0.4f))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Play Guide Beat During Recording",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = StudioTextWhite
                    )
                    Text(
                        text = "Earbuds/headphones highly recommended",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioTextGray
                    )
                }
                Switch(
                    checked = playBeatDuringRecording,
                    onCheckedChange = { viewModel.playBeatDuringRecording.value = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = StudioGold,
                        checkedTrackColor = StudioGold.copy(alpha = 0.4f),
                        uncheckedThumbColor = StudioTextGray,
                        uncheckedTrackColor = StudioCardGray
                    ),
                    modifier = Modifier.testTag("play_beat_switch")
                )
            }

            // Headphone status box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (headphonesConnected) StudioGold.copy(alpha = 0.08f)
                        else StudioAccent.copy(alpha = 0.08f)
                    )
                    .border(
                        1.dp,
                        if (headphonesConnected) StudioGold.copy(alpha = 0.25f)
                        else StudioAccent.copy(alpha = 0.25f),
                        RoundedCornerShape(8.dp)
                    )
                    .padding(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (headphonesConnected) Icons.Default.Headphones else Icons.Default.Warning,
                        contentDescription = null,
                        tint = if (headphonesConnected) StudioGold else StudioAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = if (headphonesConnected) "Bluetooth Earbuds / Headphones Connected" else "Audio Output Mode: Phone Speakers",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = if (headphonesConnected) StudioTextWhite else StudioAccent
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (headphonesConnected) {
                                "Excellent! The beat will stream directly to your earbuds. Your phone microphone will capture only your clean voice for pristine AI analysis."
                            } else {
                                "Warning: Rap/singing over speaker playback will bleed into the microphone. For accurate on-device analysis and high confidence, please connect Bluetooth or wired headphones."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioTextGray
                        )
                    }
                }
            }

            // Horizontal Beat Scroller
            Text(
                text = "Pick Your Instrumental Beat / Timing",
                style = MaterialTheme.typography.labelSmall,
                color = StudioTextGray,
                fontWeight = FontWeight.SemiBold
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                availableBeats.forEach { beat ->
                    val isSelected = selectedBeat.id == beat.id
                    Card(
                        modifier = Modifier
                            .width(200.dp)
                            .clickable {
                                viewModel.vocalGuideBeatPlayer.selectBeat(beat)
                            },
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) StudioGold.copy(alpha = 0.12f) else StudioCardGray
                        ),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) StudioGold else Color.Transparent
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = beat.iconEmoji,
                                    fontSize = 18.sp
                                )
                                Text(
                                    text = beat.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = StudioTextWhite,
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = beat.genre,
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioGold,
                                maxLines = 1
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${beat.bpm} BPM",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioTextWhite,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = beat.scaleName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioTextGray
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = beat.description,
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioTextGray,
                                maxLines = 2,
                                minLines = 2,
                                lineHeight = 12.sp
                            )
                        }
                    }
                }
            }

            // Beat Preview Button
            Button(
                onClick = {
                    if (isBeatPlaying) {
                        viewModel.vocalGuideBeatPlayer.stopBeat()
                    } else {
                        viewModel.vocalGuideBeatPlayer.startBeat()
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isBeatPlaying) StudioAccent else StudioCardGray,
                    contentColor = StudioTextWhite
                ),
                border = BorderStroke(1.dp, if (isBeatPlaying) Color.Transparent else StudioGold.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .testTag("preview_beat_button")
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isBeatPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = if (isBeatPlaying) StudioTextWhite else StudioGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isBeatPlaying) "Stop Beat Preview" else "Listen to Beat Preview (${selectedBeat.bpm} BPM)",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
fun TopThreeGenresWidget(
    result: VocalAnalysisResult,
    selectedGenre: String,
    onApplyGenre: (String) -> Unit
) {
    // Collect the three genres
    val topGenres = remember(result) {
        val list = mutableListOf<Pair<String, Float>>()
        list.add(result.recommendedGenre to result.confidence)
        if (result.alternativeGenres.isNotEmpty()) {
            list.add(result.alternativeGenres[0] to (result.confidence * 0.85f).coerceIn(0.1f, 0.99f))
        }
        if (result.alternativeGenres.size > 1) {
            list.add(result.alternativeGenres[1] to (result.confidence * 0.70f).coerceIn(0.1f, 0.99f))
        }
        list
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = null,
                tint = StudioGold,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "Top 3 Recommended Music Genres",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = StudioTextWhite
            )
        }

        topGenres.forEachIndexed { index, (genre, conf) ->
            val isSelected = selectedGenre == genre
            val rankIcon = when (index) {
                0 -> "🥇"
                1 -> "🥈"
                else -> "🥉"
            }
            val rankLabel = when (index) {
                0 -> "Rank #1: BEST MATCH"
                1 -> "Rank #2: HIGH FIT"
                else -> "Rank #3: CREATIVE FIT"
            }
            val rankColor = when (index) {
                0 -> StudioGold
                1 -> Color(0xFFC0C0C0) // Silver
                else -> Color(0xFFCD7F32) // Bronze
            }

            val styling = remember(genre) {
                when {
                    genre.contains("Country Rap", ignoreCase = true) || genre.contains("Hick-Hop", ignoreCase = true) ->
                        "🤠 Country Rap" to "Acoustic banjos and country vibes blended with heavy trap beats."
                    genre.contains("Outlaw Trap", ignoreCase = true) ->
                        "🔥 Outlaw Trap" to "Gritty register authority over slow, crushing 808 subs and slide guitars."
                    genre.contains("Folk Hip-Hop", ignoreCase = true) ->
                        "🪕 Folk Hip-Hop" to "Intimate, clear storytelling layered with warm acoustic strumming."
                    genre.contains("Southern Trap", ignoreCase = true) ->
                        "⚡ Southern Trap" to "Double-time hi-hat cadences and heavy bass 808 rhythmic flows."
                    genre.contains("Delta Blues-Rap", ignoreCase = true) ->
                        "🎸 Delta Blues-Rap" to "Soulful blues guitar patterns and vintage heavy boom-bap drums."
                    genre.contains("Cyberpunk Synthwave", ignoreCase = true) ->
                        "👾 Cyberpunk Synthwave" to "Bright futuristic vocals cutting cleanly through neon synthscapes."
                    genre.contains("Melodic R&B", ignoreCase = true) ->
                        "✨ Melodic R&B-Trap" to "Smooth vocal sustain with lush auto-tuned hooks over ambient sub-bass."
                    genre.contains("Indie Pop-Rap", ignoreCase = true) ->
                        "🎯 Indie Pop-Rap" to "Punchy, fast articulation cutting through bright upbeat pop loops."
                    genre.contains("Lofi Whisper", ignoreCase = true) ->
                        "☕ Lofi Whisper-Rap" to "Sibilant, soft vocal textures backed by warm, cozy jazz chords."
                    else ->
                        "🎵 $genre" to "Innovative genre hybridization customized to your vocal acoustics."
                }
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onApplyGenre(genre) }
                    .border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) StudioGold else StudioCardGray.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(10.dp)
                    ),
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) StudioGold.copy(alpha = 0.05f) else StudioDarkGray.copy(alpha = 0.3f)
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(text = rankIcon, fontSize = 20.sp)
                            Column {
                                Text(
                                    text = styling.first,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) StudioGold else StudioTextWhite
                                )
                                Text(
                                    text = rankLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = rankColor,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        // Apply Button / Selected Status
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(StudioGold)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = StudioBlack,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "ACTIVE",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = StudioBlack
                                    )
                                }
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onApplyGenre(genre) },
                                shape = RoundedCornerShape(6.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = StudioTextGray
                                ),
                                border = BorderStroke(1.dp, StudioCardGray),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text(
                                    text = "SELECT STYLE",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Text(
                        text = styling.second,
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioTextGray,
                        lineHeight = 14.sp
                    )

                    // Confidence indicator progress bar
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        LinearProgressIndicator(
                            progress = { conf },
                            color = rankColor,
                            trackColor = StudioCardGray,
                            modifier = Modifier
                                .weight(1f)
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                        Text(
                            text = "${(conf * 100).toInt()}% Match",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = rankColor
                        )
                    }
                }
            }
        }
    }
}

// Custom flow row simulation for Compose (compatible across minSdk levels)
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FlowRow(
    horizontalArrangement: Arrangement.Horizontal,
    verticalArrangement: Arrangement.Vertical,
    modifier: Modifier = Modifier,
    content: @Composable FlowRowScope.() -> Unit
) {
    androidx.compose.foundation.layout.FlowRow(
        modifier = modifier,
        horizontalArrangement = horizontalArrangement,
        verticalArrangement = verticalArrangement,
        content = content
    )
}

// --- TAB 3 DETAILED DIALOG: LYRIC GENERATION & STUDIO MIXER ---

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongGenerationDialog(
    profile: VoiceProfile,
    viewModel: MainViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var promptInput by remember { mutableStateOf("") }
    val lyricState by viewModel.lyricState.collectAsState()
    val activePrompt by viewModel.activeSongPrompt.collectAsState()

    // Virtual Mixer Knobs state
    var autotune by remember { mutableFloatStateOf(0.7f) }
    var reverb by remember { mutableFloatStateOf(0.4f) }
    var bassBoost by remember { mutableFloatStateOf(0.6f) }
    var echo by remember { mutableFloatStateOf(0.2f) }

    // Dynamic player simulation state
    var isSimulatingPlayback by remember { mutableStateOf(false) }
    val playbackProgress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .clip(RoundedCornerShape(24.dp)),
            color = StudioDarkGray,
            contentColor = StudioTextWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Hitmaker Studio",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = StudioGold
                        )
                        Text(
                            text = "Vocal profile: ${profile.profileName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioTextGray
                        )
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = StudioTextGray)
                    }
                }

                Divider(color = StudioCardGray)

                // Prompt Input Panel
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "1. Set Song Subject/Vibe",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = StudioTextWhite
                    )

                    OutlinedTextField(
                        value = promptInput,
                        onValueChange = { promptInput = it },
                        placeholder = { Text("e.g., A deep song about whiskey bottles, rural back-alleys, and cybernetic horses.") },
                        maxLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = StudioGold,
                            unfocusedBorderColor = StudioCardGray,
                            focusedTextColor = StudioTextWhite,
                            unfocusedTextColor = StudioTextWhite
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("song_prompt_field")
                    )

                    Button(
                        onClick = { viewModel.generateLyricsForProfile(profile, promptInput) },
                        enabled = promptInput.isNotBlank() && lyricState !is LyricUiState.Loading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StudioGold,
                            contentColor = StudioBlack
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("submit_song_prompt")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null)
                            Text("Generate Custom Track", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Divider(color = StudioCardGray)

                // Results Deck
                AnimatedContent(
                    targetState = lyricState,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "lyric_generation_display"
                ) { state ->
                    when (state) {
                        is LyricUiState.Idle -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Enter a prompt above to write custom crossover bars!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = StudioTextGray,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                        is LyricUiState.Loading -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(color = StudioGold)
                                Text(
                                    text = "Gemini is composing lyrics & production beats...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = StudioGold,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                        is LyricUiState.Success -> {
                            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                // Dynamic Player Simulation Deck
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = StudioBlack),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, StudioCardGray)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(
                                            text = "Virtual Audio Simulator",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = StudioGold
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = state.result.title,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = StudioTextWhite
                                                )
                                                Text(
                                                    text = "Vocal Model: ${profile.profileName} (${profile.styleTag})",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = StudioTextGray
                                                )
                                            }

                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                // Share Song Button
                                                IconButton(
                                                    onClick = {
                                                        try {
                                                            val song = state.result
                                                            val versesText = song.verses.mapIndexed { index, verse -> "Verse ${index + 1}:\n$verse" }.joinToString("\n\n")
                                                            val songShareBody = """
                                                                🎵 SONG TITLE: ${song.title}
                                                                Vocal Profile Model: ${profile.profileName}
                                                                Style Tag: ${profile.styleTag}
                                                                
                                                                $versesText
                                                                
                                                                Chorus:
                                                                ${song.chorus}
                                                                
                                                                Production Notes:
                                                                ${song.productionNotes}
                                                                
                                                                Generated with Country Rap Studio! 🤠🔥
                                                            """.trimIndent()
                                                            
                                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                                type = "text/plain"
                                                                putExtra(Intent.EXTRA_SUBJECT, "My Song: ${song.title}")
                                                                putExtra(Intent.EXTRA_TEXT, songShareBody)
                                                            }
                                                            context.startActivity(Intent.createChooser(intent, "Share Song"))
                                                        } catch (e: Exception) {
                                                            android.widget.Toast.makeText(context, "Error sharing song: ${e.message}", android.widget.Toast.LENGTH_SHORT).show()
                                                        }
                                                    },
                                                    colors = IconButtonDefaults.iconButtonColors(
                                                        containerColor = StudioCardGray,
                                                        contentColor = StudioGold
                                                    ),
                                                    modifier = Modifier.size(48.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Share,
                                                        contentDescription = "Share Song"
                                                    )
                                                }

                                                IconButton(
                                                    onClick = {
                                                        if (isSimulatingPlayback) {
                                                            isSimulatingPlayback = false
                                                            scope.launch { playbackProgress.snapTo(0f) }
                                                        } else {
                                                            isSimulatingPlayback = true
                                                            scope.launch {
                                                                playbackProgress.animateTo(
                                                                    targetValue = 1f,
                                                                    animationSpec = repeatable(
                                                                        iterations = 1,
                                                                        animation = tween(15000, easing = LinearEasing)
                                                                    )
                                                                )
                                                                isSimulatingPlayback = false
                                                                playbackProgress.snapTo(0f)
                                                            }
                                                        }
                                                    },
                                                    colors = IconButtonDefaults.iconButtonColors(
                                                        containerColor = if (isSimulatingPlayback) StudioAccent else StudioGold,
                                                        contentColor = StudioBlack
                                                    ),
                                                    modifier = Modifier.size(48.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (isSimulatingPlayback) Icons.Default.Stop else Icons.Default.PlayArrow,
                                                        contentDescription = null
                                                    )
                                                }
                                            }
                                        }

                                        // Progress Slider
                                        LinearProgressIndicator(
                                            progress = { playbackProgress.value },
                                            color = StudioGold,
                                            trackColor = StudioCardGray,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                        )

                                        // Beat indicator
                                        AudioVisualizer(isActive = isSimulatingPlayback)
                                    }
                                }

                                // Interactive Studio Mixer (Autotune, Pitch, Reverb)
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = StudioBlack),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "Studio Vocal Mixer",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = StudioGold
                                        )

                                        // Autotune
                                        Column {
                                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                                Text("Vocal Pitch Alignment (Autotune)", style = MaterialTheme.typography.labelSmall, color = StudioTextGray)
                                                Text("${(autotune * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = StudioGold)
                                            }
                                            Slider(
                                                value = autotune,
                                                onValueChange = { autotune = it },
                                                colors = SliderDefaults.colors(thumbColor = StudioGold, activeTrackColor = StudioGold)
                                            )
                                        }

                                        // Reverb
                                        Column {
                                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                                Text("Spatial Echo (Reverb)", style = MaterialTheme.typography.labelSmall, color = StudioTextGray)
                                                Text("${(reverb * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = StudioGold)
                                            }
                                            Slider(
                                                value = reverb,
                                                onValueChange = { reverb = it },
                                                colors = SliderDefaults.colors(thumbColor = StudioGold, activeTrackColor = StudioGold)
                                            )
                                        }

                                        // Bass Boost
                                        Column {
                                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                                Text("Boom Sub-Bass Level", style = MaterialTheme.typography.labelSmall, color = StudioTextGray)
                                                Text("${(bassBoost * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = StudioGold)
                                            }
                                            Slider(
                                                value = bassBoost,
                                                onValueChange = { bassBoost = it },
                                                colors = SliderDefaults.colors(thumbColor = StudioGold, activeTrackColor = StudioGold)
                                            )
                                        }
                                    }
                                }

                                // Output Lyrics & Layout
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = StudioBlack),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(
                                            text = "Production Layout",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = StudioAmber
                                        )

                                        Text(
                                            text = state.result.productionNotes,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = StudioTextGray,
                                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                                        )

                                        Divider(color = StudioCardGray)

                                        Text(
                                            text = "Chorus",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = StudioGold
                                        )

                                        Text(
                                            text = state.result.chorus,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = StudioTextWhite,
                                            lineHeight = 22.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )

                                        state.result.verses.forEachIndexed { i, verse ->
                                            Divider(color = StudioCardGray)
                                            Text(
                                                text = "Verse ${i + 1}",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Bold,
                                                color = StudioGold
                                            )
                                            Text(
                                                text = verse,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = StudioTextWhite,
                                                lineHeight = 22.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        is LyricUiState.Error -> {
                            Text(
                                text = state.message,
                                color = StudioAccent,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LocalBackgroundTrackCard(viewModel: MainViewModel) {
    val context = LocalContext.current
    val backgroundTrackUri by viewModel.backgroundTrackUri.collectAsState()
    val backgroundTrackName by viewModel.backgroundTrackName.collectAsState()
    val isBackgroundTrackPlaying by viewModel.isBackgroundTrackPlaying.collectAsState()
    val playBackgroundTrackDuringRecording by viewModel.playBackgroundTrackDuringRecording.collectAsState()

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val cursor = context.contentResolver.query(uri, null, null, null, null)
            val name = cursor?.use {
                if (it.moveToFirst()) {
                    val index = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index != -1) it.getString(index) else null
                } else null
            } ?: "Selected Audio"
            viewModel.setBackgroundTrack(uri, name)
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = StudioDarkGray),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.padding(vertical = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Title & Icon Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = StudioGold,
                        modifier = Modifier.size(24.dp)
                    )
                    Column {
                        Text(
                            text = "Local Background Track",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = StudioTextWhite
                        )
                        Text(
                            text = "Play custom instrumental while recording",
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioTextGray
                        )
                    }
                }
            }

            Divider(color = StudioCardGray)

            if (backgroundTrackUri == null) {
                // Empty state: select file
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(StudioCardGray.copy(alpha = 0.3f))
                        .border(
                            BorderStroke(1.dp, StudioCardGray),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { filePickerLauncher.launch("audio/*") },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FolderOpen,
                            contentDescription = null,
                            tint = StudioGold,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "Select Background Track from Device",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = StudioTextWhite
                        )
                        Text(
                            text = "Supports MP3, WAV, M4A",
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioTextGray
                        )
                    }
                }
            } else {
                // File loaded state
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioCardGray.copy(alpha = 0.3f))
                            .border(BorderStroke(1.dp, StudioGold.copy(alpha = 0.5f)), RoundedCornerShape(10.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = StudioGold,
                                modifier = Modifier.size(24.dp)
                            )
                            Column {
                                Text(
                                    text = backgroundTrackName ?: "Custom Background Track",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = StudioTextWhite,
                                    maxLines = 1
                                )
                                Text(
                                    text = "Ready to play",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioTextGray
                                )
                            }
                        }

                        IconButton(
                            onClick = { viewModel.clearBackgroundTrack() }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Remove background track",
                                tint = Color.Red.copy(alpha = 0.8f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Audio track playback controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                if (isBackgroundTrackPlaying) {
                                    viewModel.stopBackgroundTrack()
                                } else {
                                    viewModel.startBackgroundTrack()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isBackgroundTrackPlaying) StudioCardGray else StudioGold,
                                contentColor = if (isBackgroundTrackPlaying) StudioTextWhite else StudioBlack
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isBackgroundTrackPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isBackgroundTrackPlaying) "Stop Preview" else "Preview Track",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }

                        Button(
                            onClick = { filePickerLauncher.launch("audio/*") },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StudioCardGray,
                                contentColor = StudioTextWhite
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(38.dp)
                        ) {
                            Text(
                                text = "Change",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    // Checkbox option to auto-play this track during recording
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                viewModel.playBackgroundTrackDuringRecording.value =
                                    !playBackgroundTrackDuringRecording
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = playBackgroundTrackDuringRecording,
                            onCheckedChange = { checked ->
                                viewModel.playBackgroundTrackDuringRecording.value = checked
                            },
                            colors = CheckboxDefaults.colors(
                                checkedColor = StudioGold,
                                uncheckedColor = StudioTextGray,
                                checkmarkColor = StudioBlack
                            )
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Column {
                            Text(
                                text = "Play track automatically when recording starts",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = StudioTextWhite
                            )
                            Text(
                                text = "Listen and record your vocals in-sync",
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioTextGray
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MorningSongGeneratorDialog(
    profile: VoiceProfile,
    viewModel: MainViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val morningSongState by viewModel.morningSongState.collectAsState()
    val scope = rememberCoroutineScope()

    // Daily input states
    var weatherInput by remember { mutableStateOf("72°F, Warm & Sunrise Sunshine, gentle morning wind") }
    val calendarEvents = remember {
        mutableStateListOf(
            "09:00 AM - Morning Vocal Warmup",
            "11:30 AM - Studio Mixing & Lyric Review",
            "03:00 PM - Record Label Scouting Call"
        )
    }
    var newEventText by remember { mutableStateOf("") }
    var notesInput by remember { mutableStateOf("Daily Focus: Breathe deeply, hit the high baritone range, and finish the EP demo tracks.") }
    var alarmEnabled by remember { mutableStateOf(true) }

    // Simulation states
    var isSimulatingAutomation by remember { mutableStateOf(false) }
    var automationStep by remember { mutableStateOf("") }

    // Virtual Mixer Knobs
    var autotune by remember { mutableFloatStateOf(0.8f) }
    var warmthBoost by remember { mutableFloatStateOf(0.7f) }
    var morningReverb by remember { mutableFloatStateOf(0.5f) }
    var echoDelay by remember { mutableFloatStateOf(0.3f) }

    // Dynamic Player simulation state
    var isSimulatingPlayback by remember { mutableStateOf(false) }
    val playbackProgress = remember { Animatable(0f) }

    // Sound alert toast simulation state
    var showToastMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(showToastMessage) {
        if (showToastMessage != null) {
            delay(2500)
            showToastMessage = null
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .clip(RoundedCornerShape(24.dp)),
            color = StudioDarkGray,
            contentColor = StudioTextWhite
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Header with Sunrise Icon & Warm orange color
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.WbSunny,
                                contentDescription = "Morning Sunrise",
                                tint = Color(0xFFFF9800),
                                modifier = Modifier.size(28.dp)
                            )
                            Column {
                                Text(
                                    text = "Sunrise Studio",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFF9800)
                                )
                                Text(
                                    text = "Daily Morning Auto-Song for ${profile.profileName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioTextGray
                                )
                            }
                        }

                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = StudioTextGray)
                        }
                    }

                    Divider(color = StudioCardGray)

                    // Automation Simulator Block
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFF9800).copy(alpha = 0.08f)),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFFF9800).copy(alpha = 0.25f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = Color(0xFFFFC107),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Morning Wake-Up Automation",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFFFC107)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (alarmEnabled) Color(0xFF4CAF50).copy(alpha = 0.2f) else StudioCardGray)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (alarmEnabled) "Auto-Sync ON" else "Auto-Sync OFF",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (alarmEnabled) Color(0xFF8BC34A) else StudioTextGray
                                    )
                                }
                            }

                            Text(
                                text = "Every morning when your alarm goes off, Vocal Lab reads your calendar, pulls local weather, and writes a tailored song on the fly.",
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioTextGray
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = {
                                        scope.launch {
                                            isSimulatingAutomation = true
                                            automationStep = "⏰ Checking morning schedule..."
                                            delay(1000)
                                            automationStep = "⛅ Retrieving local weather conditions..."
                                            delay(1000)
                                            automationStep = "📝 Pulling daily headlines & personal notes..."
                                            delay(1000)
                                            automationStep = "🎤 Tailoring to voice model: ${profile.profileName}..."
                                            delay(800)
                                            isSimulatingAutomation = false
                                            automationStep = ""
                                            viewModel.generateMorningSong(profile, weatherInput, calendarEvents, notesInput)
                                        }
                                    },
                                    enabled = !isSimulatingAutomation && morningSongState !is LyricUiState.Loading,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFFF9800),
                                        contentColor = StudioBlack
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1f).height(34.dp)
                                ) {
                                    Text(
                                        text = if (isSimulatingAutomation) "Simulating..." else "Simulate Morning Trigger",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }

                                OutlinedButton(
                                    onClick = { alarmEnabled = !alarmEnabled },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioTextWhite),
                                    border = BorderStroke(1.dp, StudioCardGray),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Text(
                                        text = if (alarmEnabled) "Disable Auto" else "Enable Auto",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            if (automationStep.isNotEmpty()) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        color = Color(0xFFFF9800),
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = automationStep,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFFFC107),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    // 1. Weather Context
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.WbSunny, contentDescription = null, tint = Color(0xFFFFB300), modifier = Modifier.size(16.dp))
                            Text(
                                text = "1. Today's Weather Report",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = StudioTextWhite
                            )
                        }
                        OutlinedTextField(
                            value = weatherInput,
                            onValueChange = { weatherInput = it },
                            placeholder = { Text("e.g. 68°F, Rainy, Moody skies") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFFFF9800),
                                unfocusedBorderColor = StudioCardGray,
                                focusedTextColor = StudioTextWhite,
                                unfocusedTextColor = StudioTextWhite
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("morning_weather_input")
                        )
                    }

                    // 2. Calendar Schedule
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.DateRange, contentDescription = null, tint = Color(0xFFFF9800), modifier = Modifier.size(16.dp))
                            Text(
                                text = "2. Today's Calendar Schedule",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = StudioTextWhite
                            )
                        }

                        // Schedule list
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(StudioCardGray.copy(alpha = 0.2f))
                                .border(BorderStroke(1.dp, StudioCardGray), RoundedCornerShape(10.dp))
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (calendarEvents.isEmpty()) {
                                Text(
                                    text = "No calendar events added. (Free Day!)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioTextGray,
                                    modifier = Modifier.padding(6.dp)
                                )
                            } else {
                                calendarEvents.forEachIndexed { index, event ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "• $event",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = StudioTextWhite,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = { calendarEvents.removeAt(index) },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Remove event",
                                                tint = StudioAccent.copy(alpha = 0.7f),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Divider(color = StudioCardGray.copy(alpha = 0.4f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = newEventText,
                                    onValueChange = { newEventText = it },
                                    placeholder = { Text("e.g. 05:00 PM - Record Backup Vocals") },
                                    textStyle = MaterialTheme.typography.bodySmall,
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = Color(0xFFFF9800),
                                        unfocusedBorderColor = StudioCardGray,
                                        focusedTextColor = StudioTextWhite,
                                        unfocusedTextColor = StudioTextWhite
                                    ),
                                    modifier = Modifier.weight(1f).height(46.dp)
                                )
                                Button(
                                    onClick = {
                                        if (newEventText.isNotBlank()) {
                                            calendarEvents.add(newEventText.trim())
                                            newEventText = ""
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = StudioCardGray,
                                        contentColor = StudioTextWhite
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.height(46.dp)
                                ) {
                                    Text("+ Add", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }

                    // 3. Daily Notes & Headlines
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.EditNote, contentDescription = null, tint = Color(0xFFFF9800), modifier = Modifier.size(16.dp))
                            Text(
                                text = "3. Daily Notes & Local Headlines",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = StudioTextWhite
                            )
                        }
                        OutlinedTextField(
                            value = notesInput,
                            onValueChange = { notesInput = it },
                            placeholder = { Text("Enter headlines, notes, or focus parameters...") },
                            maxLines = 3,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFFFF9800),
                                unfocusedBorderColor = StudioCardGray,
                                focusedTextColor = StudioTextWhite,
                                unfocusedTextColor = StudioTextWhite
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("morning_notes_input")
                        )
                    }

                    // Submit Trigger
                    Button(
                        onClick = {
                            viewModel.generateMorningSong(profile, weatherInput, calendarEvents, notesInput)
                        },
                        enabled = weatherInput.isNotBlank() && morningSongState !is LyricUiState.Loading && !isSimulatingAutomation,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFF9800),
                            contentColor = StudioBlack
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("submit_morning_song")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null)
                            Text("Auto-Compose Morning Song", fontWeight = FontWeight.Bold)
                        }
                    }

                    Divider(color = StudioCardGray)

                    // Results Deck
                    AnimatedContent(
                        targetState = morningSongState,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "morning_lyric_display"
                    ) { state ->
                        when (state) {
                            is LyricUiState.Idle -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Click Compose or Simulate to hear your customized morning tracks!",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = StudioTextGray,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                            is LyricUiState.Loading -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(color = Color(0xFFFF9800))
                                    Text(
                                        text = "Weaving weather forecasts & events into lyrics...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color(0xFFFF9800),
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                            is LyricUiState.Success -> {
                                val result = state.result
                                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                    // Player Deck
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = StudioBlack),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, Color(0xFFFF9800).copy(alpha = 0.3f))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column {
                                                    Text(
                                                        text = result.title,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFFFF9800)
                                                    )
                                                    Text(
                                                        text = "Sunrise Mix • Vocal: ${profile.profileName}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = StudioTextGray
                                                    )
                                                }

                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(Color(0xFFFF9800).copy(alpha = 0.15f))
                                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                                        .clickable {
                                                            isSimulatingPlayback = !isSimulatingPlayback
                                                            if (isSimulatingPlayback) {
                                                                scope.launch {
                                                                    playbackProgress.snapTo(0f)
                                                                    playbackProgress.animateTo(
                                                                        targetValue = 1f,
                                                                        animationSpec = tween(durationMillis = 15000, easing = LinearEasing)
                                                                    )
                                                                    isSimulatingPlayback = false
                                                                }
                                                            } else {
                                                                scope.launch { playbackProgress.stop() }
                                                            }
                                                        }
                                                ) {
                                                    Row(
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Icon(
                                                            imageVector = if (isSimulatingPlayback) Icons.Default.Stop else Icons.Default.PlayArrow,
                                                            contentDescription = "Preview Playback",
                                                            tint = Color(0xFFFF9800),
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                        Text(
                                                            text = if (isSimulatingPlayback) "Stop" else "Listen",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = Color(0xFFFF9800),
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }

                                            // Progress Bar
                                            LinearProgressIndicator(
                                                progress = { playbackProgress.value },
                                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                                color = Color(0xFFFF9800),
                                                trackColor = StudioCardGray
                                            )

                                            // Animated Waveform
                                            Row(
                                                modifier = Modifier.fillMaxWidth().height(24.dp),
                                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                val waveCount = 28
                                                repeat(waveCount) { index ->
                                                    val randomHeight = if (isSimulatingPlayback) {
                                                        val heightState = remember { mutableStateOf(0.1f) }
                                                        LaunchedEffect(isSimulatingPlayback) {
                                                            while (isSimulatingPlayback) {
                                                                delay(Random.nextLong(100, 300))
                                                                heightState.value = Random.nextFloat().coerceIn(0.1f, 1f)
                                                            }
                                                            heightState.value = 0.1f
                                                        }
                                                        heightState.value
                                                    } else 0.1f

                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .fillMaxHeight(randomHeight)
                                                            .clip(RoundedCornerShape(1.dp))
                                                            .background(
                                                                Brush.verticalGradient(
                                                                    colors = listOf(Color(0xFFFF9800), Color(0xFFFFC107))
                                                                )
                                                            )
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Interactive Virtual Soundboard Knobs / Controls
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = StudioDarkGray),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, StudioCardGray)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(Icons.Default.Tune, contentDescription = null, tint = Color(0xFFFF9800), modifier = Modifier.size(16.dp))
                                                Text(
                                                    text = "Sunrise Voice Synthesis Engine",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = StudioTextWhite
                                                )
                                            }

                                            Divider(color = StudioCardGray.copy(alpha = 0.3f))

                                            // Autotune
                                            Column {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text("Dynamic Autotune", style = MaterialTheme.typography.labelSmall, color = StudioTextGray)
                                                    Text("${(autotune * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFF9800), fontWeight = FontWeight.Bold)
                                                }
                                                Slider(
                                                    value = autotune,
                                                    onValueChange = { autotune = it },
                                                    colors = SliderDefaults.colors(
                                                        activeTrackColor = Color(0xFFFF9800),
                                                        inactiveTrackColor = StudioCardGray,
                                                        thumbColor = Color(0xFFFFC107)
                                                    )
                                                )
                                            }

                                            // Warmth Boost
                                            Column {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text("Analog Warmth Boost", style = MaterialTheme.typography.labelSmall, color = StudioTextGray)
                                                    Text("${(warmthBoost * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFF9800), fontWeight = FontWeight.Bold)
                                                }
                                                Slider(
                                                    value = warmthBoost,
                                                    onValueChange = { warmthBoost = it },
                                                    colors = SliderDefaults.colors(
                                                        activeTrackColor = Color(0xFFFF9800),
                                                        inactiveTrackColor = StudioCardGray,
                                                        thumbColor = Color(0xFFFFC107)
                                                    )
                                                )
                                            }

                                            // Reverb
                                            Column {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text("Morning Glow Reverb", style = MaterialTheme.typography.labelSmall, color = StudioTextGray)
                                                    Text("${(morningReverb * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFF9800), fontWeight = FontWeight.Bold)
                                                }
                                                Slider(
                                                    value = morningReverb,
                                                    onValueChange = { morningReverb = it },
                                                    colors = SliderDefaults.colors(
                                                        activeTrackColor = Color(0xFFFF9800),
                                                        inactiveTrackColor = StudioCardGray,
                                                        thumbColor = Color(0xFFFFC107)
                                                    )
                                                )
                                            }
                                        }
                                    }

                                    // Alarm Ringtone Save Actions
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = { showToastMessage = "Saved to alarm ringtones successfully!" },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9800), contentColor = StudioBlack),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.weight(1f).height(40.dp)
                                        ) {
                                            Text("Set Alarm", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                        }

                                        Button(
                                            onClick = { showToastMessage = "Morning track saved to music files!" },
                                            colors = ButtonDefaults.buttonColors(containerColor = StudioCardGray, contentColor = StudioTextWhite),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.weight(1f).height(40.dp)
                                        ) {
                                            Text("Save Song", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                        }

                                        Button(
                                            onClick = {
                                                try {
                                                    val song = result
                                                    val versesText = song.verses.mapIndexed { index, verse -> "Verse ${index + 1}:\n$verse" }.joinToString("\n\n")
                                                    val songShareBody = """
                                                        🎵 DAILY MORNING SONG: ${song.title}
                                                        Vocal Profile Model: ${profile.profileName}
                                                        Style Tag: ${profile.styleTag}
                                                        
                                                        $versesText
                                                        
                                                        Chorus:
                                                        ${song.chorus}
                                                        
                                                        Production Notes:
                                                        ${song.productionNotes}
                                                        
                                                        Generated dynamically with Country Rap Studio! 🤠🔥
                                                    """.trimIndent()
                                                    
                                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                                        type = "text/plain"
                                                        putExtra(Intent.EXTRA_SUBJECT, "My Morning Song: ${song.title}")
                                                        putExtra(Intent.EXTRA_TEXT, songShareBody)
                                                    }
                                                    context.startActivity(Intent.createChooser(intent, "Share Morning Song"))
                                                } catch (e: Exception) {
                                                    android.widget.Toast.makeText(context, "Error sharing morning song: ${e.message}", android.widget.Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = StudioGold, contentColor = StudioBlack),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.weight(1f).height(40.dp)
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Text("Share", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    }

                                    // Generated Morning Lyrics Text View
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(StudioBlack.copy(alpha = 0.5f))
                                            .border(BorderStroke(1.dp, StudioCardGray), RoundedCornerShape(12.dp))
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(
                                            text = "Tailored Lyrics for Today",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFFF9800)
                                        )

                                        result.verses.forEachIndexed { i, verse ->
                                            Column {
                                                Text(
                                                    text = "Verse ${i + 1}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFFFFC107)
                                                )
                                                Text(
                                                    text = verse,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = StudioTextWhite,
                                                    modifier = Modifier.padding(top = 4.dp)
                                                )
                                            }
                                        }

                                        Column {
                                            Text(
                                                text = "Chorus",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFFFC107)
                                            )
                                            Text(
                                                text = result.chorus,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = StudioTextWhite,
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier.padding(top = 4.dp)
                                            )
                                        }

                                        Divider(color = StudioCardGray.copy(alpha = 0.3f))

                                        Column {
                                            Text(
                                                text = "Production Guide",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFFF9800)
                                            )
                                            Text(
                                                text = result.productionNotes,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = StudioTextGray,
                                                modifier = Modifier.padding(top = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            is LyricUiState.Error -> {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = StudioAccent.copy(alpha = 0.15f)),
                                    border = BorderStroke(1.dp, StudioAccent),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Composition Interrupted",
                                            color = StudioAccent,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        Text(
                                            text = state.message,
                                            color = StudioTextWhite,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                        Button(
                                            onClick = { viewModel.generateMorningSong(profile, weatherInput, calendarEvents, notesInput) },
                                            colors = ButtonDefaults.buttonColors(containerColor = StudioAccent, contentColor = StudioTextWhite),
                                            shape = RoundedCornerShape(6.dp),
                                            modifier = Modifier.height(30.dp)
                                        ) {
                                            Text("Retry Composition", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(40.dp))
                }

                // Toast Notification Overlay
                showToastMessage?.let { msg ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = 32.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Surface(
                            color = Color(0xFF2E7D32),
                            contentColor = Color.White,
                            shape = RoundedCornerShape(8.dp),
                            tonalElevation = 6.dp
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

// CONTEST & ARENA STRUCTURES
data class ContestSong(
    val id: String,
    val title: String,
    val artistName: String,
    val styleTag: String,
    val initialVotes: Int,
    val verses: List<String>,
    val chorus: String,
    val aiJudgeReview: String,
    val productionNotes: String,
    val genre: String
)

@Composable
fun ContestArenaTab(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedGenre by remember { mutableStateOf("Country Drill") }
    var expandedSongId by remember { mutableStateOf<String?>(null) }
    var activePlayingSongId by remember { mutableStateOf<String?>(null) }
    var votedSongIds by remember { mutableStateOf(setOf<String>()) }
    var showPaywallDialog by remember { mutableStateOf(false) }
    var showSubmitSuccessDialog by remember { mutableStateOf(false) }
    var selectedProfileForSubmission by remember { mutableStateOf<VoiceProfile?>(null) }
    val voiceProfiles by viewModel.voiceProfiles.collectAsState()

    // Base Weekly Contest Songs
    val initialSongs = remember {
        listOf(
            ContestSong(
                id = "cd_1",
                title = "Banjo On Drill",
                artistName = "Young Outlaw",
                styleTag = "Banjo Licks + 808 Drill",
                initialVotes = 1242,
                verses = listOf(
                    "Riding down the dusty road with a high-hat tickin'",
                    "Underneath the neon sign where the trap beat's kickin'",
                    "Spit fire on the banjo, 808 is thumpin'",
                    "Outlaw in the saddle, got the whole town jumpin'"
                ),
                chorus = "We got the banjo on drill, boots in the dirt\nHustling on the range till our fingers start to hurt",
                aiJudgeReview = "★ AI ANALYSIS: Excellent acoustic instrument tracking. The fast 16th-note banjo plucks synchronize flawlessly with the 140bpm drill snare rolls. Dynamic contrast is peak hybrid quality.",
                productionNotes = "Engineered with 808 Sub Boost and Stereo Acoustic Spacing.",
                genre = "Country Drill"
            ),
            ContestSong(
                id = "cd_2",
                title = "Saddle & Snare",
                artistName = "Lil Lasso",
                styleTag = "Acoustic Slide + UK Drill",
                initialVotes = 918,
                verses = listOf(
                    "Got the lasso in my hand, sliding down the lane",
                    "Rapping bout my struggles, rapping bout the rain",
                    "Deep bass under my stirrup, drill beats in my head",
                    "Living in the wild west, chasing golden bread"
                ),
                chorus = "Saddle up the snare, feel the country beat drop\nWe started from the farm and we headed to the top",
                aiJudgeReview = "★ AI ANALYSIS: High vocal energy. The slide-guitar loop gives the track a traditional western feel, while the staggered hi-hat patterns ground it firmly in modern UK drill.",
                productionNotes = "Tuned with Autotune Pro and Deep Vocal Saturation.",
                genre = "Country Drill"
            ),
            ContestSong(
                id = "ht_1",
                title = "Neon Lights & Trap Beats",
                artistName = "Whiskey Willie",
                styleTag = "Fiddle + Hi-Hat Rolls",
                initialVotes = 1450,
                verses = listOf(
                    "Pouring double whiskey under neon amber glow",
                    "Trap beats in the jukebox, fiddle playing slow",
                    "Bassline vibrating the wooden bar-room floor",
                    "Outlaw country rappers knocking down the door"
                ),
                chorus = "Under neon lights, trap beats playing loud\nSaddle up with bass, singing to the crowd",
                aiJudgeReview = "★ AI ANALYSIS: Spectacular integration of a lively honky-tonk fiddle riff over a heavy Atlanta trap sub-bass. The vocal flow mirrors traditional spoken country but locks perfectly to the grid.",
                productionNotes = "Features Pitch-Correction Max and Saloon Reverb preset.",
                genre = "Honky Tonk Trap"
            ),
            ContestSong(
                id = "ht_2",
                title = "Saloon Shakedown",
                artistName = "MC Cowboy",
                styleTag = "Upbeat Fiddle + Trap snare",
                initialVotes = 812,
                verses = listOf(
                    "Stomping boots on floorboards, kicking up the dust",
                    "In this hybrid rhythm we put all our trust",
                    "Spinning round the saloon, high-hats in the air",
                    "Slamming down the moonshine, wild country flare"
                ),
                chorus = "Saloon shakedown, cowboy trap is in the house\nWe got the whole county active, quiet as a mouse",
                aiJudgeReview = "★ AI ANALYSIS: Dynamic rhythmic bounce. The syncopated snare rolls highlight the saloon atmosphere, providing a highly danceable groove that stands out in the leaderboard.",
                productionNotes = "Mastered with High-Frequency Clarity and 808 Soft Glide.",
                genre = "Honky Tonk Trap"
            ),
            ContestSong(
                id = "om_1",
                title = "Lone Rider Anthem",
                artistName = "Cody Colder",
                styleTag = "Guitar Strum + Autotune Melody",
                initialVotes = 1105,
                verses = listOf(
                    "Lonely desert highway, wind is howling cold",
                    "Riding with a secret that has never been told",
                    "Autotuned confessions flowing down the trail",
                    "Saddlebags are heavy, riding through the gale"
                ),
                chorus = "I am a lone rider, singing in the dark\nHeavy trap melodies leaving quite a mark",
                aiJudgeReview = "★ AI ANALYSIS: Heartfelt acoustic guitar loops. The heavily auto-tuned vocal performance creates an evocative, melancholic mood that pairs beautifully with the simple drum sequencing.",
                productionNotes = "Equipped with Autotune Pro and Spacing Echo.",
                genre = "Outlaw Melodic"
            ),
            ContestSong(
                id = "om_2",
                title = "Gravel Road Melodies",
                artistName = "Sierra Trap",
                styleTag = "Melodic Trap + Slide Guitar",
                initialVotes = 1055,
                verses = listOf(
                    "Driving on the gravel, dust is in the wind",
                    "Thinking bout the places where we've always been",
                    "Melodic trap vocals rising to the sky",
                    "Country music vibes that will never die"
                ),
                chorus = "Gravel road melodies playing on the radio\nHeavy southern traps beating everywhere we go",
                aiJudgeReview = "★ AI ANALYSIS: Exceptional vocal harmony modeling. The layering of slide guitar over smooth R&B-style country trap melodies gives this song a highly polished, commercially viable sound.",
                productionNotes = "Tuned with Chorus FX and Stereo Slapback Delay.",
                genre = "Outlaw Melodic"
            ),
            ContestSong(
                id = "st_1",
                title = "Muddy Waters Flow",
                artistName = "Swamp King",
                styleTag = "Resonator Slide + Southern Trap",
                initialVotes = 1390,
                verses = listOf(
                    "Muddy bayou swamp water, gators in the brush",
                    "Southern slide resonator, riding on the rush",
                    "Trap beats bumping heavy, shaking up the trees",
                    "Spitting country fire, blowing in the breeze"
                ),
                chorus = "Muddy waters flow, southern trap is on the rise\nFeel the heavy bassline open up your eyes",
                aiJudgeReview = "★ AI ANALYSIS: Deeply atmospheric. The gritty resonator slide-guitar loop delivers raw southern flavor, punctuated beautifully by a thunderous 808 kick that shakes the sub-woofers.",
                productionNotes = "Processed with Vintage Tape Distortion and Sub-Bass Maximizer.",
                genre = "Southern Trap"
            ),
            ContestSong(
                id = "st_2",
                title = "Creek Bed Hustle",
                artistName = "Big Buck",
                styleTag = "Gritty Slide + Heavy 808s",
                initialVotes = 970,
                verses = listOf(
                    "Gold in the creek bed, hustle on my mind",
                    "Deep in the forest, gold is what I find",
                    "Heavy trap patterns driving down the track",
                    "Cowboy hat tilted, never looking back"
                ),
                chorus = "Creek bed hustle, country trap is in my veins\nOutlaw music rising, breaking all the chains",
                aiJudgeReview = "★ AI ANALYSIS: Solid rhythmic execution. Standard 808 flow with strong country grit. The vocal delivery is punchy and fits the outlaw trap aesthetic beautifully.",
                productionNotes = "Features High Gain Limiter and Vocal Double Tracking.",
                genre = "Southern Trap"
            )
        )
    }

    // Stateful votes tracker
    val songVotesState = remember { mutableStateMapOf<String, Int>().apply {
        initialSongs.forEach { put(it.id, it.initialVotes) }
    }}

    // Current list sorted dynamically by votes
    val filteredSongs = remember(selectedGenre, songVotesState) {
        initialSongs.filter { it.genre == selectedGenre }
            .sortedByDescending { songVotesState[it.id] ?: 0 }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBlack)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Header Hero Banner
        item {
            Spacer(modifier = Modifier.height(16.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(StudioCardGray, Color(0xFF1F1C18), StudioBlack)
                        )
                    )
                    .border(1.dp, StudioGold.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                    .padding(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = "Showdown Gold Trophy",
                        tint = StudioGold,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "WEEKLY CONTEST ARENA",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = StudioGold,
                            letterSpacing = 1.5.sp
                        )
                        Text(
                            text = "Vote for the ultimate Country-Rap hybrids",
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioTextGray
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Active Theme Card
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(StudioBlack.copy(alpha = 0.6f))
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "ACTIVE THEME:",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = StudioAmber
                        )
                        Text(
                            text = "Dust Storms & Drill Beats",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = StudioTextWhite
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "WEEKLY PRIZE:",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = StudioGold
                        )
                        Text(
                            text = "1 Mo. VIP Premium + $500",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = StudioTextWhite
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Timer & Rules
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = StudioAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Closes in: 2 days, 14 hours",
                            style = MaterialTheme.typography.labelMedium,
                            color = StudioTextGray,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = "1 Free Vote/Day",
                        style = MaterialTheme.typography.labelMedium,
                        color = StudioAccent,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // 2. Genre Guide Navigation Chips
        item {
            Column {
                Text(
                    text = "SELECT SUB-GENRE LEADERBOARD",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = StudioTextGray,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val genres = listOf("Country Drill", "Honky Tonk Trap", "Outlaw Melodic", "Southern Trap")
                    genres.forEach { genre ->
                        val isSelected = selectedGenre == genre
                        Surface(
                            onClick = {
                                selectedGenre = genre
                                expandedSongId = null
                                activePlayingSongId = null
                            },
                            color = if (isSelected) StudioGold else StudioCardGray,
                            contentColor = if (isSelected) StudioBlack else StudioTextWhite,
                            shape = RoundedCornerShape(20.dp),
                            border = if (isSelected) null else BorderStroke(1.dp, StudioTextGray.copy(alpha = 0.2f)),
                            modifier = Modifier.testTag("genre_tab_$genre")
                        ) {
                            Text(
                                text = genre,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. Leaderboard list entries
        items(filteredSongs.size) { index ->
            val song = filteredSongs[index]
            val isExpanded = expandedSongId == song.id
            val isPlaying = activePlayingSongId == song.id
            val hasVoted = votedSongIds.contains(song.id)
            val currentVotes = songVotesState[song.id] ?: song.initialVotes

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(StudioCardGray)
                    .border(
                        width = if (index == 0) 1.5.dp else 1.dp,
                        color = if (index == 0) StudioGold else StudioTextGray.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Rank Badge
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                when (index) {
                                    0 -> StudioGold
                                    1 -> Color(0xFFC0C0C0)
                                    2 -> Color(0xFFCD7F32)
                                    else -> StudioBlack
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "#${index + 1}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = if (index <= 2) StudioBlack else StudioTextWhite
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    // Song Info
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = StudioTextWhite
                        )
                        Text(
                            text = "by ${song.artistName} • ${song.styleTag}",
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioTextGray
                        )
                    }

                    // Votes Display
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "$currentVotes",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = if (index == 0) StudioGold else StudioTextWhite
                        )
                        Text(
                            text = "votes",
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioTextGray
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Play & Vote Control Buttons Deck
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Preview Button
                    Button(
                        onClick = {
                            expandedSongId = if (isExpanded) null else song.id
                            if (expandedSongId != song.id) {
                                activePlayingSongId = null
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isExpanded) StudioBlack else StudioDarkGray,
                            contentColor = StudioTextWhite
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .testTag("preview_btn_${song.id}")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isExpanded) "Hide Lyrics" else "Play & Analyze",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Vote Button
                    Button(
                        onClick = {
                            if (!hasVoted) {
                                votedSongIds = votedSongIds + song.id
                                songVotesState[song.id] = currentVotes + 1
                                android.widget.Toast.makeText(context, "Vote casted successfully for ${song.title}!", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        },
                        enabled = !hasVoted,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (hasVoted) Color(0xFF1B5E20) else StudioGold,
                            contentColor = if (hasVoted) Color.White else StudioBlack,
                            disabledContainerColor = Color(0xFF2E7D32).copy(alpha = 0.5f),
                            disabledContentColor = Color.White.copy(alpha = 0.8f)
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .testTag("vote_btn_${song.id}")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (hasVoted) Icons.Default.CheckCircle else Icons.Default.ThumbUp,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (hasVoted) "Voted ✓" else "Vote Song",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Expanded Section: Animated Audio Simulation, Full Lyrics, and AI critic breakdown
                AnimatedVisibility(
                    visible = isExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                    ) {
                        Divider(color = StudioTextGray.copy(alpha = 0.15f), modifier = Modifier.padding(vertical = 8.dp))

                        // Audio Player Simulation
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(StudioBlack)
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { activePlayingSongId = if (isPlaying) null else song.id },
                                colors = IconButtonDefaults.iconButtonColors(
                                    containerColor = if (isPlaying) StudioAccent else StudioGold,
                                    contentColor = StudioBlack
                                ),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                    contentDescription = "Simulate Playback"
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isPlaying) "SIMULATING COMPLETED SONG PLAYBACK..." else "SIMULATED AUDIO PLAYER",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isPlaying) StudioAccent else StudioTextGray,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                // Waveform or Progress representation
                                if (isPlaying) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.height(18.dp)
                                    ) {
                                        repeat(18) { index ->
                                            val animatedHeight = rememberInfiniteTransition().animateFloat(
                                                initialValue = 3f,
                                                targetValue = Random.nextInt(8, 18).toFloat(),
                                                animationSpec = infiniteRepeatable(
                                                    animation = tween(Random.nextInt(200, 450), easing = FastOutSlowInEasing),
                                                    repeatMode = RepeatMode.Reverse
                                                )
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .width(3.dp)
                                                    .height(animatedHeight.value.dp)
                                                    .background(StudioAccent)
                                            )
                                        }
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(StudioTextGray.copy(alpha = 0.2f))
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Lyrics Block
                        Text(
                            text = "SONG LYRICS:",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = StudioGold
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(StudioBlack.copy(alpha = 0.4f))
                                .padding(8.dp)
                        ) {
                            song.verses.forEach { verse ->
                                Text(
                                    text = verse,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StudioTextWhite,
                                    modifier = Modifier.padding(bottom = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "CHORUS:\n${song.chorus}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = StudioAmber
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // AI Executive Judge Review Panel
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF211510))
                                .border(1.dp, StudioAmber.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "AI EXECUTIVE CRITIC PANEL",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Black,
                                color = StudioAmber
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = song.aiJudgeReview,
                                style = MaterialTheme.typography.bodySmall,
                                color = StudioTextWhite
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "PROD NOTES: ${song.productionNotes}",
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioTextGray,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // 4. Submit Your Song Section (Paywall Entrance)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF161005), StudioBlack)
                        )
                    )
                    .border(1.dp, StudioAmber.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Campaign,
                    contentDescription = null,
                    tint = StudioGold,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "SUBMIT YOUR OWN SONG TO THE ARENA",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = StudioTextWhite
                )
                Text(
                    text = "Compete against local artists in the weekly hybrid showdown to win 1 month of free VIP Premium + featured spots!",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioTextGray,
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (voiceProfiles.isEmpty()) {
                    Text(
                        text = "⚠️ You must first record a vocal track and save a Voice Profile in the Vocal Booth to participate!",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    // Profile Select Dropdown simulator
                    Text(
                        text = "SELECT YOUR VOICE CONTESTANT:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = StudioGold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        voiceProfiles.forEach { profile ->
                            val isSelected = selectedProfileForSubmission?.voiceId == profile.voiceId
                            Surface(
                                onClick = { selectedProfileForSubmission = profile },
                                color = if (isSelected) StudioGold else StudioCardGray,
                                contentColor = if (isSelected) StudioBlack else StudioTextWhite,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (isSelected) StudioGold else StudioTextGray.copy(alpha = 0.2f)),
                                modifier = Modifier.padding(bottom = 8.dp)
                            ) {
                                Text(
                                    text = profile.profileName,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = {
                            if (selectedProfileForSubmission != null) {
                                showPaywallDialog = true
                            } else {
                                android.widget.Toast.makeText(context, "Please select a voice profile first!", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = StudioAccent, contentColor = StudioTextWhite),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("submit_to_contest_btn")
                    ) {
                        Text(
                            text = "Submit to Weekly Arena (VIP Required)",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }

    // INTERACTIVE PROFIT-MAXIMIZING PAYWALL DIALOG
    if (showPaywallDialog) {
        Dialog(onDismissRequest = { showPaywallDialog = false }) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(),
                shape = RoundedCornerShape(16.dp),
                color = StudioDarkGray
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Header Badge
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(StudioGold)
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "👑 COUNTRY-RAP VIP ARENA",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Black,
                            color = StudioBlack
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Unlock Unlimited Star Features",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = StudioTextWhite,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Submit tracks to win weekly ${'$'}500 cash payouts and premium promotion! Your trial is free for 7 days, then only ${'$'}4.99/mo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTextGray,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Profit-maximizing features breakdown
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val features = listOf(
                            "🏆 Unlimited Weekly Contest Submissions",
                            "🔥 Advanced AI Style Models (Drill, Honky Tonk, Outlaw)",
                            "💎 High-Fidelity WAV & STEM Audio Export",
                            "⚡ Priority AI Processing Speed (10x Faster)",
                            "🎧 Studio Reverb & Pitch-Correction Pro Presets",
                            "🚫 100% Ad-Free Studio Recording Lounge"
                        )
                        features.forEach { feature ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = feature,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = StudioTextWhite
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Action Buttons
                    Button(
                        onClick = {
                            showPaywallDialog = false
                            showSubmitSuccessDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = StudioGold, contentColor = StudioBlack),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("activate_vip_btn")
                    ) {
                        Text(
                            text = "Start 7-Day Free Trial & Submit Song",
                            fontWeight = FontWeight.Black,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    TextButton(onClick = { showPaywallDialog = false }) {
                        Text(
                            text = "Maybe Later",
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioTextGray,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    // SUBMISSION SUCCESS DIALOG
    if (showSubmitSuccessDialog) {
        Dialog(onDismissRequest = { showSubmitSuccessDialog = false }) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(),
                shape = RoundedCornerShape(16.dp),
                color = StudioDarkGray
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = StudioGold,
                        modifier = Modifier.size(54.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Song Submitted to Weekly Showdown!",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = StudioTextWhite,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    val selectedName = selectedProfileForSubmission?.profileName ?: "My Track"
                    Text(
                        text = "Congratulations! Your Voice Profile '${selectedName}' has been entered into the active 'Dust Storms & Drill Beats' Contest.\n\nYour 7-Day VIP Free Trial has been activated successfully! You now have unlimited voting, entries, and premium vocal FX presets.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTextGray,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = { showSubmitSuccessDialog = false },
                        colors = ButtonDefaults.buttonColors(containerColor = StudioGold, contentColor = StudioBlack),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("success_dialog_done_btn")
                    ) {
                        Text(
                            text = "Awesome, Back to Arena!",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}

