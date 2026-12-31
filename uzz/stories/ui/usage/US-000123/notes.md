# US-000123 — Notes

## Design
- `MainAppWindow.fxml`: bold **Model** title plus `usageModel` value as the first entries of `usageBox`; **Context** now carries `usage-group` for the same spacing as **Token usage**.
- `MainAppController.initialize` sets the name once from `CLIOptions.model()` (fallback `new CLIOptions().model()` when no options are given, as for the project directory). It is static: the name does not follow the selected chat.
- Long names: `OverrunStyle.ELLIPSIS` with max width `RADIAL_SIZE + 10` (the usage box width); the label has its own tooltip with the exact `--model` value.
- The existing usage tooltip keeps showing the model reported by the provider in the response metadata (it may differ from the `--model` value, e.g. a dated version).

## CLIOptions
- Added `DEFAULT_MODEL` (`gpt-4o-mini`), used both as picocli `defaultValue` and as field initializer, so options built without parsing (tests, embedding) also have the default; added the `model(String)` setter.

### Keywords
- usage
- model-name
- cli-options
