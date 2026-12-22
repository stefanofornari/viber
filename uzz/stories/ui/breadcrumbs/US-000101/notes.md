# US-000101 notes

- The crumb row is a small custom `Region` (`CrumbRow`, inside `CanvasBar`) that lays out
  each crumb whole or hides it, instead of a clipped `HBox`: a cut crumb is not allowed.
  It only places crumbs from the first one; scrolling the row (first visible crumb) is
  left to US-000102.
- Each crumb is wrapped with its leading `›` separator, so a crumb and its separator are
  shown or hidden together.
- The active crumb is a `Label`, not a `Button`: not clickable, not focusable. The other
  chat crumbs keep the existing click behaviour (select and scroll to the chat); the
  expand / end-focus behaviour belongs to US-000102.
- The crumbs are rebuilt on every canvas change (`ChatCanvas.onChange`).
- Tests written together with the code, not before; the sandbox cannot run Maven, so
  the tests were run by the developer afterwards and pass; status DONE.
- The resize and fit tests depend on real window widths (700 and 1500): they may need
  adjusting on a different font or theme.
