package com.thelightphone.lp3Keyboard.ui

import com.thelightphone.lp3Keyboard.ui.layout.ElStandard
import com.thelightphone.lp3Keyboard.ui.layout.EnShared
import com.thelightphone.lp3Keyboard.ui.layout.LayoutRegistryItem
import com.thelightphone.lp3Keyboard.ui.layout.buildRootViewModel
import com.thelightphone.lp3Keyboard.ui.viewmodel.CapsMode
import com.thelightphone.lp3Keyboard.ui.viewmodel.ElStandardLp3KeyboardViewModel
import com.thelightphone.lp3Keyboard.ui.viewmodel.Lp3RepeatableKeyboardCallback
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ElStandardViewModelTest {

    private val callback = mockk<Lp3RepeatableKeyboardCallback>(relaxed = true)
    private val swipeCallback = mockk<Lp3KeyboardSwipeCallback<Unit>>(relaxed = true)

    private val vm = ElStandardLp3KeyboardViewModel(
        passedCallback = callback,
        swipeCallback = swipeCallback,
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun tap(code: Int) = vm.apply {
        onKeyPressed(code)
        onKeyReleased(code)
    }

    @Test
    fun `registry builds the Greek view model starting on lowercase`() {
        val built = LayoutRegistryItem.ElStandard.buildRootViewModel(callback, swipeCallback)

        assertTrue(built is ElStandardLp3KeyboardViewModel)
        assertSame(ElStandard.LowerCaseLayout, built.layoutFlow.value)
        assertEquals("el_standard", LayoutRegistryItem.ElStandard.uniqueId)
    }

    @Test
    fun `single-shift then letter commits the capital and reverts to lowercase`() {
        vm.onSpecialKeyPressed(SpecialKey.UpCase)
        vm.onSpecialKeyReleased(SpecialKey.UpCase)
        assertSame(ElStandard.UpperCaseLayout, vm.layoutFlow.value)

        tap('Λ'.code)

        verify(exactly = 1) { callback.onKeyReleased('Λ'.code) }
        assertEquals(CapsMode.Off, vm.capsMode)
        assertSame(ElStandard.LowerCaseLayout, vm.layoutFlow.value)
    }

    @Test
    fun `long-pressing a vowel shows its accents and commits the one tapped`() {
        vm.onKeyPressed('ι'.code)
        vm.onKeyLongPressed('ι'.code)
        assertTrue(vm.layoutFlow.value is EnShared.ExtendedCharKeyboard)

        // lifting the held key is swallowed, then the accent gets tapped
        vm.onKeyReleased('ι'.code)
        tap('ΐ'.code)

        verify(exactly = 0) { callback.onKeyReleased('ι'.code) }
        verify(exactly = 1) { callback.onKeyReleased('ΐ'.code) }
        assertSame(ElStandard.LowerCaseLayout, vm.layoutFlow.value)
    }

    @Test
    fun `Greek capitals do not replace the Latin letters they look like`() {
        // U+0391 is Greek capital alpha, which looks exactly like Latin A
        assertEquals(listOf(listOf('Ά')), EnShared.extendedCharMapping['\u0391'.code])
        assertTrue('À' in EnShared.extendedCharMapping.getValue('A'.code).flatten())
    }

    @Test
    fun `Greek accents are the monotonic tonos and dialytika characters`() {
        for (vowel in "αεηιουωΑΕΗΙΟΥΩ") {
            val accents = EnShared.extendedCharMapping.getValue(vowel.code).flatten()
            assertTrue("$vowel has an unexpected accent", accents.all { it.code in 0x0386..0x03CE })
        }
    }
}
