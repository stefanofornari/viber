package ste.ai.viber.storyeditor;

import java.nio.file.Path;

/**
 * A user story found in the knowledge base.
 *
 * @param domain the domain path, e.g. {@code ui/menu}
 * @param id the story code, e.g. {@code US-000106}
 * @param title the story title
 * @param file the story markdown file
 */
public record StoryEntry(String domain, String id, String title, Path file) {

    /** @return {@code <domain>/<id> - <title>} */
    public String label() {
        return domain + "/" + id + " - " + title;
    }

    @Override
    public String toString() {
        return label();
    }
}
