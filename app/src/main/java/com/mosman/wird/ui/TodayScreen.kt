package com.mosman.wird.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.mosman.wird.ui.theme.SetStatusBarAppearance
import com.mosman.wird.ui.theme.clayCard
import com.mosman.wird.ui.theme.clayPill
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
import androidx.compose.ui.text.TextStyle
import com.mosman.wird.domain.Assignment
import com.mosman.wird.domain.Mushaf
import com.mosman.wird.domain.HeardResult
import com.mosman.wird.domain.heardLabel
import com.mosman.wird.domain.judgeRecitation
import com.mosman.wird.domain.Surah
import com.mosman.wird.domain.versesOn
import com.mosman.wird.domain.pages
import com.mosman.wird.mushaf.MushafRepository
import com.mosman.wird.ui.theme.LocalWirdColors
import com.mosman.wird.ui.theme.Scale
import com.mosman.wird.ui.theme.WirdTheme
import kotlinx.coroutines.delay

/** Long enough to notice and read, short enough not to feel like a splash screen. */
private const val FIRST_RUN_CHROME_MS = 3_500L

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
        versesToHear(MushafRepository(context), store.downloadAmount, current, todaysPages, litFor)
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
            message = "You are on mobile data. Download recitation (~${String.format(java.util.Locale.US, "%.1f", asked.megabytes)} MB) by ${listening.reciter}?",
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

/**
 * Where you are, and the ways out. Hidden until asked for; closes once you have chosen.
 *
 * Shaped after the app Mutalib actually reads in: the place you are on the left as a name
 * and a page, the actions as icons on the right. Icons rather than words *here* because
 * the bar now has a title to carry — two lines of prose plus two more of buttons would be
 * a paragraph sitting on a Qur'an page.
 *
 * "Today's portion" keeps its words. It is the one action that needs explaining, it only
 * appears when you have wandered off, and no glyph means "back to the bit you were
 * supposed to read".
 */
