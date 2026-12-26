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

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import sc.tyro.bundle.html5.Button
import sc.tyro.bundle.html5.Div
import sc.tyro.core.ComponentException
import sc.tyro.core.Config
import sc.tyro.core.component.Component
import sc.tyro.web.internal.WebIdentifiers

import static org.hamcrest.MatcherAssert.assertThat
import static org.hamcrest.Matchers.containsString
import static org.hamcrest.Matchers.hasEntry
import static org.hamcrest.Matchers.is
import static org.hamcrest.Matchers.anEmptyMap
import static org.junit.jupiter.api.Assertions.assertThrows

/**
 * @author David Avenante
 * @since 1.8.0
 */
@DisplayName("Selenium Provider Selector Resolution Tests")
class SeleniumProviderSelectorTest {
    @AfterEach
    void cleanup() {
        sc.tyro.core.Tyro.resetConfig()
    }

    @Test
    @DisplayName("Should resolve selectors from TyroConfig.componentTypes and reflect rescanning")
    void resolveSelectorsFromComponentTypes() {
        sc.tyro.core.Tyro.configure {
            identifiers = new WebIdentifiers()
            scan()
        }
        assertThat(SeleniumProvider.findSelectorsFor(sc.tyro.core.component.Button), is(anEmptyMap()))

        sc.tyro.core.Tyro.config().scan('sc.tyro.bundle.html5')
        Map<Class, String> buttonSelectors = SeleniumProvider.findSelectorsFor(sc.tyro.core.component.Button)
        assertThat(buttonSelectors, hasEntry(Button, 'button,input[type=submit],input[type=button],input[type=reset],input[type=image]'))

        Map<Class, String> divSelectors = SeleniumProvider.findSelectorsFor(Div)
        assertThat(divSelectors, hasEntry(Div, 'div'))

        Map<Class, String> fileSelectors = SeleniumProvider.findSelectorsFor(sc.tyro.core.component.field.FileField)
        assertThat(fileSelectors, hasEntry(sc.tyro.bundle.html5.input.InputTypeFile, 'input[type=file]'))

        Map<Class, String> gaugeSelectors = SeleniumProvider.findSelectorsFor(sc.tyro.core.component.Gauge)
        assertThat(gaugeSelectors, hasEntry(sc.tyro.bundle.html5.Meter, 'meter'))

        Map<Class, String> progressBarSelectors = SeleniumProvider.findSelectorsFor(sc.tyro.core.component.ProgressBar)
        assertThat(progressBarSelectors, hasEntry(sc.tyro.bundle.html5.Progress, 'progress'))

        Map<Class, String> comboBoxSelectors = SeleniumProvider.findSelectorsFor(sc.tyro.core.component.ComboBox)
        assertThat(comboBoxSelectors, hasEntry(sc.tyro.bundle.html5.list.DataList, 'input[list]:not([type]),input[list][type=text],input[list][type=search],input[list][type=email],input[list][type=url],input[list][type=tel]'))

        Map<Class, String> dlSelectors = SeleniumProvider.findSelectorsFor(sc.tyro.core.component.DescriptionList)
        assertThat(dlSelectors, hasEntry(sc.tyro.bundle.html5.list.Dl, 'dl'))

        Map<Class, String> dtSelectors = SeleniumProvider.findSelectorsFor(sc.tyro.core.component.DescriptionTerm)
        assertThat(dtSelectors, hasEntry(sc.tyro.bundle.html5.list.Dt, 'dt'))

        Map<Class, String> ddSelectors = SeleniumProvider.findSelectorsFor(sc.tyro.core.component.DescriptionDetail)
        assertThat(ddSelectors, hasEntry(sc.tyro.bundle.html5.list.Dd, 'dd'))

        sc.tyro.core.Tyro.config().scan()
        assertThat(SeleniumProvider.findSelectorsFor(sc.tyro.core.component.Button), is(anEmptyMap()))
    }

    @Test
    @DisplayName("Should throw ComponentException for unannotated concrete component")
    void unannotatedComponentThrows() {
        ComponentException ex = assertThrows(ComponentException, {
            SeleniumProvider.findSelectorsFor(UnannotatedComponent)
        })
        assertThat(ex.message, containsString('Unable to find any component definition for:'))
    }

    static class UnannotatedComponent extends Component {}
}
