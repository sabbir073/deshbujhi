package com.smartlab.deshbujhi.feature.start

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SplashViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `stays long enough to be read when home loads at once`() = runTest(dispatcher) {
        val viewModel = SplashViewModel({ true }, { null }, { it(1f) })
        runCurrent()
        assertTrue(viewModel.state.value.ready)
        advanceTimeBy(1400)
        assertNull(viewModel.state.value.onboarded)
        advanceTimeBy(200)
        assertEquals(true, viewModel.state.value.onboarded)
        assertEquals(1f, viewModel.state.value.progress, 0f)
    }

    @Test
    fun `the line follows the loading and is full only at the end`() = runTest(dispatcher) {
        val viewModel = SplashViewModel({ true }, { null }, { onProgress ->
            onProgress(0.5f)
            delay(3000)
            onProgress(1f)
            delay(1000)
        })
        advanceTimeBy(2000)
        val half = viewModel.state.value.progress
        assertTrue(half > 0.12f && half < 0.92f)
        advanceTimeBy(1500)
        assertEquals(0.92f, viewModel.state.value.progress, 0.001f)
        assertNull(viewModel.state.value.onboarded)
        advanceTimeBy(1100)
        assertEquals(true, viewModel.state.value.onboarded)
    }

    @Test
    fun `opens the app after a while even when the server never answers`() = runTest(dispatcher) {
        val viewModel = SplashViewModel({ true }, { null }, { awaitCancellation() })
        advanceTimeBy(8000)
        assertNull(viewModel.state.value.onboarded)
        advanceTimeBy(600)
        assertEquals(true, viewModel.state.value.onboarded)
    }

    @Test
    fun `asks nothing of the server for a new player`() = runTest(dispatcher) {
        var asked = false
        val viewModel = SplashViewModel({ false }, { null }, { asked = true })
        advanceTimeBy(2000)
        assertFalse(asked)
        assertEquals(false, viewModel.state.value.onboarded)
    }
}
