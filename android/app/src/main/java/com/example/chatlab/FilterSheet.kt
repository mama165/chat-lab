package com.example.chatlab

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import com.example.chatlab.ui.SwitchRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chatlab.ui.Palette
import com.example.chatlab.ui.PrimaryButton
import androidx.compose.foundation.shape.CircleShape

/** A tap without the grey ripple of the system: the choice itself shows what was touched. */
@Composable
private fun Modifier.plainClickable(onClick: () -> Unit): Modifier =
    this.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)

/**
 * Moving from one category to the next by sliding a finger across the content of the sheet. A slide to the left goes to the
 * next category, a slide to the right to the previous one; at the first and the last there is nothing further, and a slide
 * that is too short does nothing (a tap that moved a little must not change the category).
 */
object SheetSwipe {
    /** The distance, in dp, from which a slide counts. */
    const val THRESHOLD_DP = 64f

    /** The category next to [current], [step] places away (1 = next, -1 = previous); null past the ends. */
    fun neighbour(current: SheetCategory, step: Int): SheetCategory? {
        val all = SheetCategory.entries
        return all.getOrNull(all.indexOf(current) + step)
    }

    /** The category a slide of [dragged] pixels leads to (negative = to the left), or null when it leads nowhere. */
    fun target(current: SheetCategory, dragged: Float, thresholdPx: Float): SheetCategory? = when {
        dragged <= -thresholdPx -> neighbour(current, 1)
        dragged >= thresholdPx -> neighbour(current, -1)
        else -> null
    }
}

/**
 * The short names of the choices that sit side by side in a segment: « Peu importe » and « Tous les types » do not fit in a
 * quarter or a third of the width, and were cut (« Peu »). The long names stay for the pills of the filters.
 */
object SegmentLabels {
    /** The widest a label of a segment may be, in characters: wider ones are cut with three dots. */
    const val MAX_CHARS = 10

    fun people(people: People): String = if (people == People.ANY) "Toutes" else people.label

    fun kind(kind: FileKind): String = if (kind == FileKind.ANY) "Tous" else kind.label
}

/** The categories of the filter sheet, in the order of the chips. */
enum class SheetCategory(val label: String) {
    FOLDER("Dossier"),
    DATE("Date"),
    PLACE("Lieu"),
    PEOPLE("Personnes"),
    TYPE("Type"),
}

/** Date presets offered in the sheet; the hour and the 24 hours are kept in the model only. */
val SheetDatePresets = listOf(
    DatePreset.ALL,
    DatePreset.TODAY,
    DatePreset.LAST_7D,
    DatePreset.LAST_30D,
    DatePreset.LAST_12M,
)

/** The value shown after a category's name once it is set, "" if it is not: "Intérieur", "2 et plus". */
fun sheetValue(category: SheetCategory, filters: Filters): String = when (category) {
    SheetCategory.DATE -> filters.chips().firstOrNull { it.category == SheetCategory.DATE }?.label?.removePrefix(DATE_PREFIX) ?: ""
    SheetCategory.PLACE -> if (filters.place == Place.ALL) "" else Filters.placeLabel(filters.place)
    SheetCategory.PEOPLE -> if (filters.people == People.ANY) "" else filters.people.label
    SheetCategory.TYPE -> if (filters.kind == FileKind.ANY) "" else filters.kind.label
    SheetCategory.FOLDER -> folderValue(filters)
}

/** What the folder category says once set: « Caméra », « Captures d'écran », or the folders chosen, separated by commas. */
fun folderValue(filters: Filters): String = (
    listOfNotNull(
        when (filters.origin) {
            Origin.CAMERA -> "Caméra"
            Origin.SCREENSHOTS -> "Captures d'écran"
            Origin.WHATSAPP -> "WhatsApp"
            Origin.ANY -> null
        },
    ) + filters.folders.sorted()
    ).joinToString(", ")

/** The icon of a category in the sheet, once it is set: the calendar, the place, the people, the type. */
fun categoryIcon(category: SheetCategory, filters: Filters): String = when (category) {
    SheetCategory.DATE -> "📅"
    SheetCategory.PLACE -> placeIcon(filters.place)
    SheetCategory.PEOPLE -> PEOPLE_ICON
    SheetCategory.TYPE -> TYPE_ICON
    SheetCategory.FOLDER -> when (filters.origin) {
        Origin.CAMERA -> FolderNames.CAMERA_ICON
        Origin.SCREENSHOTS -> FolderNames.SCREENSHOT_ICON
        Origin.WHATSAPP -> FolderNames.WHATSAPP_ICON
        Origin.ANY -> FOLDER_ICON
    }
}

