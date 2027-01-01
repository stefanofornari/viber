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

import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import ste.lazyjava.safe.Safe;
import ste.llm.chat.model.Chat;
import ste.llm.chat.model.ChatListener;
import ste.llm.chat.model.ChatMessage;

/**
 * Keeps the chats shown on the canvas saved in a {@link DiscussionStore}.
 * <p>
 * Each chat is saved at every change of the chat model (message added,
 * updated or removed, token usage or model name changed); the list of chats
 * is saved when chats are added, removed, reordered, collapsed or expanded. A
 * chat removed from the canvas is deleted. A save that fails is reported once
 * until a save succeeds again; the chats stay in memory.
 */
public class ChatPersistence implements Safe {

    private static final Logger LOG = Logger.getLogger(ChatPersistence.class.getName());

    private final DiscussionStore store;
    private final ChatColumns columns;
    private final Consumer<String> errors;
    private final Map<Chat, ChatListener> saved = new IdentityHashMap<>();
    // chats seen on the canvas: only these are deleted when they are no longer shown,
    // so restored chats not rendered yet are kept
    private final Map<Chat, Boolean> seen = new IdentityHashMap<>();
    private List<DiscussionStore.Entry> lastEntries = List.of();
    private boolean failing;

    /**
     * @param store where the chats are saved
     * @param columns the chats shown on the canvas
     * @param errors receives a message for each failing save, once until a save succeeds
     */
    public ChatPersistence(final DiscussionStore store, final ChatColumns columns, final Consumer<String> errors) {
        requireNonNull(store, "store");
        requireNonNull(columns, "columns");
        requireNonNull(errors, "errors");
        this.store = store;
        this.columns = columns;
        this.errors = errors;
    }

    /**
     * Declares the chats restored from the store, so that they are saved when
     * they change but not saved again as they are shown.
     *
     * @param chats the restored chats, in order
     */
    public synchronized void restored(final List<DiscussionStore.StoredChat> chats) {
        requireNonNull(chats, "chats");
        final List<DiscussionStore.Entry> entries = new ArrayList<>();
        for (DiscussionStore.StoredChat stored : chats) {
            follow(stored.chat());
            entries.add(new DiscussionStore.Entry(stored.chat().id(), stored.collapsed()));
        }
        lastEntries = List.copyOf(entries);
    }

    /**
     * Starts following the canvas.
     */
    public void start() {
        columns.onChange(this::sync);
        sync();
    }

    // --------------------------------------------------------- private methods

    private synchronized void sync() {
        final List<ChatColumns.ChatState> states = columns.chatStates();
        final List<DiscussionStore.Entry> entries = new ArrayList<>();
        final Map<Chat, Boolean> shown = new IdentityHashMap<>();

        for (ChatColumns.ChatState state : states) {
            final Chat chat = state.chat();
            shown.put(chat, Boolean.TRUE);
            seen.put(chat, Boolean.TRUE);
            if (!saved.containsKey(chat)) {
                follow(chat);
                save(chat);
            }
            entries.add(new DiscussionStore.Entry(chat.id(), state.collapsed()));
        }

        for (Chat chat : List.copyOf(saved.keySet())) {
            if (seen.containsKey(chat) && !shown.containsKey(chat)) {
                seen.remove(chat);
                chat.removeListener(saved.remove(chat));
                attempt(() -> store.delete(chat.id()), "chat " + chat.id() + " could not be deleted");
            }
        }

        if (saved.size() == seen.size() && !entries.equals(lastEntries)) {
            lastEntries = List.copyOf(entries);
            attempt(() -> store.saveDiscussion(entries), "the list of chats could not be saved");
        }
    }

    private void follow(final Chat chat) {
        final ChatListener listener = new ChatListener() {
            @Override
            public void messageAdded(final Chat chat, final ChatMessage message) {
                save(chat);
            }

            @Override
            public void messageUpdated(final Chat chat, final ChatMessage message, final ChatMessage replacement) {
                save(chat);
            }

            @Override
            public void messageRemoved(final Chat chat, final ChatMessage message) {
                save(chat);
            }

            @Override
            public void tokenUsageChanged(final Chat chat) {
                save(chat);
            }

            @Override
            public void modelNameChanged(final Chat chat) {
                save(chat);
            }
        };
        chat.addListener(listener);
        saved.put(chat, listener);
    }

    private void save(final Chat chat) {
        attempt(() -> store.save(chat), "chat " + chat.id() + " could not be saved");
    }

    private synchronized void attempt(final Runnable action, final String message) {
        try {
            action.run();
            failing = false;
        } catch (UncheckedIOException x) {
            LOG.log(Level.WARNING, message, x);
            if (!failing) {
                failing = true;
                errors.accept(message + ": " + x.getCause().getMessage());
            }
        }
    }
}
