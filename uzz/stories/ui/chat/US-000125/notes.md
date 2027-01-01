# Notes — US-000125

- `StoryCodes` (`ste.ai.viber.storyeditor`) finds the codes of existing stories in a plain text; it skips URLs. It has no JavaFX dependency.
- `StoryLinker` links the matches in the DOM after each page load; the markdown library reloads the page on every content change, so streaming is covered. It skips links and code (US-000126 will change the latter).
- `StoryLinks` (stories lookup, open action) is the hook set with `GUIRenderer.storyLinks`, before chats are rendered. The dev mode window renderer does not set it.
- The stories are read once per page, only when the page has a candidate code.
- A link to a story removed meanwhile shows "Cannot open <id>: the story was not found".
- 2026-12-31: `StoryCodes` and `StoryLinker` were checked with throwaway harnesses on JDK 21 and JavaFX 11. The project build and tests (`StoryCodesTest`, `StoryLinksTest`, `StorySearchTest`) have not been run: Maven Central was not reachable and the pom targets release 26.

### Keywords
- story-links
- StoryCodes
