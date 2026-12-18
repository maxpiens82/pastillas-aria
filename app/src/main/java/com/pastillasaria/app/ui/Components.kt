package com.pastillasaria.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pastillasaria.app.hhmm
import com.pastillasaria.app.weekdayName

@Composable
fun BigEmoji(emoji: String, size: Dp = 96.dp, bg: Color = AriaColors.CoralSoft) {
    Box(
        Modifier.size(size).clip(CircleShape).background(bg),
        contentAlignment = Alignment.Center,
    ) { Text(emoji, fontSize = (size.value * 0.46f).sp) }
}

@Composable
fun AriaCard(
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    contentColor: Color = AriaColors.Ink,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = color,
        contentColor = contentColor,
        shadowElevation = if (color == Color.White) 1.dp else 0.dp,
    ) {
        Column(
            Modifier
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(20.dp),
            content = content,
        )
    }
}

/** Encabezado de cada paso de la guía. */
@Composable
fun StepHeader(emoji: String, title: String, subtitle: String? = null) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        BigEmoji(emoji)
        Spacer(Modifier.height(20.dp))
        Text(title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        if (subtitle != null) {
            Spacer(Modifier.height(10.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = AriaColors.InkSoft,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}

/** Una línea con emoji a la izquierda. */
@Composable
fun Note(emoji: String, text: String, modifier: Modifier = Modifier, strong: Boolean = false) {
    Row(modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.Top) {
        Text(emoji, fontSize = 22.sp, modifier = Modifier.width(36.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (strong) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

@Composable
fun SuccessBox(text: String) {
    AriaCard(color = AriaColors.GreenSoft) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("✅", fontSize = 28.sp)
            Spacer(Modifier.width(12.dp))
            Text(text, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
fun RoundButton(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    FilledTonalButton(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        modifier = Modifier.size(64.dp),
        contentPadding = PaddingValues(0.dp),
    ) { Text(label, fontSize = 30.sp, fontWeight = FontWeight.Bold) }
}

@Composable
fun ChoiceChip(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.clip(RoundedCornerShape(50)).clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = if (selected) cs.primary else Color.White,
        contentColor = if (selected) cs.onPrimary else cs.onSurface,
        border = BorderStroke(1.5.dp, if (selected) cs.primary else AriaColors.Line),
    ) {
        Text(
            label,
            Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            fontWeight = FontWeight.SemiBold,
            fontSize = 17.sp,
            textAlign = TextAlign.Center,
        )
    }
}

/** Número grande con botones − y +. */
@Composable
fun Stepper(
    value: String,
    sub: String? = null,
    canMinus: Boolean,
    canPlus: Boolean,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        RoundButton("−", canMinus, onMinus)
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontSize = 40.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            if (sub != null) Text(sub, color = AriaColors.InkSoft, textAlign = TextAlign.Center)
        }
        RoundButton("+", canPlus, onPlus)
    }
}

/** Selector de hora sencillo: hora con − / + y minutos en 4 opciones. */
@Composable
fun HourPicker(minutes: Int, onChange: (Int) -> Unit) {
    val h = minutes / 60
    val m = minutes % 60
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Stepper(
            value = hhmm(minutes),
            sub = "Tocá − o + para cambiar la hora",
            canMinus = true, canPlus = true,
            onMinus = { onChange(((h + 23) % 24) * 60 + m) },
            onPlus = { onChange(((h + 1) % 24) * 60 + m) },
        )
        Spacer(Modifier.height(16.dp))
        Text("Minutos", style = MaterialTheme.typography.labelLarge, color = AriaColors.InkSoft)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0, 15, 30, 45).forEach { mm ->
                ChoiceChip(":%02d".format(mm), m == mm, Modifier.weight(1f)) { onChange(h * 60 + mm) }
            }
        }
    }
}

/** Elegir exactamente 2 días de la semana. */
@Composable
fun WeekdayPicker(selected: List<Int>, onChange: (List<Int>) -> Unit) {
    val letters = listOf("L", "M", "M", "J", "V", "S", "D")
    val cs = MaterialTheme.colorScheme
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            for (v in 1..7) {
                val on = v in selected
                Box(
                    Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(if (on) cs.primary else Color.White)
                        .border(1.5.dp, if (on) cs.primary else AriaColors.Line, CircleShape)
                        .clickable {
                            onChange(
                                if (on) selected - v
                                else (if (selected.size >= 2) selected.drop(1) else selected) + v
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        letters[v - 1],
                        color = if (on) Color.White else AriaColors.Ink,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        val sorted = selected.sorted()
        Text(
            when (sorted.size) {
                0 -> "Tocá 2 días"
                1 -> "Elegiste el ${weekdayName(sorted[0])}. Elegí 1 día más."
                else -> "Elegiste: ${weekdayName(sorted[0])} y ${weekdayName(sorted[1])}"
            },
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Dibujo de una ventana del sistema, para mostrar qué botón tocar. */
@Composable
fun DialogMock(question: String, no: String, yes: String) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFFF3EEEA),
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
    ) {
        Column(Modifier.padding(18.dp)) {
            Text(question, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                Text(no, color = AriaColors.InkSoft, modifier = Modifier.padding(horizontal = 12.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = AriaColors.CoralSoft,
                    border = BorderStroke(2.dp, AriaColors.Coral),
                ) {
                    Text(
                        "👉 $yes",
                        color = AriaColors.Ink,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun SimpleTopBar(title: String, onBack: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
        }
        Spacer(Modifier.width(4.dp))
        Text(title, style = MaterialTheme.typography.titleLarge)
    }
}
