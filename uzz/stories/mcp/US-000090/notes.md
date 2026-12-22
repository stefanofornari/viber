# Implementation Notes

- Registration uses the normalized JVM working directory as the base directory and requests `fs:rw:<working directory>`, `https:r:/` and `userinfo:r:/` together, with a new UUID for each server session.
- Registration runs on the MCP worker thread before the session becomes available. A denied grant or registration error keeps the session open and reports a warning to the user.

### Keywords
- mcp
- implementation-notes
- registration
- filesystem-grant
- network-grant
- userinfo-grant
