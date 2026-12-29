package com.krillion.weather.ui

/**
 * Contornos vetoriais simplificados dos 27 estados brasileiros para exibição imediata offline
 * (fallback enquanto tiles FOSS não carregam ou sem conexão).
 */
data class StateGeoShape(
    val uf: String,
    val name: String,
    val labelLat: Double,
    val labelLon: Double,
    val outline: List<Pair<Double, Double>>,
)

object WeatherBrazilGeoVectors {
    val brazilStates: List<StateGeoShape> = listOf(
        StateGeoShape(
            "AC", "Acre", -9.05, -70.55,
            listOf(-7.11 to -73.80, -7.40 to -72.10, -8.55 to -69.95, -9.90 to -67.05, -10.95 to -67.20, -11.15 to -69.60, -10.30 to -71.50, -9.40 to -72.90, -8.10 to -73.70),
        ),
        StateGeoShape(
            "AL", "Alagoas", -9.60, -36.60,
            listOf(-8.85 to -35.20, -9.15 to -36.15, -9.10 to -37.25, -9.65 to -38.10, -10.45 to -36.45, -9.65 to -35.65),
        ),
        StateGeoShape(
            "AM", "Amazonas", -3.90, -64.70,
            listOf(2.20 to -66.85, 1.55 to -62.05, -1.90 to -56.90, -4.60 to -56.55, -7.65 to -58.35, -8.65 to -61.80, -9.75 to -66.80, -7.45 to -72.95, -4.20 to -70.10, 0.50 to -69.90),
        ),
        StateGeoShape(
            "AP", "Amapá", 1.45, -51.75,
            listOf(4.25 to -51.60, 2.15 to -50.20, -0.05 to -51.20, -0.60 to -52.50, 0.90 to -54.50, 2.40 to -54.60, 3.85 to -52.60),
        ),
        StateGeoShape(
            "BA", "Bahia", -12.60, -41.70,
            listOf(-8.60 to -39.50, -9.35 to -38.05, -11.40 to -37.35, -13.00 to -38.50, -15.85 to -38.90, -18.25 to -39.65, -16.80 to -41.80, -15.20 to -43.90, -14.70 to -46.50, -11.30 to -46.10, -10.10 to -43.20, -9.25 to -41.10),
        ),
        StateGeoShape(
            "CE", "Ceará", -5.20, -39.60,
            listOf(-2.85 to -40.85, -3.70 to -38.50, -4.85 to -37.25, -6.50 to -38.40, -7.75 to -39.10, -7.25 to -40.85, -5.20 to -41.35, -3.65 to -41.25),
        ),
        StateGeoShape(
            "DF", "Distrito Federal", -15.78, -47.88,
            listOf(-15.50 to -48.28, -15.50 to -47.32, -16.05 to -47.32, -16.05 to -48.28),
        ),
        StateGeoShape(
            "ES", "Espírito Santo", -19.55, -40.65,
            listOf(-17.90 to -40.40, -18.40 to -39.70, -20.30 to -40.25, -21.30 to -40.95, -20.70 to -41.80, -18.90 to -41.30),
        ),
        StateGeoShape(
            "GO", "Goiás", -15.95, -49.60,
            listOf(-12.40 to -47.10, -14.30 to -46.05, -17.30 to -47.35, -19.45 to -50.80, -18.60 to -52.95, -16.20 to -52.60, -13.60 to -50.60, -12.90 to -49.20),
        ),
        StateGeoShape(
            "MA", "Maranhão", -4.95, -45.25,
            listOf(-1.10 to -46.05, -2.50 to -44.20, -2.85 to -41.80, -5.60 to -42.75, -7.80 to -45.00, -10.20 to -46.20, -7.40 to -47.70, -4.60 to -48.10, -2.10 to -46.80),
        ),
        StateGeoShape(
            "MG", "Minas Gerais", -18.50, -44.55,
            listOf(-14.25 to -44.25, -15.05 to -42.00, -16.65 to -40.10, -18.30 to -40.70, -20.80 to -41.90, -22.25 to -43.30, -22.90 to -46.30, -20.20 to -47.40, -19.20 to -50.90, -17.20 to -47.40, -15.30 to -46.90),
        ),
        StateGeoShape(
            "MS", "Mato Grosso do Sul", -20.50, -54.85,
            listOf(-17.20 to -54.40, -17.90 to -53.05, -19.65 to -51.05, -22.50 to -52.40, -24.05 to -54.30, -22.10 to -57.90, -19.30 to -57.90, -17.30 to -56.90),
        ),
        StateGeoShape(
            "MT", "Mato Grosso", -12.90, -55.90,
            listOf(-7.40 to -58.15, -9.85 to -50.65, -13.10 to -50.55, -16.20 to -52.60, -17.90 to -53.40, -17.30 to -57.20, -16.10 to -60.10, -13.30 to -60.50, -10.30 to -61.50, -8.80 to -59.90),
        ),
        StateGeoShape(
            "PA", "Pará", -3.90, -52.75,
            listOf(2.20 to -55.90, 1.50 to -52.40, -0.30 to -49.20, -0.90 to -46.10, -4.80 to -48.30, -7.80 to -49.10, -9.85 to -50.65, -8.90 to -58.20, -5.00 to -57.10, -1.90 to -56.90, 1.20 to -58.40),
        ),
        StateGeoShape(
            "PB", "Paraíba", -7.15, -36.85,
            listOf(-6.05 to -37.25, -6.50 to -35.00, -7.65 to -34.80, -8.25 to -37.30, -7.50 to -38.75, -6.80 to -38.55),
        ),
        StateGeoShape(
            "PE", "Pernambuco", -8.35, -37.90,
            listOf(-7.35 to -40.55, -7.60 to -37.25, -7.55 to -34.80, -8.95 to -35.15, -9.50 to -38.20, -8.65 to -41.30),
        ),
        StateGeoShape(
            "PI", "Piauí", -7.45, -42.90,
            listOf(-2.75 to -41.40, -5.20 to -41.30, -7.30 to -40.70, -9.15 to -41.20, -10.85 to -45.90, -7.60 to -45.20, -5.30 to -42.80, -3.10 to -42.05),
        ),
        StateGeoShape(
            "PR", "Paraná", -24.75, -51.65,
            listOf(-22.55 to -53.05, -22.90 to -50.00, -24.70 to -48.60, -25.95 to -48.55, -26.70 to -51.50, -26.25 to -53.80, -24.10 to -54.55),
        ),
        StateGeoShape(
            "RJ", "Rio de Janeiro", -22.25, -42.65,
            listOf(-20.80 to -41.90, -21.25 to -40.95, -22.95 to -41.95, -23.35 to -44.70, -22.45 to -44.85, -21.85 to -43.45),
        ),
        StateGeoShape(
            "RN", "Rio Grande do Norte", -5.80, -36.50,
            listOf(-4.85 to -37.25, -5.20 to -35.25, -6.50 to -35.00, -6.95 to -37.60, -6.20 to -38.55),
        ),
        StateGeoShape(
            "RO", "Rondônia", -10.85, -63.05,
            listOf(-7.95 to -62.80, -8.85 to -60.50, -12.10 to -60.10, -13.65 to -61.80, -12.20 to -65.25, -9.80 to -66.65),
        ),
        StateGeoShape(
            "RR", "Roraima", 2.05, -61.40,
            listOf(5.25 to -60.20, 3.00 to -59.80, 0.25 to -59.05, -1.50 to -61.60, 0.45 to -64.40, 2.40 to -64.40, 4.45 to -64.00, 5.10 to -61.30),
        ),
        StateGeoShape(
            "RS", "Rio Grande do Sul", -29.80, -53.40,
            listOf(-27.15 to -53.70, -27.70 to -50.65, -29.35 to -49.70, -32.20 to -52.10, -33.75 to -53.40, -32.10 to -54.70, -30.20 to -57.60, -28.40 to -55.90),
        ),
        StateGeoShape(
            "SC", "Santa Catarina", -27.25, -50.60,
            listOf(-26.00 to -48.60, -27.70 to -48.45, -29.35 to -49.70, -27.70 to -50.70, -27.15 to -53.70, -26.25 to -53.65, -26.65 to -51.45),
        ),
        StateGeoShape(
            "SE", "Sergipe", -10.60, -37.40,
            listOf(-9.60 to -37.90, -10.45 to -36.45, -11.55 to -37.40, -11.20 to -38.10, -10.30 to -38.15),
        ),
        StateGeoShape(
            "SP", "São Paulo", -22.25, -48.55,
            listOf(-19.80 to -50.90, -20.15 to -47.55, -22.40 to -44.90, -23.35 to -44.70, -25.15 to -47.95, -24.75 to -48.65, -23.15 to -50.10, -22.65 to -53.05, -20.90 to -51.90),
        ),
        StateGeoShape(
            "TO", "Tocantins", -10.20, -48.35,
            listOf(-5.20 to -48.45, -7.80 to -47.30, -10.30 to -46.20, -13.10 to -46.40, -13.45 to -49.25, -12.00 to -50.70, -9.85 to -50.55, -7.10 to -49.30),
        ),
    )
}
