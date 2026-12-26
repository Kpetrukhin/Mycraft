package com.aistudio.mycraft

import android.content.Context
import android.graphics.Bitmap
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.lang.reflect.Method
import javax.microedition.lcdui.Command
import javax.microedition.lcdui.Display
import javax.microedition.lcdui.TextBox
import javax.microedition.lcdui.TextField

private object BridgeInvoker {
    private val bridgeClass: Class<*> = Class.forName("MyCraftBridge")
    private val startMethod: Method = bridgeClass.getMethod(
        "start", Context::class.java, Int::class.javaPrimitiveType, Int::class.javaPrimitiveType
    )
    private val stopMethod: Method = bridgeClass.getMethod("stop")
    private val setSizeMethod: Method = bridgeClass.getMethod(
        "setScreenSize", Int::class.javaPrimitiveType, Int::class.javaPrimitiveType
    )
    private val keyPressedMethod: Method = bridgeClass.getMethod("keyPressed", Int::class.javaPrimitiveType)
    private val keyRepeatedMethod: Method = bridgeClass.getMethod("keyRepeated", Int::class.javaPrimitiveType)
    private val keyReleasedMethod: Method = bridgeClass.getMethod("keyReleased", Int::class.javaPrimitiveType)

    fun start(ctx: Context, w: Int, h: Int) {
        startMethod.invoke(null, ctx, w, h)
    }

    fun stop() {
        stopMethod.invoke(null)
    }

    fun setScreenSize(w: Int, h: Int) {
        setSizeMethod.invoke(null, w, h)
    }

    fun keyPressed(code: Int) {
        keyPressedMethod.invoke(null, code)
    }

    fun keyRepeated(code: Int) {
        keyRepeatedMethod.invoke(null, code)
    }

    fun keyReleased(code: Int) {
        keyReleasedMethod.invoke(null, code)
    }
}

private data class ScreenRes(val w: Int, val h: Int, val label: String)

private val PRESET_RES = listOf(
    ScreenRes(240, 320, "240×320"),
    ScreenRes(176, 220, "176×220"),
    ScreenRes(128, 160, "128×160")
)

private val NokiaColorScheme = darkColorScheme(
    primary = Color(0xFF4ADE80),
    onPrimary = Color(0xFF0A1F12),
    surface = Color(0xFF1A1D24),
    onSurface = Color(0xFFE6E9EF),
    background = Color(0xFF0C0E12),
    onBackground = Color(0xFFE6E9EF)
)

class MainActivity : ComponentActivity() {
    private var currentFrameBitmap by mutableStateOf<Bitmap?>(null)
    private var frameTick by mutableLongStateOf(0L)
    private var activeTextBox by mutableStateOf<TextBox?>(null)
    private var selectedResIdx by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        Display.setHostListener(object : Display.HostListener {
            override fun onFrame(frame: Bitmap, frameId: Long) {
                runOnUiThread {
                    currentFrameBitmap = frame
                    frameTick = frameId
                }
            }

            override fun onShowTextBox(box: TextBox) {
                runOnUiThread {
                    activeTextBox = box
                }
            }

            override fun onHideTextBox() {
                runOnUiThread {
                    activeTextBox = null
                }
            }

            override fun onDestroyed() {
                // Keep handset alive unless Activity closes.
            }
        })

        val res = PRESET_RES[selectedResIdx]
        BridgeInvoker.start(applicationContext, res.w, res.h)

