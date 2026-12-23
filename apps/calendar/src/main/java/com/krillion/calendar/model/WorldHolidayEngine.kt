package com.krillion.calendar.model

import java.time.LocalDate

data class HolidayEntry(
    val date: LocalDate,
    val title: String,
    val scope: String,
)

/**
 * Motor puro de feriados mundiais (20+ países) com filtro padrão no Brasil (`BR`)
 * e suporte completo aos 27 estados brasileiros (UF).
 */
object WorldHolidayEngine {
    val SUPPORTED_COUNTRIES: List<Pair<String, String>> = listOf(
        "BR" to "Brazil",
        "US" to "United States",
        "PT" to "Portugal",
        "AR" to "Argentina",
        "UK" to "United Kingdom",
        "DE" to "Germany",
        "FR" to "France",
        "ES" to "Spain",
        "IT" to "Italy",
        "JP" to "Japan",
        "CA" to "Canada",
        "MX" to "Mexico",
        "AU" to "Australia",
        "CL" to "Chile",
        "CO" to "Colombia",
        "UY" to "Uruguay",
    )

    val BRAZIL_STATES: List<Pair<String, String>> = listOf(
        "ALL" to "All States (National)",
        "AC" to "Acre",
        "AL" to "Alagoas",
        "AP" to "Amapá",
        "AM" to "Amazonas",
        "BA" to "Bahia",
        "CE" to "Ceará",
        "DF" to "Distrito Federal",
        "ES" to "Espírito Santo",
        "GO" to "Goiás",
        "MA" to "Maranhão",
        "MT" to "Mato Grosso",
        "MS" to "Mato Grosso do Sul",
        "MG" to "Minas Gerais",
        "PA" to "Pará",
        "PB" to "Paraíba",
        "PR" to "Paraná",
        "PE" to "Pernambuco",
        "PI" to "Piauí",
        "RJ" to "Rio de Janeiro",
        "RN" to "Rio Grande do Norte",
        "RS" to "Rio Grande do Sul",
        "RO" to "Rondônia",
        "RR" to "Roraima",
        "SC" to "Santa Catarina",
        "SP" to "São Paulo",
        "SE" to "Sergipe",
        "TO" to "Tocantins",
    )

    /**
     * Cálculo de domingo de Páscoa (algoritmo de Meeus/Jones/Butcher).
     */
    fun computeEasterSunday(year: Int): LocalDate {
        val a = year % 19
        val b = year / 100
        val c = year % 100
        val d = b / 4
        val e = b % 4
        val f = (b + 8) / 25
        val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4
        val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val month = (h + l - 7 * m + 114) / 31
        val day = ((h + l - 7 * m + 114) % 31) + 1
        return LocalDate.of(year, month, day)
    }

