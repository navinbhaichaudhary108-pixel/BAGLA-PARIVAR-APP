package com.example.domain

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.ai.GeminiDirectClient
import com.example.data.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

enum class ParivarMusicMood(
    val titleGu: String,
    val titleEn: String,
    val subtitleGu: String,
    val subtitleEn: String,
    val ragaNameGu: String,
    val ragaNameEn: String,
    val defaultBpm: Int,
    val englishPromptHint: String,
    val emoji: String
) {
    LAGNA_SHARNAI(
        titleGu = "લગ્ન શરણાઈ",
        titleEn = "Wedding Shehnai",
        subtitleGu = "મંગળ પ્રસંગ • રાગ ભૂપાલી શરણાઈ",
        subtitleEn = "Auspicious • Raga Bhupali Shehnai",
        ragaNameGu = "રાગ ભૂપાલી • શરણાઈ",
        ragaNameEn = "Raga Bhupali • Shehnai",
        defaultBpm = 104,
        englishPromptHint = "Joyful traditional Gujarati wedding shehnai instrumental melody in Raga Bhupali with gentle dholak rhythm and warm auspicious tanpura drone",
        emoji = "🎺"
    ),
    PRABHATIYA_BHAJAN(
        titleGu = "પ્રભાતિયા / ભજન",
        titleEn = "Morning Bhajan",
        subtitleGu = "શાંત ભક્તિ • વાંસળી અને મંજીરા",
        subtitleEn = "Peaceful Devotional • Flute & Manjira",
        ragaNameGu = "રાગ યમન • વાંસળી",
        ragaNameEn = "Raga Yaman • Bansuri Flute",
        defaultBpm = 78,
        englishPromptHint = "Serene morning Gujarati prabhatiya devotional bansuri flute and harmonium bhajan melody in Raga Yaman with soft manjira bells and tanpura",
        emoji = "🪔"
    ),
    BIRTHDAY_WISH(
        titleGu = "જન્મદિવસ શુભેચ્છા",
        titleEn = "Birthday Celebration",
        subtitleGu = "ઉત્સવ ધૂન • સંતૂર અને ઘંટડી",
        subtitleEn = "Joyful Tune • Santoor & Chimes",
        ragaNameGu = "ઉત્સવ સુર • સંતૂર",
        ragaNameEn = "Festive Chimes • Santoor",
        defaultBpm = 114,
        englishPromptHint = "Warm joyful Indian acoustic instrumental Happy Birthday celebration melody with sparkling santoor chimes and soft festive rhythm",
        emoji = "🎂"
    ),
    SNEH_MILAN(
        titleGu = "સ્નેહમિલન",
        titleEn = "Family Gathering",
        subtitleGu = "પરિવાર મિલન • સિતાર અને વાંસળી",
        subtitleEn = "Heritage Reunion • Sitar & Flute",
        ragaNameGu = "રાગ શિવરંજની • સિતાર",
        ragaNameEn = "Raga Shivaranjani • Heritage",
        defaultBpm = 92,
        englishPromptHint = "Heartwarming Gujarati family reunion instrumental folk melody blending acoustic flute, plucked santoor, and gentle celebration beat",
        emoji = "🤝"
    ),
    DIWALI_GARBA(
        titleGu = "દિવાળી / ગરબા આરતી",
        titleEn = "Diwali & Garba",
        subtitleGu = "શુભ ઉત્સવ • ગરબા તાલ અને શંખનાદ",
        subtitleEn = "Festive Beat • Garba Rhythm & Bells",
        ragaNameGu = "ગરબા તાલ • ઉત્સવ ધૂન",
        ragaNameEn = "Garba Taal • Festive Melody",
        defaultBpm = 122,
        englishPromptHint = "Uplifting traditional Gujarati Diwali and Navratri Garba celebration instrumental tune with festive melody, temple bells, and rhythmic beat",
        emoji = "✨"
    );

    fun title(language: AppLanguage): String = if (language == AppLanguage.GUJARATI) titleGu else titleEn
    fun subtitle(language: AppLanguage): String = if (language == AppLanguage.GUJARATI) subtitleGu else subtitleEn
    fun ragaLabel(language: AppLanguage): String = if (language == AppLanguage.GUJARATI) ragaNameGu else ragaNameEn
}

