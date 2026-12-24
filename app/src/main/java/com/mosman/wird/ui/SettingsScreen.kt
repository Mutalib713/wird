package com.mosman.wird.ui

import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import com.mosman.wird.audio.AudioQuality
import com.mosman.wird.audio.RecitationModel
import com.mosman.wird.data.DataOnDevice
import com.mosman.wird.data.ReadingMode
import com.mosman.wird.data.ThemeMode
import com.mosman.wird.data.WirdStore
import com.mosman.wird.domain.AwayPeriod
import com.mosman.wird.domain.Mushaf
import com.mosman.wird.domain.NudgeSchedule
import com.mosman.wird.domain.ReadingDirection
import com.mosman.wird.domain.ReadingPlan
import com.mosman.wird.domain.Surah
import com.mosman.wird.nudge.Armed
import com.mosman.wird.nudge.placeIsGuessed
import com.mosman.wird.ui.theme.LocalWirdColors
import com.mosman.wird.ui.theme.SetStatusBarAppearance
import com.mosman.wird.domain.ReadingTrack
import com.mosman.wird.domain.TrackType
import com.mosman.wird.domain.TrackScheduleMode
import java.time.DayOfWeek
import com.mosman.wird.data.decodeSchedule
import com.mosman.wird.data.encodeSchedule

/** Sub-screens within the Settings flow. */
enum class SettingsSubScreen {
    MAIN,
    READING,
    NOTIFICATIONS,
    AUDIO_DOWNLOADS,
    DATA_PRIVACY,
    POSITION_PICKER,
    AUDIO_MANAGER,
}

/** Which popup modal dialog is open. Null means none. */
enum class SettingsDialog {
    DOWNLOAD_AMOUNT,
    DAILY_TARGET,
    READING_METHOD,
    READING_DIRECTION,
    WEEKLY_SCHEDULE,
    THEME,
    TRANSLATIONS,
    AUDIO_QUALITY,
    REMINDER,
    RECITER_PICKER,
    RECITATION_CHECKER_MODEL,
    BATTERY_OPT,
    REMINDER_DIAGNOSTIC,
    PRIVACY_PLEDGE,
    ABOUT_WIRD,
    PAGE_PREVIEW,
    SCHEDULE_MODE,
    LIFE_SPACE_MANAGER,
    EDIT_TRACK,
    MANAGE_TRACKS,
    TRACK_REMINDER_PROMPT,
}

/**
 * Settings screen.
 *
 * Designed in tactile claymorphism with:
 * - Direct Sūrah reading position selector.
 * - Dedicated Audio Manager subscreen for imam reciter selection and 114 Sūrah voice downloads.
 * - Separate Recitation checker model row with popup dialog for the on-device AI speech listener.
 * - Battery optimization row with explanation dialog and one-tap jump to app settings.
 * - Grouped clay cards with rounded 24dp surfaces, subtle highlights, and soft shadows.
 * - Tactile clay switches for instant on/off toggles.
 * - Modal dialog popups for multi-option settings.
 */