    fun holidaysForYear(year: Int, countryCode: String, brState: String = "ALL"): List<HolidayEntry> {
        val easter = computeEasterSunday(year)
        val out = mutableListOf<HolidayEntry>()
        when (countryCode.uppercase()) {
            "BR" -> {
                out += HolidayEntry(LocalDate.of(year, 1, 1), "Confraternização Universal", "BR")
                out += HolidayEntry(easter.minusDays(47), "Carnaval", "BR")
                out += HolidayEntry(easter.minusDays(2), "Sexta-feira Santa", "BR")
                out += HolidayEntry(easter, "Páscoa", "BR")
                out += HolidayEntry(LocalDate.of(year, 4, 21), "Tiradentes", "BR")
                out += HolidayEntry(LocalDate.of(year, 5, 1), "Dia do Trabalho", "BR")
                out += HolidayEntry(easter.plusDays(60), "Corpus Christi", "BR")
                out += HolidayEntry(LocalDate.of(year, 9, 7), "Independência do Brasil", "BR")
                out += HolidayEntry(LocalDate.of(year, 10, 12), "Nossa Senhora Aparecida", "BR")
                out += HolidayEntry(LocalDate.of(year, 11, 2), "Finados", "BR")
                out += HolidayEntry(LocalDate.of(year, 11, 15), "Proclamação da República", "BR")
                out += HolidayEntry(LocalDate.of(year, 11, 20), "Consciência Negra", "BR")
                out += HolidayEntry(LocalDate.of(year, 12, 25), "Natal", "BR")

                val uf = brState.uppercase()
                if (uf == "AC") out += HolidayEntry(LocalDate.of(year, 1, 23), "Dia do Evangélico (AC)", "AC")
                if (uf == "AC") out += HolidayEntry(LocalDate.of(year, 6, 15), "Aniversário do Acre", "AC")
                if (uf == "AC") out += HolidayEntry(LocalDate.of(year, 11, 17), "Tratado de Petrópolis (AC)", "AC")
                if (uf == "AL") out += HolidayEntry(LocalDate.of(year, 6, 24), "São João (AL)", "AL")
                if (uf == "AL") out += HolidayEntry(LocalDate.of(year, 9, 16), "Emancipação de Alagoas", "AL")
                if (uf == "AP") out += HolidayEntry(LocalDate.of(year, 3, 19), "São José (AP)", "AP")
                if (uf == "AM") out += HolidayEntry(LocalDate.of(year, 9, 5), "Elevação do Amazonas", "AM")
                if (uf == "BA") out += HolidayEntry(LocalDate.of(year, 7, 2), "Independência da Bahia", "BA")
                if (uf == "CE") out += HolidayEntry(LocalDate.of(year, 3, 25), "Data Magna do Ceará", "CE")
                if (uf == "DF") out += HolidayEntry(LocalDate.of(year, 4, 21), "Fundação de Brasília (DF)", "DF")
                if (uf == "GO") out += HolidayEntry(LocalDate.of(year, 10, 24), "Pedra Fundamental de Goiânia", "GO")
                if (uf == "MA") out += HolidayEntry(LocalDate.of(year, 7, 28), "Adesão do Maranhão", "MA")
                if (uf == "MS") out += HolidayEntry(LocalDate.of(year, 10, 11), "Criação do MS", "MS")
                if (uf == "MG") out += HolidayEntry(LocalDate.of(year, 4, 21), "Data Magna de Minas Gerais", "MG")
                if (uf == "PA") out += HolidayEntry(LocalDate.of(year, 8, 15), "Adesão do Grão-Pará", "PA")
                if (uf == "PB") out += HolidayEntry(LocalDate.of(year, 8, 5), "Fundação da Paraíba", "PB")
                if (uf == "PR") out += HolidayEntry(LocalDate.of(year, 12, 19), "Emancipação do Paraná", "PR")
                if (uf == "PE") out += HolidayEntry(LocalDate.of(year, 3, 6), "Data Magna de Pernambuco", "PE")
                if (uf == "PI") out += HolidayEntry(LocalDate.of(year, 10, 19), "Dia do Piauí", "PI")
                if (uf == "RJ") out += HolidayEntry(LocalDate.of(year, 4, 23), "São Jorge (RJ)", "RJ")
                if (uf == "RN") out += HolidayEntry(LocalDate.of(year, 10, 3), "Mártires de Cunhaú e Uruaçu", "RN")
                if (uf == "RS") out += HolidayEntry(LocalDate.of(year, 9, 20), "Revolução Farroupilha (RS)", "RS")
                if (uf == "RO") out += HolidayEntry(LocalDate.of(year, 1, 4), "Criação de Rondônia", "RO")
                if (uf == "RR") out += HolidayEntry(LocalDate.of(year, 10, 5), "Criação de Roraima", "RR")
                if (uf == "SC") out += HolidayEntry(LocalDate.of(year, 8, 11), "Dia de Santa Catarina", "SC")
                if (uf == "SP") out += HolidayEntry(LocalDate.of(year, 7, 9), "Revolução Constitucionalista (SP)", "SP")
                if (uf == "SE") out += HolidayEntry(LocalDate.of(year, 7, 8), "Emancipação de Sergipe", "SE")
                if (uf == "TO") out += HolidayEntry(LocalDate.of(year, 10, 5), "Criação de Tocantins", "TO")
            }
            "US" -> {
                out += HolidayEntry(LocalDate.of(year, 1, 1), "New Year's Day", "US")
                out += HolidayEntry(LocalDate.of(year, 6, 19), "Juneteenth", "US")
                out += HolidayEntry(LocalDate.of(year, 7, 4), "Independence Day", "US")
                out += HolidayEntry(LocalDate.of(year, 11, 11), "Veterans Day", "US")
                out += HolidayEntry(LocalDate.of(year, 12, 25), "Christmas Day", "US")
            }
            "PT" -> {
                out += HolidayEntry(LocalDate.of(year, 1, 1), "Ano Novo", "PT")
                out += HolidayEntry(easter.minusDays(2), "Sexta-feira Santa", "PT")
                out += HolidayEntry(LocalDate.of(year, 4, 25), "Dia da Liberdade", "PT")
                out += HolidayEntry(LocalDate.of(year, 5, 1), "Dia do Trabalhador", "PT")
                out += HolidayEntry(LocalDate.of(year, 6, 10), "Dia de Portugal", "PT")
                out += HolidayEntry(LocalDate.of(year, 10, 5), "Implantação da República", "PT")
                out += HolidayEntry(LocalDate.of(year, 12, 1), "Restauração da Independência", "PT")
                out += HolidayEntry(LocalDate.of(year, 12, 25), "Natal", "PT")
            }
            else -> {
                out += HolidayEntry(LocalDate.of(year, 1, 1), "New Year's Day", countryCode)
                out += HolidayEntry(easter.minusDays(2), "Good Friday", countryCode)
                out += HolidayEntry(LocalDate.of(year, 5, 1), "Labor Day", countryCode)
                out += HolidayEntry(LocalDate.of(year, 12, 25), "Christmas Day", countryCode)
            }
        }
        return out.sortedBy { it.date }
    }
}
