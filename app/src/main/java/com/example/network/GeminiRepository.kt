package com.example.network

import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import com.example.audio.AudioSpectralAnalyzer
import com.example.audio.SpectralMetrics
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class VocalAnalysisResult(
    val recommendedGenre: String,
    val confidence: Float,
    val analysis: String,
    val alternativeGenres: List<String>,
    val vocalTags: List<String>,
    var spectralMetrics: SpectralMetrics? = null
)

data class LyricGenerationResult(
    val title: String,
    val verses: List<String>,
    val chorus: String,
    val productionNotes: String
)

class GeminiRepository {

    private val apiService = GeminiApiService.create()
    private val gson = Gson()
    private val spectralAnalyzer = AudioSpectralAnalyzer()

    /**
     * Sends the recorded vocal file to Gemini to analyze the vocal characteristics and recommend genres.
     */
    suspend fun analyzeVoice(audioFile: File, artistName: String): VocalAnalysisResult = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        
        // 1. First, run local DSP spectral analysis on the physical audio file
        val metrics = try {
            spectralAnalyzer.analyzeAudioFile(audioFile)
        } catch (e: Exception) {
            Log.e("GeminiRepository", "Error running spectral analysis on audio file", e)
            null
        }

        // If the key is empty, default to mock or fallback
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.w("GeminiRepository", "GEMINI_API_KEY is not set or is placeholder, using fallback analysis.")
            return@withContext getMockAnalysis(artistName, metrics)
        }

        try {
            if (!audioFile.exists()) {
                Log.e("GeminiRepository", "Audio file does not exist: ${audioFile.absolutePath}")
                return@withContext getMockAnalysis(artistName, metrics)
            }

            val fileBytes = audioFile.readBytes()
            val base64Data = Base64.encodeToString(fileBytes, Base64.NO_WRAP)

            val prompt = """
                You are a professional music producer, vocal engineer, and vocal scout. 
                Analyze the audio recording provided, which is a raw voice sample of the artist '$artistName'.
                
                Our on-device DSP digital signal processing engine has measured the following physical spectral characteristics from their vocal audio:
                - Fundamental Pitch: ${metrics?.pitchHz ?: "Unknown"} Hz (Classified Register: ${metrics?.vocalRegister ?: "Unknown"})
                - Pitch Range: ${metrics?.pitchMinHz ?: "Unknown"} Hz to ${metrics?.pitchMaxHz ?: "Unknown"} Hz
                - Vocal Cadence Tempo: ${metrics?.tempoBpm ?: "Unknown"} BPM
                - Vocal Timbre Description: ${metrics?.timbreDescription ?: "Unknown"}
                - Vocal Brightness (Zero Crossing Rate): ${metrics?.brightnessPercent ?: "Unknown"}%
                - Mean RMS Loudness: ${metrics?.rmsEnergyDb ?: "Unknown"} dBFS
                - Delivery Cadence Style: ${metrics?.vocalDeliveryStyle ?: "Unknown"}
                - Dynamic Range: ${metrics?.dynamicRangeDb ?: "Unknown"} dB
                
                Based on these physical parameters and the raw audio, recommend the TOP 3 best-fitting musical genres for this artist's voice.
                Place the absolute best-fitting genre in "recommendedGenre", and the other 2 best-fitting genres in "alternativeGenres" (exactly 2 genres in this list, making a total of 3 top genres).
                
                IMPORTANT: Do NOT limit yourself only to Country Rap. You must recommend genres from a broad selection of modern crossover genres:
                - Country Rap (Hick-Hop): For warm, acoustic mid-range registers with rhythmic/staccato delivery.
                - Outlaw Trap: For deep, gravelly bass/baritone registers with gritty presence and slow, crushing rhythms.
                - Folk Hip-Hop: For gentle, clear, soft-spoken storytelling, warm registers, and melodic flows.
                - Delta Blues-Rap: For smoky, expressive, emotional baritone/tenor registers with melodic warmth.
                - Southern Trap: For high-energy, fast-paced syllable articulation and high-pitched presence.
                - Rock-Rap: For highly aggressive, loud dynamics, high-frequency brightness, and heavy vocal drive.
                - Indie Pop-Rap: For bright, high-pitched, melodic alto/soprano vocals with upbeat tempo.
                - Cyberpunk Synthwave-Rap: For sterile, compressed, bright tenor/alto registers with highly rhythmic/staccato pacing.
                - Lofi Whisper-Rap: For extremely low-energy, quiet (low RMS), sibilant/breathy registers with high brightness (consonants) and whispery delivery.
                - Melodic R&B-Trap: For highly resonant, sustained, melodic tenor/alto/soprano voices suited for high pitch accuracy.
                
                You must return a raw JSON object with the following schema:
                {
                  "recommendedGenre": "String (the name of the genre exactly from the list above, or another creative crossover genre)",
                  "confidence": Float (between 0.0 and 1.0, e.g., 0.89),
                  "analysis": "String (A 3-4 sentence highly professional explanation connecting their actual physical metrics, such as pitch range, tempo, and timbre, to the recommended genre)",
                  "alternativeGenres": ["String", "String"],
                  "vocalTags": ["String", "String", "String"]
                }
                
                Do not include any markdown format blocks, return only the valid raw JSON.
            """.trimIndent()

            val request = GeminiRequest(
                contents = listOf(
                    GeminiContent(
                        parts = listOf(
                            GeminiPart(text = prompt),
                            GeminiPart(inlineData = GeminiInlineData(mimeType = "audio/mp4", data = base64Data))
                        )
                    )
                ),
                generationConfig = GeminiGenerationConfig(
                    responseMimeType = "application/json",
                    temperature = 0.4f
                ),
                systemInstruction = GeminiContent(
                    parts = listOf(GeminiPart(text = "You are an expert voice-cloning music producer. Respond only with raw JSON matching the requested schema."))
                )
            )

            val response = apiService.generateContent(apiKey, request)
            val jsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            
            if (!jsonText.isNullOrEmpty()) {
                Log.d("GeminiRepository", "Response received: $jsonText")
                val result = gson.fromJson(jsonText, VocalAnalysisResult::class.java)
                result.spectralMetrics = metrics
                result
            } else {
                Log.w("GeminiRepository", "Empty response text from Gemini, using mock.")
                getMockAnalysis(artistName, metrics)
            }
        } catch (e: Exception) {
            Log.e("GeminiRepository", "Error during vocal analysis", e)
            getMockAnalysis(artistName, metrics)
        }
    }

    /**
     * Generates custom lyrics and song production layout based on the artist's voice profile.
     */
    suspend fun generateLyrics(artistName: String, genre: String, prompt: String): LyricGenerationResult = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY

        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext getMockLyrics(artistName, genre, prompt)
        }

        try {
            val systemPrompt = """
                You are a hit songwriter specialized in modern cross-genre music, specifically Country Rap, Outlaw Trap, Southern Hip-Hop, Delta Blues-Rap, and related styles.
                Write complete, highly descriptive song lyrics tailored for the artist '$artistName' in the genre '$genre', based on the user's prompt: '$prompt'.
                
                You must return a raw JSON object with the following schema:
                {
                  "title": "String",
                  "verses": ["String (Verse 1, 4-6 lines)", "String (Verse 2, 4-6 lines)"],
                  "chorus": "String (The chorus, 4-8 lines)",
                  "productionNotes": "String (Describe the instrumentation, tempo, beat style, acoustic or electric guitars, 808 sub-bass, and how the artist should deliver their vocals)"
                }
                
                Do not include any markdown format blocks, return only the valid raw JSON.
            """.trimIndent()

            val request = GeminiRequest(
                contents = listOf(
                    GeminiContent(
                        parts = listOf(GeminiPart(text = "Write a song for me."))
                    )
                ),
                generationConfig = GeminiGenerationConfig(
                    responseMimeType = "application/json",
                    temperature = 0.7f
                ),
                systemInstruction = GeminiContent(
                    parts = listOf(GeminiPart(text = systemPrompt))
                )
            )

            val response = apiService.generateContent(apiKey, request)
            val jsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text

            if (!jsonText.isNullOrEmpty()) {
                gson.fromJson(jsonText, LyricGenerationResult::class.java)
            } else {
                getMockLyrics(artistName, genre, prompt)
            }
        } catch (e: Exception) {
            Log.e("GeminiRepository", "Error during lyric generation", e)
            getMockLyrics(artistName, genre, prompt)
        }
    }

    // --- Mock Generators for local sandbox stability ---

    private fun getMockAnalysis(artistName: String, spectralMetrics: com.example.audio.SpectralMetrics? = null): VocalAnalysisResult {
        val metrics = spectralMetrics ?: com.example.audio.AudioSpectralAnalyzer().analyzeAudioFile(File("")) // safe fallback
        
        val recommendedGenre: String
        val alternativeGenres: List<String>
        val vocalTags: List<String>
        val analysis: String
        
        val pitchRangeText = "${metrics.pitchMinHz.toInt()}-${metrics.pitchMaxHz.toInt()} Hz"
        val tempoText = "${metrics.tempoBpm} BPM"
        val timbreText = metrics.timbreDescription

        when (metrics.vocalRegister) {
            "Bass" -> {
                if (metrics.vocalDeliveryStyle.contains("Rhythmic")) {
                    recommendedGenre = "Outlaw Trap"
                    alternativeGenres = listOf("Country Rap (Hick-Hop)", "Delta Blues-Rap")
                    vocalTags = listOf("Deep Register", "Gravelly Presence", "Booming Subs")
                    analysis = "Your deep Bass voice (${metrics.pitchHz.toInt()} Hz, range: $pitchRangeText) with a $timbreText timbre is a perfect match for Outlaw Trap. The low-end authority and steady vocal tempo of $tempoText command the mix, fitting over dark slide guitars and slow, crushing 808 subs."
                } else {
                    recommendedGenre = "Delta Blues-Rap"
                    alternativeGenres = listOf("Folk Hip-Hop", "Outlaw Trap")
                    vocalTags = listOf("Warm Bass", "Smoky Resonance", "Emotional Delivery")
                    analysis = "Your resonant Bass voice (${metrics.pitchHz.toInt()} Hz, range: $pitchRangeText) has an intimate, $timbreText timbre. It works beautifully in Delta Blues-Rap at a comfortable tempo of $tempoText, where expressive storytelling sits over soulful guitars and classic blues rhythms."
                }
            }
            "Baritone" -> {
                if (metrics.vocalDeliveryStyle.contains("Rhythmic")) {
                    recommendedGenre = "Country Rap (Hick-Hop)"
                    alternativeGenres = listOf("Southern Trap", "Outlaw Trap")
                    vocalTags = listOf("Acoustic Warmth", "Laid-Back Cadence", "Snappy Flow")
                    analysis = "Your voice demonstrates a natural Baritone register (${metrics.pitchHz.toInt()} Hz, range: $pitchRangeText) with a rich, $timbreText timbre. This laid-back cadence ($tempoText) is ideal for Hick-Hop, blending acoustic banjos with snappy trap beats."
                } else {
                    recommendedGenre = "Folk Hip-Hop"
                    alternativeGenres = listOf("Delta Blues-Rap", "Indie Pop-Rap")
                    vocalTags = listOf("Storytelling Clarity", "Gentle Timbre", "Warm Acoustic")
                    analysis = "Your gentle Baritone timbre (${metrics.pitchHz.toInt()} Hz, range: $pitchRangeText) characterized by a $timbreText feel emphasizes lyrical clarity and melodic narrative. This fits Folk Hip-Hop exceptionally well at a steady tempo of $tempoText, pairing with acoustic guitar strumming."
                }
            }
            "Tenor" -> {
                if (metrics.brightnessPercent > 50) {
                    recommendedGenre = "Cyberpunk Synthwave-Rap"
                    alternativeGenres = listOf("Southern Trap", "Rock-Rap")
                    vocalTags = listOf("Bright Tenor", "Sterile Compression", "High-Energy Flow")
                    analysis = "Your voice has a bright Tenor register (${metrics.pitchHz.toInt()} Hz, range: $pitchRangeText) and snappy delivery ($tempoText). This $timbreText timbre is perfect for Cyberpunk Synthwave-Rap, cutting through neon synthesizers and fast futuristic rhythms."
                } else {
                    recommendedGenre = "Melodic R&B-Trap"
                    alternativeGenres = listOf("Indie Pop-Rap", "Southern Trap")
                    vocalTags = listOf("Warm Tenor", "Resonant Sustain", "Silky Cadence")
                    analysis = "You possess a smooth Tenor vocal register (${metrics.pitchHz.toInt()} Hz, range: $pitchRangeText) with steady melodic sustain and a $timbreText timbre. This fits Melodic R&B-Trap perfectly at $tempoText, lending itself to lush, auto-tuned hooks and ambient sub-bass."
                }
            }
            "Alto", "Soprano" -> {
                if (metrics.brightnessPercent > 60 || metrics.vocalDeliveryStyle.contains("Rhythmic")) {
                    recommendedGenre = "Indie Pop-Rap"
                    alternativeGenres = listOf("Southern Trap", "Lofi Whisper-Rap")
                    vocalTags = listOf("High Brightness", "Upbeat Swing", "Punchy Articulation")
                    analysis = "Your high-pitched vocal register (${metrics.pitchHz.toInt()} Hz, range: $pitchRangeText) is ideal for Indie Pop-Rap. The punchy articulation with $timbreText timbre and upbeat tempo of $tempoText cuts cleanly through upbeat melodic hooks."
                } else {
                    recommendedGenre = "Lofi Whisper-Rap"
                    alternativeGenres = listOf("Melodic R&B-Trap", "Folk Hip-Hop")
                    vocalTags = listOf("Breathy Texture", "Intimate Tone", "Subtle Sibilance")
                    analysis = "Your soft, breathy vocal style (${metrics.pitchHz.toInt()} Hz, range: $pitchRangeText) has an intimate, $timbreText timbre. This sits beautifully in Lofi Whisper-Rap at a cozy tempo of $tempoText, merging warm jazz chords with quiet, quiet vocal elements."
                }
            }
            else -> {
                recommendedGenre = "Country Rap (Hick-Hop)"
                alternativeGenres = listOf("Outlaw Trap", "Southern Trap")
                vocalTags = listOf("Laid-Back Flow", "Rhythmic Control", "All-Round Register")
                analysis = "Your versatile vocal sample (${metrics.pitchHz.toInt()} Hz, range: $pitchRangeText) matches Country Rap well, utilizing a natural, responsive delivery ($tempoText) with a $timbreText timbre that bridges organic storytelling with energetic modern beats."
            }
        }

        return VocalAnalysisResult(
            recommendedGenre = recommendedGenre,
            confidence = (0.85f + (metrics.brightnessPercent % 15) / 100f).coerceAtMost(0.99f),
            analysis = analysis,
            alternativeGenres = alternativeGenres,
            vocalTags = vocalTags,
            spectralMetrics = metrics
        )
    }

    private fun getMockLyrics(artistName: String, genre: String, prompt: String): LyricGenerationResult {
        val userPromptClean = if (prompt.isEmpty()) "Dusty Trails & Cold Brews" else prompt
        return LyricGenerationResult(
            title = "Whiskey and High-Hats ($userPromptClean)",
            verses = listOf(
                "Woke up this morning to a cold country breeze\nDust on my boots, but I'm standing with ease\nGot the bass-line booming from the back of the truck\nThey said I couldn't mix this, but they're out of luck.",
                "Slide guitar weeping underneath the neon light\n808 pounding all through the night\nMy roots are in the valley but my rhythm is brand new\nCloned the voice, saved the model, now I'm singing to you."
            ),
            chorus = "Whiskey on the dash, high-hats on the track\nWe're riding down the lane and we ain't turning back\nIt's a modern outlaw vibe, yeah we set the control\nCountry in our soul, trap in our bones!",
            productionNotes = "Genre: $genre. Tempo: 130 BPM. Starts with a solo acoustic slide guitar and warm outlaw vocals, then kicks in with a booming 808 trap beat, rolling hi-hats, and rhythmic claps. Keep the delivery confident, laid-back, and filled with Southern warmth."
        )
    }
}