/**
 * The filter sheet: it rises from the bottom edge, over the search, the analysis and the tabs.
 * Its tabs choose the category shown below; each choice applies at once, the button « Voir N résultats » closes it.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BoxScope.FilterSheet(
    state: SearchUiState,
    entries: List<LibraryEntry>,
    visible: Boolean,
    onClose: () -> Unit,
) {
    // Each opening starts on its own category (and calendar, for a date range tapped in a pill).
    var category by remember(state.sheetRequest) { mutableStateOf(state.sheetStart) }
    var calendarOpen by remember(state.sheetRequest) { mutableStateOf(state.sheetCalendar) }
    val filters = state.filters

    AnimatedVisibility(
        visible = visible,
        modifier = Modifier.fillMaxSize(),
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x24141821))
                .clickable(onClick = onClose),
        )
    }

    AnimatedVisibility(
        visible = visible,
        modifier = Modifier.align(Alignment.BottomCenter),
        enter = slideInVertically(initialOffsetY = { it }),
        exit = slideOutVertically(targetOffsetY = { it }),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Palette.Page)
                // The sheet takes the touches that fall on it, on the empty places too: they used to go through to the grey
                // layer behind, which closes the sheet, so that a tap on the title « Filtres » closed everything.
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
                .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // The title, « Réinitialiser » (all the filters off) and the cross.
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Filtres", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Palette.Ink, modifier = Modifier.weight(1f))
                if (!filters.isDefault) {
                    Text(
                        "Réinitialiser",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Palette.Accent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .plainClickable { state.filters = Filters() }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .plainClickable(onClose)
                        .semantics { contentDescription = "Fermer les filtres" },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("✕", fontSize = 16.sp, color = Palette.Ink)
                }
            }
            // Underlined tabs, a dot after the ones that have a value.
            Row(modifier = Modifier.fillMaxWidth().drawBehind {
                drawLine(Palette.Line, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 1.dp.toPx())
            }, horizontalArrangement = Arrangement.SpaceBetween) {
                SheetCategory.entries.forEach { item ->
                    SheetTab(item.label, selected = item == category, hasValue = sheetValue(item, filters).isNotEmpty()) { category = item }
                }
            }

            val thresholdPx = with(androidx.compose.ui.platform.LocalDensity.current) { SheetSwipe.THRESHOLD_DP.dp.toPx() }
            AnimatedContent(
                targetState = category,
                label = "filtre",
                // The new category comes from the side the finger moves towards, as the tabs are ordered.
                transitionSpec = {
                    val forward = targetState.ordinal > initialState.ordinal
                    (slideInHorizontally(tween(220)) { if (forward) it / 3 else -it / 3 } + fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(tween(220)) { if (forward) -it / 3 else it / 3 } + fadeOut(tween(160)))
                },
                modifier = Modifier.pointerInput(category, calendarOpen) {
                    // Not while the calendar is open: its own gestures come first.
                    if (calendarOpen) return@pointerInput
                    var dragged = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { dragged = 0f },
                        onDragCancel = { dragged = 0f },
                        onDragEnd = { SheetSwipe.target(category, dragged, thresholdPx)?.let { category = it } },
                        onHorizontalDrag = { _, amount -> dragged += amount },
                    )
                },
            ) { shown ->
                Column(modifier = Modifier.fillMaxWidth().heightIn(min = 250.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    when (shown) {
                        SheetCategory.FOLDER -> FolderChoices(state, entries)
                        SheetCategory.DATE -> if (calendarOpen) {
                            SheetCalendar(state, entries, onBack = { calendarOpen = false })
                        } else {
                            DateChoices(state, onCalendar = { calendarOpen = true })
                        }
                        SheetCategory.PLACE -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            ChoiceTile(
                                icon = { Text("🏠", fontSize = 22.sp) },
                                label = "Intérieur",
                                sub = "${entries.count { it.indoor == true }} photos",
                                selected = filters.place == Place.INDOOR,
                                modifier = Modifier.weight(1f),
                            ) { state.filters = filters.copy(place = toggledPlace(filters.place, Place.INDOOR)) }
                            ChoiceTile(
                                icon = { Text("🌳", fontSize = 22.sp) },
                                label = "Extérieur",
                                sub = "${entries.count { it.indoor == false }} photos",
                                selected = filters.place == Place.OUTDOOR,
                                modifier = Modifier.weight(1f),
                            ) { state.filters = filters.copy(place = toggledPlace(filters.place, Place.OUTDOOR)) }
                        }
                        SheetCategory.PEOPLE -> {
                            SheetSegments(People.entries, filters.people, { SegmentLabels.people(it) }) { state.filters = filters.copy(people = it) }
                            SwitchRow(
                                "Visage en gros plan",
                                "Portraits : un visage occupe une bonne part de la photo",
                                filters.closeUp,
                            ) { state.filters = filters.copy(closeUp = it) }
                        }
                        SheetCategory.TYPE -> {
                            SheetSegments(FileKind.entries, filters.kind, { SegmentLabels.kind(it) }) { state.filters = filters.copy(kind = it) }
                            Text(
                                "Seuls les types trouvés dans tes photos et que l'application sait lire.",
                                fontSize = 12.sp,
                                color = Palette.Muted,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            // One button, with the number of photos the filters give: it closes the sheet.
            val found = state.lastOutcome.close.size
            PrimaryButton(
                when (found) {
                    0 -> "Aucun résultat"
                    1 -> "Voir 1 résultat"
                    else -> "Voir $found résultats"
                },
                onClick = onClose,
            )
        }
    }
}

/**
 * Choosing dates by hand: the first day, then the last one. The range applies as soon as it has
 * a first day; a second tap on the same day keeps one day. "Raccourcis" goes back to the presets.
 */
