# US-000121 — Notes

## Design
- `BackgroundPattern` enum (renderer package): `NONE`, `DOTS`, `DENSE_DOTS`, `GRID`, `DIAGONAL_LINES`, `VIBER_LOGO`; each knows its tile file and the style class added to the canvas (`pattern-<tile>`).
- `ChatCanvas.backgroundPattern()` / `backgroundPattern(pattern)`; default `NONE` so embedding hosts keep today's look.
- Rendering is pure CSS in `viber.css`: the `.chat-canvas > .viewport` gets `-fx-background-image` with `repeat` per `pattern-*` class. The viewport does not scroll with the content, so the pattern always fills the visible area.
- `.chat-canvas-track` is now transparent (it was the same colour as the viewport), so the pattern shows between chats; chat columns keep their opaque background.

## Tiles
- PNG tiles in `src/main/resources/ste/ai/viber/ui/patterns/`, ink `#271e1c` at low alpha over `-fx-viber-color-bg` (8–22%, logo 10%).
- The logo is line art on a transparent background, so "slightly rounded" was implemented as slightly rotated (12°) lamps, two staggered per 144x112 tile.
- Tiles were generated once with a Python/PIL script (not part of the build); regenerate them by hand if the palette changes.

### Keywords
- chat-canvas
- background-pattern
- css
