# Changelog

## 0.61.2
- Categories page: the cards slide smoothly and always come to rest on one category, also when touched again on the way; they keep their round corners and slide off at the edge of the screen
- Categories page: the names under the apps and under the symbols in the bar are set under Captions, like everywhere else
- Weather widget: after the last hour of a day the hours of the next day follow, set apart by a colored line, so the row is no longer half empty in the evening
- Intro tour: on the welcome screen the name Freiraum Launcher writes itself in ornate script; every further step has an arrow back; "The idea" now says what Freiraum is about: creativity, security, free of charge; where to find things in the settings stands on a yellow card with a light bulb
- Choices such as language, browser and maps app open from the bottom, in the settings and in the intro tour; each language has its flag
- Settings with a choice bar under their name take up less room
- About: the third-party licenses name the authors of all fonts, now also Great Vibes

## 0.61.1
- App connections moved to System > Permissions (before: Permissions & system), with one switch per installed app: Breezy Weather, QuickWeather and every app with widgets, instead of one switch for weather from any app. The main switch now says what on and off mean
- Tips: the switch sits under System > Accessibility, with the yellow bulb
- Pages & gestures: endless paging sits behind the infinity symbol; a tap shows the two directions. Its circle is empty when off, yellow for one direction and green for both
- Adding a widget: the list is split into Built in and External; External has Android widgets (the usual ones of your apps) and Widgets for Freiraum (made by apps for Freiraum, in its look). The same in folders, the Panel and the Dock
- Categories page: apps no longer lie on top of each other when a category has more than one row, in the list and in the grid
- Categories page: the list goes with the category bar on the left or right; with the bar at the bottom or top the page always shows the grid. With the bar at a side the cards now slide up and down, like the bar. A swipe that scrolls the apps stops at their end, the next one goes on to the next category
- Categories page: in the list all symbols are the same size, so the names line up

## 0.61.0
- Welcome tour redone as a short introduction: the first page shows only the logo and Start the tour; then color mode, language, accessibility mode and tips; then home screen, browser and maps app (Skip from here on); then one idea per page: pages, page kinds, gestures, elements, widgets, look and search, each fitting on one screen with a quiet symbol tile. Content starts higher on phones, and the language dialog is readable in light mode
- Inside, the app now goes only by Freiraum: code, database and settings file are renamed; data moves over by itself on the first start, and old backups still import. After this update, pick Freiraum as the default launcher again, and allow notification access again for the music widget
- App connections (System): other apps reach Freiraum only where allowed; one switch for all, then weather (e.g. Breezy Weather) and each app with widgets. Off on new installs; on update, what is already in use stays on. While weather is off, its receiver is switched off in the system. Not part of backups
- Widgets of other apps can ask for one pick when placed, for example which folder they show; Freiraum lists what the app offers (WIDGETS.md: `choose` and `freiraum.choices`)
- Search symbol: pick one symbol for every search field and search button (Search function), from a few built-in ones or from an installed icon pack
- App grid: the search field can also be a floating search button, like the one in the App list, on the same side
- Dock: a Dock bar can sit around the icons, like a search field in the Dock, with its own look; the Dock background can be turned off so the icons float on the page. The icons keep their size and place either way (Dock > Look and the new Bar section)

## 0.60.0
- Welcome: more steps with less on each: page cross, gestures, shape, designs, elements and widgets now have a step of their own, each with a round symbol on top and short texts; ways through the settings show as numbered boxes with arrows; help explains the tips and can turn them on, and reporting a bug has its own step
- Tip bulbs are always filled yellow, with a soft glow while the tip is open (plain in the accessibility mode)
- Welcome: a new step shows every kind of page with a small sketch and what it is for; the page cross step now has the real cross, so pages can be added, moved and removed right there; gestures have their own heading, and the moving hand is labeled as a preview; Skip and the steps sit a bit lower
- Welcome: the first page is calm and still, without the opening animation and the moving color spots; light/dark and language sit above the logo, the logo stands right on the blue, more room above the quick setup, and the accessibility mode at the bottom
- Widgets of other apps sit together under one "Other apps" entry in the widget list, sorted by app; the entry only shows when such an app is installed

## 0.59.0
- Pages cross without dragging: while editing, tap a page and then a marked free spot to move it there; TalkBack reads which page is selected
- Lists you sort by dragging have "Move up" and "Move down" for TalkBack, and arrow buttons in the accessibility mode; the borders of swipe areas move step by step with TalkBack
- Look of links, places, quick actions, folders and categories: the values that apply are always shown; changing one gives this element its own look, and Reset brings back the basic settings (no more "Like the basic settings" switch)
- Widgets from other apps: apps can now hand Freiraum the content of a widget, and Freiraum draws it in its own look; HTML Organizer shows "Continue reading" and "Favorites". They appear in the widget list of pages, folders and the Panel; how it works for app makers is in WIDGETS.md
- Welcome tour rebuilt: a lively opening, the accessibility mode right on the first page next to light/dark and language, then home screen, pages and gestures, look, elements and widgets, search and browser, permissions, and help with how to report a bug
- Welcome: the quick setup also asks to make Freiraum the home screen; texts point to today's menus, and the weather note says that Breezy Weather sends straight to Freiraum (no Gadgetbridge app needed)
- Info: new "Report a bug" group with the GitHub link, "Copy device info" to paste into a report, and a crash log that Freiraum keeps on the phone after a crash (copy or delete it there)
- Accessibility mode: the letters at the start of app rows keep full color and are not read out twice, dividers are clearly visible, the glowing border stands still, and the design's background patterns stay off

## 0.58.0
- Page settings: the "Page" part has the same order on every page: name and symbol, background, display, gestures; "Open with" and "Keep swiping at the end" sit under Gestures
- Page settings: clearer texts that say what on and off do; "Direct page change" is now "Keep swiping at the end"
- A page with its own background has a Reset to show the background for all again
- Designs only set the starting values: no more "Design default" notes, every reset just says Reset and brings back the design's value
- Effects: 3D and the glowing border show straight away what is on for the part, with the design's settings; the extra "like the design" switch is gone
- Design page color: a page's own background wins over it; no more note and greyed-out settings, and saving a background for all replaces it
- Pages & gestures: "More pages" sits on its own card like the cross, the pages spread over the whole width, and each shows only the symbol of its gesture (a tap shows which one and lets you change it)

## 0.57.0
- App rows: the App list, the search's app results and the Categories page can start each row with the app icon, its first two letters or nothing, with fine dividers if you like ("Rows" in the App list's page settings)
- Search: app results as tiles or as a list (Search function, Results)
- Categories page: grid or list now works wherever the bar sits, not only at the side
- Designs can carry the app row look; Minimalism Dark and Light use letters and dividers
- Pages & gestures: new "More pages" below the cross, one row with every page that is not on the cross (Categories, App list, App grid, Search, Widgets pages without a place); a tap sets it up, the line below chooses how it opens
- Pages & gestures: endless paging sits in the head of the cross card, so the whole screen fits without scrolling
- Search results as cards: Web, AI and Categories have their heading too, like every other card

## 0.56.1
- Search results as sections: more room above the first heading and between sections
- Page changes: no more small jolt at the very end; the swipe now runs all the way into place instead of jumping over the last bit

## 0.56.0
- Dock: stays one and the same Dock across pages; what differs just changes, the same apps stay put. Only another Dock kind fades in
- Frosted glass removed again, with the Glass designs; an installed Glass design goes away unless it is in use

## 0.55.3
- Dock: the next page's Dock no longer flickers when it was copied from Home's (a copy kept a widget folder of its own, which counted as a different Dock)
- Settings: guide lines no longer look patchy where their pieces met
- Search settings: "Layout and look" looks like the other headings
- Search results as sections: every section has its heading and its box, so the look of result cards applies to all; "Search on the map" sits in the Places section

## 0.55.2
- Dock: no more flicker when moving between Home and the pages next to it, as long as their Docks look alike
- A background picture that can't be read or stored now says so, instead of nothing happening
- Frosted glass: where several backgrounds show at once (previews of neighboring pages), each shows its own picture

## 0.55.1
- Quick actions: "Search" is a target of its own, no longer hidden under "Page"; quick actions that opened the search page show as "Search"
- Dock: switching to a page with the same Dock no longer blinks; it stays as it is and only a different Dock or Dock kind fades in
- Frosted glass no longer drops out for a moment when the background changes, for example while blending into the next page

## 0.55.0
- New effect "Frosted glass" next to 3D and the glowing border: the background behind a part shows blurred through its see-through fill, with a slider for how strong (Android 12 and newer). On the pages, the App list, the App grid, the Categories page, in the search and in the settings previews. Designs can bring it
- New designs to download: Glass Light and Glass Dark, frosted glass with a fine bright edge, the search in sections
- Search results can be shown as sections: a heading over each kind with a fine line, apps in one box, everything else as plain rows with lines between. Under Search function, Result cards, "Results": Cards or Sections. Designs can bring it
- The designs to download (Minimalism, Neon, 3D, Neumorphism) bring the look of links, places, quick actions and folders (Minimalism and Neumorphism: categories too)
- Search function: "Structure and look" is one row that opens the card stack right on the preview; the extra list of parts in between is gone
- Look for all is back: the Basic settings of links, places, quick actions, folders and categories have a "Look" tab (folders: "Symbol" and "Window") with fill, border and corners for all of them. Each single one has "Like the basic settings" on its look tab; switched off, it keeps a look of its own. Ones already styled keep theirs. Designs bring and save these looks too
- Quick actions have "Basic settings" first, like links and places, and the single ones under "Single quick actions"
- Folders, Basic settings: the window's look, corners and labels for all folders are back under "Window"
- Basic settings say on top that they hold for all and a single one set differently wins; the tour's settings step says it too
- Folders, Basic settings: "Show labels" sits with "Hide status bar" and "Hide Dock" in one group, "Open folder"
- The pickers for adding a link or place show its own tile face
- Links and places show their own tile face (symbol or letter, color, shape) in folders, in the content editor and in a pill-style Dock too, not just a plain globe or pin

## 0.54.1
- Folders, Categories, Links, Places: the first entry is "Basic settings" with a symbol instead of the 0 (folders: was "Behavior"), and the single ones follow under "Single folders", "Single categories" and so on, as in Apps
- New folder: apps are optional; with none picked the button reads "Create without apps"
- Apps and other lists that start on their overview no longer show the first entry's options for a moment while they load
- Browser and maps app: the pickers list every installed browser or maps app again (Android showed only its default one). One look for every pick, as a window: first "System default" (with what Android opens right now) or the default app, then every app, Android's default marked
- Browser and Maps app pages: a "Default browser" (or "Default maps app") that opens everything without its own, then "Usage": the web search (or map search) can take its own right there, links and places lead to their list. The web search also has its browser under Search engines
- Links and Addresses: "Basic settings" with a symbol instead of the 0, showing the default app and leading to its page; each link or place picks its own browser or maps app the same way
- Tour: a new step to pick the default browser

## 0.54.0
- Apps: "Icons" is called "Basic settings" (with a symbol instead of the 0). Below it, under "Single apps", come the search and three groups that open and close, "Customized", "Hidden" and "Unchanged", closed at first and each with its count; a search lists its hits without them. The list level of Apps, Links, Addresses and the like is called "Overview"
- Links, Addresses, Quick actions: with none made yet, the parts list and its "Add" row were missing; they show again
- Search: with the category rail off, the bubble card says that the bubble comes with the rail and where to turn it on
- Home Dock: the Dock kind sits in the Dock switch card, above the tabs, and opens a sheet. The Dock and Panel switch cards fold away as soon as you scroll the options or pick a kind, and come back only when you pull down at the top; a newly opened tab starts at its top. The Visibility tab is gone: it is part of Look now, without "Open with a swipe up" (gestures do that). Captions have their own titled group
- Deleting is set apart everywhere: under "Danger zone" at the end, one red "Delete" button that you hold until it has filled up (1.5 seconds); letting go early cancels, a short tap says to hold it. It replaces the yes/no dialogs for elements, folders, categories, rows, Element-Boxes and pages
- Element editors share one layout: "General" first (name on top, then what it does, Usage with "Add to …", delete at the end), then "Look" for everything you see. Folders: General, Content, Symbol, Window. Categories: General, Content, Look (with the color). Quick actions show the name above the target
- Usage: an element placed nowhere says so in the heading; inside there is only "Add to …"
- Widgets list: "Placements" is called "Usage" ("Uses" for more than one), as for elements, without a count under it; closed, a kind says "1 use" or "3 uses". A widget placed nowhere says so on that row, with how to place it
- Elements: "Usage" reads "Uses" when there is more than one
- Style: the "Portrait" tile and its sheet are called "Orientation" now; the switch inside still reads "Lock to portrait"
- Indented items in a settings card are a small card of their own with round corners, and the row above them ends its card with round corners too. The group's guide line no longer points into them, it passes by
- Backgrounds: with no wallpaper pack installed, "Installed packs" just says "None yet"

