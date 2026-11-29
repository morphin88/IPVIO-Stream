// IPVIO Stream Desktop (T-079). A standalone Gradle build: it is NOT included in the root settings, so the Android
// build and its tests are untouched. Shared logic is copied from the Android sources by name (no file is moved).
plugins {
    kotlin("jvm") version "2.2.10"
}

// Android-free files of the app that also compile on a plain JVM (checked with the Kotlin compiler, 29 Nov 2026).
// Add a file here only after it compiled without any android/androidx import.
val sharedMain = listOf(
    "BgSubLogic", "CatchupLogic", "HlsLogic", "LangTagLogic", "LinePump", "LiveUrlLogic", "M3uGroupLogic", "Models",
    "ParentalLogic", "PlaybackLogic", "PlaylistLogic", "SeasonMergeLogic", "SeriesKeyLogic", "StalkerLogic",
    "StalkerModelLogic", "XtreamLogic"
)
// Their existing unit tests that need nothing else.
val sharedTests = listOf("BgSubLogicTest", "HlsLogicTest", "StalkerModelLogicTest", "XtreamLogicTest", "PlaylistLogicTest", "M3uGroupLogicTest")

val pkg = "com/ipvio/stream"
val syncMain = tasks.register<Sync>("syncSharedMain") {
    from(rootProject.file("../app/src/main/java/$pkg")) { include(sharedMain.map { "$it.kt" }) }
    into(layout.buildDirectory.dir("shared/main/$pkg"))
}
val syncTest = tasks.register<Sync>("syncSharedTests") {
    from(rootProject.file("../app/src/test/java/$pkg")) { include(sharedTests.map { "$it.kt" }) }
    into(layout.buildDirectory.dir("shared/test/$pkg"))
}

kotlin {
    sourceSets {
        main { kotlin.srcDir(layout.buildDirectory.dir("shared/main")) }
        test { kotlin.srcDir(layout.buildDirectory.dir("shared/test")) }
    }
}
tasks.named("compileKotlin") { dependsOn(syncMain) }
tasks.named("compileTestKotlin") { dependsOn(syncTest) }

dependencies {
    testImplementation("junit:junit:4.13.2")
}

tasks.test { useJUnit() }