@Composable
private fun ChromeBar(
    surah: String,
    page: Int,
    juz: Int,
    progress: com.mosman.wird.domain.Progress?,
    offToday: Boolean,
    isWirdSession: Boolean = true,
    onBrowseSurahs: (() -> Unit)? = null,
    onSettings: () -> Unit,
    audio: AudioState,
    onListen: () -> Unit,
    reciter: String = "",
    onChangeReciter: () -> Unit = {},
    dark: Boolean,
    onNightMode: () -> Unit,
    onBack: () -> Unit,
    translation: Boolean,
    onToggleTranslation: () -> Unit,
    bookmarked: Boolean,
    onToggleBookmark: () -> Unit,
    selectedSources: List<com.mosman.wird.data.TranslationSource> = com.mosman.wird.data.TranslationSource.entries,
    onSelectSources: (List<com.mosman.wird.data.TranslationSource>) -> Unit = {},
    onOpenTranslationDialog: () -> Unit = {},
    onSearch: (() -> Unit)? = null,
) {
    val colors = LocalWirdColors.current
    var menuOpen by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surfaceRaised)
            .safeDrawingPadding()
            .padding(horizontal = Scale.space3, vertical = Scale.space2),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Back button to return to Sūrahs or previous screen
        IconButton(
            onClick = onBack,
            modifier = Modifier.size(40.dp),
        ) {
            Icon(
                imageVector = WirdIcons.Back,
                contentDescription = "Back",
                tint = colors.onSurfaceRaised,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.width(4.dp))

        // Center: Surah title, page & juz, progress streak
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (surah.isNotEmpty()) "Surah $surah" else "Surah",
                color = colors.onSurfaceRaised,
                style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold),
            )
            Text(
                text = if (isWirdSession) {
                    if (offToday) {
                        if (juz > 0) "Page $page, Juz' $juz" else "Page $page"
                    } else {
                        if (juz > 0) "Today's Wird · Page $page, Juz' $juz" else "Today's Wird · Page $page"
                    }
                } else {
                    if (juz > 0) "Page $page, Juz' $juz" else "Page $page"
                },
                color = colors.onSurfaceRaised.copy(alpha = 0.75f),
                style = TextStyle(fontSize = 12.sp),
            )
            progress?.takeIf { isWirdSession && it.totalDaysRead > 0 }?.let { p ->
                Text(
                    text = streakLine(p),
                    color = colors.onSurfaceRaised,
                    style = TextStyle(fontSize = Scale.caption),
                )
            }
            audioLine(audio)?.let {
                Text(
                    text = it,
                    color = colors.onSurfaceRaised,
                    style = TextStyle(fontSize = Scale.caption),
                )
            }
        }

        // Right side: 1) Search icon, 2) Bookmark glyph, 3) Translation globe, 4) 3-lines menu
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (onSearch != null) {
                IconButton(
                    onClick = onSearch,
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        imageVector = WirdIcons.Search,
                        contentDescription = "Search",
                        tint = colors.onSurfaceRaised,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // Bookmark Glyph (matches squircle vector style on home screen)
            IconButton(
                onClick = onToggleBookmark,
                modifier = Modifier.size(40.dp),
            ) {
                BookmarkGlyph(
                    filled = bookmarked,
                    tint = if (bookmarked) Color(0xFFC9A24B) else colors.onSurfaceRaised,
                    modifier = Modifier.size(20.dp),
                )
            }

            // Translation Globe Icon: 1-tap opens full translation picker dialog
            IconButton(
                onClick = onOpenTranslationDialog,
                modifier = Modifier.size(40.dp),
            ) {
                GlobeIcon(
                    tint = if (translation) Color(0xFFC9A24B) else colors.onSurfaceRaised,
                )
            }

            // 3-lines menu icon
            Box {
                IconButton(
                    onClick = { menuOpen = true },
                    modifier = Modifier.size(40.dp),
                ) {
                    HamburgerIcon(tint = colors.onSurfaceRaised)
                }

                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                    containerColor = colors.surfaceRaised,
                ) {
                    DropdownMenuItem(
                        text = { Text("Night mode", color = colors.onSurfaceRaised) },
                        trailingIcon = {
                            Checkbox(
                                checked = dark,
                                onCheckedChange = { menuOpen = false; onNightMode() },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = colors.accent,
                                    uncheckedColor = colors.textSecondary,
                                    checkmarkColor = colors.surface,
                                ),
                            )
                        },
                        onClick = { menuOpen = false; onNightMode() },
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                if (translation) "Mushaf" else "Translation",
                                color = colors.onSurfaceRaised,
                            )
                        },
                        onClick = { menuOpen = false; onToggleTranslation() },
                    )
                    if (onBrowseSurahs != null) {
                        DropdownMenuItem(
                            text = { Text("Browse Sūrahs & Juz'", color = colors.onSurfaceRaised) },
                            onClick = { menuOpen = false; onBrowseSurahs() },
                        )
                    }
                    if (reciter.isNotEmpty()) {
                        DropdownMenuItem(
                            text = { Text("Reciter: $reciter", color = colors.onSurfaceRaised) },
                            onClick = { menuOpen = false; onChangeReciter() },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Settings", color = colors.onSurfaceRaised) },
                        onClick = { menuOpen = false; onSettings() },
                    )
                }
            }
        }
    }
}

/**
 * Option B: Elevated Clay Badge Pill shown when the user has flipped away from today's assigned Wird.
 * Features a tactile floating capsule, directional arrow badge pointing towards today's wird,
 * and smooth return jump on tap.
 */
