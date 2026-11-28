package com.meloflow.app.ui

import com.meloflow.app.domain.model.Artist
import com.meloflow.app.domain.model.MediaItem
import com.meloflow.app.testing.FakeLibraryRepository
import com.meloflow.app.testing.FakeMediaSourceRepository
import com.meloflow.app.testing.FakeSearchHistoryRepository
import com.meloflow.app.ui.search.SearchResultsState
import com.meloflow.app.ui.search.SearchViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun tearDown() = Dispatchers.resetMain()

    private fun item(id: String) = MediaItem(id = id, title = id, artist = "a", sourceId = "s")

    @Test
    fun submit_showsProviderResults_andSavesTrimmedQuery() = runTest {
        val history = FakeSearchHistoryRepository()
        val vm = SearchViewModel(
            FakeMediaSourceRepository(searchResult = Result.success(listOf(item("1")))), history, FakeLibraryRepository()
        )
        vm.onQueryChange("  moon ")
        vm.submit()
        val results = vm.state.value.results as SearchResultsState.Results
        assertEquals(listOf("1"), results.items.map { it.id })
        assertFalse(results.fromSavedItemsOnly)
        assertEquals(listOf("moon"), history.snapshot())
        assertEquals("moon", vm.state.value.query)
    }

    @Test
    fun providerFailure_fallsBackToSavedItems_andSaysSo() = runTest {
        val vm = SearchViewModel(
            FakeMediaSourceRepository(searchResult = Result.failure(RuntimeException("offline"))),
            FakeSearchHistoryRepository(),
            FakeLibraryRepository(saved = listOf(item("saved-song"), item("other")))
        )
        vm.submit("saved")
        val results = vm.state.value.results as SearchResultsState.Results
        assertTrue(results.fromSavedItemsOnly)
        assertEquals(listOf("saved-song"), results.items.map { it.id })
    }

    @Test
    fun blankSubmit_isIgnored() = runTest {
        val history = FakeSearchHistoryRepository()
        val vm = SearchViewModel(FakeMediaSourceRepository(), history, FakeLibraryRepository())
        vm.submit("   ")
        assertEquals(SearchResultsState.Idle, vm.state.value.results)
        assertTrue(history.snapshot().isEmpty())
    }

    @Test
    fun suggestions_combineHistoryAndArtists_afterDebounce() = runTest {
        val history = FakeSearchHistoryRepository().also { it.add("moonlight") }
        val vm = SearchViewModel(
            FakeMediaSourceRepository(artists = listOf(Artist("1", "Moonwalker"))), history, FakeLibraryRepository()
        )
        vm.onQueryChange("moon")
        advanceUntilIdle()
        assertTrue(vm.state.value.showSuggestions)
        assertEquals(listOf("moonlight", "Moonwalker"), vm.state.value.suggestions)
    }

    @Test
    fun clearingTheQuery_resetsToIdle() = runTest {
        val vm = SearchViewModel(
            FakeMediaSourceRepository(searchResult = Result.success(listOf(item("1")))),
            FakeSearchHistoryRepository(),
            FakeLibraryRepository()
        )
        vm.submit("x1")
        vm.onQueryChange("")
        assertEquals(SearchResultsState.Idle, vm.state.value.results)
        assertFalse(vm.state.value.showSuggestions)
    }

    @Test
    fun clearHistory_emptiesRecent() = runTest {
        val history = FakeSearchHistoryRepository().also { it.add("a1") }
        val vm = SearchViewModel(FakeMediaSourceRepository(), history, FakeLibraryRepository())
        assertEquals(listOf("a1"), vm.state.value.recent)
        vm.clearHistory()
        assertTrue(vm.state.value.recent.isEmpty())
    }
}
