// Asks Google's own repository and its mirror of Maven Central first (the same mirror docs/redesign/tools/shots.sh uses).
// Maven Central answers cloud containers with 429 "Too Many Requests", and Gradle then reports a plugin as "not found".
// google() has to come before the plugin portal: the portal redirects Google's artifacts to Maven Central.
// For the build container only: copy it to ~/.gradle/init.d/. The build files of the project stay as they are.
val mirror = "https://maven-central.storage-download.googleapis.com/maven2"

beforeSettings {
    pluginManagement.repositories.google()
    pluginManagement.repositories.maven(mirror)
    pluginManagement.repositories.gradlePluginPortal()
    dependencyResolutionManagement.repositories.google()
    dependencyResolutionManagement.repositories.maven(mirror)
}

// The same tests, spread over three processes (a cloud container has four cores).
allprojects {
    tasks.withType<Test>().configureEach { maxParallelForks = 3 }
}
