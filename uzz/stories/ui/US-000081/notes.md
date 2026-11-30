# US-000081 Notes

## Implementation Approach
- Add File menu to MainAppWindow.fxml with Quit MenuItem
- Set accelerator using KeyCodeCombination (Ctrl+Q on Windows/Linux, Meta+Q on MacOS)
- Add handler in MainAppController.initialize() to call Platform.exit()
- Add separator before Quit item

## Files to Modify
- src/main/resources/ste/ai/viber/cli/MainAppWindow.fxml - Add File menu
- src/main/java/ste/ai/viber/cli/MainAppController.java - Add quit handler