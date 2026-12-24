package com.mosman.wird.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Settings
import com.mosman.wird.ui.theme.SetStatusBarAppearance
import com.mosman.wird.audio.RecitationModel
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableFloatStateOf
import com.mosman.wird.audio.AudioQuality
import com.mosman.wird.data.ReadingMode
import com.mosman.wird.data.ThemeMode
import com.mosman.wird.audio.AudioState
import com.mosman.wird.audio.Recitation
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.LocalContext
import com.mosman.wird.domain.Assignment
import com.mosman.wird.domain.Mushaf
import com.mosman.wird.domain.HeardResult
import com.mosman.wird.domain.heardLabel
import com.mosman.wird.domain.judgeRecitation
import com.mosman.wird.domain.Surah
import com.mosman.wird.domain.versesOn
import com.mosman.wird.domain.pages
import com.mosman.wird.domain.portionKeys
import com.mosman.wird.mushaf.MushafRepository
import com.mosman.wird.ui.theme.LocalWirdColors
import com.mosman.wird.ui.theme.Scale
import com.mosman.wird.ui.theme.WirdTheme
import kotlinx.coroutines.delay

/** Long enough to notice and read, short enough not to feel like a splash screen. */
private const val FIRST_RUN_CHROME_MS = 3_500L

/** The floating player bar's height, and the gap around it. */
private val PLAYER_BAR_ROOM = 124.dp

/**
 * Today's portion, and the mushaf around it.
 *
 * The portion is the front door: the app opens here, on this page, marked. Sacred Rule 5.
 *
 * **The page carries no permanent chrome.** Tap it and a slim bar appears with the ways
 * out — settings, another surah, back to today; tap again and it goes. That is what every
 * serious reading app does, and it is the only arrangement that survives more controls
 * being added: the links used to sit at the foot of the page, which meant scrolling to the
 * end of the Qur'an to reach settings. Fine for one link, wrong for four, and task 6 adds
 * the most important one of all.
 */
