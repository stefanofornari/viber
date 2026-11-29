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

package ste.ai.viber.test;

import java.lang.Thread.State;
import java.util.Map;
import java.util.concurrent.TimeoutException;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.TestExecutionExceptionHandler;

/**
 * Prints the stack of all live threads when a test fails because of a timeout,
 * to understand where it was stuck. Registered through extension autodetection.
 */
public class ThreadDumpOnTimeout implements TestExecutionExceptionHandler {

    @Override
    public void handleTestExecutionException(final ExtensionContext context, final Throwable throwable) throws Throwable {
        if (isTimeout(throwable)) {
            final StringBuilder dump = new StringBuilder("\n*** TIMEOUT in ")
                .append(context.getDisplayName()).append(" - thread dump ***\n");
            for (final Map.Entry<Thread, StackTraceElement[]> e : Thread.getAllStackTraces().entrySet()) {
                final Thread t = e.getKey();
                if (t.getState() == State.TERMINATED) {
                    continue;
                }
                dump.append('"').append(t.getName()).append("\" ").append(t.getState()).append('\n');
                for (final StackTraceElement el : e.getValue()) {
                    dump.append("    at ").append(el).append('\n');
                }
            }
            System.out.println(dump);
            System.out.flush();
        }
        throw throwable;
    }

    private boolean isTimeout(Throwable t) {
        for (; t != null; t = t.getCause()) {
            if (t instanceof TimeoutException) {
                return true;
            }
        }
        return false;
    }
}
