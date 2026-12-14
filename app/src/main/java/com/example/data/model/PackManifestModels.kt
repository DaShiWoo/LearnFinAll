package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class PacksManifest(
    @Json(name = "manifest_version") val manifestVersion: Int = 1,
    @Json(name = "packs") val packs: List<ContentPackMeta> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ContentPackMeta(
    @Json(name = "pack_id") val packId: String,
    @Json(name = "asset_path") val assetPath: String,
    @Json(name = "pack_version") val packVersion: Int = 1,
    @Json(name = "schema_version") val schemaVersion: Int = 22,
    @Json(name = "sha256") val sha256: String = "",
    @Json(name = "order_range") val orderRange: List<Int> = emptyList(),
    @Json(name = "unlock_policy") val unlockPolicy: String = "always"
)
