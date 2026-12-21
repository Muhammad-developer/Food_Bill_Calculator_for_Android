package com.example.foodbill.core.domain.capture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SteadyFrameDetectorTest {

    private val width = 320
    private val height = 240

    private fun receipt(shift: Int = 0): ByteArray = ByteArray(width * height) { index ->
        val x = index % width + shift
        val y = index / width
        (if ((x / 3 + y / 7) % 2 == 0) 230 else 70).toByte()
    }

    @Test
    fun `becomes ready after steady sharp frames`() {
        val detector = SteadyFrameDetector(requiredFrames = 3)
        val frame = receipt()

        val results = List(4) { detector.onFrame(frame, width, height) }

        assertFalse(results[0].ready)
        assertFalse(results[2].ready)
        assertTrue(results[3].ready)
        assertEquals(1f, results[3].progress)
    }

    @Test
    fun `motion and darkness reset progress`() {
        val detector = SteadyFrameDetector(requiredFrames = 3)
        repeat(3) { detector.onFrame(receipt(), width, height) }

        val moved = detector.onFrame(receipt(shift = 5), width, height)
        val dark = detector.onFrame(ByteArray(width * height) { 10 }, width, height)

        assertEquals(0f, moved.progress)
        assertTrue(dark.tooDark)
        assertFalse(dark.ready)
    }

    @Test
    fun `flat frame is never ready`() {
        val detector = SteadyFrameDetector(requiredFrames = 2)
        val flat = ByteArray(width * height) { 128.toByte() }

        val result = List(5) { detector.onFrame(flat, width, height) }.last()

        assertFalse(result.ready)
    }
}
