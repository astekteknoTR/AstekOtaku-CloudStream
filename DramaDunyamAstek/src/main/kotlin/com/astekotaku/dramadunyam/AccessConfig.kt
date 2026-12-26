package com.astekotaku.dramadunyam

// Deliberately unconfigured until catalogue and rights-holder permissions are provided.
// Do not populate from unverified web pages or self-declared license tags.
internal object AccessConfig {
    val feedUrl: String? = null
    val metadataHosts: Set<String> = emptySet()
    // Permission reference -> exact HTTPS media/asset hosts covered by documented permission.
    val rights: Map<String, Set<String>> = emptyMap()
}
