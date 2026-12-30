package com.musicplayer.lytrix.spotify.sync

import java.util.concurrent.ConcurrentHashMap

/**
 * Thread-safe provider for Spotify GQL persisted-query hashes.
 * Initialized with verified defaults from Meld.
 * Can be dynamically updated from remote JSON registry at runtime.
 */
object SpotifyHashProvider {

    const val BUNDLED_LAST_UPDATED_ISO = "2026-12-29T14:48:29Z"

    enum class HashSource { HARDCODED, CACHED, REMOTE }

    data class GqlHashEntry(
        val hash: String,
        val previousHash: String? = null,
        val source: HashSource = HashSource.HARDCODED,
    )

    private val hashes = ConcurrentHashMap<String, GqlHashEntry>()

    init {
        loadHardcodedDefaults()
    }

    private fun loadHardcodedDefaults() {
        val defaults = mapOf(
            "profileAttributes" to GqlHashEntry(
                hash = "08ffb4730af3746e04a8301396f20875dbbce10c75243803091a9274eacc8ac0",
                previousHash = "b197b5adb4b761690f76ad9d9fb278c14c14e7331f357c04a56e7001af7106e0",
            ),
            "libraryV3" to GqlHashEntry(
                hash = "83c39c86ce0bd2f045ba068154ef1bf7a75483951fa1c7f1bf28a77b9540f38c",
                previousHash = "390c78e5b951029bad359785e69b07b536a509c581cbcd0aded5e5067f187455",
            ),
            "fetchPlaylist" to GqlHashEntry(
                hash = "5c94045b048151be305a86df3e5c339309cbe07082e2f7975dbf14b055b06e6b",
                previousHash = "9d10e82a075b6d371a5a8161fc8b1b802ca55971d52bb79d127a0251a432c57e",
            ),
            "fetchLibraryTracks" to GqlHashEntry(
                hash = "087278b20b743578a6262c2b0b4bcd20d879c503cc359a2285baf083ef944240",
            ),
            "searchDesktop" to GqlHashEntry(
                hash = "dd4baf2c2759133c5422531bda654eadd8363589991778e0496abb8b9d9a40bc",
                previousHash = "db61238974d27839a136c9dc02bfdbe3fab7635f21cf85976ebff9a1ee281345",
            ),
            "searchTracks" to GqlHashEntry(
                hash = "bc1ca2fcd0ba1013a0fc88e6cc4f190af501851e3dafd3e1ef85840297694428",
            ),
            "queryArtistOverview" to GqlHashEntry(
                hash = "eafb1620d783ece118e72fbfede2b0064483e029d3c1aafafa1c2de0e25a89e7",
                previousHash = "9f8134ef565e78621f1e1793555bd6633c5ac144ae0f89604ed3ae3f80b3c8e6",
            ),
            "getAlbum" to GqlHashEntry(
                hash = "0b6ce3511e1b02e4a40fa95440f992acbe85080eb308af9194322d708fc1914f",
                previousHash = "11c9cad9cb24c4f9e25ef9456f68621cfd6006a90f679e729c1d2f2fd70dfe16",
            ),
            "queryWhatsNewFeed" to GqlHashEntry(
                hash = "d889c8c936ab192af8ced595427f5ba2acdf63478fdc0a181c8d477f8322630e",
                previousHash = "3b53dede3c6054e8b7c962dd280eb6761c5d1c82b06b039f4110d76a62b4966b",
            ),
            "addToPlaylist" to GqlHashEntry(
                hash = "b907ad6b088d5bf7680fa81198996d58398c2d55dfcdf59fcc959e0be98a418a",
                previousHash = "47b2a1234b17748d332dd0431534f22450e9ecbb3d5ddcdacbd83368636a0990",
            ),
            "removeFromPlaylist" to GqlHashEntry(
                hash = "b907ad6b088d5bf7680fa81198996d58398c2d55dfcdf59fcc959e0be98a418a",
                previousHash = "47b2a1234b17748d332dd0431534f22450e9ecbb3d5ddcdacbd83368636a0990",
            ),
            "moveItemsInPlaylist" to GqlHashEntry(
                hash = "b907ad6b088d5bf7680fa81198996d58398c2d55dfcdf59fcc959e0be98a418a",
                previousHash = "47b2a1234b17748d332dd0431534f22450e9ecbb3d5ddcdacbd83368636a0990",
            ),
            "editablePlaylists" to GqlHashEntry(
                hash = "d5c4b8096437dcc2ac9528c91dfcd299e35b747cda2f8f75d28f41f49c5092ba",
            ),
            "addToLibrary" to GqlHashEntry(
                hash = "896ebcb47815681340860d121cb5d494e157e2a78d3950385cd54e0393c67148",
                previousHash = "1ad0d40b3c09660d818b9e770eb1e84745dfbe941df159a64f8772b6fa2bfc3a",
            ),
            "removeFromLibrary" to GqlHashEntry(
                hash = "896ebcb47815681340860d121cb5d494e157e2a78d3950385cd54e0393c67148",
                previousHash = "1ad0d40b3c09660d818b9e770eb1e84745dfbe941df159a64f8772b6fa2bfc3a",
            ),
            "browsePage" to GqlHashEntry(
                hash = "6725ed9af4252225fb94a93debf333e019889f1e2ee732642a3285d0f342ed2d",
                previousHash = "f5c4e6d668f5716464a231c1cc8b22c1cbf6ad68b09929fd7de813a30581298b",
            ),
            "home" to GqlHashEntry(
                hash = "b15801631eddd11480e2ffff75f2e7e68678c3f2fa4e9893829ee6b7dff1ff0b",
                previousHash = "e8cedfc1aa7cc8bad7a83a3f39456164fbca7eb92dd626640a5910991ec898c0",
            ),
        )
        hashes.putAll(defaults)
    }

    fun getHash(operationName: String): String =
        hashes[operationName]?.hash
            ?: error("No hash registered for GQL operation: $operationName")

    fun getHashOrNull(operationName: String): String? =
        hashes[operationName]?.hash

    fun getPreviousHash(operationName: String): String? =
        hashes[operationName]?.previousHash

    fun updateHashes(
        remoteHashes: Map<String, GqlHashEntry>,
        source: HashSource,
    ) {
        remoteHashes.forEach { (op, remote) ->
            hashes[op] = GqlHashEntry(
                hash = remote.hash,
                previousHash = remote.previousHash,
                source = source,
            )
        }
    }

    fun getAll(): Map<String, GqlHashEntry> = hashes.toMap()
}
