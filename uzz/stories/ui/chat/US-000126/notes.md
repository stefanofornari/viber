# Notes — US-000126

- `StoryLinker` searches each `code`/`pre` element as one text, because highlight.js splits it into spans; a code split that way gets one link per part.
- Tool results get their own `StoryLinker` in `ToolMessagePane`; tool arguments are not in a web view, so they stay plain text.
- Checked with a throwaway harness (`StoryLinker` in a JavaFX 11 WebView, hand-made spans). `StoryLinksTest` and highlight.js itself have not been run.
