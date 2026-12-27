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
package sc.tyro.core

import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import sc.tyro.bundle.Widget
import sc.tyro.core.provider.NullScreenshotProvider
import sc.tyro.core.provider.ScreenshotProvider

import java.time.Duration
import java.util.concurrent.Callable
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.Future

import static org.hamcrest.MatcherAssert.assertThat
import static org.hamcrest.Matchers.*
import static org.junit.jupiter.api.Assertions.assertThrows
import static org.mockito.Mockito.mock
import static org.mockito.Mockito.when

/**
 * @author David Avenante
 * @since 1.8.0
 */
@DisplayName("TyroConfig Tests")
class TyroConfigTest {
    @BeforeEach
    void setUp() {
        Tyro.resetConfig()
    }

    @Test
    @DisplayName("Should have expected defaults after reset")
    void defaults() {
        TyroConfig cfg = Tyro.config()
        assertThat(cfg.waitUntil, is(equalTo(2.seconds)))
        assertThat(cfg.provider, is(nullValue()))
        assertThat(cfg.meta, is(nullValue()))
        assertThat(cfg.identifiers, is(nullValue()))
        assertThat(cfg.screenshotProvider, instanceOf(NullScreenshotProvider))
        assertThat(cfg.scannedPackages, is(empty()))
        assertThat(cfg.componentTypes, is(empty()))
    }

    @Test
    @DisplayName("Should configure via Groovy DSL regardless of scan/identifiers ordering")
    void configureDslOutOfOrderScan() {
        Provider provider = mock(Provider)
        ScreenshotProvider screenshotProvider = mock(ScreenshotProvider)
        MetaDataProvider meta = mock(MetaDataProvider)
        Identifiers identifiers = mock(Identifiers)
        when(identifiers.hasIdentifier(Widget)).thenReturn(true)

        Tyro.configure {
            scan 'sc.tyro.bundle'
            waitUntil = 5.seconds
            it.provider = provider
            it.screenshotProvider = screenshotProvider
            it.meta = meta
            it.identifiers = identifiers
        }

        TyroConfig cfg = Tyro.config()
        assertThat(cfg.waitUntil, is(equalTo(5.seconds)))
        assertThat(cfg.provider, is(equalTo(provider)))
        assertThat(cfg.screenshotProvider, is(equalTo(screenshotProvider)))
        assertThat(cfg.meta, is(equalTo(meta)))
        assertThat(cfg.identifiers, is(equalTo(identifiers)))
        assertThat(cfg.scannedPackages, contains('sc.tyro.bundle'))
        assertThat(cfg.componentTypes, contains(Widget))
    }

    @Test
    @DisplayName("Should support additive addPackages without clearing previously scanned packages")
    void additiveAddPackages() {
        Identifiers identifiers = mock(Identifiers)
        when(identifiers.hasIdentifier(Widget)).thenReturn(true)

        Tyro.configure {
            it.identifiers = identifiers
            scan 'sc.tyro.bundle'
            addPackages 'sc.tyro.nonexistent'
        }

        assertThat(Tyro.config().scannedPackages, contains('sc.tyro.bundle', 'sc.tyro.nonexistent'))
        assertThat(Tyro.config().componentTypes, contains(Widget))

        Tyro.config().scan()
        assertThat(Tyro.config().scannedPackages, is(empty()))
        assertThat(Tyro.config().componentTypes, is(empty()))
    }

    @Test
    @DisplayName("Should validate waitUntil, require identifiers before scan, and protect componentTypes")
    void validationAndImmutability() {
        assertThrows(IllegalArgumentException, { Tyro.config().waitUntil = null })
        assertThrows(IllegalArgumentException, { Tyro.config().waitUntil = Duration.ofMillis(-1) })
        assertThrows(IllegalStateException, { Tyro.config().scan('sc.tyro.bundle') })
        assertThrows(UnsupportedOperationException, { Tyro.config().componentTypes.add(Widget) })

        Tyro.config().screenshotProvider = null
        assertThat(Tyro.config().screenshotProvider, instanceOf(NullScreenshotProvider))
    }

    @Test
    @DisplayName("Should scope temporary overrides with withConfig and restore on normal return or exception")
    void withConfigScopedOverrides() {
        Tyro.configure { waitUntil = 3.seconds }

        String result = Tyro.withConfig({ waitUntil = 10.seconds }) {
            assertThat(Tyro.config().waitUntil, is(equalTo(10.seconds)))
            return 'ok'
        }
        assertThat(result, is('ok'))
        assertThat(Tyro.config().waitUntil, is(equalTo(3.seconds)))

        assertThrows(RuntimeException, {
            Tyro.withConfig({ waitUntil = 15.seconds }) {
                assertThat(Tyro.config().waitUntil, is(equalTo(15.seconds)))
                throw new RuntimeException('boom')
            }
        })
        assertThat(Tyro.config().waitUntil, is(equalTo(3.seconds)))
    }

