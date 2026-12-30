package com.krillion.maps.model

import com.krillion.core.common.KrillionJson

object MapsJsonCodec {
    fun encode(db: MapsDatabase): String {
        val sb = StringBuilder(2048)
        sb.append("{\"schema\":1,\"lastLat\":").append(db.lastLat)
        sb.append(",\"lastLon\":").append(db.lastLon)
        sb.append(",\"lastZoom\":").append(db.lastZoom)
        sb.append(",\"settings\":{")
        sb.append("\"mapStyle\":"); KrillionJson.appendQuoted(sb, db.settings.mapStyle.name)
        sb.append(",\"is3dCamera\":").append(db.settings.is3dCamera)
        sb.append(",\"userMarker\":"); KrillionJson.appendQuoted(sb, db.settings.userMarker.name)
        sb.append(",\"markerAccentHex\":"); KrillionJson.appendQuoted(sb, db.settings.markerAccentHex)
        sb.append(",\"travelMode\":"); KrillionJson.appendQuoted(sb, db.settings.travelMode.name)
        sb.append(",\"navPovMode\":"); KrillionJson.appendQuoted(sb, db.settings.navPovMode.name)
        sb.append(",\"voiceGuidance\":").append(db.settings.voiceGuidance)
        sb.append(",\"useMiles\":").append(db.settings.useMiles)
        sb.append(",\"keepScreenOnNav\":").append(db.settings.keepScreenOnNav)
        sb.append("},\"savedPlaces\":[")
        db.savedPlaces.forEachIndexed { idx, p ->
            if (idx > 0) sb.append(',')
            sb.append("{\"id\":"); KrillionJson.appendQuoted(sb, p.id)
            sb.append(",\"name\":"); KrillionJson.appendQuoted(sb, p.name)
            sb.append(",\"subtitle\":"); KrillionJson.appendQuoted(sb, p.subtitle)
            sb.append(",\"lat\":").append(p.lat)
            sb.append(",\"lon\":").append(p.lon)
            sb.append(",\"category\":"); KrillionJson.appendQuoted(sb, p.category)
            sb.append(",\"createdAt\":").append(p.createdAtMillis)
            sb.append('}')
        }
        sb.append("],\"recentSearches\":[")
        db.recentSearches.take(25).forEachIndexed { idx, r ->
            if (idx > 0) sb.append(',')
            sb.append("{\"name\":"); KrillionJson.appendQuoted(sb, r.name)
            sb.append(",\"subtitle\":"); KrillionJson.appendQuoted(sb, r.subtitle)
            sb.append(",\"lat\":").append(r.lat)
            sb.append(",\"lon\":").append(r.lon)
            sb.append('}')
        }
        sb.append("]}")
        return sb.toString()
    }

    fun decode(rawJson: String): MapsDatabase? {
        val root = KrillionJson.parseObject(rawJson) ?: return null
        val sm = root["settings"] as? Map<*, *>
        val settings = MapsSettings(
            mapStyle = MapViewStyle.entries.firstOrNull { it.name == sm?.get("mapStyle") as? String }
                ?: MapViewStyle.VECTOR_DARK,
            is3dCamera = sm?.get("is3dCamera") as? Boolean ?: false,
            userMarker = UserMarkerStyle.entries.firstOrNull { it.name == sm?.get("userMarker") as? String }
                ?: UserMarkerStyle.ARROW_3D,
            markerAccentHex = (sm?.get("markerAccentHex") as? String)?.takeIf { it.startsWith("#") && it.length == 7 }
                ?: "#FF6D1A",
            travelMode = TravelMode.entries.firstOrNull { it.name == sm?.get("travelMode") as? String }
                ?: TravelMode.DRIVING,
            navPovMode = NavigationPovMode.entries.firstOrNull { it.name == sm?.get("navPovMode") as? String }
                ?: NavigationPovMode.FOLLOW_HEADING,
            voiceGuidance = sm?.get("voiceGuidance") as? Boolean ?: true,
            useMiles = sm?.get("useMiles") as? Boolean ?: false,
            keepScreenOnNav = sm?.get("keepScreenOnNav") as? Boolean ?: true,
        )

        val places = (root["savedPlaces"] as? List<*>)?.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            val id = m["id"] as? String ?: return@mapNotNull null
            val name = (m["name"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val lat = (m["lat"] as? Number)?.toDouble() ?: return@mapNotNull null
            val lon = (m["lon"] as? Number)?.toDouble() ?: return@mapNotNull null
            SavedPlace(
                id = id,
                name = name,
                subtitle = (m["subtitle"] as? String).orEmpty(),
                lat = lat.coerceIn(-85.0, 85.0),
                lon = lon.coerceIn(-180.0, 180.0),
                category = (m["category"] as? String).orEmpty().ifBlank { "fav" },
                createdAtMillis = (m["createdAt"] as? Number)?.toLong() ?: 0L,
            )
        }.orEmpty()

        val recents = (root["recentSearches"] as? List<*>)?.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            val name = (m["name"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val lat = (m["lat"] as? Number)?.toDouble() ?: return@mapNotNull null
            val lon = (m["lon"] as? Number)?.toDouble() ?: return@mapNotNull null
            SearchPlaceResult(
                name = name,
                subtitle = (m["subtitle"] as? String).orEmpty(),
                lat = lat.coerceIn(-85.0, 85.0),
                lon = lon.coerceIn(-180.0, 180.0),
            )
        }.orEmpty()

        val lastLat = ((root["lastLat"] as? Number)?.toDouble() ?: -23.5505).coerceIn(-85.0, 85.0)
        val lastLon = ((root["lastLon"] as? Number)?.toDouble() ?: -46.6333).coerceIn(-180.0, 180.0)
        val lastZoom = ((root["lastZoom"] as? Number)?.toDouble() ?: 13.0).coerceIn(2.0, 20.0)

        return MapsDatabase(
            savedPlaces = places,
            recentSearches = recents,
            settings = settings,
            lastLat = lastLat,
            lastLon = lastLon,
            lastZoom = lastZoom,
        )
    }
}
