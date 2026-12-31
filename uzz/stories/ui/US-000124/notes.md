# ui/US-000124 — Notes

## Root cause
- `ChatSettings`/`SoundSettings` stored values in `java.util.prefs` (`~/.java/.userPrefs/ste/ai/viber/...`); tests cleared and rewrote those real nodes (empty `chat/prefs.xml` observed).
- `MainAppControllerTest` loads the real controller, whose `new PromptHistory()` appended test prompts to the real `~/.local/share/viber/prompt-history.json`, pushing out real entries (bounded history).

## Decisions
- `ste.ai.viber.util.SettingsFile`: small properties-file store, loaded on construction and saved on each `put` (parent dirs created; I/O errors logged, never thrown). `null` value removes the key.
- `SettingsFile.configDir()` is static on purpose: it is needed in `this(...)` constructor delegation of the default constructors.
- Files: `chat.properties`, `sound.properties` in `$XDG_CONFIG_HOME/viber`. Prompt history left in the XDG data dir.
- Test isolation via surefire `environmentVariables` `XDG_CONFIG_HOME`/`XDG_DATA_HOME` under `target/xdg`; `dev.dirs` honours them (verified). `UserDirectoriesIsolationTest` guards it (`startsWithRaw`, since the dirs may not exist yet).
- No migration from old Preferences (already wiped by tests).

## Verification
- Full suite: 600 tests, only `StoryLinksTest` (2 errors, WebView timeout) fails, and it fails identically without these changes (pre-existing, related to WIP ui/chat/US-000121).
- Real `prompt-history.json` checksum unchanged after a full run; `~/.config/viber` not created by tests.

### Keywords
- settings
- xdg
- test-isolation
- notes
