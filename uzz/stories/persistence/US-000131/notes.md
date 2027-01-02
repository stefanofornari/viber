# US-000131 / US-000132 — notes

- `ChatLoader` builds panes in batches of about 80 ms with a 20 ms pause, one chat at a time; each `ChatPaneController` holds its pending messages, and messages arriving meanwhile queue behind them.
- A batch bounds the building time only: styling and layout of the new panes happen in the following frame and take longer than the building.
- `GUIRenderer.restoring` tells which chats come from storage (only the first prompt expanded, collapsed ones deferred). Other renderings load in batches too, with the usual expansion.
- Nothing partial can be saved: persistence writes the chat model, not the panes.
