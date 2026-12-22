# Notes for US-000107

- Filtering is done in `StorySearchDialog` over the entries scanned once when the dialog opens; the text is stripped before matching.
- The hint label is toggled with both `visible` and `managed` so it takes no space when there are results.
