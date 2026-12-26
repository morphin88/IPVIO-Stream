package com.ipvio.stream

/**
 * T-329: remembers the open subgroup (folder) of the category page of Movies and Series. Opening a title leaves the page,
 * so its local folder state is lost; on the way back the same folder must open again. No Android imports (JVM tests).
 */
object CatFolderMemoryLogic {
    /** Title of the list shown inside the folder [prefix]; the same key as the list memory ([CatMemory.restore]) uses. */
    fun listTitle(pageTitle: String, prefix: String) = pageTitle + "  ·  " + prefix

    /**
     * Folder to open when the page starts: the remembered one, only if a title of its list was opened from it
     * ([restore] flag set) or, T-360 (#433), one of its subgroups was opened as a list ([picked]), and the folder still
     * exists. Otherwise null (the parent group opens, as before).
     */
    fun folderToRestore(
        pageTitle: String, remembered: String?, restore: Map<String, Boolean>, existing: Collection<String>, picked: Boolean = false
    ): String? {
        val p = remembered ?: return null
        if (!picked && restore[listTitle(pageTitle, p)] != true) return null
        return p.takeIf { it in existing }
    }
}
