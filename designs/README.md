# Freiraum designs

A design changes only the look of Freiraum Launcher: colors, borders, corners and effects. Pages,
apps, folders, notes and backgrounds stay as they are. Backgrounds come with
[wallpapers](../wallpaper-packs/README.md), so any design goes with any pack. A design holds
no personal data and no pictures, so it is safe to share.

## Designs in Freiraum

Modern Light and Modern Dark are Freiraum's own look and come with the app. Every folder here is a
design to download from the [designs and wallpapers page](https://bisclab.github.io/freiraum-launcher/#designs).

| Design | Look |
|---|---|
| Modern Light, Modern Dark | Freiraum's own look, light or dark, in the app |
| [Minimalism Light](minimal-light/design.json) | Calm and plain: no surfaces, only thin lines, a slate accent, icons as a symbol in a thin circle |
| [Minimalism Dark](minimal-dark/design.json) | The same on dark, with a white line above the Dock |
| [Neon Light](neon-light/design.json) | Light, with glowing borders in green, blue, violet and pink and soft light spots, a green line around each icon |
| [Neon Dark](neon-dark/design.json) | The same glow on matte black |
| [3D Light](3d-light/design.json) | Light surfaces that stand out from the page: a soft shadow below, a lit edge on top. Icons in the same relief, search fields pressed in |
| [3D Dark](3d-dark/design.json) | The same relief in dark gray |
| [Neumorphism Light](neumorph-light/design.json) | Soft UI: everything in the page color, raised by soft shadows, search fields pressed in, round one-color icons |
| [Neumorphism Dark](neumorph-dark/design.json) | The same soft shapes in dark gray |
| [Glass Light](glass-light/design.json) | Frosted glass: milky surfaces that blur the background behind them, a bright fine edge, dark text. The search in sections |
| [Glass Dark](glass-dark/design.json) | Dark frosted glass over the blurred background, a fine light edge and white text. The search in sections |

A design is a starting point. Every part can then pick its own effect (None, 3D, Glowing border
or both) and its 3D style (Relief, Soft or Pressed) in its look settings.

## Share a design

A design made by someone else comes as a `.freiraum-design` file. Tap it in the Files app and
choose Freiraum, or in Freiraum: Settings → Appearance → Designs → Add from file. Freiraum shows a preview
first and applies nothing by itself.

## Make your own

The easiest start: Settings → Appearance → Designs → Save current look as design. That writes a
`.freiraum-design` file with your current colors, borders and corners.

A design file is a ZIP with `design.json` at the top level. The designs that come with the app
live in `app/src/main/assets/designs/` as plain `<id>.json`.

`design.json` (format 1), all fields optional except `format` and `id`:

| Field | Meaning |
|---|---|
| `id`, `name`, `name_de`, `author`, `version` | Identity |
| `theme` | `LIGHT` or `DARK` |
| `accent` | Accent color, `#AARRGGBB` |
| `font` | `SYSTEM`, `SERIF`, `MONOSPACE` or `ROUNDED` |
| `pageColor` | One color for every page and the search, shown in place of the own backgrounds (they are kept and come back with one tap) |
| `cornerRadiusPercent` | Roundness of everything except widgets, 0 (square) to 100 (fully round) |
| `widgetCornerRadiusPercent` | Roundness of widgets (Freiraum's default is 10) |
| `box`, `widget`, `dock`, `panel` | Look of element boxes, widgets, the Dock, the Panel |
| `elements` | Look of single parts: `search_appearance`, `search_field`, `search_category_rail`, `search_results`, `folder_card`, `app_list_search_button`, `app_list_search_field`, `search_alphabet_rail`, `search_header_letter`, `app_grid_search_bar`, `widget_arrow`, `search_rail_bubble`, `app_menu`, `categories_field`, `categories_chip`, `categories_card`, `app_list_scroll_bubble`, `base_look`, `dock_search_field`, `search_search_panel`, `app_grid_search_panel`, `dock_search_panel` |
| `tiles` | Look of the tiles of `website` (links), `place`, `action` (quick actions), `folder` and `category`, for every one without a look of its own: `{"surface": "AUTO", "COLOR" or "NONE", "surfaceColor": "#…", "surfaceColor2": "#…", "gradientDirection": "TOP_TO_BOTTOM" or "LEFT_TO_RIGHT", "surfaceAlpha": 0–1, "symbolColor": "#…", "border": true/false, "borderColor": "#…", "borderWidth": 0.5–6, "cornerPercent": 0–100}`. Without `cornerPercent` the corners follow the app icons |
| `searchResults` | `SECTIONS`: search results as sections, a heading over each kind, apps in a box, the rest as rows with fine lines between; left out: each kind in its own card |
| `keyboardCapColor` | The keyboard bezel |
| `categoryColors` | List of colors for categories without their own color, given out in their order |
| `icons` | Look of the app icons, see below |
| `effects` | See below |

A look (`box`, `dock`, … ) is `{"style": "COLOR" or "NONE", "fill": "#…", "fill2": "#…", "fillMode": "SOLID" or "GRADIENT", "opacity": 0–1, "border": true/false, "borderColor": "#…", "borderWidth": 0.5–6, "contentColor": "#…", "effect": "DESIGN", "NONE", "DEPTH", "GLOW" or "BOTH", "depth": 0.1–1, "depthStyle": "RELIEF", "SOFT" or "PRESSED", "glowColor": "#…", "glowMotion": "STILL", "ONCE" or "SLOW", "frost": 0–1}`. Without `effect`, the part does what `effects` below gives its kind.

`effects`:

| Field | Meaning |
|---|---|
| `glowBorder` | Glowing border around surfaces |
| `glowColors`, `baseColor` | Colors of the glowing stretch, and of the rest of the border |
| `motion`, `speedSeconds` | `STILL`, `ONCE` (one turn when shown) or `SLOW` (keeps running round) |
| `glowStrength` | 0–1 |
| `surfaceGlow` | 0–1, soft light from the border into the surface itself |
| `targets` | Where it glows: `dock`, `panel`, `search`, `folders`, `cards`, `widgets` (also element boxes), `buttons` (also category chips), `rail`, `menus` |
| `depth`, `depthTargets` | 3D, 0–1, and where: the same names as `targets` |
| `depthStyle` | `RELIEF` (shadow below, lit edge on top), `SOFT` (a dark and a light shadow, for surfaces in the page color) or `PRESSED` (pressed into the page) |
| `frost`, `frostTargets` | Frosted glass, 0–1: the background shows blurred through surfaces with a see-through fill (Android 12 and newer), and where: the same names as `targets` |
| `grid`, `gridColor`, `gridSpacing` | Fine grid over the backgrounds |
| `blobs`, `blobColors`, `blobStrength` | Soft colored light spots over the backgrounds |

`icons`:

| Field | Meaning |
|---|---|
| `shape`, `cornerPercent` | `CIRCLE`, `SQUIRCLE`, `ROUNDED_SQUARE`, `SQUARE`, `TEARDROP` or `LEAF`, and the roundness for `ROUNDED_SQUARE` |
| `fillSmall` | Puts small icons on a surface that fills the shape |
| `border`, `borderWidth`, `borderColor` | A line around each icon |
| `effect`, `depth`, `depthStyle` | 3D around the icons, 0–1, in the same styles as above |
| `monochrome` | One-color icons (Android 13 and later) |
| `monoSymbol`, `monoSurface` | Their own colors instead of the system's |
| `dotColor` | Color of the notification dots |

A design without `icons` leaves the icons as they are.

Older design files may still name `backgrounds` and pictures; Freiraum ignores them.
