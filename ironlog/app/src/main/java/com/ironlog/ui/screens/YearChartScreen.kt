package com.ironlog.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ironlog.domain.formatNumber
import com.ironlog.domain.formatSet
import com.ironlog.domain.exercise
import com.ironlog.domain.formatVolume
import com.ironlog.domain.trainedYears
import com.ironlog.domain.yearSummary
import com.ironlog.ui.AppState
import com.ironlog.ui.components.CircleIconButton
import com.ironlog.ui.components.GlassCard
import com.ironlog.ui.components.IronIcons
import com.ironlog.ui.components.Page
import com.ironlog.ui.components.TopBar
import com.ironlog.ui.components.VSpace
import com.ironlog.ui.components.YearGrid
import com.ironlog.ui.components.gridGreen
import com.ironlog.ui.components.gridRed
import com.ironlog.ui.theme.LocalPalette
import com.ironlog.ui.theme.Type
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private val DAYS = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN")
private const val CELL = 19

/** The year chart with room to breathe: big squares, the days down the side, swipe across. */
@Composable
fun YearChartScreen(app: AppState, startYear: Int) {
    val data by app.data.collectAsState()
    val p = LocalPalette.current
    val today = app.today()
    val years = remember(data, today) { data.trainedYears(today) }
    var picked by rememberSaveable { mutableIntStateOf(startYear) }
    val year = if (picked in years) picked else years.first()
    val y = remember(data, year, today) { data.yearSummary(year, today) }
    val i = years.indexOf(year)
    val scroll = rememberScrollState()
    // Open on the part of the year you've been training in, not on January.
    LaunchedEffect(year, scroll.maxValue) { if (year == today.year) scroll.scrollTo(scroll.maxValue) }

    Page {
        item {
            TopBar("$year", { app.pop() }, subtitle = "${y.sessions} workouts · ${y.daysTrained} days") {
                if (i < years.lastIndex) {
                    CircleIconButton(IronIcons.Back, { picked = years[i + 1] }, size = 40.dp, contentDescription = "Earlier year")
                    Spacer(Modifier.width(8.dp))
                }
                if (i > 0) CircleIconButton(IronIcons.ChevronRight, { picked = years[i - 1] }, size = 40.dp, contentDescription = "Later year")
            }
            VSpace(4.dp)
            GlassCard(Modifier.fillMaxWidth(), padding = PaddingValues(top = 16.dp, bottom = 16.dp, start = 12.dp, end = 12.dp)) {
                Row {
                    // The day names stay put while the year scrolls past them.
                    Column(Modifier.padding(top = 14.dp)) {
                        DAYS.forEach { d ->
                            Box(Modifier.height(CELL.dp).width(42.dp).padding(end = 8.dp), contentAlignment = Alignment.CenterStart) {
                                Text(d, style = Type.label, color = p.textFaint, maxLines = 1)
                            }
                        }
                    }
                    Box(Modifier.horizontalScroll(scroll)) {
                        YearGrid(
                            year, y.byDay, y.missed, today,
                            Modifier.width((53 * CELL).dp).height((CELL * 7 + 14).dp),
                            cell = CELL.dp,
                            dayLabels = false,
                        ) { day, _ -> openGridDay(app, day, day in y.missed) }
                    }
                }
                VSpace(12.dp)
                Text("SWIPE ACROSS THE YEAR →", style = Type.label, color = p.textFaint)
            }
            VSpace(12.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Tally(gridGreen(p.isDark), "${y.daysTrained}", "Trained", Modifier.weight(1f))
                Tally(gridRed(p.isDark), "${y.missed.size}", "Missed", Modifier.weight(1f))
            }
            VSpace(10.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Tally(p.accent, formatNumber((y.perWeek * 10).roundToInt() / 10.0), "Per week", Modifier.weight(1f))
                Tally(p.accent, "${y.bestWeekStreak}", "Best streak", Modifier.weight(1f))
            }
            VSpace(10.dp)
            Tally(p.accent, formatVolume(y.volumeKg, data.settings.unit), "Lifted this year", Modifier.fillMaxWidth())
            VSpace(14.dp)
            Text(
                "A day turns red when a workout was planned for it and nothing was logged. " +
                    "Workouts with “Count on the year chart” switched off are left out of all of this.",
                style = Type.bodySmall, color = p.textMuted, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            )
        }
    }
}

