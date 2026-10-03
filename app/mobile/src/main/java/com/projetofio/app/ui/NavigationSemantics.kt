package com.projetofio.app.ui

/**
 * Pure functions and contracts for application navigation, bottom navigation bar,
 * tab destinations, and accessibility labels.
 */

fun bottomNavigationTestTag(): String = "fio-bottom-navigation"

fun navigationItemTestTag(index: Int): String = when (index) {
    0 -> "fio-nav-inicio"
    1 -> "fio-nav-arquivo"
    2 -> "fio-nav-voce"
    else -> "fio-nav-ajustes"
}

fun navigationItemClickLabel(label: String): String = "Abrir $label"

fun navigationItemDescription(label: String): String = "Abrir $label"

fun destinationLabel(index: Int): String = when (index) {
    0 -> "Início"
    1 -> "Arquivo"
    2 -> "Você"
    3 -> "Ajustes"
    else -> "Destino desconhecido"
}

fun destinationCount(): Int = 4
