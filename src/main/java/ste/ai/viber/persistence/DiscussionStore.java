/*
 * Copyright 2026 the original author or authors from the Viber project
 * (https://stefanofornari.github.io/viber).
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package ste.ai.viber.persistence;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import ste.lazyjava.safe.Safe;
import ste.llm.chat.model.Chat;
import ste.llm.chat.model.ChatJSONCodec;

/**
 * Stores the chats of a project's discussion on disk, under
 * {@code <base directory>/.viber/discussions/default/}:
 * <ul>
 * <li>{@code discussion.json}: the chats in canvas order, with their collapsed state</li>
 * <li>{@code chats/<id>.json}: each chat, as written by {@link ChatJSONCodec}</li>
 * </ul>
 * Folders are created on the first save; files are written directly.
 */
public class DiscussionStore implements Safe {

    /** Version of the {@code discussion.json} format. */
    public static final int FORMAT_VERSION = 1;

    static final String DISCUSSION = "default";

    /**
     * A chat of the discussion, as listed in {@code discussion.json}.
     *
     * @param id the chat id
     * @param collapsed true if the chat is collapsed on the canvas
     */
    public record Entry(String id, boolean collapsed) {
    }

    /**
     * A restored chat.
     *
     * @param chat the chat
     * @param collapsed true if it was collapsed on the canvas
     */
    public record StoredChat(Chat chat, boolean collapsed) {
    }

    /**
     * The outcome of {@link #load()}.
     *
     * @param chats the chats that could be restored, in order
     * @param errors one message for each chat, or the discussion, that could not be restored
     */
    public record Loaded(List<StoredChat> chats, List<String> errors) {
    }

    private final Path folder;
    private final ChatJSONCodec codec = new ChatJSONCodec();

    /**
     * Creates a store for the project in the given base directory.
     *
     * @param baseDirectory the project base directory
     * @throws IllegalArgumentException if baseDirectory is null
     */
    public DiscussionStore(final Path baseDirectory) {
        requireNonNull(baseDirectory, "baseDirectory");
        this.folder = baseDirectory.resolve(".viber").resolve("discussions").resolve(DISCUSSION);
    }

    /**
     * Restores the saved chats. Nothing saved gives no chats and no errors. A
     * chat that cannot be read is skipped and reported, and its file is left
     * untouched.
     *
     * @return the restored chats and the errors
     */
    public synchronized Loaded load() {
        final List<StoredChat> chats = new ArrayList<>();
        final List<String> errors = new ArrayList<>();

        final JSONArray entries;
        try {
            final JSONObject discussion = new JSONObject(read(folder.resolve("discussion.json")));
            entries = discussion.getJSONArray("chats");
        } catch (NoSuchFileException x) {
            return new Loaded(chats, errors);
        } catch (IOException | JSONException x) {
            errors.add("discussion.json could not be read: " + x.getMessage());
            return new Loaded(chats, errors);
        }

        for (int i = 0; i < entries.length(); ++i) {
            final JSONObject entry = entries.getJSONObject(i);
            final String id = entry.optString("id");
            try {
                final Chat chat = codec.fromJSON(read(chatFile(id)));
                chats.add(new StoredChat(chat, entry.optBoolean("collapsed")));
            } catch (IOException | IllegalArgumentException x) {
                errors.add("chat " + id + " could not be restored: " + x.getMessage());
            }
        }

        return new Loaded(chats, errors);
    }

    /**
     * Saves the given chat in its own file.
     *
     * @param chat the chat
     * @throws UncheckedIOException if the file cannot be written
     */
    public synchronized void save(final Chat chat) {
        requireNonNull(chat, "chat");
        write(chatFile(chat.id()), codec.toJSON(chat));
    }

    /**
     * Saves the list of the chats in canvas order.
     *
     * @param entries the chats, in order
     * @throws UncheckedIOException if the file cannot be written
     */
    public synchronized void saveDiscussion(final List<Entry> entries) {
        requireNonNull(entries, "entries");
        final JSONArray chats = new JSONArray();
        for (Entry entry : entries) {
            chats.put(new JSONObject().put("id", entry.id()).put("collapsed", entry.collapsed()));
        }
        write(
            folder.resolve("discussion.json"),
            new JSONObject().put("formatVersion", FORMAT_VERSION).put("chats", chats).toString(2)
        );
    }

    /**
     * Deletes the file of the given chat; does nothing if there is none.
     *
     * @param id the chat id
     * @throws UncheckedIOException if the file cannot be deleted
     */
    public synchronized void delete(final String id) {
        try {
            Files.deleteIfExists(chatFile(id));
        } catch (IOException x) {
            throw new UncheckedIOException(x);
        }
    }

    // --------------------------------------------------------- private methods

    // a chat id is a file name: anything else could point outside of the chats folder
    private Path chatFile(final String id) {
        if (id == null || !id.matches("[A-Za-z0-9_-]+")) {
            throw new IllegalArgumentException("invalid chat id '" + id + "'");
        }
        return folder.resolve("chats").resolve(id + ".json");
    }

    private String read(final Path file) throws IOException {
        return Files.readString(file, StandardCharsets.UTF_8);
    }

    private void write(final Path file, final String content) {
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, content, StandardCharsets.UTF_8);
        } catch (IOException x) {
            throw new UncheckedIOException(x);
        }
    }
}
