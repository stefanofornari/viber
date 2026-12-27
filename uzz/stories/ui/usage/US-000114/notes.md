# US-000114 — implementation notes

- `ste.ai.viber.usage.ContextWindowsUpdater` (plain `main`, no picocli: three options only) downloads with the JDK `HttpClient` (redirects followed, 30 s connect / 2 min request timeouts), reduces with the same rules as the bundled snapshot and writes via a temp file in the target directory + atomic move. Exit status: 0 ok, 1 update failed (output unchanged), 2 wrong arguments.
- Launcher `src/main/dist/bin/update-context-windows`, same structure as `bin/viber` (`scriptutils`, `load_config`), without the JavaFX module path. Dist files are Maven-filtered: avoid `${...}` in the script.
- `ContextWindows.USER_FILE` = `<Viber data dir>/models.json` (`ProjectDirectories.from("viber", "", "viber").dataDir`, as `PromptHistory`). `ContextWindows()` reads it when it is a regular file; if it cannot be parsed a warning is logged and the bundled snapshot is used.
- Tests stub LiteLLM with xtest's `HttpClientStubber` (`library/xtest/HOWTO StubHttpClient.md`): the updater builds its client from the package-visible `HttpClient.Builder http` field.
- "OpenGPT" is not a LiteLLM provider (opengpt.com is a model directory): it was read as OpenAI's open-weight `gpt-oss` models, kept from any provider through the `gpt-oss` family (52 entries on 2026-12-26).
- The output has one model per line, sorted by name, and `rw-r--r--` permissions, so refreshes of the bundled snapshot are easy to diff.
- `ContextWindows.maxOutputTokens(model)` exposes `max_output_tokens`; not shown in the UI yet.
- Verified manually from the assembled distribution (`target/viber-0.0-SNAPSHOT/bin`) against the real LiteLLM registry on 2026-12-26; the bundled snapshot was regenerated with it: 480 models (460 with an output limit).
