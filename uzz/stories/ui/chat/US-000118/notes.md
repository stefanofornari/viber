# US-000118: notes

- Each `ChatColumn` now owns two markers fixed by geometry: `#moreAbove` (up arrow, top of the viewport) and `#moreBelow` (down arrow, bottom). The message order only decides which one is the newest end (`showLatest()`) and which the oldest (`showOldest()`), and their accessible texts; ids and arrows no longer swap when the order changes.
- `moreAbove()` / `moreBelow()` now mean "the up/down marker is shown", whatever end it points to.
- `showOldest()` stops following and reuses the scroll-with-retries code, now `scrollToEnd(toTop, ...)`.
- Tests changed because they encoded the single-marker rule: `newest_at_bottom_never_shows_the_up_marker` became `newest_at_bottom_shows_an_up_marker_to_the_oldest_end`, and two newest-on-top tests now expect the down (oldest-end) marker.
- `newest_on_top_shows_an_up_marker_at_the_top_when_scrolled_away` is flaky in the full suite (the scroll position is reset to 0); it fails without this change too and passes when `ChatCanvasTest` runs alone.
