package ru.melevate.playlistmaker.data

import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import ru.melevate.playlistmaker.domain.NetworkClient
import ru.melevate.playlistmaker.domain.SearchError
import ru.melevate.playlistmaker.domain.Track
import ru.melevate.playlistmaker.domain.TrackSearchException
import ru.melevate.playlistmaker.domain.TracksRepository
import java.io.IOException

data class TrackDto(
    val trackId: Long?,
    val trackName: String?,
    val artistName: String?,
    val trackTimeMillis: Long?,
    val artworkUrl100: String?,
    val previewUrl: String? = null,
)
data class SearchResponse(val results: List<TrackDto> = emptyList())

interface ItunesApi {
    @GET("search?entity=song")
    suspend fun search(@Query("term") query: String): SearchResponse
}

private fun defaultItunesClient(): NetworkClient<SearchResponse> {
    val api = Retrofit.Builder()
        .baseUrl("https://itunes.apple.com/")
        .addConverterFactory(GsonConverterFactory.create())
        .build().create(ItunesApi::class.java)
    return NetworkClient(api::search)
}

class ItunesTracksRepository(
    private val client: NetworkClient<SearchResponse> = defaultItunesClient(),
) : TracksRepository {
    override suspend fun search(query: String): List<Track> {
        val response = try {
            client.search(query)
        } catch (failure: CancellationException) {
            throw failure
        } catch (failure: HttpException) {
            throw TrackSearchException(SearchError.SERVER, failure)
        } catch (failure: IOException) {
            throw TrackSearchException(SearchError.CONNECTION, failure)
        } catch (failure: Exception) {
            throw TrackSearchException(SearchError.UNEXPECTED, failure)
        }
        return response.results.mapNotNull { dto ->
            val id = dto.trackId ?: return@mapNotNull null
            Track(id, dto.trackName.orEmpty(), dto.artistName.orEmpty(), dto.trackTimeMillis ?: 0,
                dto.artworkUrl100.orEmpty(), dto.previewUrl.orEmpty())
        }.distinctBy { it.id }
    }
}