enum class MusicGenerationSource(val badgeGu: String, val badgeEn: String) {
    GOOGLE_LYRIA("✨ Google Music AI", "✨ Google Music AI"),
    GEMINI_COMPOSED_SYNTH("🎵 AI ધૂન + હેરિટેજ સ્ટુડિયો", "🎵 AI Composed + Heritage Studio"),
    FREE_HERITAGE_SYNTH("🎵 ફ્રી હેરિટેજ મ્યુઝિક સ્ટુડિયો", "🎵 Free Heritage Music Studio");

    fun label(language: AppLanguage): String = if (language == AppLanguage.GUJARATI) badgeGu else badgeEn
}

data class MelodyNote(
    val semitoneOffset: Int, // semitones from root Sa (C4/D4), -99 = rest
    val beats: Double
)

data class MusicCompositionPlan(
    val titleGu: String,
    val titleEn: String,
    val subtitleGu: String,
    val bpm: Int,
    val rootFreqHz: Double,
    val timbre: String, // "shehnai", "flute", "santoor", "garba"
    val notes: List<MelodyNote>
)

data class GeneratedParivarTrack(
    val id: String,
    val titleGu: String,
    val titleEn: String,
    val subtitleGu: String,
    val mood: ParivarMusicMood,
    val customPrompt: String,
    val durationSeconds: Int,
    val source: MusicGenerationSource,
    val audioFile: File,
    val waveformBars: List<Float>,
    val createdAtMillis: Long = System.currentTimeMillis()
)

/**
 * Heritage & Celebration Audio Studio Engine for BAGLA PARIVAR.
 * 100% Spark-Free compatible with zero billing failures:
 *  1) Attempts Google Lyria Music API when an API key is configured and permitted.
 *  2) Otherwise asks Gemini (`gemini-3.5-flash-lite`) for a custom musical note arrangement when online.
 *  3) Synthesizes rich, warm 16-bit 44.1 kHz PCM WAV music using authentic Indian ragas,
 *     multi-harmonic instruments (Shehnai, Bansuri Flute, Santoor, Garba Lead), Tanpura Sa-Pa drone,
 *     soft Manjira/Dholak rhythm, and smooth reverb tail — always succeeding cleanly offline or online.
 */
object ParivarMusicStudioEngine {

    const val SAMPLE_RATE = 22_050 // Crisp warm audio with compact, WhatsApp-friendly WAV file size (~700KB for 16s)

    suspend fun generateTrack(
        context: Context,
        mood: ParivarMusicMood,
        customPrompt: String,
        durationSeconds: Int = 18,
        apiKey: String = "",
        geminiClient: GeminiDirectClient = GeminiDirectClient(),
        language: AppLanguage = AppLanguage.GUJARATI
    ): GeneratedParivarTrack = withContext(Dispatchers.Default) {
        val safeDuration = durationSeconds.coerceIn(12, 28)
        val trimmedPrompt = customPrompt.trim()
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val fileName = "BaglaParivar_${mood.name.lowercase()}_${System.currentTimeMillis()}.wav"
        val outFile = File(exportDir, fileName)

        // Step 1: Attempt Google Lyria Music API if key is available (gracefully ignored if unavailable on free tier)
        if (apiKey.isNotBlank()) {
            val lyriaPrompt = buildString {
                append(mood.englishPromptHint)
                if (trimmedPrompt.isNotBlank()) {
                    append(". Custom celebration theme: ")
                    append(trimmedPrompt.take(160))
                }
            }
            val lyriaResult = runCatching {
                geminiClient.tryGenerateLyriaAudio(apiKey = apiKey, englishPrompt = lyriaPrompt)
            }.getOrNull()

            if (lyriaResult != null && lyriaResult.audioBytes.size > 4096) {
                val targetFile = if (lyriaResult.mimeType.contains("mpeg", true) || lyriaResult.mimeType.contains("mp3", true)) {
                    File(exportDir, fileName.replace(".wav", ".mp3"))
                } else {
                    outFile
                }
                FileOutputStream(targetFile).use { it.write(lyriaResult.audioBytes) }
                return@withContext GeneratedParivarTrack(
                    id = "trk_${System.currentTimeMillis()}",
                    titleGu = if (trimmedPrompt.isNotBlank()) "${mood.titleGu} • ${trimmedPrompt.take(22)}" else mood.titleGu,
                    titleEn = if (trimmedPrompt.isNotBlank()) "${mood.titleEn} • ${trimmedPrompt.take(22)}" else mood.titleEn,
                    subtitleGu = mood.ragaNameGu,
                    mood = mood,
                    customPrompt = trimmedPrompt,
                    durationSeconds = safeDuration,
                    source = MusicGenerationSource.GOOGLE_LYRIA,
                    audioFile = targetFile,
                    waveformBars = buildWaveformPreviewFromPcm(lyriaResult.audioBytes)
                )
            }
        }

        // Step 2: Optional Gemini custom musical arrangement (free-tier gemini-3.5-flash-lite)
        val aiPlan = if (apiKey.isNotBlank() && trimmedPrompt.isNotBlank()) {
            tryComposePlanWithGemini(
                apiKey = apiKey,
                mood = mood,
                customPrompt = trimmedPrompt,
                geminiClient = geminiClient
            )
        } else {
            null
        }

        val finalPlan = aiPlan ?: buildHeritagePlan(mood = mood, customPrompt = trimmedPrompt)
        val source = if (aiPlan != null) {
            MusicGenerationSource.GEMINI_COMPOSED_SYNTH
        } else {
            MusicGenerationSource.FREE_HERITAGE_SYNTH
        }

        // Step 3: Synthesize warm 16-bit PCM WAV completely free on-device
        val pcmSamples = synthesizePcmSamples(
            plan = finalPlan,
            mood = mood,
            durationSeconds = safeDuration,
            sampleRate = SAMPLE_RATE
        )
        val wavBytes = encodePcm16MonoWav(pcmSamples, SAMPLE_RATE)
        FileOutputStream(outFile).use { it.write(wavBytes) }

        GeneratedParivarTrack(
            id = "trk_${System.currentTimeMillis()}",
            titleGu = finalPlan.titleGu,
            titleEn = finalPlan.titleEn,
            subtitleGu = finalPlan.subtitleGu,
            mood = mood,
            customPrompt = trimmedPrompt,
            durationSeconds = safeDuration,
            source = source,
            audioFile = outFile,
            waveformBars = computeWaveformBars(pcmSamples, barCount = 36)
        )
    }