        setContent {
            MaterialTheme(colorScheme = NokiaColorScheme) {
                NokiaHandsetScreen(
                    frameBitmap = currentFrameBitmap,
                    frameTick = frameTick,
                    selectedResIdx = selectedResIdx,
                    onSelectRes = { idx ->
                        selectedResIdx = idx
                        val r = PRESET_RES[idx]
                        BridgeInvoker.setScreenSize(r.w, r.h)
                    },
                    activeTextBox = activeTextBox,
                    onTextBoxDismiss = { activeTextBox = null },
                    onKeyDown = { BridgeInvoker.keyPressed(it) },
                    onKeyRepeat = { BridgeInvoker.keyRepeated(it) },
                    onKeyUp = { BridgeInvoker.keyReleased(it) }
                )
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (activeTextBox != null) return super.dispatchKeyEvent(event)
        val mapped = mapAndroidKey(event.keyCode) ?: return super.dispatchKeyEvent(event)
        when (event.action) {
            KeyEvent.ACTION_DOWN -> {
                if (event.repeatCount == 0) BridgeInvoker.keyPressed(mapped)
                else BridgeInvoker.keyRepeated(mapped)
                return true
            }
            KeyEvent.ACTION_UP -> {
                BridgeInvoker.keyReleased(mapped)
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun mapAndroidKey(keyCode: Int): Int? = when (keyCode) {
        KeyEvent.KEYCODE_DPAD_UP -> -1
        KeyEvent.KEYCODE_DPAD_DOWN -> -2
        KeyEvent.KEYCODE_DPAD_LEFT -> -3
        KeyEvent.KEYCODE_DPAD_RIGHT -> -4
        KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_SPACE -> -5
        KeyEvent.KEYCODE_0 -> 48
        KeyEvent.KEYCODE_1 -> 49
        KeyEvent.KEYCODE_2 -> 50
        KeyEvent.KEYCODE_3 -> 51
        KeyEvent.KEYCODE_4 -> 52
        KeyEvent.KEYCODE_5 -> 53
        KeyEvent.KEYCODE_6 -> 54
        KeyEvent.KEYCODE_7 -> 55
        KeyEvent.KEYCODE_8 -> 56
        KeyEvent.KEYCODE_9 -> 57
        KeyEvent.KEYCODE_STAR -> 42
        KeyEvent.KEYCODE_POUND, KeyEvent.KEYCODE_ESCAPE -> 35
        KeyEvent.KEYCODE_C, KeyEvent.KEYCODE_MENU -> -7
        else -> null
    }

    override fun onDestroy() {
        Display.setHostListener(null)
        if (isFinishing) {
            BridgeInvoker.stop()
        }
        super.onDestroy()
    }
}

@Composable
private fun NokiaHandsetScreen(
    frameBitmap: Bitmap?,
    frameTick: Long,
    selectedResIdx: Int,
    onSelectRes: (Int) -> Unit,
    activeTextBox: TextBox?,
    onTextBoxDismiss: () -> Unit,
    onKeyDown: (Int) -> Unit,
    onKeyRepeat: (Int) -> Unit,
    onKeyUp: (Int) -> Unit
) {
    val res = PRESET_RES[selectedResIdx]

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A0D12), Color(0xFF141923), Color(0xFF0A0C10))
                )
            )
            .systemBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .shadow(16.dp, RoundedCornerShape(28.dp))
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF232730), Color(0xFF171A21), Color(0xFF101217))
                    )
                )
                .border(1.5.dp, Color(0xFF3E4554), RoundedCornerShape(28.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: brand + speaker + resolution switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "NOKIA",
                        color = Color(0xFFD1D7E2),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.SansSerif,
                        letterSpacing = 1.6.sp
                    )
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .width(26.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color(0xFF090B0E))
                            .border(0.5.dp, Color(0xFF3A414E), RoundedCornerShape(2.dp))
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PRESET_RES.forEachIndexed { idx, preset ->
                        val active = idx == selectedResIdx
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { onSelectRes(idx) }
                                .testTag("res_${preset.w}x${preset.h}")
                                .padding(horizontal = 2.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (active) Color(0xFF2E6F40) else Color(0xFF262B35))
                                    .border(
                                        0.8.dp,
                                        if (active) Color(0xFF4ADE80) else Color(0xFF3F4655),
                                        RoundedCornerShape(6.dp)
                                    )
                                    .padding(horizontal = 6.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = preset.label,
                                    color = if (active) Color(0xFFE9FFF0) else Color(0xFF9EA7B8),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Recessed crisp pixel LCD viewport
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF07080B))
                    .border(2.dp, Color(0xFF343B48), RoundedCornerShape(14.dp))
                    .padding(6.dp),
                contentAlignment = Alignment.Center
            ) {
                val targetAspect = res.w.toFloat() / res.h.toFloat()
                val containerAspect = maxWidth / maxHeight
                val screenModifier = if (containerAspect > targetAspect) {
                    Modifier.fillMaxHeight().aspectRatio(targetAspect)
                } else {
                    Modifier.fillMaxWidth().aspectRatio(targetAspect)
                }

                Box(
                    modifier = screenModifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black)
                        .border(1.dp, Color(0xFF1F242E), RoundedCornerShape(4.dp))
                        .testTag("game_lcd_screen"),
                    contentAlignment = Alignment.Center
                ) {
                    if (frameBitmap != null) {
                        val imgBmp = remember(frameBitmap, frameTick) { frameBitmap.asImageBitmap() }
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .semantics { contentDescription = "MyCraft LCD screen ${res.label}" }
                        ) {
                            drawImage(
                                image = imgBmp,
                                srcOffset = IntOffset.Zero,
                                srcSize = IntSize(imgBmp.width, imgBmp.height),
                                dstOffset = IntOffset.Zero,
                                dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                                filterQuality = FilterQuality.None
                            )
                        }
                    } else {
                        Text(
                            text = "MyCraft…",
                            color = Color(0xFF8BE28B),
                            fontSize = 14.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            // Physical Nokia keypad
            NokiaKeypad(
                onKeyDown = onKeyDown,
                onKeyRepeat = onKeyRepeat,
                onKeyUp = onKeyUp
            )
        }
    }

    if (activeTextBox != null) {
        TextBoxInputDialog(
            textBox = activeTextBox,
            onDismiss = onTextBoxDismiss
        )
    }
}

