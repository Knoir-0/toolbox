package dev.knoir.toolbox.ui.tools

import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class MusicPlayerEngineTest {

  @Test
  fun defaultSampleTracks_populateArtistsAlbumsSongsAndGenres() {
    val tracks = MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS
    assertTrue(tracks.size >= 8)

    val artists = MusicPlayerEngine.buildArtists(tracks)
    val albums = MusicPlayerEngine.buildAlbums(tracks)
    val genres = MusicPlayerEngine.buildGenres(tracks)

    assertTrue(artists.isNotEmpty())
    assertTrue(albums.isNotEmpty())
    assertTrue(genres.isNotEmpty())

    // Aurora Synth has 2 albums (Midnight Odyssey & Solaris Grid) and 3 songs
    val aurora = artists.find { it.name == "Aurora Synth" }
    assertNotNull(aurora)
    assertEquals(2, aurora!!.albumCount)
    assertEquals(3, aurora.songCount)
    assertEquals("2 albums • 3 songs", aurora.summaryText)

    // Midnight Odyssey has 2 tracks
    val odyssey = albums.find { it.name == "Midnight Odyssey" }
    assertNotNull(odyssey)
    assertEquals("Aurora Synth", odyssey!!.artist)
    assertEquals(2, odyssey.songCount)
    assertEquals("Aurora Synth • 2 songs", odyssey.summaryText)

    // Jazz genre has 2 tracks and 1 artist
    val jazz = genres.find { it.name == "Jazz" }
    assertNotNull(jazz)
    assertEquals(2, jazz!!.songCount)
    assertEquals(1, jazz.artistCount)
    assertEquals("2 songs • 1 artist", jazz.summaryText)
  }

  @Test
  fun viewModeAndLibraryTab_parseAndToggleCorrectly() {
    assertEquals(MusicViewMode.LIST, MusicViewMode.DEFAULT)
    assertEquals(MusicViewMode.CARD, MusicViewMode.LIST.toggle())
    assertEquals(MusicViewMode.LIST, MusicViewMode.CARD.toggle())
    assertEquals(MusicViewMode.CARD, MusicViewMode.fromNameOrDefault("card"))
    assertEquals(MusicViewMode.LIST, MusicViewMode.fromNameOrDefault("invalid"))

    assertEquals(MusicLibraryTab.HOME, MusicLibraryTab.DEFAULT)
    assertEquals(MusicLibraryTab.HOME, MusicLibraryTab.fromNameOrDefault("HOME"))
    assertEquals(MusicLibraryTab.ARTISTS, MusicLibraryTab.fromNameOrDefault("ARTISTS"))
    assertEquals(MusicLibraryTab.ALBUMS, MusicLibraryTab.fromNameOrDefault("albums"))
    assertEquals(MusicLibraryTab.SONGS, MusicLibraryTab.fromNameOrDefault("SONGS"))
    assertEquals(MusicLibraryTab.GENRES, MusicLibraryTab.fromNameOrDefault("genres"))
    assertEquals(MusicLibraryTab.PLAYLISTS, MusicLibraryTab.fromNameOrDefault("playlists"))

    // Section tab order parsing, serialization, and reordering (HOME is fixed at the front of the pill list;
    // default order: Home, Playlists, Songs, Albums, Artists, Genres)
    assertEquals(
      listOf(
        MusicLibraryTab.HOME,
        MusicLibraryTab.PLAYLISTS,
        MusicLibraryTab.SONGS,
        MusicLibraryTab.ALBUMS,
        MusicLibraryTab.ARTISTS,
        MusicLibraryTab.GENRES,
      ),
      MusicPlayerEngine.parseTabOrder(null),
    )
    assertEquals(MusicLibraryTab.entries.toList(), MusicPlayerEngine.parseTabOrder(null))
    assertEquals(MusicLibraryTab.HOME, MusicPlayerEngine.parseTabOrder(null).first())
    assertEquals(
      MusicLibraryTab.HOME,
      MusicPlayerEngine.parseTabOrder("ARTISTS|ALBUMS|SONGS|GENRES|PLAYLISTS").first(),
    )
    assertEquals(
      MusicLibraryTab.HOME,
      MusicPlayerEngine.parseTabOrder("SONGS|HOME|PLAYLISTS|ALBUMS|ARTISTS|GENRES").first(),
    )
    // Attempting to move HOME (index 0) leaves the tab order unchanged
    assertEquals(
      MusicLibraryTab.entries.toList(),
      MusicPlayerEngine.reorderTabs(
        tabs = MusicLibraryTab.entries.toList(),
        fromIndex = 0,
        toIndex = 3,
      ),
    )
    // Moving SONGS (index 2) to the front (index 0) places it at index 1 right after HOME
    val reordered = MusicPlayerEngine.reorderTabs(
      tabs = MusicLibraryTab.entries.toList(),
      fromIndex = 2, // SONGS
      toIndex = 0,
    )
    assertEquals(
      listOf(
        MusicLibraryTab.HOME,
        MusicLibraryTab.SONGS,
        MusicLibraryTab.PLAYLISTS,
        MusicLibraryTab.ALBUMS,
        MusicLibraryTab.ARTISTS,
        MusicLibraryTab.GENRES,
      ),
      reordered,
    )
    val serializedOrder = MusicPlayerEngine.serializeTabOrder(reordered)
    assertEquals(reordered, MusicPlayerEngine.parseTabOrder(serializedOrder))
  }

  @Test
  fun playlists_buildFilterSerializeAndDeserializeCorrectly() {
    val tracks = MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS
    val entries = listOf(
      SavedPlaylistEntry(
        id = "playlist_a",
        name = "Neon Night Drive",
        trackIds = listOf("sample_neon_horizon", "sample_starlight_drive", "sample_cybernetic_pulse", "sample_crimson_velocity"),
        createdAtMs = 1_700_000_000_000L,
      ),
      SavedPlaylistEntry(
        id = "playlist_b",
        name = "Chill & Focus",
        trackIds = listOf("sample_autumn_coffee", "sample_blue_note_stroll"),
        createdAtMs = 1_700_000_100_000L,
      ),
    )
    val playlists = MusicPlayerEngine.buildPlaylists(entries, tracks)

    assertEquals(2, playlists.size)
    assertEquals("Neon Night Drive", playlists.first().name)
    assertEquals(4, playlists.first().songCount)

    val filtered = MusicPlayerEngine.filterPlaylists(playlists, "Chill")
    assertEquals(1, filtered.size)
    assertEquals("Chill & Focus", filtered.first().name)

    val serialized = MusicPlayerEngine.serializePlaylists(entries)
    val deserialized = MusicPlayerEngine.deserializePlaylists(serialized)
    assertEquals(entries, deserialized)
  }

  @Test
  fun favoritesPlaylist_isAlwaysBuiltAndFollowsFavoriteIds() {
    val tracks = MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS
    val empty = MusicPlayerEngine.buildFavoritesPlaylist(emptySet(), tracks)
    assertEquals(MusicPlayerEngine.FAVORITES_PLAYLIST_NAME, empty.name)
    assertEquals(0, empty.songCount)
    assertTrue(empty.isFavorites)

    val favs = MusicPlayerEngine.buildFavoritesPlaylist(setOf(tracks[1].id, tracks[0].id), tracks)
    assertEquals(listOf(tracks[0].id, tracks[1].id), favs.tracks.map { it.id })

    assertTrue(MusicPlayerEngine.buildFavoritesPlaylist(emptySet(), emptyList()).tracks.isEmpty())
  }

  @Test
  fun mostPlayedPlaylist_andPlayStats_recordSerializeAndSortByCombinedPlaysAndPlaytime() {
    val tracks = MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS
    val trackA = tracks[0] // Neon Horizon
    val trackB = tracks[1] // Starlight Drive
    val trackC = tracks[2] // Cybernetic Pulse

    var stats = emptyMap<String, TrackPlayStats>()
    // Track B played 3 times with 30s total listen time => score = 3 * 60_000 + 30_000 = 210_000
    stats = MusicPlayerEngine.recordPlayStat(stats, trackB.id, incrementPlayCount = true, addedPlayTimeMs = 10_000L, timestampMs = 100L)
    stats = MusicPlayerEngine.recordPlayStat(stats, trackB.id, incrementPlayCount = true, addedPlayTimeMs = 10_000L, timestampMs = 200L)
    stats = MusicPlayerEngine.recordPlayStat(stats, trackB.id, incrementPlayCount = true, addedPlayTimeMs = 10_000L, timestampMs = 300L)

    // Track C played 1 time but listened for 4 minutes (240_000 ms) => score = 1 * 60_000 + 240_000 = 300_000
    stats = MusicPlayerEngine.recordPlayStat(stats, trackC.id, incrementPlayCount = true, addedPlayTimeMs = 240_000L, timestampMs = 400L)

    // Track A played 1 time for 5s => score = 65_000
    stats = MusicPlayerEngine.recordPlayStat(stats, trackA.id, incrementPlayCount = true, addedPlayTimeMs = 5_000L, timestampMs = 500L)

    val mostPlayed = MusicPlayerEngine.buildMostPlayedPlaylist(stats, tracks)
    assertEquals(MusicPlayerEngine.MOST_PLAYED_PLAYLIST_NAME, mostPlayed.name)
    assertTrue(mostPlayed.isMostPlayed)
    assertTrue(mostPlayed.isBuiltIn)
    assertEquals(tracks.size, mostPlayed.songCount)
    assertEquals(listOf(trackC.id, trackB.id, trackA.id), mostPlayed.tracks.take(3).map { it.id })

    // Sort order MOST_PLAYED produces the same ranking
    val sortedByMostPlayed = MusicPlayerEngine.sortTracks(tracks, MusicSortOrder.MOST_PLAYED, stats)
    assertEquals(mostPlayed.tracks.map { it.id }, sortedByMostPlayed.map { it.id })

    // Built-in Recently Played playlist sorts by lastPlayedAtMs descending (trackA @ 500 > trackC @ 400 > trackB @ 300)
    val recentlyPlayed = MusicPlayerEngine.buildRecentlyPlayedPlaylist(stats, tracks)
    assertEquals(MusicPlayerEngine.RECENTLY_PLAYED_PLAYLIST_NAME, recentlyPlayed.name)
    assertTrue(recentlyPlayed.isRecentlyPlayed)
    assertTrue(recentlyPlayed.isBuiltIn)
    assertEquals(tracks.size, recentlyPlayed.songCount)
    assertEquals(listOf(trackA.id, trackC.id, trackB.id), recentlyPlayed.tracks.take(3).map { it.id })

    // Sort order RECENTLY_PLAYED produces the same ranking
    val sortedByRecentlyPlayed = MusicPlayerEngine.sortTracks(tracks, MusicSortOrder.RECENTLY_PLAYED, stats)
    assertEquals(recentlyPlayed.tracks.map { it.id }, sortedByRecentlyPlayed.map { it.id })

    // lastPlayedFormatted returns "Never" for unplayed stats and formatted date for played tracks
    assertEquals("Never", TrackPlayStats().lastPlayedFormatted)
    assertNotEquals("Never", stats.getValue(trackA.id).lastPlayedFormatted)

    // Light recency weight in Most Played: nudges a recently played track ahead of a nearly-tied older track,
    // without overpowering a track that has an additional play.
    val equalDurationTracks = listOf(
      trackA.copy(durationMs = 180_000L),
      trackB.copy(durationMs = 180_000L),
      trackC.copy(durationMs = 180_000L),
    )
    var recencyStats = emptyMap<String, TrackPlayStats>()
    val olderPlayedAt = 1_700_000_000_000L
    val recentPlayedAt = olderPlayedAt + 7 * 24 * 60 * 60_000L // 1 week later
    recencyStats = MusicPlayerEngine.recordPlayStat(
      current = recencyStats,
      trackId = trackA.id,
      incrementPlayCount = true,
      addedPlayTimeMs = 12_000L,
      timestampMs = olderPlayedAt,
    )
    recencyStats = MusicPlayerEngine.recordPlayStat(
      current = recencyStats,
      trackId = trackB.id,
      incrementPlayCount = true,
      addedPlayTimeMs = 10_000L,
      timestampMs = recentPlayedAt,
    )
    recencyStats = MusicPlayerEngine.recordPlayStat(
      current = recencyStats,
      trackId = trackC.id,
      incrementPlayCount = true,
      addedPlayTimeMs = 10_000L,
      timestampMs = olderPlayedAt,
    )
    recencyStats = MusicPlayerEngine.recordPlayStat(
      current = recencyStats,
      trackId = trackC.id,
      incrementPlayCount = true,
      addedPlayTimeMs = 10_000L,
      timestampMs = olderPlayedAt + 1_000L,
    )
    val weightedMostPlayed = MusicPlayerEngine.buildMostPlayedPlaylist(
      playStats = recencyStats,
      allTracks = equalDurationTracks,
    )
    // trackC (2 plays) > trackB (1 play, very recent) > trackA (1 play, 1 week older)
    assertEquals(listOf(trackC.id, trackB.id, trackA.id), weightedMostPlayed.tracks.map { it.id })

    // Serialization & deserialization round-trip
    val raw = MusicPlayerEngine.serializePlayStats(stats)
    val restored = MusicPlayerEngine.deserializePlayStats(raw)
    assertEquals(stats, restored)
  }

  @Test
  fun resolveTrackPalette_producesDistinctBackgroundColorsFollowingAlbumArt() {
    val synthTrack = MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS.first { it.genre == "Synthwave" }
    val jazzTrack = MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS.first { it.genre == "Jazz" }
    val rockTrack = MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS.first { it.genre == "Rock" }

    val synthPalette = MusicPlayerEngine.resolveTrackPalette(synthTrack)
    val jazzPalette = MusicPlayerEngine.resolveTrackPalette(jazzTrack)
    val rockPalette = MusicPlayerEngine.resolveTrackPalette(rockTrack)

    assertEquals("#00B4D8", synthPalette.dominantHex)
    assertEquals("#D97706", jazzPalette.dominantHex)
    assertEquals("#DC2626", rockPalette.dominantHex)

    assertNotEquals(synthPalette.dominantColor, jazzPalette.dominantColor)
    assertNotEquals(jazzPalette.dominantColor, rockPalette.dominantColor)
    assertNotEquals(synthPalette.deepBackgroundColor, jazzPalette.deepBackgroundColor)
    assertNotEquals(synthPalette.darkSurfaceColor, rockPalette.darkSurfaceColor)
  }

  @Test
  fun filterAndSort_filtersAcrossArtistsAlbumsSongsAndGenres() {
    val tracks = MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS
    val artists = MusicPlayerEngine.buildArtists(tracks)
    val albums = MusicPlayerEngine.buildAlbums(tracks)
    val genres = MusicPlayerEngine.buildGenres(tracks)

    assertEquals(2, MusicPlayerEngine.filterTracks(tracks, "Velvet").size)
    assertEquals(1, MusicPlayerEngine.filterArtists(artists, "Sierra").size)
    assertEquals(1, MusicPlayerEngine.filterAlbums(albums, "Nocturnes").size)
    assertEquals(1, MusicPlayerEngine.filterGenres(genres, "Synthwave").size)

    val sortedAsc = MusicPlayerEngine.sortTracks(tracks, MusicSortOrder.TITLE_ASC)
    val sortedDesc = MusicPlayerEngine.sortTracks(tracks, MusicSortOrder.TITLE_DESC)
    assertEquals(sortedAsc.first().id, sortedDesc.last().id)

    val sortedLongest = MusicPlayerEngine.sortTracks(tracks, MusicSortOrder.DURATION_DESC)
    assertTrue(sortedLongest.first().durationMs >= sortedLongest.last().durationMs)

    assertEquals(MusicSortOrder.RANDOM, MusicSortOrder.fromNameOrDefault("RANDOM"))
    assertEquals("Random", MusicSortOrder.RANDOM.displayName)
    val sortedRandom = MusicPlayerEngine.sortTracks(tracks, MusicSortOrder.RANDOM, randomSeed = 42L)
    assertEquals(tracks.size, sortedRandom.size)
    assertEquals(tracks.map { it.id }.toSet(), sortedRandom.map { it.id }.toSet())
    assertNotEquals(tracks.map { it.id }, sortedRandom.map { it.id })

    val homeMixes = MusicPlayerEngine.generateHomePlaylists(tracks)
    assertEquals(HOME_PLAYLIST_COUNT, homeMixes.size)
    val shuffledMixesA = MusicPlayerEngine.sortPlaylists(homeMixes, MusicSortOrder.RANDOM, randomSeed = 42L)
    val shuffledMixesARepeat = MusicPlayerEngine.sortPlaylists(homeMixes, MusicSortOrder.RANDOM, randomSeed = 42L)
    val shuffledMixesB = MusicPlayerEngine.sortPlaylists(homeMixes, MusicSortOrder.RANDOM, randomSeed = 99L)
    assertEquals(homeMixes.map { it.id }.toSet(), shuffledMixesA.map { it.id }.toSet())
    assertEquals(shuffledMixesA.map { it.id }, shuffledMixesARepeat.map { it.id })
    assertNotEquals(homeMixes.map { it.id }, shuffledMixesA.map { it.id })
    assertNotEquals(shuffledMixesA.map { it.id }, shuffledMixesB.map { it.id })
  }

  @Test
  fun queueNavigation_respectsRepeatAndShuffleAndPreviousThreshold() {
    // Repeat OFF at end of queue returns null when track finishes naturally, wraps on user click
    assertNull(
      MusicPlayerEngine.resolveNextTrackIndex(
        currentIndex = 4,
        queueSize = 5,
        repeatMode = MusicRepeatMode.OFF,
        shuffleEnabled = false,
        userInitiated = false,
      )
    )
    assertEquals(
      0,
      MusicPlayerEngine.resolveNextTrackIndex(
        currentIndex = 4,
        queueSize = 5,
        repeatMode = MusicRepeatMode.OFF,
        shuffleEnabled = false,
        userInitiated = true,
      )
    )

    // Repeat ONE stays on current track when track finishes naturally
    assertEquals(
      2,
      MusicPlayerEngine.resolveNextTrackIndex(
        currentIndex = 2,
        queueSize = 5,
        repeatMode = MusicRepeatMode.REPEAT_ONE,
        shuffleEnabled = false,
        userInitiated = false,
      )
    )

    // Previous restarts track when > 3 seconds into playback, steps back when <= 3 seconds
    assertEquals(
      2,
      MusicPlayerEngine.resolvePreviousTrackIndex(
        currentIndex = 2,
        queueSize = 5,
        currentPositionMs = 4_500L,
      )
    )
    assertEquals(
      1,
      MusicPlayerEngine.resolvePreviousTrackIndex(
        currentIndex = 2,
        queueSize = 5,
        currentPositionMs = 1_200L,
      )
    )

    // Reordering queue items updates track positions and keeps currentQueueIndex pointed at the active track
    val sampleQueue = MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS.take(4)
    val activeTrackId = sampleQueue[1].id
    val (reordered1, newCur1) = MusicPlayerEngine.reorderQueue(
      queue = sampleQueue,
      fromIndex = 1,
      toIndex = 3,
      currentQueueIndex = 1,
    )
    assertEquals(3, newCur1)
    assertEquals(activeTrackId, reordered1[newCur1].id)

    val (reordered2, newCur2) = MusicPlayerEngine.reorderQueue(
      queue = sampleQueue,
      fromIndex = 0,
      toIndex = 2,
      currentQueueIndex = 1,
    )
    assertEquals(0, newCur2)
    assertEquals(activeTrackId, reordered2[newCur2].id)
  }

  @Test
  fun ensurePlayableSampleWavFile_andScanMusicDirectories_workEndToEnd() {
    val tempDir = Files.createTempDirectory("music_engine_test").toFile()
    try {
      val sample = MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS.first()
      val wavFile = MusicPlayerEngine.ensurePlayableSampleWavFile(tempDir, sample)
      assertTrue(wavFile.exists())
      assertTrue(wavFile.length() > 44L)
      assertTrue(MusicPlayerEngine.isMusicFile(wavFile))

      val customFile = File(tempDir, "Daft Punk - Digital Love.wav")
      wavFile.copyTo(customFile, overwrite = true)

      val scanned = MusicPlayerEngine.scanMusicDirectories(
        directories = listOf(tempDir),
        inspectMetadataRetriever = false,
      )
      val parsedCustom = scanned.find { it.file?.name == "Daft Punk - Digital Love.wav" }
      assertNotNull(parsedCustom)
      assertEquals("Daft Punk", parsedCustom!!.artist)
      assertEquals("Digital Love", parsedCustom.title)

      // Default library loading scans Music, Audio, Recordings, and Download (plus plural Downloads folder)
      assertEquals(
        listOf("Music", "Audio", "Recordings", "Download"),
        DEFAULT_MUSIC_FOLDER_NAMES,
      )
      val musicDir = File(tempDir, "Music").apply { mkdirs() }
      val audioDir = File(tempDir, "Audio").apply { mkdirs() }
      val audioSubDir = File(audioDir, "Subfolder").apply { mkdirs() }
      val recordingsDir = File(tempDir, "Recordings").apply { mkdirs() }
      val recordingsSubDir = File(recordingsDir, "Meetings").apply { mkdirs() }
      val downloadsDir = File(tempDir, "Download").apply { mkdirs() }
      val ignoredDir = File(tempDir, "Documents").apply { mkdirs() }
      wavFile.copyTo(File(musicDir, "MusicSong.wav"), overwrite = true)
      wavFile.copyTo(File(audioDir, "Artist One - AudioRecording.wav"), overwrite = true)
      wavFile.copyTo(File(audioSubDir, "Artist Two - NestedAudioClip.wav"), overwrite = true)
      wavFile.copyTo(File(recordingsDir, "Speaker A - VoiceNote1.wav"), overwrite = true)
      wavFile.copyTo(File(recordingsSubDir, "Speaker B - VoiceNote2.wav"), overwrite = true)
      wavFile.copyTo(File(downloadsDir, "DownloadedClip.wav"), overwrite = true)
      wavFile.copyTo(File(ignoredDir, "IgnoredDocAudio.wav"), overwrite = true)

      val libraryTracks = MusicPlayerEngine.loadLibraryTracks(
        rootDirectory = tempDir,
        initialDirectory = null,
        includeSamples = false,
        inspectMetadataRetriever = false,
        hasFullFilesPermission = true,
      )
      assertEquals(6, libraryTracks.size)
      assertEquals(
        setOf("MusicSong", "AudioRecording", "NestedAudioClip", "VoiceNote1", "VoiceNote2", "DownloadedClip"),
        libraryTracks.map { it.title }.toSet(),
      )

      // When hasFullFilesPermission is false (scoped storage only), /Download is hidden/excluded
      val scopedOnlyTracks = MusicPlayerEngine.loadLibraryTracks(
        rootDirectory = tempDir,
        initialDirectory = null,
        includeSamples = false,
        inspectMetadataRetriever = false,
        hasFullFilesPermission = false,
      )
      assertEquals(5, scopedOnlyTracks.size)
      assertEquals(
        setOf("MusicSong", "AudioRecording", "NestedAudioClip", "VoiceNote1", "VoiceNote2"),
        scopedOnlyTracks.map { it.title }.toSet(),
      )

      // Audio and Recordings folders (including nested subfolders and mixed artists) are each treated as a single album
      val audioTracks = libraryTracks.filter { it.title in setOf("AudioRecording", "NestedAudioClip") }
      assertEquals(2, audioTracks.size)
      assertTrue(audioTracks.all { it.album == "Audio" })

      val recordingTracks = libraryTracks.filter { it.title in setOf("VoiceNote1", "VoiceNote2") }
      assertEquals(2, recordingTracks.size)
      assertTrue(recordingTracks.all { it.album == "Recordings" })

      val builtAlbums = MusicPlayerEngine.buildAlbums(libraryTracks)
      val audioAlbums = builtAlbums.filter { it.name == "Audio" }
      val recordingAlbums = builtAlbums.filter { it.name == "Recordings" }
      assertEquals(1, audioAlbums.size)
      assertEquals(2, audioAlbums.single().tracks.size)
      assertEquals("Various Artists", audioAlbums.single().artist)
      assertTrue(MusicPlayerEngine.matchesAlbumKey(audioAlbums.single(), "Audio|Artist One"))
      assertTrue(MusicPlayerEngine.matchesAlbumKey(audioAlbums.single(), "Audio|Various Artists"))

      assertEquals(1, recordingAlbums.size)
      assertEquals(2, recordingAlbums.single().tracks.size)
      assertEquals("Various Artists", recordingAlbums.single().artist)
      assertTrue(MusicPlayerEngine.matchesAlbumKey(recordingAlbums.single(), "Recordings|Speaker A"))
      assertTrue(MusicPlayerEngine.matchesAlbumKey(recordingAlbums.single(), "Recordings|Various Artists"))
    } finally {
      tempDir.deleteRecursively()
    }
  }

  @Test
  fun deferredAlbumArt_andMetadataAndLibraryCaching_workInBackground() = runBlocking {
    val tempDir = Files.createTempDirectory("music_cache_test").toFile()
    try {
      MusicPlayerEngine.clearArtworkCache()
      MusicPlayerEngine.clearTrackMetadataCache()
      MusicPlayerEngine.configureDiskCache(tempDir)

      val albumDir = File(tempDir, "Music/Discovery").apply { mkdirs() }
      val sample = MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS.first()
      val baseWav = MusicPlayerEngine.ensurePlayableSampleWavFile(tempDir, sample)

      val trackFile1 = File(albumDir, "Daft Punk - One More Time.wav")
      val trackFile2 = File(albumDir, "Daft Punk - Aerodynamic.wav")
      baseWav.copyTo(trackFile1, overwrite = true)
      baseWav.copyTo(trackFile2, overwrite = true)

      assertNull(MusicPlayerEngine.getCachedTrackMetadata(trackFile1))
      assertNull(MusicPlayerEngine.getCachedLibraryTracks(rootDirectory = tempDir, initialDirectory = albumDir, includeSamples = false))

      // Deferred scan populates track metadata & library caches without decoding bitmaps synchronously
      val loaded = MusicPlayerEngine.loadLibraryTracksAsync(
        rootDirectory = tempDir,
        initialDirectory = albumDir,
        includeSamples = false,
        inspectMetadataRetriever = true,
        deferAlbumArt = true,
      )
      assertEquals(2, loaded.size)
      assertNotNull(MusicPlayerEngine.getCachedTrackMetadata(trackFile1))
      assertNotNull(MusicPlayerEngine.getCachedLibraryTracks(rootDirectory = tempDir, initialDirectory = albumDir, includeSamples = false))

      // Both tracks in the same album share a single album art identity key and have not decoded bitmaps yet
      val t1 = loaded[0]
      val t2 = loaded[1]
      assertEquals(MusicPlayerEngine.albumArtIdentityKey(t1), MusicPlayerEngine.albumArtIdentityKey(t2))
      assertNull(MusicPlayerEngine.getCachedAlbumArtBitmap(t1, 240))
    } finally {
      MusicPlayerEngine.configureDiskCache(null)
      MusicPlayerEngine.clearArtworkCache()
      MusicPlayerEngine.clearTrackMetadataCache()
      tempDir.deleteRecursively()
    }
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  @Test
  fun playbackSession_continuesPlayingAndAdvancesQueueInBackground() = runTest {
    val testDispatcher = StandardTestDispatcher(testScheduler)
    val sampleTracks = listOf(
      MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS[0].copy(durationMs = 2_000L),
      MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS[1].copy(durationMs = 2_000L),
    )
    val session = MusicPlaybackSession(
      context = null,
      initialTracks = sampleTracks,
      isInspection = false,
      coroutineContext = testDispatcher,
    )
    try {
      assertFalse(session.isPlaying)
      assertNull(session.currentTrack)

      // Start playing first track
      session.playTrackInContext(sampleTracks[0], sampleTracks)
      assertTrue(session.isPlaying)
      assertEquals(sampleTracks[0].id, session.currentTrack?.id)
      assertEquals(0, session.currentQueueIndex)
      assertEquals(0L, session.currentPositionMs)
      assertEquals(1, session.playStats[sampleTracks[0].id]?.playCount)

      // Advance time in background (simulating switching away from Music tool)
      advanceTimeBy(1_000L)
      assertTrue(session.isPlaying)
      assertTrue(session.currentPositionMs > 0L)
      assertTrue((session.playStats[sampleTracks[0].id]?.totalPlayTimeMs ?: 0L) >= 800L)

      // Advance past the end of track 0 -> automatically steps to track 1 in background and keeps playing
      advanceTimeBy(1_500L)
      assertTrue(session.isPlaying)
      assertEquals(1, session.currentQueueIndex)
      assertEquals(sampleTracks[1].id, session.currentTrack?.id)
      assertEquals(1, session.playStats[sampleTracks[1].id]?.playCount)
    } finally {
      session.release()
    }
  }

  @Test
  fun resolveFocusedSectionAndQueueIndices_locatesCurrentlyPlayingTrackAcrossSectionsAndQueue() {
    val tracks = MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS
    val sortedTracks = MusicPlayerEngine.sortTracks(tracks, MusicSortOrder.TITLE_ASC)
    val artists = MusicPlayerEngine.buildArtists(tracks)
    val albums = MusicPlayerEngine.buildAlbums(tracks)
    val genres = MusicPlayerEngine.buildGenres(tracks)

    val activeTrack = tracks.first { it.id == "sample_autumn_coffee" } // "Autumn Leaves & Coffee" by Velvet Trio

    val artistIndex = MusicPlayerEngine.resolveFocusedArtistIndex(
      artists = artists,
      currentTrack = activeTrack,
      currentArtistName = activeTrack.artist,
    )
    assertTrue(artistIndex >= 0)
    assertEquals("Velvet Trio", artists[artistIndex].name)

    val albumIndex = MusicPlayerEngine.resolveFocusedAlbumIndex(
      albums = albums,
      currentTrack = activeTrack,
      currentAlbumName = activeTrack.album,
      currentArtistName = activeTrack.artist,
    )
    assertTrue(albumIndex >= 0)
    assertEquals("Late Night Sessions", albums[albumIndex].name)

    val genreIndex = MusicPlayerEngine.resolveFocusedGenreIndex(
      genres = genres,
      currentTrack = activeTrack,
      currentGenreName = activeTrack.genre,
    )
    assertTrue(genreIndex >= 0)
    assertEquals("Jazz", genres[genreIndex].name)

    val songIndex = MusicPlayerEngine.resolveFocusedTrackIndex(
      tracks = sortedTracks,
      currentTrackId = activeTrack.id,
    )
    assertEquals(sortedTracks.indexOfFirst { it.id == activeTrack.id }, songIndex)
    assertEquals("sample_autumn_coffee", sortedTracks[songIndex].id)

    val favoritesPlaylist = MusicPlayerEngine.buildFavoritesPlaylist(setOf(activeTrack.id), tracks)
    val mostPlayedPlaylist = MusicPlayerEngine.buildMostPlayedPlaylist(emptyMap(), tracks)
    val userPlaylists = MusicPlayerEngine.buildPlaylists(
      entries = listOf(
        SavedPlaylistEntry(
          id = "custom_late_night",
          name = "Late Night",
          trackIds = listOf(activeTrack.id),
          createdAtMs = 1_700_000_000_000L,
        )
      ),
      allTracks = tracks,
    )
    val playlists = listOf(favoritesPlaylist, mostPlayedPlaylist) + userPlaylists

    // User playlist containing the track is prioritized over built-in playlists
    val playlistIndex = MusicPlayerEngine.resolveFocusedPlaylistIndex(
      playlists = playlists,
      currentTrackId = activeTrack.id,
    )
    assertEquals("custom_late_night", playlists[playlistIndex].id)

    // Queue focus resolves the active queue index and falls back to matching track ID if index is out of bounds
    val expectedQueueIdx = tracks.indexOfFirst { it.id == activeTrack.id }
    val queueIndex = MusicPlayerEngine.resolveFocusedQueueIndex(
      queue = tracks,
      currentQueueIndex = expectedQueueIdx,
      currentTrackId = activeTrack.id,
    )
    assertEquals(expectedQueueIdx, queueIndex)
    assertEquals(
      expectedQueueIdx,
      MusicPlayerEngine.resolveFocusedQueueIndex(
        queue = tracks,
        currentQueueIndex = -1,
        currentTrackId = activeTrack.id,
      )
    )
  }

  @Test
  fun playStats_calculatedFullPlaysAndSkips_integrateIntoMostPlayedSortWithLightSkipTieBreaker() {
    val shortTrack = MusicTrack(
      id = "short_track",
      title = "Short Anthem",
      artist = "Artist A",
      album = "Album A",
      genre = "Indie",
      durationMs = 30_000L, // 30s duration
    )
    val longTrack = MusicTrack(
      id = "long_track",
      title = "Long Epic",
      artist = "Artist B",
      album = "Album B",
      genre = "Indie",
      durationMs = 120_000L, // 2m duration
    )
    val tieTrackLowSkips = MusicTrack(
      id = "tie_low_skips",
      title = "Zebra Song",
      artist = "Artist C",
      album = "Album C",
      genre = "Indie",
      durationMs = 60_000L,
    )
    val tieTrackHighSkips = MusicTrack(
      id = "tie_high_skips",
      title = "Alpha Song",
      artist = "Artist C",
      album = "Album C",
      genre = "Indie",
      durationMs = 60_000L,
    )

    var stats = emptyMap<String, TrackPlayStats>()

    // Both shortTrack and longTrack have 2 plays and 60,000ms listen time:
    // shortTrack completed 2.0 full plays (60_000 / 30_000), while longTrack completed 0.5 full plays (60_000 / 120_000).
    stats = MusicPlayerEngine.recordPlayStat(
      current = stats,
      trackId = shortTrack.id,
      incrementPlayCount = true,
      addedPlayTimeMs = 30_000L,
      timestampMs = 100L,
    )
    stats = MusicPlayerEngine.recordPlayStat(
      current = stats,
      trackId = shortTrack.id,
      incrementPlayCount = true,
      addedPlayTimeMs = 30_000L,
      timestampMs = 200L,
    )

    stats = MusicPlayerEngine.recordPlayStat(
      current = stats,
      trackId = longTrack.id,
      incrementPlayCount = true,
      addedPlayTimeMs = 30_000L,
      timestampMs = 100L,
    )
    stats = MusicPlayerEngine.recordPlayStat(
      current = stats,
      trackId = longTrack.id,
      incrementPlayCount = true,
      addedPlayTimeMs = 30_000L,
      timestampMs = 200L,
    )

    val shortStat = stats.getValue(shortTrack.id)
    val longStat = stats.getValue(longTrack.id)
    assertEquals(2.0, shortStat.calculatedFullPlays(shortTrack.durationMs), 0.001)
    assertEquals("2", shortStat.formattedFullPlays(shortTrack.durationMs))
    assertEquals(0.5, longStat.calculatedFullPlays(longTrack.durationMs), 0.001)
    assertEquals("0.5", longStat.formattedFullPlays(longTrack.durationMs))

    // Even if shortTrack has several skips, its higher calculated full plays (2.0 vs 0.5) dominates
    repeat(3) {
      stats = MusicPlayerEngine.recordPlayStat(
        current = stats,
        trackId = shortTrack.id,
        incrementSkipCount = true,
        timestampMs = 250L,
      )
    }
    assertEquals(3, stats.getValue(shortTrack.id).skipCount)

    // Two tied tracks with identical play count (1), playtime (30_000ms), and duration (60_000ms => 0.5 full plays),
    // except tieTrackHighSkips was skipped twice and tieTrackLowSkips was skipped once.
    stats = MusicPlayerEngine.recordPlayStat(
      current = stats,
      trackId = tieTrackLowSkips.id,
      incrementPlayCount = true,
      addedPlayTimeMs = 30_000L,
      incrementSkipCount = true,
      timestampMs = 300L,
    )
    stats = MusicPlayerEngine.recordPlayStat(
      current = stats,
      trackId = tieTrackHighSkips.id,
      incrementPlayCount = true,
      addedPlayTimeMs = 30_000L,
      incrementSkipCount = true,
      timestampMs = 300L,
    )
    stats = MusicPlayerEngine.recordPlayStat(
      current = stats,
      trackId = tieTrackHighSkips.id,
      incrementSkipCount = true,
      timestampMs = 300L,
    )

    val mostPlayed = MusicPlayerEngine.buildMostPlayedPlaylist(
      playStats = stats,
      allTracks = listOf(longTrack, tieTrackHighSkips, shortTrack, tieTrackLowSkips),
    )
    // Order: shortTrack (2 full plays) > longTrack (2 plays, 0.5 full plays) > tieTrackLowSkips (1 skip) > tieTrackHighSkips (2 skips)
    assertEquals(
      listOf(shortTrack.id, longTrack.id, tieTrackLowSkips.id, tieTrackHighSkips.id),
      mostPlayed.tracks.map { it.id },
    )

    // Serialization preserves skipCount and remains backward-compatible with 4-column legacy format
    val serialized = MusicPlayerEngine.serializePlayStats(stats)
    val deserialized = MusicPlayerEngine.deserializePlayStats(serialized)
    assertEquals(stats, deserialized)

    val legacyLine = "legacy_id\t2\t45000\t1700000000"
    val legacyRestored = MusicPlayerEngine.deserializePlayStats(legacyLine)
    assertEquals(0, legacyRestored.getValue("legacy_id").skipCount)
    assertEquals(2, legacyRestored.getValue("legacy_id").playCount)
  }

  @Test
  fun isSkipEligible_respectsMinimumPlaybackAndCompletionThresholds() {
    // Standard track (>= 3s): requires >= 3s and < 95%
    assertFalse(MusicPlayerEngine.isSkipEligible(currentPositionMs = 0L, trackDurationMs = 180_000L))
    assertFalse(MusicPlayerEngine.isSkipEligible(currentPositionMs = 2_999L, trackDurationMs = 180_000L))
    assertTrue(MusicPlayerEngine.isSkipEligible(currentPositionMs = 3_000L, trackDurationMs = 180_000L))
    assertTrue(MusicPlayerEngine.isSkipEligible(currentPositionMs = 170_999L, trackDurationMs = 180_000L))
    assertFalse(MusicPlayerEngine.isSkipEligible(currentPositionMs = 171_000L, trackDurationMs = 180_000L))

    // Short track (< 3s): requires >= 50% of duration and < 95%
    assertFalse(MusicPlayerEngine.isSkipEligible(currentPositionMs = 999L, trackDurationMs = 2_000L))
    assertTrue(MusicPlayerEngine.isSkipEligible(currentPositionMs = 1_000L, trackDurationMs = 2_000L))
    assertTrue(MusicPlayerEngine.isSkipEligible(currentPositionMs = 1_899L, trackDurationMs = 2_000L))
    assertFalse(MusicPlayerEngine.isSkipEligible(currentPositionMs = 1_900L, trackDurationMs = 2_000L))

    // Very short track (< 1s): uses actual duration (50% = 400ms, 95% = 760ms)
    assertFalse(MusicPlayerEngine.isSkipEligible(currentPositionMs = 399L, trackDurationMs = 800L))
    assertTrue(MusicPlayerEngine.isSkipEligible(currentPositionMs = 400L, trackDurationMs = 800L))
    assertFalse(MusicPlayerEngine.isSkipEligible(currentPositionMs = 760L, trackDurationMs = 800L))

    // Invalid duration
    assertFalse(MusicPlayerEngine.isSkipEligible(currentPositionMs = 1_000L, trackDurationMs = 0L))

    // Active playback requirement
    assertFalse(
      MusicPlayerEngine.isSkipEligible(
        currentPositionMs = 5_000L,
        trackDurationMs = 180_000L,
        isPlaying = false,
        requireActivePlayback = true,
      ),
    )
    assertTrue(
      MusicPlayerEngine.isSkipEligible(
        currentPositionMs = 5_000L,
        trackDurationMs = 180_000L,
        isPlaying = false,
        requireActivePlayback = false,
      ),
    )
  }

  @Test
  fun shuffleQueue_andSmartShuffle_reorderQueueAndWeightMostPlayedTowardsTop() {
    assertEquals(MusicShuffleMode.SHUFFLE, MusicShuffleMode.OFF.next())
    assertEquals(MusicShuffleMode.SMART_SHUFFLE, MusicShuffleMode.SHUFFLE.next())
    assertEquals(MusicShuffleMode.OFF, MusicShuffleMode.SMART_SHUFFLE.next())

    val tracks = MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS
    val activeTrack = tracks[3] // Index 3 in unshuffled queue
    val deterministicRandom = kotlin.random.Random(42)

    // 1. Standard SHUFFLE pins activeTrack at index 0 and shuffles the remaining tracks in the queue
    val (shuffledQueue, shuffledIdx) = MusicPlayerEngine.applyShuffleModeToQueue(
      baseQueue = tracks,
      currentQueue = tracks,
      anchorTrackId = activeTrack.id,
      mode = MusicShuffleMode.SHUFFLE,
      random = deterministicRandom,
    )
    assertEquals(0, shuffledIdx)
    assertEquals(activeTrack.id, shuffledQueue.first().id)
    assertEquals(tracks.size, shuffledQueue.size)
    assertEquals(tracks.map { it.id }.toSet(), shuffledQueue.map { it.id }.toSet())
    assertNotEquals(tracks.map { it.id }, shuffledQueue.map { it.id })

    // Next track progression steps sequentially through the shuffled queue (0 -> 1 -> 2)
    assertEquals(
      1,
      MusicPlayerEngine.resolveNextTrackIndex(
        currentIndex = 0,
        queueSize = shuffledQueue.size,
        repeatMode = MusicRepeatMode.OFF,
        shuffleEnabled = true,
        userInitiated = true,
      )
    )
    assertEquals(
      2,
      MusicPlayerEngine.resolveNextTrackIndex(
        currentIndex = 1,
        queueSize = shuffledQueue.size,
        repeatMode = MusicRepeatMode.OFF,
        shuffleEnabled = true,
        userInitiated = false,
      )
    )

    // 2. Restoring OFF returns the original unshuffled queue and restores activeTrack's original index (3)
    val (restoredQueue, restoredIdx) = MusicPlayerEngine.applyShuffleModeToQueue(
      baseQueue = tracks,
      currentQueue = shuffledQueue,
      anchorTrackId = activeTrack.id,
      mode = MusicShuffleMode.OFF,
    )
    assertEquals(3, restoredIdx)
    assertEquals(tracks.map { it.id }, restoredQueue.map { it.id })

    // 3. SMART_SHUFFLE weights the most played songs more towards the top of a shuffle
    val favoriteHeavyTrack = tracks.last()
    val mediumPlayedTrack = tracks[tracks.size - 2]
    var stats = emptyMap<String, TrackPlayStats>()
    repeat(15) {
      stats = MusicPlayerEngine.recordPlayStat(
        current = stats,
        trackId = favoriteHeavyTrack.id,
        incrementPlayCount = true,
        addedPlayTimeMs = favoriteHeavyTrack.durationMs,
        timestampMs = 1_000L + it,
      )
    }
    repeat(5) {
      stats = MusicPlayerEngine.recordPlayStat(
        current = stats,
        trackId = mediumPlayedTrack.id,
        incrementPlayCount = true,
        addedPlayTimeMs = mediumPlayedTrack.durationMs,
        timestampMs = 2_000L + it,
      )
    }

    val heavyWeight = MusicPlayerEngine.smartShuffleWeight(favoriteHeavyTrack, stats)
    val mediumWeight = MusicPlayerEngine.smartShuffleWeight(mediumPlayedTrack, stats)
    val unplayedWeight = MusicPlayerEngine.smartShuffleWeight(tracks.first(), stats)
    assertTrue(heavyWeight > mediumWeight)
    assertTrue(mediumWeight > unplayedWeight)

    val rng = kotlin.random.Random(12345)
    val trials = 200
    var heavyIndexSum = 0
    var mediumIndexSum = 0
    var unplayedIndexSum = 0
    val unplayedReference = tracks[1]

    repeat(trials) {
      val (smartQueue, smartIdx) = MusicPlayerEngine.applyShuffleModeToQueue(
        baseQueue = tracks,
        currentQueue = tracks,
        anchorTrackId = activeTrack.id,
        mode = MusicShuffleMode.SMART_SHUFFLE,
        playStats = stats,
        random = rng,
      )
      assertEquals(0, smartIdx)
      assertEquals(activeTrack.id, smartQueue.first().id)
      heavyIndexSum += smartQueue.indexOfFirst { it.id == favoriteHeavyTrack.id }
      mediumIndexSum += smartQueue.indexOfFirst { it.id == mediumPlayedTrack.id }
      unplayedIndexSum += smartQueue.indexOfFirst { it.id == unplayedReference.id }
    }

    val avgHeavyRank = heavyIndexSum.toDouble() / trials
    val avgMediumRank = mediumIndexSum.toDouble() / trials
    val avgUnplayedRank = unplayedIndexSum.toDouble() / trials
    // Heavily played track appears much closer to the top (smaller index) than medium and unplayed tracks
    assertTrue("Expected avgHeavyRank ($avgHeavyRank) < avgMediumRank ($avgMediumRank)", avgHeavyRank < avgMediumRank)
    assertTrue("Expected avgMediumRank ($avgMediumRank) < avgUnplayedRank ($avgUnplayedRank)", avgMediumRank < avgUnplayedRank)

    // 4. SleepTimerPreset cycles through Off -> 10 min -> 15 min -> 20 min -> 30 min -> 60 min -> Off
    assertEquals(
      listOf(
        SleepTimerPreset.OFF,
        SleepTimerPreset.TEN_MIN,
        SleepTimerPreset.FIFTEEN_MIN,
        SleepTimerPreset.TWENTY_MIN,
        SleepTimerPreset.THIRTY_MIN,
        SleepTimerPreset.SIXTY_MIN,
      ),
      SleepTimerPreset.entries,
    )
    assertEquals(10 * 60_000L, SleepTimerPreset.TEN_MIN.durationMs)
    assertEquals(15 * 60_000L, SleepTimerPreset.FIFTEEN_MIN.durationMs)
    assertEquals(20 * 60_000L, SleepTimerPreset.TWENTY_MIN.durationMs)
    assertEquals(30 * 60_000L, SleepTimerPreset.THIRTY_MIN.durationMs)
    assertEquals(60 * 60_000L, SleepTimerPreset.SIXTY_MIN.durationMs)
    assertEquals(SleepTimerPreset.TEN_MIN, SleepTimerPreset.OFF.next())
    assertEquals(SleepTimerPreset.FIFTEEN_MIN, SleepTimerPreset.TEN_MIN.next())
    assertEquals(SleepTimerPreset.TWENTY_MIN, SleepTimerPreset.FIFTEEN_MIN.next())
    assertEquals(SleepTimerPreset.THIRTY_MIN, SleepTimerPreset.TWENTY_MIN.next())
    assertEquals(SleepTimerPreset.SIXTY_MIN, SleepTimerPreset.THIRTY_MIN.next())
    assertEquals(SleepTimerPreset.OFF, SleepTimerPreset.SIXTY_MIN.next())
  }

  @Test
  fun favoriteArtistsAlbumsAndGenres_toggleAndSerialize_andDoNotModifyDefaultFavoritesPlaylist() {
    val tracks = MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS
    val artists = MusicPlayerEngine.buildArtists(tracks)
    val albums = MusicPlayerEngine.buildAlbums(tracks)
    val genres = MusicPlayerEngine.buildGenres(tracks)

    val artist = artists.first()
    val album = albums.first()
    val genre = genres.first()

    // 1. Toggle artist favorite
    var favoriteArtists = emptySet<String>()
    assertFalse(MusicPlayerEngine.isArtistFavorite(artist, favoriteArtists))
    favoriteArtists = MusicPlayerEngine.toggleFavoriteArtist(favoriteArtists, artist)
    assertTrue(MusicPlayerEngine.isArtistFavorite(artist, favoriteArtists))
    assertTrue(MusicPlayerEngine.isArtistFavorite(artist.name, favoriteArtists))
    favoriteArtists = MusicPlayerEngine.toggleFavoriteArtist(favoriteArtists, artist.name)
    assertFalse(MusicPlayerEngine.isArtistFavorite(artist, favoriteArtists))

    // 2. Toggle album favorite (uses name|artist composite key)
    var favoriteAlbums = emptySet<String>()
    assertFalse(MusicPlayerEngine.isAlbumFavorite(album, favoriteAlbums))
    favoriteAlbums = MusicPlayerEngine.toggleFavoriteAlbum(favoriteAlbums, album)
    assertTrue(MusicPlayerEngine.isAlbumFavorite(album, favoriteAlbums))
    assertTrue(MusicPlayerEngine.isAlbumFavorite(album.name, album.artist, favoriteAlbums))
    assertEquals("${album.name}|${album.artist}", album.key)
    // Round-trip serialization preserves "|" inside album keys
    val serializedAlbums = MusicPlayerEngine.serializeFavoriteSet(favoriteAlbums)
    val deserializedAlbums = MusicPlayerEngine.deserializeFavoriteSet(serializedAlbums)
    assertEquals(favoriteAlbums, deserializedAlbums)
    favoriteAlbums = MusicPlayerEngine.toggleFavoriteAlbum(favoriteAlbums, album.name, album.artist)
    assertFalse(MusicPlayerEngine.isAlbumFavorite(album, favoriteAlbums))

    // 3. Toggle genre favorite
    var favoriteGenres = emptySet<String>()
    assertFalse(MusicPlayerEngine.isGenreFavorite(genre, favoriteGenres))
    favoriteGenres = MusicPlayerEngine.toggleFavoriteGenre(favoriteGenres, genre)
    assertTrue(MusicPlayerEngine.isGenreFavorite(genre, favoriteGenres))
    assertTrue(MusicPlayerEngine.isGenreFavorite(genre.name, favoriteGenres))
    favoriteGenres = MusicPlayerEngine.toggleFavoriteGenre(favoriteGenres, genre.name)
    assertFalse(MusicPlayerEngine.isGenreFavorite(genre, favoriteGenres))

    // 4. Favoriting artists, albums, and genres in MusicPlaybackSession does NOT add tracks to the default Favorites playlist
    val session = MusicPlaybackSession(context = null, initialTracks = tracks)
    session.toggleFavoriteArtist(artist.name)
    session.toggleFavoriteAlbum(album)
    session.toggleFavoriteGenre(genre.name)

    assertTrue(session.isArtistFavorite(artist.name))
    assertTrue(session.isAlbumFavorite(album))
    assertTrue(session.isGenreFavorite(genre.name))
    assertTrue(session.favoriteIds.isEmpty())

    val favoritesPlaylist = MusicPlayerEngine.buildFavoritesPlaylist(session.favoriteIds, tracks)
    assertTrue(favoritesPlaylist.tracks.isEmpty())

    // Only explicitly favorited songs appear in the default Favorites playlist
    val explicitSong = tracks.last()
    session.toggleFavorite(explicitSong.id)
    val updatedFavoritesPlaylist = MusicPlayerEngine.buildFavoritesPlaylist(session.favoriteIds, tracks)
    assertEquals(listOf(explicitSong.id), updatedFavoritesPlaylist.tracks.map { it.id })

    // 5. Per-tab Favorites filter state is independent across Artists, Albums, Songs, and Genres
    assertFalse(session.showFavoriteArtistsOnly)
    assertFalse(session.showFavoriteAlbumsOnly)
    assertFalse(session.showFavoriteSongsOnly)
    assertFalse(session.showFavoriteGenresOnly)

    session.toggleFavoritesOnly(MusicLibraryTab.ARTISTS)
    assertTrue(session.showFavoriteArtistsOnly)
    assertFalse(session.showFavoriteAlbumsOnly)
    assertFalse(session.showFavoriteSongsOnly)
    assertFalse(session.showFavoriteGenresOnly)

    session.toggleFavoritesOnly(MusicLibraryTab.ALBUMS)
    session.toggleFavoritesOnly(MusicLibraryTab.GENRES)
    assertTrue(session.showFavoriteArtistsOnly)
    assertTrue(session.showFavoriteAlbumsOnly)
    assertFalse(session.showFavoriteSongsOnly)
    assertTrue(session.showFavoriteGenresOnly)

    session.release()

    // 6. Favoriting a song, artist, album, or genre cancels out the skip statistic weighting in Most Played
    val trackLowSkips = MusicTrack(
      id = "low_skips",
      title = "Beta Track",
      artist = "Artist One",
      album = "Album One",
      genre = "Genre One",
      durationMs = 60_000L,
    )
    val trackHighSkips = MusicTrack(
      id = "high_skips",
      title = "Alpha Track",
      artist = "Artist Two",
      album = "Album Two",
      genre = "Genre Two",
      durationMs = 60_000L,
    )
    val playStats = mapOf(
      trackLowSkips.id to TrackPlayStats(playCount = 2, totalPlayTimeMs = 60_000L, lastPlayedAtMs = 1_000L, skipCount = 1),
      trackHighSkips.id to TrackPlayStats(playCount = 2, totalPlayTimeMs = 60_000L, lastPlayedAtMs = 1_000L, skipCount = 10),
    )

    // Without favorites, trackLowSkips ranks higher than trackHighSkips due to fewer skips
    val unfavoredOrder = MusicPlayerEngine.buildMostPlayedPlaylist(
      playStats = playStats,
      allTracks = listOf(trackLowSkips, trackHighSkips),
    ).tracks.map { it.id }
    assertEquals(listOf(trackLowSkips.id, trackHighSkips.id), unfavoredOrder)

    // When trackHighSkips is favorited by song, artist, album, or genre, its skip penalty is cancelled out
    assertEquals(
      listOf(trackHighSkips.id, trackLowSkips.id),
      MusicPlayerEngine.buildMostPlayedPlaylist(
        playStats = playStats,
        allTracks = listOf(trackLowSkips, trackHighSkips),
        favoriteIds = setOf(trackHighSkips.id),
      ).tracks.map { it.id },
    )
    assertEquals(
      listOf(trackHighSkips.id, trackLowSkips.id),
      MusicPlayerEngine.buildMostPlayedPlaylist(
        playStats = playStats,
        allTracks = listOf(trackLowSkips, trackHighSkips),
        favoriteArtists = setOf(trackHighSkips.artist),
      ).tracks.map { it.id },
    )
    assertEquals(
      listOf(trackHighSkips.id, trackLowSkips.id),
      MusicPlayerEngine.buildMostPlayedPlaylist(
        playStats = playStats,
        allTracks = listOf(trackLowSkips, trackHighSkips),
        favoriteAlbums = setOf("${trackHighSkips.album}|${trackHighSkips.artist}"),
      ).tracks.map { it.id },
    )
    assertEquals(
      listOf(trackHighSkips.id, trackLowSkips.id),
      MusicPlayerEngine.buildMostPlayedPlaylist(
        playStats = playStats,
        allTracks = listOf(trackLowSkips, trackHighSkips),
        favoriteGenres = setOf(trackHighSkips.genre),
      ).tracks.map { it.id },
    )
  }

  @Test
  fun playbackSession_contextMenuQueuePlaylistNavigationAndFileActions_workCorrectly() {
    val tracks = MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS
    val session = MusicPlaybackSession(context = null, initialTracks = tracks)
    try {
      val t0 = tracks[0]
      val t1 = tracks[1]
      val t2 = tracks[2]
      val t3 = tracks[3]

      // Start playing t0..t1
      session.playTrackInContext(t0, listOf(t0, t1))
      assertEquals(listOf(t0.id, t1.id), session.playbackQueue.map { it.id })
      assertEquals(0, session.currentQueueIndex)

      // Play Next inserts t2 right after current track (index 1)
      session.playNext(listOf(t2))
      assertEquals(listOf(t0.id, t2.id, t1.id), session.playbackQueue.map { it.id })

      // Add to Queue appends t3 at the end
      session.addToQueue(listOf(t3))
      assertEquals(listOf(t0.id, t2.id, t1.id, t3.id), session.playbackQueue.map { it.id })

      // Create playlist, add tracks, remove track, rename playlist
      session.saveQueueAsPlaylist("Road Trip", listOf(t0, t1))
      val created = session.savedPlaylistEntries.firstOrNull { it.name == "Road Trip" }
      assertNotNull(created)
      val playlistId = created!!.id
      val addedOk = session.addTracksToPlaylist(playlistId, listOf(t1, t2))
      assertTrue(addedOk)
      assertEquals(listOf(t0.id, t1.id, t2.id), session.savedPlaylistEntries.first { it.id == playlistId }.trackIds)

      val removedOk = session.removeTrackFromPlaylist(playlistId, t1.id)
      assertTrue(removedOk)
      assertEquals(listOf(t0.id, t2.id), session.savedPlaylistEntries.first { it.id == playlistId }.trackIds)

      val renamedOk = session.renamePlaylist(playlistId, "Evening Drive")
      assertTrue(renamedOk)
      assertEquals("Evening Drive", session.savedPlaylistEntries.first { it.id == playlistId }.name)

      // Navigation helpers
      session.navigateToArtist(t0.artist)
      assertEquals(MusicLibraryTab.ARTISTS, session.selectedTab)
      assertEquals(t0.artist, session.selectedArtistName)

      val albumKey = "${t0.album}|${t0.artist}"
      session.navigateToAlbum(albumKey)
      assertEquals(MusicLibraryTab.ALBUMS, session.selectedTab)
      assertEquals(albumKey, session.selectedAlbumKey)

      session.navigateToGenre(t0.genre)
      assertEquals(MusicLibraryTab.GENRES, session.selectedTab)
      assertEquals(t0.genre, session.selectedGenreName)
      assertEquals(null, session.selectedAlbumKey)

      // Duplicate, rename, and delete track
      val initialCount = session.allTracks.size
      val duplicated = session.duplicateTrack(t0)
      assertEquals(initialCount + 1, session.allTracks.size)
      assertTrue(duplicated.title.contains(t0.title))

      val renamedTrack = session.renameTrack(duplicated, "Neon Horizon Remix")
      assertNotNull(renamedTrack)
      assertEquals("Neon Horizon Remix", renamedTrack!!.title)
      assertTrue(session.allTracks.any { it.title == "Neon Horizon Remix" })

      session.deleteTrack(renamedTrack)
      assertEquals(initialCount, session.allTracks.size)
      assertFalse(session.allTracks.any { it.id == renamedTrack.id })

      // Cards per row is bounded to 2..3 (max 3 per row)
      assertEquals(2, MIN_MUSIC_CARDS_PER_ROW)
      assertEquals(3, MAX_MUSIC_CARDS_PER_ROW)
      assertEquals(2, session.cardsPerRow)
      session.updateCardsPerRow(3)
      assertEquals(3, session.cardsPerRow)
      session.updateCardsPerRow(4)
      assertEquals(3, session.cardsPerRow)
      session.updateCardsPerRow(1)
      assertEquals(2, session.cardsPerRow)

      // Home playlists generate 6 mixes and regenerate on refreshHomePlaylists()
      val initialHome = session.homePlaylists
      assertEquals(6, initialHome.size)
      assertTrue(initialHome.all { it.isGeneratedHomeMix && it.tracks.isNotEmpty() })
      val refreshedHome = session.refreshHomePlaylists()
      assertEquals(6, refreshedHome.size)
      assertEquals(1, session.homeRefreshGeneration)
      assertNotEquals(initialHome.map { it.name }, refreshedHome.map { it.name })
    } finally {
      session.release()
    }
  }

  @Test
  fun generateHomePlaylists_createsSixMixesUsingGenreMashupsPlayStatsAndFavorites_targetingOneHour() {
    // Build a 30-track library (~4 min per song = 2 hours total) across similar genres
    val genres = listOf("Synthwave", "Electronic", "Jazz", "Acoustic", "Rock", "Classical")
    val longTracks = (1..30).map { idx ->
      val genre = genres[(idx - 1) % genres.size]
      MusicTrack(
        id = "track_$idx",
        title = "Song $idx",
        artist = "Artist ${(idx - 1) % 6 + 1}",
        album = "Album ${(idx - 1) % 6 + 1}",
        genre = genre,
        durationMs = 240_000L, // 4 minutes each
        trackNumber = idx,
      )
    }

    var stats = emptyMap<String, TrackPlayStats>()
    stats = MusicPlayerEngine.recordPlayStat(stats, "track_1", incrementPlayCount = true, addedPlayTimeMs = 480_000L, timestampMs = 1_000L)
    stats = MusicPlayerEngine.recordPlayStat(stats, "track_2", incrementPlayCount = true, addedPlayTimeMs = 240_000L, timestampMs = 2_000L)
    stats = MusicPlayerEngine.recordPlayStat(stats, "track_7", incrementPlayCount = true, addedPlayTimeMs = 720_000L, timestampMs = 3_000L)

    val favSongs = setOf("track_3", "track_9")
    val favArtists = setOf("Artist 2")
    val favAlbums = setOf("Album 4|Artist 4")
    val favGenres = setOf("Synthwave")

    val mixesGen0 = MusicPlayerEngine.generateHomePlaylists(
      allTracks = longTracks,
      playStats = stats,
      favoriteIds = favSongs,
      favoriteArtists = favArtists,
      favoriteAlbums = favAlbums,
      favoriteGenres = favGenres,
      refreshGeneration = 0,
    )

    assertEquals(6, mixesGen0.size)
    // Verify each playlist targets ~1 hour (3,600,000 ms, within ~45..70 min)
    for (mix in mixesGen0) {
      assertTrue("Expected non-empty mix ${mix.name}", mix.tracks.isNotEmpty())
      assertTrue(
        "Expected ~1 hr duration for ${mix.name}, got ${mix.totalDurationMs}",
        mix.totalDurationMs in (45 * 60_000L)..(70 * 60_000L),
      )
    }

    // Mix 1 compares genre text, groups similar text together, and picks random genres from a text-similar group; Mix 2 is Old Favorites
    assertTrue(MusicPlayerEngine.areGenresSimilar("Synthwave", "Synthpop"))
    assertTrue(MusicPlayerEngine.areGenresSimilar("Indie Rock", "Alternative Rock"))
    assertFalse(MusicPlayerEngine.areGenresSimilar("Synthwave", "Classical"))
    assertTrue(mixesGen0[0].subtitle.contains("Genre Mashup"))
    assertEquals("Old Favorites", mixesGen0[1].name)
    assertTrue(mixesGen0[1].subtitle.contains("Old Favorites"))
    // track_1 (in favorite genre Synthwave, played a lot at oldest timestamp 1_000L) and track_2 (by favorite Artist 2, played at 2_000L)
    // rank at the very top of Old Favorites ahead of recently-played or unplayed tracks
    assertEquals("track_1", mixesGen0[1].tracks.first().id)

    // Mix 3 uses play stats
    assertTrue(mixesGen0[2].subtitle.contains("Play Stats"))
    assertTrue(mixesGen0[2].tracks.any { it.id == "track_7" || it.id == "track_1" })

    // Mix 4 uses favorites (songs, artists, albums, genres)
    assertTrue(mixesGen0[3].subtitle.contains("Favorites"))
    assertTrue(mixesGen0[3].tracks.any { it.id in favSongs || it.artist in favArtists })

    // Refreshing (generation 1) generates a new set of 6 playlists
    val mixesGen1 = MusicPlayerEngine.generateHomePlaylists(
      allTracks = longTracks,
      playStats = stats,
      favoriteIds = favSongs,
      favoriteArtists = favArtists,
      favoriteAlbums = favAlbums,
      favoriteGenres = favGenres,
      refreshGeneration = 1,
    )
    assertEquals(6, mixesGen1.size)
    assertNotEquals(mixesGen0.map { it.name }, mixesGen1.map { it.name })
  }

  @Test
  fun genreMashup_comparesGenreTextAndPicksRandomGenresFromSimilarTextGroup() {
    val genreNames = listOf(
      "Indie Rock",
      "Alternative Rock",
      "Classic Rock",
      "Hard Rock",
      "Pop Rock",
      "Classical",
      "Jazz",
    )
    val tracks = genreNames.flatMapIndexed { index, genreName ->
      (1..3).map { songIdx ->
        MusicTrack(
          id = "g_${index}_$songIdx",
          title = "$genreName Song $songIdx",
          artist = "Artist $index",
          album = "Album $index",
          genre = genreName,
          durationMs = 200_000L,
        )
      }
    }
    val genres = MusicPlayerEngine.buildGenres(tracks)
    val textGroups = MusicPlayerEngine.groupGenresByTextSimilarity(genres)
    assertTrue("Expected at least one text similarity group", textGroups.isNotEmpty())

    // The top text-similar group should group the "Rock" genres together based on text comparison
    val topGroupNames = textGroups.first().map { it.name }.toSet()
    val rockGenres = setOf("Indie Rock", "Alternative Rock", "Classic Rock", "Hard Rock", "Pop Rock")
    assertEquals(rockGenres, topGroupNames)

    // Picking a mashup cluster from the top group selects 2..4 random genres from that text-similar group
    val (clusterA, _) = MusicPlayerEngine.buildGenreMashupClusters(
      genres = genres,
      refreshGeneration = 0,
      random = kotlin.random.Random(42L),
    )
    assertTrue("Expected 2..4 genres picked from text group, got ${clusterA.size}", clusterA.size in 2..4)
    assertTrue(
      "Expected all picked genres to come from the text-similar Rock group, got ${clusterA.map { it.name }}",
      clusterA.all { it.name in rockGenres },
    )
  }

  @Test
  fun genreMashup_linksDissimilarGenreNamesThroughSharedArtists_andIgnoresPlaceholderArtists() {
    val tracks = listOf(
      // Jazz <-> Soul <-> Funk bridged by shared artists (zero text similarity)
      MusicTrack(id = "j1", title = "Velvet Groove", artist = "Miles & Co", album = "Blue Sessions", genre = "Jazz", durationMs = 200_000L),
      MusicTrack(id = "j2", title = "Midnight Brass", artist = "Satin Horns", album = "After Hours", genre = "Jazz", durationMs = 200_000L),
      MusicTrack(id = "s1", title = "Warm Echo", artist = "Miles & Co", album = "Blue Sessions", genre = "Soul", durationMs = 200_000L),
      MusicTrack(id = "s2", title = "Golden Voice", artist = "Satin Horns", album = "Velvet Soul", genre = "Soul", durationMs = 200_000L),
      MusicTrack(id = "f1", title = "Bassline Bounce", artist = "Satin Horns", album = "Funkadelic Live", genre = "Funk", durationMs = 200_000L),
      MusicTrack(id = "f2", title = "Groove Machine", artist = "Miles & Co", album = "Funkadelic Live", genre = "Funk", durationMs = 200_000L),
      // Unrelated genres that only share placeholder "Various Artists" / "Unknown Artist"
      MusicTrack(id = "m1", title = "Iron Riff", artist = "Various Artists", album = "Compilation 1", genre = "Metal", durationMs = 200_000L),
      MusicTrack(id = "m2", title = "Steel Thunder", artist = "Heavy Forge", album = "Anvil", genre = "Metal", durationMs = 200_000L),
      MusicTrack(id = "c1", title = "Nocturne Op 9", artist = "Various Artists", album = "Compilation 2", genre = "Classical", durationMs = 200_000L),
      MusicTrack(id = "c2", title = "Sonata in D", artist = "Unknown Artist", album = "Recital", genre = "Classical", durationMs = 200_000L),
    )

    val genres = MusicPlayerEngine.buildGenres(tracks)
    val jazz = genres.first { it.name == "Jazz" }
    val soul = genres.first { it.name == "Soul" }
    val metal = genres.first { it.name == "Metal" }
    val classical = genres.first { it.name == "Classical" }

    val jazzSoulSim = MusicPlayerEngine.computeGenreArtistSimilarity(jazz, soul, genres)
    val metalClassicalSim = MusicPlayerEngine.computeGenreArtistSimilarity(metal, classical, genres)

    assertTrue("Expected high artist similarity between Jazz and Soul, got $jazzSoulSim", jazzSoulSim >= 0.70)
    assertEquals("Placeholder artists should not link Metal and Classical", 0.0, metalClassicalSim, 1e-6)

    val groups = MusicPlayerEngine.groupGenresBySimilarity(genres)
    assertTrue("Expected similarity groups", groups.isNotEmpty())
    assertEquals(setOf("Jazz", "Soul", "Funk"), groups.first().map { it.name }.toSet())

    val cluster = MusicPlayerEngine.buildGenreMashupCluster(
      genres = genres,
      refreshGeneration = 0,
      random = kotlin.random.Random(7L),
    )
    assertTrue("Expected 2..3 genres in cluster, got ${cluster.size}", cluster.size in 2..3)
    assertTrue(
      "Expected artist-linked genres only, got ${cluster.map { it.name }}",
      cluster.all { it.name in setOf("Jazz", "Soul", "Funk") },
    )
  }

  @Test
  fun genreMashup_downweightsHubArtists_andSupportsTwoHopBridges() {
    val hubGenres = listOf("G1", "G2", "G3", "G4", "G5", "G6", "G7", "G8")
    val tracks = buildList {
      // Hub artist appears in all 8 genres
      hubGenres.forEachIndexed { idx, g ->
        add(MusicTrack(id = "hub_$idx", title = "Hub $idx", artist = "Omni Composer", album = "OST $idx", genre = g, durationMs = 180_000L))
        add(MusicTrack(id = "uniq_$idx", title = "Uniq $idx", artist = "Local $idx", album = "LP $idx", genre = g, durationMs = 180_000L))
      }
      // Dedicated 2-genre bridge artists: Synthwave <-> Electronic (Artist A) and Electronic <-> Ambient (Artist B)
      add(MusicTrack(id = "sw1", title = "Neon 1", artist = "Aurora", album = "Pulse", genre = "Synthwave", durationMs = 200_000L))
      add(MusicTrack(id = "sw2", title = "Neon 2", artist = "Aurora", album = "Pulse", genre = "Synthwave", durationMs = 200_000L))
      add(MusicTrack(id = "el1", title = "Grid 1", artist = "Aurora", album = "Grid", genre = "Electronic", durationMs = 200_000L))
      add(MusicTrack(id = "el2", title = "Grid 2", artist = "Drift", album = "Horizon", genre = "Electronic", durationMs = 200_000L))
      add(MusicTrack(id = "am1", title = "Cloud 1", artist = "Drift", album = "Horizon", genre = "Ambient", durationMs = 200_000L))
      add(MusicTrack(id = "am2", title = "Cloud 2", artist = "Drift", album = "Horizon", genre = "Ambient", durationMs = 200_000L))
    }

    val genres = MusicPlayerEngine.buildGenres(tracks)
    val g1 = genres.first { it.name == "G1" }
    val g2 = genres.first { it.name == "G2" }
    val synthwave = genres.first { it.name == "Synthwave" }
    val electronic = genres.first { it.name == "Electronic" }

    val hubPairSim = MusicPlayerEngine.computeGenreArtistSimilarity(g1, g2, genres)
    val dedicatedBridgeSim = MusicPlayerEngine.computeGenreArtistSimilarity(synthwave, electronic, genres)
    assertTrue(
      "Dedicated bridge ($dedicatedBridgeSim) should score much higher than 8-genre hub ($hubPairSim)",
      dedicatedBridgeSim > hubPairSim + 0.30,
    )

    // 2-hop transitive affinity links Synthwave <-> Ambient via Electronic
    val matrix = MusicPlayerEngine.buildGenreSimilarityMatrix(genres)
    val swIdx = genres.indexOfFirst { it.name == "Synthwave" }
    val amIdx = genres.indexOfFirst { it.name == "Ambient" }
    assertTrue(
      "Expected damped 2-hop link between Synthwave and Ambient, got ${matrix[swIdx][amIdx]}",
      matrix[swIdx][amIdx] >= 0.30,
    )
  }

  @Test
  fun genreMashup_artistCooldownInterleaving_andTieredFallbackPreferRelatedTracks() {
    // Interleaving with artist cooldown should avoid placing "Bridge Artist" back-to-back
    val genreAList = listOf(
      MusicTrack(id = "a1", title = "A1", artist = "Bridge Artist", album = "Alb1", genre = "Synthwave", durationMs = 200_000L),
      MusicTrack(id = "a2", title = "A2", artist = "Artist Alpha", album = "Alb2", genre = "Synthwave", durationMs = 200_000L),
    )
    val genreBList = listOf(
      MusicTrack(id = "b1", title = "B1", artist = "Bridge Artist", album = "Alb3", genre = "Electronic", durationMs = 200_000L),
      MusicTrack(id = "b2", title = "B2", artist = "Artist Beta", album = "Alb4", genre = "Electronic", durationMs = 200_000L),
    )
    val interleaved = MusicPlayerEngine.interleaveTrackListsWithArtistCooldown(
      lists = listOf(genreAList, genreBList),
      artistCooldown = 2,
    )
    assertEquals(4, interleaved.size)
    for (i in 0 until interleaved.size - 1) {
      assertNotEquals(
        "Expected Bridge Artist not to repeat back-to-back in ${interleaved.map { it.artist }}",
        interleaved[i].artist,
        interleaved[i + 1].artist,
      )
    }

    // Tiered fallback: when the top artist-linked pair (Jazz + Soul) needs more tracks to hit targetDurationMs,
    // it should pull bridge-artist tracks (Funk) before unrelated tracks (Opera).
    val tracks = listOf(
      MusicTrack(id = "jz1", title = "JZ1", artist = "Shared Trio", album = "A", genre = "Jazz", durationMs = 300_000L),
      MusicTrack(id = "jz2", title = "JZ2", artist = "Shared Trio", album = "A", genre = "Jazz", durationMs = 300_000L),
      MusicTrack(id = "sl1", title = "SL1", artist = "Shared Trio", album = "B", genre = "Soul", durationMs = 300_000L),
      MusicTrack(id = "sl2", title = "SL2", artist = "Shared Trio", album = "B", genre = "Soul", durationMs = 300_000L),
      // Bridge artist track in another genre (should be pulled in Tier 1 fallback)
      MusicTrack(id = "fk1", title = "FK1", artist = "Shared Trio", album = "C", genre = "Funk", durationMs = 300_000L),
      // Unrelated genre tracks
      MusicTrack(id = "op1", title = "OP1", artist = "Soprano One", album = "D", genre = "Opera", durationMs = 300_000L),
      MusicTrack(id = "op2", title = "OP2", artist = "Tenor Two", album = "E", genre = "Opera", durationMs = 300_000L),
      MusicTrack(id = "op3", title = "OP3", artist = "Baritone Three", album = "F", genre = "Opera", durationMs = 300_000L),
    )
    val mixes = MusicPlayerEngine.generateHomePlaylists(
      allTracks = tracks,
      refreshGeneration = 0,
      targetDurationMs = 1_500_000L, // 25 min -> 5 tracks (all 5 Jazz/Soul/Funk tracks, zero Opera)
      random = kotlin.random.Random(123L),
    )
    val mashupIds = mixes.first().tracks.map { it.id }.toSet()
    assertTrue("Expected bridge-artist track fk1 in mashup, got $mashupIds", "fk1" in mashupIds)
    assertFalse("Expected unrelated Opera tracks not to displace bridge tracks, got $mashupIds", "op1" in mashupIds)
  }

  @Test
  fun homePlaylists_oldFavoritesRecencyCutoff_heavySkipDemotion_andFavoritesPlaceholderGuard() {
    val dayMs = 24L * 60L * 60L * 1000L
    val nowMs = 30L * dayMs
    val tracks = listOf(
      // Old favorite (played 20 days ago, high plays)
      MusicTrack(id = "old_fav", title = "Old Fav", artist = "Artist A", album = "Alb A", genre = "Jazz", durationMs = 300_000L),
      // Non-favorite old heavy play (played 18 days ago, high plays)
      MusicTrack(id = "old_heavy", title = "Old Heavy", artist = "Artist B", album = "Alb B", genre = "Soul", durationMs = 300_000L),
      // Recent favorite (played today — should rank behind non-fav old heavy plays in Old Favorites)
      MusicTrack(id = "recent_fav", title = "Recent Fav", artist = "Artist C", album = "Alb C", genre = "Jazz", durationMs = 300_000L),
      // Another recent play so p75 + 3-day cutoff is active
      MusicTrack(id = "recent_other", title = "Recent Other", artist = "Artist D", album = "Alb D", genre = "Rock", durationMs = 300_000L),
      // Heavily skipped track (0 plays, 6 skips — must NOT lead Heavy Rotation or Rediscovery)
      MusicTrack(id = "hated_skip", title = "Hated Skip", artist = "Artist E", album = "Alb E", genre = "Rock", durationMs = 300_000L),
      // Unplayed Soul track (linked to Jazz via Artist A below -> should be preferred in Favorites fallback)
      MusicTrack(id = "soul_bridge", title = "Soul Bridge", artist = "Artist A", album = "Alb A2", genre = "Soul", durationMs = 300_000L),
      MusicTrack(id = "soul_peer", title = "Soul Peer", artist = "Artist F", album = "Alb F", genre = "Soul", durationMs = 300_000L),
      // Starred "Unknown Artist" track + unrelated "Unknown Artist" track (must NOT leak all Unknown Artist tracks)
      MusicTrack(id = "unk_fav", title = "Unknown Fav", artist = "Unknown Artist", album = "Unknown Album", genre = "Jazz", durationMs = 300_000L),
      MusicTrack(id = "unk_unrelated", title = "Unknown Opera", artist = "Unknown Artist", album = "Unknown Album", genre = "Opera", durationMs = 300_000L),
      // Clean unplayed deep cuts
      MusicTrack(id = "deep_1", title = "Deep 1", artist = "Artist G", album = "Alb G", genre = "Jazz", durationMs = 300_000L),
      MusicTrack(id = "deep_2", title = "Deep 2", artist = "Artist H", album = "Alb H", genre = "Opera", durationMs = 300_000L),
    )

    val stats = mapOf(
      "old_fav" to TrackPlayStats(playCount = 10, totalPlayTimeMs = 3_000_000L, lastPlayedAtMs = nowMs - 20L * dayMs),
      "old_heavy" to TrackPlayStats(playCount = 12, totalPlayTimeMs = 3_600_000L, lastPlayedAtMs = nowMs - 18L * dayMs),
      "recent_fav" to TrackPlayStats(playCount = 15, totalPlayTimeMs = 4_500_000L, lastPlayedAtMs = nowMs - 1L * dayMs),
      "recent_other" to TrackPlayStats(playCount = 5, totalPlayTimeMs = 1_500_000L, lastPlayedAtMs = nowMs),
      "hated_skip" to TrackPlayStats(playCount = 0, skipCount = 6, totalPlayTimeMs = 0L, lastPlayedAtMs = 0L),
    )

    val mixes = MusicPlayerEngine.generateHomePlaylists(
      allTracks = tracks,
      playStats = stats,
      favoriteIds = setOf("old_fav", "recent_fav", "unk_fav"),
      refreshGeneration = 0,
      targetDurationMs = 1_500_000L, // 25 min -> 5 tracks per mix
      random = kotlin.random.Random(99L),
    )

    // Mix 2 (Old Favorites): old_fav and old_heavy rank ahead of recent_fav
    val oldFavIds = mixes[1].tracks.map { it.id }
    assertTrue("Expected old_fav in Old Favorites, got $oldFavIds", "old_fav" in oldFavIds)
    assertTrue("Expected old_heavy in Old Favorites, got $oldFavIds", "old_heavy" in oldFavIds)
    val oldHeavyIdx = oldFavIds.indexOf("old_heavy")
    val recentFavIdx = oldFavIds.indexOf("recent_fav")
    if (recentFavIdx >= 0) {
      assertTrue(
        "Expected old_heavy ($oldHeavyIdx) ahead of recent_fav ($recentFavIdx) in Old Favorites",
        oldHeavyIdx < recentFavIdx,
      )
    }

    // Mix 3 (Heavy Rotation) & Mix 5 (Rediscovery): hated_skip should not be selected when 10 other tracks exist
    val heavyIds = mixes[2].tracks.map { it.id }
    val rediscoveryIds = mixes[4].tracks.map { it.id }
    assertFalse("Expected hated_skip demoted out of Heavy Rotation, got $heavyIds", "hated_skip" in heavyIds)
    assertFalse("Expected hated_skip excluded from Rediscovery, got $rediscoveryIds", "hated_skip" in rediscoveryIds)

    // Mix 4 (Favorites Spotlight): starring unk_fav ("Unknown Artist") should not pull unk_unrelated ahead of artist/genre matches
    val favMixIds = mixes[3].tracks.map { it.id }
    assertTrue("Expected soul_bridge (artist-mate of old_fav) in Favorites Spotlight, got $favMixIds", "soul_bridge" in favMixIds)
    assertFalse("Expected unrelated Unknown Artist Opera track not to leak into Favorites Spotlight, got $favMixIds", "unk_unrelated" in favMixIds)
  }

  @Test
  fun playbackSession_renameAndDeleteArtistAlbumGenre_andProtectedPlaylists_workCorrectly() {
    val tracks = MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS
    val session = MusicPlaybackSession(context = null, initialTracks = tracks)
    try {
      // 1. Default and Home playlists are protected from deletion and renaming
      assertTrue(MusicPlayerEngine.isProtectedPlaylistId(MusicPlayerEngine.FAVORITES_PLAYLIST_ID))
      assertTrue(MusicPlayerEngine.isProtectedPlaylistId(MusicPlayerEngine.MOST_PLAYED_PLAYLIST_ID))
      assertTrue(MusicPlayerEngine.isProtectedPlaylistId(MusicPlayerEngine.RECENTLY_PLAYED_PLAYLIST_ID))
      for (mix in session.homePlaylists) {
        assertTrue(MusicPlayerEngine.isProtectedPlaylistId(mix.id))
        assertFalse(session.deletePlaylist(mix.id))
        assertFalse(session.renamePlaylist(mix.id, "Custom Name"))
      }
      assertFalse(session.deletePlaylist(MusicPlayerEngine.FAVORITES_PLAYLIST_ID))
      assertFalse(session.deletePlaylist(MusicPlayerEngine.MOST_PLAYED_PLAYLIST_ID))
      assertFalse(session.deletePlaylist(MusicPlayerEngine.RECENTLY_PLAYED_PLAYLIST_ID))

      // 2. Rename entire Artist ("Aurora Synth" -> "Aurora Prime")
      session.toggleFavoriteArtist("Aurora Synth")
      assertTrue(session.isArtistFavorite("Aurora Synth"))
      val renamedArtistTracks = session.renameArtist("Aurora Synth", "Aurora Prime")
      assertEquals(3, renamedArtistTracks)
      assertFalse(session.allTracks.any { it.artist == "Aurora Synth" })
      assertEquals(3, session.allTracks.count { it.artist == "Aurora Prime" })
      assertTrue(session.isArtistFavorite("Aurora Prime"))
      assertFalse(session.isArtistFavorite("Aurora Synth"))

      // 3. Rename entire Album ("Midnight Odyssey" -> "Dawn Odyssey")
      session.toggleFavoriteAlbum("Midnight Odyssey", "Aurora Prime")
      assertTrue(session.isAlbumFavorite("Midnight Odyssey", "Aurora Prime"))
      val renamedAlbumTracks = session.renameAlbum("Midnight Odyssey", "Aurora Prime", "Dawn Odyssey")
      assertEquals(2, renamedAlbumTracks)
      assertFalse(session.allTracks.any { it.album == "Midnight Odyssey" })
      assertEquals(2, session.allTracks.count { it.album == "Dawn Odyssey" })
      assertTrue(session.isAlbumFavorite("Dawn Odyssey", "Aurora Prime"))

      // 4. Rename entire Genre ("Jazz" -> "Smooth Jazz")
      session.toggleFavoriteGenre("Jazz")
      assertTrue(session.isGenreFavorite("Jazz"))
      val renamedGenreTracks = session.renameGenre("Jazz", "Smooth Jazz")
      assertEquals(2, renamedGenreTracks)
      assertFalse(session.allTracks.any { it.genre == "Jazz" })
      assertEquals(2, session.allTracks.count { it.genre == "Smooth Jazz" })
      assertTrue(session.isGenreFavorite("Smooth Jazz"))

      // 5. Delete entire Album ("Dawn Odyssey" -> removes 2 tracks)
      val deletedAlbumTracks = session.deleteAlbum("Dawn Odyssey", "Aurora Prime")
      assertEquals(2, deletedAlbumTracks)
      assertFalse(session.allTracks.any { it.album == "Dawn Odyssey" })
      assertFalse(session.isAlbumFavorite("Dawn Odyssey", "Aurora Prime"))

      // 6. Delete entire Genre ("Smooth Jazz" -> removes 2 tracks)
      val deletedGenreTracks = session.deleteGenre("Smooth Jazz")
      assertEquals(2, deletedGenreTracks)
      assertFalse(session.allTracks.any { it.genre == "Smooth Jazz" })
      assertFalse(session.isGenreFavorite("Smooth Jazz"))

      // 7. Delete entire Artist ("Sierra Pines" -> removes 2 tracks)
      val deletedArtistTracks = session.deleteArtist("Sierra Pines")
      assertEquals(2, deletedArtistTracks)
      assertFalse(session.allTracks.any { it.artist == "Sierra Pines" })
    } finally {
      session.release()
    }
  }

  @Test
  fun diskIndexCache_andFrozenViewPlayStatsDuringPlayback_workCorrectly() {
    val tmpDir = Files.createTempDirectory("music_index_cache_test").toFile()
    val indexFile = File(tmpDir, MusicPlayerEngine.MUSIC_INDEX_CACHE_FILE_NAME)
    val musicDir = File(tmpDir, "Music").apply { mkdirs() }
    val baseSample = MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS.first()
    val baseWav = MusicPlayerEngine.ensurePlayableSampleWavFile(tmpDir, baseSample)
    val wavFile = File(musicDir, "Aurora Synth - Cached Anthem.wav")
    baseWav.copyTo(wavFile, overwrite = true)
    try {
      MusicPlayerEngine.clearTrackMetadataCache()
      val customTrack = MusicPlayerEngine.buildTrackFromFile(
        file = wavFile,
        inspectMetadataRetriever = false,
      ).copy(
        title = "Cached Anthem Custom Title",
        artist = "Aurora Synth",
        album = "Cached Album",
        genre = "Synthwave",
        durationMs = 245_000L,
      )
      MusicPlayerEngine.putCachedTrackIndex(customTrack)
      MusicPlayerEngine.saveTrackIndexCacheToDisk(indexFile, listOf(customTrack))
      assertTrue(indexFile.exists())

      // Clear in-memory cache and reload from disk -> custom metadata is restored without re-parsing
      MusicPlayerEngine.clearTrackMetadataCache()
      assertNull(MusicPlayerEngine.getCachedTrackIndex(wavFile))
      val loadedMap = MusicPlayerEngine.loadTrackIndexCacheFromDisk(indexFile)
      assertEquals(1, loadedMap.size)
      val restored = MusicPlayerEngine.buildTrackFromFile(wavFile, inspectMetadataRetriever = true)
      assertEquals("Cached Anthem Custom Title", restored.title)
      assertEquals("Cached Album", restored.album)
      assertEquals(245_000L, restored.durationMs)

      // Verify viewPlayStats and homePlayStats remain frozen while music is actively playing
      val tracks = MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS
      val session = MusicPlaybackSession(context = null, initialTracks = tracks)
      try {
        assertTrue(session.viewPlayStats.isEmpty())
        assertTrue(session.homePlayStats.isEmpty())
        val initialHomeMixTracks = session.homePlaylists.map { it.tracks.map { t -> t.id } }

        // Start playing track 0 -> playStats updates immediately, but viewPlayStats and homePlayStats stay frozen while playing
        session.playTrackInContext(tracks[0], tracks)
        assertTrue(session.isPlaying)
        assertEquals(1, session.playStats[tracks[0].id]?.playCount)
        assertNull(session.viewPlayStats[tracks[0].id])
        assertNull(session.homePlayStats[tracks[0].id])

        // Simulate playback ticks -> playStats accumulates time, viewPlayStats & homePlaylists remain unchanged
        session.recordTrackPlayStats(tracks[0].id, addedPlayTimeMs = 5_000L)
        assertEquals(5_000L, session.playStats[tracks[0].id]?.totalPlayTimeMs)
        assertNull(session.viewPlayStats[tracks[0].id])
        assertEquals(initialHomeMixTracks, session.homePlaylists.map { it.tracks.map { t -> t.id } })

        // Switching tabs or changing sort order snapshots the latest playStats into viewPlayStats
        session.updateTab(MusicLibraryTab.PLAYLISTS)
        assertEquals(1, session.viewPlayStats[tracks[0].id]?.playCount)
        assertEquals(5_000L, session.viewPlayStats[tracks[0].id]?.totalPlayTimeMs)
        // Home play stats remain frozen until refreshHomePlaylists() is called
        assertNull(session.homePlayStats[tracks[0].id])
        session.refreshHomePlaylists()
        assertEquals(1, session.homePlayStats[tracks[0].id]?.playCount)
      } finally {
        session.release()
      }
    } finally {
      MusicPlayerEngine.clearTrackMetadataCache()
      tmpDir.deleteRecursively()
    }
  }

  @Test
  fun bluetoothDisconnect_andSystemMediaControls_pauseAndControlPlaybackCorrectly() {
    // 1. Verify Bluetooth audio device type and broadcast disconnect classification
    assertTrue(MusicPlayerEngine.isBluetoothAudioDeviceType(android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP))
    assertTrue(MusicPlayerEngine.isBluetoothAudioDeviceType(android.media.AudioDeviceInfo.TYPE_BLUETOOTH_SCO))
    assertTrue(MusicPlayerEngine.isBluetoothAudioDeviceType(26)) // TYPE_BLE_HEADSET
    assertFalse(MusicPlayerEngine.isBluetoothAudioDeviceType(android.media.AudioDeviceInfo.TYPE_BUILTIN_SPEAKER))

    assertTrue(
      MusicPlayerEngine.shouldPauseOnAudioDisconnectBroadcast(
        action = android.media.AudioManager.ACTION_AUDIO_BECOMING_NOISY,
      )
    )
    assertTrue(
      MusicPlayerEngine.shouldPauseOnAudioDisconnectBroadcast(
        action = android.bluetooth.BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED,
        bluetoothState = android.bluetooth.BluetoothProfile.STATE_DISCONNECTED,
        previousBluetoothState = android.bluetooth.BluetoothProfile.STATE_CONNECTED,
      )
    )
    assertTrue(
      MusicPlayerEngine.shouldPauseOnAudioDisconnectBroadcast(
        action = android.bluetooth.BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED,
        bluetoothState = android.bluetooth.BluetoothProfile.STATE_DISCONNECTING,
        previousBluetoothState = android.bluetooth.BluetoothProfile.STATE_CONNECTED,
      )
    )
    assertTrue(
      MusicPlayerEngine.shouldPauseOnAudioDisconnectBroadcast(
        action = android.bluetooth.BluetoothDevice.ACTION_ACL_DISCONNECTED,
      )
    )
    assertFalse(
      MusicPlayerEngine.shouldPauseOnAudioDisconnectBroadcast(
        action = android.bluetooth.BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED,
        bluetoothState = android.bluetooth.BluetoothProfile.STATE_CONNECTED,
        previousBluetoothState = android.bluetooth.BluetoothProfile.STATE_CONNECTING,
      )
    )

    val tracks = MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS
    val session = MusicPlaybackSession(context = null, initialTracks = tracks)
    try {
      // Initially no track is loaded -> system media control state is inactive
      assertFalse(session.systemMediaControlState.isActive)
      assertFalse(session.onBluetoothHeadphonesDisconnected())
      assertEquals(0, session.bluetoothDisconnectPauseCount)

      // 2. System media Play action starts playback on first library track when queue is empty
      assertTrue(session.handleMediaControlAction(MusicPlayerEngine.ACTION_MEDIA_PLAY))
      assertTrue(session.isPlaying)
      assertEquals(tracks[0].id, session.currentTrack?.id)
      assertTrue(session.systemMediaControlState.isActive)
      assertTrue(session.systemMediaControlState.isPlaying)
      assertEquals(tracks[0].title, session.systemMediaControlState.title)
      assertEquals(tracks[0].artist, session.systemMediaControlState.artist)
      assertEquals(tracks[0].album, session.systemMediaControlState.album)

      // 3. Disconnecting Bluetooth headphones while playing pauses playback immediately
      assertTrue(session.onBluetoothHeadphonesDisconnected())
      assertFalse(session.isPlaying)
      assertFalse(session.systemMediaControlState.isPlaying)
      assertEquals(1, session.bluetoothDisconnectPauseCount)

      // A second disconnect while already paused is a no-op
      assertFalse(session.onBluetoothHeadphonesDisconnected())
      assertEquals(1, session.bluetoothDisconnectPauseCount)

      // 4. Hardware / Bluetooth AVRCP media key events and system media actions control playback
      assertTrue(session.handleMediaKeyEvent(android.view.KeyEvent.KEYCODE_MEDIA_PLAY))
      assertTrue(session.isPlaying)
      assertTrue(session.systemMediaControlState.isPlaying)

      assertTrue(session.handleMediaKeyEvent(android.view.KeyEvent.KEYCODE_MEDIA_NEXT))
      assertEquals(tracks[1].id, session.currentTrack?.id)
      assertEquals(tracks[1].title, session.systemMediaControlState.title)

      // Seek and playback speed updates propagate to system media state
      session.seekToPositionMs(6_500L)
      assertEquals(6_500L, session.currentPositionMs)
      assertEquals(6_500L, session.systemMediaControlState.positionMs)

      session.setPlaybackSpeedValue(1.5f)
      assertEquals(1.5f, session.playbackSpeed, 0.001f)
      assertEquals(1.5f, session.systemMediaControlState.playbackSpeed, 0.001f)

      // Toggle favorite via system media control custom action (strictly for the individual song, not artist/album)
      session.toggleFavoriteArtist(tracks[1].artist)
      session.toggleFavoriteAlbum(tracks[1].album, tracks[1].artist)
      assertFalse(session.systemMediaControlState.isFavorite)
      assertEquals(
        dev.knoir.toolbox.R.drawable.ic_media_favorite_off,
        session.systemMediaControlState.favoriteIconRes,
      )

      assertTrue(session.handleMediaControlAction(MusicPlayerEngine.ACTION_MEDIA_TOGGLE_FAVORITE))
      assertTrue(tracks[1].id in session.favoriteIds)
      assertTrue(session.systemMediaControlState.isFavorite)
      assertEquals(
        dev.knoir.toolbox.R.drawable.ic_media_favorite_on,
        session.systemMediaControlState.favoriteIconRes,
      )

      // Shuffle (left) and Star / Favorite (right) buttons flank playback controls and reflect state in icons
      assertEquals(
        listOf(
          MusicPlayerEngine.ACTION_MEDIA_CYCLE_SHUFFLE,
          MusicPlayerEngine.ACTION_MEDIA_TOGGLE_FAVORITE,
        ),
        session.systemMediaControlState.customActionIds,
      )
      assertEquals(MusicShuffleMode.OFF, session.systemMediaControlState.shuffleMode)
      assertEquals(
        dev.knoir.toolbox.R.drawable.ic_media_shuffle_off,
        session.systemMediaControlState.shuffleIconRes,
      )
      assertTrue(session.handleMediaControlAction(MusicPlayerEngine.ACTION_MEDIA_CYCLE_SHUFFLE))
      assertEquals(MusicShuffleMode.SHUFFLE, session.systemMediaControlState.shuffleMode)
      assertEquals(
        dev.knoir.toolbox.R.drawable.ic_media_shuffle_on,
        session.systemMediaControlState.shuffleIconRes,
      )
      assertTrue(session.handleMediaControlAction(MusicPlayerEngine.ACTION_MEDIA_CYCLE_SHUFFLE))
      assertEquals(MusicShuffleMode.SMART_SHUFFLE, session.systemMediaControlState.shuffleMode)
      assertEquals(
        dev.knoir.toolbox.R.drawable.ic_media_shuffle_smart,
        session.systemMediaControlState.shuffleIconRes,
      )
      assertTrue(session.handleMediaControlAction(MusicPlayerEngine.ACTION_MEDIA_CYCLE_SHUFFLE))
      assertEquals(MusicShuffleMode.OFF, session.systemMediaControlState.shuffleMode)
      assertEquals(
        dev.knoir.toolbox.R.drawable.ic_media_shuffle_off,
        session.systemMediaControlState.shuffleIconRes,
      )

      assertEquals(MusicRepeatMode.OFF, session.systemMediaControlState.repeatMode)
      assertEquals(
        dev.knoir.toolbox.R.drawable.ic_media_repeat_off,
        session.systemMediaControlState.repeatIconRes,
      )
      assertTrue(session.handleMediaControlAction(MusicPlayerEngine.ACTION_MEDIA_CYCLE_REPEAT))
      assertEquals(MusicRepeatMode.REPEAT_ALL, session.systemMediaControlState.repeatMode)
      assertEquals(
        dev.knoir.toolbox.R.drawable.ic_media_repeat_all,
        session.systemMediaControlState.repeatIconRes,
      )
      assertTrue(session.handleMediaControlAction(MusicPlayerEngine.ACTION_MEDIA_CYCLE_REPEAT))
      assertEquals(MusicRepeatMode.REPEAT_ONE, session.systemMediaControlState.repeatMode)
      assertEquals(
        dev.knoir.toolbox.R.drawable.ic_media_repeat_one,
        session.systemMediaControlState.repeatIconRes,
      )
      assertTrue(session.handleMediaControlAction(MusicPlayerEngine.ACTION_MEDIA_CYCLE_REPEAT))
      assertEquals(MusicRepeatMode.OFF, session.systemMediaControlState.repeatMode)
      assertEquals(
        dev.knoir.toolbox.R.drawable.ic_media_repeat_off,
        session.systemMediaControlState.repeatIconRes,
      )

      // Expanding full player from system media player launch keeps playback active and opens full player view
      assertFalse(session.isPlayerExpanded)
      session.expandFullPlayer()
      assertTrue(session.isPlayerExpanded)
      assertTrue(session.isPlaying)

      // Pause via media button
      assertTrue(session.handleMediaKeyEvent(android.view.KeyEvent.KEYCODE_MEDIA_PAUSE))
      assertFalse(session.isPlaying)
      assertFalse(session.systemMediaControlState.isPlaying)

      // 5. External app playing in Android system media player drives activeTrackPalette and isMusicPlaying
      val externalInfo = MusicPlayerEngine.updateExternalSystemMediaFromMetadata(
        title = "Midnight City",
        artist = "M83",
        album = "Hurry Up, We're Dreaming",
        sourcePackage = "com.spotify.music",
        sourceAppName = "Spotify",
        isPlaying = true,
        notificationColorRgb = 0x1DB954,
      )
      assertTrue(MusicPlayerEngine.isMusicPlaying)
      assertEquals(externalInfo.palette.dominantHex, MusicPlayerEngine.activeTrackPalette.dominantHex)
      assertEquals("#1DB954", MusicPlayerEngine.activeTrackPalette.dominantHex)
      assertEquals("Midnight City", MusicPlayerEngine.activeSystemMediaInfo?.title)
      assertEquals("Spotify", MusicPlayerEngine.activeSystemMediaInfo?.sourceAppName)
      assertTrue(MusicPlayerEngine.activeSystemMediaInfo?.isExternalApp == true)

      // Pausing external media stops isMusicPlaying, while activeTrackPalette and activeSystemMediaInfo
      // still reflect the external media session over an unplayed/paused internal track
      MusicPlayerEngine.updateExternalSystemMediaSession(externalInfo.copy(isPlaying = false))
      assertFalse(MusicPlayerEngine.isMusicPlaying)
      assertEquals("#1DB954", MusicPlayerEngine.activeTrackPalette.dominantHex)
      assertEquals("Midnight City", MusicPlayerEngine.activeSystemMediaInfo?.title)
      assertTrue(MusicPlayerEngine.activeSystemMediaInfo?.isExternalApp == true)

      // Active playback states (PLAYING, BUFFERING, SKIPPING_TO_NEXT, CONNECTING, etc.) are recognized
      assertTrue(MusicPlayerEngine.isPlaybackStateActive(android.media.session.PlaybackState.STATE_PLAYING))
      assertTrue(MusicPlayerEngine.isPlaybackStateActive(android.media.session.PlaybackState.STATE_BUFFERING))
      assertTrue(MusicPlayerEngine.isPlaybackStateActive(android.media.session.PlaybackState.STATE_SKIPPING_TO_NEXT))
      assertTrue(MusicPlayerEngine.isPlaybackStateActive(android.media.session.PlaybackState.STATE_CONNECTING))
      assertFalse(MusicPlayerEngine.isPlaybackStateActive(android.media.session.PlaybackState.STATE_PAUSED))
      assertFalse(MusicPlayerEngine.isPlaybackStateActive(android.media.session.PlaybackState.STATE_STOPPED))

      // 6. External system media player transport controls (Play/Pause, Seek, Next, Previous)
      val controllableInfo = MusicPlayerEngine.updateExternalSystemMediaFromMetadata(
        title = "Starboy",
        artist = "The Weeknd",
        album = "Starboy",
        genre = "Synth-Pop",
        sourcePackage = "com.spotify.music",
        sourceAppName = "Spotify",
        isPlaying = true,
        notificationColorRgb = 0xE50914,
        durationMs = 230_000L,
        positionMs = 45_000L,
        positionUpdateElapsedRealtimeMs = 10_000L,
      )
      assertEquals(230_000L, controllableInfo.durationMs)
      assertEquals(45_000L, controllableInfo.positionMs)
      assertTrue(controllableInfo.canSeek)
      assertEquals(50_000L, MusicPlayerEngine.currentExternalSystemMediaPositionMs(15_000L))

      // Toggle Play/Pause pauses external session
      assertTrue(MusicPlayerEngine.toggleExternalSystemMediaPlayPause())
      assertEquals("PAUSE", MusicPlayerEngine.externalSystemMediaLastDispatchedAction)
      assertFalse(MusicPlayerEngine.externalSystemMediaInfo?.isPlaying == true)

      // Toggle Play/Pause resumes external session
      assertTrue(MusicPlayerEngine.toggleExternalSystemMediaPlayPause())
      assertEquals("PLAY", MusicPlayerEngine.externalSystemMediaLastDispatchedAction)
      assertTrue(MusicPlayerEngine.externalSystemMediaInfo?.isPlaying == true)

      // Seek updates external position
      assertTrue(MusicPlayerEngine.seekExternalSystemMediaTo(120_000L))
      assertEquals("SEEK:120000", MusicPlayerEngine.externalSystemMediaLastDispatchedAction)
      assertEquals(120_000L, MusicPlayerEngine.externalSystemMediaInfo?.positionMs)

      // Skip Next and Skip Previous reset position and record action
      assertTrue(MusicPlayerEngine.skipExternalSystemMediaToNext())
      assertEquals("NEXT", MusicPlayerEngine.externalSystemMediaLastDispatchedAction)
      assertEquals(0L, MusicPlayerEngine.externalSystemMediaInfo?.positionMs)

      assertTrue(MusicPlayerEngine.skipExternalSystemMediaToPrevious())
      assertEquals("PREVIOUS", MusicPlayerEngine.externalSystemMediaLastDispatchedAction)

      // 7. Resolving external media source package (directly from sourcePackage or fallback from sourceAppName)
      assertEquals("com.spotify.music", MusicPlayerEngine.resolveExternalSystemMediaPackage())
      MusicPlayerEngine.updateExternalSystemMediaFromMetadata(
        title = "Veridis Quo",
        artist = "Daft Punk",
        album = "Discovery",
        genre = "French House",
        sourcePackage = "",
        sourceAppName = "YouTube Music",
        isPlaying = true,
      )
      assertEquals(
        "com.google.android.apps.youtube.music",
        MusicPlayerEngine.resolveExternalSystemMediaPackage(),
      )
    } finally {
      MusicPlayerEngine.updateExternalSystemMediaSession(null)
      session.release()
    }
  }

  @Test
  fun starringSongUpdatesFavoriteIdsImmediatelyAndRecalculatesPlaylistsInBackground() = kotlinx.coroutines.runBlocking {
    val tracks = MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS
    val session = MusicPlaybackSession(
      context = null,
      isInspection = true,
      initialTracks = tracks,
    )
    try {
      val firstTrack = tracks[0]
      val secondTrack = tracks[1]
      assertFalse(firstTrack.id in session.favoriteIds)
      assertTrue(session.favoritesPlaylist.tracks.isEmpty())

      // Star first song: favoriteIds updates immediately, and background task updates playlists
      session.toggleFavorite(firstTrack.id)
      assertTrue(firstTrack.id in session.favoriteIds)
      session.awaitBackgroundRecalculations()

      assertEquals(listOf(firstTrack.id), session.favoritesPlaylist.tracks.map { it.id })
      assertTrue(session.favoritesPlaylist.containsTrack(firstTrack.id))
      assertFalse(session.favoritesPlaylist.containsTrack(secondTrack.id))
      assertEquals(
        listOf(firstTrack.id),
        session.basePlaylists.first { it.isFavorites }.tracks.map { it.id },
      )
      assertEquals(6, session.homePlaylists.size)

      // Star second song and unstar first song
      session.toggleFavorite(secondTrack.id)
      session.toggleFavorite(firstTrack.id)
      assertFalse(firstTrack.id in session.favoriteIds)
      assertTrue(secondTrack.id in session.favoriteIds)
      session.awaitBackgroundRecalculations()

      assertEquals(listOf(secondTrack.id), session.favoritesPlaylist.tracks.map { it.id })
      assertTrue(session.favoritesPlaylist.containsTrack(secondTrack.id))
      assertFalse(session.favoritesPlaylist.containsTrack(firstTrack.id))
    } finally {
      session.release()
    }
  }

  @Test
  fun preferredMusicApps_supportsInstalledStreamingCatalogCustomLinksAndSerialization() {
    try {
      // Without installed packages on a null context, only installed streaming apps are listed (empty)
      assertTrue(MusicPlayerEngine.discoverPopularStreamingApps(context = null).isEmpty())

      // When streaming apps are installed, only the installed ones are returned
      MusicPlayerEngine.installedStreamingAppsOverrideForTest =
        MusicPlayerEngine.POPULAR_STREAMING_MUSIC_APPS.filter { it.id in setOf("spotify", "youtube_music", "tidal") }

      val installedPopular = MusicPlayerEngine.discoverPopularStreamingApps(context = null)
      assertEquals(listOf("spotify", "youtube_music", "tidal"), installedPopular.map { it.id })
      assertTrue(installedPopular.all { it.isInstalled })

      val custom = MusicPlayerEngine.createCustomPreferredMusicAppLink(
        label = "Plexamp",
        packageOrUrl = "tv.plex.labs.plexamp",
      )
      assertTrue(custom.isCustom)
      assertEquals("Plexamp", custom.label)
      assertEquals("tv.plex.labs.plexamp", custom.packageName)

      val serialized = MusicPlayerEngine.serializePreferredMusicApps(
        listOf(installedPopular.first(), custom)
      )
      val deserialized = MusicPlayerEngine.deserializePreferredMusicApps(serialized)
      assertEquals(2, deserialized.size)
      assertEquals(installedPopular.first().id, deserialized[0].id)
      assertEquals(custom.id, deserialized[1].id)
      assertEquals("Plexamp", deserialized[1].label)
      assertTrue(deserialized[1].isCustom)
    } finally {
      MusicPlayerEngine.installedStreamingAppsOverrideForTest = null
    }
  }

  @Test
  fun preferredMusicApps_movePreferredMusicApp_reordersAndBoundsChecks() {
    val session = MusicPlaybackSession(
      context = null,
      isInspection = true,
      initialTracks = emptyList(),
    )
    val spotify = MusicPlayerEngine.POPULAR_STREAMING_MUSIC_APPS.first { it.id == "spotify" }
    val ytMusic = MusicPlayerEngine.POPULAR_STREAMING_MUSIC_APPS.first { it.id == "youtube_music" }
    val tidal = MusicPlayerEngine.POPULAR_STREAMING_MUSIC_APPS.first { it.id == "tidal" }

    session.addPreferredMusicApp(spotify)
    session.addPreferredMusicApp(ytMusic)
    session.addPreferredMusicApp(tidal)
    assertEquals(listOf("spotify", "youtube_music", "tidal"), session.preferredMusicApps.map { it.id })

    // Cannot move first item left or last item right
    assertFalse(session.movePreferredMusicApp("spotify", -1))
    assertFalse(session.movePreferredMusicApp("tidal", 1))

    // Move YouTube Music left -> becomes first
    assertTrue(session.movePreferredMusicApp("youtube_music", -1))
    assertEquals(listOf("youtube_music", "spotify", "tidal"), session.preferredMusicApps.map { it.id })

    // Move Spotify right -> becomes last
    assertTrue(session.movePreferredMusicApp("spotify", 1))
    assertEquals(listOf("youtube_music", "tidal", "spotify"), session.preferredMusicApps.map { it.id })
  }

  @Test
  fun scopedStorage_customFolders_andPerSectionSavedSortsWorkCorrectly() = kotlinx.coroutines.runBlocking {
    val tracks = MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS
    val session = MusicPlaybackSession(
      context = null,
      isInspection = true,
      initialTracks = tracks,
      initialTab = MusicLibraryTab.HOME,
      initialGrantedFolderPaths = emptySet(),
    )
    try {
      // 1. Scoped storage initially locked when /Music permission is not granted
      assertFalse(session.isMusicFolderGranted)
      assertNull(session.pendingPermissionFolderPath)

      // Tapping a navigation tab while locked requests /Music permission prompt instead of switching tabs
      session.updateTab(MusicLibraryTab.SONGS)
      assertEquals(MusicLibraryTab.HOME, session.selectedTab)
      assertEquals("/Music", session.pendingPermissionFolderPath)

      // Granting /Music unlocks navigation
      session.grantFolderAccess(MusicPlayerEngine.DEFAULT_MUSIC_SCOPED_FOLDER)
      assertTrue(session.isMusicFolderGranted)
      assertNull(session.pendingPermissionFolderPath)

      // 2. Default sort on Home is RANDOM and "Save for home" is pre-checked
      assertEquals(MusicLibraryTab.HOME, session.selectedTab)
      assertEquals(MusicSortOrder.RANDOM, session.sortOrder)
      assertTrue(session.isSortSavedForCurrentScope)
      assertEquals("Save for home", session.currentSortSaveLabel)

      // Switching to Songs falls back to global default sort (TITLE_ASC) with "Save for songs" unchecked
      session.updateTab(MusicLibraryTab.SONGS)
      assertEquals(MusicLibraryTab.SONGS, session.selectedTab)
      assertEquals(MusicSortOrder.TITLE_ASC, session.sortOrder)
      assertFalse(session.isSortSavedForCurrentScope)
      assertEquals("Save for songs", session.currentSortSaveLabel)

      // Check "Save for songs" and set sort to DURATION_DESC
      session.setSaveSortForCurrentScope(true)
      assertTrue(session.isSortSavedForCurrentScope)
      session.updateSortOrder(MusicSortOrder.DURATION_DESC)
      assertEquals(MusicSortOrder.DURATION_DESC, session.sortOrder)

      // Check other section labels: playlists, albums, artists, genre
      session.updateTab(MusicLibraryTab.PLAYLISTS)
      assertEquals("Save for playlists", session.currentSortSaveLabel)
      assertEquals(MusicSortOrder.TITLE_ASC, session.sortOrder)

      session.updateTab(MusicLibraryTab.ALBUMS)
      assertEquals("Save for albums", session.currentSortSaveLabel)

      session.updateTab(MusicLibraryTab.ARTISTS)
      assertEquals("Save for artists", session.currentSortSaveLabel)

      session.updateTab(MusicLibraryTab.GENRES)
      assertEquals("Save for genre", session.currentSortSaveLabel)

      // Returning to Home restores saved RANDOM sort; returning to Songs restores saved DURATION_DESC sort
      session.updateTab(MusicLibraryTab.HOME)
      assertEquals(MusicSortOrder.RANDOM, session.sortOrder)
      assertTrue(session.isSortSavedForCurrentScope)

      session.updateTab(MusicLibraryTab.SONGS)
      assertEquals(MusicSortOrder.DURATION_DESC, session.sortOrder)
      assertTrue(session.isSortSavedForCurrentScope)

      // 3. Adding and removing a custom folder pill, and "Save for folder" sort option
      val customFolder = MusicFolder(
        folderName = "SynthwaveVault",
        displayPath = "/Music/SynthwaveVault",
        isCustom = true,
      )
      session.addCustomFolder(customFolder)
      assertEquals(1, session.customFolders.size)
      assertEquals(customFolder.folderPath, session.selectedCustomFolderPath)
      assertEquals("Save for folder", session.currentSortSaveLabel)
      assertFalse(session.isSortSavedForCurrentScope)

      session.setSaveSortForCurrentScope(true)
      session.updateSortOrder(MusicSortOrder.YEAR_DESC)
      assertTrue(session.isSortSavedForCurrentScope)
      assertEquals(MusicSortOrder.YEAR_DESC, session.sortOrder)

      // Removing the custom folder clears selection and restores active tab sort
      session.removeCustomFolder(customFolder)
      assertTrue(session.customFolders.isEmpty())
      assertNull(session.selectedCustomFolderPath)
      assertEquals(MusicLibraryTab.SONGS, session.selectedTab)
      assertEquals(MusicSortOrder.DURATION_DESC, session.sortOrder)
    } finally {
      session.release()
    }
  }

  @Test
  fun groupAndSort_supportsSongsGroupingByAlbumArtistGenre_andAlbumsGroupingByArtistGenre() {
    val tracks = MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS
    val albums = MusicPlayerEngine.buildAlbums(tracks)

    // 1. Available group options per section
    assertTrue(MusicPlayerEngine.availableGroupOptions(MusicLibraryTab.HOME).isEmpty())
    assertTrue(MusicPlayerEngine.availableGroupOptions(MusicLibraryTab.PLAYLISTS).isEmpty())
    assertTrue(MusicPlayerEngine.availableGroupOptions(MusicLibraryTab.ARTISTS).isEmpty())
    assertTrue(MusicPlayerEngine.availableGroupOptions(MusicLibraryTab.GENRES).isEmpty())

    assertEquals(
      listOf(
        MusicGroupOption.ALBUM,
        MusicGroupOption.ARTIST,
        MusicGroupOption.GENRE,
        MusicGroupOption.YEAR,
        MusicGroupOption.NONE,
      ),
      MusicPlayerEngine.availableGroupOptions(MusicLibraryTab.SONGS),
    )
    assertEquals(
      listOf(
        MusicGroupOption.ALBUM,
        MusicGroupOption.ARTIST,
        MusicGroupOption.GENRE,
        MusicGroupOption.YEAR,
        MusicGroupOption.NONE,
      ),
      MusicPlayerEngine.availableGroupOptions(
        selectedTab = MusicLibraryTab.HOME,
        selectedCustomFolderPath = "/Music/SynthwaveVault",
      ),
    )
    assertEquals(
      listOf(
        MusicGroupOption.ARTIST,
        MusicGroupOption.GENRE,
        MusicGroupOption.YEAR,
        MusicGroupOption.NONE,
      ),
      MusicPlayerEngine.availableGroupOptions(MusicLibraryTab.ALBUMS),
    )

    // 2. Grouping songs by None, Album, Artist, Genre, and Year
    val songsNone = MusicPlayerEngine.groupAndSortTracks(
      tracks = tracks,
      groupOption = MusicGroupOption.NONE,
      sortOrder = MusicSortOrder.TITLE_ASC,
    )
    assertEquals(1, songsNone.size)
    assertEquals("", songsNone.first().title)
    assertEquals(tracks.size, songsNone.first().tracks.size)

    val songsByAlbum = MusicPlayerEngine.groupAndSortTracks(
      tracks = tracks,
      groupOption = MusicGroupOption.ALBUM,
      sortOrder = MusicSortOrder.TITLE_ASC,
    )
    assertTrue(songsByAlbum.size > 1)
    assertEquals(
      songsByAlbum.map { it.title },
      songsByAlbum.map { it.title }.sortedWith(String.CASE_INSENSITIVE_ORDER),
    )
    assertEquals(tracks.size, songsByAlbum.sumOf { it.tracks.size })
    assertTrue(songsByAlbum.all { group -> group.tracks.all { it.album == group.title } })

    val songsByArtist = MusicPlayerEngine.groupAndSortTracks(
      tracks = tracks,
      groupOption = MusicGroupOption.ARTIST,
      sortOrder = MusicSortOrder.TITLE_ASC,
    )
    assertTrue(songsByArtist.size > 1)
    assertEquals(tracks.size, songsByArtist.sumOf { it.tracks.size })
    assertTrue(songsByArtist.all { group -> group.tracks.all { it.artist == group.title } })

    val songsByGenre = MusicPlayerEngine.groupAndSortTracks(
      tracks = tracks,
      groupOption = MusicGroupOption.GENRE,
      sortOrder = MusicSortOrder.TITLE_ASC,
    )
    assertTrue(songsByGenre.size > 1)
    assertEquals(tracks.size, songsByGenre.sumOf { it.tracks.size })
    assertTrue(songsByGenre.all { group -> group.tracks.all { it.genre == group.title } })

    val songsByYear = MusicPlayerEngine.groupAndSortTracks(
      tracks = tracks,
      groupOption = MusicGroupOption.YEAR,
      sortOrder = MusicSortOrder.TITLE_ASC,
    )
    assertTrue(songsByYear.size > 1)
    assertEquals(
      songsByYear.map { it.title.toInt() },
      songsByYear.map { it.title.toInt() }.sortedDescending(),
    )
    assertEquals(tracks.size, songsByYear.sumOf { it.tracks.size })
    assertTrue(songsByYear.all { group -> group.tracks.all { it.year.toString() == group.title } })

    // 3. Grouping albums by None, Artist, Genre, and Year
    val albumsNone = MusicPlayerEngine.groupAndSortAlbums(
      albums = albums,
      groupOption = MusicGroupOption.NONE,
      sortOrder = MusicSortOrder.TITLE_ASC,
    )
    assertEquals(1, albumsNone.size)
    assertEquals("", albumsNone.first().title)
    assertEquals(albums.size, albumsNone.first().albums.size)

    val albumsByArtist = MusicPlayerEngine.groupAndSortAlbums(
      albums = albums,
      groupOption = MusicGroupOption.ARTIST,
      sortOrder = MusicSortOrder.TITLE_ASC,
    )
    assertTrue(albumsByArtist.size > 1)
    assertEquals(albums.size, albumsByArtist.sumOf { it.albums.size })
    assertTrue(albumsByArtist.all { group -> group.albums.all { it.artist == group.title } })

    val albumsByGenre = MusicPlayerEngine.groupAndSortAlbums(
      albums = albums,
      groupOption = MusicGroupOption.GENRE,
      sortOrder = MusicSortOrder.TITLE_ASC,
    )
    assertTrue(albumsByGenre.size > 1)
    assertEquals(albums.size, albumsByGenre.sumOf { it.albums.size })
    assertTrue(albumsByGenre.all { group -> group.albums.all { it.genre == group.title } })

    val albumsByYear = MusicPlayerEngine.groupAndSortAlbums(
      albums = albums,
      groupOption = MusicGroupOption.YEAR,
      sortOrder = MusicSortOrder.TITLE_ASC,
    )
    assertTrue(albumsByYear.size > 1)
    assertEquals(
      albumsByYear.map { it.title.toInt() },
      albumsByYear.map { it.title.toInt() }.sortedDescending(),
    )
    assertEquals(albums.size, albumsByYear.sumOf { it.albums.size })
    assertTrue(albumsByYear.all { group -> group.albums.all { it.year.toString() == group.title } })

    // 4. Session per-section group & sort persistence and coercion across sections
    val session = MusicPlaybackSession(
      context = null,
      isInspection = true,
      initialTracks = tracks,
      initialTab = MusicLibraryTab.SONGS,
      initialGrantedFolderPaths = setOf("/Music"),
    )
    try {
      assertEquals(MusicGroupOption.NONE, session.groupOption)
      session.setSaveSortForCurrentScope(true)
      session.updateGroupOption(MusicGroupOption.ALBUM)
      session.updateSortOrder(MusicSortOrder.DURATION_DESC)
      assertEquals(MusicGroupOption.ALBUM, session.groupOption)
      assertEquals(MusicSortOrder.DURATION_DESC, session.sortOrder)

      // Switching to Albums tab resets group to NONE (or default) and allows grouping by Artist or Genre
      session.updateTab(MusicLibraryTab.ALBUMS)
      assertEquals(MusicGroupOption.NONE, session.groupOption)
      // Attempt to group by ALBUM in Albums view coerces to NONE
      session.updateGroupOption(MusicGroupOption.ALBUM)
      assertEquals(MusicGroupOption.NONE, session.groupOption)
      // Group by GENRE in Albums view succeeds
      session.setSaveSortForCurrentScope(true)
      session.updateGroupOption(MusicGroupOption.GENRE)
      assertEquals(MusicGroupOption.GENRE, session.groupOption)

      // Switching back to Songs restores saved ALBUM group option and DURATION_DESC sort
      session.updateTab(MusicLibraryTab.SONGS)
      assertEquals(MusicGroupOption.ALBUM, session.groupOption)
      assertEquals(MusicSortOrder.DURATION_DESC, session.sortOrder)

      // Switching back to Albums restores saved GENRE group option
      session.updateTab(MusicLibraryTab.ALBUMS)
      assertEquals(MusicGroupOption.GENRE, session.groupOption)
    } finally {
      session.release()
    }
  }

  @Test
  fun renameTrackArtistAlbumAndGenre_adjustsEmbeddedFileMetadataInBackgroundTask() = kotlinx.coroutines.runBlocking {
    val tempDir = java.nio.file.Files.createTempDirectory("music_rename_meta_test").toFile()
    try {
      // Create a WAV file and an MP3 file with initial metadata
      val wavBuffer = AudioEditorEngine.createSampleAudioBuffer(sampleRate = 8000, durationMs = 500L)
      val wavFile = File(tempDir, "Original Song.wav")
      assertTrue(
        AudioEditorEngine.writeWavFile(
          buffer = wavBuffer,
          outputFile = wavFile,
          metadata = AudioMetadataTags(
            title = "Original Song",
            artist = "Aurora Synth",
            album = "Midnight Odyssey",
            genre = "Synthwave",
            year = "2026",
            trackNumber = "1",
            comment = "Initial WAV tag",
          ),
        )
      )

      val mp3File = File(tempDir, "Second Track.mp3")
      mp3File.writeBytes(ByteArray(256) { (it and 0xFF).toByte() })
      assertTrue(
        AudioEditorEngine.writeAudioMetadata(
          file = mp3File,
          metadata = AudioMetadataTags(
            title = "Second Track",
            artist = "Aurora Synth",
            album = "Midnight Odyssey",
            genre = "Synthwave",
            year = "2026",
            trackNumber = "2",
            comment = "Initial MP3 tag",
          ),
        )
      )

      val track1 = MusicPlayerEngine.buildTrackFromFile(wavFile, inspectMetadataRetriever = false)
      val track2 = MusicPlayerEngine.buildTrackFromFile(mp3File, inspectMetadataRetriever = false)
      assertEquals("Original Song", track1.title)
      assertEquals("Aurora Synth", track1.artist)
      assertEquals("Midnight Odyssey", track1.album)
      assertEquals("Synthwave", track1.genre)
      assertEquals("Second Track", track2.title)
      assertEquals("Aurora Synth", track2.artist)
      assertEquals("Midnight Odyssey", track2.album)
      assertEquals("Synthwave", track2.genre)

      val session = MusicPlaybackSession(
        context = null,
        isInspection = true,
        initialTracks = listOf(track1, track2),
      )
      try {
        // 1. Rename track1 ("Original Song" -> "Crystal Horizon")
        val renamedTrack = session.renameTrack(track1, "Crystal Horizon")
        assertNotNull(renamedTrack)
        session.awaitPendingMetadataUpdates()

        val renamedWavFile = renamedTrack!!.file
        assertNotNull(renamedWavFile)
        assertTrue(renamedWavFile!!.exists())
        assertEquals("Crystal Horizon.wav", renamedWavFile.name)

        val wavMetaAfterTrackRename = AudioEditorEngine.readAudioMetadata(renamedWavFile)
        assertEquals("Crystal Horizon", wavMetaAfterTrackRename.title)
        assertEquals("Aurora Synth", wavMetaAfterTrackRename.artist)
        assertEquals("Midnight Odyssey", wavMetaAfterTrackRename.album)
        assertEquals("Synthwave", wavMetaAfterTrackRename.genre)
        assertEquals("Initial WAV tag", wavMetaAfterTrackRename.comment)

        // 2. Rename Artist ("Aurora Synth" -> "Aurora Prime") across both WAV and MP3 files
        val artistUpdatedCount = session.renameArtist("Aurora Synth", "Aurora Prime")
        assertEquals(2, artistUpdatedCount)
        session.awaitPendingMetadataUpdates()

        assertEquals("Aurora Prime", AudioEditorEngine.readAudioMetadata(renamedWavFile).artist)
        assertEquals("Aurora Prime", AudioEditorEngine.readAudioMetadata(mp3File).artist)

        // 3. Rename Album ("Midnight Odyssey" -> "Solaris") across both files
        val albumUpdatedCount = session.renameAlbum("Midnight Odyssey", "Aurora Prime", "Solaris")
        assertEquals(2, albumUpdatedCount)
        session.awaitPendingMetadataUpdates()

        assertEquals("Solaris", AudioEditorEngine.readAudioMetadata(renamedWavFile).album)
        assertEquals("Solaris", AudioEditorEngine.readAudioMetadata(mp3File).album)

        // 4. Rename Genre ("Synthwave" -> "Outrun") across both files
        val genreUpdatedCount = session.renameGenre("Synthwave", "Outrun")
        assertEquals(2, genreUpdatedCount)
        session.awaitPendingMetadataUpdates()

        val finalWavTags = AudioEditorEngine.readAudioMetadata(renamedWavFile)
        assertEquals("Crystal Horizon", finalWavTags.title)
        assertEquals("Aurora Prime", finalWavTags.artist)
        assertEquals("Solaris", finalWavTags.album)
        assertEquals("Outrun", finalWavTags.genre)

        val finalMp3Tags = AudioEditorEngine.readAudioMetadata(mp3File)
        assertEquals("Second Track", finalMp3Tags.title)
        assertEquals("Aurora Prime", finalMp3Tags.artist)
        assertEquals("Solaris", finalMp3Tags.album)
        assertEquals("Outrun", finalMp3Tags.genre)
        assertEquals("Initial MP3 tag", finalMp3Tags.comment)

        // Re-scanning files from disk reflects all updated metadata tags
        MusicPlayerEngine.clearTrackMetadataCache()
        val rescanned1 = MusicPlayerEngine.buildTrackFromFile(renamedWavFile, inspectMetadataRetriever = false)
        val rescanned2 = MusicPlayerEngine.buildTrackFromFile(mp3File, inspectMetadataRetriever = false)
        assertEquals("Crystal Horizon", rescanned1.title)
        assertEquals("Aurora Prime", rescanned1.artist)
        assertEquals("Solaris", rescanned1.album)
        assertEquals("Outrun", rescanned1.genre)
        assertEquals("Second Track", rescanned2.title)
        assertEquals("Aurora Prime", rescanned2.artist)
        assertEquals("Solaris", rescanned2.album)
        assertEquals("Outrun", rescanned2.genre)
      } finally {
        session.release()
      }
    } finally {
      tempDir.deleteRecursively()
    }
  }

  @Test
  fun extractPaletteFromPixels_preservesDominantHueOnComplementarySplitAndDarkCovers() {
    // 1. Complementary split cover (60% warm crimson red #DC2626, 40% emerald green #16A34A):
    // Linear RGB averaging would blend red + green into muddy yellow/olive, whereas perceptual
    // OKLab clustering must select the true dominant crimson red and secondary emerald green.
    val width = 24
    val height = 24
    val pixels = IntArray(width * height)
    val crimsonArgb = (0xFF shl 24) or 0xDC2626
    val emeraldArgb = (0xFF shl 24) or 0x16A34A
    for (y in 0 until height) {
      for (x in 0 until width) {
        pixels[y * width + x] = if (y < 15) crimsonArgb else emeraldArgb
      }
    }

    val splitPalette = MusicPlayerEngine.extractPaletteFromPixels(pixels, width, height)
    assertTrue(
      "Dominant color should remain warm red (${splitPalette.dominantHex})",
      splitPalette.dominantColor.red > 0.75f &&
        splitPalette.dominantColor.green < 0.25f &&
        splitPalette.dominantColor.blue < 0.25f,
    )
    assertTrue(
      "Secondary color should remain emerald green (${splitPalette.secondaryHex})",
      splitPalette.secondaryColor.green > 0.55f &&
        splitPalette.secondaryColor.red < 0.20f,
    )

    // 2. Deep navy cover (#0F2547) with a vibrant gold logo (#F59E0B) occupying 10% of pixels:
    // Must not fall back to the old hardcoded purple (#5E35B1).
    val darkCoverPixels = IntArray(width * height) { (0xFF shl 24) or 0x0F2547 }
    for (i in 0 until 60) {
      darkCoverPixels[i] = (0xFF shl 24) or 0xF59E0B
    }
    val darkPalette = MusicPlayerEngine.extractPaletteFromPixels(darkCoverPixels, width, height)
    assertTrue(
      "Dominant color on deep navy cover should stay blue-dominant (${darkPalette.dominantHex})",
      darkPalette.dominantColor.blue > darkPalette.dominantColor.red,
    )
    assertTrue(
      "Accent color on deep navy cover with gold logo should pick gold (${darkPalette.accentHex})",
      darkPalette.accentColor.red > 0.80f &&
        darkPalette.accentColor.green > 0.50f &&
        darkPalette.accentColor.blue < 0.20f,
    )
  }

  @Test
  fun extractEmbeddedArtworkBytes_parsesId3v2ApicAndFlacMetadataBlockPicture() {
    val tempDir = java.nio.file.Files.createTempDirectory("music_embedded_art_parse_test").toFile()
    try {
      val fakeJpegBytes = byteArrayOf(
        0xFF.toByte(),
        0xD8.toByte(),
        0xFF.toByte(),
        0xE0.toByte(),
        0x00,
        0x10,
        'J'.code.toByte(),
        'F'.code.toByte(),
        'I'.code.toByte(),
        'F'.code.toByte(),
        0x00,
        0x01,
        0x02,
        0x03,
        0xFF.toByte(),
        0xD9.toByte(),
      )

      // 1. Build an MP3 file with an ID3v2.3 APIC frame
      val mp3File = File(tempDir, "tagged_cover.mp3")
      val mimeBytes = "image/jpeg".toByteArray(Charsets.US_ASCII)
      val apicPayload = java.io.ByteArrayOutputStream().apply {
        write(0) // ISO-8859-1 encoding
        write(mimeBytes)
        write(0) // null-terminated MIME
        write(3) // front cover picture type
        write(0) // empty description null-terminator
        write(fakeJpegBytes)
      }.toByteArray()
      val apicSize = apicPayload.size
      val id3TagBytes = java.io.ByteArrayOutputStream().apply {
        val totalTagSize = 10 + apicSize
        write(
          byteArrayOf(
            'I'.code.toByte(),
            'D'.code.toByte(),
            '3'.code.toByte(),
            3,
            0,
            0,
            ((totalTagSize shr 21) and 0x7F).toByte(),
            ((totalTagSize shr 14) and 0x7F).toByte(),
            ((totalTagSize shr 7) and 0x7F).toByte(),
            (totalTagSize and 0x7F).toByte(),
          ),
        )
        write("APIC".toByteArray(Charsets.US_ASCII))
        write(
          byteArrayOf(
            ((apicSize shr 24) and 0xFF).toByte(),
            ((apicSize shr 16) and 0xFF).toByte(),
            ((apicSize shr 8) and 0xFF).toByte(),
            (apicSize and 0xFF).toByte(),
            0,
            0,
          ),
        )
        write(apicPayload)
        write(ByteArray(32) { 0x55 })
      }.toByteArray()
      mp3File.writeBytes(id3TagBytes)

      val extractedId3Art = MusicPlayerEngine.extractEmbeddedArtworkBytes(mp3File)
      assertNotNull(extractedId3Art)
      assertTrue(fakeJpegBytes.contentEquals(extractedId3Art))

      // 2. Build a FLAC file with a METADATA_BLOCK_PICTURE (type 6)
      val flacFile = File(tempDir, "tagged_cover.flac")
      val flacPicBlock = java.nio.ByteBuffer.allocate(32 + mimeBytes.size + fakeJpegBytes.size)
        .order(java.nio.ByteOrder.BIG_ENDIAN)
        .apply {
          putInt(3) // front cover
          putInt(mimeBytes.size)
          put(mimeBytes)
          putInt(0) // empty description
          putInt(300) // width
          putInt(300) // height
          putInt(24) // depth
          putInt(0) // colors
          putInt(fakeJpegBytes.size)
          put(fakeJpegBytes)
        }.array()
      val flacBytes = java.io.ByteArrayOutputStream().apply {
        write("fLaC".toByteArray(Charsets.US_ASCII))
        val blockLen = flacPicBlock.size
        write(0x80 or 6) // isLast=true, blockType=6 (PICTURE)
        write((blockLen shr 16) and 0xFF)
        write((blockLen shr 8) and 0xFF)
        write(blockLen and 0xFF)
        write(flacPicBlock)
      }.toByteArray()
      flacFile.writeBytes(flacBytes)

      val extractedFlacArt = MusicPlayerEngine.extractEmbeddedArtworkBytes(flacFile)
      assertNotNull(extractedFlacArt)
      assertTrue(fakeJpegBytes.contentEquals(extractedFlacArt))
    } finally {
      tempDir.deleteRecursively()
    }
  }

  @Test
  fun resolveTrackPalette_doesNotPoisonExtractedPaletteCacheWithDeterministicFallbackColors() {
    val tempDir = java.nio.file.Files.createTempDirectory("music_palette_cache_isolation_test").toFile()
    MusicPlayerEngine.clearArtworkCache()
    MusicPlayerEngine.clearTrackMetadataCache()
    try {
      val albumDir = File(tempDir, "Music/WarmSunsetAlbum").apply { mkdirs() }
      val trackFile1 = File(albumDir, "01 - Warm Track.mp3").apply { writeBytes(ByteArray(128) { 1 }) }
      val trackFile2 = File(albumDir, "02 - Second Warm Track.mp3").apply { writeBytes(ByteArray(128) { 2 }) }

      // Track initially scanned with deferAlbumArt=true gets a deterministic preset color (e.g. Cyan #00B4D8),
      // which is completely opposite the actual warm crimson/orange album cover (#E63946).
      val track1 = MusicTrack(
        id = "file_${trackFile1.absolutePath}",
        title = "Warm Track",
        artist = "Solar Artist",
        album = "WarmSunsetAlbum",
        genre = "Indie",
        durationMs = 180_000L,
        file = trackFile1,
        sizeBytes = trackFile1.length(),
        lastModifiedMs = trackFile1.lastModified(),
        artworkPrimaryRgb = 0x00B4D8, // Deterministic cyan fallback (opposite of warm red cover)
        artworkSecondaryRgb = 0x7209B7,
        artworkAccentRgb = 0x4CC9F0,
        isSampleTrack = false,
      )
      val track2 = track1.copy(
        id = "file_${trackFile2.absolutePath}",
        title = "Second Warm Track",
        file = trackFile2,
        sizeBytes = trackFile2.length(),
        lastModifiedMs = trackFile2.lastModified(),
      )

      // 1. Synchronous resolveTrackPalette before bitmap decoding returns the temporary fallback
      //    without polluting the extracted paletteCache.
      val initialFallback = MusicPlayerEngine.resolveTrackPalette(track1)
      assertEquals("#00B4D8", initialFallback.dominantHex)

      // 2. Simulate album art extraction from a warm crimson/orange cover (#E63946 / #9D0208 / #FFB703)
      val warmPixels = IntArray(32 * 32) { idx ->
        when {
          idx < 700 -> (0xFF shl 24) or 0xE63946
          idx < 920 -> (0xFF shl 24) or 0x9D0208
          else -> (0xFF shl 24) or 0xFFB703
        }
      }
      val extractedWarmPalette = MusicPlayerEngine.extractPaletteFromPixels(warmPixels, 32, 32)
      assertTrue(
        "Extracted palette must be warm red, not cyan (${extractedWarmPalette.dominantHex})",
        extractedWarmPalette.dominantColor.red > 0.75f && extractedWarmPalette.dominantColor.blue < 0.35f,
      )

      // Record extracted palette into cache via reflection or package-visible flow by caching it for track1
      val recordMethod = MusicPlayerEngine::class.java.getDeclaredMethod(
        "recordExtractedPaletteForTrack",
        MusicTrack::class.java,
        AlbumArtPalette::class.java,
      ).apply { isAccessible = true }
      recordMethod.invoke(MusicPlayerEngine, track1, extractedWarmPalette)

      // 3. Subsequent resolveTrackPalette calls for both track1 and sibling track2 on the same album
      //    now return the extracted warm red album art palette rather than the opposite cyan fallback!
      val resolved1 = MusicPlayerEngine.resolveTrackPalette(track1)
      val resolved2 = MusicPlayerEngine.resolveTrackPalette(track2)
      assertEquals(extractedWarmPalette.dominantHex, resolved1.dominantHex)
      assertEquals(extractedWarmPalette.dominantHex, resolved2.dominantHex)

      // 4. Re-building track metadata from file with deferAlbumArt=true also picks up the extracted warm colors
      val rebuiltTrack1 = MusicPlayerEngine.buildTrackFromFile(
        file = trackFile1,
        inspectMetadataRetriever = false,
        deferAlbumArt = true,
      )
      // Even if buildTrackFromFile derives a different album/artist in fast pass, filePaletteKey preserves the file's extracted palette!
      assertEquals(
        extractedWarmPalette.dominantHex,
        MusicPlayerEngine.formatRgbHex(rebuiltTrack1.artworkPrimaryRgb),
      )
    } finally {
      MusicPlayerEngine.clearArtworkCache()
      MusicPlayerEngine.clearTrackMetadataCache()
      tempDir.deleteRecursively()
    }
  }

  @Test
  fun computeBoundedInSampleSize_boundsSquareAndRectangularHighResArtworkBelowBinderLimit() {
    // Square 3000x3000 cover targeting 240px for MediaMetadata / Notification IPC:
    // Decoded dimensions must never exceed 2 * targetSize (480px -> <= 921 KB ARGB_8888 before final 240px scale).
    val sampleSquare = MusicPlayerEngine.computeBoundedInSampleSize(3000, 3000, 240)
    assertTrue((3000 / sampleSquare) <= 480)

    // Borderline 718x718 cover (previously kept at inSampleSize=1 -> 2.06 MB ARGB_8888, exceeding 1 MB Binder limit):
    val sampleBorderline = MusicPlayerEngine.computeBoundedInSampleSize(718, 718, 240)
    assertTrue((718 / sampleBorderline) <= 480)

    // Wide rectangular 2560x680 banner cover (previously kept at inSampleSize=1 because halfHeight < 360 -> ~7 MB!):
    val sampleWide = MusicPlayerEngine.computeBoundedInSampleSize(2560, 680, 360)
    assertTrue(
      "Wide cover width after subsampling should be <= 720px, got ${2560 / sampleWide}",
      (2560 / sampleWide) <= 720,
    )
    assertTrue((680 / sampleWide) <= 720)
  }

  @Test
  fun recordExtractedPaletteForTrack_isSnapshotSafeAcrossBackgroundThreadsAndUpdatesActiveSession() = kotlinx.coroutines.runBlocking {
    MusicPlayerEngine.resetPlaybackSession()
    MusicPlayerEngine.clearArtworkCache()
    val tempDir = java.nio.file.Files.createTempDirectory("music_snapshot_thread_safety_test").toFile()
    try {
      val trackFile = File(tempDir, "01 - Horizon.mp3").apply { writeBytes(ByteArray(64) { 7 }) }
      val track = MusicTrack(
        id = "file_${trackFile.absolutePath}",
        title = "Horizon",
        artist = "Solaris",
        album = "Golden Hour",
        genre = "Electronic",
        durationMs = 200_000L,
        file = trackFile,
        sizeBytes = trackFile.length(),
        lastModifiedMs = trackFile.lastModified(),
        artworkPrimaryRgb = 0x00B4D8,
        artworkSecondaryRgb = 0x7209B7,
        artworkAccentRgb = 0x4CC9F0,
        isSampleTrack = false,
      )

      val session = MusicPlaybackSession(
        context = null,
        isInspection = true,
        initialTracks = listOf(track),
      )
      MusicPlayerEngine.activeSessionState = session
      try {
        session.playTrackInContext(track, listOf(track))
        assertTrue(session.systemMediaControlState.isActive)
        assertEquals(track.id, session.systemMediaControlState.trackId)

        val recordMethod = MusicPlayerEngine::class.java.getDeclaredMethod(
          "recordExtractedPaletteForTrack",
          MusicTrack::class.java,
          AlbumArtPalette::class.java,
        ).apply { isAccessible = true }

        val extractedPalette = MusicPlayerEngine.buildPaletteFromRgb(0xE63946, 0x9D0208, 0xFFB703)

        // Hammer concurrent background Dispatchers.IO palette updates while taking & applying
        // Compose snapshots on the foreground coroutine to verify zero Snapshot state crashes.
        val jobs = (1..8).map {
          launch(Dispatchers.IO) {
            repeat(15) {
              recordMethod.invoke(MusicPlayerEngine, track, extractedPalette)
            }
          }
        }
        repeat(20) {
          androidx.compose.runtime.snapshots.Snapshot.withMutableSnapshot {
            val currentHex = MusicPlayerEngine.activeTrackPalette.dominantHex
            assertTrue(currentHex.startsWith("#"))
          }
        }
        jobs.forEach { it.join() }

        assertEquals(extractedPalette.dominantHex, session.activePalette.dominantHex)
        assertEquals(extractedPalette.dominantHex, MusicPlayerEngine.activeTrackPalette.dominantHex)
        assertTrue(session.systemMediaControlState.isActive)
        assertTrue(session.systemMediaControlState.isPlaying)
      } finally {
        session.release()
        MusicPlayerEngine.resetPlaybackSession()
      }
    } finally {
      MusicPlayerEngine.clearArtworkCache()
      tempDir.deleteRecursively()
    }
  }

  @Test
  fun applyExternalSystemMediaMetadata_syncsExternalPlaybackAndTransitionsStoppedStateCleanly() {
    MusicPlayerEngine.resetPlaybackSession()
    try {
      // 1. System-synced external session becomes active and drives isMusicPlaying + activeTrackPalette
      val syncedInfo = MusicPlayerEngine.applyExternalSystemMediaMetadata(
        title = "Midnight City",
        artist = "M83",
        album = "Hurry Up, We're Dreaming",
        sourcePackage = "com.spotify.music",
        sourceAppName = "Spotify",
        isPlaying = true,
        notificationColorRgb = 0x1DB954,
        durationMs = 243_000L,
        positionMs = 42_000L,
        fromSystemSync = true,
      )
      assertTrue(MusicPlayerEngine.isMusicPlaying)
      assertEquals("Midnight City", MusicPlayerEngine.externalSystemMediaInfo?.title)
      assertEquals("#1DB954", syncedInfo.palette.dominantHex)
      assertEquals("#1DB954", MusicPlayerEngine.activeTrackPalette.dominantHex)

      // 2. Repeating identical metadata does not corrupt state
      val repeatedInfo = MusicPlayerEngine.applyExternalSystemMediaMetadata(
        title = "Midnight City",
        artist = "M83",
        album = "Hurry Up, We're Dreaming",
        sourcePackage = "com.spotify.music",
        sourceAppName = "Spotify",
        isPlaying = false,
        notificationColorRgb = 0x1DB954,
        durationMs = 243_000L,
        positionMs = 45_000L,
        fromSystemSync = true,
      )
      assertEquals(false, repeatedInfo.isPlaying)
      assertEquals(false, MusicPlayerEngine.isMusicPlaying)
    } finally {
      MusicPlayerEngine.resetPlaybackSession()
    }
  }

  @Test
  fun externalSystemMedia_ignoresPhoneCallDialerAndTelecomSessions() {
    MusicPlayerEngine.resetPlaybackSession()
    try {
      // 1. Phone, Dialer, Telecom, and InCallUI packages, labels, audio modes, and usages are recognized as ignored
      assertTrue(MusicPlayerEngine.isIgnoredPhoneOrCallPackage(null, "com.google.android.dialer"))
      assertTrue(MusicPlayerEngine.isIgnoredPhoneOrCallPackage(null, "com.android.dialer"))
      assertTrue(MusicPlayerEngine.isIgnoredPhoneOrCallPackage(null, "com.android.phone"))
      assertTrue(MusicPlayerEngine.isIgnoredPhoneOrCallPackage(null, "com.android.server.telecom"))
      assertTrue(MusicPlayerEngine.isIgnoredPhoneOrCallPackage(null, "com.samsung.android.incallui"))
      assertFalse(MusicPlayerEngine.isIgnoredPhoneOrCallPackage(null, "com.spotify.music"))
      assertFalse(MusicPlayerEngine.isIgnoredPhoneOrCallPackage(null, "com.google.android.apps.youtube.music"))

      assertTrue(MusicPlayerEngine.isIgnoredPhoneOrCallAppName("Phone"))
      assertTrue(MusicPlayerEngine.isIgnoredPhoneOrCallAppName("Dialer"))
      assertTrue(MusicPlayerEngine.isIgnoredPhoneOrCallAppName("Call Management"))
      assertTrue(MusicPlayerEngine.isIgnoredPhoneOrCallAppName("Phone Services"))
      assertTrue(MusicPlayerEngine.isIgnoredPhoneOrCallAppName("Incoming call"))
      assertFalse(MusicPlayerEngine.isIgnoredPhoneOrCallAppName("Spotify"))
      assertFalse(MusicPlayerEngine.isIgnoredPhoneOrCallAppName("YouTube Music"))

      assertTrue(MusicPlayerEngine.isPhoneCallAudioMode(android.media.AudioManager.MODE_RINGTONE))
      assertTrue(MusicPlayerEngine.isPhoneCallAudioMode(android.media.AudioManager.MODE_IN_CALL))
      assertTrue(MusicPlayerEngine.isPhoneCallAudioMode(android.media.AudioManager.MODE_IN_COMMUNICATION))
      assertFalse(MusicPlayerEngine.isPhoneCallAudioMode(android.media.AudioManager.MODE_NORMAL))

      assertTrue(MusicPlayerEngine.isNonMediaCallOrRingtoneUsage(android.media.AudioAttributes.USAGE_NOTIFICATION_RINGTONE))
      assertTrue(MusicPlayerEngine.isNonMediaCallOrRingtoneUsage(android.media.AudioAttributes.USAGE_VOICE_COMMUNICATION))
      assertFalse(MusicPlayerEngine.isNonMediaCallOrRingtoneUsage(android.media.AudioAttributes.USAGE_MEDIA))

      // 2. Receiving a phone call when no external media is active does NOT populate externalSystemMediaInfo
      MusicPlayerEngine.updateExternalSystemMediaFromMetadata(
        title = "Phone",
        sourcePackage = "com.google.android.dialer",
        sourceAppName = "Phone",
        isPlaying = true,
      )
      assertNull(MusicPlayerEngine.externalSystemMediaInfo)
      assertFalse(MusicPlayerEngine.isMusicPlaying)
      assertEquals(false, MusicPlayerEngine.activeSystemMediaInfo?.isExternalApp)

      MusicPlayerEngine.applyExternalSystemMediaMetadata(
        title = "Incoming call",
        artist = "(555) 019-2834",
        sourcePackage = "com.android.server.telecom",
        sourceAppName = "Call Management",
        isPlaying = true,
        fromSystemSync = true,
      )
      assertNull(MusicPlayerEngine.externalSystemMediaInfo)
      assertFalse(MusicPlayerEngine.isMusicPlaying)

      // 3. When a legitimate external music player (e.g. Spotify) is active and a phone call arrives,
      // the phone session is ignored and does not overwrite the music player's session with "Phone"
      MusicPlayerEngine.updateExternalSystemMediaFromMetadata(
        title = "Veridis Quo",
        artist = "Daft Punk",
        album = "Discovery",
        sourcePackage = "com.spotify.music",
        sourceAppName = "Spotify",
        isPlaying = false,
      )
      assertEquals("Veridis Quo", MusicPlayerEngine.externalSystemMediaInfo?.title)
      assertEquals("Spotify", MusicPlayerEngine.externalSystemMediaInfo?.sourceAppName)

      MusicPlayerEngine.applyExternalSystemMediaMetadata(
        title = "Phone",
        sourcePackage = "com.google.android.dialer",
        sourceAppName = "Phone",
        isPlaying = true,
        fromSystemSync = true,
      )
      assertEquals("Veridis Quo", MusicPlayerEngine.externalSystemMediaInfo?.title)
      assertEquals("Spotify", MusicPlayerEngine.externalSystemMediaInfo?.sourceAppName)
      assertFalse(MusicPlayerEngine.isMusicPlaying)
    } finally {
      MusicPlayerEngine.resetPlaybackSession()
    }
  }

  @Test
  fun musicPlayerWidgets_resolveWidgetStateAndHandleWidgetActions_forMiniBarAndAlbumArtWidgets() {
    MusicPlayerEngine.resetPlaybackSession()
    val tracks = MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS
    val session = MusicPlaybackSession(context = null, initialTracks = tracks)
    MusicPlayerEngine.activeSessionState = session
    try {
      // 1. Initial idle state (when no music is playing/queued) renders greyed-out disabled look instead of defaulting to sample tracks
      val noSessionIdleState = MusicPlayerWidgets.resolveWidgetState(
        context = null,
        session = null,
        externalMedia = null,
        decodeArtwork = false,
      )
      assertNull(noSessionIdleState.track)
      assertNull(noSessionIdleState.trackId)
      assertFalse(noSessionIdleState.hasActiveMedia)
      assertFalse(noSessionIdleState.controlsEnabled)
      assertEquals(MusicPlayerWidgets.IDLE_WIDGET_TITLE, noSessionIdleState.title)
      assertEquals(MusicPlayerWidgets.IDLE_WIDGET_SUBTITLE, noSessionIdleState.miniBarSubtitle)
      assertFalse(noSessionIdleState.isPlaying)
      assertNull(noSessionIdleState.artworkBitmap)

      val initialState = MusicPlayerWidgets.resolveWidgetState(
        context = null,
        session = session,
        externalMedia = null,
        decodeArtwork = false,
      )
      assertNull(initialState.track)
      assertNull(initialState.trackId)
      assertFalse(initialState.hasActiveMedia)
      assertFalse(initialState.controlsEnabled)
      assertEquals(MusicPlayerWidgets.IDLE_WIDGET_TITLE, initialState.title)
      assertEquals("", initialState.artist)
      assertEquals("", initialState.album)
      assertEquals(MusicPlayerWidgets.IDLE_WIDGET_SUBTITLE, initialState.miniBarSubtitle)
      assertEquals(
        MusicPlayerWidgets.IDLE_WIDGET_SUBTITLE,
        MusicPlayerWidgets.buildAlbumWidgetSubtitleText(initialState).toString(),
      )
      assertFalse(initialState.isPlaying)
      assertFalse(initialState.isFavorite)
      assertFalse(initialState.isExternalMedia)
      assertEquals(0, initialState.progressPermille)
      assertEquals(dev.knoir.toolbox.R.drawable.ic_media_play, initialState.playPauseIconRes)
      assertEquals("Play", initialState.playPauseContentDescription)
      assertEquals(dev.knoir.toolbox.R.drawable.ic_media_favorite_off, initialState.favoriteIconRes)
      assertEquals(dev.knoir.toolbox.R.drawable.ic_media_shuffle_off, initialState.shuffleIconRes)
      assertFalse(initialState.isShuffleHighlighted)
      assertEquals(dev.knoir.toolbox.R.drawable.ic_media_repeat_off, initialState.repeatIconRes)
      assertFalse(initialState.isRepeatHighlighted)

      // When no tracks exist in an empty session, widget transport actions do not inject sample tracks
      val emptySession = MusicPlaybackSession(context = null, initialTracks = emptyList())
      MusicPlayerEngine.activeSessionState = emptySession
      assertFalse(MusicPlayerWidgets.handleWidgetAction(null, MusicPlayerEngine.ACTION_MEDIA_PLAY))
      assertTrue(emptySession.allTracks.isEmpty())
      assertNull(emptySession.currentTrack)
      emptySession.release()
      MusicPlayerEngine.activeSessionState = session

      // 2. Play action starts playback and transitions widget from disabled look to active track & progress
      assertTrue(session.handleMediaControlAction(MusicPlayerEngine.ACTION_MEDIA_PLAY_PAUSE))
      session.seekToPositionMs(tracks[0].durationMs / 2L)
      val playingState = MusicPlayerWidgets.resolveWidgetState(
        context = null,
        session = session,
        externalMedia = null,
        decodeArtwork = false,
      )
      assertTrue(playingState.hasActiveMedia)
      assertTrue(playingState.controlsEnabled)
      assertEquals(tracks[0].id, playingState.trackId)
      assertEquals(tracks[0].title, playingState.title)
      assertTrue(playingState.isPlaying)
      assertEquals(dev.knoir.toolbox.R.drawable.ic_media_pause, playingState.playPauseIconRes)
      assertEquals("Pause", playingState.playPauseContentDescription)
      assertEquals(500, playingState.progressPermille)

      // 3. Favorite Star toggle action updates favorite state, icon, and accent tint for both widgets
      assertTrue(session.handleMediaControlAction(MusicPlayerEngine.ACTION_MEDIA_TOGGLE_FAVORITE))
      val favState = MusicPlayerWidgets.resolveWidgetState(
        context = null,
        session = session,
        externalMedia = null,
        decodeArtwork = false,
      )
      assertTrue(favState.isFavorite)
      assertEquals(dev.knoir.toolbox.R.drawable.ic_media_favorite_on, favState.favoriteIconRes)
      assertEquals("Unfavorite", favState.favoriteContentDescription)
      val expectedAccentArgb = MusicPlayerWidgets.colorToArgb(favState.palette.accentColor)
      assertEquals(expectedAccentArgb, favState.miniFavoriteTintArgb)
      assertEquals(expectedAccentArgb, favState.albumOverlayFavoriteTintArgb)

      // 4. Full 5 playback controls on the Album Art widget: Shuffle cycles OFF -> SHUFFLE -> SMART_SHUFFLE -> OFF
      assertTrue(session.handleMediaControlAction(MusicPlayerEngine.ACTION_MEDIA_CYCLE_SHUFFLE))
      val shuffleOnState = MusicPlayerWidgets.resolveWidgetState(
        context = null,
        session = session,
        externalMedia = null,
        decodeArtwork = false,
      )
      assertEquals(MusicShuffleMode.SHUFFLE, shuffleOnState.shuffleMode)
      assertTrue(shuffleOnState.isShuffleHighlighted)
      assertEquals(dev.knoir.toolbox.R.drawable.ic_media_shuffle_on, shuffleOnState.shuffleIconRes)

      assertTrue(session.handleMediaControlAction(MusicPlayerEngine.ACTION_MEDIA_CYCLE_SHUFFLE))
      val smartShuffleState = MusicPlayerWidgets.resolveWidgetState(
        context = null,
        session = session,
        externalMedia = null,
        decodeArtwork = false,
      )
      assertEquals(MusicShuffleMode.SMART_SHUFFLE, smartShuffleState.shuffleMode)
      assertTrue(smartShuffleState.isShuffleHighlighted)
      assertEquals(dev.knoir.toolbox.R.drawable.ic_media_shuffle_smart, smartShuffleState.shuffleIconRes)

      assertTrue(session.handleMediaControlAction(MusicPlayerEngine.ACTION_MEDIA_CYCLE_SHUFFLE))
      val shuffleOffState = MusicPlayerWidgets.resolveWidgetState(
        context = null,
        session = session,
        externalMedia = null,
        decodeArtwork = false,
      )
      assertEquals(MusicShuffleMode.OFF, shuffleOffState.shuffleMode)
      assertFalse(shuffleOffState.isShuffleHighlighted)
      assertEquals(dev.knoir.toolbox.R.drawable.ic_media_shuffle_off, shuffleOffState.shuffleIconRes)

      // 5. Repeat cycles OFF -> REPEAT_ALL -> REPEAT_ONE -> OFF
      assertTrue(session.handleMediaControlAction(MusicPlayerEngine.ACTION_MEDIA_CYCLE_REPEAT))
      val repeatAllState = MusicPlayerWidgets.resolveWidgetState(
        context = null,
        session = session,
        externalMedia = null,
        decodeArtwork = false,
      )
      assertEquals(MusicRepeatMode.REPEAT_ALL, repeatAllState.repeatMode)
      assertTrue(repeatAllState.isRepeatHighlighted)
      assertEquals(dev.knoir.toolbox.R.drawable.ic_media_repeat_all, repeatAllState.repeatIconRes)

      assertTrue(session.handleMediaControlAction(MusicPlayerEngine.ACTION_MEDIA_CYCLE_REPEAT))
      val repeatOneState = MusicPlayerWidgets.resolveWidgetState(
        context = null,
        session = session,
        externalMedia = null,
        decodeArtwork = false,
      )
      assertEquals(MusicRepeatMode.REPEAT_ONE, repeatOneState.repeatMode)
      assertTrue(repeatOneState.isRepeatHighlighted)
      assertEquals(dev.knoir.toolbox.R.drawable.ic_media_repeat_one, repeatOneState.repeatIconRes)

      assertTrue(session.handleMediaControlAction(MusicPlayerEngine.ACTION_MEDIA_CYCLE_REPEAT))
      val repeatOffState = MusicPlayerWidgets.resolveWidgetState(
        context = null,
        session = session,
        externalMedia = null,
        decodeArtwork = false,
      )
      assertEquals(MusicRepeatMode.OFF, repeatOffState.repeatMode)
      assertFalse(repeatOffState.isRepeatHighlighted)
      assertEquals(dev.knoir.toolbox.R.drawable.ic_media_repeat_off, repeatOffState.repeatIconRes)

      // 6. Next & Previous track actions advance and step back in queue
      assertTrue(session.handleMediaControlAction(MusicPlayerEngine.ACTION_MEDIA_NEXT))
      val nextTrackState = MusicPlayerWidgets.resolveWidgetState(
        context = null,
        session = session,
        externalMedia = null,
        decodeArtwork = false,
      )
      assertEquals(tracks[1].id, nextTrackState.trackId)
      assertEquals(tracks[1].title, nextTrackState.title)

      assertTrue(session.handleMediaControlAction(MusicPlayerEngine.ACTION_MEDIA_PREVIOUS))
      val prevTrackState = MusicPlayerWidgets.resolveWidgetState(
        context = null,
        session = session,
        externalMedia = null,
        decodeArtwork = false,
      )
      assertEquals(tracks[0].id, prevTrackState.trackId)

      // 7. When internal session is paused and an external Android media player is active, widgets reflect external media
      //    and extract the left and right playback buttons from the Android system media player
      assertTrue(session.handleMediaControlAction(MusicPlayerEngine.ACTION_MEDIA_PAUSE))
      val externalLeftAction = SystemMediaCustomAction(
        action = "com.spotify.music.ACTION_SHUFFLE_SMART",
        label = "Smart Shuffle",
      )
      val externalRightAction = SystemMediaCustomAction(
        action = "com.spotify.music.ACTION_LIKE",
        label = "Liked",
      )
      val externalInfo = MusicPlayerEngine.updateExternalSystemMediaFromMetadata(
        title = "Digital Love",
        artist = "Daft Punk",
        album = "Discovery",
        sourcePackage = "com.spotify.music",
        sourceAppName = "Spotify",
        isPlaying = true,
        durationMs = 200_000L,
        positionMs = 50_000L,
        customActions = listOf(externalLeftAction, externalRightAction),
      )
      val externalWidgetState = MusicPlayerWidgets.resolveWidgetState(
        context = null,
        session = session,
        externalMedia = externalInfo,
        decodeArtwork = false,
      )
      assertTrue(externalWidgetState.isExternalMedia)
      assertTrue(externalWidgetState.isPlaying)
      assertEquals("Digital Love", externalWidgetState.title)
      assertEquals("Daft Punk", externalWidgetState.artist)
      assertEquals("Discovery", externalWidgetState.album)
      assertEquals("Daft Punk • Discovery • Spotify", externalWidgetState.miniBarSubtitle)
      assertTrue(externalWidgetState.progressPermille in 240..300)
      assertTrue(externalWidgetState.isLeftControlVisible)
      assertTrue(externalWidgetState.isRightControlVisible)
      assertEquals(externalLeftAction, externalWidgetState.leftCustomAction)
      assertEquals(externalRightAction, externalWidgetState.rightCustomAction)
      assertEquals("Smart Shuffle", externalWidgetState.shuffleContentDescription)
      assertEquals("Liked", externalWidgetState.repeatContentDescription)
      assertTrue(externalWidgetState.isShuffleHighlighted)
      assertTrue(externalWidgetState.isRepeatHighlighted)
      assertEquals(dev.knoir.toolbox.R.drawable.ic_media_shuffle_smart, externalWidgetState.shuffleIconRes)
      assertEquals(dev.knoir.toolbox.R.drawable.ic_media_favorite_on, externalWidgetState.repeatIconRes)

      // 8. Clicking the left and right playback buttons in the big widget dispatches the extracted external custom actions
      assertTrue(MusicPlayerWidgets.handleWidgetAction(null, MusicPlayerEngine.ACTION_MEDIA_CYCLE_SHUFFLE))
      assertEquals("CUSTOM:com.spotify.music.ACTION_SHUFFLE_SMART", MusicPlayerEngine.externalSystemMediaLastDispatchedAction)
      assertTrue(MusicPlayerWidgets.handleWidgetAction(null, MusicPlayerEngine.ACTION_MEDIA_CYCLE_REPEAT))
      assertEquals("CUSTOM:com.spotify.music.ACTION_LIKE", MusicPlayerEngine.externalSystemMediaLastDispatchedAction)

      // 9. Medium widget album art width scales 1:1 with dynamic height when width permits, and caps gracefully when tall & narrow
      assertEquals(112f, MusicPlayerWidgets.resolveMediumAlbumArtWidthDp(widthDp = 280f, heightDp = 112f), 0.01f)
      assertEquals(168f, MusicPlayerWidgets.resolveMediumAlbumArtWidthDp(widthDp = 360f, heightDp = 168f), 0.01f)
      assertEquals(204f, MusicPlayerWidgets.resolveMediumAlbumArtWidthDp(widthDp = 360f, heightDp = 240f), 0.01f)
      assertEquals(84f, MusicPlayerWidgets.resolveMediumAlbumArtWidthDp(widthDp = 200f, heightDp = 160f), 0.01f)
    } finally {
      session.release()
      MusicPlayerEngine.resetPlaybackSession()
    }
  }

  @Test
  fun widgetRefreshes_onlyTriggerOnTrackOrThemePaletteChange_notDuringContinuousPlayback() {
    val repo = dev.knoir.toolbox.ui.main.InMemoryNavigationPreferencesRepository()
    dev.knoir.toolbox.ui.main.NavigationPreferencesBridge.activeRepository = repo
    MusicPlayerEngine.resetPlaybackSession()
    try {
      repo.setMusicPlayerThemeEnabled(true)
      repo.setMusicPlayerColorOption(dev.knoir.toolbox.ui.main.THEME_COLOR_MUSIC_PLAYER)

      assertEquals(0, MusicPlayerEngine.mediaMusicWidgetRefreshCount)
      assertEquals(0, MusicPlayerEngine.mediaThemeWidgetsRefreshCount)

      // 1. Starting playback of Track A refreshes both Music widget and theme-synced widgets (Style, To-Do, Notes) once
      MusicPlayerEngine.applyExternalSystemMediaMetadata(
        title = "Digital Love",
        artist = "Daft Punk",
        album = "Discovery",
        sourcePackage = "com.spotify.music",
        sourceAppName = "Spotify",
        isPlaying = true,
        durationMs = 300_000L,
        positionMs = 0L,
        positionUpdateElapsedRealtimeMs = 1_000L,
        fromSystemSync = true,
      )
      assertEquals(1, MusicPlayerEngine.mediaMusicWidgetRefreshCount)
      assertEquals(1, MusicPlayerEngine.mediaThemeWidgetsRefreshCount)

      // 2. Repeated playback syncs/callbacks while Track A continues playing (including position = 0 notification syncs
      //    and advancing playback positions / user seeks) do NOT refresh Style, To-Do, Notes, or Music widgets
      MusicPlayerEngine.applyExternalSystemMediaMetadata(
        title = "Digital Love",
        artist = "Daft Punk",
        album = "Discovery",
        sourcePackage = "com.spotify.music",
        sourceAppName = "Spotify",
        isPlaying = true,
        durationMs = 300_000L,
        positionMs = 0L,
        positionUpdateElapsedRealtimeMs = 3_500L,
        fromSystemSync = true,
      )
      assertEquals(1, MusicPlayerEngine.mediaMusicWidgetRefreshCount)
      assertEquals(1, MusicPlayerEngine.mediaThemeWidgetsRefreshCount)

      // Natural playback progression (45s elapsed at 1x speed) does not churn state or refresh widgets
      MusicPlayerEngine.applyExternalSystemMediaMetadata(
        title = "Digital Love",
        artist = "Daft Punk",
        album = "Discovery",
        sourcePackage = "com.spotify.music",
        sourceAppName = "Spotify",
        isPlaying = true,
        durationMs = 300_000L,
        positionMs = 45_000L,
        positionUpdateElapsedRealtimeMs = 46_000L,
        fromSystemSync = true,
      )
      assertEquals(1, MusicPlayerEngine.mediaMusicWidgetRefreshCount)
      assertEquals(1, MusicPlayerEngine.mediaThemeWidgetsRefreshCount)

      // User seeking to 120s updates in-app positionMs without triggering any widget refresh
      MusicPlayerEngine.applyExternalSystemMediaMetadata(
        title = "Digital Love",
        artist = "Daft Punk",
        album = "Discovery",
        sourcePackage = "com.spotify.music",
        sourceAppName = "Spotify",
        isPlaying = true,
        durationMs = 300_000L,
        positionMs = 120_000L,
        positionUpdateElapsedRealtimeMs = 46_000L,
        fromSystemSync = true,
      )
      assertEquals(1, MusicPlayerEngine.mediaMusicWidgetRefreshCount)
      assertEquals(1, MusicPlayerEngine.mediaThemeWidgetsRefreshCount)
      assertEquals(120_000L, MusicPlayerEngine.externalSystemMediaInfo?.positionMs)

      // 3. Changing custom action state on the same track refreshes the Music widget but NOT Style/To-Do/Notes widgets
      //    because the theme palette did not change
      MusicPlayerEngine.applyExternalSystemMediaMetadata(
        title = "Digital Love",
        artist = "Daft Punk",
        album = "Discovery",
        sourcePackage = "com.spotify.music",
        sourceAppName = "Spotify",
        isPlaying = true,
        durationMs = 300_000L,
        positionMs = 48_000L,
        positionUpdateElapsedRealtimeMs = 49_000L,
        customActions = listOf(SystemMediaCustomAction(action = "LIKE", label = "Liked")),
        fromSystemSync = true,
      )
      assertEquals(2, MusicPlayerEngine.mediaMusicWidgetRefreshCount)
      assertEquals(1, MusicPlayerEngine.mediaThemeWidgetsRefreshCount)

      // 4. Switching to Track B (different album/artist palette) refreshes both Music widget and Style/To-Do/Notes widgets
      MusicPlayerEngine.applyExternalSystemMediaMetadata(
        title = "Starlight",
        artist = "Muse",
        album = "Black Holes and Revelations",
        sourcePackage = "com.spotify.music",
        sourceAppName = "Spotify",
        isPlaying = true,
        durationMs = 240_000L,
        positionMs = 0L,
        positionUpdateElapsedRealtimeMs = 50_000L,
        fromSystemSync = true,
      )
      assertEquals(3, MusicPlayerEngine.mediaMusicWidgetRefreshCount)
      assertEquals(2, MusicPlayerEngine.mediaThemeWidgetsRefreshCount)

      // 5. Pausing playback refreshes both Music widget and Style/To-Do/Notes widgets (reverting from music palette)
      MusicPlayerEngine.applyExternalSystemMediaMetadata(
        title = "Starlight",
        artist = "Muse",
        album = "Black Holes and Revelations",
        sourcePackage = "com.spotify.music",
        sourceAppName = "Spotify",
        isPlaying = false,
        durationMs = 240_000L,
        positionMs = 12_000L,
        positionUpdateElapsedRealtimeMs = 62_000L,
        fromSystemSync = true,
      )
      assertEquals(4, MusicPlayerEngine.mediaMusicWidgetRefreshCount)
      assertEquals(3, MusicPlayerEngine.mediaThemeWidgetsRefreshCount)
    } finally {
      MusicPlayerEngine.resetPlaybackSession()
      dev.knoir.toolbox.ui.main.resetAllSettingsToDefaults(repo)
    }
  }

  @Test
  fun lrcAndSrtLyrics_parseFormatCleanHallucinationsAndResolveActiveLine() {
    val sampleTrack = MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS.first().copy(
      title = "Midnight Skyline",
      artist = "Aurora Synth",
      album = "Midnight Odyssey",
      durationMs = 185_000L,
    )

    // 1. Format Whisper segments into standard .lrc with metadata tags and non-vocal noise stripped
    val rawWhisperSegments = listOf(
      SpeechTranscriptSegment(startMs = 0L, endMs = 2_000L, text = "[BLANK_AUDIO]"),
      SpeechTranscriptSegment(startMs = 2_500L, endMs = 6_400L, text = "Chasing neon lights across the midnight sky"),
      SpeechTranscriptSegment(startMs = 6_400L, endMs = 9_000L, text = "(Music)"),
      SpeechTranscriptSegment(startMs = 9_150L, endMs = 14_800L, text = "[music] Holding onto echoes in the rain"),
    )
    val formattedLrc = MusicPlayerEngine.formatLyricsAsLrc(
      track = sampleTrack,
      segments = rawWhisperSegments,
    )
    assertTrue(formattedLrc.contains("[ti:Midnight Skyline]"))
    assertTrue(formattedLrc.contains("[ar:Aurora Synth]"))
    assertTrue(formattedLrc.contains("[al:Midnight Odyssey]"))
    assertTrue(formattedLrc.contains("[by:Toolbox Whisper STT]"))
    assertTrue(formattedLrc.contains("[00:02.50] Chasing neon lights across the midnight sky"))
    assertTrue(formattedLrc.contains("[00:09.15] Holding onto echoes in the rain"))
    assertFalse(formattedLrc.contains("BLANK_AUDIO"))

    // 2. Parse formatted .lrc back into MusicLyricsDocument and resolve active line by timestamp
    val parsedLrc = MusicPlayerEngine.parseLrcLyrics(formattedLrc, trackDurationMs = sampleTrack.durationMs)
    assertTrue(parsedLrc.hasLyrics)
    assertFalse(parsedLrc.isInstrumental)
    assertEquals("LRC", parsedLrc.sourceFormat)
    assertEquals(2, parsedLrc.lines.size)
    assertEquals(2_500L, parsedLrc.lines[0].startMs)
    assertEquals(9_150L, parsedLrc.lines[0].endMs)
    assertEquals(9_150L, parsedLrc.lines[1].startMs)
    assertEquals(185_000L, parsedLrc.lines[1].endMs)

    assertEquals(-1, MusicPlayerEngine.resolveActiveLyricLineIndex(parsedLrc.lines, 1_000L))
    assertEquals(0, MusicPlayerEngine.resolveActiveLyricLineIndex(parsedLrc.lines, 2_500L))
    assertEquals(0, MusicPlayerEngine.resolveActiveLyricLineIndex(parsedLrc.lines, 7_000L))
    assertEquals(1, MusicPlayerEngine.resolveActiveLyricLineIndex(parsedLrc.lines, 9_150L))
    assertEquals(1, MusicPlayerEngine.resolveActiveLyricLineIndex(parsedLrc.lines, 120_000L))

    // 3. Multi-timestamp chorus lines and [offset:+/-ms] tags in .lrc
    val chorusLrc = """
      [offset:500]
      [00:10.00][00:40.00] Starlight chorus refrain
      [00:25.00] Second verse bridge
    """.trimIndent()
    val parsedChorus = MusicPlayerEngine.parseLrcLyrics(chorusLrc, trackDurationMs = 60_000L)
    assertEquals(3, parsedChorus.lines.size)
    assertEquals(10_500L, parsedChorus.lines[0].startMs)
    assertEquals("Starlight chorus refrain", parsedChorus.lines[0].text)
    assertEquals(25_500L, parsedChorus.lines[1].startMs)
    assertEquals("Second verse bridge", parsedChorus.lines[1].text)
    assertEquals(40_500L, parsedChorus.lines[2].startMs)
    assertEquals("Starlight chorus refrain", parsedChorus.lines[2].text)

    // 4. Instrumental-only Whisper output produces instrumental .lrc marker and isInstrumental = true
    val instrumentalLrc = MusicPlayerEngine.formatLyricsAsLrc(
      track = sampleTrack,
      segments = listOf(
        SpeechTranscriptSegment(startMs = 0L, endMs = 4_000L, text = "[BLANK_AUDIO]"),
        SpeechTranscriptSegment(startMs = 4_000L, endMs = 8_000L, text = "♪♪♪"),
      ),
    )
    val parsedInstrumental = MusicPlayerEngine.parseLrcLyrics(instrumentalLrc)
    assertTrue(parsedInstrumental.isInstrumental)
    assertFalse(parsedInstrumental.hasLyrics)
    assertEquals("", parsedInstrumental.plainText)

    // 5. SubRip (.srt) lyrics parsing works seamlessly
    val srtContent = """
      1
      00:00:01,250 --> 00:00:05,000
      Golden leaves falling on the boulevard

      2
      00:00:05,500 --> 00:00:10,200
      Warm espresso in the pouring rain
    """.trimIndent()
    val parsedSrt = MusicPlayerEngine.parseSrtLyrics(srtContent, trackDurationMs = 30_000L)
    assertTrue(parsedSrt.hasLyrics)
    assertEquals("SRT", parsedSrt.sourceFormat)
    assertEquals(2, parsedSrt.lines.size)
    assertEquals(1_250L, parsedSrt.lines[0].startMs)
    assertEquals("Golden leaves falling on the boulevard", parsedSrt.lines[0].text)
    assertEquals(5_500L, parsedSrt.lines[1].startMs)
    assertEquals("Warm espresso in the pouring rain", parsedSrt.lines[1].text)
  }

  @Test
  fun backgroundLyricsIndexing_readsExistingSrtWithoutWhisper_andGeneratesLrcOnDemandAndSyncsFileOps() = runBlocking {
    val tmpDir = Files.createTempDirectory("music_lyrics_index_test").toFile()
    val musicDir = File(tmpDir, "Music").apply { mkdirs() }
    val sampleWav = MusicPlayerEngine.ensurePlayableSampleWavFile(
      tmpDir,
      MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS.first(),
    )

    val track1File = File(musicDir, "Aurora Synth - First Song.wav")
    val track2File = File(musicDir, "Velvet Trio - Existing Subtitle Song.wav")
    val track3File = File(musicDir, "Sierra Pines - Priority Song.wav")
    sampleWav.copyTo(track1File, overwrite = true)
    sampleWav.copyTo(track2File, overwrite = true)
    sampleWav.copyTo(track3File, overwrite = true)

    // Pre-populate a .srt sidecar next to track2File -> must be read during indexing without running Whisper
    val track2SrtFile = File(musicDir, "Velvet Trio - Existing Subtitle Song.srt")
    track2SrtFile.writeText(
      """
      1
      00:00:02,000 --> 00:00:06,000
      Velvet saxophones under streetlamps
      """.trimIndent(),
      Charsets.UTF_8,
    )

    val transcribedOrder = mutableListOf<String>()
    MusicPlayerEngine.clearTrackMetadataCache()
    MusicPlayerEngine.customWhisperTranscriberForTest = { audioFile, track ->
      transcribedOrder.add(audioFile.name)
      SpeechTranscriptDocument(
        rawText = "Whisper lyrics for ${track.title}",
        segments = listOf(
          SpeechTranscriptSegment(
            startMs = 1_500L,
            endMs = 5_500L,
            text = if (audioFile == track3File) {
              "Whispering pines across the canyon ridge"
            } else {
              "Synthesizer waves on the cyber horizon"
            },
          )
        ),
        title = track.title,
      )
    }

    try {
      val scannedTracks = MusicPlayerEngine.scanMusicDirectories(
        directories = listOf(musicDir),
        inspectMetadataRetriever = false,
      )
      assertEquals(3, scannedTracks.size)
      val t1 = scannedTracks.first { it.file == track1File }
      val t2 = scannedTracks.first { it.file == track2File }
      val t3 = scannedTracks.first { it.file == track3File }

      // Background indexing ONLY loads existing .lrc/.srt sidecars and NEVER invokes Whisper
      val indexedMap = MusicPlayerEngine.indexTrackLyricsInBackground(
        tracks = scannedTracks,
      )

      assertTrue(transcribedOrder.isEmpty())
      assertEquals(1, indexedMap.size)
      assertEquals("SRT", indexedMap[t2.id]?.sourceFormat)

      val track1Lrc = File(musicDir, "Aurora Synth - First Song.lrc")
      val track3Lrc = File(musicDir, "Sierra Pines - Priority Song.lrc")
      assertFalse(track1Lrc.exists())
      assertFalse(track3Lrc.exists())
      assertFalse(File(musicDir, "Velvet Trio - Existing Subtitle Song.lrc").exists())

      // Existing .srt sidecars are immediately searchable
      val srtFilteredTracks = MusicPlayerEngine.filterTracks(scannedTracks, "saxophones", indexedMap)
      assertEquals(listOf(t2.id), srtFilteredTracks.map { it.id })

      // Verify session startup does not run Whisper, while on-demand generation creates sidecar .lrc
      // and duplicate, rename, and delete keep sidecar lyric files synchronized on disk
      val session = MusicPlaybackSession(context = null, initialTracks = scannedTracks)
      try {
        session.awaitLyricsIndexing()
        assertTrue(transcribedOrder.isEmpty())
        assertEquals(1, session.trackLyricsMap.size)
        assertNull(session.trackLyricsMap[t1.id])
        assertNull(session.trackLyricsMap[t3.id])

        // On-demand lyric generation for track1 and track3
        session.generateLyricsForTrackAsync(t3)
        session.awaitLyricsGeneration()
        session.generateLyricsForTrackAsync(t1)
        session.awaitLyricsGeneration()

        assertEquals(
          listOf("Sierra Pines - Priority Song.wav", "Aurora Synth - First Song.wav"),
          transcribedOrder,
        )
        assertTrue(track1Lrc.exists())
        assertTrue(track3Lrc.exists())
        assertEquals(3, session.trackLyricsMap.size)
        assertEquals("LRC", session.trackLyricsMap[t1.id]?.sourceFormat)
        assertEquals("LRC", session.trackLyricsMap[t3.id]?.sourceFormat)

        // Search filters tracks and artists by newly generated lyric content
        val lyricFilteredTracks = MusicPlayerEngine.filterTracks(scannedTracks, "canyon ridge", session.trackLyricsMap)
        assertEquals(listOf(t3.id), lyricFilteredTracks.map { it.id })
        val lyricFilteredArtists = MusicPlayerEngine.filterArtists(
          MusicPlayerEngine.buildArtists(scannedTracks),
          "cyber horizon",
          session.trackLyricsMap,
        )
        assertEquals(listOf("Aurora Synth"), lyricFilteredArtists.map { it.name })

        // Duplicate track1 -> copies sidecar .lrc
        val duplicated = session.duplicateTrack(t1)
        val dupAudioFile = duplicated.file!!
        val dupLrcFile = MusicPlayerEngine.resolvePreferredSidecarLrcFile(dupAudioFile)
        assertTrue(dupLrcFile.exists())
        assertTrue(session.trackLyricsMap[duplicated.id]?.plainText?.contains("cyber horizon") == true)

        // Rename duplicated track -> renames sidecar .lrc
        val renamed = session.renameTrack(duplicated, "Aurora Synth - Remixed Song")
        assertNotNull(renamed)
        val renamedLrcFile = File(musicDir, "Aurora Synth - Remixed Song.lrc")
        assertFalse(dupLrcFile.exists())
        assertTrue(renamedLrcFile.exists())

        // Delete renamed track -> deletes sidecar .lrc too
        session.deleteTrack(renamed!!)
        assertFalse(renamedLrcFile.exists())
      } finally {
        session.release()
      }
    } finally {
      MusicPlayerEngine.resetPlaybackSession()
      MusicPlayerEngine.clearTrackMetadataCache()
      tmpDir.deleteRecursively()
    }
  }

  @Test
  fun pausedMusicPlayer_remainsActiveSystemMediaPlayer_untilAnotherAppRequestsAudioFocus() {
    MusicPlayerEngine.resetPlaybackSession()
    val tracks = MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS
    val session = MusicPlaybackSession(context = null, initialTracks = tracks)
    synchronized(MusicPlayerEngine) {
      MusicPlayerEngine.activeSessionState = session
    }
    try {
      // Suppose an external app (e.g. Spotify) had an older paused session in the background
      MusicPlayerEngine.updateExternalSystemMediaFromMetadata(
        title = "Old Paused Track",
        artist = "External Artist",
        album = "External Album",
        sourcePackage = "com.spotify.music",
        sourceAppName = "Spotify",
        isPlaying = false,
        notificationColorRgb = 0x1DB954,
      )

      // 1. Playing a track in Toolbox Music Player acquires audio focus and makes Toolbox the active system media player
      session.playTrackInContext(tracks[0], tracks)
      assertTrue(session.isPlaying)
      assertTrue(session.hasSystemAudioFocus)
      assertTrue(session.isActiveSystemMediaPlayer)
      assertTrue(session.systemMediaControlState.isActive)
      assertTrue(session.systemMediaControlState.hasAudioFocus)
      assertEquals("Toolbox Music", MusicPlayerEngine.activeSystemMediaInfo?.sourceAppName)
      assertFalse(MusicPlayerEngine.activeSystemMediaInfo?.isExternalApp == true)

      // 2. Pausing playback retains audio focus and keeps Toolbox Music as the active Android system media player
      session.setPlayingState(false)
      assertFalse(session.isPlaying)
      assertTrue(session.hasSystemAudioFocus)
      assertTrue(session.isActiveSystemMediaPlayer)
      assertTrue(session.systemMediaControlState.isActive)
      assertTrue(session.systemMediaControlState.hasAudioFocus)
      assertFalse(session.systemMediaControlState.isPlaying)
      assertEquals(tracks[0].title, MusicPlayerEngine.activeSystemMediaInfo?.title)
      assertEquals("Toolbox Music", MusicPlayerEngine.activeSystemMediaInfo?.sourceAppName)
      assertFalse(MusicPlayerEngine.activeSystemMediaInfo?.isExternalApp == true)
      assertEquals(
        MusicPlayerEngine.resolveTrackPalette(tracks[0]).dominantHex,
        MusicPlayerEngine.activeTrackPalette.dominantHex,
      )

      // Widgets also keep displaying and controlling Toolbox Music while paused (not hijacked by paused external session)
      val pausedWidgetState = MusicPlayerWidgets.resolveWidgetState(
        context = null,
        session = session,
        decodeArtwork = false,
      )
      assertFalse(pausedWidgetState.isExternalMedia)
      assertFalse(pausedWidgetState.isPlaying)
      assertEquals(tracks[0].id, pausedWidgetState.trackId)

      // 3. Transient focus loss while manually paused keeps Toolbox as active media player without auto-starting playback on gain
      session.handleAudioFocusChange(android.media.AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)
      assertFalse(session.isPlaying)
      assertTrue(session.hasSystemAudioFocus)
      assertTrue(session.isActiveSystemMediaPlayer)

      session.handleAudioFocusChange(android.media.AudioManager.AUDIOFOCUS_GAIN)
      assertFalse(session.isPlaying)
      assertTrue(session.hasSystemAudioFocus)
      assertTrue(session.isActiveSystemMediaPlayer)

      // 4. Transient focus loss while actively playing pauses playback while retaining ownership, then resumes on AUDIOFOCUS_GAIN
      session.setPlayingState(true)
      assertTrue(session.isPlaying)
      session.handleAudioFocusChange(android.media.AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)
      assertFalse(session.isPlaying)
      assertTrue(session.hasSystemAudioFocus)
      assertTrue(session.isActiveSystemMediaPlayer)

      session.handleAudioFocusChange(android.media.AudioManager.AUDIOFOCUS_GAIN)
      assertTrue(session.isPlaying)
      assertTrue(session.hasSystemAudioFocus)

      // 5. Pause Toolbox again, verify widget Play/Pause resumes Toolbox rather than starting paused external media,
      //    then simulate another app requesting permanent audio focus (AUDIOFOCUS_LOSS) from Android
      session.setPlayingState(false)
      assertTrue(session.hasSystemAudioFocus)
      assertTrue(session.isActiveSystemMediaPlayer)

      session.handleAudioFocusChange(android.media.AudioManager.AUDIOFOCUS_LOSS)
      assertFalse(session.isPlaying)
      assertFalse(session.hasSystemAudioFocus)
      assertFalse(session.isActiveSystemMediaPlayer)
      assertFalse(session.systemMediaControlState.hasAudioFocus)
      // External session now takes precedence once Toolbox has relinquished focus
      assertEquals("Spotify", MusicPlayerEngine.activeSystemMediaInfo?.sourceAppName)
      assertTrue(MusicPlayerEngine.activeSystemMediaInfo?.isExternalApp == true)

      // 6. Resuming playback in Toolbox re-requests system audio focus and reclaims active system media player status
      session.setPlayingState(true)
      assertTrue(session.isPlaying)
      assertTrue(session.hasSystemAudioFocus)
      assertTrue(session.isActiveSystemMediaPlayer)
      assertEquals("Toolbox Music", MusicPlayerEngine.activeSystemMediaInfo?.sourceAppName)
    } finally {
      session.release()
      MusicPlayerEngine.resetPlaybackSession()
    }
  }

  @Test
  fun renameTrackAndDuplicateTrack_preserveFileIdPrefix_andMigrateFavoritesPlaylistsAndPlayStats() = runBlocking {
    val tempDir = Files.createTempDirectory("music_rename_dup_id_migration_test").toFile()
    try {
      val sampleWav = MusicPlayerEngine.ensurePlayableSampleWavFile(
        tempDir,
        MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS.first(),
      )
      val sourceFile = File(tempDir, "Aurora Synth - Midnight Drive.wav")
      sampleWav.copyTo(sourceFile, overwrite = true)

      val originalTrack = MusicPlayerEngine.buildTrackFromFile(sourceFile, inspectMetadataRetriever = false)
      assertEquals("file_${sourceFile.absolutePath}", originalTrack.id)

      val session = MusicPlaybackSession(
        context = null,
        isInspection = true,
        initialTracks = listOf(originalTrack),
      )
      try {
        // Seed favorite, user playlist, play stats, view/home stats, preparedTrackId, and lastCountedPlayTrackId
        session.toggleFavorite(originalTrack.id)
        session.saveQueueAsPlaylist("Synth Favorites", listOf(originalTrack))
        session.playTrackInContext(originalTrack, listOf(originalTrack))
        session.recordTrackPlayStats(originalTrack.id, addedPlayTimeMs = 15_000L)
        session.syncViewPlayStatsSnapshot()
        session.refreshHomePlaylists()
        session.preparedTrackId = originalTrack.id
        session.awaitBackgroundRecalculations()

        assertTrue(originalTrack.id in session.favoriteIds)
        assertEquals(listOf(originalTrack.id), session.savedPlaylistEntries.single().trackIds)
        assertEquals(1, session.playStats[originalTrack.id]?.playCount)
        assertEquals(15_000L, session.playStats[originalTrack.id]?.totalPlayTimeMs)
        assertEquals(originalTrack.id, session.lastCountedPlayTrackId)

        // 1. Duplicate file-backed track -> ID starts with "file_" matching buildTrackFromFile
        val duplicated = session.duplicateTrack(originalTrack)
        assertNotNull(duplicated.file)
        assertTrue(duplicated.id.startsWith("file_"))
        assertEquals("file_${duplicated.file!!.absolutePath}", duplicated.id)
        assertFalse(duplicated.isSampleTrack)

        // 2. Rename original track -> new ID uses "file_" prefix and migrates favorites, playlists, stats, and player refs
        val renamed = session.renameTrack(originalTrack, "Dawn Drive")
        assertNotNull(renamed)
        val newId = renamed!!.id
        assertTrue(newId.startsWith("file_"))
        assertEquals("file_${renamed.file!!.absolutePath}", newId)
        assertNotEquals(originalTrack.id, newId)

        session.awaitBackgroundRecalculations()
        session.awaitPendingMetadataUpdates()

        assertFalse(originalTrack.id in session.favoriteIds)
        assertTrue(newId in session.favoriteIds)
        assertTrue(session.favoritesPlaylist.containsTrack(newId))
        assertEquals(listOf(newId), session.savedPlaylistEntries.single().trackIds)
        assertEquals(listOf(newId), session.userPlaylists.single().tracks.map { it.id })

        assertNull(session.playStats[originalTrack.id])
        assertEquals(1, session.playStats[newId]?.playCount)
        assertEquals(15_000L, session.playStats[newId]?.totalPlayTimeMs)
        assertEquals(1, session.viewPlayStats[newId]?.playCount)
        assertEquals(1, session.homePlayStats[newId]?.playCount)
        assertEquals(newId, session.preparedTrackId)
        assertEquals(newId, session.lastCountedPlayTrackId)
      } finally {
        session.release()
      }
    } finally {
      MusicPlayerEngine.clearTrackMetadataCache()
      tempDir.deleteRecursively()
    }
  }

  @Test
  fun lrcAndSrtLyrics_handleUtf8BomFourDigitFractionsTrailingEndTagsBreakLinesAndHtmlAssStripping() {
    // 1. LRC with UTF-8 BOM, 4-digit fractional timestamps, inline word tags, trailing end-timestamps, and empty break lines
    val lrcWithBomAndAdvancedTags = "\uFEFF" + """
      [ti:Neon Skyline]
      [00:02.1234]Opening <00:03.00>line [00:03.50]shines
      [00:10.00]Verse with explicit end[00:14.00]
      [00:16.00]Line before instrumental break
      [00:20.00]
      [00:28.5000]Final chorus return[00:33.2500]
    """.trimIndent()

    val parsedLrc = MusicPlayerEngine.parseLrcLyrics(lrcWithBomAndAdvancedTags, trackDurationMs = 60_000L)
    assertEquals(4, parsedLrc.lines.size)

    // Line 0: 4-digit fraction .1234 -> 123ms; inline <00:03.00> & [00:03.50] stripped cleanly
    assertEquals(2_123L, parsedLrc.lines[0].startMs)
    assertEquals("Opening line shines", parsedLrc.lines[0].text)
    assertEquals(10_000L, parsedLrc.lines[0].endMs)

    // Line 1: "[00:10.00]Verse with explicit end[00:14.00]" preserves full text and bounds endMs at 14_000ms
    assertEquals(10_000L, parsedLrc.lines[1].startMs)
    assertEquals(14_000L, parsedLrc.lines[1].endMs)
    assertEquals("Verse with explicit end", parsedLrc.lines[1].text)
    assertEquals(1, MusicPlayerEngine.resolveActiveLyricLineIndex(parsedLrc.lines, 12_500L))
    assertEquals(-1, MusicPlayerEngine.resolveActiveLyricLineIndex(parsedLrc.lines, 14_000L))
    assertEquals(-1, MusicPlayerEngine.resolveActiveLyricLineIndex(parsedLrc.lines, 15_000L))

    // Line 2: capped by empty break line "[00:20.00]" -> unhighlights at 20_000..28_499ms
    assertEquals(16_000L, parsedLrc.lines[2].startMs)
    assertEquals(20_000L, parsedLrc.lines[2].endMs)
    assertEquals("Line before instrumental break", parsedLrc.lines[2].text)
    assertEquals(2, MusicPlayerEngine.resolveActiveLyricLineIndex(parsedLrc.lines, 18_000L))
    assertEquals(-1, MusicPlayerEngine.resolveActiveLyricLineIndex(parsedLrc.lines, 20_000L))
    assertEquals(-1, MusicPlayerEngine.resolveActiveLyricLineIndex(parsedLrc.lines, 24_000L))

    // Line 3: final line with explicit trailing end [00:33.2500] unhighlights once 33_250ms is reached
    assertEquals(28_500L, parsedLrc.lines[3].startMs)
    assertEquals(33_250L, parsedLrc.lines[3].endMs)
    assertEquals("Final chorus return", parsedLrc.lines[3].text)
    assertEquals(3, MusicPlayerEngine.resolveActiveLyricLineIndex(parsedLrc.lines, 30_000L))
    assertEquals(-1, MusicPlayerEngine.resolveActiveLyricLineIndex(parsedLrc.lines, 34_000L))

    // 2. SRT with UTF-8 BOM, HTML & ASS override tags, and inter-line gaps
    val srtWithTags = "\uFEFF" + """
      1
      00:00:02,000 --> 00:00:05,000
      <i>{\an8}Neon</i> <font color="#00ffff">reflections</font>

      2
      00:00:08,000 --> 00:00:11,500
      <b>Midnight</b>{\pos(192,220)} highway
    """.trimIndent()

    val parsedSrt = MusicPlayerEngine.parseSrtLyrics(srtWithTags, trackDurationMs = 20_000L)
    assertEquals(2, parsedSrt.lines.size)
    assertEquals("Neon reflections", parsedSrt.lines[0].text)
    assertEquals(2_000L, parsedSrt.lines[0].startMs)
    assertEquals(5_000L, parsedSrt.lines[0].endMs)
    assertEquals("Midnight highway", parsedSrt.lines[1].text)
    assertEquals(8_000L, parsedSrt.lines[1].startMs)
    assertEquals(11_500L, parsedSrt.lines[1].endMs)

    // Active during subtitle 1, unhighlighted (-1) in gap 5_000..7_999, active in subtitle 2, unhighlighted after 11_500
    assertEquals(0, MusicPlayerEngine.resolveActiveLyricLineIndex(parsedSrt.lines, 3_500L))
    assertEquals(-1, MusicPlayerEngine.resolveActiveLyricLineIndex(parsedSrt.lines, 5_000L))
    assertEquals(-1, MusicPlayerEngine.resolveActiveLyricLineIndex(parsedSrt.lines, 6_500L))
    assertEquals(1, MusicPlayerEngine.resolveActiveLyricLineIndex(parsedSrt.lines, 9_000L))
    assertEquals(-1, MusicPlayerEngine.resolveActiveLyricLineIndex(parsedSrt.lines, 12_000L))
  }

  @Test
  fun setPlaybackSpeedValue_ignoresNaNAndInfinity_andDeleteTracksBumpsInstanceAndClampsQueue() {
    val tracks = MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS.take(3)
    val session = MusicPlaybackSession(context = null, isInspection = true, initialTracks = tracks)
    try {
      session.setPlaybackSpeedValue(1.25f)
      assertEquals(1.25f, session.playbackSpeed, 0.001f)

      session.setPlaybackSpeedValue(Float.NaN)
      assertEquals(1.25f, session.playbackSpeed, 0.001f)

      session.setPlaybackSpeedValue(Float.POSITIVE_INFINITY)
      assertEquals(1.25f, session.playbackSpeed, 0.001f)

      session.setPlaybackSpeedValue(Float.NEGATIVE_INFINITY)
      assertEquals(1.25f, session.playbackSpeed, 0.001f)

      // Queue deletion safety with out-of-range currentQueueIndex and active track deletion
      session.playTrackInContext(tracks[1], tracks)
      val instanceBeforeDelete = session.activePlayInstanceId
      session.currentQueueIndex = 99 // Deliberately out-of-bounds index
      // Deleting last track (tracks[2], which currentTrack resolves to when index is clamped) bumps instance ID cleanly
      session.deleteTracks(listOf(tracks[2]))
      assertTrue(session.activePlayInstanceId > instanceBeforeDelete)
      assertTrue(session.currentQueueIndex in session.playbackQueue.indices)
    } finally {
      session.release()
    }
  }

  @Test
  fun whisperWavCheck_distinguishes16kHzMonoPcmFromStereo44kHzAndResamplesFallback() {
    val tempDir = Files.createTempDirectory("music_whisper_wav_test").toFile()
    try {
      val wav16kMono = File(tempDir, "mono16k.wav")
      AudioEditorEngine.writeWavFile(
        AudioSampleBuffer(ShortArray(16_000) { 1000 }, sampleRate = 16_000, channels = 1),
        wav16kMono,
      )
      assertTrue(MusicPlayerEngine.isWav16kHzMonoPcm16(wav16kMono))

      val wav44kStereo = File(tempDir, "stereo44k.wav")
      AudioEditorEngine.writeWavFile(
        AudioSampleBuffer(ShortArray(88_200) { 1000 }, sampleRate = 44_100, channels = 2),
        wav44kStereo,
      )
      assertFalse(MusicPlayerEngine.isWav16kHzMonoPcm16(wav44kStereo))

      val convertedTempWav = File(tempDir, "converted_whisper.wav")
      assertTrue(MusicPlayerEngine.decodeAudioToTempWavForWhisper(wav44kStereo, convertedTempWav))
      assertTrue(MusicPlayerEngine.isWav16kHzMonoPcm16(convertedTempWav))
    } finally {
      tempDir.deleteRecursively()
    }
  }

  @Test
  fun saveEditedLyricsForTrack_persistsUpdatedLrcAndSrtSidecarsAndUpdatesSessionLyricsMap() = runBlocking {
    val tmpDir = Files.createTempDirectory("music_lyrics_edit_test").toFile()
    val musicDir = File(tmpDir, "Music").apply { mkdirs() }
    val sampleWav = MusicPlayerEngine.ensurePlayableSampleWavFile(
      tmpDir,
      MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS.first(),
    )

    val lrcTrackFile = File(musicDir, "Aurora Synth - City Lights.wav")
    val srtTrackFile = File(musicDir, "Velvet Trio - Rainy Lounge.wav")
    sampleWav.copyTo(lrcTrackFile, overwrite = true)
    sampleWav.copyTo(srtTrackFile, overwrite = true)

    val lrcFile = File(musicDir, "Aurora Synth - City Lights.lrc")
    lrcFile.writeText(
      """
      [00:01.50] Original first line
      [00:05.25] Original second line[00:09.00]
      """.trimIndent(),
      Charsets.UTF_8,
    )

    val srtFile = File(musicDir, "Velvet Trio - Rainy Lounge.srt")
    srtFile.writeText(
      """
      1
      00:00:02,000 --> 00:00:06,000
      Original jazz subtitle
      """.trimIndent(),
      Charsets.UTF_8,
    )

    try {
      val scannedTracks = MusicPlayerEngine.scanMusicDirectories(
        directories = listOf(musicDir),
        inspectMetadataRetriever = false,
      )
      val lrcTrack = scannedTracks.first { it.file == lrcTrackFile }
      val srtTrack = scannedTracks.first { it.file == srtTrackFile }

      val session = MusicPlaybackSession(context = null, initialTracks = scannedTracks)
      try {
        session.awaitLyricsIndexing()
        assertEquals(2, session.trackLyricsMap.size)

        // 1. Edit LRC lines via session -> saves to .lrc file, preserves timestamps, updates search & session state
        val existingLrcDoc = session.trackLyricsMap.getValue(lrcTrack.id)
        val editedLrcLines = listOf(
          existingLrcDoc.lines[0].copy(text = "Edited neon skyline"),
          existingLrcDoc.lines[1].copy(text = "Cruising past midnight"),
          MusicLyricLine(startMs = 10_500L, endMs = 14_000L, text = "Added third verse"),
        )
        val savedLrcDoc = session.saveEditedLyricsForTrack(lrcTrack, editedLrcLines)
        assertNotNull(savedLrcDoc)
        assertEquals("LRC", savedLrcDoc!!.sourceFormat)
        assertEquals(3, savedLrcDoc.lines.size)
        assertEquals("Edited neon skyline", savedLrcDoc.lines[0].text)
        assertEquals(1_500L, savedLrcDoc.lines[0].startMs)
        assertEquals("Cruising past midnight", savedLrcDoc.lines[1].text)
        assertEquals(9_000L, savedLrcDoc.lines[1].endMs)
        assertTrue(savedLrcDoc.lines[1].hasExplicitEnd)
        assertEquals("Added third verse", savedLrcDoc.lines[2].text)

        val reloadedLrc = MusicPlayerEngine.parseLyricsFile(lrcFile, trackDurationMs = lrcTrack.durationMs)
        assertNotNull(reloadedLrc)
        assertEquals(listOf("Edited neon skyline", "Cruising past midnight", "Added third verse"), reloadedLrc!!.lines.map { it.text })
        assertEquals(listOf(lrcTrack.id), MusicPlayerEngine.filterTracks(scannedTracks, "third verse", session.trackLyricsMap).map { it.id })

        // 2. Edit SRT lines via session -> preserves .srt file format without creating duplicate .lrc
        val existingSrtDoc = session.trackLyricsMap.getValue(srtTrack.id)
        val editedSrtLines = listOf(
          existingSrtDoc.lines[0].copy(text = "Refined saxophone solo"),
        )
        val savedSrtDoc = session.saveEditedLyricsForTrack(srtTrack, editedSrtLines)
        assertNotNull(savedSrtDoc)
        assertEquals("SRT", savedSrtDoc!!.sourceFormat)
        assertEquals("Refined saxophone solo", savedSrtDoc.lines.single().text)
        assertFalse(File(musicDir, "Velvet Trio - Rainy Lounge.lrc").exists())

        val reloadedSrt = MusicPlayerEngine.parseLyricsFile(srtFile, trackDurationMs = srtTrack.durationMs)
        assertNotNull(reloadedSrt)
        assertEquals("Refined saxophone solo", reloadedSrt!!.lines.single().text)
      } finally {
        session.release()
      }
    } finally {
      MusicPlayerEngine.resetPlaybackSession()
      MusicPlayerEngine.clearTrackMetadataCache()
      tmpDir.deleteRecursively()
    }
  }

  @Test
  fun syncQueueStableKeys_preservesUniqueKeysAcrossReordersAndDuplicateTracks() {
    val tracks = MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS.take(4)
    val queueWithDuplicate = listOf(tracks[0], tracks[1], tracks[0], tracks[2])

    val (initialEntries, nextKey1) = MusicPlayerEngine.syncQueueStableKeys(
      existingEntries = emptyList(),
      queue = queueWithDuplicate,
      nextKey = 1L,
    )
    assertEquals(4, initialEntries.size)
    assertEquals(4, initialEntries.map { it.first }.distinct().size)
    assertEquals(5L, nextKey1)

    // Fast path when entries already match reordered queue (e.g., after local drag move)
    val reorderedEntries = listOf(initialEntries[2], initialEntries[0], initialEntries[1], initialEntries[3])
    val reorderedQueue = listOf(tracks[0], tracks[0], tracks[1], tracks[2])
    val (fastPathEntries, nextKey2) = MusicPlayerEngine.syncQueueStableKeys(
      existingEntries = reorderedEntries,
      queue = reorderedQueue,
      nextKey = nextKey1,
    )
    assertEquals(reorderedEntries, fastPathEntries)
    assertEquals(nextKey1, nextKey2)

    // External append reuses existing keys and allocates a fresh unique key for the new track
    val appendedQueue = reorderedQueue + tracks[3]
    val (appendedEntries, nextKey3) = MusicPlayerEngine.syncQueueStableKeys(
      existingEntries = fastPathEntries,
      queue = appendedQueue,
      nextKey = nextKey2,
    )
    assertEquals(5, appendedEntries.size)
    assertEquals(5, appendedEntries.map { it.first }.distinct().size)
    assertEquals(reorderedEntries, appendedEntries.take(4))
    assertEquals(nextKey1, appendedEntries[4].first)
    assertEquals(nextKey1 + 1L, nextKey3)
  }

  @Test
  fun calculateQueueDragAutoScrollSpeed_respectsEdgesAndBoundaries() {
    // Inside middle of viewport -> 0f
    assertEquals(
      0f,
      MusicPlayerEngine.calculateQueueDragAutoScrollSpeed(
        pointerY = 300f,
        viewportTop = 100f,
        viewportBottom = 500f,
        edgeThresholdPx = 56f,
        maxScrollStepPx = 20f,
        canScrollBackward = true,
        canScrollForward = true,
        canMoveItemBackward = true,
        canMoveItemForward = true,
      ),
      0.001f,
    )

    // Near top edge -> negative scroll speed
    val topSpeed = MusicPlayerEngine.calculateQueueDragAutoScrollSpeed(
      pointerY = 110f,
      viewportTop = 100f,
      viewportBottom = 500f,
      edgeThresholdPx = 56f,
      maxScrollStepPx = 20f,
      canScrollBackward = true,
      canScrollForward = true,
      canMoveItemBackward = true,
      canMoveItemForward = true,
    )
    assertTrue("Expected negative top auto-scroll speed, got $topSpeed", topSpeed < 0f)

    // Near bottom edge -> positive scroll speed
    val bottomSpeed = MusicPlayerEngine.calculateQueueDragAutoScrollSpeed(
      pointerY = 490f,
      viewportTop = 100f,
      viewportBottom = 500f,
      edgeThresholdPx = 56f,
      maxScrollStepPx = 20f,
      canScrollBackward = true,
      canScrollForward = true,
      canMoveItemBackward = true,
      canMoveItemForward = true,
    )
    assertTrue("Expected positive bottom auto-scroll speed, got $bottomSpeed", bottomSpeed > 0f)

    // Cannot move backward -> 0f even near top edge
    assertEquals(
      0f,
      MusicPlayerEngine.calculateQueueDragAutoScrollSpeed(
        pointerY = 105f,
        viewportTop = 100f,
        viewportBottom = 500f,
        edgeThresholdPx = 56f,
        maxScrollStepPx = 20f,
        canScrollBackward = true,
        canScrollForward = true,
        canMoveItemBackward = false,
        canMoveItemForward = true,
      ),
      0.001f,
    )
  }

  @Test
  fun pausingPlayback_doesNotYieldAudioFocusToIdleOrPlaceholderExternalSession() {
    MusicPlayerEngine.resetPlaybackSession()
    val tracks = MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS
    val session = MusicPlaybackSession(context = null, initialTracks = tracks)
    synchronized(MusicPlayerEngine) {
      MusicPlayerEngine.activeSessionState = session
    }
    try {
      // 1. Idle/empty external MediaControllers (e.g. YouTube Music STATE_NONE or null with blank metadata)
      //    must NOT be treated as playing even if systemMusicStreamActive is true during audio drain.
      assertFalse(
        MusicPlayerEngine.resolveExternalControllerIsPlaying(
          playbackState = android.media.session.PlaybackState.STATE_NONE,
          hasTrackMetadata = false,
          hasOngoingNotification = false,
          systemMusicStreamActive = true,
        )
      )
      assertFalse(
        MusicPlayerEngine.resolveExternalControllerIsPlaying(
          playbackState = null,
          hasTrackMetadata = false,
          hasOngoingNotification = false,
          systemMusicStreamActive = true,
        )
      )
      assertFalse(
        MusicPlayerEngine.resolveExternalControllerIsPlaying(
          playbackState = android.media.session.PlaybackState.STATE_PAUSED,
          hasTrackMetadata = true,
          hasOngoingNotification = true,
          systemMusicStreamActive = true,
        )
      )
      assertFalse(
        MusicPlayerEngine.resolveExternalControllerIsPlaying(
          playbackState = android.media.session.PlaybackState.STATE_PLAYING,
          hasTrackMetadata = false,
          hasOngoingNotification = false,
          systemMusicStreamActive = false,
        )
      )
      assertTrue(
        MusicPlayerEngine.resolveExternalControllerIsPlaying(
          playbackState = android.media.session.PlaybackState.STATE_PLAYING,
          hasTrackMetadata = true,
          hasOngoingNotification = false,
          systemMusicStreamActive = false,
        )
      )

      // 2. Pause grace window activates when pausing Toolbox playback and clears on resume
      session.playTrackInContext(tracks[0], tracks)
      assertTrue(session.isPlaying)
      assertTrue(session.hasSystemAudioFocus)
      assertFalse(MusicPlayerEngine.isWithinInternalPauseAudioDrainGrace())

      session.setPlayingState(false)
      assertFalse(session.isPlaying)
      assertTrue(session.hasSystemAudioFocus)
      assertTrue(session.isActiveSystemMediaPlayer)
      val pauseTs = MusicPlayerEngine.lastInternalPauseElapsedMs
      assertTrue(pauseTs > 0L)
      assertTrue(MusicPlayerEngine.isWithinInternalPauseAudioDrainGrace(nowElapsedMs = pauseTs + 250L, lastPauseElapsedMs = pauseTs))
      assertFalse(
        MusicPlayerEngine.isWithinInternalPauseAudioDrainGrace(
          nowElapsedMs = pauseTs + MusicPlayerEngine.INTERNAL_PAUSE_AUDIO_DRAIN_GRACE_MS + 1L,
          lastPauseElapsedMs = pauseTs,
        )
      )

      // 3. An empty/placeholder external session (e.g. "YouTube Music" or blank title with no
      //    artist/album) must NEVER steal Toolbox's audio focus or populate externalSystemMediaInfo,
      //    whether inside or outside the pause drain grace window.
      MusicPlayerEngine.clearInternalPlaybackPaused()
      MusicPlayerEngine.applyExternalSystemMediaMetadata(
        title = "YouTube Music",
        artist = "",
        album = "",
        sourcePackage = "com.google.android.apps.youtube.music",
        sourceAppName = "YouTube Music",
        isPlaying = true,
        fromSystemSync = true,
      )
      assertTrue(session.hasSystemAudioFocus)
      assertTrue(session.isActiveSystemMediaPlayer)
      assertNull(MusicPlayerEngine.externalSystemMediaInfo)
      assertEquals(false, MusicPlayerEngine.activeSystemMediaInfo?.isExternalApp)

      MusicPlayerEngine.applyExternalSystemMediaMetadata(
        title = "",
        artist = "",
        album = "",
        sourcePackage = "com.google.android.apps.youtube.music",
        sourceAppName = "YouTube Music",
        isPlaying = true,
        fromSystemSync = true,
      )
      assertTrue(session.hasSystemAudioFocus)
      assertTrue(session.isActiveSystemMediaPlayer)
      assertNull(MusicPlayerEngine.externalSystemMediaInfo)

      MusicPlayerEngine.updateExternalSystemMediaSession(
        SystemMediaPlayingInfo(
          title = "YouTube Music",
          artist = "",
          album = "",
          sourcePackage = "com.google.android.apps.youtube.music",
          sourceAppName = "YouTube Music",
          isExternalApp = true,
          isPlaying = true,
          palette = MusicPlayerEngine.defaultFallbackPalette,
        )
      )
      assertTrue(session.hasSystemAudioFocus)
      assertTrue(session.isActiveSystemMediaPlayer)
      assertNull(MusicPlayerEngine.externalSystemMediaInfo)

      // 4. A real external track with metadata DOES legitimately take over when Toolbox is paused.
      MusicPlayerEngine.applyExternalSystemMediaMetadata(
        title = "Real Song",
        artist = "Real Artist",
        album = "Real Album",
        sourcePackage = "com.google.android.apps.youtube.music",
        sourceAppName = "YouTube Music",
        isPlaying = true,
        fromSystemSync = true,
      )
      assertFalse(session.hasSystemAudioFocus)
      assertFalse(session.isActiveSystemMediaPlayer)
      assertEquals("Real Song", MusicPlayerEngine.activeSystemMediaInfo?.title)

      // 4b. A subsequent empty session from another app must not overwrite a real active external session.
      MusicPlayerEngine.applyExternalSystemMediaMetadata(
        title = "YouTube Music",
        artist = "",
        album = "",
        sourcePackage = "com.google.android.apps.youtube.music",
        sourceAppName = "YouTube Music",
        isPlaying = true,
        fromSystemSync = true,
      )
      assertEquals("Real Song", MusicPlayerEngine.externalSystemMediaInfo?.title)

      // 5. Resuming Toolbox clears the pause drain grace timestamp and reclaims ownership
      session.setPlayingState(true)
      assertEquals(0L, MusicPlayerEngine.lastInternalPauseElapsedMs)
      assertTrue(session.hasSystemAudioFocus)
      assertTrue(session.isActiveSystemMediaPlayer)
    } finally {
      session.release()
      MusicPlayerEngine.resetPlaybackSession()
    }
  }

  private fun buildSyntheticMixLibrary(): List<MusicTrack> {
    val tracks = mutableListOf<MusicTrack>()
    val dur4Min = 4L * 60_000L
    // Aurora Synth — 2 Synthwave albums (6 tracks each = 48 min) + 2 Synthpop tracks
    for (i in 1..6) {
      tracks += MusicTrack(
        id = "aurora_odyssey_$i",
        title = "Odyssey Track $i",
        artist = "Aurora Synth",
        album = "Midnight Odyssey",
        genre = "Synthwave",
        durationMs = dur4Min,
        trackNumber = i,
        year = 2024,
      )
      tracks += MusicTrack(
        id = "aurora_grid_$i",
        title = "Grid Track $i",
        artist = "Aurora Synth",
        album = "Solaris Grid",
        genre = "Synthwave",
        durationMs = dur4Min,
        trackNumber = i,
        year = 2023,
      )
    }
    // Other Synthwave artists (4 artists x 4 tracks = 64 min)
    listOf("Neon Pulse", "Chrome Horizon", "Laser Drift", "VHS Dreams").forEachIndexed { aIdx, artist ->
      for (i in 1..4) {
        tracks += MusicTrack(
          id = "sw_${aIdx}_$i",
          title = "$artist Track $i",
          artist = artist,
          album = "$artist LP",
          genre = "Synthwave",
          durationMs = dur4Min,
          trackNumber = i,
          year = 2022 + (aIdx % 3),
        )
      }
    }
    // Adjacent genre: Synthpop (3 artists x 3 tracks = 36 min)
    listOf("Pastel Echo", "Velvet Circuits", "Prism Wave").forEachIndexed { aIdx, artist ->
      for (i in 1..3) {
        tracks += MusicTrack(
          id = "sp_${aIdx}_$i",
          title = "$artist Pop $i",
          artist = artist,
          album = "$artist Tape",
          genre = "Synthpop",
          durationMs = dur4Min,
          trackNumber = i,
          year = 2023,
        )
      }
    }
    // Unrelated genre from a distant era: Classical (1800s/1970s)
    for (i in 1..6) {
      tracks += MusicTrack(
        id = "classical_$i",
        title = "Symphony No. $i",
        artist = "Philharmonic Orchestra",
        album = "Timeless Works",
        genre = "Classical",
        durationMs = dur4Min,
        trackNumber = i,
        year = 1972,
      )
    }
    return tracks
  }

  @Test
  fun generateContextualMix_songSeed_pinsSongFirstTargetsOneHourAndBlendsRelated() {
    val library = buildSyntheticMixLibrary()
    val seedTrack = library.first { it.id == "aurora_odyssey_1" }
    val mix = MusicPlayerEngine.generateContextualMix(
      seed = MusicMixSeed.Song(seedTrack),
      allTracks = library,
      random = kotlin.random.Random(42),
    )

    assertEquals("Odyssey Track 1 Mix", mix.name)
    assertTrue("Mix should not be empty", mix.tracks.isNotEmpty())
    assertEquals("Seed song must be pinned at index 0", seedTrack.id, mix.tracks.first().id)
    assertEquals("Mix tracks must be unique", mix.tracks.size, mix.tracks.map { it.id }.toSet().size)
    assertTrue(
      "Mix should approach ~1h (got ${mix.totalDurationMs / 60_000L}m)",
      mix.totalDurationMs in (48L * 60_000L)..(68L * 60_000L),
    )
    assertTrue(
      "Song mix should include other artists in the same/similar genre",
      mix.tracks.any { it.artist != seedTrack.artist },
    )
    assertTrue(
      "Song mix should exclude unrelated distant-era Classical tracks when Synthwave/Synthpop fill 1h",
      mix.tracks.none { it.genre == "Classical" },
    )
  }

  @Test
  fun generateContextualMix_artistSeed_weavesSeedArtistWithRelatedArtists() {
    val library = buildSyntheticMixLibrary()
    val artist = MusicPlayerEngine.buildArtists(library).first { it.name == "Aurora Synth" }
    val mix = MusicPlayerEngine.generateContextualMix(
      seed = MusicMixSeed.Artist(artist),
      allTracks = library,
      random = kotlin.random.Random(7),
    )

    assertEquals("Aurora Synth Mix", mix.name)
    assertEquals("Aurora Synth", mix.tracks.first().artist)
    assertEquals(mix.tracks.size, mix.tracks.map { it.id }.toSet().size)
    assertTrue(
      "Artist mix should approach ~1h (got ${mix.totalDurationMs / 60_000L}m)",
      mix.totalDurationMs in (48L * 60_000L)..(68L * 60_000L),
    )
    val seedCount = mix.tracks.count { it.artist == "Aurora Synth" }
    val relatedCount = mix.tracks.count { it.artist != "Aurora Synth" }
    assertTrue("Artist mix should feature seed artist prominently ($seedCount)", seedCount >= 5)
    assertTrue("Artist mix should weave in related artists ($relatedCount)", relatedCount >= 4)
    assertTrue("Artist mix should exclude unrelated Classical tracks", mix.tracks.none { it.genre == "Classical" })
  }

  @Test
  fun generateContextualMix_albumSeed_opensWithAlbumAndCapsAlbumShare() {
    val library = buildSyntheticMixLibrary()
    val album = MusicPlayerEngine.buildAlbums(library).first { it.name == "Midnight Odyssey" }
    val mix = MusicPlayerEngine.generateContextualMix(
      seed = MusicMixSeed.Album(album),
      allTracks = library,
      random = kotlin.random.Random(19),
    )

    assertEquals("Midnight Odyssey Mix", mix.name)
    assertEquals("Midnight Odyssey", mix.tracks.first().album)
    assertEquals(mix.tracks.size, mix.tracks.map { it.id }.toSet().size)
    assertTrue(
      "Album mix should approach ~1h (got ${mix.totalDurationMs / 60_000L}m)",
      mix.totalDurationMs in (48L * 60_000L)..(68L * 60_000L),
    )
    assertTrue(
      "Album mix should blend other artists/albums in the same genre & era",
      mix.tracks.any { it.artist != album.artist && it.genre == "Synthwave" },
    )
  }

  @Test
  fun generateContextualMix_genreSeed_keepsCoreGenreDominantAndDiverse() {
    val library = buildSyntheticMixLibrary()
    val genre = MusicPlayerEngine.buildGenres(library).first { it.name == "Synthwave" }
    val mix = MusicPlayerEngine.generateContextualMix(
      seed = MusicMixSeed.Genre(genre),
      allTracks = library,
      random = kotlin.random.Random(99),
    )

    assertEquals("Synthwave Mix", mix.name)
    assertEquals("Synthwave", mix.tracks.first().genre)
    assertEquals(mix.tracks.size, mix.tracks.map { it.id }.toSet().size)
    assertTrue(
      "Genre mix should approach ~1h (got ${mix.totalDurationMs / 60_000L}m)",
      mix.totalDurationMs in (48L * 60_000L)..(68L * 60_000L),
    )
    val coreCount = mix.tracks.count { it.genre == "Synthwave" }
    assertTrue(
      "Genre mix should remain predominantly Synthwave ($coreCount / ${mix.tracks.size})",
      coreCount >= (mix.tracks.size * 7) / 10,
    )
    assertTrue(
      "Genre mix should span multiple artists",
      mix.tracks.map { it.artist }.toSet().size >= 3,
    )
  }

  @Test
  fun generateContextualMix_under42Min_triggersOneHopExpansionAndStopsGracefullyWithoutUnrelatedPadding() {
    val dur5Min = 5L * 60_000L
    // Small seed pocket: 3 tracks (15 min) of "Chiptune" by Artist A (year 2010)
    // Artist A also has 1 track in "Synthwave" (bridge track grabbed in Stage 1 / Stage 2)
    // Artist B has 3 tracks (15 min) in "Synthwave" (grabbed via 1-hop) and 3 tracks (15 min) in "Chillwave" (similar genre)
    // Completely isolated "Baroque" tracks from year 1720 (no shared artist, no genre similarity, distant era)
    val library = buildList {
      for (i in 1..3) {
        add(MusicTrack(id = "chip_$i", title = "Chip $i", artist = "Pixel Hero", album = "8-Bit", genre = "Chiptune", durationMs = dur5Min, year = 2010))
      }
      // Bridge track by Pixel Hero in Synthwave (year 2011)
      add(MusicTrack(id = "bridge_1", title = "Neon Bridge", artist = "Pixel Hero", album = "Cross", genre = "Synthwave", durationMs = dur5Min, year = 2011))
      // 1-hop neighbor in Synthwave (year 2012)
      for (i in 1..3) {
        add(MusicTrack(id = "sw_hop_$i", title = "Wave $i", artist = "Retro Rider", album = "Night", genre = "Synthwave", durationMs = dur5Min, year = 2012))
      }
      // Completely isolated Baroque pocket (year 1955 — > 10y away, 0 genre similarity, no shared artist)
      for (i in 1..6) {
        add(MusicTrack(id = "baroque_$i", title = "Fugue $i", artist = "Harpsichord Ensemble", album = "Archive", genre = "Baroque", durationMs = dur5Min, year = 1955))
      }
    }
    val chiptuneGenre = MusicPlayerEngine.buildGenres(library).first { it.name == "Chiptune" }
    val mix = MusicPlayerEngine.generateContextualMix(
      seed = MusicMixSeed.Genre(chiptuneGenre),
      allTracks = library,
      minDurationMs = MIN_MIX_PLAYLIST_DURATION_MS,
      random = kotlin.random.Random(123),
    )

    // Chiptune (15m) + Pixel Hero bridge (5m) + 1-hop Synthwave (15m) = 35m (< 42m)
    assertTrue("All Chiptune seed tracks should be included", mix.tracks.count { it.genre == "Chiptune" } == 3)
    assertTrue("Bridge track should be included", mix.tracks.any { it.id == "bridge_1" })
    assertTrue("1-hop Synthwave tracks should be pulled to grow toward 42m", mix.tracks.any { it.id.startsWith("sw_hop_") })
    assertTrue(
      "Completely unrelated Baroque tracks should NOT be padded in when 1-hop expansion finishes under 42m",
      mix.tracks.none { it.genre == "Baroque" },
    )
  }

  @Test
  fun playContextualMix_startsPlayingInCuratedOrderEvenWhenShuffleIsEnabled() {
    val library = buildSyntheticMixLibrary()
    val seedTrack = library.first { it.id == "aurora_odyssey_1" }
    val session = MusicPlaybackSession(
      context = null,
      isInspection = true,
      initialTracks = library,
    )
    try {
      session.setShuffleMode(MusicShuffleMode.SHUFFLE)
      val mix = session.playContextualMix(
        seed = MusicMixSeed.Song(seedTrack),
        random = kotlin.random.Random(42),
      )

      assertTrue(mix.tracks.isNotEmpty())
      assertTrue(session.isPlaying)
      assertEquals(0, session.currentQueueIndex)
      assertEquals(seedTrack.id, session.currentTrack?.id)
      assertEquals(mix.tracks.map { it.id }, session.playbackQueue.map { it.id })
      assertEquals(mix.tracks.map { it.id }, session.unshuffledQueue.map { it.id })
    } finally {
      session.release()
      MusicPlayerEngine.resetPlaybackSession()
    }
  }

  @Test
  fun buildDynamicHomeFeed_shufflesInUserPlaylistsArtistMixesAndAlbumMixesAlongsideSixCoreMixes() {
    val genres = listOf("Synthwave", "Jazz", "Rock", "Indie Pop", "Classical", "Ambient")
    val tracks = (1..36).map { idx ->
      val group = (idx - 1) % 6
      MusicTrack(
        id = "dyn_track_$idx",
        title = "Track $idx",
        artist = "Artist ${group + 1}",
        album = "Album ${group + 1}",
        genre = genres[group],
        durationMs = 220_000L,
        trackNumber = idx,
        lastModifiedMs = 1_700_000_000_000L + idx * 86_400_000L,
      )
    }
    val artists = MusicPlayerEngine.buildArtists(tracks)
    val albums = MusicPlayerEngine.buildAlbums(tracks)
    val coreMixes = MusicPlayerEngine.generateHomePlaylists(tracks)
    val userPlaylists = listOf(
      MusicPlaylist(id = "user_pl_1", name = "Road Trip", tracks = tracks.take(6)),
      MusicPlaylist(id = "user_pl_2", name = "Focus Flow", tracks = tracks.drop(6).take(6)),
      MusicPlaylist(id = "user_pl_3", name = "Late Night", tracks = tracks.drop(12).take(6)),
    )

    val feed = MusicPlayerEngine.buildDynamicHomeFeed(
      allTracks = tracks,
      generatedHomeMixes = coreMixes,
      userPlaylists = userPlaylists,
      artists = artists,
      albums = albums,
      favoriteArtists = setOf("Artist 2", "Artist 5"),
      favoriteAlbums = setOf("Album 3|Artist 3", "Album 6|Artist 6"),
      refreshGeneration = 0,
    )

    val coreInFeed = feed.filter { it.id in MusicPlayerEngine.HOME_PLAYLIST_IDS }
    val userInFeed = feed.filter { it.id.startsWith("user_pl_") }
    val artistMixesInFeed = feed.filter { it.id.startsWith(MusicPlayerEngine.HOME_ARTIST_MIX_ID_PREFIX) }
    val albumMixesInFeed = feed.filter { it.id.startsWith(MusicPlayerEngine.HOME_ALBUM_MIX_ID_PREFIX) }

    assertEquals("All 6 core generated mixes should be included", 6, coreInFeed.size)
    assertTrue("Expected 1–2 user playlists, got ${userInFeed.size}", userInFeed.size in 1..2)
    assertTrue("Expected 1–2 artist mixes, got ${artistMixesInFeed.size}", artistMixesInFeed.size in 1..2)
    assertTrue("Expected 1–2 album mixes, got ${albumMixesInFeed.size}", albumMixesInFeed.size in 1..2)
    assertEquals("Feed should contain no duplicate playlist IDs", feed.size, feed.map { it.id }.distinct().size)
    assertTrue("All artist/album mixes should be non-empty", (artistMixesInFeed + albumMixesInFeed).all { it.tracks.isNotEmpty() })
  }

  @Test
  fun buildDynamicHomeFeed_prefersFavoriteArtistsAndAlbums_andStaysDynamicWithZeroFavorites() {
    val genres = listOf("Synthwave", "Jazz", "Rock", "Indie Pop", "Classical", "Ambient")
    val tracks = (1..36).map { idx ->
      val group = (idx - 1) % 6
      MusicTrack(
        id = "fav_dyn_$idx",
        title = "Song $idx",
        artist = "Artist ${group + 1}",
        album = "Album ${group + 1}",
        genre = genres[group],
        durationMs = 210_000L,
        trackNumber = idx,
        lastModifiedMs = 1_700_000_000_000L + idx * 86_400_000L,
      )
    }
    val artists = MusicPlayerEngine.buildArtists(tracks)
    val albums = MusicPlayerEngine.buildAlbums(tracks)
    val coreMixes = MusicPlayerEngine.generateHomePlaylists(tracks)

    // 1. With favorites present, favorite artists and albums should be selected overwhelmingly across generations
    var favArtistHits = 0
    var favAlbumHits = 0
    for (gen in 0 until 12) {
      val feed = MusicPlayerEngine.buildDynamicHomeFeed(
        allTracks = tracks,
        generatedHomeMixes = coreMixes,
        artists = artists,
        albums = albums,
        favoriteArtists = setOf("Artist 1"),
        favoriteAlbums = setOf("Album 4|Artist 4"),
        refreshGeneration = gen,
      )
      if (feed.any { it.id == MusicPlayerEngine.homeArtistMixId("Artist 1") }) favArtistHits++
      if (feed.any { it.id == MusicPlayerEngine.homeAlbumMixId("Album 4|Artist 4") }) favAlbumHits++
    }
    assertTrue("Favorite artist should be strongly preferred across refreshes (hits=$favArtistHits/12)", favArtistHits >= 7)
    assertTrue("Favorite album should be strongly preferred across refreshes (hits=$favAlbumHits/12)", favAlbumHits >= 7)

    // 2. With zero favorites, selection should still rotate dynamically across artists & albums across refreshes
    val stats = mapOf(
      "fav_dyn_2" to TrackPlayStats(playCount = 10, totalPlayTimeMs = 2_100_000L, lastPlayedAtMs = 1_700_000_000_000L),
      "fav_dyn_5" to TrackPlayStats(playCount = 8, totalPlayTimeMs = 1_600_000L, lastPlayedAtMs = 1_700_500_000_000L),
    )
    val seenArtistMixIds = HashSet<String>()
    val seenAlbumMixIds = HashSet<String>()
    for (gen in 0 until 10) {
      val feed = MusicPlayerEngine.buildDynamicHomeFeed(
        allTracks = tracks,
        generatedHomeMixes = coreMixes,
        artists = artists,
        albums = albums,
        playStats = stats,
        refreshGeneration = gen,
      )
      feed.filter { it.id.startsWith(MusicPlayerEngine.HOME_ARTIST_MIX_ID_PREFIX) }
        .forEach { seenArtistMixIds.add(it.id) }
      feed.filter { it.id.startsWith(MusicPlayerEngine.HOME_ALBUM_MIX_ID_PREFIX) }
        .forEach { seenAlbumMixIds.add(it.id) }
    }
    assertTrue("Zero-favorites mode should dynamically rotate artists (seen=${seenArtistMixIds.size})", seenArtistMixIds.size >= 3)
    assertTrue("Zero-favorites mode should dynamically rotate albums (seen=${seenAlbumMixIds.size})", seenAlbumMixIds.size >= 3)
  }

  @Test
  fun pinnedPlaylists_stayAtTopAcrossSortsAndRefreshes_andPruneWhenDeleted() {
    val tracks = MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS
    val session = MusicPlaybackSession(
      context = null,
      isInspection = true,
      initialTracks = tracks,
    )
    try {
      session.saveQueueAsPlaylist("Gym Mix", tracks.take(4))
      val gymPlaylist = session.userPlaylists.first { it.name == "Gym Mix" }

      // Pin user playlist and a core generated mix
      assertTrue(session.togglePinPlaylist("home_mix_3"))
      assertTrue(session.togglePinPlaylist(gymPlaylist.id))

      // Newly pinned item sits at index 0, previously pinned at index 1
      assertEquals(listOf(gymPlaylist.id, "home_mix_3"), session.pinnedPlaylistIds)
      assertEquals(gymPlaylist.id, session.homeFeedPlaylists[0].id)
      assertEquals("home_mix_3", session.homeFeedPlaylists[1].id)
      assertEquals("No duplicates in home feed", session.homeFeedPlaylists.size, session.homeFeedPlaylists.map { it.id }.distinct().size)

      // Pinned playlists remain at the top after refresh and across explicit sort orders
      session.refreshHomePlaylists()
      assertEquals(gymPlaylist.id, session.homeFeedPlaylists[0].id)
      assertEquals("home_mix_3", session.homeFeedPlaylists[1].id)

      val sortedDesc = MusicPlayerEngine.partitionAndSortPlaylistsWithPins(
        playlists = session.homeFeedPlaylists,
        pinnedPlaylistIds = session.pinnedPlaylistIds,
        sortOrder = MusicSortOrder.TITLE_DESC,
      )
      assertEquals(gymPlaylist.id, sortedDesc[0].id)
      assertEquals("home_mix_3", sortedDesc[1].id)

      // Serialization round-trip
      val serialized = MusicPlayerEngine.serializePinnedPlaylistIds(session.pinnedPlaylistIds)
      assertEquals(session.pinnedPlaylistIds, MusicPlayerEngine.deserializePinnedPlaylistIds(serialized))

      // Deleting a pinned user playlist prunes it from pinnedPlaylistIds
      session.updateSavedPlaylists(emptyList())
      assertEquals(listOf("home_mix_3"), session.pinnedPlaylistIds)
      assertTrue(session.homeFeedPlaylists.none { it.id == gymPlaylist.id })

      // Unpinning a core generated mix keeps all 6 core mixes present
      assertFalse(session.togglePinPlaylist("home_mix_3"))
      assertTrue(session.pinnedPlaylistIds.isEmpty())
      assertTrue(session.homeFeedPlaylists.any { it.id == "home_mix_3" })
    } finally {
      session.release()
      MusicPlayerEngine.resetPlaybackSession()
    }
  }

  @Test
  fun rescanLibraryPicksUpAddedAndRemovedAudioFiles() {
    val tempDir = Files.createTempDirectory("toolbox_music_rescan_test").toFile()
    val firstFile = File(tempDir, "01_first_track.mp3").apply { writeBytes(byteArrayOf(0x49, 0x44, 0x33)) }
    val session = MusicPlaybackSession(
      context = null,
      initialDirectory = tempDir,
      initialGrantedFolderPaths = setOf(MusicPlayerEngine.DEFAULT_MUSIC_SCOPED_FOLDER.folderPath),
    )
    try {
      assertEquals(0, session.libraryRescanGeneration)
      assertFalse(session.isRescanningLibrary)
      assertEquals(1, session.allTracks.size)
      assertTrue(session.allTracks.any { it.file?.name == firstFile.name })

      // Add a new audio file and rescan
      val secondFile = File(tempDir, "02_second_track.mp3").apply { writeBytes(byteArrayOf(0x49, 0x44, 0x33, 0x01)) }
      session.rescanLibrary()
      assertEquals(1, session.libraryRescanGeneration)
      assertFalse(session.isRescanningLibrary)
      assertEquals(2, session.allTracks.size)
      assertTrue(session.allTracks.any { it.file?.name == secondFile.name })

      // Remove the first audio file and rescan
      assertTrue(firstFile.delete())
      session.rescanLibrary()
      assertEquals(2, session.libraryRescanGeneration)
      assertFalse(session.isRescanningLibrary)
      assertEquals(1, session.allTracks.size)
      assertEquals(secondFile.name, session.allTracks.single().file?.name)
    } finally {
      session.release()
      MusicPlayerEngine.resetPlaybackSession()
      tempDir.deleteRecursively()
    }
  }
}
