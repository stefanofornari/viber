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
package ste.ai.viber.util;

import java.lang.management.ManagementFactory;
import java.util.concurrent.atomic.AtomicBoolean;
import javafx.application.Platform;
import javafx.scene.Scene;

/**
 * TEMPORARY debug aid to find out why the window stays black at startup; to be
 * removed once known. It prints to stderr the time, since the JVM started, of
 * the steps of the startup and, whenever the JavaFX Application Thread does not
 * answer, what that thread is doing. Nothing is printed unless started.
 */
public final class StartupTrace {

    private static final long SAMPLE_MILLIS = 250;
    private static final long WATCH_MILLIS = 60_000;
    private static final int FRAMES = 30;
    private static final int PULSES = 5;

    private static volatile boolean started;

    private StartupTrace() {
    }

    /** Starts tracing; to be called on the JavaFX Application Thread. */
    public static void start() {
        started = true;
        mark("start");
        final Thread fx = Thread.currentThread();
        final Thread watchdog = new Thread(() -> watch(fx), "startup-trace");
        watchdog.setDaemon(true);
        watchdog.start();
    }

    /**
     * Prints a step of the startup, if tracing.
     *
     * @param step what has just happened
     */
    public static void mark(final String step) {
        if (started) {
            System.err.println("[startup] " + ManagementFactory.getRuntimeMXBean().getUptime() + " ms  " + step);
        }
    }

    /**
     * Prints when the first frames of the given scene are laid out.
     *
     * @param scene the scene of the main window
     */
    public static void pulses(final Scene scene) {
        final int[] count = {0};
        final Runnable[] listener = new Runnable[1];
        listener[0] = () -> {
            mark("frame " + (++count[0]));
            if (count[0] == PULSES) {
                scene.removePostLayoutPulseListener(listener[0]);
            }
        };
        scene.addPostLayoutPulseListener(listener[0]);
    }

    // --------------------------------------------------------- private methods

    private static void watch(final Thread fx) {
        final long end = System.currentTimeMillis() + WATCH_MILLIS;
        try {
            while (System.currentTimeMillis() < end) {
                final AtomicBoolean answered = new AtomicBoolean();
                Platform.runLater(() -> answered.set(true));
                Thread.sleep(SAMPLE_MILLIS);
                while (!answered.get() && System.currentTimeMillis() < end) {
                    final StringBuilder stack = new StringBuilder("UI thread busy:");
                    final StackTraceElement[] frames = fx.getStackTrace();
                    for (int i = 0; i < Math.min(frames.length, FRAMES); i++) {
                        stack.append("\n    at ").append(frames[i]);
                    }
                    mark(stack.toString());
                    Thread.sleep(SAMPLE_MILLIS);
                }
            }
        } catch (InterruptedException x) {
            Thread.currentThread().interrupt();
        }
    }
}