@Composable
private fun SheetCalendar(state: SearchUiState, entries: List<LibraryEntry>, onBack: () -> Unit) {
    val time = remember { When(System.currentTimeMillis()) }
    val initial = state.sheetRange ?: state.filters.date.range
    var selection by remember { mutableStateOf(DateSelection.of(initial)) }
    var month by remember { mutableStateOf((initial?.from ?: time.today).let { it.year to it.month }) }
    val photoDays = remember(entries) { FilterOptions.photoDays(entries, time.zone) }
    val weeks = remember(month, photoDays) { CalendarGrid.month(month.first, month.second, photoDays, time.zone) }
    val range = selection.toRange(DayPart.ALL)

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "‹",
                fontSize = 22.sp,
                color = Palette.Muted,
                modifier = Modifier
                    .plainClickable { month = CalendarGrid.previous(month.first, month.second) }
                    .padding(horizontal = 10.dp)
                    .semantics { contentDescription = "Mois précédent" },
            )
            Text(
                CalendarGrid.title(month.first, month.second),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = Palette.Ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            Text(
                "›",
                fontSize = 22.sp,
                color = Palette.Muted,
                modifier = Modifier
                    .plainClickable { month = CalendarGrid.next(month.first, month.second) }
                    .padding(horizontal = 10.dp)
                    .semantics { contentDescription = "Mois suivant" },
            )
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            CalendarGrid.WEEKDAYS.forEach {
                Text(it, fontSize = 11.sp, color = Palette.Muted, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            }
        }
        weeks.forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { cell ->
                    SheetDay(cell, selection, modifier = Modifier.weight(1f)) { day ->
                        selection = selection.tap(day)
                        state.filters = state.filters.copy(date = selection.toFilter())
                    }
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                if (range == null) "Touche un premier jour" else Dates.rangeLabel(range.from, range.to, time.today),
                fontSize = 13.sp,
                color = Palette.Muted,
            )
            Text(
                "Raccourcis",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = Palette.Accent,
                modifier = Modifier.plainClickable(onBack).padding(4.dp),
            )
        }
    }
}

@Composable
private fun SheetDay(cell: CalendarCell, selection: DateSelection, modifier: Modifier, onTap: (SimpleDate) -> Unit) {
    val day = cell.day
    if (day == null) {
        Box(modifier.aspectRatio(1f))
        return
    }
    val inside = selection.contains(day)
    val edge = day == selection.from || day == (selection.to ?: selection.from)
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .padding(vertical = 1.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                when {
                    edge -> Palette.Accent
                    inside -> Palette.Soft
                    else -> Color.Transparent
                },
            )
            .plainClickable { onTap(day) }
            .semantics { contentDescription = "jour ${day.day}" },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "${day.day}",
                fontSize = 14.sp,
                color = if (edge) Color.White else if (inside) Palette.Accent else Palette.Ink,
                fontWeight = if (edge) FontWeight.SemiBold else FontWeight.Normal,
            )
            Box(
                Modifier
                    .padding(top = 1.dp)
                    .height(4.dp)
                    .aspectRatio(1f)
                    .clip(CircleShape)
                    .background(if (cell.hasPhotos) (if (edge) Color.White else Palette.Accent) else Color.Transparent),
            )
        }
    }
}