    private suspend fun tryComposePlanWithGemini(
        apiKey: String,
        mood: ParivarMusicMood,
        customPrompt: String,
        geminiClient: GeminiDirectClient
    ): MusicCompositionPlan? {
        val systemPrompt = """
            You are an Indian classical & Gujarati folk music composer.
            Given a celebration mood and user prompt, output ONLY a single compact JSON object (no markdown fences) with:
            {"titleGu":"short Gujarati title <= 28 chars","titleEn":"short English title <= 28 chars","bpm":96,"timbre":"shehnai|flute|santoor|garba","notes":[[0,1.0],[2,0.5],[4,1.0],[7,1.5]]}
            Each note is [semitoneOffsetFromSa (between -5 and 16, or -99 for rest), beats (0.5 to 2.0)]. Provide 16 to 24 melodic notes in a pleasant Indian raga matching the request.
        """.trimIndent()
        val userPrompt = "Mood: ${mood.titleEn} (${mood.ragaNameEn}). Custom request: $customPrompt"

        val models = listOf(
            GeminiDirectClient.PRIMARY_MODEL,
            GeminiDirectClient.SECONDARY_FALLBACK_MODEL,
            GeminiDirectClient.FALLBACK_MODEL
        )
        for (model in models) {
            val raw = runCatching {
                geminiClient.generateContent(
                    apiKey = apiKey,
                    modelName = model,
                    systemInstruction = systemPrompt,
                    prompt = userPrompt
                )
            }.getOrNull().orEmpty()
            val parsed = parseAiCompositionJson(raw, mood)
            if (parsed != null) return parsed
        }
        return null
    }

