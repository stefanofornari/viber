# Notes for US-000109

- `UserStory.domain` is excluded from `equals`/`hashCode` and from the markdown: it is where the story lives, not its content, so round-trips stay equal.
- `UserStoryEditor.load(Path)` derives the domain only from paths shaped `.../uzz/stories/<domain>/<US-ID>/<US-ID>.md` (folder name must match the file name); otherwise the domain is empty and editable. The field is read-only only when a domain was derived.
- Replacing the story with `story(...)` always makes the domain field editable again.
