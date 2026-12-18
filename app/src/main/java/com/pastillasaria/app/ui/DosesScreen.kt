package com.pastillasaria.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pastillasaria.app.Dose
import com.pastillasaria.app.PHASES
import com.pastillasaria.app.Schedule
import com.pastillasaria.app.Status
import com.pastillasaria.app.dayLabel
import com.pastillasaria.app.hhmm
import com.pastillasaria.app.toLocalDateTime
import com.pastillasaria.app.whenLabel
import java.time.LocalDateTime

@Composable
fun DosesScreen(
    doses: List<Dose>,
    given: Map<Int, Long>,
    now: LocalDateTime,
    onBack: () -> Unit,
    onGive: (Int) -> Unit,
    onUndo: (Int) -> Unit,
) {
    BackHandler(onBack = onBack)
    var dialog by remember { mutableStateOf<Int?>(null) }
    val focus = Schedule.focus(doses, given, now) ?: doses.lastIndex
    // +1 por el texto de ayuda, + un encabezado por cada etapa anterior o actual
    val startItem = (1 + focus + doses[focus].phase - 3).coerceAtLeast(0)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = startItem)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { SimpleTopBar("Todas las tomas", onBack) },
    ) { pad ->
        LazyColumn(
            state = listState,
            modifier = Modifier.navigationBarsPadding(),
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = pad.calculateTopPadding() + 4.dp,
                bottom = pad.calculateBottomPadding() + 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "help") {
                Note("👆", "Tocá una toma para marcarla o desmarcarla.")
            }
            for (ph in PHASES) {
                item(key = "h${ph.number}") {
                    Row(Modifier.padding(top = 14.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        PhaseNumber(ph.number)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(ph.title, style = MaterialTheme.typography.titleMedium)
                            Text(ph.detail, style = MaterialTheme.typography.bodyMedium, color = AriaColors.InkSoft)
                        }
                    }
                }
                items(doses.filter { it.phase == ph.number }, key = { it.index }) { d ->
                    DoseRow(d, Schedule.status(doses, d.index, given, now), given[d.index], doses.size) { dialog = d.index }
                }
            }
        }
    }

    dialog?.let { i ->
        val d = doses[i]
        val st = Schedule.status(doses, i, given, now)
        val tooEarly = st == Status.UPCOMING && d.time.isAfter(now.plusHours(3))
        when {
            st == Status.GIVEN -> AlertDialog(
                onDismissRequest = { dialog = null },
                title = { Text("¿Desmarcar esta toma?") },
                text = {
                    Text("La anotaste ${given[i]?.toLocalDateTime()?.let { whenLabel(it).lowercase() } ?: ""}. Si la marcaste por error, tocá «Desmarcar».")
                },
                confirmButton = { TextButton(onClick = { onUndo(i); dialog = null }) { Text("Desmarcar") } },
                dismissButton = { TextButton(onClick = { dialog = null }) { Text("Cancelar") } },
            )

            tooEarly -> AlertDialog(
                onDismissRequest = { dialog = null },
                title = { Text("Todavía no") },
                text = { Text("Esta pastilla es ${whenLabel(d.time).lowercase()}. La vas a poder marcar cuando se acerque la hora.") },
                confirmButton = { TextButton(onClick = { dialog = null }) { Text("Entendido") } },
            )

            else -> AlertDialog(
                onDismissRequest = { dialog = null },
                title = { Text("¿Ya le diste esta pastilla?") },
                text = { Text("La de ${whenLabel(d.time).lowercase()}.") },
                confirmButton = { TextButton(onClick = { onGive(i); dialog = null }) { Text("Sí, se la di") } },
                dismissButton = { TextButton(onClick = { dialog = null }) { Text("Cancelar") } },
            )
        }
    }
}

@Composable
private fun DoseRow(d: Dose, st: Status, givenAt: Long?, total: Int, onClick: () -> Unit) {
    val (bg, icon, label) = when (st) {
        Status.GIVEN -> Triple(AriaColors.GreenSoft, "✓", "Dada")
        Status.DUE -> Triple(AriaColors.CoralSoft, "💊", "¡Ahora!")
        Status.LATE -> Triple(AriaColors.AmberSoft, "⏰", "Atrasada")
        Status.MISSED -> Triple(Color(0xFFEDE8E4), "–", "Sin anotar")
        Status.UPCOMING -> Triple(Color.White, if (d.evening) "🌙" else "☀️", "")
    }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = bg,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick),
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(if (st == Status.GIVEN) AriaColors.Green else Color(0x14000000)),
                contentAlignment = Alignment.Center,
            ) {
                Text(icon, fontSize = 18.sp, color = if (st == Status.GIVEN) Color.White else AriaColors.Ink, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(dayLabel(d.time.toLocalDate()), style = MaterialTheme.typography.titleMedium)
                Text(
                    "${hhmm(d.time.toLocalTime())} · toma ${d.index + 1} de $total" +
                        (givenAt?.let { " · dada ${hhmm(it.toLocalDateTime().toLocalTime())}" } ?: ""),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AriaColors.InkSoft,
                )
            }
            if (label.isNotEmpty()) Text(label, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
        }
    }
}
