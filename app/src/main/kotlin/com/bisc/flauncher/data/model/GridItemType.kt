package com.bisc.flauncher.data.model

/** Kind of content held by a row entry or a folder item. [PAGE]'s payload is a [LauncherPage.id]
 * - a page-link entry, usable in any row (including a row in pill/single-line mode, e.g. the
 *  dock) to open that page on tap. [CONTACT]'s payload is a [com.bisc.flauncher.data.model.PinnedContact.contactId]
 * - pinning a contact into a row also ensures a [PinnedContact] row exists for it (see
 *  PageContentRepository.addContactEntry), the same cached-name/photo snapshot pattern already used
 *  elsewhere for contacts. [ACTION_BUTTON]'s payload is a [com.bisc.flauncher.data.model.ActionButton.id]
 * - a global Element like [CONTACT]/[MAP_TARGET]/[WEBSITE] (see Settings -> Elements -> Action
 *  buttons), distinct from a plain [PAGE] link because its action can also be "open the Panel" or
 *  "open the Dock", not just navigate to a page. */
enum class GridItemType { APP, SHORTCUT, MAP_TARGET, WEBSITE, WIDGET, SYSTEM_WIDGET, FOLDER, PAGE, CONTACT, ACTION_BUTTON, CATEGORY, ELEMENT_BOX }

/** A widget inside a folder or the Panel: a built-in one, one from Android, or an Element-Box, whose
 *  payload is the [Folder.boxOnly] folder holding what it shows. Widgets are stacked between the
 *  rows of apps; everything else sits in a cell of those rows. */
val GridItemType.isWidget: Boolean get() = this == GridItemType.WIDGET || this == GridItemType.SYSTEM_WIDGET || this == GridItemType.ELEMENT_BOX
