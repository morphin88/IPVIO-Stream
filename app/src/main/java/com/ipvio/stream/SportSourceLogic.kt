package com.ipvio.stream

/**
 * Sports sources next to ESPN (T-647): the competitions TheSportsDB and the CFL feeds deliver. Pure Kotlin (no Android imports).
 * League list taken from VesperTV `lib/models/sports.dart` (https://github.com/NoXqc/VesperTV, GPL-3.0-only).
 * [Extra.path] is stored with favorites: never change it for an existing entry. It starts with the sport, because tables pick
 * their columns by that part.
 * TheSportsDB pictures are not used (their licence is not cleared, T-654): the hub shows abbreviations instead.
 */
object SportSourceLogic {
    const val ESPN = 0
    const val SPORTSDB = 1
    const val CFL = 2

    const val TEAM = 0
    const val RACE = 2
    const val FIGHT = 3

    class Extra(
        val name: String, val path: String, val catName: String, val sport: String, val kind: Int,
        val source: Int, val dbId: String, val logo: String
    )

    private fun row(name: String, prefix: String, id: String, cat: String, sport: String, kind: Int) =
        Extra(name, "$prefix/sportsdb.$id", cat, sport, kind, SPORTSDB, id, "")

    val LEAGUES: List<Extra> = listOf(
        Extra("CFL", "football/cfl", "American Football", "nfl", TEAM, CFL, "", "https://cflscoreboard.cfl.ca/favicon.png"),
        row("Boxing", "boxing", "4445", "Kampfsport", "boxing", FIGHT),
        row("BKFC", "boxing", "4567", "Kampfsport", "boxing", FIGHT),
        row("WWE", "wrestling", "4444", "Kampfsport", "wrestling", FIGHT),
        row("AEW", "wrestling", "4563", "Kampfsport", "wrestling", FIGHT),
        row("MotoGP", "racing", "4407", "Motorsport", "motogp", RACE),
        row("Primera Federación (Group 1)", "soccer", "5086", "Fußball", "soccer", TEAM),
        row("Primera Federación (Group 2)", "soccer", "5088", "Fußball", "soccer", TEAM),
        row("Segunda Federación (Group 1)", "soccer", "5087", "Fußball", "soccer", TEAM),
        row("Segunda Federación (Group 2)", "soccer", "5089", "Fußball", "soccer", TEAM),
        row("Segunda Federación (Group 3)", "soccer", "5090", "Fußball", "soccer", TEAM),
        row("Segunda Federación (Group 4)", "soccer", "5091", "Fußball", "soccer", TEAM),
        row("Segunda Federación (Group 5)", "soccer", "5092", "Fußball", "soccer", TEAM),
        row("Tercera Federación (Group 1)", "soccer", "5538", "Fußball", "soccer", TEAM),
        row("Tercera Federación (Group 2)", "soccer", "5539", "Fußball", "soccer", TEAM),
        row("Tercera Federación (Group 3)", "soccer", "5540", "Fußball", "soccer", TEAM),
        row("Tercera Federación (Group 4)", "soccer", "5541", "Fußball", "soccer", TEAM),
        row("Tercera Federación (Group 5)", "soccer", "5542", "Fußball", "soccer", TEAM),
        row("Tercera Federación (Group 6)", "soccer", "5543", "Fußball", "soccer", TEAM),
        row("Tercera Federación (Group 7)", "soccer", "5544", "Fußball", "soccer", TEAM),
        row("Tercera Federación (Group 8)", "soccer", "5545", "Fußball", "soccer", TEAM),
        row("Tercera Federación (Group 9)", "soccer", "5546", "Fußball", "soccer", TEAM),
        row("Tercera Federación (Group 10)", "soccer", "5547", "Fußball", "soccer", TEAM),
        row("Tercera Federación (Group 11)", "soccer", "5548", "Fußball", "soccer", TEAM),
        row("Tercera Federación (Group 12)", "soccer", "5549", "Fußball", "soccer", TEAM),
        row("Tercera Federación (Group 13)", "soccer", "5550", "Fußball", "soccer", TEAM),
        row("Tercera Federación (Group 14)", "soccer", "5551", "Fußball", "soccer", TEAM),
        row("Tercera Federación (Group 15)", "soccer", "5552", "Fußball", "soccer", TEAM),
        row("Tercera Federación (Group 16)", "soccer", "5553", "Fußball", "soccer", TEAM),
        row("Tercera Federación (Group 17)", "soccer", "5554", "Fußball", "soccer", TEAM),
        row("Tercera Federación (Group 18)", "soccer", "5555", "Fußball", "soccer", TEAM),
        row("Ekstraklasa", "soccer", "4422", "Fußball", "soccer", TEAM),
        row("Polish I liga", "soccer", "4661", "Fußball", "soccer", TEAM),
        row("Romanian Liga I", "soccer", "4691", "Fußball", "soccer", TEAM),
        row("Romanian Liga II", "soccer", "4665", "Fußball", "soccer", TEAM),
        row("Croatian HNL", "soccer", "4629", "Fußball", "soccer", TEAM),
        row("Serbian SuperLiga", "soccer", "4671", "Fußball", "soccer", TEAM),
        row("Bulgarian First League", "soccer", "4626", "Fußball", "soccer", TEAM),
        row("Greek Super League 2", "soccer", "4640", "Fußball", "soccer", TEAM),
        row("Chilean Primera B", "soccer", "4899", "Fußball", "soccer", TEAM),
        row("Campeonato Baiano", "soccer", "5684", "Fußball", "soccer", TEAM),
        row("UEFA Youth League", "soccer", "5417", "Fußball", "soccer", TEAM),
        row("Serie A Women", "soccer", "5205", "Fußball", "soccer", TEAM),
        row("EuroLeague", "basketball", "4546", "Basketball", "basketball", TEAM),
        row("EuroCup Basketball", "basketball", "4547", "Basketball", "basketball", TEAM),
        row("Basketball Champions League", "basketball", "4548", "Basketball", "basketball", TEAM),
        row("Greek Basket League", "basketball", "4452", "Basketball", "basketball", TEAM),
        row("Mexican LNBP", "basketball", "5119", "Basketball", "basketball", TEAM),
        row("Liga Mexicana de Béisbol", "baseball", "5064", "Baseball", "mlb", TEAM),
        row("Liga Mexicana del Pacífico", "baseball", "5109", "Baseball", "mlb", TEAM),
        row("American Hockey League", "hockey", "4738", "Eishockey", "nhl", TEAM),
        row("ECHL", "hockey", "4916", "Eishockey", "nhl", TEAM),
        row("QMJHL / LHJMQ", "hockey", "5161", "Eishockey", "nhl", TEAM),
        row("Elite Ice Hockey League", "hockey", "4381", "Eishockey", "nhl", TEAM),
        row("Super League", "rugby", "4415", "Rugby & Cricket", "rugby", TEAM),
        row("RFL Championship", "rugby", "4589", "Rugby & Cricket", "rugby", TEAM),
        row("PDC Darts", "darts", "4554", "Darts & Snooker", "darts", FIGHT)
    )
}
