package io.github.minjj.keyboard.ime

import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.BaseInputConnection
import android.view.inputmethod.EditorInfo
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class KeyboardControllerTest {
    @Test fun `manual Shift remains set when selection refresh and disabled automatic caps run`() {
        val controller = KeyboardController({ null }, {}, {}, {}, {})
        controller.subtype(false)
        controller.tapShift(1000)
        controller.refreshAutoCaps()
        assertEquals(ShiftState.ONCE, controller.shift)
        controller.configureInputOptions(autoCaps = false, doubleSpace = false)
        assertEquals(ShiftState.ONCE, controller.shift)
        controller.press(KeySpec("a", KeyCommand.CHARACTER, letter = true))
        assertEquals(ShiftState.OFF, controller.shift)
    }

    @Test fun `practice language and cursor navigation remain valid without changing global subtype`() {
        var globalChanges = 0
        val controller = KeyboardController({ null }, { globalChanges++ }, {}, {}, {})
        val practice = io.github.minjj.keyboard.correction.PersonalizationSessionBridge.Session(42, true, true) {}
        practice.word = io.github.minjj.keyboard.touch.PracticeWord("가나", "rksk", sentence = true)
        controller.practiceSession = practice
        controller.press(KeySpec("", KeyCommand.LANGUAGE), InputSource.TOUCH_TAP)
        assertFalse(practice.invalid); assertFalse(controller.korean); assertFalse(practice.inputKorean)
        controller.beginCursorGesture(); controller.moveCursor(-2)
        controller.press(KeySpec("", KeyCommand.CURSOR_RIGHT), InputSource.TOUCH_TAP)
        assertFalse(practice.invalid); assertEquals(0, globalChanges)
        controller.press(KeySpec("", KeyCommand.LANGUAGE), InputSource.TOUCH_GESTURE)
        assertTrue(controller.korean); assertFalse(practice.invalid)
        controller.practiceSession = null
        controller.press(KeySpec("", KeyCommand.LANGUAGE), InputSource.TOUCH_TAP)
        assertEquals(1, globalChanges)
    }

    @Test fun `rawKeyTarget forwards language switch physical QWERTY letters and secondary jamo`() {
        val events = mutableListOf<KeyEvent>()
        val connection = object : BaseInputConnection(View(RuntimeEnvironment.getApplication()), false) {
            override fun finishComposingText(): Boolean = false
            override fun sendKeyEvent(event: KeyEvent): Boolean {
                events += event
                return true
            }
        }
        val profile = EditorProfile.from(EditorInfo().apply { inputType = android.text.InputType.TYPE_NULL })
        val session = EditorSession(connection, profile)
        var languageChanges = 0
        val controller = KeyboardController({ session }, { languageChanges++ }, {}, {}, {})

        controller.press(KeySpec("r", KeyCommand.CHARACTER, letter = true))
        controller.tapShift(1000)
        controller.press(KeySpec("q", KeyCommand.CHARACTER, letter = true))
        controller.secondary("ㅃ")
        controller.press(KeySpec("", KeyCommand.LANGUAGE))

        assertFalse(controller.korean)
        assertEquals(1, languageChanges)
        assertEquals(KeyEvent.KEYCODE_R, events[0].keyCode)
        assertEquals(KeyEvent.KEYCODE_ALT_RIGHT, events[events.lastIndex - 1].keyCode)
        assertTrue(events.any { it.keyCode == KeyEvent.KEYCODE_Q && it.isShiftPressed })
    }

}
