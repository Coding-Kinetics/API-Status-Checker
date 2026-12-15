package com.codingkinetics.apistatuschecker

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // --- Initial & Validation Regression Tests ---

    @Test
    fun `initial state is Idle`() {
        val viewModel = MainViewModel(ioDispatcher = testDispatcher)
        assertEquals(PingState.Idle, viewModel.uiState.value)
    }

    @Test
    fun `ping with empty string emits Failure without calling network`() = runTest(testDispatcher) {
        var networkCalled = false
        val viewModel = MainViewModel(
            ioDispatcher = testDispatcher,
            fetcher = { networkCalled = true; 200 to "" }
        )

        viewModel.ping("")
        advanceUntilIdle()

        assertEquals(PingState.Failure("Empty url. Try again."), viewModel.uiState.value)
        assertEquals(false, networkCalled)
    }

    @Test
    fun `ping with whitespace-only string emits Failure`() = runTest(testDispatcher) {
        val viewModel = MainViewModel(
            ioDispatcher = testDispatcher,
            fetcher = { 200 to "" }
        )

        viewModel.ping("   ")
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value is PingState.Failure)
    }

    @Test
    fun `normalizeAndValidateUrl prepends https when scheme is missing`() {
        val viewModel = MainViewModel(ioDispatcher = testDispatcher)

        assertEquals("https://api.github.com", viewModel.normalizeAndValidateUrl("  api.github.com  "))
        assertEquals("http://example.com", viewModel.normalizeAndValidateUrl("http://example.com"))
        assertEquals("Https://example.com", viewModel.normalizeAndValidateUrl("Https://example.com"))
        assertNull(viewModel.normalizeAndValidateUrl(""))
        assertNull(viewModel.normalizeAndValidateUrl("   "))
    }

    // --- Loading & State Transition Tests ---

    @Test
    fun `ping transitions from Idle to Loading then Success`() = runTest(testDispatcher) {
        val viewModel = MainViewModel(
            ioDispatcher = testDispatcher,
            fetcher = { 200 to """{"status":"ok"}""" }
        )

        viewModel.ping("https://api.example.com/health")

        // Before advancing virtual clock, state must be Loading
        assertEquals(PingState.Loading, viewModel.uiState.value)

        advanceUntilIdle()

        val state = viewModel.uiState.value as PingState.Success
        assertEquals(200, state.code)
        assertTrue(state.timeMs >= 0)
    }

    // --- Pretty-Print & Payload Formatting Regression Tests ---

    @Test
    fun `200 response with JSON object pretty-prints with 2-space indent`() = runTest(testDispatcher) {
        val rawJson = """{"service":"auth","healthy":true}"""
        val viewModel = MainViewModel(
            ioDispatcher = testDispatcher,
            fetcher = { 200 to rawJson }
        )

        viewModel.ping("https://api.example.com")
        advanceUntilIdle()

        val state = viewModel.uiState.value as PingState.Success
        val expected = """
            {
              "service": "auth",
              "healthy": true
            }
        """.trimIndent()
        assertEquals(expected, state.body)
    }

    @Test
    fun `200 response with JSON array pretty-prints cleanly`() = runTest(testDispatcher) {
        val rawArray = """[{"id":1},{"id":2}]"""
        val viewModel = MainViewModel(
            ioDispatcher = testDispatcher,
            fetcher = { 200 to rawArray }
        )

        viewModel.ping("https://api.example.com/items")
        advanceUntilIdle()

        val state = viewModel.uiState.value as PingState.Success
        assertTrue(state.body.contains("\n  {"))
    }

    @Test
    fun `non-JSON HTML or malformed JSON falls back to raw body without crashing`() = runTest(testDispatcher) {
        val malformed = "{ broken json: true"
        val viewModel = MainViewModel(
            ioDispatcher = testDispatcher,
            fetcher = { 200 to malformed }
        )

        viewModel.ping("https://costco.com")
        advanceUntilIdle()

        val state = viewModel.uiState.value as PingState.Success
        assertEquals(malformed, state.body)
    }

    // --- HTTP Error & Network Exception Tests ---

    @Test
    fun `non-2xx HTTP status still emits Success with error code and body`() = runTest(testDispatcher) {
        val viewModel = MainViewModel(
            ioDispatcher = testDispatcher,
            fetcher = { 404 to """{"error":"Not Found"}""" }
        )

        viewModel.ping("https://api.example.com/missing")
        advanceUntilIdle()

        val state = viewModel.uiState.value as PingState.Success
        assertEquals(404, state.code)
        assertTrue(state.body.contains("\"error\": \"Not Found\""))
    }

    @Test
    fun `network IOException emits Failure with exception message`() = runTest(testDispatcher) {
        val viewModel = MainViewModel(
            ioDispatcher = testDispatcher,
            fetcher = { throw IOException("Unable to resolve host") }
        )

        viewModel.ping("https://unreachable.example.com")
        advanceUntilIdle()

        val state = viewModel.uiState.value as PingState.Failure
        assertEquals("Unable to resolve host", state.message)
    }
}