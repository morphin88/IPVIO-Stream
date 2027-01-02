// IPVIO Stream Desktop (T-079). A standalone Gradle build: it is NOT included in the root settings, so the Android
// build and its tests are untouched. Shared logic is copied from the Android sources by name (no file is moved).
plugins {
    kotlin("jvm") version "2.2.10"
    kotlin("plugin.compose") version "2.2.10"
    id("org.jetbrains.compose") version "1.9.3"
}

// The version of the app: used for the installer and shown in the app (Settings, Updates)
val appVersion = "0.9.18"
val versionRes = tasks.register("writeVersion") {
    val out = layout.buildDirectory.file("gen/res/desktop-version.txt")
    outputs.file(out)
    doLast { out.get().asFile.apply { parentFile.mkdirs(); writeText(appVersion) } }
}

// Android-free files of the app that also compile on a plain JVM (checked with the Kotlin compiler, 29 Nov 2026).
// Add a file here only after it compiled without any android/androidx import.
val sharedMain = listOf(
    "BgSubLogic", "CatchupLogic", "HlsLogic", "LangTagLogic", "LinePump", "LiveUrlLogic", "M3uGroupLogic", "Models",
    "ParentalLogic", "PlaybackLogic", "PlaylistLogic", "SeasonMergeLogic", "SeriesKeyLogic", "StalkerLogic",
    "StalkerModelLogic", "XtreamLogic", "StalkerApi", "StalkerLink", "SubSearchLogic"
)
// T-079 stage 1 of "same look as the TV app": Compose files of the TV app that use only androidx.compose (no Context,
// Media3, Coil). Grows file by file; every addition has to compile in CI.
val sharedUi = listOf(
    "Look", "DesignK", "PlayerTheme", "FocusCompat", "FilterIcons", "PlayerIcons", "AppIcons", "Nav", "Dropdown", "Ui",
    "Lang", "I18nCore", "ThemeMath",
    // stage 2: settings, library, metadata and the main frame (header, sidebar, shared components)
    "General", "Store", "Meta", "PlayerLogic", "MetaBadge", "Components", "Header", "Sidebar",
    "Brand", "Visuals", "DemoMode", "Billboard", "BillboardLogic", "HomeParts", "FavReorder", "FocusCenterLogic",
    // pure logic and small stores these files call
    "MenuLogic", "Config", "EpisodeLogic", "MatchLogic", "CalmLogic", "Calm", "AgeRatingLogic", "PrivateCats", "TrailerLogic",
    "ProviderLogic", "FavOrderLogic", "DevicePerfLogic", "Round17Logic", "LangFilter", "Parental",
    "Variants", "LiveLogic", "MetaFreshLogic", "NewEpisodeLogic", "SettingsLogic",
    "StartupLogic", "CatOrderLogic", "PrivateLogic", "MultiLogic", "SectionSourceLogic", "Keys"
)
// Their existing unit tests that need nothing else.
val sharedTests = listOf("BgSubLogicTest", "HlsLogicTest", "StalkerModelLogicTest", "XtreamLogicTest", "PlaylistLogicTest", "M3uGroupLogicTest", "StalkerLinkTest")

val liveTests = listOf("BgSubLogicTest", "StalkerLinkTest")
val liveShared = listOf("StalkerLogic", "StalkerKeepLogic", "StalkerFindLogic", "CatalogIndexLogic", "StalkerStreamLogic", "StreamHeaderLogic", "ClearKeyLogic", "PlayerUaLogic", "PlaylistUaLogic", "SearchLogic", "StalkerModelLogic", "StalkerApi", "StalkerLink", "SubSearchLogic", "BgSubLogic")
val pkg = "com/ipvio/stream"
val syncMain = tasks.register<Sync>("syncSharedMain") {
    // The files the Windows app shares with the TV app come from a frozen copy (shared-snapshot, taken from the TV app of
    // 1.5.4), so that new upstream releases cannot break this build. Only the files below follow the live TV app: they are the
    // Stalker login and the subtitle search, which the Windows app has to keep in step with the TV app.
    from(rootProject.file("shared-snapshot")) { include("*.kt") }
    from(rootProject.file("../app/src/main/java/$pkg")) {
        include(liveShared.map { "$it.kt" })
        include("Dict*.kt") // the translation dictionaries are plain Kotlin data
    }
    into(layout.buildDirectory.dir("shared/main/$pkg"))
}
val syncTest = tasks.register<Sync>("syncSharedTests") {
    from(rootProject.file("shared-snapshot-tests")) { include("*.kt") } // tests of the frozen files
    from(rootProject.file("../app/src/test/java/$pkg")) { include(liveTests.map { "$it.kt" }) }
    into(layout.buildDirectory.dir("shared/test/$pkg"))
}

// Fonts and the brand picture of the TV app, on the class path under the same folder names (see R.kt)
val syncRes = tasks.register<Sync>("syncSharedRes") {
    from(rootProject.file("../app/src/main/res")) { include("font/*", "drawable/ic_brand_mark.png") }
    into(layout.buildDirectory.dir("shared/res"))
}

kotlin {
    sourceSets {
        main {
            kotlin.srcDir(layout.buildDirectory.dir("shared/main"))
            resources.srcDir(layout.buildDirectory.dir("shared/res"))
            resources.srcDir(layout.buildDirectory.dir("gen/res"))
        }
        test { kotlin.srcDir(layout.buildDirectory.dir("shared/test")) }
    }
}
tasks.named("compileKotlin") { dependsOn(syncMain) }
tasks.named("processResources") { dependsOn(syncRes, versionRes) }
tasks.named("compileTestKotlin") { dependsOn(syncTest) }

dependencies {
    implementation(compose.desktop.currentOs)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.10.2")
    // Player engine: libVLC through vlcj. The installer will carry its own libVLC (step 5); for now the app uses a
    // "vlc" folder next to it, the IPVIO_VLC_DIR variable, or an installed VLC.
    implementation("uk.co.caprica:vlcj:4.8.3")
    // Used by the shared StalkerApi (same libraries as the Android app)
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.json:json:20250517")
    // Pictures (posters, logos, scene images). Coil 3 is the desktop-capable version of the image loader the TV app uses.
    implementation("io.coil-kt.coil3:coil-compose:3.3.0")
    implementation("io.coil-kt.coil3:coil-network-okhttp:3.3.0")
    testImplementation("junit:junit:4.13.2")
}

compose.desktop {
    application {
        mainClass = "com.ipvio.desktop.MainKt"
        nativeDistributions {
            targetFormats(org.jetbrains.compose.desktop.application.dsl.TargetFormat.Msi)
            packageName = "IPVIO Stream Desktop"
            packageVersion = appVersion
            vendor = "IPVIO Stream (fork)"
            // The jlink runtime must hold every module the app uses at run time (java.net.http, the Swing/AWT video surface, ...)
            includeAllModules = true
            // "resources/windows/vlc" is filled by the CI with a portable VLC (libVLC); it is not stored in Git
            appResourcesRootDir.set(layout.projectDirectory.dir("resources"))
            windows {
                menuGroup = "IPVIO Stream"
                upgradeUuid = "6f1c1d2e-8a57-4c3b-9e4a-2b7d5c0a91f3"
                iconFile.set(layout.projectDirectory.file("icon/ipvio.ico"))
                shortcut = true
                menu = true
                dirChooser = true
                perUserInstall = true
            }
        }
    }
}

tasks.test { useJUnit() }
