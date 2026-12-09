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
| [Minimalism Light](minimal-light/design.json) | Calm and plain: no surfaces, only thin lines, a slate accent |
| [Minimalism Dark](minimal-dark/design.json) | The same on dark, with a white line above the Dock |
| [Neon Light](neon-light/design.json) | Light, with glowing borders in green, blue, violet and pink and soft light spots |
| [Neon Dark](neon-dark/design.json) | The same glow on matte black |
| [3D Light](3d-light/design.json) | Light surfaces that stand out from the page: a soft shadow below, a lit edge on top |
| [3D Dark](3d-dark/design.json) | The same relief in dark gray |

A design is a starting point. Every part can then pick its own effect (None, 3D, Glowing border
or both) in its look settings.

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
| `cornerRadiusPercent` | Roundness of everything except widgets, 0 (square) to 100 (fully round) |
| `widgetCornerRadiusPercent` | Roundness of widgets (Freiraum's default is 10) |
| `box`, `dock`, `panel` | Look of widgets and element boxes, the Dock, the Panel |
| `elements` | Look of single parts: `search_bar`, `search_field`, `search_results`, `search_appearance`, `folder_card`, `app_list_search_button`, `app_list_search_field`, `search_alphabet_rail`, `search_header_letter`, `app_grid_search_bar`, `widget_arrow` |
| `keyboardCapColor` | The keyboard bezel |
| `categoryColors` | List of colors for categories without their own color, given out in their order |
| `effects` | See below |

A look (`box`, `dock`, … ) is `{"style": "COLOR" or "NONE", "fill": "#…", "fill2": "#…", "fillMode": "SOLID" or "GRADIENT", "opacity": 0–1, "border": true/false, "borderColor": "#…", "borderWidth": 0.5–6, "contentColor": "#…", "effect": "DESIGN", "NONE", "DEPTH", "GLOW" or "BOTH", "depth": 0.1–1, "glowColor": "#…", "glowMotion": "STILL", "ONCE" or "SLOW"}`. Without `effect`, the part does what `effects` below gives its kind.

`effects`:

| Field | Meaning |
|---|---|
| `glowBorder` | Glowing border around surfaces |
| `glowColors`, `baseColor` | Colors of the glowing stretch, and of the rest of the border |
| `motion`, `speedSeconds` | `STILL`, `ONCE` (one turn when shown) or `SLOW` (keeps running round) |
| `glowStrength` | 0–1 |
| `surfaceGlow` | 0–1, soft light from the border into the surface itself |
| `targets` | Where it glows: `dock`, `panel`, `search`, `folders`, `cards`, `widgets` (also element boxes), `buttons` (also category chips), `rail`, `menus` |
| `depth`, `depthTargets` | 3D relief, 0–1, and where: the same names as `targets` |
| `grid`, `gridColor`, `gridSpacing` | Fine grid over the backgrounds |
| `blobs`, `blobColors`, `blobStrength` | Soft colored light spots over the backgrounds |

Older design files may still name `backgrounds` and pictures; Freiraum ignores them.
