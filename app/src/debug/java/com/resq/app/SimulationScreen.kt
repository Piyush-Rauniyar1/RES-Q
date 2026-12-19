package com.resq.app

import android.util.Log
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

@Composable
private fun Topology(lab: RelayLab, move: Movement?, speed: Int) {
    val progress = remember(lab, move) { Animatable(0f) }
    LaunchedEffect(progress) { progress.animateTo(1f, tween(speed * 2 / 3)) }
    val paint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textAlign = android.graphics.Paint.Align.CENTER
        }
    }
    val line = MaterialTheme.colorScheme.outline
    val dot = MaterialTheme.colorScheme.primary
    Canvas(Modifier.fillMaxWidth().height(146.dp)) {
        fun point(c: Char): Offset {
            val x = when (lab.scenario) {
                Scenario.PATHS -> when (c) { 'A' -> 0f; 'D' -> 1f; else -> .5f }
                else -> (c - 'A').toFloat() / (lab.phones.size - 1)
            }
            val y = when (lab.scenario) {
                Scenario.PATHS -> when (c) { 'B' -> .21f; 'C' -> .79f; else -> .5f }
                Scenario.CIRCLE -> if (c == 'B') .21f else .79f
                else -> .5f
            }
            return Offset(26.dp.toPx() + x * (size.width - 52.dp.toPx()), y * size.height)
        }
        lab.scenario.links.forEach { drawLine(line, point(it.first()), point(it.last()), 2.dp.toPx()) }
        lab.phones.forEach { (id, phone) ->
            val color = when (phone.label.first()) {
                'X', 'I' -> Color(0xffb3261e)
                'L' -> Color(0xff7042ac)
                'F' -> if (phone.forwards > 0) Color(0xff995600) else Color(0xff126c49)
                else -> Color(0xff225ba4)
            }
            val p = point(id)
            drawCircle(color, 21.dp.toPx(), p)
            paint.textSize = 17.dp.toPx()
            drawContext.canvas.nativeCanvas.drawText(id.toString(), p.x, p.y + paint.textSize / 3, paint)
        }
        move?.let {
            val p = lerp(point(it.link.first()), point(it.link.last()), progress.value)
            if (progress.value < .95f) {
                drawCircle(Color.White, 9.dp.toPx(), p)
                drawCircle(dot, 6.dp.toPx(), p)
            }
        }
    }
}

@Composable
fun SimulationScreen() {
    var lab by remember { mutableStateOf(RelayLab(Scenario.LINE)) }
    var running by remember { mutableStateOf(false) }
    var speed by remember { mutableIntStateOf(1400) }
    var menu by remember { mutableStateOf(false) }
    var move by remember(lab) { mutableStateOf<Movement?>(null) }
    val log = remember(lab) { mutableStateListOf<String>() }

    fun advance() {
        val event = lab.step() ?: return
        move = event
        val entry = "T+${lab.count} • SIM • ${event.link} #${event.id} hop ${event.hop} • ${event.outcome}"
        log.add(0, entry)
        Log.d("RESQ_SIMULATION", entry)
        if (lab.done) running = false
    }

    LaunchedEffect(lab, running, speed) {
        while (running && !lab.done) {
            delay(speed.toLong())
            if (running) advance()
        }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
        Text("SIMULATION MODE — VIRTUAL DEVICES", style = MaterialTheme.typography.titleSmall)
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box {
                OutlinedButton({ menu = true }) { Text("Scenario • ${lab.scenario.title} ▾") }
                DropdownMenu(menu, { menu = false }) {
                    Scenario.entries.forEach { item ->
                        DropdownMenuItem({ Text(item.title) }, onClick = {
                            menu = false
                            running = false
                            lab = RelayLab(item)
                        })
                    }
                }
            }
            Text(lab.scenario.links.joinToString("   ") { "${it.first()} → ${it.last()}" })
            Topology(lab, move, speed)
            Text(move?.let { "${it.link} • SOS #${it.id} • hop ${it.hop} • ${it.outcome}" } ?: "Ready • origin A")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button({
                    if (lab.done) lab = RelayLab(lab.scenario, lab.limit)
                    running = !running
                }) { Text(if (running) "Pause" else if (lab.count > 0 && !lab.done) "Resume" else "Run Simulation") }
                OutlinedButton({ advance() }, enabled = !running && !lab.done) { Text("Next Step") }
            }
            Row {
                TextButton({ running = false; lab = RelayLab(lab.scenario, lab.limit) }) { Text("Reset") }
                TextButton({ speed = if (speed == 1400) 700 else 1400 }) { Text(if (speed == 1400) "Speed 1×" else "Speed 2×") }
            }
            Text("Hop limit ${lab.limit} • changing resets the run")
            Slider(lab.limit.toFloat(), {
                val value = kotlin.math.round(it).toInt()
                if (value != lab.limit) { running = false; lab = RelayLab(lab.scenario, value) }
            }, valueRange = 0f..5f, steps = 4)
            val phones = lab.phones.values
            Text("Delivered ${phones.sumOf { it.deliveries }} • forwarded ${phones.sumOf { it.forwards }} • duplicates ${phones.sumOf { it.duplicates }}")
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("Result • ${lab.result}", style = MaterialTheme.typography.titleMedium)
                    Text("Expected  ${lab.expected}\nActual       ${lab.actual}")
                    Text("Device + ID + F eligible / X duplicate / L limit", style = MaterialTheme.typography.bodySmall)
                }
            }
            lab.phones.forEach { (id, phone) ->
                Text("$id • ${phone.label} • ${phone.deliveries} delivered")
            }
            TextButton({ log.clear() }) { Text("Clear Log") }
            log.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
    }
}