## 0.53.0
- Settings card stacks: a tap on the open card always folds it, also when the page opened on it; it goes back to the card you came from, or else opens the next one
- Categories page: the symbols sit in a category bar that floats in the Dock like a search field, with smaller symbols, optional names under them and a line that moves along with the cards; the bar and its background ("Bar background", can be off) each have their own look
- Categories page: sliding along the bar moves the cards with the finger, smoothly between two categories, like the A-Z bar
- Designs and Backgrounds are laid out alike: one group with find, add and the installed ones on a guide line ("Installed designs", "Installed packs"); restore and save sit under "Your own look"
- Settings that belong to a switch above them (the charging animation's dot color, border width and color, 3D and glow options, notification dot options, own monochrome colors) hang under it, indented on a guide line
- A widget page's gestures are a card of their own, "Gestures", below Preview, Parts and Adjust, instead of a section in the parts list
- Pages & gestures: the page kind reads "Widget page" in the add sheet, without the extra heading; the line beside Edit is gone, its words are in the tip
- A long title in the settings header ends in "…" instead of breaking mid-word
- Paging buttons are set per widget: under Look, "Paging" (was "Move by") picks swiping or arrow buttons, and with buttons their symbol, color, border and opacity hang right below. Untouched they look as the design says; applying a design resets them
- The rounded cover is set per music widget, under Look
- Widgets list: each kind shows what holds for all of its widgets first, then "Placements" with every place it lies, a page's Panel and Dock named as such. A tap opens the page on the preview with the widget marked
- Search function, Starting points: each place opens its page on the preview with the search field marked, so it is clear what is meant
- The box behind a search field is now called "Field background" everywhere (it was "Search bar")
- Content editor for Panel, Dock, folders and Element-Boxes: the tip sits above the grid, next to "Change grid". There you add and remove rows and set the places in each row (an Element-Box: its columns). Elements that no longer fit move to a free place
- Adding works only through the + in the grid; the second + button and "Manage elements" in the add menu are gone
- Whatever you add is picked right away, and its bar scrolls into sight, right under the grid, with large "Edit" and "Remove" buttons
- Captions moved to the Look tab (folders: Window), with the text color hung under the switch
- Switching a part on or off is a card of its own with just the part's name; off hides its options. Explanations moved into the tip
- Dock and Panel per page: every Widgets page has its own Dock and its own Panel, with their own elements, widgets and look, set up right in that page's settings instead of through the start screen. New widget pages start with a copy of the start screen's, both on. Pages you had get copies too, so nothing changes until you edit them
- Dock type: a Dock that is on shows its Elements, a Search field, a Widget one row tall or Empty room. Each type has its own tabs: with the search field you set up the field and the Dock's look, not its elements. Switched off, the page's widgets get the room as before
- The search field in the Dock sits where the icons would, on the Dock's own surface with its color, border and corners. Each page has its own field: its look and what it searches. What a page leaves alone follows the design
- Empty room can open something on a tap, picked like a gesture's target
- Search function, Starting points: "Search field in the Dock" opens a list of your widget pages with what each Dock shows, instead of jumping to a Dock that has no search field
- Plainer names: "Show" for Dock and Panel, "Elements", "Search field", "Widget" and "Empty room" as Dock types; the explanations moved into the tip

## 0.52.0
- Categories page: the Dock is built like the one on Home, flush with the screen edge with only the free edge round and the system bar inside, its symbols as big as the Dock icons. Slide a finger along it to go through the categories. Its look stays its own
- Add sheet: at most three quarters of the screen high. The elements are low tiles two a line, Widgets is one of them and slides over to the list of widgets, with a way back
- Widgets: each kind is one heading of the settings tree. Open, a line says what it does, and its places and settings hang as one card on the guide line, each row with its symbol; no more loose boxes. The tips of music and weather sit behind the bulb of their heading, and the kinds sit closer together as one list
- Quick actions: the first tab is now "Target" and shows the targets as tiles like the gestures do, without "open" in every name. A page, app shortcut or Android setting is picked right after the tap and shows in its tile; the name field comes after
- Apps, all icons: the tabs are now Shape and size, Icon pack, Look and Extras. The fill behind small icons moved to Look, the notification dots are under Extras, and the texts say more plainly what each switch does
- Style: the Portrait tile opens a small sheet with its switch, like Color mode, instead of switching on a tap
- Animations: a plain list instead of the card stack. Each animation has a small symbol, a short line and its switch; a tap shows it big in the preview on top, which stays while the list scrolls. "All animations" is gone, one button turns them all off or on again
- Gesture targets: "Other page" is gone. The pages group has a tile for the start screen, one for each page there is only one of, and "Widget pages", which lists only your own widget pages. Nothing shows up twice
- "Text search" is now the "Search function", everywhere in the app. Its settings are sorted into Results (result types, favorites, search engines, AI apps), Starting points, Layout and look (its parts with the numbers of the preview) and Keyboard
- Starting points: every place that opens the search function is set up with its page, and the search function links to each of them: the search field widget, gestures and links, the App grid, the App list and the Categories page. The search field widget now has its own "Searches in", gestures and links theirs in the search function's "Open with". Links to the search function use the setting of gestures now
- Result types: the table is gone. Each kind shows its search mode (Automatic, On demand or Off) and from how many starting points it is searched, with counters on top; a tap opens its mode, starting points, symbol and color. Drag to sort as before
- Category rail: which kinds have a symbol in the rail is now set in the rail's own part of Layout and look, with a live preview. Kinds on demand keep their symbol, since the rail is their only way in
- Favorites: a short intro and the selection as its own section, with the tip that was hidden before
- Long names joined by a hyphen, like "Freiraum-Einstellungen", break after the hyphen when they need two lines, not in the middle of a word
- "Wallpaper" is now "Backgrounds": first the wallpaper packs (find, add from file, your packs), then "One background for all" with a picture or a color for every page. A line says that each page can also have its own. "Without pictures" is gone: matte black and chalk white are now ready colors in the color menu
- Gestures are set per page: every Widgets page has a "Gestures" section in its settings with "Swipe gestures" and "More gestures". Pages start with what you had set for all pages. "Pages & gestures" now only holds the page cross and endless paging. "Open with" on the App list and the other pages still sets a gesture for all pages
- Swipe gestures: each button sits on the side its target lies, as in the page cross. Swiping down shows above the page what it brings (the Panel or the page above), swiping left shows on the right what comes from there. Below the picture "Chosen gesture" names the swipe and its area, "Chosen target" lists where it can lead. A note explains that pages next to it in the cross need no setting, and how areas add another target
- Slanted swipes: a swipe that is a bit more sideways than up or down, where sideways leads nowhere, now counts as up or down instead of doing nothing
- Tips: every "?" is now a bulb, and every tip opens right in place, also on headings, where it used to be a pop-up
- Endless paging says when up and down has nothing to join yet: it needs a page above or below the start screen
- Apps & elements and Widgets: the "Placement" card with its chips and tip is gone; the lists start right away
- Settings start page: logo, search and tiles sit in the middle of the screen when they fit, clear of the camera

## 0.51.0
- Soft UI is possible now. Next to Relief, the 3D effect of every part has two more styles: "Soft" (a dark and a light shadow, for surfaces in the page color) and "Pressed" (the part sits in the page). The search fields of the new designs are pressed in
- App icons can have 3D too, in the same three styles: under All apps → Look. Folder and category tiles beside them get the same shadow
- One-color icons can use your own colors: one for the symbol, one for the surface. Folder and category tiles with an automatic color follow them
- Notification dots can show the number of notifications and take a color of their own. The All apps settings are now sorted in four tabs: Shape, Icon pack, Look and Dots
- A design can bring a page color and the look of the icons (shape, border, 3D, one-color icons, dot color). Your own backgrounds stay saved: the page settings say a design color is on, and "Show own backgrounds" brings them back
- New designs to download: Neumorphism Light and Neumorphism Dark. Everything in one calm color, raised by soft shadows, with round one-color icons
- An open folder lies on the design's page color too, instead of a darkened page
- The other designs know the new looks: Modern brings Freiraum's own icons back, Minimalism shows icons as a symbol in a thin circle, Neon puts a glowing-color line around them, and 3D raises them like its surfaces and presses its search fields in. Neon and 3D now also style the Dock search field and the Categories field
- One rule for picking one option everywhere: two or three short options are a row of buttons, longer lists or options with a description stay a list. Now buttons: search scope, direction and folder position of the app grid, chip style of the categories widget, paging and its symbol on widgets, alignment and time format of the clock. Tile faces use the same border block as every other part, and all switches look and behave the same
- All apps, icon settings: the border uses the same block as every other part, with its width as a slider in dp instead of thin, medium and thick. Your old choice carries over. "Fill behind icons" moved to the Shape tab, "Themed icons" is now called "One-color icons", and the dots switch says what it does
- The motion of the glowing border is picked the same way under Designs as at each part
- Search engines and AI apps no longer take a picture from the gallery as their icon. An icon from your icon pack still works, and tapping the icon only does something when there is an icon pack or an icon to reset
- Pictures as the fill of a part are gone again (Element boxes, widgets, Dock, Panel, folders, the search field, the A to Z list and the rest). Parts are filled with a color or a gradient, or not at all. Pictures picked for them before are deleted. Page backgrounds keep their pictures
- One content editor for folders, the Panel, the Dock and Element boxes. Everything sits where it really is, widgets too, at their height between the rows. One + offers your elements and, where they fit, widgets; a widget goes exactly where the + was. Hold a + and drag over empty rows to make room for a widget that tall: the bubble says how many rows. Hold an element or a widget to drag it to another place. The ⋮ at the end of a row changes its places or deletes it when empty, and elements stay in their row. A dashed new row waits at the bottom. The separate widget list of the Panel and the row lists are gone
- "Action buttons" are now called "Quick actions", and a quick action can open an app shortcut: pick an app, then one of its shortcuts. Without a symbol of its own it shows the shortcut's own picture; "Picture of the shortcut" under Symbol brings it back
- New settings start page: no "Settings" title, the logo with a soft glow and the version as a small pill, a big "Search settings" field, then four equal tiles: Style, Pages & gestures, Apps & elements and Search. System is one row below them
- "Appearance" is now called "Style": it holds what goes for everything (designs, wallpapers, colors, font). The look of a single part is set right at that part. The Search area has its own symbol, so it is not mistaken for the settings search
- The search finds quick actions and widgets. A quick action does what it does; a widget takes you to its page, opens its folder or opens the Panel. Typing "Widgets" or "Quick actions" lists them all. Both can be switched off under Search → Result types
- Apps & elements is a plain list with a count for each kind, without the tile descriptions. The bulb opens a tip on what elements are, and chips under it lead straight to where they are placed: Pages, Dock, Panel, Folders and Element boxes
- Widgets moved from System to Apps & elements. Every kind shows where it is placed (a tap goes there) and what holds for all widgets of that kind: music access, sources and the round cover, the weather source, the paging arrows. The Dock and the Panel are listed too, with the pages they are on. The widget settings link there instead of repeating it
- An Element box can now go into a folder and into the Panel, like any other widget, with its own rows, look and corners
- Adding from your elements: the chooser has a "Manage elements" button
- Dock and Panel are switched on or off per page, the start screen too: "On this page" now only switches them there. New widget pages start without Dock and Panel and so have more room; the "+" of a page brings them back
- Where the Dock is off, a placeholder can keep its spot: none (more room for widgets), a search field or an empty row
- Fixed: when another page becomes the start screen, the Dock, the Panel and their page settings now move along
- Pages & gestures sorted anew. The page cross has an "Edit" button (holding a page still works); while editing, pages move without holding. Tiles are bigger, the start screen has a ring, neighbors are joined by a line, and with endless paging on, a loop marks the ends that are joined. "Endless" is one row right under the cross, "Endless paging", with one switch for sideways and one for up and down
- Swipe gestures: the picture of the page has a button on each side that says where that swipe leads, tied to the page by a line. Under it "Split across", "Split down" and "Merge" work right away, the "Split into areas" switch is gone. Targets are tiles with symbols in groups instead of a long list: Standard, On the page (Dock, Panel, Next page), Pages (App list, App grid, Categories, Text search, Other page) and Actions. Where a page lies that way, a card says so
- Swipes for one page now live in that page's settings ("Swipe gestures"): no more page chips and no "Own areas" switch. Change something and the page gets its own; "Like all pages" takes it back
- More gestures: one plain row per gesture with its target, a tap opens the same tiles. Double tap and the two-finger swipes have symbols of their own
- Search settings sorted as a function, not a page, in three groups: "Content" (Result types, Starting points, Favorites, Search engines, AI apps), "Display" (Text search, App grid search field) and "Keyboard" (Open automatically, Incognito keyboard, Keyboard strip). The intro text and the "Search fields" screen with its two links are gone; "Keyboard bezel" is now "Keyboard strip", "Kinds" "Result types"
- Long names no longer run through. A name that does not fit shrinks onto two lines that together are as tall as one, so every row keeps its height; a single long word only gets smaller letters and is never cut in two. The "Running text" option under Animations is gone
- Shorter names where a title did not fit one line: "Save as design", "Hide apps in folders", "Among the apps (A-Z)", "Swipe by page", "Use for all links", "Picked + most opened", "Open Android setting", "Animations off in Android" and more; the categories layout beside a side Dock is now "Side Dock" with "Layout"
- Clearer names for headings and options: "Light or dark" is now "Color mode", "What should happen?" "Action", "What does the tile show?" "Tile content", "Shown in" "Visibility", "Where it is used" "Usage", "While a folder is open" "Open folder", "What is searched" "Search scope", "Split into areas" "Area split" and more; options that follow the general setting say "Standard", "Design default" or "Icon default" instead of "Like all …"
- Appearance fits on one screen: every setting is one tile under its own name, all the same size: Designs, Wallpaper, Accent color, Color mode, Font, Animations, Status bar and Portrait (a tap locks or frees it). Accent color, Color mode and Font open over the page. The status bar tile now says "Bar hidden: 8 of 9"
- Looks: the "Colors & shapes" list is gone. It only led to the pages where each part is set anyway, so every part is now set right where it is: the Dock in the Dock, a widget in its widget settings, and so on

## 0.50.0
- Pages, gestures and swipe zones are one screen now, "Pages & gestures": the page cross on top, then "Swiping" and "More gestures". Swiping shows the start screen in small with an arrow on each side; tap an arrow and its target is listed right below, no more pop-up. A page lying that way takes the whole screen; for another target, switch on "Split into areas". How the screen is cut (split across, split down, merge, drag the borders) is its own row of buttons, apart from where each area leads; tap an area to pick it. "Automatic" is now "Standard" and says what it does. Shortcuts can be a swipe target too
- What a swipe opens (app list, app grid, categories) slides in from the side you swiped from, with the same spring as a page change, and slides back out the same way. Opened from a button it still grows out of the button
- Pages lie as a cross around the start screen: from it you swipe in every direction, from a page only along its arm, back towards the start or further out, never sideways to another arm. Pages that lay off the cross wait in the "+" menu
- Pages screen: the shelf is gone, everything goes on through the "+" at the end of an arm, which also lists Widgets pages without a place. Hold a page to edit: the pages wiggle, the red cross removes one (a Widgets page asks first, as its widgets go with it), the house makes it the start (it swaps places with the old one), dragging moves it to the end of another arm and the pages behind close the gap. "Manage categories" left this screen, it lives under Elements
- Swiping to the app list, grid or categories page no longer turns the screen white halfway
- Folder editor sorted anew: Content comes first, then Window, Symbol and Folder. Under the live preview there is a bulb for the how-to and one "+" to add; the chooser now offers Widget as one more kind, so the "App or element" and "Widget" buttons are gone. Rows and captions sit together under "Layout" right below the preview
- Folders: "All folders" is now "Behavior", first in the folder list: captions on or off, and what goes away while a folder is open. The folders' look comes with the design or is set per folder ("Like the design")
- Dock off on a page: its place can hold the new search field widget. Put it in and set it up right in the page's settings (with "Remove widget"); without it the rows grow into the room. The old choice "Instead of the Dock" (nothing, search field, empty) and its entry under Search fields are gone
- Looks: parts that follow the design no longer say so on every line; a look of its own shows "Own look" with a "Design default" button to go back
- Settings: the "for all at once" places are gone: Quick setup under Looks, "All parts" in Colors & shapes, "All corners" and "For all at once" under Search fields. Looks for everything now come with a design, which also sets how new widgets and element boxes start; parts that follow it say "Like the design". Icons stay under Apps as their own entry, "One background for all pages" (with the panorama) moved to Wallpaper
- Color panel: everywhere it now slides up in front of a dimmed and, where the phone can, blurred page, so only the panel is in front. In page and element settings it no longer squeezes in below the preview

## 0.49.0
- Settings as a tree: every titled group is now a heading that opens and closes. Closed it says in one line what it holds or what is picked, open its rows hang on a guide line with an elbow into each. Main headings are cards, deeper ones lighter lines. Every heading has its own symbol. Closed it shows the values: the picked choice, the switches that are on ("All off" when none), numbers and sliders with their value, corners in percent; explanations moved into the tips. Opening a heading scrolls the page along by itself, smoothly, so what opened is on screen. Quick setup under Looks is such a heading too, its long text now a tip
- Text search opened for only some kinds: the "Only …" note sits in the middle right on top of the keyboard, a thumb away, and rides up and down with it
- Text search: new switch "Note in the strip" under the keyboard strip. The "Only …" note then sits in the middle of the strip, which gets a little taller; its ✕ clears the choice, the rest of the strip still folds the keyboard away (the arrow moves to the left)
- Picture as fill: a picked picture now always arrives, also after the trip to the gallery. A preview shows the part with its picture, shade and see-through on a light and a dark ground, with a short note when a picture cannot be read
- Pages: swiping between pages runs on a new page map, ready for pages above and below Home (set up comes with the new Pages screen). Something that scrolls inside a page, like a widget, scrolls first; only a fresh swipe that starts at its end goes on to the next page
- Gestures: a page above or below on the page map comes first. Swiping up then takes you to the page below, swiping down to the one above, and the Gestures screen shows it ("To the page below"). Gestures, Dock buttons and links to a page on the map slide to it instead of opening it on top
- Pages: the Pages screen is now a map. Your pages lie as you reach them, Home with a house in the middle. Tap a page to set it up, hold it to move it, put it on the shelf or make it the start. A "+" next to a page adds a Widgets page there, or puts the App list, App grid or Categories there. The shelf holds pages without a place; they open with a gesture or a button as before
- Pages: new switches "Endless sideways" and "Endless up and down". App list, App grid and Categories have "Go on right at the end" for when they lie on the map
- Panorama: with pages above or below Home the picture also glides a little up and down
- Swipe zones (Pages → Swiping, and with the swipe gestures): split the screen into areas for each of the four swipe directions, across and left/right, with borders to drag on a picture of the screen. Each area goes to the page next to it, opens the Panel or the Dock, does an action, or stays automatic as before. For all pages, and any page can have its own. Android's own edge strips are shown greyed

## 0.48.0
- Settings: the small live strip is gone. Levels now fold open and shut with a smooth slide. Tap the open Preview head again to close it and go back to where you were
- Looks, quick setup "Shapes and colors (all parts)": now called Overview, with the parts grouped by section. Tapping a part in the picture or in the list opens it right away
- Looks: the quick setup sits at the bottom and folds open on tap
- Apps quick setup: the highlighted section button now follows your tap (it stayed on "Shape")
- Color panel: the hex field stays above the keyboard while you type
- Search fields: every search field (Text search, App grid, in place of the Dock) is now one and the same part, the same size and in the same spot. Each place keeps its own look
- Search bar: the search field sits in a bar again that runs from edge to edge, on top up behind the status bar, at the bottom down to the screen edge like the Dock. On by default; it can be switched off, and its look and inner corners can be set per place. "Colors and shapes" has it as a part of its own for all places at once
- Search area: new page "Search fields" with every place, and the look of the field in place of the Dock (it keeps the look it had until now)
- Pictures as fill: every box can be filled with a picture of its own, from the gallery or from imported wallpapers, with darker/lighter and see-through. This works for the search field and bar, result cards, both rails and their bubbles, letters and search button of the App list, Dock, Panel, rows, folders, widgets and their arrows, the Categories page and the menus. "All parts" passes a picture on to every part. Pictures no part uses any more are deleted when the launcher starts
- App list: without the search button, the A-Z rail ends as far from the bottom edge as it starts from the top one

## 0.47.0
- Settings: the search has an area of its own, right on the start page. "Kinds" lists what it finds, each with how it is searched and from which ways in. "Ways in" sets for the Home screen and links, gestures, App grid, App list and Categories page what the search looks in. The search page's look and behavior (keyboard, web search, AI, favorites) sit there too
- Settings, Pages: App list and App grid stand together as "App collection" (the same apps in two views); Categories have a group of their own. With no categories yet, "Set up automatically" makes one per Android kind on the phone, filling itself
- Settings pages: the breadcrumbs at the bottom are gone, the content gets the room. Saving is a small light top right: green when everything is saved, orange "Save" with a × to throw changes away. Save keeps the page open
- Page and element settings: Preview, Parts and Adjust are boxes below each other, always in this order; the closed ones are slim bars to tap. While adjusting, the preview stays on top as a flat live strip on the chosen part; the small sample pictures are gone
- Categories page redone again: the categories sit in a Dock as big as the one on Home, and the apps of the shown one in a card right next to it, with the name on top of the card and the search button at its end. The Dock lies at the bottom (the card grows up from it, the default), at the top (it grows down), or stands left or right (the card beside it, full height, as a grid or a list)
- Categories page: the search button always opens the Text search; the page's own search, the slim side bar, the count of apps and the ⋮ button are gone. Hold the category's name for the menu (edit it, manage categories, page settings)
- One search for every page: the search field of the App grid, the search button of the App list and the one of the Categories page all open the Text search now. Their own app searches are gone (also "Own app search", "Open Text search instead" and "Open keyboard right away")
- Search per page: under the search part of these pages, "Searches in" picks Everything or only some kinds, for example only apps. Out of the box the App grid looks for apps and folders, the App list for apps and the Categories page for apps and categories
- Text search opened for only some kinds says so on top ("Only Apps, Folders"); tap it to search everything again. The bar of kinds then shows only those, and the field says what it looks for
- Colors: every color now opens a panel that slides up from the bottom, so what you color stays in view (in page and element settings the preview moves up above it). Custom: a wide field for strength and brightness, the hex code with copy and paste, a hue slider. Presets: recently used, matching ones, the phone's colors and a plain palette. One color or a gradient where a fill can have one. Every change shows at once; the check mark keeps it, Back or a swipe down puts it back
- Colors: borders, text, glow, tile symbols and fills get an opacity slider right in the color panel; the separate opacity sliders of element and tile fills are gone

## 0.46.0
- Settings of apps, folders, categories, places, links, action buttons, gestures, animations and Colors & shapes: the same levels on top of each other, starting at the list: "Preview: <element>", "List: Apps", "Adjust: <element>". Choosing an element zooms the preview in three times on it
- Previews of apps, folders, categories, places, links and action buttons show as many of them as fit on the screen, in a grid like on a page, with every change at once; the chosen one is framed instead of numbered
- Categories settings: the preview switches between "Symbols" and "Page" (the Categories page on the chosen category)
- Previews: "Like the phone" is gone; elements, gestures and animations are shown on light or dark (at first as the phone is set) and without a status bar
- Previews with several views now say "View:" with a sliding switch: Start / Panel, Start / Search, Start / Keyboard, Closed / Open
- Page settings (Home, App grid, App list, Search, Categories): the three cards now sit on top of each other instead of side by side. You start at "Preview: <page>", tap a part to go straight to "Adjust: <part>", and the buttons at the bottom take you to the other levels. Back goes one level back
- Settings: sections inside a part (for example Content, Look, Visibility) are big buttons with a symbol now, and they stay on top while the options scroll
- Dock and Panel settings: an app icon no longer sits lower and larger than the other elements in the preview (for example after removing one and adding a new one)
- Categories page redone: one category at a time with its name on top, swipe sideways to the next; a bar of category symbols picks one, as a slim rail on the side (default, slide along it like the A-Z bar) or as a bar at the bottom. Categories without a symbol show their first letter
- Categories page: the search button opens a field right on the page that searches all categories, or the Text search (choose under the page's search settings); a menu edits the shown category, manages categories or opens the page settings
- Categories page: the labels on top, cards below each other, "Rows per card" and picking several categories at once are gone
- Categories widget works like a favorites widget now: the apps of one category scroll up and down, chips below switch the category (symbol and name, name only or symbol only); when the chips don't fit, an arrow folds them out. The ways List, Tabs, Single and Tiles are gone
- Text search: a found category shows like a found folder, its symbol in the color of the Categories results, with its name and count
- Categories no longer have a label look of their own, and the App list no longer has category chips
- Backgrounds: lighter or darker for an own color now sits right below "Change color", like for an image, instead of inside the color window

## 0.45.1
- Animations: running text can be switched off (Settings section); long lines then stay put and you push them aside with your finger

## 0.45.0
- Effects: 3D and the glowing border are two switches and can both be on; the glow takes its own color or the accent and can stay still, run once or keep circling
- New design to download: Minimalism light and dark, plain lines without surfaces
- Panorama: the picture now glides at half the speed of the pages, so swiping feels like scrolling through it
- Backgrounds stay sharp: pictures are kept at your screen's size instead of a smaller one, panoramas up to the full screen height; pick a picture again (or apply the wallpaper again) to get the sharp version
- New installs start small: light or dark like the phone, a clock on Home, a Dock with phone, messages, browser, camera and the settings button, the Panel off, tips on; long press opens Categories, two fingers up the App grid
- Welcome tour is shorter: light or dark at the start, then shape (round out of the box, part of the look), gestures, elements, widgets, settings with a link to the designs and wallpapers page, permissions; no design, wallpaper or lock screen step; Modern follows the light/dark switch
- Backgrounds: every page now just has Image or Color, two bigger tiles; "Like all pages" is gone. One background for all (Appearance) now really gives every page and the text search the same background when saved
- Wallpapers are only pictures now: a pack no longer brings a design along, the Theme badge and the design choice when applying are gone
- Designs: only Modern light and dark come with the app; Neon and 3D are now downloads on the designs page (Appearance → Designs → Find designs)
- Wallpapers no longer come with the app: get them from the wallpaper page or any other source, under Appearance → Wallpapers (Find wallpapers, Add from file); pictures already on your pages stay
- Backgrounds: an own image and an own color now each keep their own darkening, so switching to a color no longer takes over the image's value

## 0.44.0
- Wallpapers: Modern Light and Modern Dark now come with the app, no download needed; they are marked as Included and stay
- Wallpaper & Themes is now just Wallpapers: there are no themes to get yet, so the link to find more is gone too; adding a wallpaper from a file stays
- Welcome tour: the wallpaper step starts with Modern in your mode, no more download tiles or file button; the quick setup sets the Modern wallpaper too

## 0.43.0
- Settings: the widgets moved to System, with what each one does and needs: notification access for music, a weather app for the weather
- Settings: the Extensions page is gone; Designs and Wallpaper & Themes are now at the top of Appearance, with a link to find more wallpapers
- Designs and themes: when applying, choose what to take over (colors, shapes, effects), so for example a theme's colors go with your own 3D look; packs with a design are marked as Theme
- Texts, the README and the wallpaper page now point to Appearance and System instead of Extensions

## 0.42.2
- Colors & forms: the preview is now a cloud of every part you can change, each in its own look; tap one and the list jumps to it

## 0.42.1
- Previews of the home screen (Colors & forms, part pages, corners): the Dock and the Panel sit flush with the screen edge with only the free edge round and framed, borders keep their real thickness, and effects show, so the preview matches the home screen
- Appearance: the Quick setup text says what it is for, who it suits, and that newcomers best start with a design and then the single parts

## 0.42.0
- Welcome tour: the wallpaper step offers wallpapers and themes (a theme brings its design along), and the texts say where designs, extensions, panorama and "Add to …" are now
- Themes: a wallpaper pack may bring a matching design. It shows up under Designs too, and applying the pack offers to apply the design as well
- Extensions: new texts now that designs come with the app; the Widgets page shows only what matters, whether Weather gets data and how to set up Breezy Weather
- Extensions page on GitHub: designs show as included in the launcher, without download; the Wallpapers section is now "Wallpapers and themes"
- Neon and 3D now come with the app, no download needed: all six designs are in Settings → Designs and in the welcome tour. Designs from others still come in as a file ("Add from a file"); the "Open in Freiraum" link is gone
- Element boxes and category chips show effects too; in designs, element boxes count as widgets. All parts sets the effect for every part at once, and each part can then choose its own
- Every look page has a new part "Effect": None, 3D, Glowing border or both, and "Like the design" while a design with effects is on; 3D has a Depth slider. Works without a design too: the glow then shines in your accent color
- Wallpapers are now called "Wallpapers and themes"
- Appearance: the Templates heading with designs and wallpaper packs is gone; both stay under Extensions on the first settings page
- Panorama moved to the start pages: in each start page's background you choose "One by one" or "Panorama". Panorama is one wide picture over all start pages (with its own strip, shade and "part 3 of 5"); their own backgrounds rest meanwhile. App list, search, categories and the app grid keep the background for all. A panorama set under One background for all moves over by itself
- Standard apps: Browser and Map app open their own page like the AI app. It sets one app for everything (web or map search in the Text search, every link or place without its own), shows where it is used and can put the links or places with their own app back on it
- "Add to …" under "Where it is" puts an element into the Dock, the Panel, any element box, a folder or a category; where it already is shows ticked. Action buttons, places, links and apps go everywhere, folders and categories onto pages and into folders (a folder never into itself)
- "Where it is" now also lists the categories an element is in, rule-filled ones marked "automatic"
- Action buttons work in categories too: shown with their symbol and run when tapped
- Places and links: the first card sets the map app or browser for all of them (the same setting as in Standard apps); each one says "Like all places" or "Like all links" until it gets its own, and only apps that can open them are offered
- Action buttons: the list starts with a heading instead of an empty first card
- Fixed: tapping a widget in the Panel to edit it showed a black page; now it opens, so it can be edited and removed again

## 0.41.0
- Text search: found folders show their own symbol in front of the name, like on the home screen; a new switch "Folder symbols" under results turns it back to a plain folder
- Panorama: under One background for all, a wide picture can run across all pages. Each page shows its part and the picture moves along while swiping; you drag the home frame on a strip to where home should sit, the other pages follow. Pages with their own background keep it, light or dark text follows each part, and the page settings show "part 3 of 5"
- Fix: the border thickness of the Dock and the Panel now shows, before they always drew 1 dp
- Every slider shows its name, what it does, what each end means (darker, lighter, see-through, solid, smaller, bigger, thin, thick) and a field to type the exact number; no more fold-out rows with only a number
- Appearance: Quick setup with a short explanation holds Colors & forms, Icons and One background for all; it is optional, single parts are set where they are
- Colors & corners is now Colors & forms: All parts changes every part at once, also those with a look of their own, and each keeps what you do not change; accent borders and All parts exactly like this stay, the White, Black, Glass and Accent looks are gone
- Colors & forms lists every part one by one, each leading to its page: every widget and element box, Panel widgets, widgets in folders, every folder, the app list search field, scroll bubble and the app grid search bar too
- Menus and widget arrows have a page of their own; every part in Colors & corners now leads to the page where it is set
- Every look page uses the same block in the same order: Fill (with opacity), Border, Text, Corners; one name per thing (Fill color, Border color, Text color, Corners, Border instead of Rand)
- Action buttons and contacts can go into element boxes on every page, action buttons also into folders; a deleted action button leaves every place it was in
- Choices beside a title are as wide as their longest word, so "Dark" is no longer cut; "Launcher parts" is now "Launcher content"
- Settings lists: rows you can reorder (AI apps, search engines, categories, search parts) are as tall as every other row
- Fixed: notes and to-do lists stay above the keyboard, so long lists scroll to what you type; a new item gets the cursor and Enter goes to the next one
- Fixed: widgets in the Panel and in folders can be edited again; their page closed right after opening

## 0.40.0

- Animations: the preview is plain black or white like the gestures; only the charging dots keep their color
- Light or dark: just Light and Dark for the launcher parts and for the settings; "Like the phone" and "Like the home screen" are gone and turn into what was shown
- Standard apps: the AI app tile now leads to the AI apps in Text search instead of its own picker

## 0.39.0

- Looks made clearer: every part is shaped in one place, where it lives; Colors & corners is the base look plus an overview of all parts, with "Change on the start page" (and the like) leading there and "To the base look" bringing one back. Widgets and element boxes are listed one by one instead of being overwritten all at once. Parts without a page of their own (search fields, menus, keyboard strip, widget arrows) stay shaped there
- Names: "Back to your look" undoes a design, and the design and preset texts say what they replace
- Appearance in three blocks: Presets (designs, wallpapers), Colors and forms (Colors & corners, icons, background, accent color) and display (light or dark, font, status bar, animations, portrait)
- Status bar: slim tiles, two to a row, each with a tiny phone whose top strip shows whether the bar is there, instead of a big phone per screen
- System, Standard apps: the AI app sits next to the browser and the maps app; it is the one a tap opens in Text search, and picking another puts it first there

## 0.38.0

- Base look: "Everything" in Colors & corners is now the base look, and every part without a look of its own follows it, the whole look and not only its colors: search fields, rails, results, menus, widget arrows, the Categories page, folders and more. Parts say "Follows the base look" or "Own look", and "To the base look" takes one back; Dock, Panel, widgets and element boxes follow too. Without a base look set, everything looks as before. Designs and "My look" keep it
- Settings search: the corners entry is called after Colors & corners
- Appearance: "Light or dark" is a section of its own with the home screen and the settings each as a row of choices in view (Like the phone, Like home screen) and a sentence on what belongs to which; the font is a section of its own with every font as a tile written in itself. Choice buttons whose text does not fit run through
- Status bar: a small phone per screen, grouped into carousel, function pages and folders, with or without the bar; a tap switches it. "Show everywhere" and "Hide everywhere" replace the one switch for all
- Animations: a card stack that shows each animation playing (or, switched off, as a plain cut), sorted by when it plays; the charging animation is one of them with its color, no separate section any more. Saved together with Save
- Colors: no more hidden "Automatic". Every part without its own border or text color follows "Everything" in Colors & corners, which has its own border and text color (or adapts to the background). Color rows show the color really drawn and say "Like Everything"; the reset button takes a part back to it, and one tap lets all parts follow again. Designs and "My look" keep these colors too
- Colors: on an automatic color (border, text and others) picking the color shown makes it your own; before, picking that same color changed nothing and the part stayed automatic (e.g. the letter headings stayed grey instead of white)
- Settings: titles of rows stay on one line and run through now and then when too long, instead of breaking a word (e.g. "Border color" next to its buttons)
- Background for all pages: no big preview on top any more; Picture and Color sit side by side in the middle, and Picture offers your wallpapers or your gallery instead of opening the gallery at once

## 0.37.0

- Settings names: the middle card of a stack is called after what it holds (Parts on pages, Links, Folders, Categories, Apps and so on), the Apps & elements tile names the categories too, and the Pages tile says Carousel, function pages, gestures
- Background for all pages: shows the background on a small phone on top and waits for Save, like every other settings page
- Widgets in folders: the editor shows the widget live on top and sorts its options into Size, Look and Widget tabs, like widgets on pages
- Welcome tour: the gestures step shows the hand doing the gesture you tap, above a list of all seven; the corners step asks only for one shape for everything and points to Colors & corners for single parts
- Widget arrows: their own page is now part of Colors & corners, with a Symbol tab for the arrow shape and opacity next to Color and Corners; the widget editor leads there
- Long-press menus show the border set under Colors & corners (it was left out), and widget arrows keep their own border under a 3D design
- App list and Categories page replicas: on a page that hides the status bar they keep the camera's room at the top like the real page
- Gestures: one rule everywhere for what the Dock and the Panel take. On pages without them, swipe up and swipe down do what you set, and the settings let you choose it
- Settings: every save runs to the end even when the page closes right after Save, so no change is lost halfway (row order, folders, categories and all others)
- Designs and "My look" keep everything: the Categories page's parts, the scroll bubble and the corners of menus, widget arrows and the keyboard strip are saved and restored too
- Colors & corners: the Categories page's search field, labels and cards are parts of their own there too, with their own small screen; "Everything" has a switch for borders in the accent color on every part
- Designs: applying one keeps your accent color unless you switch on "Take its accent color too"; switching between a design's light and dark version keeps it as well
- App list: the bubble beside the A-Z rail while scrolling is a part of its own in the stack, with fill, border and text color; without a color of its own it keeps the accent color
- Borders: a part with a border of its own shows it in the color set, also under a 3D design; the design's light edge no longer covers it (search button, letter headings, search fields, cards, Dock, Panel and more)
- Categories page: the search field, the category labels and the cards each get their own fill, border, text color and corners, starting from the element boxes' look and resettable; the cards can hide the names under the apps
- Symbol pickers: after an icon pack is uninstalled they show the installed one instead of finding nothing, also for folders, and name the pack when only one is installed
- Picture from your wallpapers: three pictures to a row, together as wide as the page
- Colors & corners: one card stack instead of three pages (colors of all parts, corners of all parts, menus). "Everything" gives every part one color and one corner at once, optionally folders with their own look too; then each part on its own with Color and Corners tabs, sorted by where it is, and the screen shows the part lit up where it lives
- Colors & corners: saving no longer stops halfway when the page closes, the keyboard strip's corners and the letter headings and category bubbles are included, new element boxes, new widgets and the Categories page's cards follow too, and anything that did not arrive is named
- Settings: with the keyboard open, no blank block is left between the page and the keyboard any more
- Settings, Widgets: the Categories widget is listed with the ones that come along

## 0.36.0

- Card stack of a page: "Add row" is greyed out and says the page is full once no row fits any more
- Add row: the list of row kinds shows all of them at once, without scrolling
- Gestures: the preview shows only on light or dark, and two-finger gestures and pinching show a hand on each finger

## 0.35.1

- Card stack of a page: on a page that hides the status bar, the replica keeps the camera's room at the top like the home screen, so rows start and end where they really do
- Search field or empty row instead of the Dock: drawn over the page like the Dock, so a page's app widget can no longer hide it
- Start page: switching the Dock off there only takes it off the start page, like on every other page
- Card stacks: "Add" sits in the list below the parts there are, on pages "Add row" right below the last row; it is no longer in the options

## 0.35.0

- Code tidied up: over 900 lines of old settings screens and helpers nothing used any more, and 74 unused texts, are gone
- Pages without the Dock: the "6 rows" choice is gone again, every page has the same rows. Instead of the Dock a page can show a search field that opens the Text search, or an empty row; both sit one row gap below the widgets and keep the rows as they are with the Dock. With nothing in its place the rows grow to fill the page
- Gestures: the settings open on the list of gestures, and the screen card shows a hand doing the chosen gesture. Swipe down and swipe up say when they open the Panel or the Dock, with a link to it, instead of "No action"
- Card stack of a page: with the Panel open, the replica hides the page's rows and dims the rest, as on the home screen

## 0.34.0

- Home screen: code tidied up so it has more room left before Android's size limit; four leftover dialogs that could never open are gone

- Card stacks: a zoom below the replica (1x, 2x, 3x) enlarges it around the chosen part; a finger moves the view, numbers and taps work as before

- Card stacks: the background buttons sit below the replica, so "Normal" and "Panel open" keep their room on top; numbers that would lie on each other move aside

- Pages without the Dock (switched off, or left out on that page) keep their 5 rows, the rows and the gaps between them grown together to fill the page; pages with the Dock stay as they are
- New for pages without the Dock: "5 bigger" or "6 rows", under Rows in the page's options
- When the Dock comes back, a page that is too full now moves its last rows to a new page instead of hiding them under the Dock

- Pages: a row is edited right in the stack, in tabs. An element box has Contents, Form, Look and Row; a widget has Size, Look, Widget (clock, weather, music, categories, paging) and Row. No page of its own opens any more
- The Panel has the tabs Contents and Look, the Dock Contents, Look and Visibility, right in the stack
- Rows are a draft like everything else: the replica shows every change at once, and Save writes them together with their order

- Every page of the carousel is a card stack like the start page: the page built from its rows, the start page's Panel and Dock with "On this page", name and symbol, and removing the page in ⓪
- "Add row" sits right in the stack, on every page; the separate pages to arrange Home's rows and a page's look are gone

## 0.33.0

- Settings: a name too long for its line runs through now and then, so it can be read in full (e.g. "System settings" in what the search finds); text that fits stays still, and nothing moves with animations off

- Card stacks: four small buttons above every replica set what it stands on: the page's own background, light, dark, or like the phone; the automatic colors follow, nothing is saved

- Icon shapes: besides rounded square and circle now soft square, square, teardrop and leaf, for all apps and for each app
- All apps in three tabs: Shape (with "How round?" for the rounded square, and the size), Icon pack, and Extras
- Extras: small icons can be filled into the shape with a fill in their own color, and all icons can get a border (thin, medium or thick, any color)

- All apps: the icon shape tiles are the same height

- Pages: the "Open with" chips on the function pages are all the same height

## 0.32.0

- Apps, folders, categories, places, links and action buttons each in one card stack: the list is the card Elements, so there is no list page and no page per element any more
- Apps: ⓪ All apps holds shape, size, icon pack, themed icons and dots for all; a search on top, then the apps with something of their own, then all; each app in the tabs App and App icon
- Folders: ⓪ All folders holds the window every folder follows and what goes away while one is open; each folder in the tabs Folder, Folder icon, Folder window and Contents
- Categories: ⓪ holds the way to the Categories page, the order and a new category; each category in the tabs Category, Category icon, Label and Card
- Places, links and action buttons: ⓪ shows all their symbols with a number each; each one in two tabs, the element and its Symbol
- Several elements can be changed one after another and saved at once; a changed one carries a dot in the list

## 0.31.0

- Pages: three blocks with the same spacing. Carousel (the start page marked with a house, endless swiping in the same card), Function pages as tiles that show how each opens, and Gestures with how many are in use; the page map is gone
- "Open with": tap it on a function page's tile, or in its own settings, to pick the gesture that opens it; a gesture that does something else asks first
- Group titles can carry a short line that always shows

## 0.30.0

- Places, links and action buttons as a card stack: the element and its Symbol, shown at its real size, with where it is used
- Apps as a card stack too: App (name, categories, where it shows, search code, where it is used) and App icon (picture, shape, size)
- Pages: a page map on top shows how everything connects; "To swipe" and "To open" instead of carousel and function pages; every page to open says how it opens, or offers to set a gesture
- Gestures as a card stack: the start page with every gesture where it happens, numbered; a gesture the Dock or the Panel takes is shown faint with the reason; one Save

## 0.29.0

- Folders as a card stack: the folder closed and opened, built from its real parts; Folder, Folder icon, Folder window and Contents, one Save
- The folder window says "Like all folders" or "Own look" with a reset, and leads to "All folders"
- All folders as a card stack too, the replica opens your first folder in that look; corners as percent tiles
- Categories as a card stack: the Categories page with the category's label and card, and its icon; Category, Category icon, Label and Card, one Save
- A category's card is edited like a folder: tap an item, then move or remove it
- Folders and categories show where they are used (Dock, Panel, a row, the App grid, another folder), each a way there
- Categories overview: the categories as a list you sort by dragging; "New category" offers empty, suggested by Android, or with a rule

## 0.28.0

- App grid settings as a card stack like the App list: page, search field, grid and folders, with the grid built from its real parts
- Categories page settings as a card stack: page, labels, search field and contents
- Text search settings as a card stack: page, search field, category rail, results, bubble and keyboard; "Keyboard open" shows the keyboard with its strip
- Home page settings as a card stack: page, Panel ("Panel open" shows it), every row with its place, and the Dock; Panel and Dock look, switch and visibility right in the card
- The breadcrumbs of a card stack show only the page name

## 0.27.0

- App list settings as a card stack: Screen shows the list built from its real parts with a number on each (parts switched off come out faint, "While searching" shows the field and keyboard), Elements lists every part, Adjust holds the chosen part's options in a fixed order; color editors open inside the card, and one Save keeps everything

## 0.26.0

- App list, App grid and Text search settings on one page each instead of Appearance and Behavior: the page in small, then clearly named groups, and at the end "Appearance" with a tile for every part, the page first
- App list: the category labels' symbol and count switches sit right under the switch that shows the labels
- Text search: "What is found" (the table of result kinds) has its own page, reached from the main page
- Home and every page: "Page" instead of "Appearance" for name, background and status bar, like everywhere else
- Settings > Appearance: "All at once" instead of "Parts" over colors, corners and menus
- Settings speak one language: "Categories page" for the page, "Contents" for what is inside, "items" for counts, "Automatic categories", "Rows per card", "Captions" in the App grid, "Alignment" in the App list, "icon" for app pictures and "symbol" for pictograms, "Button", and "Show" on every switch
- Category contents work like a folder's: the category as a live card on top with a dashed field to add, the same two add buttons, and every change applies right away
- All folders: one page in the same order as a single opened folder (fill, opacity, border, corner rounding, captions), then the status bar and Dock while a folder is open
- Categories page and widget: the categories on top show as their labels, the ones not chosen a little faded
- Folder tiles in the settings show "Own look" when a folder has one
- The category widget's kinds are named like the page: Tabs, Below each other, One category, Tiles
- Tile: the choice that shows the first apps is called "Contents" again
- A folder can have its own corner rounding when opened, or keep the one of all folders
- Tile and label fill like every element: None, Automatic or Color; a tap on Color opens the fill editor with one color or a gradient

## 0.25.1

- Settings: a choice with four or more options puts them below its name, so names like "Rows per card" no longer break

## 0.25.0

- Folders no longer follow a category; a folder that did shows its own content again
- Folder overview: Tile, Opened folder, then Apps and elements last, like for categories
- Your categories as tiles like the folders, a plus first to make a new one; their order on a page of its own
## 0.24.0

- Categories page with tabs: the category starts at the top instead of in the middle of the page
- Categories page: "Cards" and "List" are now one layout, "Below each other", with rows per card 1, 2, 3 or All; the list from before becomes All
- Categories page settings on one page instead of Appearance and Behavior: Layout, What is shown (search field, symbols, counts), then the page itself and the categories
- Settings search: under the quick access tiles, a wide strip leads to Info with the version
- Category and folder pages: the overview shows the tile next to the label or the opened folder; tap either to change it. Below, one row per page (Tile, Label, Apps and elements, Opened folder), each with a small preview of what it sets
- Clearer names: "Label" for a category's name pill, "Apps and elements" for what is inside, "Opened folder" for how a folder looks once tapped
- Tiles and labels have the same look settings as every other element: Fill with its color and the symbol or text color, Opacity, Border with thickness and color, Corner rounding in percent with your own value
- A tile's corners can follow the app icons next to it or be set on their own
- The opened folder's look is set right on its page, with the captions, and saved together

## 0.23.0

- Text search: the categories card no longer has its own heading, the category name sits at the top
- Categories: the count beside a category can be switched off per place, on the Categories page, in the text search, in the App list chips and in each Categories widget
- Categories and folders: an overview first, with the name and three tiles; the name, the tile, the content and the open folder each have their own page with a fitting preview
- Tile and name settings use the same words and controls as every other element: Fill (None/Color), Border with thickness and border color, Corners, Symbol color or Text color
- A tile can have a thicker or thinner border, and a category name can have a fill and a border together

## 0.22.0

- Tiles of folders and categories: fill and border can be switched on each on their own, each with its own color, and the corners can be round, soft or square (default: like the symbols around)
- Folder page: what it holds starts with where it comes from; a folder that follows a category no longer offers its hidden own content, but a way to that category
- Folder page: the open folder's look and captions are a part of their own, When it is open; content changes are marked as applying right away
- Folders without their own fill take the accent color instead of grey, like categories
- Links, places and action buttons use the same tile editor as folders and categories: symbol or letter, symbol from the catalog or an icon pack, fill, border, corners and symbol color, with a fixed preview on top

## 0.21.4

- Category preview: Tile and Name on the same line, the name level with the middle of the tile, the light/dark switch below; scrolled, only the two parts stay and nothing overlaps

## 0.21.3

- Tile preview: only Light and Dark, starting like the settings are shown; a tile can lie in many places, so the page background is no longer offered
- Category preview: tile and name on two equal halves with a fine line between

## 0.21.2

- Tiles: the name below a folder or category follows the place it lies in again; the extra color setting for it is gone
- Category page in three named parts, As a name, As a tile and Contents, each saying where it shows; the preview labels its parts Tile and Name the same way
- Folder page: As a tile and What's inside as named parts, like on a category's page

## 0.21.1

- Tile editor: the symbol is chosen on a page of its own (catalog or icon pack, search, all symbols in one grid), so the folder and category pages stay short
- Tiles: the name below a folder or category tile can have its own color
- Folder and category pages built alike: the preview stays fixed on top, then the name; while scrolling the preview steps back to a smaller size and the page slides softly under it

## 0.21.0

- About: "BISC Lab" in the normal text color
- Sheets that slide up from below open in full and use most of the screen height, so lists like the symbols show whole without scrolling
- Folders and categories share one tile editor (folder or category > As a tile): what the tile shows (contents, a symbol or the letter), the symbol from the catalog or an icon pack, the surface behind it and the symbol's color; with a preview on your page background, light or dark
- Folders can now use symbols from the catalog too
- Categories: their color and how their name shows (filled, outlined or text only) are set on their own
- Folders: the row list shows every row there is, including those that follow the last one set; tapping a row lights it up in the folder
- Folders: the fields for adding are dashed, and the eye shows the folder as it really opens
- Settings search: a long list fades out at the bottom while there is more below

## 0.20.0

- Categories show by name, without a symbol; the symbol is only their face as a tile (Dock, Panel, element boxes, folders). As a tile a category shows what it holds like a folder, its symbol or its first letter (category > As a tile)
- Symbols in front of category names can be switched on per place: Categories page, text search, App list chips and each Categories widget
- A category's symbol can come from an installed icon pack, like folder icons
- Fixed: the welcome tour's phone preview really fades between designs and wallpapers
- Widget size: with one row left the page says "1 row" instead of "1 rows"

## 0.19.2

- Pages settings: the carousel opens with Home in the middle and one page on each side, always exactly three whole tiles, and stops on a tile when swiped
- Categories page settings built like the App grid's: a preview of the page, then Appearance (page, colors and symbols) and Behavior (view, search field, categories)

## 0.19.1

- Gestures: all of them in the phone, one finger on the left, two fingers on the right, each where it happens (down at the top, tapping and pinching in the middle, up at the bottom)
- Fixed: on the Categories page a hard corner of the 3D shadow showed behind some cards
- Text search: categories have their own color (lime) instead of the folders' orange
- Fixed: closing locked settings (back swipe or Home) asked for the unlock again on the way out

## 0.19.0

- Pages settings: the Categories page shows among the function pages; all four tiles fit side by side
- Choice windows use more of the screen height, so lists like the gesture actions fit without scrolling
- Categories can be without color (just an outline) and without symbol (first letter, or the name alone)
- Search, Categories page and widget show a category's name in a pill of its color; the symbol lines up with the card title
- Fixed: a category's new color, name or symbol was sometimes lost when saving
- Categories widget: new view Several stacked, each category with its apps one below the other; scrolling stops at the start of a category
- Fixed: swiping past the last tab of a Categories or Notes widget left the pages standing between two; they now settle on one
- Welcome tour: Categories among the elements and the Categories widget among the widgets
- Settings lock: when the settings lock while you are in another app, coming back leads to the home screen instead of the lock page
- Page settings: rows in the small page carry a pen and light up when the page opens; the hint to tap them sits above the picture as a card
- Categories widget settings are saved with Save like the rest of the widget screen; the preview shows them right away
- Categories widget: paging buttons and swiping are only offered for the tabs view
- Fixed: unticking the last category of a widget showed all categories again
- Choosing a category (folder, gesture, Add) has a title, marks the current one and can make a new one right there
- Categories: Done button when picking links, places, contacts and shortcuts; name fields in the usual shape
- A category's page works like the other editors: name, symbol, color, rule, what it holds and its order are all kept with Save, and leaving without saving asks first

## 0.18.0

- Categories: labels for apps, links, places, contacts and shortcuts; one app can be in several (Settings > Apps & elements > Elements > Categories)
- Categories from Android: apps that say what they are (games, music, photos and more) are offered as ready-made categories
- Smart categories that fill themselves: Newly installed, Not used in a while, Used often, Without category
- Long press on an app: Categories, to put it in or take it out, or to make a new one
- New page Categories: all categories as chips, several can be chosen at once; below them as cards, tabs or a list, with a search field
- A category is an element: put it in the Dock, the Panel, an element box or a folder, a tap opens it on the Categories page
- Categories widget for pages, the Panel and folders: one category as a grid, several with tabs to switch right in the widget (chips, swiping or paging buttons), or all of them as small tiles
- Text search finds your categories by name, with their apps right in the card; a # in front searches only categories (new entry Categories under Search > Behavior)
- Gestures can open a category directly (Open a category)
- A folder can follow a category and fills itself with what the category holds; its own apps come back when it stops following (folder settings > Follows a category)
- App settings page: the app's categories as chips, a tap puts it in or takes it out
- App list: categories as filters on top (Settings > App list > Behavior), one tap shows only that category's apps
- Wallpapers put a picture on the Categories page too
- Settings search finds Categories and the Categories page
- Smart categories with your own rule: name contains (several words with commas), kind by Android, work and private apps; Newly installed, Not used and Used often with your own number of days or apps
- Categories can keep your own order: switch on Own order and drag the items
- Designs can give categories their colors; Neon, 3D and Modern bring a palette, categories without their own color take it in their order
- Every app start counts now, from the Dock, element boxes and folders too, so Used often, Not used in a while and the favorites see them all

## 0.17.2

- All explanations in the settings and the welcome tour rewritten in short, simple sentences

## 0.17.1

- Settings lock: Unlock works; where the fingerprint question is not available, the screen lock (PIN, pattern or password) is asked instead
- "Keyboard does not learn" moved to Search > Behavior, into a Keyboard group with "Keyboard opens by itself"
- The strip over the keyboard is called Keyboard bezel everywhere (formerly Keyboard cover)
- Keyboard bezel: an eyedropper takes the exact color from a screenshot of your keyboard

## 0.17.0

- The keyboard extension is now called Keyboard cover; its color menu has a try-out line that opens the keyboard with the cover sitting on it in the chosen color, plus the system colors many keyboards use, one tap each
- Accessibility mode, complete: the clock and date in pure black or white with a strong halo; second lines in widgets (dates, hints, times) at full strength; Dock and Panel icons larger; app names larger and heavier; small widget buttons at least 48 dp; the category rail wider and the A-Z letters larger; no 3D page depth, gesture ripples or shape-changing logo (your saved choices stay); the settings with outlined cards and tiles and full-strength second lines
- "Add to home screen" from other apps works: a website from Chrome or any other app shortcut asks where it goes (Home, a folder, or only the search) and shows its own icon there
- Backgrounds: "Picture from your wallpapers" offers every picture of the installed wallpapers, the extra ones for further pages too, for any page or for all
- Themed icons (Android 13+, Settings > Appearance > Icons): apps with a one-color icon show it in the system colors, light or dark with the launcher
- Search > Keyboard: "Keyboard does not learn" asks the keyboard not to remember what is typed into the launcher's searches
- Settings > System > Lock: the settings open only after the screen lock (fingerprint, face, PIN, pattern or password); going home or a minute away locks them again
- Three more home gestures, each with its own action: two fingers up, two fingers down and pinch in (Settings > Pages > Gestures)

## 0.16.0

- Accessibility mode (Settings > System): every element solid with a strong border and text in black or white, app icons a quarter larger, a darker backdrop instead of blur behind folders; findable in the settings search
- Tablet: the text search uses the whole width again with one card per line instead of two side by side; the apps card fits more apps per row on a wide screen
- Accessibility mode: no charging bubbles over the page, and the category rail's symbols darker (or lighter) for contrast

## 0.15.0

- Tablet: how many rows fit on a page is always counted for portrait, so turning the tablet no longer changes it
- Tablet: in wide landscape the page shows its rows in two columns
- Widget size: the Save button stays in view and the sheet shows how many rows are still free on the page
- Home: adding to a full page now asks what to do instead of failing silently
- Page preview in the settings always shows the page in portrait
- Widget size opens in full, so the Save button is never below the screen edge
- Page preview on tablets shows rows and Dock as narrow and centered as on the real page
- Tablet: the App list uses the whole width, with up to four apps side by side; each letter stands beside its first line, and the A-Z rail and search button sit at the screen edge
- Tablet: the sections on the left of the settings carry their area colors, and the start page shows the extensions instead of a hint
- Tablet: the page tiles in Pages stay small enough on a low screen to leave room for the rest
- Tablet: in wide landscape the text search shows its cards two side by side, so more fits above the keyboard
- Page preview: empty space shows as a dashed outline, so it is no longer taken for a widget
- Editors with nothing unsaved show "All saved" with a check instead of a greyed-out Save button, so a new folder no longer looks as if it still had to be saved
- Tablets are no longer marked as beta in the settings

## 0.14.5

- Status bar settings as a list of switches, like the animations: "Hide everywhere" on top, then one
  switch per page, the text search and folders; on means hidden there
- With its animation off, the logo on the settings' start page stands still as a circle
- Picture tiles: the thin frame of the tiles not chosen is whole in the corners too; it lies outside
  the tile's rounded clip now
- The App list's search button is fully round at 100 %, and its preview has its real size
- Corners are picked with five presets (0, 25, 50, 75, 100 %), each showing its rounding, and a
  field for an own value, instead of a slider; every change shows in the preview at once
- Text search in the 3D designs: the search field, the category rail and the result cards fade in
  with their shadow from the first moment, instead of the shadow appearing at the end

## 0.14.4

- The logo on the settings' start page changes its shape faster and much more freely: square,
  rounded, round, flower, star, squircle, hexagon, cookie, clover, blob and triangle, melting from
  one into the next about every second and a half, for how freely the launcher can be changed
- The settings' start page has no back arrow any more; its title sits at the left, and the back
  gesture still leads home

## 0.14.3

- Quick access in the settings search shows nine flatter tiles, all above the keyboard, with the
  settings' start page first when the search was opened deeper in. It offers what most likely comes
  next from the page it was opened on: first what goes with that page (after Folders the Dock,
  the Panel and the Home screen; after Designs the wallpapers, colors and corners), then the pages
  furthest away by taps, then those opened often. Nothing leaves the phone
- Settings start page: the search field is gone again, the magnifier at the top is the way into the
  search. The heading is centered: the logo in the middle, slowly changing its shape between
  square, rounded and round, with the name and version under it. With motion off the logo stays
  square; the animation only runs while that page is open
- The picture tiles (background, icon shape, where an app shows) draw their frame on top of the
  picture, so a color or image no longer cuts into it at the rounded corners
- Animations has its own switch for the logo changing its shape on the settings' start page
- Area colors spread wider over the color wheel so none are mistaken for each other: Appearance
  magenta, Pages blue, Apps and elements green, System slate, Extensions orange. Each area also
  has its symbol, shown in the breadcrumbs where the area begins, for those who tell colors apart
  badly
- The parts of a page under its preview stand four in a line where there are four (App list)
- App list: letting go of the Aâ€“Z rail, the letter bubble fades out where it was, with its letter,
  instead of sliding empty to the top

## 0.14.2

- Background settings laid out anew, on every page's look (Home and other pages, App list, App
  grid, Text search): three equal small phones to choose from, Like all pages, Own image and Own
  color, each showing how it looks, the chosen one with an accent edge and a check. Below, only
  what fits the choice: for Like all pages how much it is darkened here and the way to change the
  background for all pages (no longer a separate row of its own), for an own image the image and
  its shade, for an own color the color. The background for all pages uses the same picture
  choice for image and color
- Fixed: taking a folder out of the Dock, the Panel or an Element-Box deleted the whole folder.
  Now it only leaves that place and stays under Folders with everything in it
- Fixed: something added to the Dock or the Panel without picking a slot could land behind the
  last slot, out of sight. It now takes the first free slot, and entries that already sat out of
  sight show up again in a free slot
- The folder page no longer has the switches to put a folder into the Dock or the Panel; folders
  are placed from the Dock and the Panel themselves
- Dock and Panel editor: the icons are sized to fit the preview, so all slots show and nothing is
  cut off. The bar under a picked element has light buttons, Settings and a red Remove
- Quick access moved from the settings start page into the settings search: a field under the
  header (or the magnifier) opens it, with the search on top and Quick access below. It shows six
  of the overview pages that are otherwise several steps away (Home screen, Dock, Panel, Folders,
  Gestures, Icons first), and adapts: the pages you open most move to the front, recent visits
  counting more than old ones
- The settings search is a page of its own, reached from every settings page by the magnifier at
  the top (pages with a draft to save leave it out), and from the field on the start page
- Folders: "Global folder settings" is now "Template for all folders", and says how many folders
  follow it ("2 of 3 follow it"); a folder with its own fill or border does not
- The Add window of Dock, Panel, folders and Element-Boxes: every tile of the same size, each named
  in a word (App, Folder, Shortcut, Place, Link, Page, Contact, Action button). "New folder" is gone
  there and in the folder choice; new folders are made under Folders, here an existing one is put
  in place
- The elements overview in the welcome tour has tiles of one size too
- Fixed: an app switched off for the text search still showed among the search favorites. Such an
  app (or one only found by its code) is now no favorite, is not counted for the favorites, cannot
  be picked as one, and its long-press menu shows "Add to favorites" greyed out
- Editing an app: the icon shape is three tiles (Like all apps, Rounded square, Circle), each with
  the app's own icon drawn as the launcher does; where it shows is three tiles (App list, App grid,
  Text search), shown with an accent edge and a check, hidden dimmed with a crossed-out eye,
  instead of switches whose meaning was unclear. The search code has its own row, only while the
  app is in the text search. Screen readers hear these tiles as choices and switches with their
  state
