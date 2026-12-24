package com.mosman.wird.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mosman.wird.audio.AudioQuality
import com.mosman.wird.audio.RecitationDownloadService
import com.mosman.wird.audio.RecitationDownloads
import com.mosman.wird.audio.RecitationSizes
import com.mosman.wird.audio.SavedRecitations
import com.mosman.wird.audio.SavedSurah
import com.mosman.wird.audio.SurahDownload
import com.mosman.wird.audio.SurahJob
import com.mosman.wird.audio.costsData
import com.mosman.wird.audio.freeBytes
import com.mosman.wird.audio.voiceFolder
import com.mosman.wird.domain.Mushaf
import com.mosman.wird.domain.Surah
import com.mosman.wird.domain.SurahIndex
import com.mosman.wird.domain.VerseIndex
import com.mosman.wird.mushaf.MushafRepository
import com.mosman.wird.ui.theme.LocalWirdColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/*
 * Settings > Audio > Audio Manager: the sūrahs kept on the phone for listening without internet.
 */

/** A question the reader has to answer before something big happens. */
private class OfflineQuestion(val title: String, val message: String, val yes: String, val no: String, val go: () -> Unit)

/** What's saved in one voice, and what each button does. */
@Stable
internal class OfflineRecitations(
    private val context: Context,
    val reciter: String,
    private val quality: AudioQuality,
    private val scope: CoroutineScope,
) {
    private val saved = SavedRecitations.on(context)
    private val mushaf = MushafRepository(context)

    var onPhone by mutableStateOf<Map<Int, SavedSurah>>(emptyMap())
        private set
    var bytesInOtherVoices by mutableLongStateOf(0L)
        private set
    private var pagesHere by mutableStateOf<Set<Int>>(emptySet())
    var freeBytes by mutableLongStateOf(0L)
        private set
    private var question by mutableStateOf<OfflineQuestion?>(null)
    private var deletions by mutableIntStateOf(0)

    fun isWhole(surah: Surah) = onPhone[surah.number]?.verses == surah.verses

    /** What saving these would still download: the voice, and the pages that aren't on the phone yet. */
    fun bytesLeft(surahs: List<Surah>): Long {
        val voice = surahs.sumOf { surah ->
            val missing = surah.verses - (onPhone[surah.number]?.verses ?: 0)
            RecitationSizes.surah(reciter, qualityFor(surah), surah.number) * missing / surah.verses
        }
        val pages = surahs.flatMapTo(mutableSetOf()) { VerseIndex.pagesOf(it) } - pagesHere
        return voice + pages.size * MushafRepository.PAGE_BYTES
    }

    private fun qualityFor(surah: Surah) = onPhone[surah.number]?.quality ?: quality
    private fun jobFor(surah: Surah) = SurahJob(reciter, surah.number, qualityFor(surah))

    fun save(surahs: List<Surah>) {
        val wanted = surahs.filterNot(::isWhole)
        val bytes = bytesLeft(wanted)
        val what = wanted.singleOrNull()?.name ?: "${wanted.size} sūrahs"
        val paid = costsData(context)
        val start = { RecitationDownloads.add(context, wanted.map(::jobFor), useData = paid) }
        question = when {
            wanted.isEmpty() -> null
            bytes > freeBytes - SurahDownload.KEEP_FREE_BYTES -> OfflineQuestion(
                title = "Not enough space",
                message = "$what needs about ${megabytes(bytes)}, and this phone has ${megabytes(freeBytes)} free. " +
                    "Wird leaves ${megabytes(SurahDownload.KEEP_FREE_BYTES)} empty so the phone keeps working.",
                yes = "OK", no = "Close", go = {},
            )
            paid -> OfflineQuestion(
                title = "Use mobile data?",
                message = "$what is about ${megabytes(bytes)}. This connection may use mobile data.",
                yes = "Use data", no = "Wait for Wi-Fi", go = start,
            )
            wanted.size > 1 -> OfflineQuestion(
                title = "Save $what?",
                message = "About ${megabytes(bytes)} in $reciter's voice. This phone has ${megabytes(freeBytes)} free. " +
                    "It pauses by itself if you leave Wi-Fi.",
                yes = "Save", no = "Not now", go = start,
            )
            else -> { start(); null }
        }
    }

    fun stop(surah: Surah) = RecitationDownloads.waiting.value
        .filter { it.reciter == reciter && it.surah == surah.number }
        .forEach(RecitationDownloads::remove)

    /** Null removes every sūrah in this voice. */
    fun askToRemove(surah: Surah?) {
        val bytes = if (surah != null) onPhone[surah.number]?.bytes ?: 0 else onPhone.values.sumOf { it.bytes }
        question = OfflineQuestion(
            title = if (surah != null) "Remove ${surah.name}?" else "Remove all in this voice?",
            message = "Frees ${megabytes(bytes)}. You can save it again, which uses data again.",
            yes = "Remove", no = "Keep",
            go = {
                scope.launch {
                    withContext(Dispatchers.IO) {
                        if (surah != null) saved.delete(reciter, surah.number) else saved.deleteAll(reciter)
                    }
                    deletions++
                }
            },
        )
    }

    @Composable
    fun Questions() {
        val asked = question ?: return
        ClayConfirmDialog(
            title = asked.title,
            message = asked.message,
            confirmLabel = asked.yes,
            cancelLabel = asked.no,
            onConfirm = { question = null; asked.go() },
            onDismiss = { question = null },
        )
    }

    /** Reads the disk again whenever a sūrah finishes, is taken off the list, or is removed. */
    @Composable
    fun KeepUpToDate() {
        val waiting by RecitationDownloads.waiting.collectAsState()
        LaunchedEffect(waiting, deletions) {
            onPhone = withContext(Dispatchers.IO) { saved.overview(reciter) }
            bytesInOtherVoices = withContext(Dispatchers.IO) { (saved.bytesByVoice() - voiceFolder(reciter)).values.sum() }
            pagesHere = withContext(Dispatchers.IO) { (1..Mushaf.PAGES).filterTo(mutableSetOf(), mushaf::isCached) }
            freeBytes = withContext(Dispatchers.IO) { freeBytes(context) }
        }
    }
}

