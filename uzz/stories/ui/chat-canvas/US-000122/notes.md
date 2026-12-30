# US-000122 — Notes

## Design
- `ChatSettings.backgroundPattern()` / `backgroundPattern(pattern)`, key `background.pattern` in the `/ste/ai/viber/chat` node; default and fallback for unknown values is `VIBER_LOGO`.
- `SettingsDialog` gets a "Background pattern" `ChoiceBox` (`.background-pattern-choice-box`) below "Message order".
- `MainAppController` applies the stored pattern at startup and after the dialog is confirmed.

## Preview and samples
- The pattern choice is a `ComboBox<BackgroundPattern>` rendered by `BackgroundPatternCell` (name + 64x24 sample region using the same tile; tiles taller than the sample, i.e. the logo, are drawn at half size so a whole motif shows).
- The sample background is set in code (canvas colour `#f9f6f1` + tile): a CSS background would replace the image.
- `SettingsDialog.onBackgroundPatternPreview(Consumer)` is called on every selection; `MainAppController` wires it to the canvas.
- On hide without OK the dialog resets the combo to the stored pattern, which previews it once (the hidden event can fire twice; resetting an unchanged value fires nothing).
- Only the pattern is previewed; the other settings still apply on OK.

### Keywords
- chat-canvas
- background-pattern
- settings
- preferences
