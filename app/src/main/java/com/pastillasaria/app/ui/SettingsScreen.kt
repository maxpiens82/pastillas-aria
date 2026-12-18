package com.pastillasaria.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pastillasaria.app.Config
import com.pastillasaria.app.MEDICINE
import com.pastillasaria.app.PHASES
import com.pastillasaria.app.Reminders
import com.pastillasaria.app.Store
import com.pastillasaria.app.hhmm
import java.time.LocalTime

@Composable
fun SettingsScreen(store: Store, cfg: Config, resumeKey: Int, onBack: () -> Unit, onChanged: () -> Unit, onRedo: () -> Unit) {
    BackHandler(onBack = onBack)
    val ctx = LocalContext.current
    var morning by remember { mutableIntStateOf(cfg.morning.hour * 60 + cfg.morning.minute) }
    var weekdays by remember { mutableStateOf(cfg.weekdays) }
    var hourDialog by remember { mutableStateOf(false) }
    var redoDialog by remember { mutableStateOf(false) }
    val notifOk = remember(resumeKey) { Reminders.canNotify(ctx) }
    val batOk = remember(resumeKey) { Reminders.batteryOk(ctx) }

    fun save(c: Config) {
        store.saveConfig(c)
        Reminders.reschedule(ctx)
        onChanged()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { SimpleTopBar("Ajustes", onBack) },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            AriaCard {
                Text("⏰  Hora de la pastilla", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Mañana: ${hhmm(morning)}", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text("Noche: ${hhmm(morning + 12 * 60)}", color = AriaColors.InkSoft)
                    }
                    OutlinedButton(onClick = { hourDialog = true }) { Text("Cambiar") }
                }
            }

            AriaCard {
                Text("🗓️  Días de las últimas 2 semanas", style = MaterialTheme.typography.titleMedium)
                Text("Cuando sea 2 veces por semana.", color = AriaColors.InkSoft)
                Spacer(Modifier.height(14.dp))
                WeekdayPicker(weekdays) {
                    weekdays = it
                    if (it.size == 2) save(cfg.copy(weekdays = it, morning = LocalTime.of(morning / 60, morning % 60)))
                }
            }

            AriaCard {
                Text("🔔  Avisos", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(if (notifOk) "✅ Activados" else "❌ Desactivados: no te van a llegar avisos", style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = { Reminders.testNotification(ctx) }, modifier = Modifier.fillMaxWidth()) { Text("Mandar aviso de prueba") }
                OutlinedButton(onClick = { Reminders.openNotificationSettings(ctx) }, modifier = Modifier.fillMaxWidth()) { Text("Abrir ajustes de avisos") }
            }

            AriaCard {
                Text("🔋  Batería", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    if (batOk) "✅ La app puede avisarte siempre" else "⚠️ El teléfono podría frenar los avisos para ahorrar batería",
                    style = MaterialTheme.typography.bodyLarge,
                )
                if (!batOk) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(onClick = { Reminders.requestBattery(ctx) }, modifier = Modifier.fillMaxWidth()) { Text("Permitir avisos siempre") }
                }
            }

            AriaCard {
                Text("🔄  Corregir el comienzo", style = MaterialTheme.typography.titleMedium)
                Text("Si te equivocaste con el día de la primera pastilla o con cuántas le diste.", color = AriaColors.InkSoft)
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = { redoDialog = true }, modifier = Modifier.fillMaxWidth()) { Text("Volver a configurar") }
            }

            AriaCard(color = AriaColors.Sand) {
                Text("💊  La receta", style = MaterialTheme.typography.titleMedium)
                Text("½ pastilla de $MEDICINE", color = AriaColors.InkSoft)
                Spacer(Modifier.height(6.dp))
                PHASES.forEach { Text("${it.number}. ${it.detail}", style = MaterialTheme.typography.bodyMedium) }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (hourDialog) {
        var temp by remember { mutableIntStateOf(morning) }
        AlertDialog(
            onDismissRequest = { hourDialog = false },
            title = { Text("Hora de la mañana") },
            text = {
                Column {
                    HourPicker(temp) { temp = it }
                    Spacer(Modifier.height(12.dp))
                    Text("La de la noche va a ser a las ${hhmm(temp + 12 * 60)}.", color = AriaColors.InkSoft)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    morning = temp
                    save(cfg.copy(morning = LocalTime.of(temp / 60, temp % 60), weekdays = if (weekdays.size == 2) weekdays else cfg.weekdays))
                    hourDialog = false
                }) { Text("Guardar") }
            },
            dismissButton = { TextButton(onClick = { hourDialog = false }) { Text("Cancelar") } },
        )
    }

    if (redoDialog) {
        AlertDialog(
            onDismissRequest = { redoDialog = false },
            title = { Text("¿Volver a configurar?") },
            text = { Text("Vas a volver a elegir la hora, el día de la primera pastilla y cuántas le diste. Lo que ya está anotado se reemplaza por lo que elijas.") },
            confirmButton = { TextButton(onClick = { redoDialog = false; onRedo() }) { Text("Sí, configurar") } },
            dismissButton = { TextButton(onClick = { redoDialog = false }) { Text("Cancelar") } },
        )
    }
}