    internal fun parseAiCompositionJson(raw: String, mood: ParivarMusicMood): MusicCompositionPlan? {
        if (raw.isBlank()) return null
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        val jsonStr = raw.substring(start, end + 1)
        return runCatching {
            val obj = JSONObject(jsonStr)
            val notesArr = obj.optJSONArray("notes") ?: return null
            val notes = mutableListOf<MelodyNote>()
            for (i in 0 until notesArr.length()) {
                val pair = notesArr.optJSONArray(i) ?: continue
                if (pair.length() < 2) continue
                val semi = pair.optInt(0, 0)
                val beats = pair.optDouble(1, 1.0).coerceIn(0.25, 2.5)
                val safeSemi = if (semi <= -50) -99 else semi.coerceIn(-7, 19)
                notes.add(MelodyNote(safeSemi, beats))
            }
            if (notes.size < 8) return null
            val defaultPlan = buildHeritagePlan(mood, "")
            val titleGu = obj.optString("titleGu", "").trim().take(34).ifBlank { defaultPlan.titleGu }
            val titleEn = obj.optString("titleEn", "").trim().take(34).ifBlank { defaultPlan.titleEn }
            val bpm = obj.optInt("bpm", mood.defaultBpm).coerceIn(66, 138)
            val timbre = obj.optString("timbre", defaultPlan.timbre).lowercase().let {
                if (it in setOf("shehnai", "flute", "santoor", "garba")) it else defaultPlan.timbre
            }
            MusicCompositionPlan(
                titleGu = titleGu,
                titleEn = titleEn,
                subtitleGu = mood.ragaNameGu,
                bpm = bpm,
                rootFreqHz = defaultPlan.rootFreqHz,
                timbre = timbre,
                notes = notes
            )
        }.getOrNull()
    }

