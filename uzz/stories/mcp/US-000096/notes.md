# Implementation Notes

- JavaFX calls `ViberApplication.stop()` on application shutdown; it delegates to `MainAppController.closeMcpSession()`.
- The controller closes an active session through its existing error-logging path. With no active session, shutdown only clears status and shows no dialog.
- Added lifecycle tests that invoke the application stop hook for both connected and disconnected states.

### Keywords
- mcp
- shutdown
- session-close
