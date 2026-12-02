package ru.melevate.playlistmaker

import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import ru.melevate.playlistmaker.data.ItunesTracksRepository
import ru.melevate.playlistmaker.data.ItunesApi
import ru.melevate.playlistmaker.domain.NetworkClient
import ru.melevate.playlistmaker.domain.SearchError
import ru.melevate.playlistmaker.domain.TrackSearchException

class ItunesNetworkIntegrationTest {
    @Test fun retrofitEncodesQueryAndMapsServerResponse() = runTest {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setResponseCode(200).setBody("""{"results":[{"trackId":42,"trackName":"Song","artistName":"Artist","trackTimeMillis":61000,"artworkUrl100":"https://example.test/art"}]}"""))
            val client = Retrofit.Builder().baseUrl(server.url("/"))
                .addConverterFactory(GsonConverterFactory.create()).build().create(ItunesApi::class.java)
            val tracks = ItunesTracksRepository(NetworkClient(client::search)).search("rock & roll")
            val request = server.takeRequest()
            assertEquals("song", request.requestUrl?.queryParameter("entity"))
            assertEquals("rock & roll", request.requestUrl?.queryParameter("term"))
            assertEquals(42L, tracks.single().id)
            assertEquals("Song", tracks.single().title)
            assertEquals("https://example.test/art", tracks.single().artworkUrl)
        }
    }

    @Test fun serverErrorIsDistinctFromEmptyResults() = runTest {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setResponseCode(503))
            server.enqueue(MockResponse().setResponseCode(200).setBody("""{"results":[]}"""))
            val api = Retrofit.Builder().baseUrl(server.url("/"))
                .addConverterFactory(GsonConverterFactory.create()).build().create(ItunesApi::class.java)
            val repository = ItunesTracksRepository(NetworkClient(api::search))
            val failure = runCatching { repository.search("missing song") }.exceptionOrNull() as TrackSearchException
            assertEquals(SearchError.SERVER, failure.error)
            assertEquals(emptyList<Any>(), repository.search("missing song"))
        }
    }
}
