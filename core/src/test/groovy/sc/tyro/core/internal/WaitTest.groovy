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

import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

import java.time.Duration
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

import static org.hamcrest.MatcherAssert.assertThat
import static org.hamcrest.Matchers.containsString
import static org.hamcrest.Matchers.lessThan
import static org.junit.jupiter.api.Assertions.assertThrows

@DisplayName("Wait Tests")
class WaitTest {
    @Test
    @DisplayName("Should succeed when condition becomes true before timeout")
    void waitUntilSucceedsAfterRetry() {
        AtomicInteger attempts = new AtomicInteger(0)
        Wait.waitUntil({ attempts.incrementAndGet() >= 2 }, Duration.ofSeconds(1))
        assert attempts.get() == 2
    }

    @Test
    @DisplayName("Should report custom duration in failure message")
    void waitUntilReportsCustomDuration() {
        AssertionError error = assertThrows(AssertionError, {
            Wait.waitUntil({ false }, Duration.ofMillis(150))
        })
        assertThat(error.message, containsString('Unable to reach the condition after 150 milliseconds'))
    }

    @Test
    @DisplayName("Should enforce wall-clock deadline even when condition evaluation is slow")
    void waitUntilRespectsWallClockDeadline() {
        AtomicInteger attempts = new AtomicInteger(0)
        long startNanos = System.nanoTime()
        assertThrows(AssertionError, {
            Wait.waitUntil({
                attempts.incrementAndGet()
                Thread.sleep(350)
                return false
            }, Duration.ofMillis(250))
        })
        long elapsedMillis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos)
        assert attempts.get() == 1
        assertThat(elapsedMillis, lessThan(800L))
    }

    @Test
    @DisplayName("Should retry when condition evaluation throws an exception")
    void waitUntilRetriesAfterException() {
        AtomicInteger attempts = new AtomicInteger(0)
        Wait.waitUntil({
            if (attempts.incrementAndGet() == 1) {
                throw new RuntimeException('transient failure')
            }
            return true
        }, Duration.ofSeconds(1))
        assert attempts.get() == 2
    }

    @Test
    @DisplayName("Should poll with 25/50/100/200/200 ms adaptive backoff and clamp to remaining deadline")
    void waitUntilUsesAdaptiveBackoffAndClampsToDeadline() {
        List<Long> sleeps = []
        long nowNanos = 0L
        AtomicInteger attempts = new AtomicInteger(0)

        Wait.waitUntilWithClock(
                { attempts.incrementAndGet() >= 6 },
                null,
                Duration.ofSeconds(2),
                { nowNanos } as java.util.function.LongSupplier,
                { long ms ->
                    sleeps.add(ms)
                    nowNanos += TimeUnit.MILLISECONDS.toNanos(ms)
                } as Wait.Sleeper
        )
        assert attempts.get() == 6
        assert sleeps == [25L, 50L, 100L, 200L, 200L]

        // Verify deadline clamping: 210ms timeout should sleep 25, 50, 100, then clamp to 35ms
        List<Long> clampedSleeps = []
        long clampedNowNanos = 0L
        assertThrows(AssertionError, {
            Wait.waitUntilWithClock(
                    { false },
                    null,
                    Duration.ofMillis(210),
                    { clampedNowNanos } as java.util.function.LongSupplier,
                    { long ms ->
                        clampedSleeps.add(ms)
                        clampedNowNanos += TimeUnit.MILLISECONDS.toNanos(ms)
                    } as Wait.Sleeper
            )
        })
        assert clampedSleeps == [25L, 50L, 100L, 35L]
    }

    @Test
    @DisplayName("Should propagate InterruptedException directly when interrupted during sleep")
    void waitUntilPropagatesInterruptedException() {
        Thread.currentThread().interrupt()
        try {
            assertThrows(InterruptedException, {
                Wait.waitUntil({ false }, Duration.ofSeconds(1))
            })
        } finally {
            Thread.interrupted()
        }
    }
}

