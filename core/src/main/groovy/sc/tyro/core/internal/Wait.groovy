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

import groovy.transform.PackageScope
import org.hamcrest.Description
import org.hamcrest.Matcher
import org.hamcrest.StringDescription
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import sc.tyro.core.TyroConfig

import java.time.Duration
import java.util.concurrent.TimeUnit
import java.util.function.LongSupplier

/**
 * @author Mathieu Carbou
 * @since 1.0.0
 */
class Wait {
    private static final Logger LOGGER = LoggerFactory.getLogger(Wait)
    private static final long INITIAL_INTERVAL_MILLIS = 25L
    private static final long MAX_INTERVAL_MILLIS = 200L
    private static final LongSupplier SYSTEM_CLOCK = new LongSupplier() {
        @Override
        long getAsLong() {
            System.nanoTime()
        }
    }
    private static final Sleeper THREAD_SLEEPER = new Sleeper() {
        @Override
        void sleep(long millis) throws InterruptedException {
            Thread.sleep(millis)
        }
    }

    @PackageScope
    @FunctionalInterface
    interface Sleeper {
        void sleep(long millis) throws InterruptedException
    }

    static void waitUntil(Closure c, Duration duration) {
        waitUntil(c, null, duration)
    }

    static void waitUntil(Closure c, Matcher what, Duration duration) {
        waitUntilWithClock(c, what, duration, SYSTEM_CLOCK, THREAD_SLEEPER)
    }

    @PackageScope
    static void waitUntilWithClock(Closure c, Matcher what, Duration duration, LongSupplier nanoClock, Sleeper sleeper) {
        boolean success = false
        long timeoutMillis = (duration != null) ? duration.toMillis() : TyroConfig.current().waitUntil.toMillis()
        long intervalMillis = INITIAL_INTERVAL_MILLIS
        long deadlineNanos = nanoClock.asLong + TimeUnit.MILLISECONDS.toNanos(Math.max(0L, timeoutMillis))

        LOGGER.debug("WaitUntil: " + timeoutMillis)
        boolean firstAttempt = true
        while (firstAttempt || nanoClock.asLong < deadlineNanos) {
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

            long remainingMillis = TimeUnit.NANOSECONDS.toMillis(deadlineNanos - nanoClock.asLong)
            if (remainingMillis <= 0L) {
                break
            }
            sleeper.sleep(Math.min(intervalMillis, remainingMillis))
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
