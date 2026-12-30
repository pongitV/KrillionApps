package com.krillion.maps.model

import java.net.URLDecoder

sealed interface MapStyleSpec {
    data class RemoteUri(val uri: String) : MapStyleSpec
    data class InlineJson(val json: String) : MapStyleSpec
}

/**
 * Gera definicoes de estilo MapLibre 100% gratuitas e sem API key:
 * - Vetorial Claro/Escuro (OpenFreeMap com suporte a predios 3D)
 * - Satelite realista (Esri World Imagery + rotulos CARTO)
 * - Relevo 3D (OpenTopoMap + Terrarium DEM hillshade)
 * - OSM Classico (tile.openstreetmap.org)
 */
object MapsStyleEngine {
    fun specFor(style: MapViewStyle): MapStyleSpec = when (style) {
        MapViewStyle.VECTOR_LIGHT -> MapStyleSpec.RemoteUri("https://tiles.openfreemap.org/styles/liberty")
        MapViewStyle.VECTOR_DARK -> MapStyleSpec.RemoteUri("https://tiles.openfreemap.org/styles/dark")
        MapViewStyle.SATELLITE -> MapStyleSpec.InlineJson(SATELLITE_STYLE_JSON)
        MapViewStyle.TERRAIN_3D -> MapStyleSpec.InlineJson(TERRAIN_STYLE_JSON)
        MapViewStyle.OSM_CLASSIC -> MapStyleSpec.InlineJson(OSM_CLASSIC_STYLE_JSON)
    }

    private const val SATELLITE_STYLE_JSON = """
{
  "version": 8,
  "name": "Krillion Satellite",
  "sources": {
    "esri-sat": {
      "type": "raster",
      "tiles": ["https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}"],
      "tileSize": 256,
      "maxzoom": 19,
      "attribution": "Esri World Imagery"
    },
    "carto-labels": {
      "type": "raster",
      "tiles": ["https://a.basemaps.cartocdn.com/rastertiles/voyager_only_labels/{z}/{x}/{y}.png"],
      "tileSize": 256,
      "maxzoom": 19,
      "attribution": "CARTO / OpenStreetMap"
    }
  },
  "layers": [
    { "id": "sat-base", "type": "raster", "source": "esri-sat", "minzoom": 0, "maxzoom": 22 },
    { "id": "sat-labels", "type": "raster", "source": "carto-labels", "minzoom": 0, "maxzoom": 22, "paint": { "raster-opacity": 0.92 } }
  ]
}
"""

    private const val TERRAIN_STYLE_JSON = """
{
  "version": 8,
  "name": "Krillion 3D Relief",
  "sources": {
    "opentopo": {
      "type": "raster",
      "tiles": [
        "https://a.tile.opentopomap.org/{z}/{x}/{y}.png",
        "https://b.tile.opentopomap.org/{z}/{x}/{y}.png"
      ],
      "tileSize": 256,
      "maxzoom": 17,
      "attribution": "OpenTopoMap / OpenStreetMap"
    },
    "terrarium-dem": {
      "type": "raster-dem",
      "tiles": ["https://s3.amazonaws.com/elevation-tiles-prod/terrarium/{z}/{x}/{y}.png"],
      "encoding": "terrarium",
      "tileSize": 256,
      "maxzoom": 15,
      "attribution": "AWS Terrain Tiles"
    }
  },
  "layers": [
    { "id": "topo-base", "type": "raster", "source": "opentopo", "minzoom": 0, "maxzoom": 22 },
    {
      "id": "topo-hillshade",
      "type": "hillshade",
      "source": "terrarium-dem",
      "paint": {
        "hillshade-exaggeration": 0.72,
        "hillshade-shadow-color": "#1E293B",
        "hillshade-highlight-color": "#FFFBEB",
        "hillshade-accent-color": "#94A3B8"
      }
    }
  ]
}
"""

    private const val OSM_CLASSIC_STYLE_JSON = """
{
  "version": 8,
  "name": "Krillion OSM Classic",
  "sources": {
    "osm": {
      "type": "raster",
      "tiles": ["https://tile.openstreetmap.org/{z}/{x}/{y}.png"],
      "tileSize": 256,
      "maxzoom": 19,
      "attribution": "OpenStreetMap"
    }
  },
  "layers": [
    { "id": "osm-base", "type": "raster", "source": "osm", "minzoom": 0, "maxzoom": 22 }
  ]
}
"""

    fun buildRouteGeoJson(coords: List<GeoPoint>): String {
        if (coords.size < 2) {
            return "{\"type\":\"FeatureCollection\",\"features\":[]}"
        }
        val sb = StringBuilder(coords.size * 28 + 96)
        sb.append("{\"type\":\"Feature\",\"properties\":{},\"geometry\":{\"type\":\"LineString\",\"coordinates\":[")
        coords.forEachIndexed { idx, p ->
            if (idx > 0) sb.append(',')
            sb.append('[').append(p.lon).append(',').append(p.lat).append(']')
        }
        sb.append("]}}")
        return sb.toString()
    }

    fun buildPointGeoJson(lat: Double, lon: Double, bearingDeg: Float = 0f): String =
        "{\"type\":\"Feature\",\"properties\":{\"bearing\":$bearingDeg},\"geometry\":{\"type\":\"Point\",\"coordinates\":[$lon,$lat]}}"

    fun emptyFeatureCollection(): String =
        "{\"type\":\"FeatureCollection\",\"features\":[]}"

    fun parseGeoUri(raw: String?): Pair<GeoPoint, String?>? {
        if (raw.isNullOrBlank() || !raw.startsWith("geo:", ignoreCase = true)) return null
        val body = raw.substring(4)
        val coordPart = body.substringBefore('?').trim()
        val queryPart = body.substringAfter('?', "")
        val labelFromQ = queryPart.split('&')
            .firstOrNull { it.startsWith("q=") }
            ?.substringAfter("q=")
            ?.let { runCatching { URLDecoder.decode(it, "UTF-8") }.getOrDefault(it) }

        val coordPair = coordPart.split(',')
        val lat = coordPair.getOrNull(0)?.toDoubleOrNull()
        val lon = coordPair.getOrNull(1)?.toDoubleOrNull()
        if (lat != null && lon != null && !(lat == 0.0 && lon == 0.0)) {
            val cleanLabel = labelFromQ?.substringAfter('(')?.substringBeforeLast(')')?.takeIf { it.isNotBlank() }
            return GeoPoint(lat.coerceIn(-85.0, 85.0), lon.coerceIn(-180.0, 180.0)) to cleanLabel
        }
        // Fallback: geo:0,0?q=-23.55,-46.63(Label)
        if (!labelFromQ.isNullOrBlank()) {
            val insideCoords = labelFromQ.substringBefore('(').trim().split(',')
            val qlat = insideCoords.getOrNull(0)?.toDoubleOrNull()
            val qlon = insideCoords.getOrNull(1)?.toDoubleOrNull()
            if (qlat != null && qlon != null) {
                val lbl = if (labelFromQ.contains('(')) {
                    labelFromQ.substringAfter('(').substringBeforeLast(')').trim().takeIf { it.isNotBlank() }
                } else null
                return GeoPoint(qlat.coerceIn(-85.0, 85.0), qlon.coerceIn(-180.0, 180.0)) to lbl
            }
        }
        return null
    }
}
