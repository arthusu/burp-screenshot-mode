# Burp Screenshot Mode

Burp Suite (Montoya API) port of the Caido
[screenshot-mode](https://github.com/caido-community/screenshot-mode) plugin.

Adds a **Screenshot Mode** entry to the right-click menu in Repeater (and
anywhere Burp shows an HTTP request: Proxy history, HTTP history, etc.).
The overlay window mirrors the Caido feature set:

- URL header with the **full URL + path + query** at the top of the capture
- Request / response panes side-by-side or stacked
- Headers to hide list (`!Header` to force-show; defaults to ~50 noisy headers)
- Highlight rules (regex or literal; underline or rectangle)
- Redaction rules (blur / opaque color / replace text), with optional
  capture-group selection
- Right-click a selection inside request/response to add a highlight,
  redaction, or hidden header rule
- Width presets: Full / Custom pixels / A4 (595px) / Letter (612px)
- Save as PNG (file picker) or copy to system clipboard
- Templates: load / update / save-as / reset, stored via Burp extension
  persistence (per-project)

## Building

Requires JDK 17+ on `PATH` and the Gradle wrapper (already included).

```bash
./gradlew shadowJar
```

The fat JAR is produced at:

```
build/libs/burp-screenshot-mode-1.0.0.jar
```

## Installing in Burp

1. Burp → Extensions → Installed → Add
2. Extension type: **Java**
3. Extension file: select the JAR above
4. The extension prints `Screenshot Mode loaded.` to the Output tab

## Using

1. Right-click on any HTTP request — in Repeater, Proxy intercept, Proxy
   history, Logger, etc. — and pick **Screenshot Mode**
2. Configure the overlay (headers, highlights, redactions, width, layout)
3. Click **Save Screenshot** or **Copy to Clipboard**

## Mapping vs. Caido plugin

| Caido (Vue / TS)             | Burp (Java / Swing)                 |
|------------------------------|-------------------------------------|
| `types.ts`, `schemas/*`      | `model/*.java`                      |
| `utils/headers.ts`           | `util/HeaderFilter.java`            |
| `utils/decorations.ts`       | `util/DecorationEngine.java`        |
| `utils/regex.ts`             | `util/RegexUtil.java`               |
| `utils/screenshot.ts`        | `ui/CaptureUtil.java`               |
| `stores/templates`           | `persistence/TemplateStore.java`    |
| `views/ScreenshotOverlay/*`  | `ui/ScreenshotFrame.java` + panels  |
| `sdk.storage`                | `MontoyaApi.persistence()` ext data |
| `replay.addToSlot` toolbar   | `ContextMenuItemsProvider`          |
| CodeMirror decorations       | `JTextPane` `StyledDocument`        |
| `html-to-image`              | `BufferedImage` from `paint()`      |

Caido's "SNI" field has no direct Montoya equivalent and is omitted; the
underlying API doesn't expose SNI separately from the host.
