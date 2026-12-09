package com.sentinel.recaudacion.ui.setup

/** Clave de entrada. Se pide en cada apertura y no toca el registro del equipo. */
object AppPassword {
    private const val PASSWORD = "ualadavsilva"

    fun check(input: String): Boolean = input.trim() == PASSWORD
}