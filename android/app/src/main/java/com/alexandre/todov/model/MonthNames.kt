package com.alexandre.todov.model

private val MESES_PT = listOf(
    "Janeiro", "Fevereiro", "Março", "Abril", "Maio", "Junho",
    "Julho", "Agosto", "Setembro", "Outubro", "Novembro", "Dezembro"
)

private val MONTHS_EN = listOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December"
)

/** Nomes dos meses no idioma atual, de 1 a 12 / Month names in the current language, 1 to 12 */
val MESES_NOMES: Map<Int, String>
    get() = (if (isPortuguese) MESES_PT else MONTHS_EN)
        .mapIndexed { i, name -> i + 1 to name }.toMap()
