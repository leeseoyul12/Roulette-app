package com.example.myapplication
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize(), color = Color(0xFFF6F3EF)) {
                    RouletteDynamicApp()
                }
            }
        }
    }
}

@Composable
private fun RouletteDynamicApp() {
    // 기본 2칸
    var labelsRaw by remember { mutableStateOf(mutableListOf("옵션1", "옵션2")) }
    val minSlots = 2
    val maxSlots = 12


    val labels by remember(labelsRaw) {
        mutableStateOf(labelsRaw.mapIndexed { idx, s ->
            if (s.isBlank()) "옵션${idx + 1}" else s.trim()
        })
    }

    val wheelSize = 320.dp
    val angle = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var isSpinning by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<String?>(null) }

    val inputCount = labelsRaw.count { it.isNotBlank() }

    Column(
        Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "각 판을 선택하여 옵션 내용을 설정하세요.",
            fontSize = 16.sp,
            color = Color(0xFF6B5E4F),
            modifier = Modifier.padding(bottom = 8.dp)
        )

        // 룰렛 박스
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .shadow(8.dp, RoundedCornerShape(20.dp))
                .background(Color(0xFFFFFBF7), RoundedCornerShape(20.dp))
                .padding(18.dp)
        ) {
            Box(Modifier.size(wheelSize), contentAlignment = Alignment.Center) {
                RouletteWheel(
                    labels = labels,
                    angle = angle.value,
                    wheelSizeDp = wheelSize
                )
                SegmentEditorsOverlay(
                    texts = labelsRaw,
                    onTextChange = { idx, nv ->
                        val t = if (nv.length > 12) nv.take(12) else nv
                        labelsRaw = labelsRaw.toMutableList().also { it[idx] = t }
                    },
                    angle = angle.value,
                    wheelSizeDp = wheelSize,
                    enabled = !isSpinning
                )
                PointerOverlay(wheelSizeDp = wheelSize)
            }
        }

        Spacer(Modifier.height(10.dp))

        Text(
            text = "${inputCount}개 입력중 / 총 ${labels.size}개",
            color = Color(0xFF6B5E4F),
            fontSize = 14.sp
        )

        Spacer(Modifier.height(10.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Button(
                enabled = labelsRaw.size < maxSlots && !isSpinning,
                onClick = { labelsRaw = (labelsRaw + "옵션${labelsRaw.size + 1}").toMutableList() }
            ) { Text("칸 추가") }

            Spacer(Modifier.width(8.dp))

            Button(
                enabled = labelsRaw.size > minSlots && !isSpinning,
                onClick = { labelsRaw = labelsRaw.dropLast(1).toMutableList() }
            ) { Text("칸 삭제") }

            Spacer(Modifier.width(8.dp))

            Button(
                enabled = !isSpinning && labelsRaw.size >= 2,
                onClick = {
                    isSpinning = true
                    result = null
                    scope.launch {
                        val n = labels.size
                        val slice = 360f / n
                        val winIndex = Random.nextInt(n)


                        val base = angle.value
                        val baseMod = ((base % 360f) + 360f) % 360f
                        val targetMod =
                            ((-(winIndex * slice + slice / 2f)) % 360f + 360f) % 360f
                        val fullTurns = Random.nextInt(5, 8)
                        val extra = ((targetMod - baseMod) + 360f) % 360f
                        val final = base + fullTurns * 360f + extra

                        angle.animateTo(
                            targetValue = final,
                            animationSpec = tween(
                                durationMillis = 4200,
                                easing = LinearOutSlowInEasing
                            )
                        )
                        result = labels[winIndex]
                        isSpinning = false
                    }
                }
            ) { Text(if (isSpinning) "돌아가는 중..." else "돌리기") }
        }

        Spacer(Modifier.height(12.dp))
        ResultBanner(result)
    }
}

@Composable
private fun ResultBanner(result: String?) {
    val txt = result ?: "포인터가 가리키는 칸이 당첨됩니다"
    val color = if (result == null) Color(0xFF6B5E4F) else Color(0xFF2E7D32)
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
            .background(Color.White, RoundedCornerShape(12.dp))
            .border(1.dp, Color(0xFFE9E1D6), RoundedCornerShape(12.dp))
            .shadow(1.dp, RoundedCornerShape(12.dp))
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (result == null) txt else "당첨: $txt",
            color = color,
            fontSize = 18.sp,
            fontWeight = if (result == null) FontWeight.Normal else FontWeight.Bold
        )
    }
}

