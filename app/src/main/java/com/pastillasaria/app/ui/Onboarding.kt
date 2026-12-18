package com.pastillasaria.app.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pastillasaria.app.Config
import com.pastillasaria.app.MEDICINE
import com.pastillasaria.app.PHASES
import com.pastillasaria.app.Reminders
import com.pastillasaria.app.Schedule
import com.pastillasaria.app.Slot
import com.pastillasaria.app.Store
import com.pastillasaria.app.dayLabel
import com.pastillasaria.app.dayName
import com.pastillasaria.app.hhmm
import com.pastillasaria.app.toMillis
import com.pastillasaria.app.whenLabel
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

private const val LAST = 9

@Composable
fun Onboarding(store: Store, resumeKey: Int, isRedo: Boolean, onDone: () -> Unit, onCancel: (() -> Unit)?) {
    val ctx = LocalContext.current
    val existing = remember { store.config() }
    val existingGiven = remember { store.given().size }
    val firstStep = if (isRedo) 2 else 0

    var step by rememberSaveable { mutableIntStateOf(firstStep) }
    var morningMin by rememberSaveable { mutableIntStateOf(existing?.morning?.let { it.hour * 60 + it.minute } ?: (8 * 60)) }
    var startDay by rememberSaveable { mutableLongStateOf(existing?.startDate?.toEpochDay() ?: LocalDate.now().toEpochDay()) }
    var startEvening by rememberSaveable { mutableStateOf(existing?.startSlot == Slot.EVENING) }
    var weekdaysStr by rememberSaveable { mutableStateOf(existing?.weekdays?.joinToString(",") ?: "1,4") }
    var givenCount by rememberSaveable { mutableIntStateOf(-1) }
    var notifAsked by rememberSaveable { mutableIntStateOf(0) }
    var notifTick by remember { mutableIntStateOf(0) }
    var tested by rememberSaveable { mutableStateOf(false) }
    var testHelp by rememberSaveable { mutableStateOf(false) }

    val weekdays = weekdaysStr.split(",").filter { it.isNotBlank() }.map { it.toInt() }
    val draft = Config(
        startDate = LocalDate.ofEpochDay(startDay),
        startSlot = if (startEvening) Slot.EVENING else Slot.MORNING,
        morning = LocalTime.of(morningMin / 60, morningMin % 60),
        weekdays = weekdays,
    )
    val doses = remember(draft) { Schedule.build(draft) }
    val now = LocalDateTime.now()
    val today = LocalDate.now()
    val dueCount = doses.count { !it.time.isAfter(now) }
    val count = when {
        givenCount >= 0 -> givenCount
        isRedo && existing == draft -> existingGiven.coerceAtMost(doses.size)
        else -> dueCount
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        notifAsked++
        notifTick++
    }
    val notifOk = remember(resumeKey, notifTick, step) { Reminders.canNotify(ctx) }
    val batOk = remember(resumeKey, step) { Reminders.batteryOk(ctx) }

    fun save() {
        store.saveConfig(draft)
        store.saveGiven(doses.take(count).associate { it.index to it.time.toMillis() })
        Reminders.reschedule(ctx)
    }

    fun next() {
        when (step) {
            5 -> { save(); step++ }
            LAST -> { store.setOnboarded(true); Reminders.reschedule(ctx); onDone() }
            else -> step++
        }
    }

    BackHandler(enabled = step > firstStep || onCancel != null) {
        if (step > firstStep) step-- else onCancel?.invoke()
    }

    val nextLabel = when (step) {
        0 -> "Empezar"
        1 -> "Entendido"
        6 -> if (notifOk) "Siguiente" else "Saltar"
        7 -> if (batOk) "Siguiente" else "Saltar"
        LAST -> "Ir a la app"
        else -> "Siguiente"
    }
    val canNext = when (step) {
        5 -> weekdays.size == 2
        else -> true
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Row(
                Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (step > firstStep) {
                    TextButton(onClick = { step-- }) { Text("Atrás", fontSize = 18.sp) }
                } else if (onCancel != null) {
                    TextButton(onClick = onCancel) { Text("Cancelar", fontSize = 18.sp) }
                }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = { next() },
                    enabled = canNext,
                    modifier = Modifier.height(58.dp),
                    shape = RoundedCornerShape(29.dp),
                ) { Text(nextLabel, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 10.dp)) }
            }
        },
    ) { pad ->
        key(step) {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(pad)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
            ) {
                Spacer(Modifier.height(12.dp))
                StepDots(step - firstStep, LAST - firstStep + 1)
                Spacer(Modifier.height(24.dp))

                when (step) {
                    0 -> {
                        StepHeader("🐶", "¡Hola!", "Esta app te ayuda a darle a Arya sus pastillas en el horario justo.")
                        AriaCard {
                            Note("🔔", "Te avisa con una notificación cuando le toca.")
                            Note("✅", "Cuando se la das, tocás «Ya se la di».")
                            Note("📋", "Lleva la cuenta por vos: cuántas van y cuántas faltan.")
                        }
                        Spacer(Modifier.height(20.dp))
                        Text(
                            "Ahora te hago unas preguntas cortitas para dejar todo listo. Son 2 minutos.",
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center,
                            color = AriaColors.InkSoft,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    1 -> {
                        StepHeader("💊", "El tratamiento", "Esto es lo que indicó la veterinaria. La app se encarga de los horarios.")
                        AriaCard(color = AriaColors.CoralSoft) {
                            Text("Siempre es ½ pastilla de $MEDICINE", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(6.dp))
                            Text("Cortá la pastilla por la mitad. La otra mitad se guarda para la próxima toma.")
                        }
                        Spacer(Modifier.height(12.dp))
                        PHASES.forEach { ph ->
                            AriaCard(Modifier.padding(vertical = 5.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    PhaseNumber(ph.number)
                                    Spacer(Modifier.width(14.dp))
                                    Column {
                                        Text(ph.title, style = MaterialTheme.typography.titleMedium)
                                        Text(ph.detail, style = MaterialTheme.typography.bodyMedium, color = AriaColors.InkSoft)
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Note("📅", "En total son unas 45 tomas, durante unas 6 semanas.")
                    }

                    2 -> {
                        StepHeader("⏰", "¿A qué hora le das la pastilla de la mañana?", "Elegí una hora en la que siempre estés con Arya.")
                        AriaCard { HourPicker(morningMin) { morningMin = it; givenCount = -1 } }
                        Spacer(Modifier.height(16.dp))
                        Note("🌙", "La de la noche va a ser 12 horas después: a las ${hhmm(morningMin + 12 * 60)}.")
                        Note("☀️", "Más adelante, cuando sea una sola por día, va a ser a esta hora de la mañana.")
                    }

                    3 -> {
                        StepHeader("📅", "¿Cuándo le diste la primera pastilla?", "Si todavía no empezó, elegí cuándo le vas a dar la primera.")
                        AriaCard {
                            Text("El día", style = MaterialTheme.typography.labelLarge, color = AriaColors.InkSoft)
                            Spacer(Modifier.height(8.dp))
                            val d = LocalDate.ofEpochDay(startDay)
                            Stepper(
                                value = dayLabel(d, today),
                                sub = dayName(d),
                                canMinus = startDay > today.toEpochDay() - 30,
                                canPlus = startDay < today.toEpochDay() + 7,
                                onMinus = { startDay--; givenCount = -1 },
                                onPlus = { startDay++; givenCount = -1 },
                            )
                            Spacer(Modifier.height(20.dp))
                            Text("¿A la mañana o a la noche?", style = MaterialTheme.typography.labelLarge, color = AriaColors.InkSoft)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                ChoiceChip("☀️ Mañana\n${hhmm(morningMin)}", !startEvening, Modifier.weight(1f)) {
                                    startEvening = false; givenCount = -1
                                }
                                ChoiceChip("🌙 Noche\n${hhmm(morningMin + 12 * 60)}", startEvening, Modifier.weight(1f)) {
                                    startEvening = true; givenCount = -1
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Note("👉", "Primera pastilla: ${whenLabel(doses[0].time, today)}.", strong = true)
                    }

                    4 -> {
                        StepHeader("🔢", "¿Cuántas pastillas le diste hasta ahora?", "Contá también la de hoy si ya se la diste.")
                        AriaCard {
                            Stepper(
                                value = "$count",
                                sub = if (count == 1) "toma" else "tomas",
                                canMinus = count > 0,
                                canPlus = count < doses.size,
                                onMinus = { givenCount = count - 1 },
                                onPlus = { givenCount = count + 1 },
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        if (count < doses.size) {
                            Note("👉", "La próxima que le toca: ${whenLabel(doses[count].time, today)}.", strong = true)
                        }
                        if (count != dueCount) {
                            Note("ℹ️", "Según los horarios, hasta ahora le tocaban $dueCount.")
                        }
                        if (count < dueCount) {
                            Note("💛", "Si se pasó alguna, no pasa nada: la app te muestra cuál toca ahora.")
                        }
                    }

                    5 -> {
                        StepHeader("🗓️", "Las últimas 2 semanas", "Al final del tratamiento es 2 veces por semana. ¿Qué días te quedan mejor?")
                        AriaCard { WeekdayPicker(weekdays) { weekdaysStr = it.joinToString(",") } }
                        Spacer(Modifier.height(16.dp))
                        if (weekdays.size == 2) {
                            val a = weekdays.min()
                            val b = weekdays.max()
                            if (b - a == 1 || b - a == 6) {
                                Note("💡", "Conviene que estén separados, por ejemplo lunes y jueves.")
                            }
                        }
                        doses.firstOrNull { it.phase == 4 }?.let {
                            Note("📅", "Esa parte empieza recién el ${dayName(it.time.toLocalDate()).lowercase()}.")
                        }
                        Note("⚙️", "Lo podés cambiar cuando quieras desde Ajustes.")
                    }

                    6 -> {
                        StepHeader("🔔", "Activemos los avisos", "Así el teléfono te avisa cuando le toca la pastilla, aunque la app esté cerrada.")
                        if (notifOk) {
                            SuccessBox("¡Listo! Los avisos están activados.")
                        } else {
                            val denied = notifAsked > 0
                            AriaCard {
                                if (!denied || Build.VERSION.SDK_INT < 33) {
                                    Text("Tocá el botón de abajo. Va a aparecer una ventana como esta:")
                                    DialogMock("¿Permitir que Pastillas de Arya te envíe notificaciones?", "No permitir", "Permitir")
                                    Text("Tocá «Permitir».", fontWeight = FontWeight.SemiBold)
                                } else {
                                    Text("Parece que quedaron desactivados. No pasa nada:")
                                    Spacer(Modifier.height(8.dp))
                                    Note("1️⃣", "Tocá el botón de abajo.")
                                    Note("2️⃣", "Activá «Mostrar notificaciones» (o «Permitir notificaciones»).")
                                    Note("3️⃣", "Volvé a esta pantalla con la flecha ←.")
                                }
                            }
                            Spacer(Modifier.height(16.dp))
                            BigActionButton(if (denied) "Abrir ajustes de avisos" else "Activar avisos") {
                                if (Build.VERSION.SDK_INT >= 33 && notifAsked == 0) {
                                    launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    Reminders.openNotificationSettings(ctx)
                                }
                            }
                        }
                    }

                    7 -> {
                        StepHeader("🔋", "Que los avisos lleguen siempre", "Algunos teléfonos apagan las apps para ahorrar batería, y entonces los avisos no llegan.")
                        if (batOk) {
                            SuccessBox("¡Perfecto! La app puede avisarte siempre.")
                        } else {
                            AriaCard {
                                Text("Tocá el botón de abajo. Va a aparecer una ventana como esta:")
                                DialogMock("¿Permitir que la app se ejecute siempre en segundo plano?", "Denegar", "Permitir")
                                Text("Tocá «Permitir».", fontWeight = FontWeight.SemiBold)
                            }
                            Spacer(Modifier.height(16.dp))
                            BigActionButton("Permitir avisos siempre") { Reminders.requestBattery(ctx) }
                        }
                        Spacer(Modifier.height(16.dp))
                        Note("🪫", "No gasta batería: la app solo se despierta cuando tiene que avisarte.")
                    }

                    8 -> {
                        StepHeader("🧪", "Probemos un aviso", "Tocá el botón y fijate si arriba en la pantalla aparece un aviso de Arya.")
                        BigActionButton("Mandar aviso de prueba") {
                            Reminders.testNotification(ctx)
                            tested = true
                        }
                        if (!notifOk) {
                            Spacer(Modifier.height(12.dp))
                            Note("⚠️", "Los avisos están desactivados. Tocá «Atrás» para activarlos.")
                        }
                        if (tested) {
                            Spacer(Modifier.height(24.dp))
                            Text("¿Te llegó el aviso?", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Button(onClick = { step++ }, modifier = Modifier.weight(1f).height(56.dp)) { Text("Sí 👍", fontSize = 18.sp) }
                                OutlinedButton(onClick = { testHelp = true }, modifier = Modifier.weight(1f).height(56.dp)) { Text("No", fontSize = 18.sp) }
                            }
                            if (testHelp) {
                                Spacer(Modifier.height(16.dp))
                                AriaCard(color = AriaColors.AmberSoft) {
                                    Text("Probá esto:", style = MaterialTheme.typography.titleMedium)
                                    Note("1️⃣", "Deslizá el dedo desde arriba de la pantalla hacia abajo: a veces el aviso está ahí.")
                                    Note("2️⃣", "Fijate que el teléfono no esté en «No molestar».")
                                    Note("3️⃣", "Tocá el botón de abajo y activá las notificaciones.")
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedButton(onClick = { Reminders.openNotificationSettings(ctx) }, modifier = Modifier.fillMaxWidth()) {
                                        Text("Abrir ajustes de avisos")
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        StepHeader("🎉", "¡Todo listo!", "Ya no tenés que acordarte de nada: la app te avisa.")
                        val nx = doses.getOrNull(count)
                        if (nx != null) {
                            AriaCard(color = AriaColors.CoralSoft) {
                                Text("Próxima pastilla", style = MaterialTheme.typography.labelLarge, color = AriaColors.InkSoft)
                                Text(whenLabel(nx.time, today), style = MaterialTheme.typography.headlineSmall)
                            }
                            Spacer(Modifier.height(12.dp))
                        }
                        Note("🔔", "Cuando llegue el aviso, dale ½ pastilla a Arya y tocá «Ya se la di».")
                        Note("🔁", "Si no lo tocás, te vuelve a avisar a los 30 minutos.")
                        Note("⚙️", "Para cambiar la hora o los días, tocá el engranaje arriba a la derecha.")
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun BigActionButton(text: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(64.dp),
        shape = RoundedCornerShape(20.dp),
    ) { Text(text, fontSize = 19.sp, fontWeight = FontWeight.Bold) }
}

@Composable
fun PhaseNumber(n: Int) {
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(AriaColors.CoralSoft),
        contentAlignment = Alignment.Center,
    ) { Text("$n", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = AriaColors.Coral) }
}

@Composable
private fun StepDots(current: Int, total: Int) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(total) { i ->
                Box(
                    Modifier
                        .height(8.dp)
                        .width(if (i == current) 26.dp else 8.dp)
                        .clip(CircleShape)
                        .background(if (i <= current) AriaColors.Coral else AriaColors.Line)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text("Paso ${current + 1} de $total", style = MaterialTheme.typography.labelLarge, color = AriaColors.InkSoft)
    }
}