@Composable
fun TodayScreen(
    assignment: Assignment,
    /** Where the reader said they were, when that is partway down the first page. */
    startVerse: Pair<Int, Int>? = null,
    /** Start playing today's portion as soon as the page opens. [onListenStarted] clears it. */
    listenOnOpen: Boolean = false,
    onListenStarted: () -> Unit = {},
    onSettings: () -> Unit = {},
    /** A page to open, set when a surah is picked from the Sūrahs tab. Consumed once. */
    openPage: Int? = null,
    onOpenPageHandled: () -> Unit = {},
    /** False until the reader has been shown, once, that the page is tappable. */
    hasSeenChrome: Boolean = true,
    onChromeSeen: () -> Unit = {},
    /** How today was marked, or null if it has not been. */
    doneMethod: com.mosman.wird.domain.Method? = null,
    progress: com.mosman.wird.domain.Progress? = null,
    hasRecording: Boolean = false,
    /** Runs the recitation check on today's recording. Null when this phone cannot. */
    onCheckRecitation: (() -> Unit)? = null,
    /** What that check is doing or found. PLAN task 14. */
    checkState: CheckState = CheckState.Idle,
    /** Ayahs the recitation check could not follow, painted on the page. PLAN task 14. */
    reviewVerses: Set<String> = emptySet(),
    audioFile: () -> java.io.File = { java.io.File("") },
    /** Which Shatri recording to fetch. The reader's data, so the reader's choice. */
    audioQuality: AudioQuality = AudioQuality.LIGHT,
    readingMode: ReadingMode = ReadingMode.READING,
    /** Whether the app is painting dark right now. Drives the overflow's checkbox. */
    dark: Boolean = true,
    /** Flips light/dark from the page itself, which is where it is wanted. */
    onNightMode: () -> Unit = {},
    /** Leaves the mushaf. Also what the system back gesture does here. */
    onBack: () -> Unit = {},
    /** Whether a given ayah is saved. Asked per selection, not held as a list. */
    isBookmarked: (String) -> Boolean = { false },
    onToggleBookmark: (String) -> Unit = {},
    onPageVisited: (Int) -> Unit = {},
    onDone: (com.mosman.wird.domain.Method, java.io.File?) -> Unit = { _, _ -> },
    onUndo: () -> Unit = {},
    /** Whether this is the dedicated Today's Wird reader or the general Sūrah reader. */
    isWirdSession: Boolean = true,
    /** Navigates to the Sūrahs tab from the Wird hamburger menu. */
    onBrowseSurahs: (() -> Unit)? = null,
    onDownloadModel: ((RecitationModel) -> Unit)? = null,
    isModelReady: Boolean = false,
    onOpenSettings: ((SettingsSubScreen, SettingsDialog?) -> Unit)? = null,
    onSearch: (() -> Unit)? = null,
) {
    val colors = LocalWirdColors.current
    val todaysPages = remember(assignment) { assignment.pages }
    var showJump by remember { mutableStateOf(false) }
    val initialP = remember { openPage ?: if (isWirdSession) todaysPages.first() else 1 }
    var current by remember { mutableIntStateOf(initialP) }
    var jump by remember { mutableStateOf<PageJump?>(null) }
    var jumpCount by remember { mutableIntStateOf(0) }
    val allowedRange = remember(isWirdSession, todaysPages) {
        if (isWirdSession) (todaysPages.first() - 2).coerceAtLeast(1) .. (todaysPages.last() + 2).coerceAtMost(Mushaf.PAGES)
        else null
    }
    val offToday = isWirdSession && (current !in todaysPages)

    // Keyed by page, not stored as "the current one".
    //
    // The first version wrote the surah only when the drawn page matched `current`, and
    // during a swipe those two are briefly out of step, so the update was dropped and the
    // name never changed. Remembering every page it has drawn removes the race entirely.
    val pageInfo = remember { mutableStateMapOf<Int, Pair<String, Int>>() }

    // Open with the bar showing the very first time, then let it go.
    //
    // Nothing on a clean page announces that it is tappable. Mutalib asked whether this
    // should be a hamburger icon; it would announce itself, but at the price of a mark
    // parked on the Qur'an forever. Showing the bar once and withdrawing it teaches the
    // same gesture and leaves the page alone afterwards.
    var chromeShown by remember { mutableStateOf(!hasSeenChrome) }
    /** The ayah long-pressed, if any. Drives the wash and the floating toolbar. */
    var selectedVerse by remember { mutableStateOf<String?>(null) }
    /** Bumped on every bookmark toggle, so the icon re-reads the store. */
    var bookmarkTick by remember { mutableIntStateOf(0) }
    /**
     * Reading the translation instead of the mushaf. PROFILE.md section 5z.
     *
     * Not persisted on purpose: the mushaf is what Wird is for, so a session that ends in
     * translation mode should not open there tomorrow.
     */
    var translationMode by remember { mutableStateOf(false) }
    val context0 = LocalContext.current
    val store = remember(context0) { com.mosman.wird.data.WirdStore(context0) }
    /**
     * Which translation sources to display: the reader's choice in Settings, all of the bundled
     * ones unless they picked one. Changing it here lasts for this visit only.
     */
    var selectedTranslationSources by remember { mutableStateOf(store.defaultTranslationSources) }
    var showAyahBeforeTranslation by remember { mutableStateOf(store.ayahBeforeTranslation) }
    var showTranslationDialog by remember { mutableStateOf(false) }

    // Pressing back while in translation view smoothly returns to mushaf view
    BackHandler(enabled = translationMode) {
        translationMode = false
    }

    // Recording lives up here, not in the footer control. The record button is at the
    // foot of the page, so the moment you start you scroll up to read — and anything down
    // there goes out of sight. Mutalib started a recitation and could not tell it was on.
    val recitation = remember { Recitation(context0) }
    var recording by remember { mutableStateOf(false) }
    var seconds by remember { mutableIntStateOf(0) }
    // One loudness sample per second of recording. PLAN task 14: this is what decides whether
    // a recording sounds like a recitation at all, and it costs nothing to collect because
    // MediaRecorder is already counting it.
    var levels by remember { mutableStateOf<List<Int>>(emptyList()) }
    var heard by remember { mutableStateOf<HeardResult?>(null) }
    var level by remember { mutableFloatStateOf(0f) }
    var problem by remember { mutableStateOf<String?>(null) }
    var showRecordingExitDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = recording) {
        showRecordingExitDialog = true
    }

    DisposableEffect(Unit) {
        onDispose {
            if (recording) {
                val file = recitation.stop()
                if (file != null) {
                    onDone(com.mosman.wird.domain.Method.RECITED, file)
                }
            } else {
                recitation.release()
            }
        }
    }

    LaunchedEffect(recording) {
        seconds = 0
        level = 0f
        levels = emptyList()
        var ticks = 0
        var peakThisSecond = 0f
        while (recording) {
            // Poll faster than the clock so the meter follows a voice rather than a
            // second hand. getMaxAmplitude reports the peak since the last call.
            delay(80)
            level = recitation.level()

            // ⚠ **The same reading feeds the meter and the check.** getMaxAmplitude resets
            // itself when read, so a second caller would see a fraction of the sound and both
            // would conclude the room was quiet. PLAN task 14's samples are therefore taken
            // from the value the meter already has, never from a second call.
            peakThisSecond = maxOf(peakThisSecond, level)
            if (++ticks % 12 == 0) {
                seconds++
                // Back to the raw 0..32767 the domain works in, undoing the meter's square
                // root. Judging in the API's own units keeps the thresholds meaningful to
                // anyone reading them against Android's documentation.
                levels = levels + (peakThisSecond * peakThisSecond * 32_767f).toInt()
                peakThisSecond = 0f
            }
        }
        level = 0f
    }

    // The verdict is a note beside the day, not a gate on it. Cleared when it is read.
    LaunchedEffect(heard) {
        val h = heard ?: return@LaunchedEffect
        problem = heardLabel(h)
        android.util.Log.i("WirdHeard", "recitation: ${h.verdict} ${h.spokenSeconds}/${h.totalSeconds}s share=${h.spokenShare}")
    }

    // A pick from the Sūrahs tab arrives as a page number rather than a navigation event,
    // because the pager owns where it is. Consumed once, so returning to the tab later does
    // not silently jump you again.
    LaunchedEffect(openPage) {
        val p = openPage ?: return@LaunchedEffect
        jumpCount++
        jump = PageJump(p, jumpCount)
        chromeShown = true
        onOpenPageHandled()
    }

    LaunchedEffect(hasSeenChrome) {
        if (hasSeenChrome) return@LaunchedEffect
        delay(FIRST_RUN_CHROME_MS)
        chromeShown = false
        onChromeSeen()
    }

    // The one rule about what is lit, defined once so the bar and the page agree.
    val litFor: (com.mosman.wird.mushaf.MushafPage) -> Set<String> = remember(assignment, startVerse, todaysPages) {
        { page ->
            // dark means today, pale means not today — on every page, no exceptions.
            if (page.page !in todaysPages) {
                emptySet()
            } else {
                assignment.versesOn(page, startVerse)
            }
        }
    }

    // Warm one page either side of today's, once, in the background.
    val context = LocalContext.current
    LaunchedEffect(todaysPages) {
        MushafRepository(context).prefetchAround(todaysPages.first())
    }

    // ---- a reciter reading today's portion (task 9). The rules are in PageListening.kt ----
    val scope = rememberCoroutineScope()
    val listening = remember { PageListening(context, store, scope) }
    var showReciterPicker by remember { mutableStateOf(false) }
    var showRangePlayDialog by remember { mutableStateOf(false) }
    var rangePlayStartVerse by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) { onDispose { listening.release() } }

    fun listen(startAt: String? = null) = listening.listen(audioQuality, startAt) {
        versesToHear(store.downloadAmount, current, todaysPages, assignment.portionKeys(startVerse).toSet())
    }

    // "Play it" in the chat. It only opened this page before, and nothing played.
    LaunchedEffect(listenOnOpen) {
        if (!listenOnOpen) return@LaunchedEffect
        onListenStarted()
        listen()
    }

    // **The reading surface carries its own light and dark.** His instruction, 2026-08-19:
    // *"home and menu are in dark mode but page is light mode."* Everything below sits in the
    // page's theme rather than the app's, so the chrome can follow the phone while the mushaf
    // stays a printed object. The toolbar and the verse sheet come with it, because a dark bar
    // over a light page is two surfaces arguing.
    SetStatusBarAppearance(isLightBackground = !dark)

    WirdTheme(mode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LocalWirdColors.current.page),
    ) {
        AudioControls(
            listening = listening,
            surah = pageInfo[current]?.first?.takeIf { it.isNotEmpty() }
                ?: com.mosman.wird.domain.SurahIndex.on(current).firstOrNull()?.name.orEmpty(),
            page = current,
            offToday = current !in todaysPages,
            chromeShown = chromeShown,
            recording = recording,
            // You can still long-press an ayah while something is playing, and then both
            // want the same strip of screen. The bar steps up over the toolbar rather
            // than fighting it for the bottom edge.
            aboveToolbar = selectedVerse != null,
            showReciterPicker = showReciterPicker,
            onShowReciterPicker = { showReciterPicker = it },
            onPlay = { listen() },
            onManageOfflineVoices = { onOpenSettings?.invoke(SettingsSubScreen.AUDIO_MANAGER, null) },
        )

        // **Two ways to read the same page, and the mushaf is the default every time.**
        // section 5z: the translation is a separate mode rather than English poured between
        // the mushaf's lines, because those lines are a per-page font's typesetting and an
        // inserted paragraph destroys them.
        if (translationMode) {
            TranslationScreen(
                pageNumber = current,
                modifier = Modifier.safeDrawingPadding().padding(top = 58.dp),
                showAyah = store.ayahBeforeTranslation,
                sources = selectedTranslationSources,
                onSelectSources = { selectedTranslationSources = it },
                onBackgroundTap = { chromeShown = !chromeShown },
            )
        } else {
        MushafPager(
            initialPage = initialP,
            jump = jump,
            highlightPortion = isWirdSession,
            allowedPageRange = allowedRange,
            modifier = Modifier.safeDrawingPadding().padding(top = 58.dp),
            onPageChanged = {
                current = it
                onPageVisited(it)
            },
            onBackgroundTap = { chromeShown = !chromeShown },
            // Name the page the same way the page names itself. Using page.surahName
            // here is what put "Fatir" in the bar while the page said "Ya-Sin 4-12".
            onPageShown = { page ->
                pageInfo[page.page] = surahLabelFor(page, litFor(page)) to page.juz
            },
            lit = litFor,
            // Only while it is actually playing. A download in progress marks nothing —
            // the page should not start rearranging itself before you hear anything.
            reciting = (listening.audio as? AudioState.Playing)?.verseKey,
            review = reviewVerses,
            selected = selectedVerse,
            selectedVerses = if (listening.repeatRange > 1 && listening.isGoing) listening.loaded.toSet() else emptySet(),
            // Long-press selects; a plain tap still belongs to the background handler that
            // shows the chrome, so selecting cannot be done by accident while reading.
            onWordLongPress = { key ->
                // Not while recording: the toolbar plays sound, which the microphone would keep.
                if (!recording) {
                    selectedVerse = if (selectedVerse == key) null else key
                    chromeShown = false
                }
            },
            footer = { page ->
                // Only under today's reading. On a page you are browsing there is nothing
                // to finish, and a "done" button there would be marking the wrong thing.
                if (isWirdSession && page.page == todaysPages.last()) {
                    DoneControl(
                        doneMethod = doneMethod,
                        mode = readingMode,
                        hasRecording = hasRecording,
                        onCheck = onCheckRecitation,
                        checkState = checkState,
                        recording = recording,
                        problem = problem,
                        onStartRecording = {
                            problem = null
                            // Or the microphone hears the reciter, and that is kept as theirs.
                            listening.stop()
                            selectedVerse = null
                            if (recitation.start(audioFile())) {
                                recording = true
                            } else {
                                problem = "The microphone didn't start. Try again."
                            }
                        },
                        onMicRefused = {
                            problem = "Wird needs the microphone to hear you recite. " +
                                "You can still mark it read."
                        },
                        onTap = { onDone(com.mosman.wird.domain.Method.TAPPED, null) },
                        onPlay = { recitation.play(audioFile()) },
                        onUndo = onUndo,
                        audio = listening.audio,
                        onListen = { listen() },
                        page = page.page,
                        ayahCount = page.ayahCount(litFor(page)),
                        surahName = surahLabelFor(page, litFor(page)),
                        progress = progress,
                        onDownloadModel = onDownloadModel,
                        isModelReady = isModelReady,
                    )
                    // Room to scroll "I read it" clear of the player bar, which floats over it.
                    if (listening.isGoing) Spacer(Modifier.height(PLAYER_BAR_ROOM))
                }
            },
        )

        }

        // The listening glow, at the edges where it cannot cover the page.
        RecitationGlow(active = recording, level = level)

        AnimatedVisibility(
            visible = recording,
            modifier = Modifier.align(Alignment.TopCenter),
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
        ) {
            RecordingBar(
                seconds = seconds,
                level = level,
                onStop = {
                    recording = false
                    val file = recitation.stop()
                    if (file == null) {
                        problem = "That was too short to keep. Nothing was saved."
                    } else {
                        // ⚠ **The verdict never gates the day.** PLAN task 14's check is
                        // loudness, which cannot tell recitation from any other speech, so
                        // letting it veto a recording would be the app calling someone a liar
                        // on evidence it does not have. The day is marked either way and the
                        // reading is shown beside it — Sacred Rule 6 asks the app not to
                        // overstate, and that cuts both directions.
                        heard = judgeRecitation(levels)
                        onDone(com.mosman.wird.domain.Method.RECITED, file)
                    }
                },
                onCancel = {
                    recording = false
                    recitation.cancel()
                },
            )
        }

        AnimatedVisibility(
            visible = chromeShown && !recording,
            modifier = Modifier.align(Alignment.TopCenter),
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
        ) {
            val pageVerseKey = remember(current) {
                val s = com.mosman.wird.domain.SurahIndex.on(current).firstOrNull()?.number ?: 1
                "$s:1"
            }
            ChromeBar(
                surah = pageInfo[current]?.first.orEmpty(),
                page = current,
                juz = pageInfo[current]?.second ?: 0,
                progress = progress,
                offToday = offToday,
                isWirdSession = isWirdSession,
                onBrowseSurahs = onBrowseSurahs,
                onSettings = { chromeShown = false; onSettings() },
                onSearch = onSearch?.let { action -> { chromeShown = false; action() } },
                audio = listening.audio,
                // The bar stays up while it plays. It is the only stop control, and a
                // stop button that vanishes the moment you use it is how you end up
                // tapping the page trying to find it again.
                onListen = { listen() },
                reciter = listening.reciter,
                onChangeReciter = { showReciterPicker = true },
                dark = dark,
                onNightMode = onNightMode,
                onBack = {
                    if (recording) {
                        showRecordingExitDialog = true
                    } else {
                        onBack()
                    }
                },
                translation = translationMode,
                onToggleTranslation = { translationMode = !translationMode },
                onOpenTranslationDialog = {
                    if (translationMode) {
                        translationMode = false
                    } else {
                        showTranslationDialog = true
                    }
                },
                bookmarked = remember(pageVerseKey, bookmarkTick) { isBookmarked(pageVerseKey) },
                onToggleBookmark = {
                    onToggleBookmark(pageVerseKey)
                    bookmarkTick++
                },
                selectedSources = selectedTranslationSources,
                onSelectSources = { selectedTranslationSources = it },
            )
        }

        if (showTranslationDialog) {
            TranslationDialog(
                isTranslationActive = translationMode,
                selectedSources = selectedTranslationSources,
                showAyahBeforeTranslation = showAyahBeforeTranslation,
                onToggleActive = { active ->
                    translationMode = active
                },
                onSelectSources = { sources ->
                    selectedTranslationSources = sources
                    translationMode = true
                },
                onToggleShowAyah = { show ->
                    showAyahBeforeTranslation = show
                    store.ayahBeforeTranslation = show
                },
                onDismiss = { showTranslationDialog = false },
            )
        }

        // Option B: Top Ribbon Banner for Return to Today's Wird
        AnimatedVisibility(
            visible = isWirdSession && offToday,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .safeDrawingPadding()
                .padding(top = if (chromeShown) 70.dp else 12.dp)
                .zIndex(10f),
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
        ) {
            ReturnToWirdTopBanner(
                currentPage = current,
                assignedPage = todaysPages.first(),
                onClick = {
                    jumpCount++
                    jump = PageJump(todaysPages.first(), jumpCount)
                },
            )
        }
    }

    // The toolbar for a selected ayah. Pinned near the foot rather than floated over the
    // exact word: the reference anchors it to the selection, which needs the word's screen
    // position, and the page is a scrolling pager of measured glyph rows. A fixed anchor is
    // honest and reachable; chasing the word would be guesswork.
    selectedVerse?.let { key ->
        val surahName = com.mosman.wird.domain.SurahIndex
            .byNumber(key.substringBefore(':').toIntOrNull() ?: 0)?.name.orEmpty()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(bottom = Scale.space8),
            contentAlignment = Alignment.BottomCenter,
        ) {
            VerseActions(
                verseKey = key,
                // Read through a counter so the icon flips the moment it is tapped: the store
                // is a file, and a plain call would be recomposed from stale state.
                bookmarked = remember(key, bookmarkTick) { isBookmarked(key) },
                onBookmark = {
                    onToggleBookmark(key)
                    bookmarkTick++
                },
                onPlay = {
                    listen(startAt = key)
                    // **The toolbar closes once it has been used.** Both it and the playback
                    // bar are pinned to the bottom, so leaving it up stacked one on the other
                    // — the ayah label was clipped and half the play button was behind a
                    // share icon. Acting on a selection also finishes with it.
                    selectedVerse = null
                },
                onPlayRange = {
                    rangePlayStartVerse = key
                    showRangePlayDialog = true
                    selectedVerse = null
                },
                onOpenElsewhere = OpenElsewhere.intentFor(context, key)?.let { i ->
                    {
                        context.startActivity(i)
                        selectedVerse = null
                    }
                },
                onShare = {
                    val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(
                            android.content.Intent.EXTRA_TEXT,
                            shareTextFor(key, surahName),
                        )
                    }
                    context.startActivity(
                        android.content.Intent.createChooser(send, "Share this ayah")
                    )
                    selectedVerse = null
                },
                onDismiss = { selectedVerse = null },
            )
        }
    }

    if (showJump) {
        SurahJumpSheet(
            onDismiss = { showJump = false },
            onPick = { surah: Surah ->
                jumpCount++
                jump = PageJump(surah.firstPage, jumpCount)
                showJump = false
            },
        )
    }

    listening.waiting?.let { asked ->
        ClayConfirmDialog(
            title = "Download Reciter Audio?",
            message = "This connection may use mobile data. Download recitation (~${String.format(java.util.Locale.US, "%.1f", asked.megabytes)} MB) by ${listening.reciter}?",
            confirmLabel = "Download with data",
            cancelLabel = "Wait for Wi-Fi",
            onConfirm = { listening.answerDataQuestion(download = true) },
            onDismiss = { listening.answerDataQuestion(download = false) },
        )
    }

    if (showRecordingExitDialog) {
        RecordingExitDialog(
            onKeepReciting = {
                showRecordingExitDialog = false
            },
            onStopAndKeep = {
                showRecordingExitDialog = false
                recording = false
                val file = recitation.stop()
                if (file != null) {
                    heard = judgeRecitation(levels)
                    onDone(com.mosman.wird.domain.Method.RECITED, file)
                }
                onBack()
            },
            onDiscard = {
                showRecordingExitDialog = false
                recording = false
                recitation.cancel()
                onBack()
            },
        )
    }

    rangePlayStartVerse?.let { startV ->
        if (showRangePlayDialog) {
            RangePlayDialog(
                startVerse = startV,
                onDismiss = {
                    showRangePlayDialog = false
                    rangePlayStartVerse = null
                },
                onPlayRange = { verses, repeatRangeCount, repeatEachCount ->
                    showRangePlayDialog = false
                    rangePlayStartVerse = null
                    listening.playRange(verses, repeatRangeCount, repeatEachCount, audioQuality)
                },
            )
        }
    }
    }
}

// No hand-written juz table lives here. The first draft of this file had one — thirty page
// numbers typed from memory — which is precisely the kind of Qur'anic metadata this
// project refuses to guess at. The API reports `juz_number` for every page and
// MushafPage already carries it, so the bar reads the page it is actually showing.
