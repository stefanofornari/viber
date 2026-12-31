# Notes — US-000121

- `StoryCodes` (`ste.ai.viber.storyeditor`) finds the codes of existing stories in a plain text; it skips URLs. It has no JavaFX dependency.
- To do: link the matches in the message WebView, the lookup and click hook on the renderer, opening or raising the editor window.
- 2026-12-31: `StoryCodes` was checked with a throwaway harness on JDK 21. `StoryCodesTest` and the project build have not been run: Maven Central was not reachable and the pom targets release 26.

### Keywords
- story-links
- StoryCodes
