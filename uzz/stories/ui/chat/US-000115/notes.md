# US-000115 implementation notes

- `CopyButton` holds the clipboard and tooltip behaviour for both panes; each pane only supplies the text.
- Panes keep the received contents in their own list: the Markdown view holds display text (blank lines between messages, formatted questions), which is not what gets copied.
- The title text is now the `.title-label` of `ActionTitledPane`, so `viber.css` styles it instead of `.title > .text`.
- Build `ste-fx-controls` (`mvn install`) before building Viber.
- Not yet verified with the project build (Java 26, JavaFX 26, AtlantaFX): tests were run on Java 21 / JavaFX 11 with stand-ins for unavailable libraries.
