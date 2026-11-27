package com.example.arabicmusicplayer

import android.app.Application
import android.content.ContentUris
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

data class LocalAudioTrack(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val fileName: String,
    val uri: android.net.Uri
)

class MusicViewModel(application: Application) : AndroidViewModel(application) {
    private val resolver = application.contentResolver
    private val player = ExoPlayer.Builder(application).build()
    private val favoriteDao = FavoritesDatabase.get(application).favoriteTrackDao()

    private val _tracks = MutableStateFlow<List<LocalAudioTrack>>(emptyList())
    val tracks: StateFlow<List<LocalAudioTrack>> = _tracks.asStateFlow()

    val favorites: StateFlow<List<LocalAudioTrack>> = favoriteDao.observeFavorites()
        .map { rows -> rows.map { it.toLocalAudioTrack() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favoriteIds: StateFlow<Set<Long>> = favoriteDao.observeFavoriteIds()
        .map { it.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private val _currentTrack = MutableStateFlow<LocalAudioTrack?>(null)
    val currentTrack: StateFlow<LocalAudioTrack?> = _currentTrack.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _isPlaying.value = isPlaying
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            updatePlaybackTime()
        }
    }

    init {
        player.addListener(playerListener)
        viewModelScope.launch {
            while (isActive) {
                updatePlaybackTime()
                delay(400)
            }
        }
    }

    fun scanAudioFiles() {
        if (_isScanning.value) return
        viewModelScope.launch {
            _isScanning.value = true
            try {
                _tracks.value = withContext(Dispatchers.IO) { queryMp3Files() }
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun toggleFavorite(track: LocalAudioTrack) {
        viewModelScope.launch(Dispatchers.IO) {
            if (favoriteDao.contains(track.id)) {
                favoriteDao.delete(track.id)
            } else {
                favoriteDao.insert(track.toFavoriteEntity())
            }
        }
    }

    private fun queryMp3Files(): List<LocalAudioTrack> {
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.MIME_TYPE
        )
        val selection = "${MediaStore.Audio.Media.MIME_TYPE} = ? OR ${MediaStore.Audio.Media.DISPLAY_NAME} LIKE ?"
        val selectionArgs = arrayOf("audio/mpeg", "%.mp3")
        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
        val result = mutableListOf<LocalAudioTrack>()

        resolver.query(collection, projection, selection, selectionArgs, sortOrder)?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val displayNameColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
            val mimeTypeColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)

            while (cursor.moveToNext()) {
                val fileName = cursor.getString(displayNameColumn).orEmpty()
                val mimeType = cursor.getString(mimeTypeColumn).orEmpty().lowercase(Locale.ROOT)
                if (mimeType != "audio/mpeg" && !fileName.endsWith(".mp3", ignoreCase = true)) continue

                val id = cursor.getLong(idColumn)
                val title = cursor.getString(titleColumn).takeUnless { it.isNullOrBlank() }
                    ?: fileName.substringBeforeLast('.', fileName)
                result += LocalAudioTrack(
                    id = id,
                    title = title,
                    artist = cursor.getString(artistColumn).orEmpty().takeUnless { it == "<unknown>" }.orEmpty(),
                    album = cursor.getString(albumColumn).orEmpty().takeUnless { it == "<unknown>" }.orEmpty(),
                    durationMs = cursor.getLong(durationColumn).coerceAtLeast(0L),
                    fileName = fileName,
                    uri = ContentUris.withAppendedId(collection, id)
                )
            }
        }
        return result
    }

    fun playTrack(track: LocalAudioTrack) {
        _currentTrack.value = track
        _positionMs.value = 0L
        _durationMs.value = track.durationMs
        val mediaItem = MediaItem.Builder().setMediaId(track.id.toString()).setUri(track.uri).build()
        player.setMediaItem(mediaItem)
        player.prepare()
        player.playWhenReady = true
    }

    fun togglePlayback() {
        if (_currentTrack.value == null) return
        if (player.isPlaying || player.playWhenReady) player.pause() else player.play()
    }

    fun playNext() = playAdjacentTrack(step = 1)

    fun playPrevious() = playAdjacentTrack(step = -1)

    private fun playAdjacentTrack(step: Int) {
        val list = _tracks.value
        if (list.isEmpty()) return
        val currentIndex = list.indexOfFirst { it.id == _currentTrack.value?.id }
        val startIndex = if (currentIndex < 0) 0 else currentIndex
        val nextIndex = (startIndex + step + list.size) % list.size
        playTrack(list[nextIndex])
    }

    fun seekTo(positionMs: Long) {
        if (_currentTrack.value != null) player.seekTo(positionMs.coerceIn(0L, _durationMs.value.coerceAtLeast(0L)))
    }

    private fun updatePlaybackTime() {
        if (_currentTrack.value == null) return
        _positionMs.value = player.currentPosition.coerceAtLeast(0L)
        _durationMs.value = player.duration.takeIf { it > 0L } ?: _currentTrack.value?.durationMs ?: 0L
    }

    override fun onCleared() {
        player.removeListener(playerListener)
        player.release()
        super.onCleared()
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(MusicViewModel::class.java)) return MusicViewModel(application) as T
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}

private fun LocalAudioTrack.toFavoriteEntity() = FavoriteTrackEntity(
    trackId = id,
    title = title,
    artist = artist,
    album = album,
    durationMs = durationMs,
    fileName = fileName,
    uriString = uri.toString()
)

private fun FavoriteTrackEntity.toLocalAudioTrack() = LocalAudioTrack(
    id = trackId,
    title = title,
    artist = artist,
    album = album,
    durationMs = durationMs,
    fileName = fileName,
    uri = android.net.Uri.parse(uriString)
)
