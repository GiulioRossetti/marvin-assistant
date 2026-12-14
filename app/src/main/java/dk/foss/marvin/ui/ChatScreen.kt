package dk.foss.marvin.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.InfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dk.foss.marvin.data.UiMessage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    vm: ChatViewModel,
    onOpenSettings: () -> Unit,
    onOpenVoice: () -> Unit,
    onOpenHistory: () -> Unit,
) {
    val listState = rememberLazyListState()
    var input by remember { mutableStateOf("") }
    val messages = vm.messages
    val streaming by vm.isStreaming
    val showRobotAnimation by vm.showRobotAnimation

    LaunchedEffect(messages.size, messages.lastOrNull()?.text) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    DeepSpaceBackground(active = false) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            MarvinMark()
                            Text(
                                "Marvin",
                                fontFamily = SpaceGrotesk,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(start = 10.dp),
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        titleContentColor = MarvinColors.TextPrimary,
                        actionIconContentColor = MarvinColors.Cyan,
                        navigationIconContentColor = MarvinColors.Cyan,
                    ),
                    actions = {
                        // 📍 transparency chip (spec §7): shows exactly what the
                        // agent was last told; tapping opens Location settings.
                        vm.lastSentLocation.value?.let { label ->
                            LocationChip(label = label, onClick = onOpenSettings)
                        }
                        IconButton(onClick = onOpenVoice) {
                            Icon(Icons.Default.Mic, contentDescription = "Voice conversation")
                        }
                        IconButton(onClick = onOpenHistory) {
                            Icon(Icons.Default.History, contentDescription = "History")
                        }
                        IconButton(onClick = { vm.newConversation() }) {
                            Icon(Icons.Default.Add, contentDescription = "New conversation")
                        }
                        IconButton(onClick = onOpenSettings) {
                            Icon(Icons.Default.Settings, contentDescription = "Settings")
                        }
                    },
                )
            },
        ) { padding ->
            Column(
                Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .imePadding(),
            ) {
                if (messages.isEmpty()) {
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            if (showRobotAnimation) {
                                SadRobotAnimation()
                                Spacer(Modifier.height(16.dp))
                            }
                            Text(
                                "Ask Marvin anything",
                                fontFamily = SpaceGrotesk,
                                fontWeight = FontWeight.Medium,
                                fontSize = 18.sp,
                                color = MarvinColors.Muted,
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(messages) { msg -> MessageBubble(msg) }
                    }
                }

                InputBar(
                    value = input,
                    onValueChange = { input = it },
                    streaming = streaming,
                    onSend = {
                        vm.send(input)
                        input = ""
                    },
                    onStop = { vm.cancel() },
                )
            }
        }
    }
}

@Composable
private fun LocationChip(label: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(99.dp)
    Surface(
        onClick = onClick,
        color = MarvinColors.Cyan.copy(alpha = 0.12f),
        shape = shape,
        modifier = Modifier
            .padding(end = 4.dp)
            .border(1.dp, MarvinColors.Cyan.copy(alpha = 0.3f), shape),
    ) {
        Text(
            text = "📍 $label",
            fontFamily = DmSans,
            fontSize = 12.sp,
            color = MarvinColors.Cyan,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            maxLines = 1,
        )
    }
}

