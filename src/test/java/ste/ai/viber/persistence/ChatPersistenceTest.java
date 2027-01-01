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

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ste.llm.chat.model.Chat;
import ste.llm.chat.model.ChatTokenUsage;
import ste.llm.chat.model.PromptMessage;
import ste.llm.chat.model.ReplyMessage;

import static org.assertj.core.api.BDDAssertions.then;

class ChatPersistenceTest {

    @TempDir
    Path base;

    private final FakeColumns columns = new FakeColumns();
    private final List<String> errors = new ArrayList<>();

    private DiscussionStore store() {
        return new DiscussionStore(base);
    }

    private ChatPersistence start() {
        final ChatPersistence persistence = new ChatPersistence(store(), columns, errors::add);
        persistence.start();
        return persistence;
    }

    @Test
    void a_new_chat_is_saved_and_listed() {
        start();
        final Chat chat = new Chat(new PromptMessage("hello"));

        columns.show(chat, false);

        final DiscussionStore.Loaded loaded = store().load();
        then(loaded.chats()).extracting((c) -> c.chat().id()).containsExactly(chat.id());
        then(loaded.chats().get(0).collapsed()).isFalse();
    }

    @Test
    void every_change_of_a_chat_is_saved() {
        start();
        final Chat chat = new Chat(new PromptMessage("hello"));
        columns.show(chat, false);

        chat.addMessage(new ReplyMessage("hi there"));
        chat.tokenUsage(new ChatTokenUsage(1, 2, 3, 4));

        final Chat saved = store().load().chats().get(0).chat();
        then(saved.messages()).containsExactly(new PromptMessage("hello"), new ReplyMessage("hi there"));
        then(saved.tokenUsage()).isEqualTo(new ChatTokenUsage(1, 2, 3, 4));
    }

    @Test
    void order_and_collapsed_state_are_saved() {
        start();
        final Chat one = new Chat(new PromptMessage("one"));
        final Chat two = new Chat(new PromptMessage("two"));
        columns.show(one, false);
        columns.show(two, false);

        columns.collapse(two, true);

        final DiscussionStore.Loaded loaded = store().load();
        then(loaded.chats()).extracting((c) -> c.chat().id()).containsExactly(one.id(), two.id());
        then(loaded.chats()).extracting(DiscussionStore.StoredChat::collapsed).containsExactly(false, true);
    }

    @Test
    void a_removed_chat_is_deleted() {
        start();
        final Chat chat = new Chat(new PromptMessage("bye"));
        columns.show(chat, false);

        columns.remove(chat);
        chat.addMessage(new ReplyMessage("not saved any more"));

        then(store().load().chats()).isEmpty();
        then(base.resolve(".viber/discussions/default/chats/" + chat.id() + ".json")).doesNotExist();
    }

    @Test
    void restored_chats_are_not_saved_again_until_they_change() throws Exception {
        final Chat chat = new Chat(new PromptMessage("restored"));
        store().save(chat);
        store().saveDiscussion(List.of(new DiscussionStore.Entry(chat.id(), true)));
        final Path file = base.resolve(".viber/discussions/default/chats/" + chat.id() + ".json");
        final Chat restored = store().load().chats().get(0).chat();
        Files.writeString(file, Files.readString(file) + " ");
        final String before = Files.readString(file);

        final ChatPersistence persistence = new ChatPersistence(store(), columns, errors::add);
        persistence.restored(List.of(new DiscussionStore.StoredChat(restored, true)));
        persistence.start();
        columns.show(restored, true);

        then(Files.readString(file)).isEqualTo(before);

        restored.addMessage(new ReplyMessage("continued"));

        then(store().load().chats().get(0).chat().messages()).hasSize(2);
    }

    @Test
    void a_failing_save_is_reported_once_until_a_save_succeeds() throws Exception {
        final Path viber = base.resolve(".viber");
        Files.writeString(viber, "a file where the folder should be");
        start();
        final Chat chat = new Chat(new PromptMessage("hello"));

        columns.show(chat, false);
        chat.addMessage(new ReplyMessage("again"));

        then(errors).hasSize(1);
        then(errors.get(0)).contains("could not be saved");

        Files.delete(viber);
        chat.addMessage(new ReplyMessage("works now"));

        then(viber.resolve("discussions/default/chats/" + chat.id() + ".json")).exists();

        deleteTree(viber);
        Files.writeString(viber, "broken again");
        chat.addMessage(new ReplyMessage("fails again"));

        then(errors).hasSize(2);
    }

    private void deleteTree(final Path root) throws Exception {
        try (var paths = Files.walk(root)) {
            for (Path path : paths.sorted(java.util.Comparator.reverseOrder()).toList()) {
                Files.delete(path);
            }
        }
    }

    /** A canvas made of a list of chats. */
    private static final class FakeColumns implements ChatColumns {
        private final List<ChatColumns.ChatState> states = new ArrayList<>();
        private final List<Runnable> listeners = new ArrayList<>();

        @Override
        public List<ChatColumns.ChatState> chatStates() {
            return List.copyOf(states);
        }

        @Override
        public void onChange(final Runnable listener) {
            listeners.add(listener);
        }

        void show(final Chat chat, final boolean collapsed) {
            states.add(new ChatColumns.ChatState(chat, collapsed));
            listeners.forEach(Runnable::run);
        }

        void collapse(final Chat chat, final boolean collapsed) {
            states.replaceAll((s) -> s.chat() == chat ? new ChatColumns.ChatState(chat, collapsed) : s);
            listeners.forEach(Runnable::run);
        }

        void remove(final Chat chat) {
            states.removeIf((s) -> s.chat() == chat);
            listeners.forEach(Runnable::run);
        }
    }
}