@Composable
internal fun rememberOfflineRecitations(reciter: String, quality: AudioQuality): OfflineRecitations {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val offline = remember(reciter, quality) { OfflineRecitations(context, reciter, quality, scope) }
    offline.KeepUpToDate()
    offline.Questions()
    return offline
}

/** The summary card, then a row for each sūrah. */
internal fun LazyListScope.offlineRecitations(offline: OfflineRecitations) {
    item { OfflineSummary(offline) }
    itemsIndexed(SurahIndex.all, key = { _, surah -> surah.number }) { i, surah ->
        val shape = RoundedCornerShape(
            topStart = if (i == 0) 18.dp else 0.dp,
            topEnd = if (i == 0) 18.dp else 0.dp,
            bottomStart = if (i == SurahIndex.all.lastIndex) 18.dp else 0.dp,
            bottomEnd = if (i == SurahIndex.all.lastIndex) 18.dp else 0.dp,
        )
        SurahRow(surah, offline, Modifier.clip(shape))
    }
}

@Composable
private fun OfflineSummary(offline: OfflineRecitations) {
    val colors = LocalWirdColors.current
    val problem by RecitationDownloads.problem.collectAsState()
    val waiting by RecitationDownloads.waiting.collectAsState()
    val context = LocalContext.current
    val whole = SurahIndex.all.count(offline::isWhole)
    val bytes = offline.onPhone.values.sumOf { it.bytes }

    ClaySection(title = "Listen without internet", modifier = Modifier.padding(bottom = 14.dp)) {
        Column(Modifier.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = when (whole) {
                    0 -> "No sūrahs saved in this voice"
                    114 -> "All 114 sūrahs saved · ${megabytes(bytes)}"
                    else -> "$whole of 114 sūrahs saved · ${megabytes(bytes)}"
                },
                color = colors.ink,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = buildString {
                    append("${megabytes(offline.freeBytes)} free on this phone.")
                    if (offline.bytesInOtherVoices > 0) append(" Other voices use ${megabytes(offline.bytesInOtherVoices)}.")
                    append(" A saved sūrah stays until you remove it.")
                },
                color = colors.ink2,
                fontSize = 13.sp,
                lineHeight = 18.sp,
            )
            problem?.let { Text(it, color = colors.goldText, fontSize = 13.sp, lineHeight = 18.sp) }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (waiting.isNotEmpty()) {
                    SummaryButton("Stop saving") { RecitationDownloadService.stop(context) }
                } else if (whole < 114) {
                    SummaryButton(if (whole == 0) "Save all 114" else "Save the rest") { offline.save(SurahIndex.all) }
                }
                if (bytes > 0 && waiting.isEmpty()) SummaryButton("Remove all") { offline.askToRemove(null) }
            }
        }
    }
}

@Composable
private fun SummaryButton(label: String, onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Text(label, color = LocalWirdColors.current.ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SurahRow(surah: Surah, offline: OfflineRecitations, modifier: Modifier) {
    val colors = LocalWirdColors.current
    val waiting by RecitationDownloads.waiting.collectAsState()
    val progress by RecitationDownloads.progress.collectAsState()
    val here = offline.onPhone[surah.number]
    val queued = waiting.any { it.reciter == offline.reciter && it.surah == surah.number }
    val live = progress?.takeIf { it.job.reciter == offline.reciter && it.job.surah == surah.number }

    Column(modifier.fillMaxWidth().background(colors.card)) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("${surah.number}", color = colors.ink2, fontSize = 13.sp, modifier = Modifier.width(34.dp))
            Column(Modifier.weight(1f)) {
                Text(surah.name, color = colors.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    text = when {
                        live != null -> "Saving ${live.done} of ${live.total} verses"
                        queued -> "Waiting its turn"
                        offline.isWhole(surah) -> "Saved · ${megabytes(here?.bytes ?: 0)}"
                        here != null -> "${here.verses} of ${surah.verses} verses saved · about ${megabytes(offline.bytesLeft(listOf(surah)))} to go"
                        else -> "${surah.verses} verses · about ${megabytes(offline.bytesLeft(listOf(surah)))}"
                    },
                    color = colors.ink2,
                    fontSize = 12.sp,
                )
                if (live != null) {
                    LinearProgressIndicator(
                        progress = { live.done.toFloat() / live.total },
                        color = colors.icon,
                        trackColor = colors.chip,
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    )
                }
            }
            // Stopped halfway: the part already here can go too.
            val stopped = here != null && !queued && live == null && !offline.isWhole(surah)
            if (stopped) RowButton(WirdIcons.Trash, "Remove ${surah.name}") { offline.askToRemove(surah) }
            when {
                queued || live != null -> RowButton(WirdIcons.Close, "Stop saving ${surah.name}") { offline.stop(surah) }
                offline.isWhole(surah) -> RowButton(WirdIcons.Trash, "Remove ${surah.name}") { offline.askToRemove(surah) }
                else -> RowButton(WirdIcons.Download, "Save ${surah.name}") { offline.save(listOf(surah)) }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.rule))
    }
}

@Composable
private fun RowButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(icon, contentDescription = label, tint = LocalWirdColors.current.icon, modifier = Modifier.size(20.dp))
    }
}