@Composable
private fun MessageBubble(msg: UiMessage) {
    val isUser = msg.role == "user"
    val isError = msg.isError

    val bubbleColor = when {
        isError -> MarvinColors.ErrorOrange.copy(alpha = 0.16f)
        isUser -> MarvinColors.Cyan.copy(alpha = 0.16f)
        else -> MarvinColors.GlassBg
    }
    val borderColor = when {
        isError -> MarvinColors.ErrorOrange.copy(alpha = 0.25f)
        isUser -> MarvinColors.Cyan.copy(alpha = 0.25f)
        else -> MarvinColors.GlassBorder
    }
    val textColor = when {
        isError -> MarvinColors.ErrorOrange
        isUser -> MarvinColors.TextPrimaryAlpha
        else -> MarvinColors.TextPrimary.copy(alpha = 0.9f)
    }
    val shape = when {
        isUser -> RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 6.dp)
        else -> RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 6.dp, bottomEnd = 18.dp)
    }

    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 320.dp)
                .clip(shape)
                .background(bubbleColor, shape)
                .border(1.dp, borderColor, shape)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Text(
                text = msg.text.ifEmpty { "\u2026" },
                color = textColor,
                fontFamily = DmSans,
                fontWeight = FontWeight.Normal,
                fontSize = 15.sp,
                lineHeight = 22.sp,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InputBar(
    value: String,
    onValueChange: (String) -> Unit,
    streaming: Boolean,
    onSend: () -> Unit,
    onStop: () -> Unit,
) {
    val shape = RoundedCornerShape(99.dp)
    Surface(
        color = MarvinColors.GlassBg,
        shape = shape,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .border(1.dp, MarvinColors.Cyan.copy(alpha = 0.2f), shape)
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.weight(1f),
                placeholder = {
                    Text(
                        "Message Marvin",
                        fontFamily = DmSans,
                        color = MarvinColors.Muted,
                    )
                },
                maxLines = 5,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    cursorColor = MarvinColors.Cyan,
                    focusedTextColor = MarvinColors.TextPrimary,
                    unfocusedTextColor = MarvinColors.TextPrimary,
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSend = { if (!streaming) onSend() }),
            )
            if (streaming) {
                IconButton(onClick = onStop) {
                    Icon(
                        Icons.Default.Stop,
                        contentDescription = "Stop",
                        tint = MarvinColors.Cyan,
                    )
                }
            } else {
                IconButton(onClick = onSend, enabled = value.isNotBlank()) {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send",
                        tint = if (value.isNotBlank()) MarvinColors.Cyan else MarvinColors.Muted,
                    )
                }
            }
            if (streaming) {
                CircularProgressIndicator(
                    Modifier.padding(start = 4.dp).size(20.dp),
                    strokeWidth = 2.dp,
                    color = MarvinColors.Cyan,
                )
            }
        }
    }
}

/** Robot triste di Marvin — animazione Compose pura, nessuna dipendenza esterna. */
@Composable
fun SadRobotAnimation() {
    val infiniteTransition = rememberInfiniteTransition(label = "robot")

    // Effetto respiro/pulsazione lenta
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(2500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "breathe",
    )

    // Occhi che sbattono (0 = aperto, 1 = chiuso)
    val blinkProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 4000
                0f at 0
                0f at 3700
                1f at 3800
                0f at 3900
                0f at 4000
            },
            repeatMode = RepeatMode.Restart,
        ),
        label = "blink",
    )

    val robotColor = Color(0xFF888888)
    val eyeColor = Color(0xFF333333)
    val mouthColor = Color(0xFF555555)

    Canvas(
        modifier = Modifier.size(80.dp),
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = (size.width / 2f) * scale

        // Testa: cerchio grigio
        drawCircle(
            color = robotColor,
            radius = radius,
            center = Offset(cx, cy),
        )

        // Occhio sinistro
        val eyeOffsetX = radius * 0.3f
        val eyeOffsetY = radius * 0.15f
        val eyeRadius = radius * 0.12f
        val eyeHeightLeft = eyeRadius * (1f - blinkProgress)
        val eyeHeightRight = eyeRadius * (1f - blinkProgress)

        // Occhio sinistro
        drawOval(
            color = eyeColor,
            topLeft = Offset(cx - eyeOffsetX - eyeRadius, cy - eyeOffsetY - eyeHeightLeft),
            size = Size(eyeRadius * 2f, eyeHeightLeft * 2f),
        )
        // Occhio destro
        drawOval(
            color = eyeColor,
            topLeft = Offset(cx + eyeOffsetX - eyeRadius, cy - eyeOffsetY - eyeHeightRight),
            size = Size(eyeRadius * 2f, eyeHeightRight * 2f),
        )

        // Bocca triste: arco verso il basso
        val mouthPath = Path().apply {
            val mouthWidth = radius * 0.5f
            val mouthY = cy + radius * 0.35f
            moveTo(cx - mouthWidth, mouthY)
            quadraticBezierTo(
                cx, mouthY + radius * 0.2f,
                cx + mouthWidth, mouthY,
            )
        }
        drawPath(
            path = mouthPath,
            color = mouthColor,
            style = Stroke(width = radius * 0.08f, cap = StrokeCap.Round),
        )
    }
}
