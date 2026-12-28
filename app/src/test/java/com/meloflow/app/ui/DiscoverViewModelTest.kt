package com.meloflow.app.ui

import com.meloflow.app.domain.model.MediaItem
import com.meloflow.app.domain.model.MusicCatalog
import com.meloflow.app.domain.model.MusicLanguage
import com.meloflow.app.domain.model.UserPreferences
import com.meloflow.app.testing.FakeMediaSourceRepository
import com.meloflow.app.testing.FakePreferences
import com.meloflow.app.ui.discover.DiscoverResults
import com.meloflow.app.ui.discover.DiscoverViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DiscoverViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun tearDown() = Dispatchers.resetMain()

    private fun item(id: String, genre: String) =
        MediaItem(id = id, title = id, artist = "a", genreIds = listOf(genre), sourceId = "s")

    @Test
    fun genres_followMusicLanguagePreference() {
        val vm = DiscoverViewModel(FakeMediaSourceRepository(), FakePreferences(UserPreferences(musicLanguage = MusicLanguage.FOREIGN)))
        assertEquals(MusicCatalog.genresFor(MusicLanguage.FOREIGN), vm.state.value.genres)
    }

    @Test
    fun select_showsWhatTheProviderReturnsForTheGenre() {
        val source = FakeMediaSourceRepository(searchResult = Result.success(listOf(item("a", "jazz"), item("b", "rock"))))
        val vm = DiscoverViewModel(source, FakePreferences())
        vm.select(MusicCatalog.genres.first { it.id == "jazz" })
        val results = vm.state.value.results as DiscoverResults.Items
        assertEquals(listOf("a", "b"), results.items.map { it.id })
        assertEquals("jazz", vm.state.value.selectedId)
    }

    @Test
    fun failure_showsError_thenRetryRecovers() {
        val source = FakeMediaSourceRepository(searchResult = Result.failure(RuntimeException("offline")))
        val vm = DiscoverViewModel(source, FakePreferences())
        vm.select(MusicCatalog.genres.first { it.id == "jazz" })
        assertEquals(DiscoverResults.Error, vm.state.value.results)
        source.searchResult = Result.success(listOf(item("a", "jazz")))
        vm.retry()
        assertTrue(vm.state.value.results is DiscoverResults.Items)
    }
}
