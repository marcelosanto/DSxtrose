package com.capixabaapps.dsxtrose.core

import com.capixabaapps.dsxtrose.data.db.RomEntity
import java.net.URLDecoder

// O SAF fornece o mesmo documentId por OpenDocument e pela árvore da pasta.
// A URI persistida continua intacta para manter a permissão e a chave dos saves.
private val documentPath = Regex("""content://([^/?#]+)/(?:tree/[^/?#]+/)?document/([^/?#]+)""")

internal fun documentKey(uri: String): String {
    val match = documentPath.matchEntire(uri) ?: return uri
    val id = try {
        URLDecoder.decode(match.groupValues[2].replace("+", "%2B"), "UTF-8")
    } catch (_: IllegalArgumentException) {
        return uri
    }
    return "saf://${match.groupValues[1]}/$id"
}

internal fun List<RomEntity>.libraryRoms(): List<RomEntity> =
    groupBy { documentKey(it.uri) }.values.map { aliases ->
        // Manter os registros anteriores para que os slots de ambos ainda abram.
        aliases.maxWith(compareBy<RomEntity> { it.lastPlayedAt }
            .thenBy { it.playTimeSeconds }.thenBy { it.isFavorite }.thenByDescending { it.id })
    }

internal fun belongsToTree(uri: String, tree: String) =
    uri.startsWith(tree.trimEnd('/') + "/document/")
