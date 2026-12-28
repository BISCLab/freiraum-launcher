# Freiraum Launcher

A calm Android home screen that you arrange exactly the way you want. No internet permission, no
tracking, no proprietary libraries. Nothing leaves your phone.

<p>
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.jpg" width="180" alt="Screenshot 1"> <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.jpg" width="180" alt="Screenshot 2"> <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.jpg" width="180" alt="Screenshot 3"> <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.jpg" width="180" alt="Screenshot 4"> <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5.jpg" width="180" alt="Screenshot 5"> <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/6.jpg" width="180" alt="Screenshot 6"> <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/7.jpg" width="180" alt="Screenshot 7"> <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/8.jpg" width="180" alt="Screenshot 8">
</p>

## Features

### Pages
- A home page plus as many pages as you like, laid out as a cross around it (left, right, above and
  below), each with its own background; optionally endless in both directions
- Gestures per page: a picture of the page shows where each swipe leads; split it into areas for
  each swipe direction, each with its own job
- Panorama: one wide picture across all start pages that moves along while you swipe
- Pages are built from rows: element boxes and widgets on a tidy row grid
- Every page has its own Dock at the bottom and its own pull-down Panel at the top, each switched
  on or off; the Dock shows elements, a search field, a widget or empty room
- Search function reachable from every page, each starting point can look only for some kinds (for example apps)
- App list and App grid: one app collection in two views; a Categories page that can set itself up

### Elements
Everything you can tap is an element: set it up once, then place it anywhere (Dock, Panel, element
boxes, folders, categories).
- Apps, folders, places, links, contacts, shortcuts and quick actions
- "Add to …" in each element's settings puts it on a page, into a folder or into a category, and
  "Where it is" lists every place it is in
- A default browser and maps app for all links, places and the web and map search; the web search,
  the map search and each link or place can still have their own
- "Add to home screen" from other apps, for example a website from the browser
- **Categories**: sort apps and other elements, one app can be in several
  - ready-made from what Android knows about an app (games, music, photos and more)
  - smart categories that fill themselves: newly installed, not used in a while, used often,
    without category, or your own rule (name contains, kind by Android, work and private apps)
  - their own page, one category at a time with a floating bar of symbols beside or under it, slide along it and the cards glide along, as a grid or, with the bar at a side, as a list; in the search function; a widget with chips to switch
  - folders can follow a category and fill themselves

### Widgets
- Clock, notes, music, weather, categories and empty space, plus regular Android widgets
- Widgets with several pages switch by swiping or with paging buttons
- Widgets from other apps, drawn in Freiraum's look: apps send plain text, see [WIDGETS.md](WIDGETS.md)
- Weather comes from a weather app that provides it (Breezy Weather via Gadgetbridge); Freiraum
  itself never goes online

### App list, App grid and search
- Alphabetical App list with a fast A–Z rail; App grid whose search field opens the search function
- App rows in the App list, search and Categories page start with the icon, two letters or nothing, with dividers if you like
- Search function across apps, favorites, folders, contacts, system and launcher settings, shortcuts,
  links, places and categories, with calculator, unit converter, web, maps and AI app commands
- Rename apps, hide them from the list or search, or reveal them only with a search code
- Work profile and private space apps in their own section

### Look and feel
- Light and dark mode, accent color, corner shapes and icon packs
- App icons: shape, border, 3D and one-color icons (Android 13+) in the system's colors or your
  own; notification dots with the number in them and in a color of their own
- Fill (color or gradient), border, text color, corners and effect for every part, set right at
  that part, with live previews
- Every search field the same size and in the same spot, in a search bar from edge to edge that
  can be switched off; look per place
- **Effects**: 3D and a glowing border, alone or together, chosen per
  part, with or without a design; 3D as relief, soft (soft UI) or pressed in; the glow in its own
  color or the accent, still, once or circling
- **Designs**: Modern light and dark come with the app; Minimalism, Neon, 3D, Neumorphism and more
  to download or from any other source, see [designs](designs/README.md); a design can bring a page
  color and the look of the icons; when applying, you choose what to take over: colors, shapes,
  effects
- **Wallpapers**: a picture for every page and the lock screen, to download or from any other
  source, see [wallpapers](wallpaper-packs/README.md)
- Keyboard strip: a strip over the keyboard in a color of your choice
- Charging animation
- Seven gestures (swipe, double tap, long press, two fingers up and down, pinch), each assignable

### Accessibility and privacy
- Accessibility mode: solid elements with strong borders, larger icons and text, no motion effects
- Pages and lists can be arranged without dragging, also with TalkBack
- Found a bug? Info > Report a bug opens the issues and copies your device info; after a crash, a crash log stays on the phone to copy
- Settings lock: the settings open only after your screen lock (fingerprint, face, PIN, pattern or
  password)
- Keyboard does not learn: asks the keyboard not to remember what you type into searches
- Backup: export and import everything as one file

### Tablets
Held sideways, pages show their rows in two columns, and the App list and search use the extra width.

Languages: English, German.

## Permissions

All optional ones are asked for only when you use the feature.

| Permission | Why |
|---|---|
| `READ_CONTACTS` (optional) | Find and place contacts |
| Notification access (optional) | Control music in the music widget, and notification dots on app icons; only which apps have notifications and how many is seen, never their content |
| `EXPAND_STATUS_BAR` | Gestures that open the notifications or quick settings |
| `SET_WALLPAPER` | Put a wallpaper's picture on the lock screen, only when you ask for it |
| `REQUEST_DELETE_PACKAGES` | Uninstall an app from its menu; Android asks you to confirm |
| `ACCESS_HIDDEN_PROFILES` | Show the apps of your private space (Android 15+) |
| `USE_BIOMETRIC` | Unlock the settings with your fingerprint or face |

There is no `INTERNET` permission. Anything online (web search, maps, weather) is handed to another
app.

## Download

Get the APK from the [releases page](https://github.com/BISCLab/freiraum-launcher/releases).
Wallpapers are on the [designs and wallpapers page](https://bisclab.github.io/freiraum-launcher/).
F-Droid is coming soon.

## Inspired by

Discreet Launcher · Grace Launcher · Kvaesitso · Victoria Launcher

Thanks to the open-source launcher community. Icon packs shown in the screenshots: Arcticons Day &
Night and Dollphone.

## License

Freiraum Launcher is licensed under the [GNU General Public License v3.0 or later](LICENSE).
Bundled fonts are under the SIL Open Font License 1.1, see
[THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md).

---

<p align="center">
<img src="visuals/bisc_logo_offiziell.svg" height="64" alt="BISC Lab logo"><br>
<b>BISC Lab</b>
</p>
