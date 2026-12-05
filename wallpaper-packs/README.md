# Freiraum wallpapers and themes

A wallpaper brings a background picture for each page of Freiraum Launcher. Wallpapers go with
every design. A theme is a wallpaper that also brings a matching design, for example for a season.

## Install a wallpaper

The packs in this folder come with the app: Settings → Appearance → Wallpapers and themes.

1. Open the [designs and wallpapers page](https://bisclab.github.io/freiraum-launcher/#wallpaper) on your phone
   and download a wallpaper.
2. Tap the downloaded file in the Files app and choose Freiraum. Or in Freiraum: Settings →
   Wallpapers and themes → Add wallpaper, and pick the file.
3. Tap the wallpaper to see its pictures, then Apply. It can also set the lock screen. A theme
   offers to apply its design too.

"Without pictures" gives every page a plain background instead: matte black in dark mode, chalk
white in light mode.

## Packs

| Pack | Pictures |
|---|---|
| [Modern Light](modern-light/pack.json) | Home, App list, Text search, App grid, lock screen and 5 more pages |
| [Modern Dark](modern-dark/pack.json) | The same, dark |

## Make your own

A pack file is a ZIP with `pack.json` and the pictures (png, jpg or webp) side by side:

```json
{
  "format": 1,
  "id": "my-pack",
  "name": "My pack",
  "name_de": "Mein Pack",
  "author": "You",
  "version": "1.0",
  "dark": false,
  "wallpapers": { "home": "home.webp", "appList": "applist.webp", "search": "search.webp",
                  "appGrid": "appgrid.webp", "lock": "lock.webp" },
  "extras": ["extra_1.webp", "extra_2.webp"]
}
```

Every picture is optional. Pages without their own picture show the Home picture. `extras` go onto
further pages in their order.

For a theme, put a `design.json` (see [designs](../designs/README.md)) next to `pack.json`.
Installing the pack adds the design under Designs too, and applying the pack offers to apply it.

`python tools/build_extensions.py import-pack <folder> <id> "<Name>" "<Name DE>" <light|dark>`
turns a folder of pictures into a pack folder here (names like `homescreen`, `applist`,
`textsearch`, `appdrawer`, `lockscreen`, `backup_1`…), and every pack folder here is built into the app
and onto the page. `python tools/build_extensions.py` builds `release/<id>.freiraum-wallpapers` if
you need the file itself.
