package com.example.data.repository

import android.content.Context
import com.example.data.model.GameCatalogManifest
import com.example.data.model.GameModule
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 100% offline local catalog repository loading modular game JSON bundles from assets/games/.
 * Adding a new game or genre only requires adding a JSON file and registering it in manifest.json.
 */
class GameCatalogRepository(private val context: Context) {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val manifestAdapter = moshi.adapter(GameCatalogManifest::class.java)
    private val gameAdapter = moshi.adapter(GameModule::class.java)

    @Volatile
    private var cachedGames: List<GameModule>? = null

    suspend fun loadGames(): List<GameModule> {
        cachedGames?.let { return it }
        return withContext(Dispatchers.IO) {
            val manifestJson = context.assets.open("games/manifest.json")
                .bufferedReader()
                .use { it.readText() }
            val manifest = requireNotNull(manifestAdapter.fromJson(manifestJson)) {
                "Failed to parse games/manifest.json"
            }

            val loaded = manifest.games.mapNotNull { fileName ->
                val raw = context.assets.open("games/$fileName")
                    .bufferedReader()
                    .use { it.readText() }
                gameAdapter.fromJson(raw)
            }
            cachedGames = loaded
            loaded
        }
    }
}