@Composable
fun SettingsScreen(
    theme: ThemeMode,
    plan: ReadingPlan,
    positionLabel: String,
    schedule: NudgeSchedule,
    armed: Armed?,
    away: AwayPeriod?,
    notificationsOn: Boolean = true,
    onFixNotifications: () -> Unit = {},
    model: RecitationModel? = null,
    fetchingModel: Pair<Long, Long>? = null,
    onGetModel: ((RecitationModel) -> Unit)? = null,
    downloadedModels: List<RecitationModel> = emptyList(),
    onUseModel: (RecitationModel) -> Unit = {},
    cachedPages: Pair<Int, Long> = 0 to 0L,
    downloading: Pair<Int, Int>? = null,
    onDownloadAll: () -> Unit = {},
    audioQuality: AudioQuality,
    readingMode: ReadingMode,
    direction: ReadingDirection = ReadingDirection.TOWARDS_NAS,
    onDirection: (ReadingDirection) -> Unit = {},
    onDevice: DataOnDevice?,
    onExport: () -> Unit,
    onDeleteRecordings: () -> Unit,
    exportNote: String?,
    onTheme: (ThemeMode) -> Unit,
    onPlan: (ReadingPlan) -> Unit,
    onSchedule: (NudgeSchedule) -> Unit,
    onResume: () -> Unit,
    onAudioQuality: (AudioQuality) -> Unit,
    onReadingMode: (ReadingMode) -> Unit,
    onUseLocation: () -> Unit,
    onPositionChanged: (Pair<Int, Int>?, Int) -> Unit = { _, _ -> },
    onLifeSpacesChanged: () -> Unit = {},
    asksGemini: Boolean = false,
    onAskGemini: (Boolean) -> Unit = {},
    onToolkitTour: () -> Unit = {},
    initialDialog: SettingsDialog? = null,
    initialSubScreen: SettingsSubScreen = SettingsSubScreen.MAIN,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    // The installed version, read from the app itself. About used to say "v1.0" while the app
    // was 0.1, and a typed number goes stale on every release.
    val versionName = remember(context) {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
            .getOrNull() ?: "?"
    }
    val store = remember(context) { WirdStore(context) }
    val colors = LocalWirdColors.current
    val isDark = colors.isDark
    val groundColor = colors.field
    val liveMushafProgress by com.mosman.wird.mushaf.MushafDownloadService.mushafProgress.collectAsState()

    // Current sub-screen
    var subScreen by remember(initialSubScreen) { mutableStateOf(initialSubScreen) }
    var currentPositionLabel by remember(positionLabel) { mutableStateOf(positionLabel) }

    // Reading Tracks & Schedules state
    var readingTracks by remember { mutableStateOf(store.getReadingTracks()) }
    var activeTrack by remember { mutableStateOf(store.activeTrack()) }
    var trackScheduleMode by remember { mutableStateOf(store.trackScheduleMode) }
    var editingTrack by remember { mutableStateOf<ReadingTrack?>(null) }
    var trackPendingReminderPrompt by remember { mutableStateOf<ReadingTrack?>(null) }

    // Store-backed state
    var surahTranslated by remember { mutableStateOf(store.surahTranslatedName) }
    var ayahTextSize by remember { mutableIntStateOf(store.ayahTextSize) }
    var downloadAmount by remember { mutableStateOf(store.downloadAmount) }
    var selectedTrans by remember { mutableStateOf(store.translationChoice) }
    var selectedReciter by remember { mutableStateOf(store.selectedReciter) }

    // Sūrah search & page picker state in Position Picker
    var positionSearchActive by remember { mutableStateOf(false) }
    var positionQuery by remember { mutableStateOf("") }
    val positionFocusRequester = remember { FocusRequester() }
    var pickingPageForSurah by remember { mutableStateOf<Int?>(null) }

    // Active popup dialog state
    var activeDialog by remember(initialDialog) { mutableStateOf<SettingsDialog?>(initialDialog) }

    LaunchedEffect(positionSearchActive) {
        if (positionSearchActive) {
            positionFocusRequester.requestFocus()
        }
    }

    // Intercept back button when inside a modal dialog, sub-screen, page picker, or on main settings
    BackHandler(enabled = true) {
        if (activeDialog != null) {
            activeDialog = null
        } else if (pickingPageForSurah != null) {
            pickingPageForSurah = null
        } else if (subScreen == SettingsSubScreen.POSITION_PICKER && positionSearchActive) {
            positionSearchActive = false
            positionQuery = ""
        } else if (subScreen != SettingsSubScreen.MAIN) {
            subScreen = SettingsSubScreen.MAIN
        } else {
            onBack()
        }
    }

    SetStatusBarAppearance(isLightBackground = !isDark)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(groundColor)
            .statusBarsPadding(),
    ) {
        when (subScreen) {
            // ================================================================
            // 1. MAIN SETTINGS SCREEN
            // ================================================================
            SettingsSubScreen.MAIN -> SettingsMain(
                theme = theme,
                onTheme = onTheme,
                onBack = onBack,
                surahTranslated = surahTranslated,
                store = store,
                isDark = isDark,
                onOpenDialog = { activeDialog = it },
                onOpenScreen = { subScreen = it },
                onSurahTranslatedChange = { surahTranslated = it },
                versionName = versionName,
            )

            SettingsSubScreen.READING -> ReadingSettings(
                plan = plan,
                schedule = schedule,
                readingMode = readingMode,
                direction = direction,
                currentPositionLabel = currentPositionLabel,
                readingTracks = readingTracks,
                activeTrack = activeTrack,
                trackScheduleMode = trackScheduleMode,
                ayahTextSize = ayahTextSize,
                selectedTrans = selectedTrans,
                store = store,
                isDark = isDark,
                onOpenDialog = { activeDialog = it },
                onBack = { subScreen = SettingsSubScreen.MAIN },
                onOpenScreen = { subScreen = it },
                onAyahTextSizeChange = { ayahTextSize = it },
            )

            SettingsSubScreen.AUDIO_DOWNLOADS -> AudioSettings(
                model = model,
                fetchingModel = fetchingModel,
                downloadedModels = downloadedModels,
                cachedPages = cachedPages,
                downloading = downloading,
                onDownloadAll = onDownloadAll,
                audioQuality = audioQuality,
                downloadAmount = downloadAmount,
                selectedReciter = selectedReciter,
                store = store,
                isDark = isDark,
                liveMushafProgress = liveMushafProgress,
                onOpenDialog = { activeDialog = it },
                onBack = { subScreen = SettingsSubScreen.MAIN },
                onOpenScreen = { subScreen = it },
            )

            SettingsSubScreen.NOTIFICATIONS -> NotificationSettings(
                schedule = schedule,
                away = away,
                notificationsOn = notificationsOn,
                placeIsGuessed = armed.placeIsGuessed(),
                onUseLocation = onUseLocation,
                onFixNotifications = onFixNotifications,
                onResume = onResume,
                activeTrack = activeTrack,
                store = store,
                isDark = isDark,
                activeDialog = activeDialog,
                onOpenDialog = { activeDialog = it },
                onBack = { subScreen = SettingsSubScreen.MAIN },
            )

            SettingsSubScreen.DATA_PRIVACY -> PrivacySettings(
                onDevice = onDevice,
                onExport = onExport,
                onDeleteRecordings = onDeleteRecordings,
                exportNote = exportNote,
                onToolkitTour = onToolkitTour,
                isDark = isDark,
                onLeaveSettings = onBack,
                onOpenDialog = { activeDialog = it },
                onBack = { subScreen = SettingsSubScreen.MAIN },
                versionName = versionName,
                asksGemini = asksGemini,
                onAskGemini = onAskGemini,
            )

            // ================================================================
            // 2. DIRECT SŪRAH READING POSITION PICKER
            // ================================================================
            SettingsSubScreen.POSITION_PICKER -> PositionPicker(
                onPositionChanged = onPositionChanged,
                surahTranslated = surahTranslated,
                positionSearchActive = positionSearchActive,
                positionQuery = positionQuery,
                positionFocusRequester = positionFocusRequester,
                pickingPageForSurah = pickingPageForSurah,
                store = store,
                isDark = isDark,
                onBack = { subScreen = SettingsSubScreen.MAIN },
                onCurrentPositionLabelChange = { currentPositionLabel = it },
                onPositionSearchActiveChange = { positionSearchActive = it },
                onPositionQueryChange = { positionQuery = it },
                onPickingPageForSurahChange = { pickingPageForSurah = it },
            )

            // ================================================================
            // 3. AUDIO MANAGER SUB-SCREEN
            // ================================================================
            SettingsSubScreen.AUDIO_MANAGER -> AudioManager(
                downloadAmount = downloadAmount,
                selectedReciter = selectedReciter,
                audioQuality = audioQuality,
                store = store,
                isDark = isDark,
                onOpenDialog = { activeDialog = it },
                onBack = { subScreen = SettingsSubScreen.MAIN },
                onDownloadAmountChange = { downloadAmount = it },
            )
        }

        // ====================================================================
        // Tactile Clay Dialog Popups
        // ====================================================================

        when (activeDialog) {
            SettingsDialog.DOWNLOAD_AMOUNT -> {
                ClayOptionDialog(
                    title = "Download amount",
                    options = listOf(
                        DialogOption("Page", "Page", "Download audio for current page only"),
                        DialogOption("Surah", "Surah", "Download audio for entire chapter"),
                        DialogOption("Juz", "Juz", "Download audio for full 20-page section"),
                    ),
                    selected = downloadAmount,
                    onSelect = {
                        downloadAmount = it
                        store.downloadAmount = it
                    },
                    onDismiss = { activeDialog = null },
                )
            }

            SettingsDialog.DAILY_TARGET -> {
                DailyTargetDialog(
                    currentUnits = plan.defaultUnits,
                    onSelect = { units, verses ->
                        // A verse target is saved as verses on the track. It used to be rounded
                        // to pages here ("15 verses" became 2 pages) and the number was lost.
                        store.editTrack(activeTrack.id) {
                            it.copy(dailyUnits = units, customTargetVerses = verses, repeatSurah = null)
                        }
                        activeTrack = store.activeTrack()
                        readingTracks = store.getReadingTracks()
                        onLifeSpacesChanged()
                    },
                    onDismiss = { activeDialog = null },
                )
            }

            SettingsDialog.READING_METHOD -> {
                ClayOptionDialog(
                    title = "Reading goal",
                    options = listOf(
                        DialogOption(ReadingMode.READING, "Read (Tilāwah)", "For regularly reading Qur'an with text open"),
                        DialogOption(ReadingMode.MEMORISING, "Memorize (Ḥifẓ)", "For learning new verses and reciting from memory"),
                    ),
                    selected = readingMode,
                    onSelect = onReadingMode,
                    onDismiss = { activeDialog = null },
                )
            }

            SettingsDialog.READING_DIRECTION -> {
                ClayOptionDialog(
                    title = "Reading order",
                    options = listOf(
                        DialogOption(
                            ReadingDirection.TOWARDS_FATIHAH,
                            "From An-Nās → Al-Fātiḥah",
                            "Start from the end of the Qur'an and work toward the beginning.",
                        ),
                        DialogOption(
                            ReadingDirection.TOWARDS_NAS,
                            "From Al-Fātiḥah → An-Nās",
                            "Start from the beginning and work toward the end.",
                        ),
                    ),
                    selected = direction,
                    onSelect = onDirection,
                    onDismiss = { activeDialog = null },
                )
            }

            SettingsDialog.WEEKLY_SCHEDULE -> {
                WeeklyScheduleDialog(
                    plan = plan,
                    onPlan = onPlan,
                    onDismiss = { activeDialog = null },
                )
            }

            SettingsDialog.THEME -> {
                ClayOptionDialog(
                    title = "Theme",
                    options = listOf(
                        DialogOption(ThemeMode.LIGHT, "Warm Cream", "Sanctuary light daytime palette"),
                        DialogOption(ThemeMode.DARK, "Night Dark", "Deep dark green nighttime palette"),
                        DialogOption(ThemeMode.SYSTEM, "Match Phone", "Follow system dark mode toggle"),
                    ),
                    selected = theme,
                    onSelect = onTheme,
                    onDismiss = { activeDialog = null },
                )
            }

            SettingsDialog.TRANSLATIONS -> {
                ClayOptionDialog(
                    title = "Translations",
                    // Only what ships in the app. This used to offer "The Clear Quran" and "Yusuf
                    // Ali", which were never in it, and saved a choice nothing read.
                    options = listOf(
                        DialogOption("all", "English, Hausa and transliteration", "All three, as the reading page shows them"),
                        DialogOption(com.mosman.wird.data.TranslationSource.SAHEEH.name, "English", "Saheeh International"),
                        DialogOption(com.mosman.wird.data.TranslationSource.HAUSA.name, "Hausa", "Abubakar Mahmud Gumi"),
                        DialogOption(com.mosman.wird.data.TranslationSource.TRANSLITERATION.name, "Transliteration", "The Arabic sounds in Latin letters"),
                    ),
                    selected = selectedTrans,
                    onSelect = {
                        selectedTrans = it
                        store.selectedTranslation = it
                    },
                    onDismiss = { activeDialog = null },
                )
            }

            SettingsDialog.AUDIO_QUALITY -> {
                ClayOptionDialog(
                    title = "Audio quality",
                    options = listOf(
                        DialogOption(AudioQuality.LIGHT, "Standard", "${pageSize(selectedReciter, AudioQuality.LIGHT)} · Recommended for mobile data"),
                        DialogOption(AudioQuality.BETTER, "High", "${pageSize(selectedReciter, AudioQuality.BETTER)} · Best sound quality"),
                    ),
                    selected = audioQuality,
                    onSelect = onAudioQuality,
                    onDismiss = { activeDialog = null },
                )
            }

            SettingsDialog.REMINDER -> {
                AdvancedReminderDialog(
                    initialTrack = activeTrack,
                    allTracks = readingTracks,
                    initialSchedule = activeTrack.reminderScheduleRaw?.let(::decodeSchedule) ?: schedule,
                    onSave = { track, newSchedule ->
                        // The track's own reminder, and nothing else. This used to also call
                        // onSchedule(), which overwrote the DEFAULT reminder every other track
                        // follows: saving 2 pm for a new track moved Daily Reading to 2 pm too.
                        // Found on the emulator, 2026-10-03.
                        store.editTrack(track.id) {
                            it.copy(reminderScheduleRaw = encodeSchedule(newSchedule))
                        }
                        readingTracks = store.getReadingTracks()
                        activeTrack = store.activeTrack()
                        onLifeSpacesChanged()
                        com.mosman.wird.nudge.NudgeScheduler.arm(context)
                        activeDialog = null
                    },
                    onDismiss = { activeDialog = null },
                )
            }

            SettingsDialog.RECITER_PICKER -> {
                ClayOptionDialog(
                    title = "Select Reciter",
                    options = listOf(
                        DialogOption("Abu Bakr al-Shatri", "Abu Bakr al-Shatri", "Murattal · Hafs an Asim (Default)"),
                        DialogOption("Mishary Rashid Alafasy", "Mishary Rashid Alafasy", "Murattal · Melodic & Clear"),
                        DialogOption("Mahmoud Khalil Al-Husary", "Mahmoud Khalil Al-Husary", "Murattal · Classical Master of Tajweed"),
                        DialogOption("Abdul Basit Abdul Samad", "Abdul Basit Abdul Samad", "Murattal · Celebrated Egyptian Reciter"),
                    ),
                    selected = selectedReciter,
                    onSelect = {
                        selectedReciter = it
                        store.selectedReciter = it
                    },
                    onDismiss = { activeDialog = null },
                )
            }

            SettingsDialog.RECITATION_CHECKER_MODEL -> {
                ClayOptionDialog(
                    title = "Recitation checker model",
                    options = listOf(
                        DialogOption(
                            RecitationModel.TINY,
                            "Whisper Compact (42 MB)",
                            "Faster on-device model, uses less RAM. Good for quick checks.",
                        ),
                        DialogOption(
                            RecitationModel.BASE,
                            "Whisper Accurate (78 MB)",
                            "Higher precision Arabic phoneme recognition. Recommended.",
                        ),
                    ),
                    selected = model ?: RecitationModel.TINY,
                    onSelect = { chosen ->
                        if (chosen in downloadedModels) {
                            onUseModel(chosen)
                        } else if (liveMushafProgress != null) {
                            android.widget.Toast.makeText(context, "Mushaf pages are currently downloading. Please wait for them to finish.", android.widget.Toast.LENGTH_SHORT).show()
                        } else if (onGetModel != null) {
                            onGetModel(chosen)
                        }
                    },
                    onDismiss = { activeDialog = null },
                )
            }

            SettingsDialog.BATTERY_OPT -> BatteryHelpDialog(
                isDark = isDark,
                onDismiss = { activeDialog = null },
            )

            SettingsDialog.REMINDER_DIAGNOSTIC -> ReminderCheckDialog(
                store = store,
                isDark = isDark,
                onDismiss = { activeDialog = null },
                onOpenDialog = { activeDialog = it },
            )

            SettingsDialog.PRIVACY_PLEDGE -> PrivacyPledgeDialog(
                isDark = isDark,
                onDismiss = { activeDialog = null },
            )

            SettingsDialog.ABOUT_WIRD -> {
                AboutScreen(
                    onBack = { activeDialog = null },
                )
            }

            SettingsDialog.PAGE_PREVIEW -> {
                SamplePagePreviewDialog(
                    initialSize = ayahTextSize,
                    onApplySize = { size ->
                        ayahTextSize = size
                        store.ayahTextSize = size
                    },
                    onClose = { activeDialog = null },
                )
            }

            SettingsDialog.SCHEDULE_MODE -> {
                ClayOptionDialog(
                    title = "Track schedule mode",
                    options = listOf(
                        DialogOption(
                            TrackScheduleMode.AUTOMATIC,
                            "Automatic (Recommended)",
                            "Activates tracks automatically based on the day of the week (e.g. Mon–Thu for weekday madrasa, Sat–Sun for weekend madrasa).",
                        ),
                        DialogOption(
                            TrackScheduleMode.MANUAL,
                            "Manual",
                            "You select which track is active by tapping its tab on the home screen.",
                        ),
                    ),
                    selected = trackScheduleMode,
                    onSelect = { mode ->
                        trackScheduleMode = mode
                        store.trackScheduleMode = mode
                        onLifeSpacesChanged()
                    },
                    onDismiss = { activeDialog = null },
                )
            }

            SettingsDialog.LIFE_SPACE_MANAGER,

            SettingsDialog.MANAGE_TRACKS -> {
                ManageTracksDialog(
                    tracks = readingTracks,
                    onEditTrack = { track: ReadingTrack ->
                        editingTrack = track
                        activeDialog = SettingsDialog.EDIT_TRACK
                    },
                    onAddNewTrack = {
                        editingTrack = ReadingTrack(
                            id = "track_${System.currentTimeMillis()}",
                            name = store.generateUniqueTrackName("Reading Track"),
                            type = TrackType.HIFZ,
                            activeDays = DayOfWeek.entries.toSet(),
                            positionUnit = 0,
                            direction = ReadingDirection.TOWARDS_NAS,
                            dailyUnits = 2,
                        )
                        activeDialog = SettingsDialog.EDIT_TRACK
                    },
                    onDeleteTrack = { trackId: String ->
                        store.deleteTrack(trackId)
                        readingTracks = store.getReadingTracks()
                        activeTrack = store.activeTrack()
                        onLifeSpacesChanged()
                    },
                    onDismiss = { activeDialog = null },
                )
            }

            SettingsDialog.EDIT_TRACK -> {
                val trackToEdit = editingTrack ?: ReadingTrack(
                    id = "track_${System.currentTimeMillis()}",
                    name = store.generateUniqueTrackName("Reading Track"),
                    type = TrackType.HIFZ,
                    activeDays = DayOfWeek.entries.toSet(),
                    dailyUnits = 2,
                )
                val isExisting = readingTracks.any { it.id == trackToEdit.id }
                val otherTrackNames = readingTracks.filter { it.id != trackToEdit.id }.map { it.name }
                EditTrackDialog(
                    track = trackToEdit,
                    canDelete = isExisting && readingTracks.size > 1,
                    existingTrackNames = otherTrackNames,
                    onSaveTrack = { updated ->
                        if (isExisting) {
                            store.editTrack(updated.id) { current ->
                                current.copy(
                                    name = updated.name,
                                    type = updated.type,
                                    intention = updated.intention,
                                    customTargetVerses = updated.customTargetVerses,
                                    activeDays = updated.activeDays,
                                    positionUnit = updated.positionUnit,
                                    dailyUnits = updated.dailyUnits,
                                    direction = updated.direction,
                                    startVerseSurah = updated.startVerseSurah,
                                    startVerseAyah = updated.startVerseAyah,
                                    repeatSurah = updated.repeatSurah,
                                    reminderScheduleRaw = updated.reminderScheduleRaw,
                                )
                            }
                            activeDialog = null
                        } else {
                            store.addTrack(updated)
                            trackPendingReminderPrompt = updated
                            activeDialog = SettingsDialog.TRACK_REMINDER_PROMPT
                        }
                        readingTracks = store.getReadingTracks()
                        activeTrack = store.activeTrack()
                        onLifeSpacesChanged()
                        editingTrack = null
                    },
                    onDeleteTrack = {
                        store.deleteTrack(trackToEdit.id)
                        readingTracks = store.getReadingTracks()
                        activeTrack = store.activeTrack()
                        onLifeSpacesChanged()
                        editingTrack = null
                        activeDialog = null
                    },
                    onDismiss = {
                        editingTrack = null
                        activeDialog = null
                    },
                )
            }

            SettingsDialog.TRACK_REMINDER_PROMPT -> {
                val promptTrack = trackPendingReminderPrompt ?: activeTrack
                TrackReminderPromptDialog(
                    track = promptTrack,
                    onCustomize = {
                        activeTrack = promptTrack
                        activeDialog = SettingsDialog.REMINDER
                        trackPendingReminderPrompt = null
                    },
                    onKeepCurrent = {
                        activeDialog = null
                        trackPendingReminderPrompt = null
                    },
                    onDismiss = {
                        activeDialog = null
                        trackPendingReminderPrompt = null
                    },
                )
            }

            null -> Unit
        }
    }
}

// ============================================================================
// Tactile Claymorphism UI Components
// ============================================================================

// ============================================================================
// Value formatting helpers
// ============================================================================
