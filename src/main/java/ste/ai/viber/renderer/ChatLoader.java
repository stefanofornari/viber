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

package ste.ai.viber.renderer;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import javafx.animation.Animation;
import javafx.animation.PauseTransition;
import javafx.util.Duration;
import ste.ai.viber.util.StartupTrace;

/**
 * Builds the panes of saved chats a batch at a time, so that the UI can paint
 * and respond in between. Chats are loaded one after another, in the order they
 * were added; a chat that is not ready (e.g. collapsed) waits without blocking
 * the following ones.
 */
final class ChatLoader {

    /** How long a batch may go on adding panes. */
    static final long BATCH_NANOS = 80_000_000L;

    private record Loading(ChatPaneController chat, BooleanSupplier ready, BooleanSupplier gone) {
    }

    private final List<Loading> chats = new ArrayList<>();
    private final PauseTransition pause = new PauseTransition(Duration.millis(20));
    private final Runnable progress;

    /** @param progress run after each batch */
    ChatLoader(final Runnable progress) {
        this.progress = progress;
        pause.setOnFinished((e) -> batch());
    }

    /**
     * Loads the pending messages of a chat. The first batch is built right away
     * if nothing else is loading.
     *
     * @param chat the chat pane
     * @param ready false while the chat must wait
     * @param gone true once the chat is not shown any more
     */
    void add(final ChatPaneController chat, final BooleanSupplier ready, final BooleanSupplier gone) {
        chats.add(new Loading(chat, ready, gone));
        if (pause.getStatus() != Animation.Status.RUNNING) {
            batch();
        }
    }

    /** Goes on with the chats that were waiting, if they are now ready. */
    void wake() {
        if (pause.getStatus() != Animation.Status.RUNNING && chats.stream().anyMatch((c) -> c.ready().getAsBoolean())) {
            pause.playFromStart();
        }
    }

    void clear() {
        pause.stop();
        chats.clear();
    }

    private void batch() {
        chats.removeIf((c) -> c.gone().getAsBoolean() || !c.chat().loading());
        final Loading next = chats.stream().filter((c) -> c.ready().getAsBoolean()).findFirst().orElse(null);
        if (next == null) {
            return;
        }
        next.chat().loadBatch(System.nanoTime() + BATCH_NANOS);
        StartupTrace.mark("batch built, " + next.chat().pendingMessages() + " messages left");
        chats.removeIf((c) -> !c.chat().loading());
        progress.run();
        wake();
    }
}
