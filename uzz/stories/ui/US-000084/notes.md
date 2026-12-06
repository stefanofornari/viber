# US-000084 Implementation Notes

- The indicator belongs to the shared JavaFX chat renderer, not only the standalone window.
- Implementation will preserve the existing bottom-follow state and expose the indicator as an overlay control.
- The chat pane tracks whether it is following the latest content and exposes a persistent bottom-right “New messages” button while it is scrolled up.
- Scroll value changes during content resizing are not treated as user scrolling; the ribbon uses the same yellow accent as Ask responses.