@Composable
private fun ReturnToWirdTopBanner(
    currentPage: Int,
    assignedPage: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalWirdColors.current
    val isBefore = currentPage < assignedPage

    Surface(
        modifier = modifier
            .wrapContentWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = colors.surfaceRaised,
        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.35f)),
        shadowElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isBefore) {
                // When swiped backward (to page before today's wird), in RTL Mushaf today's wird is to the left
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Return to Today's Wird",
                        tint = colors.accent,
                        modifier = Modifier.size(14.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
            }

            Text(
                text = "Return to Today's Wird",
                color = colors.onSurfaceRaised,
                style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "·",
                color = colors.onSurfaceRaised.copy(alpha = 0.45f),
                style = TextStyle(fontSize = 13.sp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Page $assignedPage",
                color = colors.accent,
                style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold),
            )

            if (!isBefore) {
                // When swiped forward (to page after today's wird), in RTL Mushaf today's wird is to the right
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Return to Today's Wird",
                        tint = colors.accent,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}

/**
 * Tactile Clay Confirmation Dialog for mobile data audio download prompt.
 */
@Composable
private fun ClayConfirmDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    confirmLabel: String = "Download with data",
    cancelLabel: String = "Wait for Wi-Fi",
) {
    val colors = LocalWirdColors.current
    val isDark = colors.isDark

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.5f))
                .clickable(onClick = onDismiss)
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clayCard(
                        shape = RoundedCornerShape(26.dp),
                        backgroundColor = if (isDark) Color(0xFF14221B) else Color.White,
                        highlightColor = Color.White.copy(alpha = if (isDark) 0.1f else 0.95f),
                        shadowColor = Color.Black.copy(alpha = 0.35f),
                        elevation = 16.dp,
                    )
                    .clickable(enabled = false) {}
                    .padding(22.dp),
            ) {
                Column {
                    Text(
                        text = title,
                        color = if (isDark) Color(0xFFF7F5ED) else Color(0xFF17382D),
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )

                    Text(
                        text = message,
                        color = if (isDark) Color(0xFF8FA597) else Color(0xFF556C60),
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                        modifier = Modifier.padding(bottom = 20.dp),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clayPill(
                                    shape = RoundedCornerShape(14.dp),
                                    backgroundColor = if (isDark) Color(0xFF1A2A20) else Color(0xFFEDE8DD),
                                    elevation = 2.dp,
                                )
                                .clickable(onClick = onDismiss)
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = cancelLabel,
                                color = colors.textSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }

                        Button(
                            onClick = onConfirm,
                            modifier = Modifier.weight(1.3f).defaultMinSize(minHeight = 44.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isDark) Color(0xFF245847) else Color(0xFF2D6B52),
                                contentColor = Color.White,
                            ),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Text(
                                text = confirmLabel,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecordingExitDialog(
    onKeepReciting: () -> Unit,
    onStopAndKeep: () -> Unit,
    onDiscard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalWirdColors.current
    val isDark = colors.isDark

    Dialog(
        onDismissRequest = onKeepReciting,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.5f))
                .clickable(onClick = onKeepReciting)
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clayCard(
                        shape = RoundedCornerShape(26.dp),
                        backgroundColor = if (isDark) Color(0xFF14221B) else Color.White,
                        highlightColor = Color.White.copy(alpha = if (isDark) 0.1f else 0.95f),
                        shadowColor = Color.Black.copy(alpha = 0.35f),
                        elevation = 16.dp,
                    )
                    .clickable(enabled = false) {}
                    .padding(22.dp),
            ) {
                Column {
                    Text(
                        text = "Recitation in progress",
                        color = if (isDark) Color(0xFFF7F5ED) else Color(0xFF17382D),
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )

                    Text(
                        text = "You are currently recording your recitation. What would you like to do before leaving?",
                        color = if (isDark) Color(0xFF8FA597) else Color(0xFF556C60),
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                        modifier = Modifier.padding(bottom = 20.dp),
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = onKeepReciting,
                            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 44.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isDark) Color(0xFF245847) else Color(0xFF2D6B52),
                                contentColor = Color.White,
                            ),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Text(
                                text = "Keep reciting",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clayPill(
                                    shape = RoundedCornerShape(14.dp),
                                    backgroundColor = if (isDark) Color(0xFF1A2A20) else Color(0xFFEDE8DD),
                                    elevation = 2.dp,
                                )
                                .clickable(onClick = onStopAndKeep)
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Stop and keep",
                                color = if (isDark) Color(0xFF8ED676) else Color(0xFF245847),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onDiscard)
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Discard",
                                color = if (isDark) Color(0xFFE57373) else Color(0xFFC62828),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookmarkRibbonIcon(
    filled: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    androidx.compose.foundation.Canvas(modifier = modifier.size(22.dp)) {
        val path = Path().apply {
            moveTo(size.width * 0.28f, size.height * 0.12f)
            lineTo(size.width * 0.72f, size.height * 0.12f)
            lineTo(size.width * 0.72f, size.height * 0.88f)
            lineTo(size.width * 0.50f, size.height * 0.68f)
            lineTo(size.width * 0.28f, size.height * 0.88f)
            close()
        }
        if (filled) {
            drawPath(path, color = tint, style = Fill)
        } else {
            drawPath(
                path,
                color = tint,
                style = Stroke(
                    width = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                )
            )
        }
    }
}

@Composable
private fun GlobeIcon(
    tint: Color,
    modifier: Modifier = Modifier,
) {
    androidx.compose.foundation.Canvas(modifier = modifier.size(22.dp)) {
        val stroke = 1.8.dp.toPx()
        val r = size.minDimension * 0.40f
        val center = center
        drawCircle(color = tint, radius = r, center = center, style = Stroke(stroke))
        drawLine(color = tint, start = Offset(center.x - r, center.y), end = Offset(center.x + r, center.y), strokeWidth = stroke)
        val oval = Path().apply {
            addOval(Rect(center.x - r * 0.50f, center.y - r, center.x + r * 0.50f, center.y + r))
        }
        drawPath(oval, color = tint, style = Stroke(stroke))
    }
}

@Composable
private fun HamburgerIcon(
    tint: Color,
    modifier: Modifier = Modifier,
) {
    androidx.compose.foundation.Canvas(modifier = modifier.size(22.dp)) {
        val stroke = 2.dp.toPx()
        val w = size.width
        val h = size.height
        val startX = w * 0.20f
        val endX = w * 0.80f
        drawLine(tint, Offset(startX, h * 0.28f), Offset(endX, h * 0.28f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(startX, h * 0.50f), Offset(endX, h * 0.50f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(startX, h * 0.72f), Offset(endX, h * 0.72f), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

/** Streak, total days, and aloud ratio synchronized with the home screen stats. */
private fun streakLine(p: com.mosman.wird.domain.Progress): String {
    val streak = if (p.currentStreak == 1) "1-day streak" else "${p.currentStreak} in a row"
    val total = if (p.totalDaysRead == 1) "1 day read" else "${p.totalDaysRead} days read"
    val aloudRatio = if (p.totalDaysRead > 0) (p.recitedDays * 100) / p.totalDaysRead else 0
    return "$streak · $total · $aloudRatio% recited aloud"
}

/**
 * What the recitation is doing, or null when it is doing nothing.
 *
 * The download says how far along it is because on Ghanaian mobile data a page of audio
 * is a couple of megabytes and a silent wait reads as a hang. Playback names the ayah,
 * which is the one thing that makes a list of MP3s feel like a recitation.
 */
private fun audioLine(audio: AudioState): String? = when (audio) {
    is AudioState.Idle -> null
    // The bar names the ayah and says which of how many, so a second line saying the same
    // thing under the page would be the same fact twice in two shapes.
    is AudioState.Paused -> null
    is AudioState.Fetching -> null
    is AudioState.Playing -> {
        // "Ya-Sin 28", not "36:28". The reader knows the surah by name — that is the
        // question setup asks them, and it is how the header names the portion.
        val surah = audio.verseKey.substringBefore(':').toIntOrNull()
            ?.let { com.mosman.wird.domain.SurahIndex.byNumber(it)?.name }
        val ayah = audio.verseKey.substringAfter(':')
        val where = if (surah != null) "$surah $ayah" else audio.verseKey
        "Playing $where · ${audio.index + 1} of ${audio.total}"
    }
    is AudioState.Failed -> audio.reason
}

@Composable
private fun BarIcon(icon: ImageVector, label: String, onClick: () -> Unit) {
    val colors = LocalWirdColors.current
    IconButton(
        onClick = onClick,
        modifier = Modifier.defaultMinSize(minWidth = Scale.minTarget, minHeight = Scale.minTarget),
    ) {
        // The label is the screen-reader name. An icon with no name is a button nobody
        // using TalkBack can identify.
        Icon(imageVector = icon, contentDescription = label, tint = colors.onSurfaceRaised)
    }
}

// No hand-written juz table lives here. The first draft of this file had one — thirty page
// numbers typed from memory — which is precisely the kind of Qur'anic metadata this
// project refuses to guess at. The API reports `juz_number` for every page and
// MushafPage already carries it, so the bar reads the page it is actually showing.

@Composable
private fun TranslationDialog(
    isTranslationActive: Boolean,
    selectedSources: List<com.mosman.wird.data.TranslationSource>,
    showAyahBeforeTranslation: Boolean,
    onToggleActive: (Boolean) -> Unit,
    onSelectSources: (List<com.mosman.wird.data.TranslationSource>) -> Unit,
    onToggleShowAyah: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalWirdColors.current
    val isDark = colors.isDark
    val cardBg = if (isDark) Color(0xFF16241E) else Color(0xFFF7F4EB)

    // Multi-select state: default to all 3 if empty, otherwise whatever is currently chosen
    var tempSelected by remember(selectedSources) {
        mutableStateOf(
            if (selectedSources.isEmpty()) {
                com.mosman.wird.data.TranslationSource.entries.toSet()
            } else {
                selectedSources.toSet()
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clayCard(
                    shape = RoundedCornerShape(24.dp),
                    backgroundColor = cardBg,
                    elevation = 8.dp,
                    strokeWidth = 1.dp,
                )
                .padding(20.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        GlobeIcon(
                            tint = colors.accent,
                            modifier = Modifier.size(24.dp),
                        )
                        Text(
                            text = "Translation View",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) Color(0xFFE4E9E5) else Color(0xFF17382D),
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = "SELECT TRANSLATIONS",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.accent,
                    letterSpacing = 1.sp,
                )
                Text(
                    text = "Choose one or more to view side-by-side:",
                    fontSize = 11.5.sp,
                    color = if (isDark) Color(0xFF8FA597) else Color(0xFF6A7C73),
                    modifier = Modifier.padding(top = 2.dp, bottom = 8.dp),
                )

                com.mosman.wird.data.TranslationSource.entries.forEach { source ->
                    val isChecked = tempSelected.contains(source)
                    val sub = when (source) {
                        com.mosman.wird.data.TranslationSource.SAHEEH -> "Saheeh International (English)"
                        com.mosman.wird.data.TranslationSource.HAUSA -> "Abubakar Mahmud Gumi (Hausa)"
                        com.mosman.wird.data.TranslationSource.TRANSLITERATION -> "Phonetic transliteration by Quran.com"
                    }
                    TranslationCheckboxRow(
                        title = source.label,
                        subtitle = sub,
                        checked = isChecked,
                        onToggle = {
                            tempSelected = if (isChecked) {
                                if (tempSelected.size > 1) tempSelected - source else tempSelected
                            } else {
                                tempSelected + source
                            }
                        },
                    )
                    Spacer(Modifier.height(6.dp))
                }

                Spacer(Modifier.height(8.dp))

                // Toggle: Show Arabic text before translation
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleShowAyah(!showAyahBeforeTranslation) }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Show Arabic Ayah with English",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (isDark) Color(0xFFC7D3CB) else Color(0xFF2C4339),
                    )
                    Checkbox(
                        checked = showAyahBeforeTranslation,
                        onCheckedChange = { onToggleShowAyah(it) },
                        colors = CheckboxDefaults.colors(
                            checkedColor = colors.accent,
                            uncheckedColor = colors.textSecondary,
                            checkmarkColor = colors.surface,
                        ),
                    )
                }

                Spacer(Modifier.height(14.dp))

                // OK / Save Button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clayCard(
                            shape = RoundedCornerShape(14.dp),
                            backgroundColor = colors.accent,
                            elevation = 3.dp,
                        )
                        .clickable {
                            val finalList = if (tempSelected.isEmpty()) {
                                com.mosman.wird.data.TranslationSource.entries.toList()
                            } else {
                                com.mosman.wird.data.TranslationSource.entries.filter { tempSelected.contains(it) }
                            }
                            onSelectSources(finalList)
                            onToggleActive(true)
                            onDismiss()
                        }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "OK / Save",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }

                if (isTranslationActive) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Switch back to Mushaf View",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textSecondary,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .clickable {
                                onToggleActive(false)
                                onDismiss()
                            }
                            .padding(vertical = 4.dp, horizontal = 10.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun TranslationCheckboxRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    val colors = LocalWirdColors.current
    val isDark = colors.isDark
    val bg = if (checked) {
        if (isDark) Color(0xFF1F382B) else Color(0xFFE5EFE7)
    } else {
        if (isDark) Color(0xFF111E18) else Color(0xFFEFECE2)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clayCard(
                shape = RoundedCornerShape(12.dp),
                backgroundColor = bg,
                elevation = if (checked) 2.dp else 1.dp,
                strokeWidth = 1.dp,
            )
            .clickable(onClick = onToggle)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 13.5.sp,
                fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium,
                color = if (checked) colors.accent else if (isDark) Color(0xFFE4E9E5) else Color(0xFF17382D),
            )
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = if (isDark) Color(0xFF8FA597) else Color(0xFF6A7C73),
            )
        }
        Checkbox(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(
                checkedColor = colors.accent,
                uncheckedColor = colors.textSecondary,
                checkmarkColor = colors.surface,
            ),
        )
    }
}
