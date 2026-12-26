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

import static org.hamcrest.MatcherAssert.assertThat
import static org.hamcrest.Matchers.*
import static org.mockito.Mockito.mock
import static org.mockito.Mockito.when

@DisplayName("Configuration Tests")
class ConfigTest {
    @BeforeEach
    void before() {
        Tyro.resetConfig()
    }

    @Test
    @DisplayName("Should set the provider and Identifier")
    void provider() {
        assertThat(Config.provider, is(nullValue()))
        assertThat(Config.identifiers, is(nullValue()))

        Provider provider = mock(Provider)
        Identifiers identifiers = mock(Identifiers)

        Config.provider = provider
        Config.identifiers = identifiers

        assertThat(Config.provider, is(equalTo(provider)))
        assertThat(Config.identifiers, is(equalTo(identifiers)))
    }

    @Test
    @DisplayName("Should change the waitUntil Duration")
    void duration() {
        assertThat(Config.waitUntil, is(equalTo(2.seconds)))

        Config.waitUntil = 10.seconds

        assertThat(Config.waitUntil, is(equalTo(10.seconds)))
    }

    @Test
    @DisplayName("Should add Components")
    void componentTypes() {
        assertThat(Config.componentTypes, is(empty()))

        Identifiers identifiers = mock(Identifiers)
        when(identifiers.hasIdentifier(Widget)).thenReturn(true)
        Config.identifiers = identifiers

        Config.scan("sc.tyro.bundle")

        assertThat(Config.componentTypes, hasSize(1))

        Config.scan()

        assertThat(Config.componentTypes, is(empty()))

        Config.componentTypes.add(Widget)
        assertThat(Config.componentTypes, hasSize(1))
        Config.componentTypes.clear()
        assertThat(Config.componentTypes, is(empty()))
    }

    @Test
    @DisplayName("Should have NullScreenshot provider as default screenshot provider")
    void screenshotProvider() {
        assertThat(Config.screenshotProvider, instanceOf(NullScreenshotProvider))
    }

    @Test
    @DisplayName("Should get and set scannedPackages via legacy Config")
    void scannedPackages() {
        assertThat(Config.scannedPackages, is(nullValue()))

        Config.scannedPackages = ['sc.tyro.one', 'sc.tyro.two'] as String[]
        assertThat(Config.scannedPackages, arrayContaining('sc.tyro.one', 'sc.tyro.two'))

        Config.scannedPackages = null
        assertThat(Config.scannedPackages, is(nullValue()))
    }
}