@Composable
private fun RouletteWheel(
    labels: List<String>,
    angle: Float,
    wheelSizeDp: Dp
) {
    val segmentColors = remember(labels.size) {
        listOf(
            Color(0xFFFFA8A8), Color(0xFFFFD08A), Color(0xFFFFF08A),
            Color(0xFFB8E986), Color(0xFFAEE0FF), Color(0xFFD0B8FF)
        )
    }

    Canvas(modifier = Modifier.size(wheelSizeDp)) {
        val w = size.width
        val h = size.height
        val radius = min(w, h) / 2f
        val center = Offset(w / 2f, h / 2f)
        val slice = 360f / labels.size
        val startBase = -90f + (angle % 360f)


        for (i in labels.indices) {
            drawArc(
                color = segmentColors[i % segmentColors.size],
                startAngle = startBase + i * slice,
                sweepAngle = slice,
                useCenter = true,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = androidx.compose.ui.geometry.Size(radius * 2f, radius * 2f)
            )
        }


        drawCircle(
            color = Color(0xFF5E4A3A),
            radius = radius,
            style = Stroke(width = 4f, cap = StrokeCap.Round)
        )


        drawCircle(Color.White, radius * 0.09f)
        drawCircle(Color(0xFF5E4A3A), radius * 0.09f, style = Stroke(3f))
    }
}


@Composable
private fun SegmentEditorsOverlay(
    texts: List<String>,
    onTextChange: (Int, String) -> Unit,
    angle: Float,
    wheelSizeDp: Dp,
    enabled: Boolean
) {
    val editorWidth = 86.dp
    val editorHeight = 36.dp
    val fontSize = 12.sp

    Box(Modifier.size(wheelSizeDp)) {
        val slice = 360f / texts.size
        val startBase = -90f + (angle % 360f)

        texts.forEachIndexed { i, v ->
            val midDeg = startBase + i * slice + slice / 2f
            Box(
                modifier = Modifier
                    .segmentOffset(
                        angleDeg = midDeg,
                        radiusRatio = 0.62f
                    )
                    .size(editorWidth, editorHeight)
                    .background(Color.White, RoundedCornerShape(8.dp))
                    .border(1.dp, Color(0xFFE0D6C9), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                SegmentInput(
                    value = v,
                    onValueChange = { onTextChange(i, it) },
                    enabled = enabled,
                    textStyle = TextStyle(fontSize = fontSize),
                    placeholder = "옵션${i + 1}"
                )
            }
        }
    }
}


private fun Modifier.segmentOffset(
    angleDeg: Float,
    radiusRatio: Float
): Modifier = this.then(
    Modifier.layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        layout(constraints.maxWidth, constraints.maxHeight) {
            val w = constraints.maxWidth.toFloat()
            val h = constraints.maxHeight.toFloat()
            val centerX = w / 2f
            val centerY = h / 2f
            val radius = min(w, h) / 2f
            val rad = Math.toRadians(angleDeg.toDouble())

            val targetX = centerX + (cos(rad) * radius * radiusRatio).toFloat()
            val targetY = centerY + (sin(rad) * radius * radiusRatio).toFloat()

            val left = (targetX - placeable.width / 2f).toInt()
            val top = (targetY - placeable.height / 2f).toInt()
            placeable.place(left, top)
        }
    }
)


@Composable
private fun PointerOverlay(wheelSizeDp: Dp) {
    val pointerBase = 36.dp
    val pointerHeight = 28.dp
    val inset = 2.dp

    Canvas(modifier = Modifier.size(wheelSizeDp)) {
        val w = size.width
        val h = size.height
        val center = Offset(w / 2f, h / 2f)
        val radius = min(w, h) / 2f

        val baseY = center.y - radius - inset.toPx()
        val halfBase = pointerBase.toPx() / 2f
        val heightPx = pointerHeight.toPx()

        val path = Path().apply {
            moveTo(center.x - halfBase, baseY)
            lineTo(center.x + halfBase, baseY)
            lineTo(center.x, baseY + heightPx)
            close()
        }
        // 본체 + 외곽선
        drawPath(path, color = Color(0xFF3E2F23))
        drawPath(path, color = Color.White, style = Stroke(width = 3f))
    }
}


@Composable
private fun SegmentInput(
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean,
    textStyle: TextStyle,
    placeholder: String
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 6.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            enabled = enabled,
            textStyle = textStyle.copy(color = Color(0xFF3E2F23)),
            cursorBrush = SolidColor(Color(0xFF3E2F23)),
            decorationBox = { inner ->
                if (value.isBlank()) {
                    Text(
                        text = placeholder,
                        style = textStyle,
                        color = Color(0xFFB8AFA4)
                    )
                }
                inner()
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