    fun buildHeritagePlan(mood: ParivarMusicMood, customPrompt: String): MusicCompositionPlan {
        val cleanPrompt = customPrompt.trim()
        val suffix = if (cleanPrompt.isNotBlank()) " • ${cleanPrompt.take(20)}" else ""
        return when (mood) {
            ParivarMusicMood.LAGNA_SHARNAI -> MusicCompositionPlan(
                // Raga Bhupali pentatonic (Sa Re Ga Pa Dha Sa' -> 0, 2, 4, 7, 9, 12)
                titleGu = "મંગળ લગ્ન શરણાઈ$suffix",
                titleEn = "Wedding Shehnai$suffix",
                subtitleGu = "રાગ ભૂપાલી • શુભ શરણાઈ ધૂન",
                bpm = 104,
                rootFreqHz = 293.66, // D4
                timbre = "shehnai",
                notes = listOf(
                    MelodyNote(0, 1.0), MelodyNote(2, 0.5), MelodyNote(4, 1.0), MelodyNote(7, 1.5),
                    MelodyNote(9, 1.0), MelodyNote(12, 1.5), MelodyNote(9, 0.5), MelodyNote(7, 1.0),
                    MelodyNote(4, 0.5), MelodyNote(7, 0.5), MelodyNote(9, 1.0), MelodyNote(7, 1.0),
                    MelodyNote(4, 1.0), MelodyNote(2, 0.5), MelodyNote(0, 1.5), MelodyNote(-99, 0.5),
                    MelodyNote(4, 0.5), MelodyNote(7, 0.5), MelodyNote(9, 1.0), MelodyNote(12, 1.0),
                    MelodyNote(14, 1.0), MelodyNote(12, 1.0), MelodyNote(9, 1.0), MelodyNote(7, 1.0),
                    MelodyNote(4, 0.5), MelodyNote(2, 0.5), MelodyNote(0, 2.0)
                )
            )

            ParivarMusicMood.PRABHATIYA_BHAJAN -> MusicCompositionPlan(
                // Raga Yaman (Sa Re Ga Ma# Pa Dha Ni Sa' -> 0, 2, 4, 6, 7, 9, 11, 12)
                titleGu = "પ્રભાત ભક્તિ ધૂન$suffix",
                titleEn = "Morning Bhajan Flute$suffix",
                subtitleGu = "રાગ યમન • શાંત વાંસળી અને મંજીરા",
                bpm = 78,
                rootFreqHz = 261.63, // C4
                timbre = "flute",
                notes = listOf(
                    MelodyNote(-1, 1.0), MelodyNote(2, 1.0), MelodyNote(4, 1.5), MelodyNote(6, 0.5),
                    MelodyNote(7, 2.0), MelodyNote(6, 1.0), MelodyNote(4, 1.0), MelodyNote(2, 1.5),
                    MelodyNote(0, 1.5), MelodyNote(4, 1.0), MelodyNote(6, 1.0), MelodyNote(9, 1.5),
                    MelodyNote(11, 0.5), MelodyNote(12, 2.0), MelodyNote(11, 1.0), MelodyNote(9, 1.0),
                    MelodyNote(7, 1.5), MelodyNote(6, 0.5), MelodyNote(4, 1.0), MelodyNote(2, 1.0),
                    MelodyNote(0, 2.0)
                )
            )

            ParivarMusicMood.BIRTHDAY_WISH -> MusicCompositionPlan(
                // Classic Happy Birthday celebratory chime melody
                titleGu = "જન્મદિવસ શુભેચ્છા ધૂન$suffix",
                titleEn = "Birthday Wishes Tune$suffix",
                subtitleGu = "ઉત્સવ સંતૂર અને શુભેચ્છા ઘંટડી",
                bpm = 114,
                rootFreqHz = 261.63, // C4
                timbre = "santoor",
                notes = listOf(
                    MelodyNote(0, 0.75), MelodyNote(0, 0.25), MelodyNote(2, 1.0), MelodyNote(0, 1.0),
                    MelodyNote(5, 1.0), MelodyNote(4, 2.0),
                    MelodyNote(0, 0.75), MelodyNote(0, 0.25), MelodyNote(2, 1.0), MelodyNote(0, 1.0),
                    MelodyNote(7, 1.0), MelodyNote(5, 2.0),
                    MelodyNote(0, 0.75), MelodyNote(0, 0.25), MelodyNote(12, 1.0), MelodyNote(9, 1.0),
                    MelodyNote(5, 1.0), MelodyNote(4, 1.0), MelodyNote(2, 1.5), MelodyNote(-99, 0.5),
                    MelodyNote(10, 0.75), MelodyNote(10, 0.25), MelodyNote(9, 1.0), MelodyNote(5, 1.0),
                    MelodyNote(7, 1.0), MelodyNote(5, 2.0)
                )
            )

            ParivarMusicMood.SNEH_MILAN -> MusicCompositionPlan(
                // Warm folk Raga Desh / Shivaranjani blend
                titleGu = "બગલા પરિવાર સ્નેહમિલન$suffix",
                titleEn = "Bagla Family Reunion$suffix",
                subtitleGu = "પરિવાર મિલન • સિતાર અને વાંસળી",
                bpm = 94,
                rootFreqHz = 293.66, // D4
                timbre = "santoor",
                notes = listOf(
                    MelodyNote(0, 1.0), MelodyNote(2, 1.0), MelodyNote(5, 1.0), MelodyNote(7, 1.5),
                    MelodyNote(9, 0.5), MelodyNote(7, 1.0), MelodyNote(5, 1.0), MelodyNote(2, 1.0),
                    MelodyNote(0, 1.5), MelodyNote(7, 0.5), MelodyNote(9, 1.0), MelodyNote(12, 1.5),
                    MelodyNote(10, 0.5), MelodyNote(9, 1.0), MelodyNote(7, 1.0), MelodyNote(5, 1.0),
                    MelodyNote(4, 1.0), MelodyNote(2, 1.0), MelodyNote(0, 2.0)
                )
            )

            ParivarMusicMood.DIWALI_GARBA -> MusicCompositionPlan(
                // Joyful 6/8 Garba dance motif
                titleGu = "દિવાળી અને ગરબા ઉત્સવ$suffix",
                titleEn = "Diwali & Garba Beats$suffix",
                subtitleGu = "ગરબા તાલ • શુભ ઉત્સવ અને આરતી",
                bpm = 122,
                rootFreqHz = 329.63, // E4
                timbre = "garba",
                notes = listOf(
                    MelodyNote(0, 0.5), MelodyNote(4, 0.5), MelodyNote(7, 1.0), MelodyNote(7, 0.5),
                    MelodyNote(9, 0.5), MelodyNote(7, 1.0), MelodyNote(4, 0.5), MelodyNote(2, 0.5),
                    MelodyNote(0, 1.0), MelodyNote(2, 0.5), MelodyNote(4, 0.5), MelodyNote(7, 1.0),
                    MelodyNote(9, 0.5), MelodyNote(12, 0.5), MelodyNote(9, 1.0), MelodyNote(7, 0.5),
                    MelodyNote(4, 0.5), MelodyNote(2, 0.5), MelodyNote(4, 0.5), MelodyNote(0, 1.5),
                    MelodyNote(-99, 0.5)
                )
            )
        }
    }

