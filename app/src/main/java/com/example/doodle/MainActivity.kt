package com.example.doodle

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

data class DrawStroke(val points: List<Offset>, val color: Color, val width: Float)

val palette = listOf(
    Color.Black, Color.Red, Color(0xFFFF9800),
    Color(0xFF4CAF50), Color.Blue, Color(0xFF9C27B0)
)
//
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) {
                    DoodleApp()
                }
            }
        }
    }
}

@Composable
fun DoodleApp() {
    val strokes = remember { mutableStateListOf<DrawStroke>() }
    val currentPoints = remember { mutableStateListOf<Offset>() }
    var brushColor by remember { mutableStateOf(Color.Black) }
    var brushSize by remember { mutableFloatStateOf(12f) }
    var eraser by remember { mutableStateOf(false) }

    fun ink() = if (eraser) Color.White else brushColor

    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        ToolPanel(
            brushColor = brushColor,
            onColor = { brushColor = it; eraser = false },
            brushSize = brushSize,
            onSize = { brushSize = it },
            eraser = eraser,
            onEraser = { eraser = !eraser },
            canUndo = strokes.isNotEmpty(),
            onUndo = { strokes.removeAt(strokes.lastIndex) },
            onClear = { strokes.clear() }
        )
        Canvas(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds()
                .background(Color.White)
                .pointerInput(Unit) {
                    detectTapGestures { pos ->
                        strokes.add(DrawStroke(listOf(pos), ink(), brushSize))
                    }
                }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = {
                            currentPoints.clear()
                            currentPoints.add(it)
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            currentPoints.add(change.position)
                        },
                        onDragEnd = {
                            strokes.add(DrawStroke(currentPoints.toList(), ink(), brushSize))
                            currentPoints.clear()
                        },
                        onDragCancel = { currentPoints.clear() }
                    )
                }
        ) {
            strokes.forEach { drawStroke(it) }
            if (currentPoints.isNotEmpty()) {
                drawStroke(DrawStroke(currentPoints.toList(), ink(), brushSize))
            }
        }
    }
}

fun DrawScope.drawStroke(s: DrawStroke) {
    if (s.points.size == 1) {
        drawCircle(s.color, s.width / 2, s.points[0])
    } else {
        val path = Path().apply {
            moveTo(s.points[0].x, s.points[0].y)
            s.points.drop(1).forEach { lineTo(it.x, it.y) }
        }
        drawPath(path, s.color, style = Stroke(s.width, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun ToolPanel(
    brushColor: Color,
    onColor: (Color) -> Unit,
    brushSize: Float,
    onSize: (Float) -> Unit,
    eraser: Boolean,
    onEraser: () -> Unit,
    canUndo: Boolean,
    onUndo: () -> Unit,
    onClear: () -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Color(0xFFEEEEEE))
            .padding(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            palette.forEach { c ->
                val selected = c == brushColor && !eraser
                Box(
                    Modifier
                        .padding(4.dp)
                        .size(if (selected) 42.dp else 34.dp)
                        .clip(CircleShape)
                        .background(c)
                        .border(3.dp, if (selected) Color.Gray else Color.Transparent, CircleShape)
                        .clickable { onColor(c) }
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Size: ${brushSize.toInt()}", Modifier.width(72.dp))
            Slider(
                value = brushSize,
                onValueChange = onSize,
                valueRange = 2f..60f,
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onEraser) { Text(if (eraser) "Brush" else "Eraser") }
            OutlinedButton(onClick = onUndo, enabled = canUndo) { Text("Undo") }
            Button(onClick = onClear) { Text("Clear") }
        }
    }
}