    @Test
    @DisplayName("Should isolate configuration per thread for parallel execution")
    void threadIsolation() {
        Tyro.configure { waitUntil = 4.seconds }

        ExecutorService pool = Executors.newFixedThreadPool(2)
        try {
            Future<Duration> f1 = pool.submit({
                Tyro.resetConfig()
                Tyro.configure { waitUntil = 7.seconds }
                Thread.sleep(50)
                return Tyro.config().waitUntil
            } as Callable<Duration>)

            Future<Duration> f2 = pool.submit({
                Tyro.resetConfig()
                Tyro.configure { waitUntil = 9.seconds }
                Thread.sleep(50)
                return Tyro.config().waitUntil
            } as Callable<Duration>)

            assertThat(f1.get(), is(equalTo(7.seconds)))
            assertThat(f2.get(), is(equalTo(9.seconds)))
            assertThat(Tyro.config().waitUntil, is(equalTo(4.seconds)))
        } finally {
            pool.shutdownNow()
        }
    }

    @Test
    @DisplayName("Should handle null closures, nested configure, scannedPackages setter, and direct addPackages")
    void edgeCases() {
        TyroConfig cfg = Tyro.config()
        assertThat(cfg.apply(null), is(equalTo(cfg)))

        String result = Tyro.withConfig(null) { 'no-overrides' }
        assertThat(result, is('no-overrides'))

        cfg.scannedPackages = ['sc.tyro.one', null, 'sc.tyro.two']
        assertThat(cfg.scannedPackages, contains('sc.tyro.one', 'sc.tyro.two'))

        cfg.scannedPackages = null
        assertThat(cfg.scannedPackages, is(empty()))

        cfg.addPackages()
        assertThat(cfg.scannedPackages, is(empty()))

        Identifiers identifiers = mock(Identifiers)
        when(identifiers.hasIdentifier(Widget)).thenReturn(true)
        cfg.identifiers = identifiers

        cfg.addPackages('sc.tyro.bundle')
        assertThat(cfg.scannedPackages, contains('sc.tyro.bundle'))
        assertThat(cfg.componentTypes, contains(Widget))

        Tyro.configure {
            Tyro.configure {
                waitUntil = 6.seconds
            }
        }
        assertThat(Tyro.config().waitUntil, is(equalTo(6.seconds)))
    }

    @Test
    @DisplayName("Should cache ClassGraph scans while respecting different Identifiers and ClassLoaders")
    void scanCaching() {
        TyroConfig.clearScanCache()
        long baseline = TyroConfig.scanExecutionCount()

        Identifiers acceptWidget = mock(Identifiers)
        when(acceptWidget.hasIdentifier(Widget)).thenReturn(true)
        Identifiers rejectAll = mock(Identifiers)
        when(rejectAll.hasIdentifier(Widget)).thenReturn(false)

        // First scan executes ClassGraph once
        Tyro.configure {
            it.identifiers = acceptWidget
            scan 'sc.tyro.bundle'
        }
        assertThat(Tyro.config().componentTypes, contains(Widget))
        assertThat(TyroConfig.scanExecutionCount(), is(baseline + 1L))

        // Second scan with different Identifiers reuses cached ClassGraph result and applies new filter
        Tyro.resetConfig()
        Tyro.configure {
            it.identifiers = rejectAll
            scan 'sc.tyro.bundle'
        }
        assertThat(Tyro.config().componentTypes, is(empty()))
        assertThat(TyroConfig.scanExecutionCount(), is(baseline + 1L))

        // Different context ClassLoader triggers a separate scan entry
        ClassLoader originalCl = Thread.currentThread().contextClassLoader
        URLClassLoader childCl = new URLClassLoader(new URL[0], originalCl)
        try {
            Thread.currentThread().contextClassLoader = childCl
            Tyro.resetConfig()
            Tyro.configure {
                it.identifiers = acceptWidget
                scan 'sc.tyro.bundle'
            }
            assertThat(Tyro.config().componentTypes, contains(Widget))
            assertThat(TyroConfig.scanExecutionCount(), is(baseline + 2L))
        } finally {
            Thread.currentThread().contextClassLoader = originalCl
            childCl.close()
        }

        // Concurrent scans for the same package/loader key coalesce into a single ClassGraph execution
        TyroConfig.clearScanCache()
        long concurrentBaseline = TyroConfig.scanExecutionCount()
        int threadCount = 4
        ExecutorService pool = Executors.newFixedThreadPool(threadCount)
        java.util.concurrent.CountDownLatch ready = new java.util.concurrent.CountDownLatch(threadCount)
        java.util.concurrent.CountDownLatch start = new java.util.concurrent.CountDownLatch(1)
        try {
            List<Future<Set<Class<sc.tyro.core.component.Component>>>> futures = (1..threadCount).collect {
                pool.submit({
                    ready.countDown()
                    start.await()
                    Tyro.resetConfig()
                    Tyro.configure {
                        it.identifiers = acceptWidget
                        scan 'sc.tyro.bundle'
                    }
                    return Tyro.config().componentTypes
                } as Callable<Set<Class<sc.tyro.core.component.Component>>>)
            }
            ready.await()
            start.countDown()
            futures.each { Future<Set<Class<sc.tyro.core.component.Component>>> f ->
                assertThat(f.get(), contains(Widget))
            }
            assertThat(TyroConfig.scanExecutionCount(), is(concurrentBaseline + 1L))
        } finally {
            pool.shutdownNow()
        }
    }
}