    /**
     * Synthesizes warm, musical 16-bit PCM mono samples combining:
     *  - Multi-harmonic lead instrument (Shehnai / Bansuri Flute / Santoor / Garba Reed)
     *  - Soft Tanpura Sa-Pa drone for authentic Indian heritage warmth
     *  - Gentle rhythmic percussive accent (Dholak bass thump + Manjira shimmer)
     *  - Smooth fade-in/fade-out and gentle feedback delay reverb
     */
    fun synthesizePcmSamples(
        plan: MusicCompositionPlan,
        mood: ParivarMusicMood,
        durationSeconds: Int,
        sampleRate: Int = SAMPLE_RATE
    ): ShortArray {
        val totalSamples = (durationSeconds.coerceIn(6, 35) * sampleRate)
        val buffer = DoubleArray(totalSamples)
        val beatDurationSec = 60.0 / plan.bpm.coerceIn(60, 150)

        // 1. Continuous soft Tanpura Sa + Pa drone
        val saHz = plan.rootFreqHz * 0.5
        val paHz = saHz * 1.5
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate
            val slowBreath = 0.85 + 0.15 * sin(2.0 * PI * 0.25 * t)
            val drone = (
                0.55 * sin(2.0 * PI * saHz * t) +
                    0.22 * sin(2.0 * PI * (saHz * 2.0) * t) +
                    0.28 * sin(2.0 * PI * paHz * t)
                ) * 0.11 * slowBreath
            buffer[i] += drone
        }

        // 2. Render melodic notes looping cleanly across the requested duration
        var cursorSample = (sampleRate * 0.2).toInt()
        var noteIdx = 0
        while (cursorSample < totalSamples - (sampleRate * 0.4).toInt()) {
            val note = plan.notes[noteIdx % plan.notes.size]
            noteIdx++
            val noteSamples = (note.beats * beatDurationSec * sampleRate).toInt().coerceAtLeast(1)
            val endSample = minOf(cursorSample + noteSamples, totalSamples)

            if (note.semitoneOffset > -50) {
                val freq = plan.rootFreqHz * 2.0.pow(note.semitoneOffset / 12.0)
                for (s in cursorSample until endSample) {
                    val localIdx = s - cursorSample
                    val tLocal = localIdx.toDouble() / sampleRate
                    val progress = localIdx.toDouble() / noteSamples.toDouble()
                    val sampleVal = renderInstrumentSample(
                        timbre = plan.timbre,
                        freq = freq,
                        tLocal = tLocal,
                        progress = progress
                    )
                    buffer[s] += sampleVal * 0.58
                }
            }
            cursorSample += noteSamples
        }

        // 3. Gentle rhythmic Dholak / Manjira pulse on beats
        val beatSamples = (beatDurationSec * sampleRate).toInt().coerceAtLeast(1)
        var beatIndex = 0
        var beatStart = (sampleRate * 0.2).toInt()
        while (beatStart < totalSamples - (sampleRate * 0.3).toInt()) {
            val isDownbeat = when (mood) {
                ParivarMusicMood.DIWALI_GARBA -> beatIndex % 3 == 0
                else -> beatIndex % 4 == 0
            }
            val isAccent = beatIndex % 2 == 0
            val pulseLen = minOf((sampleRate * 0.14).toInt(), totalSamples - beatStart)
            for (k in 0 until pulseLen) {
                val t = k.toDouble() / sampleRate
                var perc = 0.0
                if (isDownbeat) {
                    // Warm soft dholak bass thump (pitch drops 115Hz -> 68Hz)
                    val bassFreq = 68.0 + 47.0 * exp(-t * 28.0)
                    perc += sin(2.0 * PI * bassFreq * t) * exp(-t * 22.0) * 0.16
                }
                if (isAccent && (mood == ParivarMusicMood.PRABHATIYA_BHAJAN || mood == ParivarMusicMood.DIWALI_GARBA || mood == ParivarMusicMood.LAGNA_SHARNAI)) {
                    // Delicate manjira bell shimmer
                    perc += (sin(2.0 * PI * 2640.0 * t) + 0.5 * sin(2.0 * PI * 3960.0 * t)) * exp(-t * 36.0) * 0.035
                }
                buffer[beatStart + k] += perc
            }
            beatStart += beatSamples
            beatIndex++
        }

        // 4. Subtle warm room echo / reverb tail (160ms delay)
        val delaySamples = (sampleRate * 0.16).toInt()
        for (i in delaySamples until totalSamples) {
            buffer[i] += buffer[i - delaySamples] * 0.22
        }