/** Tapping the place chosen again removes it. */
fun toggledPlace(current: Place, tapped: Place): Place = if (current == tapped) Place.ALL else tapped

/** A tab of the sheet: its name, a navy line under it when it is the one shown, a dot when it has a value. */
@Composable
private fun SheetTab(label: String, selected: Boolean, hasValue: Boolean, onClick: () -> Unit) {
    // The line is drawn under the tab, not made of an element that fills the width: that one took all the room of the row
    // and pushed the other tabs off the screen.
    Row(
        modifier = Modifier
            .plainClickable(onClick)
            .drawBehind {
                if (selected) {
                    val height = 3.dp.toPx()
                    drawRoundRect(
                        Palette.Accent,
                        topLeft = Offset(0f, size.height - height),
                        size = Size(size.width, height),
                        cornerRadius = CornerRadius(height / 2f),
                    )
                }
            }
            .padding(top = 10.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) Palette.Ink else Palette.Muted,
            maxLines = 1,
            softWrap = false,
        )
        if (hasValue) {
            Box(modifier = Modifier.padding(start = 6.dp).size(6.dp).clip(CircleShape).background(Palette.Accent))
        }
    }
}

/** A large choice: an icon, a name, a number of photos; light blue with a navy outline and a tick once chosen. */
@Composable
private fun ChoiceTile(
    icon: @Composable () -> Unit,
    label: String,
    sub: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .height(104.dp)
            .clip(shape)
            .background(if (selected) Palette.Soft else Color.White)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) Palette.Accent else Palette.Line, shape)
            .plainClickable(onClick),
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.SpaceBetween) {
            icon()
            Column {
                Text(label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Palette.Ink, maxLines = 1)
                Text(sub, fontSize = 12.sp, color = Palette.Muted, maxLines = 1)
            }
        }
        if (selected) Tick(Modifier.align(Alignment.TopEnd).padding(10.dp))
    }
}

/** The small navy disc with a tick of a choice made. */
@Composable
private fun Tick(modifier: Modifier = Modifier) {
    Box(modifier = modifier.size(20.dp).clip(CircleShape).background(Palette.Accent), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(10.dp)) {
            val line = 1.8.dp.toPx()
            drawLine(Color.White, Offset(size.width * 0.1f, size.height * 0.55f), Offset(size.width * 0.4f, size.height * 0.85f), strokeWidth = line, cap = StrokeCap.Round)
            drawLine(Color.White, Offset(size.width * 0.4f, size.height * 0.85f), Offset(size.width * 0.95f, size.height * 0.15f), strokeWidth = line, cap = StrokeCap.Round)
        }
    }
}

/** A short choice on one line: a rounded track, and a white thumb with a navy outline on the one chosen. */
@Composable
private fun <T> SheetSegments(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(26.dp)).background(Palette.Field).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        options.forEach { option ->
            val on = option == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .clip(RoundedCornerShape(22.dp))
                    .background(if (on) Color.White else Color.Transparent)
                    .then(if (on) Modifier.border(1.5.dp, Palette.Accent, RoundedCornerShape(22.dp)) else Modifier)
                    .plainClickable { onSelect(option) },
                contentAlignment = Alignment.Center,
            ) {
                // One line, with three dots if it is ever too long: never a label cut in the middle of a letter.
                Text(
                    label(option),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Palette.Ink,
                    maxLines = 1,
                    softWrap = false,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 6.dp),
                )
            }
        }
    }
}

/** A choice of the grid: a rounded box, light blue with a tick once chosen. */
@Composable
private fun ChoiceBox(label: String, selected: Boolean, modifier: Modifier = Modifier, accent: Boolean = false, chevron: Boolean = false, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(shape)
            .background(if (selected) Palette.Soft else Color.White)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) Palette.Accent else Palette.Line, shape)
            .plainClickable(onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            fontSize = 15.sp,
            fontWeight = if (accent || selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (accent) Palette.Accent else Palette.Ink,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
        if (chevron) Text("›", fontSize = 18.sp, color = Palette.Accent)
        if (selected && !chevron) Tick()
    }
}

