# Widgets for Freiraum

Your app can fill a widget that Freiraum draws in its own look: the user's design, corners, effects and the accessibility mode. You send only text and numbers. Freiraum never shows your views, HTML or code, and it never goes online.

## 1. Say that your app takes part

Add a content provider with an intent filter for `com.bisc.freiraum.WIDGET_SOURCE`:

```xml
<provider
    android:name=".FreiraumWidgets"
    android:authorities="com.example.app.freiraum"
    android:exported="true">
    <intent-filter>
        <action android:name="com.bisc.freiraum.WIDGET_SOURCE" />
    </intent-filter>
</provider>
```

## 2. Answer Freiraum's calls

Freiraum uses `ContentResolver.call()`. Put your answer as JSON text in the result bundle under `json`.

| Method | Argument | Answer |
|---|---|---|
| `freiraum.widgets` | – | A list of your widgets: `[{"id": "continue", "name": "Continue reading"}]` |
| `freiraum.widget` | the widget's `id` | The data of that widget, see below |
| `freiraum.choices` | the widget's `id` | What can be picked for it, see "A pick when placed" |

You may check who is asking: `getCallingPackage()` is `com.bisc.freiraum` (or `com.bisc.freiraum.debug` for test builds).

### A list

```json
{
  "title": "Continue reading",
  "template": "list",
  "rows": [
    {"text": "Anatomy", "sub": "Chapter 3 of 8", "progress": 0.4, "color": "#FF8A65", "symbol": "book", "open": "anatomy-7f3a"}
  ],
  "empty": "Nothing started yet",
  "open": "library"
}
```

### One value

```json
{"title": "Steps", "template": "value", "value": "8 214", "sub": "Goal 10 000", "progress": 0.82, "open": "today"}
```

| Field | Meaning |
|---|---|
| `title` | Small heading on top |
| `template` | `list` (default) or `value` |
| `rows` | Up to 12 rows: `text` (required), `sub`, `progress` (0–1), `color` (`#RRGGBB` or `#AARRGGBB`), `symbol`, `open` |
| `value`, `sub`, `progress` | For `value` |
| `empty` | Shown when a list has no rows |
| `open` | What a tap on the title or the value opens |

`symbol` is one of `book`, `star`, `folder`, `note`, `check`, `heart`, `music`, `calendar`, `bolt`, `place`, `person`, `chart`, `clock`, `home`, `mail`, `flag`. Without one, the row shows its first letter. Texts are cut at 120 characters, the whole answer at 64 KB.

### A pick when placed

A widget can ask for one pick when the user places it, for example which folder it shows. Add `choose` to its entry in the list, a short name for what is picked:

```json
[{"id": "folder", "name": "Folder", "choose": "Folder"}]
```

Freiraum then calls `freiraum.choices` with the widget's `id` and shows your answer as a list:

```json
[{"id": "f12", "name": "Physics"}, {"id": "f31", "name": "Recipes"}]
```

Up to 50 entries; an `id` may have up to 200 characters, longer ones are left out. Freiraum keeps the picked `id`. When it asks `freiraum.widget` for that widget, the extras bundle holds it under `choice`. If the picked thing is gone, answer with an empty list and a fitting `empty` text.

## 3. Tell Freiraum when something changed

```kotlin
context.contentResolver.notifyChange(Uri.parse("content://com.example.app.freiraum/"), null)
```

Freiraum asks again. It also asks each time its screen comes back.

## 4. Open what was tapped

A tap starts an activity of your app with the action `com.bisc.freiraum.OPEN_ITEM` and the row's `open` key in the extra `item`. Give that activity an intent filter:

```xml
<intent-filter>
    <action android:name="com.bisc.freiraum.OPEN_ITEM" />
    <category android:name="android.intent.category.DEFAULT" />
</intent-filter>
```

Treat `item` as a key into your own data, never as a path or a web address. Without `open`, Freiraum simply starts your app.
