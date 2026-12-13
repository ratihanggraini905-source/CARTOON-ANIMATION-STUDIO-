package com.cartoonanimationstudio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NavigateBefore
import androidx.compose.material.icons.filled.NavigateNext
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.delay
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class Stroke(val points: List<Offset>, val color: Color = Color.White, val width: Float = 6f)
data class AnimationFrame(val strokes: List<Stroke> = emptyList())

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { StudioScreen() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioScreen() {
    var frames by remember { mutableStateOf(listOf(AnimationFrame())) }
    var current by remember { mutableIntStateOf(0) }
    var playing by remember { mutableStateOf(false) }
    val frame = frames.getOrElse(current) { AnimationFrame() }

    LaunchedEffect(playing, frames.size) {
        while (playing && frames.isNotEmpty()) {
            delay(180)
            current = (current + 1) % frames.size
        }
    }

    fun updateFrame(newFrame: AnimationFrame) {
        frames = frames.toMutableList().also { it[current] = newFrame }
    }
    fun addFrame(duplicate: Boolean) {
        val next = if (duplicate) frame.copy(strokes = frame.strokes.toList()) else AnimationFrame()
        val list = frames.toMutableList()
        list.add(current + 1, next)
        frames = list
        current++
        playing = false
    }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Color(0xFFFFC857),
        background = Color(0xFF10131B),
        surface = Color(0xFF1B2130)
    )) {
        Scaffold(
            containerColor = Color(0xFF10131B),
            topBar = {
                TopAppBar(
                    title = { Text("CARTOON STUDIO", fontSize = 18.sp, color = Color.White) },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF171C28))
                )
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).padding(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("2D FRAME ANIMATION", color = Color(0xFFFFC857), fontSize = 12.sp)
                    Text("Frame ${current + 1} / ${frames.size}", color = Color.LightGray)
                }
                Spacer(Modifier.height(10.dp))
                Box(
                    Modifier.weight(1f).fillMaxWidth()
                        .background(Color(0xFF252B38), RoundedCornerShape(14.dp))
                        .padding(8.dp)
                ) {
                    DrawingSurface(
                        strokes = frame.strokes,
                        onStrokesChanged = { updateFrame(frame.copy(strokes = it)) }
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text("TIMELINE", color = Color.White, fontSize = 13.sp)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(frames) { index, item ->
                        Surface(
                            onClick = { current = index; playing = false },
                            color = if (index == current) Color(0xFFFFC857) else Color(0xFF293142),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Column(Modifier.width(64.dp).padding(7.dp)) {
                                Text("${index + 1}", color = if (index == current) Color.Black else Color.White)
                                Text("${item.strokes.size} strokes", fontSize = 9.sp,
                                    color = if (index == current) Color.DarkGray else Color.LightGray)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    IconButton(onClick = { if (current > 0) current-- }) {
                        Icon(Icons.Default.NavigateBefore, "Previous frame", tint = Color.White)
                    }
                    Button(onClick = { addFrame(false) }) {
                        Icon(Icons.Default.Add, null); Text("Blank")
                    }
                    Button(onClick = { addFrame(true) }) { Text("Duplicate") }
                    IconButton(onClick = { if (current < frames.lastIndex) current++ }) {
                        Icon(Icons.Default.NavigateNext, "Next frame", tint = Color.White)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    OutlinedButton(onClick = { updateFrame(frame.copy(strokes = emptyList())) }) {
                        Icon(Icons.Default.Delete, null); Text("Clear")
                    }
                    Button(onClick = { playing = !playing }) {
                        Icon(Icons.Default.PlayArrow, null)
                        Text(if (playing) "Stop preview" else "Preview")
                    }
                }
                Text(
                    if (playing) "Preview berjalan otomatis pada 5,5 FPS. Tekan Stop Preview untuk menghentikan."
                    else "Gambar langsung dengan jari pada area kanvas. Gunakan Blank atau Duplicate untuk membuat frame.",
                    color = Color.LightGray, fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
fun DrawingSurface(strokes: List<Stroke>, onStrokesChanged: (List<Stroke>) -> Unit) {
    var activePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    Canvas(
        Modifier.fillMaxSize().background(Color(0xFF111722), RoundedCornerShape(8.dp))
            .pointerInput(strokes) {
                detectDragGestures(
                    onDragStart = { activePoints = listOf(it) },
                    onDrag = { change, _ ->
                        activePoints = activePoints + change.position
                        change.consume()
                    },
                    onDragEnd = {
                        if (activePoints.size > 1) onStrokesChanged(strokes + Stroke(activePoints))
                        activePoints = emptyList()
                    }
                )
            }
    ) {
        (strokes + if (activePoints.isNotEmpty()) listOf(Stroke(activePoints)) else emptyList()).forEach { stroke ->
            if (stroke.points.size > 1) {
                val path = Path().apply {
                    moveTo(stroke.points.first().x, stroke.points.first().y)
                    stroke.points.drop(1).forEach { lineTo(it.x, it.y) }
                }
                drawPath(path, stroke.color, style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke.width))
            }
        }
    }
}
