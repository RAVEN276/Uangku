package com.example.ui.design

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.SnapSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LedgerMotionTest {

    @Test fun dampingRatiosMatchDesignTable() {
        assertEquals(0.83f, MotionPreset.Follow.dampingRatio, 0.01f)
        assertEquals(0.66f, MotionPreset.Settle.dampingRatio, 0.01f)
        assertEquals(0.74f, MotionPreset.Soft.dampingRatio, 0.01f)
        assertEquals(0.72f, MotionPreset.Lead.dampingRatio, 0.01f)
        assertEquals(0.69f, MotionPreset.Trail.dampingRatio, 0.01f)
        assertEquals(0.35f, MotionPreset.Pop.dampingRatio, 0.01f)
    }

    @Test fun dataPresetNeverBounces() {
        assertEquals(1.0f, MotionPreset.Data.dampingRatio, 0.001f)
    }

    @Test fun onlyPopBouncesHard() {
        val bouncy = MotionPreset.entries.filter { it.dampingRatio < 0.5f }
        assertEquals(listOf(MotionPreset.Pop), bouncy)
    }

    @Test fun reducedMotionSnaps() {
        MotionPreset.entries.forEach { preset ->
            assertTrue("$preset harus snap saat gerak dikurangi", LedgerMotion.spec<Float>(preset, reduced = true) is SnapSpec)
        }
    }

    @Test fun normalMotionUsesSpring() {
        MotionPreset.entries.forEach { preset ->
            val spec = LedgerMotion.spec<Float>(preset, reduced = false)
            assertTrue("$preset harus pegas", spec is SpringSpec)
            assertEquals(preset.stiffness, (spec as SpringSpec).stiffness, 0.001f)
        }
    }
}
