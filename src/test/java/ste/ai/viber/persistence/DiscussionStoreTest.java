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
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ste.llm.chat.model.Chat;
import ste.llm.chat.model.ChatTokenUsage;
import ste.llm.chat.model.PromptMessage;
import ste.llm.chat.model.ReplyMessage;

import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenThrownBy;

class DiscussionStoreTest {

    @TempDir
    Path base;

    private Path folder() {
        return base.resolve(".viber/discussions/default");
    }

    @Test
    void loads_nothing_when_nothing_was_saved() {
        final DiscussionStore.Loaded loaded = new DiscussionStore(base).load();

        then(loaded.chats()).isEmpty();
        then(loaded.errors()).isEmpty();
        then(base.resolve(".viber")).doesNotExist();
    }

    @Test
    void saves_a_chat_file_and_the_discussion_creating_the_folders() {
        final DiscussionStore store = new DiscussionStore(base);
        final Chat chat = new Chat(new PromptMessage("hello"));

        store.save(chat);
        store.saveDiscussion(List.of(new DiscussionStore.Entry(chat.id(), false)));

        then(folder().resolve("chats/" + chat.id() + ".json")).exists();
        then(folder().resolve("discussion.json")).exists();
    }

    @Test
    void restores_chats_in_order_with_their_collapsed_state_and_usage() {
        final DiscussionStore store = new DiscussionStore(base);
        final Chat first = new Chat(new PromptMessage("first"));
        first.addMessage(new ReplyMessage("answer"));
        first.tokenUsage(new ChatTokenUsage(1, 2, 3, 4));
        final Chat second = new Chat(new PromptMessage("second"));
        store.save(first);
        store.save(second);
        store.saveDiscussion(List.of(
            new DiscussionStore.Entry(first.id(), false), new DiscussionStore.Entry(second.id(), true)
        ));

        final DiscussionStore.Loaded loaded = new DiscussionStore(base).load();

        then(loaded.errors()).isEmpty();
        then(loaded.chats()).hasSize(2);
        then(loaded.chats().get(0).chat().id()).isEqualTo(first.id());
        then(loaded.chats().get(0).chat().messages())
            .containsExactly(new PromptMessage("first"), new ReplyMessage("answer"));
        then(loaded.chats().get(0).chat().tokenUsage()).isEqualTo(new ChatTokenUsage(1, 2, 3, 4));
        then(loaded.chats().get(0).collapsed()).isFalse();
        then(loaded.chats().get(1).chat().id()).isEqualTo(second.id());
        then(loaded.chats().get(1).collapsed()).isTrue();
    }

    @Test
    void skips_and_reports_an_unreadable_chat_leaving_it_untouched() throws Exception {
        final DiscussionStore store = new DiscussionStore(base);
        final Chat good = new Chat(new PromptMessage("good"));
        final Chat bad = new Chat(new PromptMessage("bad"));
        store.save(good);
        store.save(bad);
        store.saveDiscussion(List.of(
            new DiscussionStore.Entry(bad.id(), false), new DiscussionStore.Entry(good.id(), false)
        ));
        final Path badFile = folder().resolve("chats/" + bad.id() + ".json");
        Files.writeString(badFile, "{corrupt");

        final DiscussionStore.Loaded loaded = new DiscussionStore(base).load();

        then(loaded.chats()).extracting((c) -> c.chat().id()).containsExactly(good.id());
        then(loaded.errors()).hasSize(1);
        then(loaded.errors().get(0)).contains(bad.id());
        then(Files.readString(badFile)).isEqualTo("{corrupt");
    }

    @Test
    void reports_a_chat_listed_but_missing() {
        final DiscussionStore store = new DiscussionStore(base);
        store.saveDiscussion(List.of(new DiscussionStore.Entry("gone", false)));

        final DiscussionStore.Loaded loaded = store.load();

        then(loaded.chats()).isEmpty();
        then(loaded.errors()).hasSize(1);
        then(loaded.errors().get(0)).contains("gone");
    }

    @Test
    void reports_an_unreadable_discussion() throws Exception {
        Files.createDirectories(folder());
        Files.writeString(folder().resolve("discussion.json"), "not json");

        final DiscussionStore.Loaded loaded = new DiscussionStore(base).load();

        then(loaded.chats()).isEmpty();
        then(loaded.errors()).hasSize(1);
        then(loaded.errors().get(0)).contains("discussion.json");
    }

    @Test
    void deletes_a_chat_file() {
        final DiscussionStore store = new DiscussionStore(base);
        final Chat chat = new Chat(new PromptMessage("bye"));
        store.save(chat);

        store.delete(chat.id());

        then(folder().resolve("chats/" + chat.id() + ".json")).doesNotExist();
    }

    @Test
    void a_failing_save_raises_an_error() throws Exception {
        Files.writeString(base.resolve(".viber"), "a file where the folder should be");

        thenThrownBy(() -> new DiscussionStore(base).save(new Chat(new PromptMessage("x"))))
            .isInstanceOf(java.io.UncheckedIOException.class);
    }

    @Test
    void a_chat_id_that_is_not_a_plain_name_is_reported_and_not_read() throws Exception {
        Files.writeString(base.resolve("secret.json"), "{}");
        final DiscussionStore store = new DiscussionStore(base);
        store.saveDiscussion(List.of(new DiscussionStore.Entry("../../../secret", false)));

        final DiscussionStore.Loaded loaded = store.load();

        then(loaded.chats()).isEmpty();
        then(loaded.errors()).hasSize(1);
        then(loaded.errors().get(0)).contains("invalid chat id");
    }
}