- Icons settings are fast: an icon pack is read once and kept, previews made once are reused, the
  preview shows the current icons at once instead of starting empty, and switching to another
  icon pack takes effect right away (its list is stored afterwards)
- Settings get area colors for orientation: Appearance violet, Pages blue, Apps and elements green,
  System slate, Extensions orange. Each page shows its area's color in titles, switches, checks
  and frames, and behind its symbols; the start page and the search show every tile in the color
  of where it leads, and the breadcrumbs mark each step with a dot of its color. Symbols are black
  or white for contrast. The colors are chosen to stay readable in light and dark, and an area is
  never told by color alone
- The accent color no longer tints the settings; it is for the launcher's own parts. While picking
  it, a frame in the chosen color shows it at once
- Better for screen readers: every button that shows only a symbol says what it does (Less, More,
  Clear input, Remove, Edit, move one place), an empty slot says "Add something here", and the
  switches in the text search's category table are switches with their category and state. The
  step buttons in the editors are 48 dp, big enough to hit easily
- Hints and second lines in the settings are a little darker (lighter in dark mode), so small
  text reads better, also in bright light
- Fixed: editing an app of the work profile or private space showed empty shape tiles
- Choosing an app for its shortcuts only offers apps of the own profile, as the shortcuts of an app
  in another profile cannot be reached from here