@Composable
private fun Tally(colour: Color, value: String, label: String, modifier: Modifier) {
    val p = LocalPalette.current
    Row(
        modifier.clip(RoundedCornerShape(18.dp)).background(p.field).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(colour))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(value, style = Type.headline, color = p.text, maxLines = 1)
            Text(label.uppercase(), style = Type.label, color = p.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Tapping a square opens the day: what you did, exercise by exercise. */
fun openGridDay(app: AppState, day: java.time.LocalDate, missed: Boolean) {
    app.sheet { DaySheet(app, day, missed) }
}

@Composable
fun DaySheet(app: AppState, day: java.time.LocalDate, missed: Boolean) {
    val p = LocalPalette.current
    val data by app.data.collectAsState()
    val sessions = data.sessions.filter { it.date == day.toString() && it.entries.isNotEmpty() }.sortedBy { it.startedAt }
    val unit = data.settings.unit
    Text(day.format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.UK)), style = Type.title, color = p.text)
    VSpace(4.dp)
    val sets = sessions.sumOf { s -> s.entries.sumOf { e -> e.sets.count { it.reps > 0 } } }
    val volume = sessions.sumOf { s -> s.entries.sumOf { e -> e.sets.sumOf { it.weightKg * it.reps } } }
    Text(
        when {
            sessions.isNotEmpty() -> "$sets sets · " + formatVolume(volume, unit)
            missed -> "Nothing logged"
            else -> "Rest day"
        },
        style = Type.bodySmall, color = if (sessions.isEmpty() && missed) gridRed(p.isDark) else p.textMuted,
    )
    VSpace(14.dp)
    sessions.forEach { s ->
        GlassCard(
            Modifier.fillMaxWidth().padding(bottom = 10.dp),
            onClick = { app.closeOverlay(); app.push(com.ironlog.ui.Screen.SessionView(s.id)) },
            padding = PaddingValues(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${s.workoutName} ${s.workoutEmoji}".trim(), style = Type.headline, color = p.text, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Icon(IronIcons.ChevronRight, null, tint = p.textFaint, modifier = Modifier.size(18.dp))
            }
            s.entries.forEach { e ->
                val done = e.sets.filter { it.reps > 0 }
                if (done.isEmpty()) return@forEach
                val info = data.exercise(e.exerciseId)
                val top = done.maxWithOrNull(compareBy({ it.weightKg }, { it.reps }))
                VSpace(8.dp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${done.size}×", style = Type.label, color = p.accent, modifier = Modifier.width(26.dp))
                    Text(info.name, style = Type.body, color = p.text, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (top != null) {
                        Spacer(Modifier.width(8.dp))
                        Text(formatSet(top, unit, info.equipment), style = Type.bodySmall, color = p.textMuted, maxLines = 1)
                    }
                }
            }
        }
    }
    if (sessions.isEmpty()) {
        // Nothing logged: say what was on the plan for that weekday, if anything.
        val planned = data.workouts.filter { day.dayOfWeek.value in it.days }
        if (planned.isEmpty()) {
            Text("No workout was planned for this day.", style = Type.bodySmall, color = p.textMuted)
        } else {
            planned.forEach { w ->
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(16.dp)).background(p.field).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${w.name} ${w.emoji}".trim(), style = Type.body, color = p.textMuted, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        if (w.inYearGrid) "MISSED" else "NOT ON CHART",
                        style = Type.label, color = if (w.inYearGrid) gridRed(p.isDark) else p.textFaint,
                    )
                }
            }
        }
    }
}
