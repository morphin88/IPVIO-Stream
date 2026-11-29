package android.content

/**
 * Stand-in for the Android class. The shared `StalkerApi.resolve(c, url)` takes a Context it never uses; on the desktop
 * an empty object is passed. This is not Android: nothing else of the Android API exists here.
 */
class Context