- Counts read right in the singular too, in English and German: "1 picture" / "1 Bild", "1 element",
  "1 of 3 follows it" / "1 von 3 folgt ihr"

## 0.14.1

- A single folder's look page works like every look page: the folder in small stays on top while
  the settings below scroll, with its real corners, and its state with the way back to the look of
  all folders right under it
- Work profile and private space everywhere: their apps (with the profile's badge) are in the text
  search, the App grid and every app list for adding, and can be put on pages, into the Dock, the
  Panel and folders, or onto a gesture, like any app. They always start in their profile; while
  the profile is paused or locked, a tap asks to switch it on. Their long-press menu opens App info
  in their profile; their own name, icon and size can be set like for any app
- The small page in the settings now uses the phone's exact measures: rows start below the real
  status bar, the Dock has its real height with the navigation bar under it, and the Panel's edge
  lies over the page instead of pushing it down. A full page now reaches down to one row gap above
  the Dock there too, like on the home screen

## 0.14.0

- Settings tiles never break a word: a name too long for its tile gets a little smaller instead
- Tiles laid out anew: every tile of a group has the same size, and symbol and name sit at the same height in all of them. Small tiles (three in a line) show only symbol, name and a short fact and are equally tall on every page.
- Apps and elements: back to five tiles of one size, two by two
- The browser link left the settings start page; Extensions has its own tiles now
- The App list is called App list everywhere, no more App overview on some pages
- App list, Text search and App grid show their page in miniature on their first settings page, like the Home screen; a tap on a part opens it
- Icons: the shape tiles and the preview row draw the icons exactly as the launcher does, so the
  rounded square shows as a rounded square, and they follow the chosen icon pack
- Backups are encrypted: exporting asks for a password (at least 8 characters, typed twice) and
  locks the file with it (AES-256-GCM, key from the password with PBKDF2). Importing a locked
  backup asks for the password and says so if it is wrong; older unlocked backups still import
- Element-Box, Dock and Panel are edited live, like a folder: the element sits on top in its own
  look and corners and stays in sight. Tap an element there to pick it, then move it, open its
  own settings or remove it in the bar below; a + adds something right there. The Element-Box
  shows its look changes at once, before saving. The rows of the Dock and the Panel are set with
  the same little boxes as in folders
- Work profile and private space: their apps show in the App list after your own, each under its
  own heading with its badge, and start in their profile. The heading pauses or turns on the work
  profile and locks or unlocks the private space; while it is off, a note says so. While searching
  the App list, matching apps of these profiles show too
- Text search finds more: a word of three letters or more is also found inside a word ("gram"
  finds Instagram), and from four letters on a small typo is forgiven ("chorme" finds Chrome).
  Matches at the start of a word still come first. Numbers stay exact. This works in every
  category, in the App list and App grid search and in the settings search
- Notification dots: an app with a notification gets a small dot in the accent color on its icon,
  on the pages, in the Dock and Panel, in folders, the App list and the App grid. Ongoing ones such
  as music do not count, and only which app has one is seen, never what it says. Switched on and
  off under Appearance > Icons, which also leads to the notification access if it is missing

## 0.13.8

- Panel and Dock open in one smooth motion: the card itself grows, with its shadow and edges at
  every step, instead of being uncovered first and getting its shadow at the end (3D designs)
- Text search behavior: a category name too long for its line fades out softly at the edge instead
  of being cut off hard; it still slides sideways to be read in full
- Settings start page: below the four areas, Extensions now has three tiles of its own (Designs,
  Wallpapers, Widgets, each with how many there are) that lead straight to them. Quick access
  shows Home screen, Icons and Gestures, and below them the three pages App list, Text search and
  App grid. The link to every extension in the browser sits at the bottom
- Settings search: the magnifier at the top of the settings searches every settings page by name
  and by what is on it, like the text search does
- More pages use tiles: Text search, App list and App grid (Appearance and Behavior, then their
  parts under the preview), Home screen, Panel and Dock, and in Appearance the color modes, the
  font, the status bar and the animations
- Also as tiles: in System the browser and maps app (each shows the chosen app) and backup
  (save, restore); in Apps and elements Apps and Folders side by side with Places, Links and
  Action buttons in a line below; in About the project links and the license texts
- The color mode for the settings is just called "Settings"; it still applies to the welcome tour
  too, as its tip says

## 0.13.7

- Choice windows (language, font, color modes, browser and maps app, what a gesture does) are built
  anew: a rounded window with a clear title, each option a piece of its own with a fine gap, the
  chosen one tinted with a check mark; apps show their icons. They open with a short fade
- Choices on the settings pages show the same check mark instead of a plain radio button
- Folders and Element-Boxes add their elements with the same tiles as the Dock and the Panel
- The settings search finds every page now, also the strip over the keyboard, Text search behavior,
  the App list's search button and A-Z rail, the App grid's grid, the menus, all folders and the
  arrows in widgets
- The "?" tips in the settings are on until switched off, so explanations are there from the start
- The app page opened from an app's menu has its name in the breadcrumbs
- Welcome tour: widgets can sit on a page, in the Panel or in a folder
- A page's rows are moved right in its small picture: tap a row to pick it, then move it up or down
  or open it; the list that repeated the picture is gone
- Tapping an element in the Dock's or Panel's content offers its own settings (app, folder, place,
  link, action button) besides taking it out
- System starts with Permissions and Language as tiles
- The Weather widget's settings lead to its data sources; every page's background leads to the
  background for all pages
- Text search behavior explains its table the first time, in a card that goes away once understood
- Dock and Panel are reached through one start page each, wherever they are opened from
- Settings start with four big tiles for the areas, each saying what is inside, and a Quick access
  row of six tiles: Designs, Wallpapers, Icons, Gestures, Text search, Folders
- Apps and elements is a page of tiles that say how many of each there are, with a line on what
  elements are for
- Appearance shows ready looks, all parts and background and icons as tiles instead of rows
- Adding a page with + makes it at once and opens it, without a choice in between that only ever had
  one option
- Dock and Panel settings start with their look in small and large cards: what is in it comes first
  (with how many elements and widgets), then when the Dock shows, then the look. Elements are no
  longer hidden under the look
- A folder says right under its name whether it sits in the Dock and in the Panel, and a switch puts
  it there or takes it out; its content has a heading of its own
- Welcome tour: a new step explains elements (apps, folders, places, links, contacts, action
  buttons) and where they go
- New: the Panel can hold widgets, looking like the ones in a folder: clock, weather, music, notes or
  an Android widget. The Panel grows with them and scrolls when it is full; while a finger is on a
  widget the Panel holds still, so lists inside the widget scroll on their own. Add and edit them
  under Home > Layout > Panel > Content
- Widgets in a folder and in the Panel can sit between the rows of apps, not only on top: the arrows
  move a widget past its neighbours and past whole rows
- Adding an element to the Dock or the Panel shows tiles instead of a list, with New folder among
  them: it asks for a name and opens the new folder right away to fill it
- A new page beside Home starts empty instead of with copies of Home's widgets; it takes Home's
  background, and Home's Dock and Panel come along
- Every page beside Home can leave out the Dock or the Panel on its own (its settings, Dock and Panel)
- The page in small in the settings has the phone's real proportions, and its rows are stretched like
  on the phone, so a full page no longer looks as if a row were free

## 0.13.6

- New: an app can be hidden from the App grid on its own, next to App list and Text search
- Fixed: apps hidden from the App list were also missing from every app choice in the settings
  (clock actions, gestures, Dock, folders, element boxes and the like); there they show again

## 0.13.5

- Element-Boxes have their corner setting in their editor again
- Menus have corners of their own, on their look page under Appearance > Menus
- Corners of all parts lists every part with corners, with clear names and where it sits: now also
  the arrows in widgets, the strip over the keyboard and the menus. Search fields (all) no longer
  changes the general roundness of everything else
- Colors of all parts also lists the arrows in widgets and the menus
- An app's own icon size counts in the Dock too, but only smaller, never bigger than its place; the
  app page says so
- Welcome tour built anew: the welcome is a full screen in the launcher's blue with softly drifting
  light, the logo coming in and what Freiraum stands for. The look comes first: Design, Wallpaper
  and Shape share one phone on top that shows the home screen with the choice right away, so every
  tap visibly changes something. The progress is a slim bar of steps
- The look pages of the App list's search button, A-Z rail and search field and of the App grid's
  search field have their fine corner setting again; the two search fields have corners of their own
- Corners of all parts: in the small App list the search button is the round button at the bottom
  and the field on top counts as a search field; Search fields sets every search field at once
- An app's own icon size now also counts in the App list and the Text search

## 0.13.4

- Popup menus dim and blur the screen behind them, so the menu stands out clearly; the gaps between
  the entries are the same everywhere; the menu opens below the app, or above when there is no room
- New: Appearance > Menus sets the color of the popup menus; designs can set it too
- Design effects (glow, relief) also reach the letter circles of the App list, the letter bubble
  while scrubbing and the name bubble of the category rail, and the menus
- Neon and 3D designs updated for this (menu look, effects on letters and menus)
- Welcome tour: 3D Light and 3D Dark among the designs; designs and wallpapers always three side
  by side, more in the next line, and the page fades out at its edges when it scrolls; a note that the Weather widget is included and gets its data from Breezy Weather
  for now, with more sources in the works

## 0.13.3

- New design effect Relief: surfaces stand out from the page with a soft shadow below, a lit edge on
  top and a slight sheen. A design chooses which parts get it; nothing moves, so it costs no power
- New designs to download: 3D Light and 3D Dark, built on the relief
- Popup menus have rounded corners and their entries are separate pieces with a fine gap between
  them, like a group in the settings: the long-press menu of an app, of an entry or widget in a
  folder and of a note, and the menus of the Music and Notes widgets
- Extensions page in the browser: the three shortcuts to Designs, Wallpapers and Widgets sit below
  the blue header as their own row, marked as jumps; the header fits on narrow phones

## 0.13.2

- Welcome tour brought up to date: a new step shows the widgets (Clock, Notes, Music, and Weather
  with what it needs); designs and wallpapers to download open the extensions page in the browser
  instead of GitHub; the settings step mentions Extensions

## 0.13.1

- Info page laid out anew: the launcher's logo, name, version and description together on a card in
  its own blue; No internet, No tracking and No ads as three tiles; a new row What is new; the
  maker with its logo on its own at the end
- Tablets held sideways: the settings come in two parts. The sections (Appearance, Pages, Apps and
  elements, System, Extensions) stay on the left, the chosen page is on the right. A page with
  unsaved changes still asks before a section takes you away
- Tablets: Home's rows keep to the same centered column as the Dock and the Panel instead of
  stretching across the whole screen
- Tablets: every settings page keeps to the centered column, also the app list under Apps, the
  editor pages that open on top, and the Save button
- Tablets: the strip over the keyboard is as wide as the keyboard
- Wallpaper packs are simply called Wallpapers everywhere
- The extensions page in the browser has a new layout: one clearly separated section each for
  Designs, Wallpapers and Widgets, each with its own short how-to

## 0.13.0

- New: Extensions, one page in the settings for everything that can be added: designs, wallpaper
  packs and widgets, with what is there of each. It replaces the three rows on the first settings
  page. Widgets lists what is included (Clock, Notes, Music) and shows whether the Weather widget
  is receiving data
- New: an extensions page in the browser shows every design and wallpaper pack with a preview.
  "Find designs" and "Find wallpaper packs" open it instead of a folder on GitHub
- New: a design opens straight from that page ("Open in Freiraum"), and a downloaded design or
  wallpaper pack file can be opened with Freiraum from a file manager. Either way it is installed
  and its preview shown, ready to apply
- A design or pack that came in from outside says so in its preview, with a reminder to apply it only
  from a source you trust
- New: a long press on an app opens its menu, in the App list, the App grid, the Text search, the
  Dock, the Panel and Element-Boxes: the app's own shortcuts, add to or remove from favorites,
  Customize (name, icon, where it shows), App info and Uninstall. Uninstall hands over to Android,
  which asks before removing anything; for this the launcher now declares the permission to request
  an uninstall
- Settings, one word per thing: Links (no longer also websites and internet addresses), Places (no
  longer also addresses), rows, and Delete for what is gone afterwards (pages, designs, packs)
- Settings: a row that opens another page shows an arrow everywhere; rows that open a choice do not
- Home's settings start with the same two large cards as App list, App grid and Text search
- A page's look has the same three groups on every page: icon and name, background, status bar. On
  Home and the pages beside it the background no longer sits on a page of its own
- Saving is the same within a page: the Text search page applies its text color at once like its
  other settings, and the music widget's cover switch waits for Save like the rest of its editor
- Back arrows in the settings have a spoken name for screen readers
- Text search settings sorted by one rule: Behavior holds what shows and where, Appearance only how
  it looks. The search field's position, the keyboard opening by itself, the rail switch and the
  rail's side sit together under Behavior as Layout; they are gone from the look pages, and the
  rail switch is there only once. The keyboard page is now the strip over the keyboard alone
- Choices between two or three short options are made right in their row (search field top or
  bottom, rail left or right, the App grid's search field); the font opens a short list like the
  color modes, each font shown in its own typeface
- Settings rows show a pressed effect; rows that only say something no longer react to a tap
- Fixed: the first settings page scrolls, so nothing is cut off on small screens or with large text
- Fixed: the arrows between the breadcrumbs at the bottom of the settings were invisible
- Fixed: a search code for a hidden app works regardless of upper and lower case and of a space at
  the end; a code left empty no longer makes the app unfindable
- Fixed: a link with an address that cannot be opened no longer crashes; such addresses are refused
  when the link is made, and a link that fails to open says so
- Weather broadcasts are limited to 1 MB unpacked, so another app cannot crash the launcher with one

## 0.12.6

- Text search opens as one motion with the keyboard: it starts when the keyboard starts and runs on
  the keyboard's curve; field, cards (Favorites too) and rail fade in and come up together instead
  of one after another, and the page no longer zooms, so the strip sits exactly on the keyboard
- Closing the keyboard, the strip stays on it all the way down instead of fading out ahead of it

## 0.12.5

- Text search keyboard motion planned as one: opening, the results and the rail stand where the
  keyboard will end from the first frame and only the keyboard with its strip slides up; closing,
  results and rail ride down with the keyboard frame by frame and the strip fades on the way, so
  nothing comes apart or moves on its own afterwards

## 0.12.4

- Text search: the strip over the keyboard is the keyboard's top edge now, riding up and down with it
  frame by frame instead of waiting in place ahead of it; the results end right on it the whole way,
  no flicker, no jump

## 0.12.3

- Text search: the strip over the keyboard is in place from the first frame, where the keyboard
  will end, and fades in together with the field, cards and rail; the keyboard slides up under it
  instead of the strip pushing in afterwards
- Text search behavior: Web search and AI app open their settings with a tap on their name in the
  table, like Favorites; the separate Web & AI row on top is gone. Search engines and AI apps have a
  page each, with their result card as a preview that stays on top

## 0.12.2

- Text search behavior laid out anew: Web & AI, then the rail switch in its own section, then the
  categories. What Search and Rail do sits in two small cards above the table, not inside it. The
  table is a card of its own with a tinted head and fixed columns divided by vertical and horizontal
  lines; a short how-to sits below it

## 0.12.1

- Text search behavior: the rail switch has its own section above the table, since it turns the
  whole rail off. The table follows the corners table: a short legend on top says what Search and
  Rail do, clear column heads, fine lines between the rows. The quick choices are gone
- Favorites settings have their own page, opened with a tap on the Favorites category in the table
  (or through the settings search)

- Category rail: the magnifier grows the symbols in place, centred on the rail, on a solid round
  ground instead of reaching out sideways half transparent; a little less strong so it stays on
  screen at the edge
- The name bubble and the magnifier ground share one look, by default the result cards' look, and
  have their own look page: Text search > Appearance > Rail bubble

- Going back to automatic looks the same everywhere and says what it does: a color set by hand (text,
  border, accent) shows a small "Automatic" pill right beside its color instead of an extra row. A
  part's whole look shows its state under the pinned preview ("Own look" or "Automatic, matching
  the page") with "Back to automatic" right there. The same on every look page, folders included;
  no more two identical reset rows on one page

- Corners mean the same everywhere now: 100 % is the same radius on every part (never more than
  fully round). Before, widgets, element boxes and the search button counted from their own size, so
  50 % was already fully round there and the same value looked different on each part. What is
  stored is converted once; widgets on the old slight default get the new one
- Widgets and result cards are clearly rounder by default (80 %), in Modern and Neon too; element
  boxes and folders medium (50 %). The widget corner setting uses the whole range again

- Text search look pages: the previews sit on the same light backdrop as on the other pages again
  instead of a black one

## 0.12.0

- Wallpaper packs: the pages beside Home show the same picture as Home instead of getting a picture of
  their own, as they belong together
- Neon Dark and Neon Light: element boxes and folders only softly rounded, so nothing inside is cut
  off; widgets and result cards slightly rounded

- Switching between light and dark with a design that has both versions (Modern, Neon) now switches to
  the other version of that design instead of resetting every surface to plain defaults; with System
  this happens on its own when the phone changes mode
- Cleanup: unused texts and code removed, a German text whose percent sign was read as a placeholder
  fixed, outdated arrow icons replaced; search engine presets follow a language change right away

- Modern Dark and Modern Light reworked down to every part: deep grey (dark) or white (light)
  surfaces, nearly opaque; blue accent borders on search fields, element boxes, folders, the A-Z and
  category rails, the search button and the letter circles; no borders on Dock, Panel, widgets and
  result cards. Dock, Panel, rails, search button and fields fully round; element boxes and folders
  only softly rounded so nothing inside is cut off; widgets and result cards slightly rounded. Result
  cards and the strip over the keyboard are set slightly apart from the surfaces
- Designs can now set widgets apart from element boxes and the corners of each part; widgets and
  element boxes added later take the active design's look instead of a fixed default

- Text search: the category rail is in place the moment the search opens, together with the field
  and cards, instead of building up late while the keyboard comes. It knows how much room the
  keyboard takes (learned the first time and kept up to date, also with the strip on top of the
  keyboard) and only the keyboard slides in below it
- Closing the keyboard: the rail glides calmly into the middle instead of jumping up and down

- Apps & Elements > Apps: a link to Icons on top (icon pack, shape and size for all apps), showing the
  active icon pack

- Corners of all parts: "Apps in folders" did nothing visible and is now "Folders", the corners
  of the opened folder card. They can also be set on the folder look page

- Text search category rail: the symbols are much easier to see. On a dark rail their colors are
  lifted towards white, and categories without results are only slightly faint instead of nearly
  invisible
- The Text search rail's corners are its own too, no longer the A-Z rail's (kept as they were)
- App grid search field and the Text search parts use the same look page with the preview pinned
  on top and shown on the page's real light or dark tone

- App list looks: A-Z rail, search button, letter circles and search field each get one page with a
  live preview that stays on top while scrolling. The preview sits on a backdrop as light or dark
  as the App list page really is, and "automatic" colors show as they will turn out there
- Search button, App list search field and the Text search category rail no longer follow the A-Z
  rail: each has its own look, or the automatic one until set. What they showed so far is kept
- Every look page (Dock, Panel, folders, Text search parts) keeps its preview in view while scrolling

- Text search category rail: dragging along it works like a magnifier. The symbol under the thumb and
  its neighbours grow, light up and lean towards the results, a ring in the category color follows
  the finger, and a soft tick marks each new category. The bubble now sits above the thumb and names
  the category next to its symbol

- Closing a folder is the opening backwards: it shrinks back towards where it was tapped while it
  fades, and the darkened, blurred home screen behind it clears at the same pace instead of
  snapping back

- Folders have fixed places now, like the Dock: every empty cell in the folder editor shows a +
  that adds something exactly there, so apps can sit with gaps in between to make your own pattern.
  Moving an app steps through the cells, empty ones too; removing one leaves its cell empty. When
  all cells are taken, a further row offers more. Existing folders keep their order
- Text search behavior: the states under each category show in full again (on two lines if needed)

- Text search behavior rebuilt: the categories as a table with two columns, Search (results with
  every query) and Rail (a place in the rail). Together they give four clear states, shown under
  each name: always there, results only without a rail place, on demand (results only after a tap
  in the rail) and off. The X and the separate Removed list are gone; off categories keep their
  place
- Quick choices above the table: everything on, apps first with the rest on demand, all on demand;
  the rail itself can be switched off right there, which greys out the Rail column
- Categories come right after Web & AI, the favorites below

- Web & AI: a symbol can also come from an installed icon pack (tap the symbol, then From icon pack);
  AI apps show their icon from the active icon pack on their own, like every other app
- Category symbols: the choice is always a full 6 x 6 grid (four new symbols: calendar, plane,
  fitness, games), and the category's own symbol no longer shows twice

## 0.11.2

- Text search: several search engines and several AI apps. Each still gets one result card: the
  first runs with a tap, the others sit below it as chips to pick instead
- New settings page Text search > Behavior > Web & AI: engines and AI apps in a list to drag into
  order, ready-made engines (DuckDuckGo, Startpage, Google, Brave, Ecosia, Bing, Qwant, Wikipedia)
  or your own with name and address, and a live preview of both cards
- Every engine and AI app can get a picture of your own as its symbol (tap the symbol); without one,
  engines show their initial on their color and AI apps their app icon. Backups take the pictures
  along
- The earlier single engine, own search address and AI app carry over

- Text search categories get their own symbol: tap a category in the behavior settings to pick one
  of 32 symbols and its color, with a large preview; the rail and the result cards show it
- Text search behavior: long category names stay on one line and slide sideways to be read in full

- Text search: with the keyboard up, the category rail reaches from the field to the keyboard with
  the same gap at both ends, its top level with the first result card; with the keyboard down it
  sits in the middle as before
- Text search: tapping a picked category again shows all categories again (the rail kept an old
  state and did not notice the category was picked)

- Folders rebuilt in the settings: all folders as tiles with their icon and what is inside, a tile
  to make a new one, and the look of all folders above
- Making a folder shows it while picking: the name and the picked apps in a small folder card, the
  apps to pick as an icon grid with a tick; afterwards it opens straight away to arrange it
- Arranging a folder happens on the folder itself, live: its icon and name side by side, the folder
  as it opens with widgets at their height and the real apps in their rows. Tap a part to change it
  right below (height, position, all settings, remove), two large buttons add an app or element or a
  widget, and each row shows as a line of boxes with - and +

## 0.11.1

- Page previews in the settings are true to scale: every row at its real height and gap, element
  boxes and the Dock with their real app icons, Freiraum widgets with their symbol (the clock shows
  a time), Android widgets with their app icon and name
- Text search, App list and App grid open with a short introduction and two large cards,
  Appearance (how it looks) and Behavior (what it does), each listing what is inside
- Text search, Behavior: the categories stay on one line each
- Tips moved back to System

- Folder settings: widgets and apps are two clearly named parts, Widgets at the top and Apps and
  elements below, each with a short explanation. Every widget is a card with a block as tall as the
  widget, its height with - and + right there, moving and removing; a tap opens all its settings.
  A widget can always be made smaller again, even when the folder is full

- Text search: the field starts white and round like the App grid's, and reaches from the cards'
  edge to the rail's edge; the category rail starts with the look of the A-Z rail and sits as far
  from the cards as from the screen edge. Rail and field are set apart from each other
- Text search: tapping a category no longer leaves the search narrowed to it after typing on or
  scrolling, so contacts, addresses and the rest show again
- Fixed a crash on start in the debug build (the home screen had grown too large to load)

## 0.11.0

### Text search
- Rebuilt: only the search field stays, at the top or on the keyboard; the box with the category
  row is gone
- The categories run down a rail beside the results, left or right, always above the keyboard.
  Tapping one jumps to its results and greys out the others until you scroll; dragging along the
  rail runs through the categories like the A-Z rail, with a bubble
- The category rail has its own page with its own look (fill, border, corners), showing it and its
  edge; until changed it looks like the search field
- New category Favorites: picked by hand, the most opened apps, or both. They show as soon as the
  search opens while Favorites is switched on in the categories, otherwise via the star in the rail.
  A long press on an app in the search adds or removes it. Launch counts stay on the phone
- The keyboard opens with the search again for everyone (it can still be switched off and hidden)
- Opening the search is one smooth motion: a gentle zoom, the background fades in, the field slides
  in (from the top, or from below with the keyboard), the rail from its edge and the cards one after
  another, while the keyboard comes up at the same time and everything follows it frame by frame.
  Closing takes the keyboard along right away. Without animations everything is there at once

### Settings
- Dock, Panel, folders, a single folder, search field, category rail and search results each have
  one page for their look instead of separate Fill and Border pages: a live preview on top, then
  fill, text color, opacity, border and corners, saved together; their other options sit right
  under the preview
- New page Appearance → Colors of all parts: the small screens in the real colors, a color set for
  everything (Light, Dark, Glass, Accent) and a table to give each part its own look
- Corners of all parts: exactly three screens fit side by side; the category rail is a part of its own
- Icons page redesigned: real apps as a live preview of shape, size and icon pack, the shape as
  picture tiles, icon packs as cards with three of their own icons
- App list and App grid appearance pages start with a miniature to tap, like Text search
- Status bar page: every page and folders as a small screen, tap one to switch it
- The same words everywhere: Appearance, element box, icon pack, A-Z rail, and Edge for left or right
- The path bar at the bottom shows names on every page, never a raw path with slashes

### Also
- App grid: scroll up and down or swipe pages sideways, with as many rows as fit or 3 to 8, and
  optional page dots
- Folder widgets: long press one in an open folder to edit or remove it; folder settings have a
  remove button per widget, with a question
- Welcome tour: the gestures can be set right there; design and wallpaper tiles fit three side by side
- Backups hold the whole launcher to move it or set it up again: besides the look, pages and
  personal things also the installed designs (with your saved own look) and wallpaper packs
- Designs: the category rail is a part of its own, the old search bar box is gone
  (Neon Light 1.5, Neon Dark 1.3)

## 0.10.2

- Corners of all parts: changes only apply with Save, and leaving with unsaved changes asks first
- The charging animation moved to Appearance → Animations, as its own group below the animations

## 0.10.1

- Appearance now holds everything about look and motion: color modes (launcher, and settings with
  the welcome tour) side by side, accent, font, background and icons, status bar and portrait lock,
  animations and the charging animation; System keeps permissions, language, default apps, tips
  and backup
- Icons moved back from Apps & elements to Appearance
- The paging buttons look is reached from each widget that uses buttons, no longer from Appearance
- Switching the launcher color mode no longer touches backgrounds; only the plain default color
  swaps between matte black and chalk white
- Designs: Back to my design is now Remove design, with a clearer explanation
- Welcome tour: designs and wallpaper packs side by side to swipe through; a design is always
  chosen (no more None), Modern in the tour mode to begin with
- Welcome tour: hint that your own pictures can be picked any time later
- Welcome tour, shape: five small screens (Home, Panel, App list, Text search, Folder) show every
  part with its corners live; one choice for all, and below it a table with each part on its own:
  Dock, Panel, widgets, element boxes, apps in folders, search button, A-Z rail, search bars and
  search results. It starts from what the design brought
- The App list search button and the A-Z rail have corners of their own now
- Welcome tour: after setting Freiraum as default launcher you are back at the step you left
- Appearance: Designs and Wallpaper packs at the top as a shortcut, a new page Corners of all parts
  (the same screens and table as in the welcome tour), and the tips switch moved here
- App list: the letter bubble stays a perfect circle when pulled
- Design effects: the glowing border now also reaches the App list search button and the A-Z rail,
  and designs can let surfaces glow softly from their border (surfaceGlow); Neon Light and Neon
  Dark use it

## 0.10.0

- Settings rebuilt: "Design" is now "Appearance" (launcher color mode, accent, font, background,
  paging buttons in widgets); "Elements" is now "Apps & elements" and holds the icons too
- System has a new Display group: status bar and animations each open their own page with a short
  summary in the list, portrait lock, and a color mode just for the settings and the welcome tour
- Language moved to System
- Hiding the status bar everywhere still asks first, showing it again no longer does
- No more general corner setting; widget corners go up to 50% with a hint about the content
- Exporting a backup asks you to confirm it holds personal data; exporting a design explains it
  holds only the look and leaves out all pictures
- App list: the A-Z bubble no longer draws a line to the letter rail
- New: Wallpaper packs under Extensions. A pack brings a picture for Home, App list, Text search,
  App grid, further pages and the lock screen; "Without pictures" gives matte black or chalk white.
  Modern Light and Modern Dark are the first packs
- Designs no longer carry pictures, so any design goes with any wallpaper pack; Modern Light and
  Modern Dark come with the app, Neon Light and the new Neon Dark are downloads
- No more wallpapers inside the app (it got about 600 KB smaller); a fresh install starts plain
- Plain light background is now chalk white instead of pure white
- Switching light/dark keeps your pictures and recolors only plain backgrounds
- New welcome tour: logo, language behind a flag, a light/dark switch for the tour and settings,
  and Quick setup (everything recommended at once) or Set up myself
- Set up myself goes through gestures and settings, then lets you choose a design, a wallpaper pack
  (or none) and a shape: like the design, Round, Soft or Square, optionally part by part (Dock,
  widgets, search button, Text search, folders); widgets always stay a little less round
- The lock screen step only shows when the chosen wallpaper pack has a picture for it
- Swipe or paging buttons is now chosen per widget (weather, notes) in the widget's own settings, on
  pages and in folders; Appearance keeps only the look of the buttons. If you had buttons switched
  on, every widget keeps them
- Gesture ripples are now a drop on water: from Android 13 the page underneath bends in two or three
  spreading crests that fade out (two drops for a double tap, a wide slow one for a long press);
  older phones get soft double rings that thin out as they spread

## 0.9.2

- Settings are grouped into Basics (Design, Pages, Elements, System) and Extensions (Designs, and
  Plugins as a preview of what's coming); Designs also turn up in the settings search
- Widgets in folders can be set up as fully as widgets on pages: size, fill, border, text color,
  corners, music sources and all clock options including its tap actions
- Applying a design no longer makes widgets fully round; going back to your own look restores each
  widget's corners (or Freiraum's widget default for older saved looks)
- Neon Light: a border line under the Text search bar, and no more checkered grid over the wallpapers
- Designs: every installed design has its own remove button, with a confirmation
- Animations setting built like the status bar one: one switch for all animations, below it each
  animation on its own; the in-between level Subtle is gone

## 0.9.1

- App list: the letter bubble of the A-Z index can be pulled into the list like a spring - the
  further, the harder - glides after the finger and bounces back when let go
- Designs keep Freiraum's corner rule (widgets only slightly rounded, everything else by the general
  roundness) instead of one value for all
- The Neon design is now Neon Light: light, with its own wallpapers and dark text and icons

## 0.9.0

- Designs: ready-made looks with colors, borders, wallpapers and effects, under Design, Designs.
  Download a .freiraum-design file in the browser and add it; preview, apply, remove, go back to
  your own look, or save your current look as a design. Pages, apps and folders stay untouched
- First design: Neon, dark with glowing borders, a fine grid and soft light spots; the glow can be
  still, run once when shown, or keep running round
- Ripples on the home screen: a ring for a tap, two for a double tap, a soft wave for a long press
- Every animation can be switched on or off on its own under Design, Animations
- If Android's Remove animations is on, the Animations setting says so and links to it
- New animations: apps open by zooming out of the tapped icon; app list, App grid, Text search and
  folders grow out of where you tapped and shrink back; pages sink back a little while swiping;
  settings pages glide in and out; on Android 14+ the back swipe shrinks the screen with your finger.
  Choose Full, Subtle or Off under Design, Animations; Android's Remove animations turns them off

## 0.8.0

- New short welcome walkthrough on first start: what Freiraum is, its gestures, where the settings
  are, the permissions and the lock screen wallpaper; skippable at any point
- Weather widget: always exactly six whole hours and three whole days side by side, no cut-off tile
  at the edge, and swiping snaps to whole tiles
- Widgets with several pages (weather hours and days, notes) can be moved with buttons instead of
  swiping, which avoids clashes with swiping between pages. The buttons have their own symbol
  (chevron, triangle, arrow), fill, border, corners and opacity; set it under Design, Paging in widgets

## 0.7.0

- Tablets (beta, still experimental): Text search, settings, app list, Dock and Panel stay at a
  comfortable width in the middle instead of stretching across the screen, and the App grid adds
  columns on wide screens; the settings show a note that tablet support is in beta
- The Home button now also leaves the launcher's own settings and returns to the home screen
- New setting under System: lock the launcher to portrait so it doesn't turn with the device

## 0.6.0

- New installs start with a finished look: bundled wallpapers for Home, app list and Text search,
  light theme, rounded font, swipe up for the app list, double tap for Text search, long press for
  the App grid, and a matching search and app list design
- On first start, Freiraum offers to put a matching wallpaper on the lock screen
- The language setting shows only the chosen language; tap it to pick another
- The endless carousel setting notes that it can make swiping between pages less smooth
- Folders no longer scroll or get cut off: they grow up to nearly the whole screen, and widgets
  inside a folder can be scrolled
- A widget in a folder can only be made as tall as still fits on the screen
- The widget height sheet in folders keeps its Save button reachable with tall widgets

## 0.5.0

- Text search: the search field has the new look of the App grid's field; the Home button and the
  lines in the search bar are gone (back gesture closes the search)
- Text search: the search bar can sit at the bottom, right on the keyboard, with the categories and
  the keyboard strip above the field
- Text search: the category symbols in the search bar can be hidden
- Text search: the search field can float on its own, without the box around it, at the top or bottom
- The search field's fill, border and corners can be customized in Text search, in the app list (own search) and in the App grid
- Search categories can be removed entirely, so they are neither searched nor shown in the search bar; removed ones can be added back
- The search bar's category symbols always fit side by side across the whole bar, without scrolling

## 0.4.0

- New utility page "App grid": all apps in a grid (3 to 6 columns, icon size, app names on or off),
  with a search field at the bottom, top or off that filters the grid or opens Text search; chosen
  folders can be shown together at the top or sorted in among the apps. Opened by a gesture, an
  action button or a dock slot, like the other pages
- App names under icons are sharp now, without the blurred shadow
- New default page colors: Text search is a deep green, Home is brown
- App list: the search button can open its own app search right in the list instead of Text search
- Search categories can be reordered smoothly again; Folders no longer jumps back behind Apps
- The eyedropper button in color pickers is centered above "Reset to default"

## 0.3.0

- Text search:
  - Many more system settings (e.g. airplane mode, hotspot, notifications, dark theme, keyboard),
    found by what you look for ("brightness" finds Display); only those your phone offers are shown
  - New category "Freiraum settings" to jump straight into the launcher's own settings; it can be
    switched off like every other category. It replaces the separate e-mail command
  - Contacts are found from the start of a word of their name, by phone number in any format, and
    by their e-mail address, which they can now be e-mailed at
  - Shortcuts now cover every installed app's own shortcuts, not only pinned ones, with the app's name
  - Links are also found by their web address
  - Every category matches several words in any order (e.g. "klee 23") and ignores accents, umlauts
    and ß ("uber" finds "Über")
  - Places are found from the start of each word of their name or address
  - The search bar sits closer to the front camera (as much space below it as above), leaving more
    room for results; the lines above and below the field can each be switched off

## 0.2.0

First public release.
