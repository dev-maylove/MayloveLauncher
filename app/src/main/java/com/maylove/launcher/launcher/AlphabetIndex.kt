package com.maylove.launcher.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.shape.RoundedCornerShape
import com.maylove.launcher.ui.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val DefaultAccent = Color(0xFFFF8AB4)

/** Karakter khusus di paling bawah indeks alfabet untuk membuka pengaturan launcher. */
internal const val SETTINGS_INDEX_CHAR = 'π'

/**
 * Indeks alfabet statis tanpa animasi, glow, bubble, atau efek pembesaran.
 * Sentuh atau geser pada rail untuk memilih huruf.
 */
@Composable
@Suppress("UNUSED_PARAMETER")
internal fun AlphabetIndex(
    letters: List<Char>,
    modifier: Modifier = Modifier,
    highlight: Char? = null,
    accent: Color = DefaultAccent,
    hapticEnabled: Boolean = true,
    onPressChange: (Boolean) -> Unit = {},
    onSelect: (letter: Char, first: Boolean) -> Unit = { _, _ -> },
    onCommit: (Char) -> Unit = {}
) {
    val currentSelect = rememberUpdatedState(onSelect)
    val currentCommit = rememberUpdatedState(onCommit)
    val currentPress = rememberUpdatedState(onPressChange)

    Box(
        modifier = modifier
            .semantics { contentDescription = "Indeks alfabet" }
            .pointerInput(letters) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val count = letters.size
                    var selected: Char? = null

                    fun update(y: Float, first: Boolean) {
                        if (count == 0 || size.height <= 0) return
                        val index = (y / size.height * count).toInt().coerceIn(0, count - 1)
                        val letter = letters[index]
                        if (letter != selected) {
                            selected = letter
                            currentSelect.value(letter, first)
                        }
                    }

                    currentPress.value(true)
                    update(down.position.y, true)
                    down.consume()

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                        update(change.position.y, false)
                        change.consume()
                    }

                    currentPress.value(false)
                    selected?.let { currentCommit.value(it) }
                }
            }
    ) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            letters.forEach { letter ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .then(
                            if (highlight == letter) {
                                Modifier.clip(RoundedCornerShape(50)).background(accent.copy(alpha = 0.18f))
                            } else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = letter.toString(),
                        color = if (highlight == letter) accent else Color.White,
                        fontSize = 10.sp,
                        fontWeight = if (highlight == letter) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}
