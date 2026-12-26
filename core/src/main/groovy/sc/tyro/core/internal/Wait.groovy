/*
 * Copyright © 2021 Ovea (d.avenante@gmail.com)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package sc.tyro.core.internal

import org.hamcrest.Description
import org.hamcrest.Matcher
import org.hamcrest.StringDescription
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import sc.tyro.core.TyroConfig

import java.time.Duration
import java.util.concurrent.TimeUnit

/**
 * @author Mathieu Carbou
 * @since 1.0.0
 */
class Wait {
    private static final Logger LOGGER = LoggerFactory.getLogger(Wait)
    private static final long INITIAL_INTERVAL_MILLIS = 25L
    private static final long MAX_INTERVAL_MILLIS = 200L

    static void waitUntil(Closure c, Duration duration) {
        waitUntil(c, null, duration)
    }

    static void waitUntil(Closure c, Matcher what, Duration duration) {
        boolean success = false
        long timeoutMillis = (duration != null) ? duration.toMillis() : TyroConfig.current().waitUntil.toMillis()
        long intervalMillis = INITIAL_INTERVAL_MILLIS
        long deadlineNanos = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(Math.max(0L, timeoutMillis))

        LOGGER.debug("WaitUntil: " + timeoutMillis)
        boolean firstAttempt = true
        while (firstAttempt || System.nanoTime() < deadlineNanos) {
            firstAttempt = false
            try {
                if (what ? what.matches(c.delegate) : c()) {
                    success = true
                    break
                }
            } catch (e) {
                LOGGER.debug('Matcher evaluation fail with this exception : ' + e.message)
                LOGGER.debug('Retrying...')
            }

            long remainingMillis = TimeUnit.NANOSECONDS.toMillis(deadlineNanos - System.nanoTime())
            if (remainingMillis <= 0L) {
                break
            }
            Thread.sleep(Math.min(intervalMillis, remainingMillis))
            intervalMillis = Math.min(intervalMillis * 2L, MAX_INTERVAL_MILLIS)
        }

        if (!success) {
            Description description = new StringDescription()
            description.appendText('Unable to reach the condition after ' + timeoutMillis + ' milliseconds')
            if (what) {
                description.appendText('\nExpected: ')
                        .appendDescriptionOf(what)
                        .appendText('\n     but: ')
                what.describeMismatch(c.delegate, description)
            }
            throw new AssertionError(description)
        }
    }
}