@Composable
private fun NokiaKeypad(
    onKeyDown: (Int) -> Unit,
    onKeyRepeat: (Int) -> Unit,
    onKeyUp: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF12151B))
            .border(1.dp, Color(0xFF2D3340), RoundedCornerShape(18.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Upper navigation cluster: Left Soft / Call | D-Pad | Right Soft / End
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                PhoneKeyButton(
                    label = "ВЫБР",
                    hint = "LSK",
                    keyCode = -6,
                    testTag = "key_soft_left",
                    accentColor = Color(0xFF2A313D),
                    onKeyDown = onKeyDown,
                    onKeyRepeat = onKeyRepeat,
                    onKeyUp = onKeyUp,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                )
                PhoneKeyButton(
                    label = "OK",
                    hint = "ИГР",
                    keyCode = -5,
                    testTag = "key_call_ok",
                    accentColor = Color(0xFF1B5E38),
                    labelColor = Color(0xFF9DF7BC),
                    onKeyDown = onKeyDown,
                    onKeyRepeat = onKeyRepeat,
                    onKeyUp = onKeyUp,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                )
            }

            // 5-way D-Pad (144x144 with 48dp buttons)
            Box(
                modifier = Modifier
                    .size(144.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1D222B))
                    .border(1.5.dp, Color(0xFF475166), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    PhoneKeyButton(
                        label = "▲",
                        hint = null,
                        keyCode = -1,
                        testTag = "key_dpad_up",
                        accentColor = Color.Transparent,
                        borderless = true,
                        onKeyDown = onKeyDown,
                        onKeyRepeat = onKeyRepeat,
                        onKeyUp = onKeyUp,
                        modifier = Modifier.size(48.dp)
                    )
                    Row {
                        PhoneKeyButton(
                            label = "◀",
                            hint = null,
                            keyCode = -3,
                            testTag = "key_dpad_left",
                            accentColor = Color.Transparent,
                            borderless = true,
                            onKeyDown = onKeyDown,
                            onKeyRepeat = onKeyRepeat,
                            onKeyUp = onKeyUp,
                            modifier = Modifier.size(48.dp)
                        )
                        PhoneKeyButton(
                            label = "OK",
                            hint = null,
                            keyCode = -5,
                            testTag = "key_dpad_ok",
                            accentColor = Color(0xFF2D3545),
                            shape = CircleShape,
                            onKeyDown = onKeyDown,
                            onKeyRepeat = onKeyRepeat,
                            onKeyUp = onKeyUp,
                            modifier = Modifier.size(48.dp)
                        )
                        PhoneKeyButton(
                            label = "▶",
                            hint = null,
                            keyCode = -4,
                            testTag = "key_dpad_right",
                            accentColor = Color.Transparent,
                            borderless = true,
                            onKeyDown = onKeyDown,
                            onKeyRepeat = onKeyRepeat,
                            onKeyUp = onKeyUp,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                    PhoneKeyButton(
                        label = "▼",
                        hint = null,
                        keyCode = -2,
                        testTag = "key_dpad_down",
                        accentColor = Color.Transparent,
                        borderless = true,
                        onKeyDown = onKeyDown,
                        onKeyRepeat = onKeyRepeat,
                        onKeyUp = onKeyUp,
                        modifier = Modifier.size(48.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                PhoneKeyButton(
                    label = "ЧАТ",
                    hint = "RSK",
                    keyCode = -7,
                    testTag = "key_soft_right",
                    accentColor = Color(0xFF2A313D),
                    onKeyDown = onKeyDown,
                    onKeyRepeat = onKeyRepeat,
                    onKeyUp = onKeyUp,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                )
                PhoneKeyButton(
                    label = "ПАУЗА",
                    hint = "НАЗ",
                    keyCode = 35,
                    testTag = "key_end_pause",
                    accentColor = Color(0xFF5D2126),
                    labelColor = Color(0xFFFFB8BD),
                    onKeyDown = onKeyDown,
                    onKeyRepeat = onKeyRepeat,
                    onKeyUp = onKeyUp,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                )
            }
        }

        // Numeric block 3x4
        val rows = listOf(
            listOf(Triple("1", "ЛОМ", 49), Triple("2", "ВПЕР", 50), Triple("3", "ЮЗ", 51)),
            listOf(Triple("4", "ВЛЕВ", 52), Triple("5", "НАЗ", 53), Triple("6", "ВПРА", 54)),
            listOf(Triple("7", "←СЛТ", 55), Triple("8", "ПРЫГ", 56), Triple("9", "СЛТ→", 57)),
            listOf(Triple("*", "ИНВ", 42), Triple("0", "ПРИС", 48), Triple("#", "ПАУЗ", 35))
        )

        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                row.forEach { (digit, hint, code) ->
                    PhoneKeyButton(
                        label = digit,
                        hint = hint,
                        keyCode = code,
                        testTag = "key_num_${if (digit == "*") "star" else if (digit == "#") "pound" else digit}",
                        onKeyDown = onKeyDown,
                        onKeyRepeat = onKeyRepeat,
                        onKeyUp = onKeyUp,
                        modifier = Modifier.weight(1f).height(48.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PhoneKeyButton(
    label: String,
    hint: String?,
    keyCode: Int,
    testTag: String,
    onKeyDown: (Int) -> Unit,
    onKeyRepeat: (Int) -> Unit,
    onKeyUp: (Int) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = Color(0xFF232833),
    labelColor: Color = Color(0xFFF1F5F9),
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(10.dp),
    borderless: Boolean = false
) {
    var pressed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val bg = when {
        pressed -> Color(0xFF3E7A50)
        else -> accentColor
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .then(
                if (borderless && !pressed) Modifier
                else Modifier.border(
                    width = 1.dp,
                    color = if (pressed) Color(0xFF6EE7B7) else Color(0xFF3A4252),
                    shape = shape
                )
            )
            .testTag(testTag)
            .semantics {
                role = Role.Button
                contentDescription = if (hint != null) "$label $hint" else label
            }
            .pointerInput(keyCode) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onKeyDown(keyCode)
                    val repeatJob = scope.launch {
                        delay(340L)
                        while (true) {
                            onKeyRepeat(keyCode)
                            delay(85L)
                        }
                    }
                    try {
                        waitForUpOrCancellation()
                    } finally {
                        repeatJob.cancel()
                        pressed = false
                        onKeyUp(keyCode)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (hint != null) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = label,
                    color = labelColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    lineHeight = 14.sp
                )
                Text(
                    text = hint,
                    color = Color(0xFF9AA5B8),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    lineHeight = 9.sp
                )
            }
        } else {
            Text(
                text = label,
                color = labelColor,
                fontSize = if (label.length > 1) 11.sp else 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun TextBoxInputDialog(
    textBox: TextBox,
    onDismiss: () -> Unit
) {
    var value by remember(textBox) { mutableStateOf(textBox.string) }
    val isNumeric = (textBox.constraints and TextField.NUMERIC) != 0

    AlertDialog(
        onDismissRequest = {
            textBox.submitCommand(Command.CANCEL)
            onDismiss()
        },
        containerColor = Color(0xFF1D222B),
        title = {
            Text(
                text = textBox.title.ifEmpty { "Ввод" },
                color = Color(0xFFF1F5F9),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { incoming ->
                    val filtered = if (isNumeric) incoming.filter { it.isDigit() } else incoming
                    value = filtered.take(textBox.maxSize)
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (isNumeric) KeyboardType.Number else KeyboardType.Text
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("textbox_input")
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    textBox.setString(value)
                    textBox.submitCommand(Command.OK)
                    onDismiss()
                },
                modifier = Modifier.testTag("textbox_ok_button")
            ) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    textBox.submitCommand(Command.CANCEL)
                    onDismiss()
                },
                modifier = Modifier.testTag("textbox_cancel_button")
            ) {
                Text("Отмена")
            }
        }
    )
}