/** The dates: the shortcuts in a grid, and « Choisir des dates » on a row of its own. */
@Composable
private fun DateChoices(state: SearchUiState, onCalendar: () -> Unit) {
    val filters = state.filters
    SheetDatePresets.chunked(2).forEach { pair ->
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            pair.forEach { preset ->
                ChoiceBox(
                    label = preset.label,
                    selected = filters.date.range == null && filters.date.preset == preset,
                    modifier = Modifier.weight(1f),
                ) { state.filters = filters.copy(date = DateFilter(preset)) }
            }
            if (pair.size == 1) Spacer(Modifier.weight(1f))
        }
    }
    val range = filters.date.range
    val today = remember { When(System.currentTimeMillis()).today }
    ChoiceBox(
        label = "📅  " + (range?.let { Dates.filterRangeLabel(it.from, it.to, today) } ?: "Choisir des dates"),
        selected = range != null,
        accent = range == null,
        chevron = range == null,
        modifier = Modifier.fillMaxWidth(),
        onClick = onCalendar,
    )
}

/** The folders: where the photos were taken in two tiles, then the folders of the library as chips. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FolderChoices(state: SearchUiState, entries: List<LibraryEntry>) {
    val filters = state.filters
    val origins = remember(entries) { entries.map { Origin.of(it) }.groupingBy { it }.eachCount() }
    val folders = remember(entries) { FilterOptions.folders(entries) }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ChoiceTile(
            icon = { Canvas(modifier = Modifier.size(26.dp)) { drawCamera(Palette.Accent) } },
            label = "Caméra",
            sub = "${origins[Origin.CAMERA] ?: 0} photos",
            selected = filters.origin == Origin.CAMERA,
            modifier = Modifier.weight(1f),
        ) { state.filters = filters.copy(origin = if (filters.origin == Origin.CAMERA) Origin.ANY else Origin.CAMERA) }
        ChoiceTile(
            icon = { Canvas(modifier = Modifier.size(26.dp)) { drawScreen(Palette.Accent) } },
            label = "Captures d'écran",
            sub = "${origins[Origin.SCREENSHOTS] ?: 0} photos",
            selected = filters.origin == Origin.SCREENSHOTS,
            modifier = Modifier.weight(1f),
        ) { state.filters = filters.copy(origin = if (filters.origin == Origin.SCREENSHOTS) Origin.ANY else Origin.SCREENSHOTS) }
    }
    // WhatsApp has its own tile, only when the library holds photos received there.
    if ((origins[Origin.WHATSAPP] ?: 0) > 0 || filters.origin == Origin.WHATSAPP) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ChoiceTile(
                icon = { Canvas(modifier = Modifier.size(26.dp)) { drawWhatsApp(WHATSAPP_GREEN) } },
                label = "WhatsApp",
                sub = "${origins[Origin.WHATSAPP] ?: 0} photos",
                selected = filters.origin == Origin.WHATSAPP,
                modifier = Modifier.weight(1f),
            ) { state.filters = filters.copy(origin = if (filters.origin == Origin.WHATSAPP) Origin.ANY else Origin.WHATSAPP) }
            Spacer(Modifier.weight(1f))
        }
    }
    if (folders.isNotEmpty()) {
        Text("Dossiers de ta bibliothèque", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Palette.Muted)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            folders.forEach { option ->
                val on = option.name in filters.folders
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (on) Palette.Soft else Color.White)
                        .border(if (on) 1.5.dp else 1.dp, if (on) Palette.Accent else Palette.Line, RoundedCornerShape(18.dp))
                        .plainClickable { state.filters = filters.copy(folders = filters.folders.toggled(option.name)) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(option.name, fontSize = 14.sp, color = Palette.Ink)
                    Text("${option.count}", fontSize = 12.sp, color = Palette.Muted)
                }
            }
        }
    }
}

/** The filters applied, under the recent searches: same size as the recent searches, blue, with a cross to remove each. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActiveFilterPills(chips: List<FilterChip>, onRemove: (FilterChip) -> Unit, onOpen: (FilterChip) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        chips.forEach { chip ->
            Row(
                modifier = Modifier
                    .shadow(2.dp, RoundedCornerShape(20.dp), ambientColor = Palette.Accent, spotColor = Palette.Accent)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Palette.Soft)
                    .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // A tap on the label opens its category in the sheet; only the cross removes the filter.
                Text(
                    chip.label,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Palette.Accent,
                    maxLines = 1,
                    modifier = Modifier.clickable { onOpen(chip) },
                )
                Text(
                    "✕",
                    fontSize = 13.sp,
                    color = Palette.Muted,
                    modifier = Modifier
                        .clip(RoundedCornerShape(11.dp))
                        .clickable { onRemove(chip) }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                )
            }
        }
    }
}
