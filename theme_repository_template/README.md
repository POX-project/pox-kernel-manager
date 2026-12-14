# Pox Manager themes

A theme is a small JSON object. To use one, copy its text and tap
**Settings > Appearance > Paste theme**. **Copy theme** exports the current one.

| Field | Values |
|---|---|
| `name` | up to 32 characters |
| `hue` | accent hue, 0 to 360 |
| `chroma` | accent vividness, 0 to 0.22 |
| `tint` | accent hue in backgrounds, 0 to 0.04 |
| `surface` | `FILLED`, `OUTLINED`, `GLASS` |
| `corner` | card radius in dp, 0 to 32 |
| `border` | border width in dp, 0 to 3 |
| `font` | `SANS`, `SERIF`, `MONO` |
| `scale` | `COMPACT`, `DEFAULT`, `LARGE` |
| `backdrop` | `SOLID`, `GRADIENT`, `IMAGE` |
| `trueBlack` | pure black background in dark mode |
| `systemColors` | use the system wallpaper colors (Android 12+) |

Unknown fields are ignored and out-of-range numbers are clamped.
`neon_nightmare.json` is an example.
