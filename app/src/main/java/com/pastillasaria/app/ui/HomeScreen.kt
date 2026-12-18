package com.pastillasaria.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.pastillasaria.app.dayName
import com.pastillasaria.app.durationLabel
import com.pastillasaria.app.hhmm
import com.pastillasaria.app.slotLabel
import com.pastillasaria.app.whenLabel
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDateTime

@Composable
fun HomeScreen(
    doses: List<Dose>,
    given: Map<Int, Long>,
    now: LocalDateTime,
    onGive: (Int) -> Unit,
    onUndo: (Int) -> Unit,
    onOpenList: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val focus = Schedule.focus(doses, given, now)
    val focusDose = focus?.let { doses[it] }
    val focusStatus = focus?.let { Schedule.status(doses, it, given, now) }
    val givenCount = given.keys.count { it in doses.indices }
    val missed = doses.indices.count { Schedule.status(doses, it, given, now) == Status.MISSED }

    fun give(i: Int) {
        onGive(i)
        scope.launch {
            snack.currentSnackbarData?.dismiss()
            val r = snack.showSnackbar("¡Anotado! Muy bien 🐾", actionLabel = "Deshacer", duration = SnackbarDuration.Short)
            if (r == SnackbarResult.ActionPerformed) onUndo(i)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snack) },
    ) { pad ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(pad)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                BigEmoji("🐶", size = 54.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Pastillas de Arya", style = MaterialTheme.typography.titleLarge)
                    Text(dayName(now.toLocalDate()), color = AriaColors.InkSoft)
                }
                IconButton(onClick = onOpenSettings, modifier = Modifier.size(52.dp)) {
                    Icon(Icons.Filled.Settings, contentDescription = "Ajustes", tint = AriaColors.InkSoft, modifier = Modifier.size(30.dp))
                }
            }

            HeroCard(focusDose, focusStatus, now, doses.size, givenCount) { focus?.let { give(it) } }

            if (missed > 0) {
                AriaCard(color = AriaColors.AmberSoft, onClick = onOpenList) {
                    Text(
                        if (missed == 1) "Hay 1 toma sin anotar" else "Hay $missed tomas sin anotar",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text("Si se la diste y te olvidaste de marcarla, tocá acá y marcala en la lista.")
                }
            }

            if (focusDose != null) ProgressCard(doses, given, focusDose.phase, givenCount)

            val upcoming = doses.filter { it.index != focus && !given.containsKey(it.index) && it.time.isAfter(now) }.take(3)
            if (upcoming.isNotEmpty()) {
                AriaCard {
                    Text("Lo que viene", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    upcoming.forEach { d ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(if (d.evening) "🌙" else "☀️", fontSize = 20.sp)
                            Spacer(Modifier.width(12.dp))
                            Text(dayLabel(d.time.toLocalDate()), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                            Text(hhmm(d.time.toLocalTime()), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onOpenList,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(18.dp),
            ) { Text("📋  Ver todas las tomas", fontSize = 17.sp) }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun HeroCard(dose: Dose?, status: Status?, now: LocalDateTime, total: Int, givenCount: Int, onGive: () -> Unit) {
    when {
        dose == null -> AriaCard(color = AriaColors.Green, contentColor = Color.White) {
            Text("🎉", fontSize = 48.sp)
            Text("¡Terminó el tratamiento!", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(6.dp))
            Text("Arya tomó $givenCount de $total pastillas. ¡Muy bien!", style = MaterialTheme.typography.bodyLarge)
        }

        status == Status.DUE || status == Status.LATE -> {
            val late = status == Status.LATE
            val bg = if (late) AriaColors.Amber else AriaColors.Coral
            val fg = if (late) AriaColors.Ink else Color.White
            AriaCard(color = bg, contentColor = fg) {
                Text(if (late) "⏰ Está atrasada" else "💊 ¡Es la hora!", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(6.dp))
                Text("Dale ½ pastilla a Arya", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(4.dp))
                Text(
                    if (late) "Era ${whenLabel(dose.time).lowercase()} (hace ${durationLabel(dose.time, now)})"
                    else "Pastilla ${slotLabel(dose)} · ${hhmm(dose.time.toLocalTime())}",
                    style = MaterialTheme.typography.bodyLarge,
                )
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = onGive,
                    modifier = Modifier.fillMaxWidth().height(74.dp),
                    shape = RoundedCornerShape(22.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (late) AriaColors.Ink else Color.White,
                        contentColor = if (late) Color.White else AriaColors.Coral,
                    ),
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(30.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Ya se la di", fontSize = 23.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(8.dp))
                Text("Tocalo después de darle la pastilla.", style = MaterialTheme.typography.bodyMedium)
            }
        }

        else -> {
            val mins = Duration.between(now, dose.time).toMinutes()
            AriaCard {
                Text("Próxima pastilla", style = MaterialTheme.typography.labelLarge, color = AriaColors.InkSoft)
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(dayLabel(dose.time.toLocalDate()), style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        hhmm(dose.time.toLocalTime()),
                        style = MaterialTheme.typography.headlineMedium,
                        color = AriaColors.Coral,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text("½ pastilla ${slotLabel(dose)} · faltan ${durationLabel(now, dose.time)}", style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(14.dp))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(AriaColors.TealSoft).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("🔔", fontSize = 20.sp)
                    Spacer(Modifier.width(10.dp))
                    Text("Te aviso cuando sea la hora. Podés cerrar la app tranquila.", style = MaterialTheme.typography.bodyMedium)
                }
                if (mins <= 180) {
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(onClick = onGive, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                        Text("Ya se la di (un poco antes)", fontSize = 16.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgressCard(doses: List<Dose>, given: Map<Int, Long>, phase: Int, givenCount: Int) {
    val ph = PHASES[phase - 1]
    AriaCard {
        Text("Etapa $phase de 4", style = MaterialTheme.typography.labelLarge, color = AriaColors.Coral)
        Spacer(Modifier.height(2.dp))
        Text("${ph.emoji}  ${ph.title}", style = MaterialTheme.typography.titleLarge)
        Text(ph.detail, style = MaterialTheme.typography.bodyMedium, color = AriaColors.InkSoft)
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth().height(14.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            for (p in 1..4) {
                val inPhase = doses.filter { it.phase == p }
                val done = inPhase.count { given.containsKey(it.index) }
                val frac = if (inPhase.isEmpty()) 0f else done.toFloat() / inPhase.size
                val color = when {
                    p < phase -> AriaColors.Green
                    p == phase -> AriaColors.Coral
                    else -> AriaColors.Sand
                }
                Box(
                    Modifier
                        .weight(inPhase.size.coerceAtLeast(1).toFloat())
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(AriaColors.Sand)
                ) {
                    Box(
                        Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(if (p < phase) 1f else frac)
                            .clip(CircleShape)
                            .background(color)
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("Lleva $givenCount de ${doses.size} pastillas", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
    }
}