        // 5. Smooth fade-in (0.35s), fade-out (1.2s), and peak normalization
        val fadeInSamples = (sampleRate * 0.35).toInt().coerceAtMost(totalSamples / 4)
        val fadeOutSamples = (sampleRate * 1.2).toInt().coerceAtMost(totalSamples / 3)
        var maxAbs = 0.001
        for (i in 0 until totalSamples) {
            val envIn = if (i < fadeInSamples) i.toDouble() / fadeInSamples else 1.0
            val envOut = if (i > totalSamples - fadeOutSamples) {
                (totalSamples - i).toDouble() / fadeOutSamples
            } else {
                1.0
            }
            val shaped = buffer[i] * envIn * envOut
            buffer[i] = shaped
            val absV = kotlin.math.abs(shaped)
            if (absV > maxAbs) maxAbs = absV
        }

        val normGain = (0.86 / maxAbs).coerceAtMost(1.8)
        val out = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            val scaled = (buffer[i] * normGain * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = scaled.toShort()
        }
        return out
    }

    private fun renderInstrumentSample(
        timbre: String,
        freq: Double,
        tLocal: Double,
        progress: Double
    ): Double {
        return when (timbre) {
            "shehnai" -> {
                // Rich reed harmonics + subtle classical gamak vibrato
                val vibrato = 1.0 + 0.008 * sin(2.0 * PI * 5.8 * tLocal)
                val f = freq * vibrato
                val attack = (tLocal / 0.045).coerceIn(0.0, 1.0)
                val release = ((1.0 - progress) / 0.16).coerceIn(0.0, 1.0)
                val env = attack * release
                val wave = 0.56 * sin(2.0 * PI * f * tLocal) +
                    0.26 * sin(2.0 * PI * f * 2.0 * tLocal) +
                    0.18 * sin(2.0 * PI * f * 3.0 * tLocal) +
                    0.09 * sin(2.0 * PI * f * 4.0 * tLocal)
                wave * env
            }

            "flute" -> {
                // Warm breathy Bansuri flute (pure fundamental + gentle 2nd harmonic + gentle vibrato)
                val vibrato = 1.0 + 0.005 * sin(2.0 * PI * 4.6 * tLocal)
                val f = freq * vibrato
                val attack = (tLocal / 0.08).coerceIn(0.0, 1.0)
                val release = ((1.0 - progress) / 0.22).coerceIn(0.0, 1.0)
                val env = attack * release
                val wave = 0.78 * sin(2.0 * PI * f * tLocal) +
                    0.18 * sin(2.0 * PI * f * 2.0 * tLocal) +
                    0.05 * sin(2.0 * PI * f * 3.0 * tLocal)
                wave * env
            }

            "garba" -> {
                // Energetic festive folk lead
                val attack = (tLocal / 0.025).coerceIn(0.0, 1.0)
                val decay = exp(-tLocal * 2.6)
                val release = ((1.0 - progress) / 0.14).coerceIn(0.0, 1.0)
                val env = attack * (0.45 + 0.55 * decay) * release
                val wave = 0.62 * sin(2.0 * PI * freq * tLocal) +
                    0.28 * sin(2.0 * PI * freq * 2.0 * tLocal) +
                    0.12 * sin(2.0 * PI * freq * 3.0 * tLocal)
                wave * env
            }

            else -> {
                // Santoor / acoustic plucked chimes
                val attack = (tLocal / 0.012).coerceIn(0.0, 1.0)
                val decay = exp(-tLocal * 3.4)
                val release = ((1.0 - progress) / 0.12).coerceIn(0.0, 1.0)
                val env = attack * decay * release
                val wave = 0.68 * sin(2.0 * PI * freq * tLocal) +
                    0.24 * sin(2.0 * PI * freq * 2.0 * tLocal) +
                    0.10 * sin(2.0 * PI * freq * 3.0 * tLocal) +
                    0.05 * sin(2.0 * PI * freq * 4.0 * tLocal)
                wave * env
            }
        }
    }

    /**
     * Encodes 16-bit signed mono PCM samples into a standards-compliant RIFF/WAVE byte array.
     */
    fun encodePcm16MonoWav(samples: ShortArray, sampleRate: Int): ByteArray {
        val dataSize = samples.size * 2
        val byteRate = sampleRate * 2
        val out = ByteArrayOutputStream(44 + dataSize)

        fun writeString(s: String) = out.write(s.toByteArray(Charsets.US_ASCII))
        fun writeIntLE(v: Int) {
            out.write(v and 0xFF)
            out.write((v shr 8) and 0xFF)
            out.write((v shr 16) and 0xFF)
            out.write((v shr 24) and 0xFF)
        }
        fun writeShortLE(v: Int) {
            out.write(v and 0xFF)
            out.write((v shr 8) and 0xFF)
        }

        writeString("RIFF")
        writeIntLE(36 + dataSize)
        writeString("WAVE")
        writeString("fmt ")
        writeIntLE(16) // PCM fmt chunk size
        writeShortLE(1) // PCM audio format
        writeShortLE(1) // 1 channel (mono)
        writeIntLE(sampleRate)
        writeIntLE(byteRate)
        writeShortLE(2) // block align
        writeShortLE(16) // bits per sample
        writeString("data")
        writeIntLE(dataSize)

        for (sample in samples) {
            val v = sample.toInt()
            out.write(v and 0xFF)
            out.write((v shr 8) and 0xFF)
        }
        return out.toByteArray()
    }

    fun computeWaveformBars(samples: ShortArray, barCount: Int = 36): List<Float> {
        if (samples.isEmpty() || barCount <= 0) return List(barCount.coerceAtLeast(1)) { 0.35f }
        val step = (samples.size / barCount).coerceAtLeast(1)
        val raw = FloatArray(barCount)
        var maxPeak = 1f
        for (b in 0 until barCount) {
            val start = b * step
            val end = minOf(start + step, samples.size)
            var peak = 0
            var idx = start
            while (idx < end) {
                val a = kotlin.math.abs(samples[idx].toInt())
                if (a > peak) peak = a
                idx += 8
            }
            raw[b] = peak.toFloat()
            if (peak > maxPeak) maxPeak = peak.toFloat()
        }
        return raw.map { (it / maxPeak).coerceIn(0.18f, 1.0f) }
    }

    private fun buildWaveformPreviewFromPcm(bytes: ByteArray, barCount: Int = 36): List<Float> {
        if (bytes.size < 128) return List(barCount) { 0.45f }
        val step = (bytes.size / barCount).coerceAtLeast(1)
        return List(barCount) { idx ->
            val v = kotlin.math.abs(bytes[(idx * step).coerceAtMost(bytes.lastIndex)].toInt()) / 128f
            v.coerceIn(0.2f, 1.0f)
        }
    }

    /**
     * Shares a generated celebration audio file via FileProvider to WhatsApp or Android share sheet.
     */
    fun shareTrackAudio(
        context: Context,
        track: GeneratedParivarTrack,
        language: AppLanguage
    ): Boolean = runCatching {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            track.audioFile
        )
        val mime = if (track.audioFile.extension.equals("mp3", true)) "audio/mpeg" else "audio/wav"
        val caption = if (language == AppLanguage.GUJARATI) {
            "🎵 ${track.titleGu}\nબગલા પરિવાર મ્યુઝિક અને ધૂન સ્ટુડિયો દ્વારા બનાવેલ શુભ ધૂન"
        } else {
            "🎵 ${track.titleEn}\nCreated with Bagla Parivar Music & Tune Studio"
        }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(
                shareIntent,
                if (language == AppLanguage.GUJARATI) "શુભ ધૂન શેર કરો" else "Share Celebration Tune"
            )
        )
        true
    }.getOrDefault(false)

    /**
     * Saves the generated audio file into the device's Downloads/BaglaParivar folder using
     * zero-permission MediaStore (API 29+) or app-scoped external Music directory on older APIs.
     */
    suspend fun saveTrackToDownloads(
        context: Context,
        track: GeneratedParivarTrack
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val safeName = ContactAndExportHelpers.sanitizeFileNameToken(track.titleEn, "BaglaTune") +
                "_" + (track.createdAtMillis % 10000) + "." + track.audioFile.extension.ifBlank { "wav" }
            val mime = if (track.audioFile.extension.equals("mp3", true)) "audio/mpeg" else "audio/wav"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                    put(MediaStore.Downloads.MIME_TYPE, mime)
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/BaglaParivar")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                val uri = resolver.insert(collection, values)
                    ?: error("Could not create MediaStore entry")
                resolver.openOutputStream(uri)?.use { out ->
                    track.audioFile.inputStream().use { input -> input.copyTo(out) }
                } ?: error("Could not open MediaStore output stream")
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                "Downloads/BaglaParivar/$safeName"
            } else {
                val dir = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: context.filesDir
                val target = File(dir, safeName)
                track.audioFile.copyTo(target, overwrite = true)
                target.name
            }
        }
    }
}
