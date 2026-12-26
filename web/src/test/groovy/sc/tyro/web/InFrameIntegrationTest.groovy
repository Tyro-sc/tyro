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
package sc.tyro.web

import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import sc.tyro.bundle.html5.Span
import sc.tyro.core.Config

import static org.hamcrest.MatcherAssert.assertThat
import static org.hamcrest.Matchers.is
import static org.junit.jupiter.api.Assertions.assertThrows
import static sc.tyro.core.Tyro.*
import static sc.tyro.web.TyroWebTestExtension.BASE_URL
import static sc.tyro.web.WebBundle.inFrame

@ExtendWith(TyroWebTestExtension)
@DisplayName('inFrame Integration Tests')
class InFrameIntegrationTest {

    @Test
    @DisplayName('Should execute Tyro actions and assertions inside single and nested iframes')
    void interactInsideSingleAndNestedIframes() {
        visit BASE_URL + 'iframe.html'

        heading('Top Level').should { be visible }

        String innerResult = inFrame('#outer-frame') {
            heading('Outer Frame').should { be visible }
            fill field('Outer Input') with 'hello-outer'
            clickOn button('Outer Action')
            ($('#outer-status') as Span).should { have text('Outer: hello-outer') }

            String nested = inFrame('#inner-frame') {
                heading('Inner Frame').should { be visible }
                fill field('Inner Input') with 'hello-inner'
                clickOn button('Inner Action')
                Span innerStatus = $('#inner-status') as Span
                innerStatus.should { have text('Inner: hello-inner') }
                return innerStatus.text()
            }

            // Back in outer frame after exiting inner frame
            ($('#outer-status') as Span).should { have text('Outer: hello-outer') }
            return nested
        }

        assertThat(innerResult, is('Inner: hello-inner'))

        // Back in top-level document after exiting outer frame
        clickOn button('Top Action')
        ($('#top-status') as Span).should { have text('Top clicked') }
    }

    @Test
    @DisplayName('Should support Component and index overloads for nested iframes')
    void supportComponentAndIndexOverloads() {
        visit BASE_URL + 'iframe.html'

        inFrame($('#outer-frame')) {
            heading('Outer Frame').should { be visible }
            inFrame(0) {
                heading('Inner Frame').should { be visible }
            }
            heading('Outer Frame').should { be visible }
        }

        heading('Top Level').should { be visible }
    }

    @Test
    @DisplayName('Should wait for a dynamically mounted iframe before switching')
    void waitForDynamicallyMountedIframe() {
        visit BASE_URL + 'iframe.html'

        clickOn button('Add Dynamic Frame')

        inFrame('#dynamic-frame') {
            heading('Inner Frame').should { be visible }
            fill field('Inner Input') with 'dynamic'
            clickOn button('Inner Action')
            ($('#inner-status') as Span).should { have text('Inner: dynamic') }
        }

        heading('Top Level').should { be visible }
    }

    @Test
    @DisplayName('Should restore top-level context after an exception inside a nested iframe')
    void recoverContextAfterExceptionInNestedIframe() {
        visit BASE_URL + 'iframe.html'

        IllegalStateException thrown = assertThrows(IllegalStateException) {
            inFrame('#outer-frame') {
                inFrame('#inner-frame') {
                    heading('Inner Frame').should { be visible }
                    throw new IllegalStateException('nested failure')
                }
            }
        }

        assertThat(thrown.message, is('nested failure'))
        clickOn button('Top Action')
        ($('#top-status') as Span).should { have text('Top clicked') }
    }

    @Test
    @DisplayName('Should inject registered scripts inside iframe contexts')
    void injectRegisteredScriptsInsideIframe() {
        Config.provider.registerScripts(
                "if (!document.getElementById('injected-marker')) { " +
                        "var s = document.createElement('span'); s.id = 'injected-marker'; " +
                        "s.textContent = 'injected'; document.body.appendChild(s); }"
        )
        visit BASE_URL + 'iframe.html'

        inFrame('#outer-frame') {
            ($('#injected-marker') as Span).should { have text('injected') }
            inFrame('#inner-frame') {
                ($('#injected-marker') as Span).should { have text('injected') }
            }
        }
    }
}
