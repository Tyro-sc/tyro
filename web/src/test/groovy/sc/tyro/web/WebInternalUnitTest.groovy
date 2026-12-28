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
import org.openqa.selenium.WebDriver
import org.openqa.selenium.remote.RemoteWebElement
import sc.tyro.bundle.html5.Button
import sc.tyro.bundle.html5.Div
import sc.tyro.core.*
import sc.tyro.core.component.Component
import sc.tyro.web.internal.CachedMetaData
import sc.tyro.web.internal.DomIdProvider
import sc.tyro.web.internal.WebIdentifiers

import java.lang.annotation.Inherited
import java.lang.annotation.Retention
import java.lang.annotation.RetentionPolicy

import static org.hamcrest.MatcherAssert.assertThat
import static org.hamcrest.Matchers.*
import static org.junit.jupiter.api.Assertions.assertThrows
import static org.mockito.ArgumentMatchers.any
import static org.mockito.ArgumentMatchers.anyString
import static org.mockito.ArgumentMatchers.eq
import static org.mockito.Mockito.*

/**
 * Unit tests for web internals: DomIdProvider, CachedMetaData, WebIdentifiers, WebBundle, and SeleniumProvider helpers.
 */
@DisplayName("Web Internals Unit Tests")
class WebInternalUnitTest {
    @AfterEach
    void cleanup() {
        Tyro.resetConfig()
    }

    @Identifier
    @Inherited
    @Retention(RetentionPolicy.RUNTIME)
    @interface CustomIdentifier {
        String value() default ''
    }

    @CssIdentifier('div.parent')
    static class AnnotatedParent extends Component {}

    static class InheritedChild extends AnnotatedParent {}

    static class UnannotatedComponent extends Component {}

    @CustomIdentifier('custom')
    static class UnhandledIdentifierComponent extends Component {}

    static class CustomBy extends By {}

    @Test
    @DisplayName("Should handle single, missing, non-unique, and failing metaInfo lookups in DomIdProvider")
    void domIdProviderCases() {
        Provider provider = mock(Provider)
        Tyro.configure { it.provider = provider }
        By.ByExpression expr = By.expression('.item')

        DomIdProvider single = new DomIdProvider(expr, true)

        when(provider.metaInfo(expr)).thenReturn([new MetaInfo(id: 'id-1', node: 'DIV')])
        assertThat(single.metaInfos(), hasSize(1))

        when(provider.metaInfo(expr)).thenReturn([])
        ComponentException notFound = assertThrows(ComponentException, { single.metaInfos() })
        assertThat(notFound.message, containsString('not found'))

        when(provider.metaInfo(expr)).thenReturn([
                new MetaInfo(id: 'id-1', node: 'DIV'),
                new MetaInfo(id: 'id-2', node: 'DIV')
        ])
        ComponentException notUnique = assertThrows(ComponentException, { single.metaInfos() })
        assertThat(notUnique.message, containsString('is not unique: got 2'))

        DomIdProvider multiple = new DomIdProvider(expr, false)
        assertThat(multiple.metaInfos(), hasSize(2))

        when(provider.metaInfo(expr)).thenThrow(new RuntimeException('boom'))
        ComponentException wrapped = assertThrows(ComponentException, { single.metaInfos() })
        assertThat(wrapped.message, containsString('not found'))
        assertThat(wrapped.cause.message, is('boom'))
    }

    @Test
    @DisplayName("Should report actual matched type or unknown when CachedMetaData type check fails")
    void cachedMetaDataMismatch() {
        Provider provider = mock(Provider)
        Tyro.configure {
            it.provider = provider
            it.identifiers = new WebIdentifiers()
        }
        Config.componentTypes.addAll([Div, Button])

        IdProvider idProvider = mock(IdProvider)
        when(idProvider.metaInfos()).thenReturn([new MetaInfo(id: 'el-1', node: 'DIV')])

        // Mismatch where another registered component type matches (Div)
        when(provider.check(eq('el-1'), anyString())).thenReturn(false)
        when(provider.check('el-1', WebIdentifiers.identifyingExpression(Div))).thenReturn(true)

        CachedMetaData metaKnown = new CachedMetaData(idProvider: idProvider)
        ComponentException knownMismatch = assertThrows(ComponentException, { metaKnown.metaInfo(new Button()) })
        assertThat(knownMismatch.message, is("Expected a Button for component with id 'el-1', but was: Div"))

        // Mismatch where no registered component type matches
        when(provider.check(eq('el-1'), anyString())).thenReturn(false)

        CachedMetaData metaUnknown = new CachedMetaData(idProvider: idProvider)
        ComponentException unknownMismatch = assertThrows(ComponentException, { metaUnknown.metaInfo(new Button()) })
        assertThat(unknownMismatch.message, is("Expected a Button for component with id 'el-1', but was: unknown"))
    }

    @Test
    @DisplayName("Should resolve inherited identifiers and reject missing or unhandled @Identifier annotations")
    void webIdentifiersEdgeCases() {
        WebIdentifiers ids = new WebIdentifiers()
        assertThat(ids.hasIdentifier(InheritedChild), is(true))
        assertThat(WebIdentifiers.identifyingExpression(InheritedChild), containsString('div.parent'))

        ComponentException missing = assertThrows(ComponentException, {
            WebIdentifiers.identifyingExpression(UnannotatedComponent)
        })
        assertThat(missing.message, containsString('Missing @Identifier annotation on type'))

        ComponentException unhandled = assertThrows(ComponentException, {
            WebIdentifiers.identifyingExpression(UnhandledIdentifierComponent)
        })
        assertThat(unhandled.message, containsString('Missing handler for annotation type'))
    }

    @Test
    @DisplayName("Should apply customizer closure in WebBundle.init")
    void webBundleInitWithCustomizer() {
        WebDriver driver = mock(WebDriver, withSettings().extraInterfaces(org.openqa.selenium.JavascriptExecutor))
        TyroConfig cfg = WebBundle.init(driver) {
            waitUntil = 7.seconds
        }
        assertThat(cfg.waitUntil, is(equalTo(7.seconds)))
        assertThat(cfg.provider, instanceOf(SeleniumProvider))
        assertThat(cfg.screenshotProvider, instanceOf(SeleniumScreenshotProvider))
        assertThat(cfg.identifiers, instanceOf(WebIdentifiers))
    }

    @Test
    @DisplayName("Should convert By.id, reject unknown By subclasses, and forward sendKeys")
    void seleniumProviderHelpers() {
        WebDriver driver = mock(WebDriver, withSettings().extraInterfaces(org.openqa.selenium.JavascriptExecutor))
        SeleniumProvider sp = new SeleniumProvider(driver)

        // By.id conversion
        Div byIdComponent = sp.find(Div, By.id('my-div'))
        assertThat(byIdComponent, is(notNullValue()))

        // Unknown By subclass
        RuntimeException invalidBy = assertThrows(RuntimeException, {
            sp.find(Div, new CustomBy())
        })
        assertThat(invalidBy.message, is('Invalid By.xxx'))

        // sendKeys forwards to underlying WebElement
        RemoteWebElement remoteElement = mock(RemoteWebElement)
        when(driver.findElement(org.openqa.selenium.By.id('file-1'))).thenReturn(remoteElement)

        Component fileComp = mock(Component)
        when(fileComp.id()).thenReturn('file-1')

        sp.sendKeys(fileComp, '/tmp/example.txt')

        verify(remoteElement, times(1)).sendKeys('/tmp/example.txt')
    }

    @Test
    @DisplayName("Should pre-populate CachedMetaData in findAll(Class) to avoid extra WebDriver round-trips")
    void findAllClassAvoidsExtraRoundTrips() {
        WebDriver driver = mock(WebDriver, withSettings().extraInterfaces(org.openqa.selenium.JavascriptExecutor))
        org.openqa.selenium.JavascriptExecutor js = (org.openqa.selenium.JavascriptExecutor) driver
        SeleniumProvider sp = new SeleniumProvider(driver)
        Tyro.configure {
            it.provider = sp
            it.identifiers = new WebIdentifiers()
        }
        Config.componentTypes.add(Div)

        when(js.executeScript(anyString())).thenReturn('[{"id":"d1","node":"div"},{"id":"d2","node":"div"}]')

        List<Div> divs = sp.findAll(Div)
        assertThat(divs, hasSize(2))
        assertThat(divs[0].id(), is('d1'))
        assertThat(divs[1].id(), is('d2'))

        // Only the single initial metaInfos JS call should have been executed
        verify(js, times(1)).executeScript(anyString())
    }

    @Test
    @DisplayName("Should reuse preloaded MetaInfo in findAll(Class, By) without re-querying metaInfos")
    void findAllByReusesPreloadedMetaInfo() {
        WebDriver driver = mock(WebDriver, withSettings().extraInterfaces(org.openqa.selenium.JavascriptExecutor))
        org.openqa.selenium.JavascriptExecutor js = (org.openqa.selenium.JavascriptExecutor) driver
        SeleniumProvider sp = new SeleniumProvider(driver)
        Tyro.configure {
            it.provider = sp
            it.identifiers = new WebIdentifiers()
        }

        when(js.executeScript(anyString())).thenReturn(
                '[{"id":"d1","node":"div"},{"id":"d2","node":"div"}]',
                'true',
                'true'
        )

        List<Div> divs = sp.findAll(Div, By.expression('.box'))
        assertThat(divs, hasSize(2))
        assertThat(divs[0].id(), is('d1'))
        assertThat(divs[1].id(), is('d2'))

        // 1 metaInfos query + 2 type checks (no redundant per-element metaInfos re-queries)
        verify(js, times(3)).executeScript(anyString())
    }

    @Test
    @DisplayName("Should batch component type mismatch lookup into a single JS call for SeleniumProvider")
    void cachedMetaDataBatchesMismatchLookupOnSeleniumProvider() {
        WebDriver driver = mock(WebDriver, withSettings().extraInterfaces(org.openqa.selenium.JavascriptExecutor))
        org.openqa.selenium.JavascriptExecutor js = (org.openqa.selenium.JavascriptExecutor) driver
        SeleniumProvider sp = new SeleniumProvider(driver)
        Tyro.configure {
            it.provider = sp
            it.identifiers = new WebIdentifiers()
        }
        Config.componentTypes.addAll([Div, Button, sc.tyro.bundle.html5.Span, sc.tyro.bundle.html5.P])

        IdProvider idProvider = mock(IdProvider)
        when(idProvider.metaInfos()).thenReturn([new MetaInfo(id: 'el-1', node: 'div')])

        // 1st JS call: Button type check returns false; 2nd JS call: batched mismatch lookup returns 'Div'
        when(js.executeScript(anyString())).thenReturn('false', 'Div')

        CachedMetaData meta = new CachedMetaData(idProvider: idProvider)
        ComponentException ex = assertThrows(ComponentException, { meta.metaInfo(new Button()) })
        assertThat(ex.message, is("Expected a Button for component with id 'el-1', but was: Div"))

        // Only 2 JS calls total regardless of how many componentTypes are registered
        verify(js, times(2)).executeScript(anyString())
    }

    @Test
    @DisplayName("Should batch findAll(Class) across multiple concrete subclasses into a single JS round-trip")
    void findAllMultiSubclassBatchesIntoSingleRoundTrip() {
        WebDriver driver = mock(WebDriver, withSettings().extraInterfaces(org.openqa.selenium.JavascriptExecutor))
        org.openqa.selenium.JavascriptExecutor js = (org.openqa.selenium.JavascriptExecutor) driver
        SeleniumProvider sp = new SeleniumProvider(driver)
        Tyro.configure {
            it.provider = sp
            it.identifiers = new WebIdentifiers()
        }
        Config.componentTypes.addAll([
                sc.tyro.bundle.html5.heading.H1,
                sc.tyro.bundle.html5.heading.H2,
                sc.tyro.bundle.html5.heading.H3
        ])

        when(js.executeScript(anyString())).thenReturn('{"0":[{"id":"h1-1","node":"h1"}],"1":[],"2":[{"id":"h3-1","node":"h3"}]}')

        List<sc.tyro.core.component.Heading> headings = sp.findAll(sc.tyro.core.component.Heading)
        assertThat(headings, hasSize(2))
        assertThat(headings[0], instanceOf(sc.tyro.bundle.html5.heading.H1))
        assertThat(headings[0].id(), is('h1-1'))
        assertThat(headings[1], instanceOf(sc.tyro.bundle.html5.heading.H3))
        assertThat(headings[1].id(), is('h3-1'))

        verify(js, times(1)).executeScript(anyString())
    }

    @Test
    @DisplayName("Should combine scrollIntoView and optionInDropdown into a single JS round-trip during click")
    void clickCombinesScrollAndOptionCheck() {
        WebDriver driver = mock(WebDriver, withSettings().extraInterfaces(org.openqa.selenium.JavascriptExecutor))
        org.openqa.selenium.JavascriptExecutor js = (org.openqa.selenium.JavascriptExecutor) driver
        org.openqa.selenium.WebElement element = mock(org.openqa.selenium.WebElement)
        when(driver.findElement(org.openqa.selenium.By.id('opt-1'))).thenReturn(element)
        when(js.executeScript(anyString())).thenReturn('true')

        SeleniumProvider sp = new SeleniumProvider(driver)
        Component comp = mock(Component)
        when(comp.id()).thenReturn('opt-1')

        sp.click(comp, [sc.tyro.core.input.MouseModifiers.LEFT, sc.tyro.core.input.MouseModifiers.SINGLE], [])

        verify(element, times(1)).click()
        verify(js, times(1)).executeScript(anyString())
    }

    @Test
    @DisplayName("Should combine tyro.js and registeredScripts into a single bootstrap executeScript call")
    void executeCombinesBootstrapScripts() {
        WebDriver driver = mock(WebDriver, withSettings().extraInterfaces(org.openqa.selenium.JavascriptExecutor))
        org.openqa.selenium.JavascriptExecutor js = (org.openqa.selenium.JavascriptExecutor) driver
        SeleniumProvider sp = new SeleniumProvider(driver)
        sp.registerScripts('window.__a = 1;', 'window.__b = 2;')

        when(js.executeScript(anyString())).thenReturn('__TYRO_MISSING__', null, 'ok')

        assertThat(sp.eval(null, "'ok'"), is('ok'))
        // 1st: detect missing, 2nd: single combined bootstrap (tyro.js + all registeredScripts), 3rd: re-run expression
        org.mockito.ArgumentCaptor<String> scriptCaptor = org.mockito.ArgumentCaptor.forClass(String)
        verify(js, times(3)).executeScript((String) scriptCaptor.capture())
        String bootstrapScript = scriptCaptor.allValues[1]
        assertThat(bootstrapScript, containsString('return (async function() {'))
        assertThat(bootstrapScript, containsString('await (function() {'))
        assertThat(bootstrapScript, containsString('window.__a = 1;'))
        assertThat(bootstrapScript, containsString('window.__b = 2;'))
    }

    @Test
    @DisplayName("Should still validate @CssIdentifier when casting findAll results to a different component type")
    void genericFindAllByValidatesOnCast() {
        WebDriver driver = mock(WebDriver, withSettings().extraInterfaces(org.openqa.selenium.JavascriptExecutor))
        org.openqa.selenium.JavascriptExecutor js = (org.openqa.selenium.JavascriptExecutor) driver
        SeleniumProvider sp = new SeleniumProvider(driver)
        Tyro.configure {
            it.provider = sp
            it.identifiers = new WebIdentifiers()
        }
        Config.componentTypes.addAll([Div, Button])

        when(js.executeScript(anyString())).thenReturn(
                '[{"id":"d1","node":"div"}]',
                'false',
                'Div',
                '[{"id":"d2","node":"div"}]',
                'false',
                'Div'
        )

        List<Component> components = sp.findAll(Component, By.expression('div'))
        Button wrongType = components[0] as Button
        assertThat(wrongType.available(), is(false))

        // Selector-verified findAll(Div) must also revalidate when cast to a different type (Button)
        List<Div> divs = sp.findAll(Div)
        Button castFromDiv = divs[0] as Button
        assertThat(castFromDiv.available(), is(false))
        // Returned list must remain mutable for caller compatibility
        divs.clear()
        assertThat(divs, is(empty()))
    }

    @Test
    @DisplayName("Should still run custom @Identifier handler on findAll(Class) results")
    void customIdentifierNotPreVerifiedByCssQuery() {
        WebDriver driver = mock(WebDriver, withSettings().extraInterfaces(org.openqa.selenium.JavascriptExecutor))
        org.openqa.selenium.JavascriptExecutor js = (org.openqa.selenium.JavascriptExecutor) driver
        SeleniumProvider sp = new SeleniumProvider(driver)
        WebIdentifiers.factories[CustomIdentifier] = { CustomIdentifier ann -> "Boolean(it.dataset.custom === '${ann.value()}')" }
        try {
            Tyro.configure {
                it.provider = sp
                it.identifiers = new WebIdentifiers()
            }
            Config.componentTypes.add(UnhandledIdentifierComponent)

            when(js.executeScript(anyString())).thenReturn(
                    '[{"id":"c1","node":"div"}]',
                    'false',
                    null
            )

            List<UnhandledIdentifierComponent> found = sp.findAll(UnhandledIdentifierComponent)
            assertThat(found, hasSize(1))
            assertThat(found[0].available(), is(false))
        } finally {
            WebIdentifiers.factories.remove(CustomIdentifier)
        }
    }

    @Test
    @DisplayName("Should strip trailing semicolons in batched mismatch lookup and fall back on unhandled later @Identifier")
    void cachedMetaDataSemicolonAndUnhandledFallback() {
        WebDriver driver = mock(WebDriver, withSettings().extraInterfaces(org.openqa.selenium.JavascriptExecutor))
        org.openqa.selenium.JavascriptExecutor js = (org.openqa.selenium.JavascriptExecutor) driver
        SeleniumProvider sp = new SeleniumProvider(driver)
        Tyro.configure {
            it.provider = sp
            it.identifiers = new WebIdentifiers()
        }

        // Case 1: semicolon-terminated custom predicate must not produce 'if (...;)'
        WebIdentifiers.factories[CustomIdentifier] = { CustomIdentifier ann -> "Boolean(it.dataset.custom === '${ann.value()}');" }
        try {
            Config.componentTypes.addAll([Div, UnhandledIdentifierComponent])
            IdProvider idProvider = mock(IdProvider)
            when(idProvider.metaInfos()).thenReturn([new MetaInfo(id: 'el-1', node: 'div')])
            when(js.executeScript(anyString())).thenReturn('false', 'Div')

            CachedMetaData meta = new CachedMetaData(idProvider: idProvider)
            ComponentException ex = assertThrows(ComponentException, { meta.metaInfo(new Button()) })
            assertThat(ex.message, is("Expected a Button for component with id 'el-1', but was: Div"))

            org.mockito.ArgumentCaptor<String> captor = org.mockito.ArgumentCaptor.forClass(String)
            verify(js, times(2)).executeScript((String) captor.capture())
            assertThat(captor.allValues[1], not(containsString(';)')))
        } finally {
            WebIdentifiers.factories.remove(CustomIdentifier)
        }

        // Case 2: unhandled later @Identifier falls back to sequential lookup so earlier Div still matches
        reset(js)
        when(js.executeScript(anyString())).thenReturn('false', 'true')
        IdProvider idProvider2 = mock(IdProvider)
        when(idProvider2.metaInfos()).thenReturn([new MetaInfo(id: 'el-2', node: 'div')])
        CachedMetaData meta2 = new CachedMetaData(idProvider: idProvider2)
        ComponentException ex2 = assertThrows(ComponentException, { meta2.metaInfo(new Button()) })
        assertThat(ex2.message, is("Expected a Button for component with id 'el-2', but was: Div"))
    }

    @Test
    @DisplayName("Should scope findAll(Class, parent) directly in JS and skip post-hoc contains checks")
    void scopedFindAllByParent() {
        WebDriver driver = mock(WebDriver, withSettings().extraInterfaces(org.openqa.selenium.JavascriptExecutor))
        org.openqa.selenium.JavascriptExecutor js = (org.openqa.selenium.JavascriptExecutor) driver
        SeleniumProvider sp = new SeleniumProvider(driver)
        Tyro.configure {
            it.provider = sp
            it.identifiers = new WebIdentifiers()
        }
        Config.componentTypes.addAll([
                Button,
                sc.tyro.bundle.html5.heading.H1,
                sc.tyro.bundle.html5.heading.H2
        ])

        Component parent = mock(Component)
        when(parent.id()).thenReturn('form-1')

        // Single-selector scoped findAll(Button, parent)
        when(js.executeScript(anyString())).thenReturn('[{"id":"b1","node":"button"}]')
        List<Button> buttons = sp.findAll(Button, parent)
        assertThat(buttons, hasSize(1))
        assertThat(buttons[0].id(), is('b1'))

        org.mockito.ArgumentCaptor<String> captor = org.mockito.ArgumentCaptor.forClass(String)
        verify(js, times(1)).executeScript((String) captor.capture())
        assertThat(captor.value, containsString('"form-1"'))

        // Multi-subclass batched scoped findAll(Heading, parent)
        reset(js)
        when(js.executeScript(anyString())).thenReturn('{"0":[{"id":"h1-1","node":"h1"}],"1":[]}')
        List<sc.tyro.core.component.Heading> headings = sp.findAll(sc.tyro.core.component.Heading, parent)
        assertThat(headings, hasSize(1))
        assertThat(headings[0].id(), is('h1-1'))
        verify(js, times(1)).executeScript(anyString())

        // End-to-end findByText(text, Button, parent) filters directly in JS (1 round-trip, no Node.prototype.contains)
        reset(js)
        when(js.executeScript(anyString()))
                .thenReturn('{"0":[{"id":"b1","node":"button"}]}')
        Button found = Tyro.findByText('Save', Button, parent)
        assertThat(found.id(), is('b1'))
        org.mockito.ArgumentCaptor<String> findByTextCaptor = org.mockito.ArgumentCaptor.forClass(String)
        verify(js, times(1)).executeScript((String) findByTextCaptor.capture())
        assertThat(findByTextCaptor.value, containsString('metaInfosByProperty'))
        assertThat(findByTextCaptor.value, containsString('"form-1"'))
        assertThat(findByTextCaptor.value, containsString('"Save"'))
        assertThat(findByTextCaptor.value.contains('Node.prototype.contains'), is(false))

        // Custom user subclass falls back cleanly (returns null from findAllByProperty)
        Config.componentTypes.add(CustomLabelButton)
        try {
            assertThat(sp.findAllByProperty(sc.tyro.core.component.Button, 'text', 'Save', parent), is(nullValue()))
        } finally {
            Config.componentTypes.remove(CustomLabelButton)
        }

        // InputTypeNumber / InputTypeRange value() returns BigDecimal -> must fall back (return null)
        assertThat(sc.tyro.web.internal.PropertyExtractors.matcherFor(sc.tyro.bundle.html5.input.InputTypeNumber, 'value'), is(nullValue()))
        assertThat(sc.tyro.web.internal.PropertyExtractors.matcherFor(sc.tyro.bundle.html5.input.InputTypeRange, 'value'), is(nullValue()))
        // Li.value() maps to textContentTrim so item(...) uses single-round-trip path
        assertThat(sc.tyro.web.internal.PropertyExtractors.matcherFor(sc.tyro.bundle.html5.list.Li, 'value'), is('textContentTrim'))

        // Multiple matching Options with different IDs collapse in 1 round-trip without calling Option.value()/hashCode()
        Config.componentTypes.add(sc.tyro.bundle.html5.list.Option)
        try {
            reset(js)
            when(js.executeScript(anyString())).thenReturn('{"0":[{"id":"opt-1","node":"option"},{"id":"opt-2","node":"option"}]}')
            sc.tyro.core.component.Item foundItem = Tyro.findByValue('Canada', sc.tyro.core.component.Item, null)
            assertThat(foundItem.id(), is('opt-1'))
            verify(js, times(1)).executeScript(anyString())

            // Duplicate DOM ID signal (null from metaInfosByProperty) returns null to trigger fallback
            reset(js)
            when(js.executeScript(anyString())).thenReturn('null')
            assertThat(sp.findAllByProperty(sc.tyro.core.component.Item, 'value', 'Canada', null), is(nullValue()))
        } finally {
            Config.componentTypes.remove(sc.tyro.bundle.html5.list.Option)
        }

        // SeleniumProvider subclass overriding findAll() must fall back (return null from findAllByProperty)
        SeleniumProvider filteringProvider = new SeleniumProvider(driver) {
            @Override
            <T extends Component> List<T> findAll(Class<T> clazz) {
                Collections.emptyList()
            }
        }
        assertThat(filteringProvider.findAllByProperty(Button, 'text', 'Save', null), is(nullValue()))

        // Missing parent returns empty list without throwing
        Component missingParent = mock(Component)
        when(missingParent.id()).thenThrow(new ComponentException('not found'))
        assertThat(sp.findAll(Button, missingParent), is(empty()))
        assertThat(sp.findAllByProperty(Button, 'text', 'Save', missingParent), is(empty()))
    }

    @CssIdentifier('button.custom')
    static class CustomLabelButton extends Button {
        @Override
        String text() {
            'custom'
        }
    }

    @Test
    @DisplayName("Should check enabled and visible in one JS round-trip via interactiveState() on clickOn")
    void singleRoundTripClickStateCheck() {
        WebDriver driver = mock(WebDriver, withSettings().extraInterfaces(org.openqa.selenium.JavascriptExecutor, org.openqa.selenium.interactions.Interactive))
        org.openqa.selenium.JavascriptExecutor js = (org.openqa.selenium.JavascriptExecutor) driver
        org.openqa.selenium.WebElement element = mock(org.openqa.selenium.WebElement)
        when(driver.findElement(org.openqa.selenium.By.id('btn-1'))).thenReturn(element)

        SeleniumProvider sp = new SeleniumProvider(driver)
        Tyro.configure {
            it.provider = sp
            it.identifiers = new WebIdentifiers()
            waitUntil = java.time.Duration.ofMillis(50)
        }

        // Disabled button reports exact disabled error in single interactiveState check
        MetaInfo info = new MetaInfo(id: 'btn-1', node: 'button')
        Button btn = (Button) new Component(sp, new CachedMetaData(metaInfo: info, verifiedType: Button, idProvider: { [info] } as IdProvider)).asType(Button)

        when(js.executeScript(anyString())).thenReturn('disabled')
        ComponentException disabledEx = assertThrows(ComponentException, { Tyro.clickOn(btn) })
        assertThat(disabledEx.message, is('Unable to click on disabled component'))

        when(js.executeScript(anyString())).thenReturn('hidden')
        ComponentException hiddenEx = assertThrows(ComponentException, { Tyro.clickOn(btn) })
        assertThat(hiddenEx.message, is('Unable to click on hidden component'))

        // Happy path: 1 JS call for interactiveState + 1 JS call for click scroll/option check
        reset(js, element)
        when(driver.findElement(org.openqa.selenium.By.id('btn-1'))).thenReturn(element)
        when(js.executeScript(anyString())).thenReturn('ok', 'false')
        Tyro.clickOn(btn)
        verify(js, times(2)).executeScript(anyString())
        verify((org.openqa.selenium.interactions.Interactive) driver, times(1)).perform(anyCollection())

        // Missing component returns 'unavailable' without throwing from interactiveState
        Component missing = mock(Component)
        when(missing.id()).thenThrow(new ComponentException('not found'))
        assertThat(sp.interactiveState(missing), is('unavailable'))

        // Inline Mockito spy with stubbed enabled() = false must not be bypassed by interactiveState()
        reset(js)
        when(js.executeScript(anyString())).thenReturn('ok')
        Button spiedBtn = spy(btn)
        doReturn(false).when(spiedBtn).enabled()
        ComponentException spyDisabledEx = assertThrows(ComponentException, { Tyro.clickOn(spiedBtn) })
        assertThat(spyDisabledEx.message, is('Unable to click on disabled component'))

        // SeleniumProvider subclass overriding enabled(Component) must be respected
        SeleniumProvider ariaProvider = new SeleniumProvider(driver) {
            @Override
            boolean enabled(Component component) {
                return false
            }
        }
        Tyro.configure {
            it.provider = ariaProvider
            it.identifiers = new WebIdentifiers()
            waitUntil = java.time.Duration.ofMillis(50)
        }
        Button ariaBtn = (Button) new Component(ariaProvider, new CachedMetaData(metaInfo: info, verifiedType: Button, idProvider: { [info] } as IdProvider)).asType(Button)
        reset(js)
        when(js.executeScript(anyString())).thenReturn('ok')
        ComponentException ariaDisabledEx = assertThrows(ComponentException, { Tyro.clickOn(ariaBtn) })
        assertThat(ariaDisabledEx.message, is('Unable to click on disabled component'))

        // Groovy metaclass override on component instance must not be bypassed
        Button metaBtn = (Button) new Component(sp, new CachedMetaData(metaInfo: info, verifiedType: Button, idProvider: { [info] } as IdProvider)).asType(Button)
        metaBtn.metaClass.enabled = { false }
        reset(js)
        when(js.executeScript(anyString())).thenReturn('ok')
        ComponentException metaBtnDisabledEx = assertThrows(ComponentException, { Tyro.clickOn(metaBtn) })
        assertThat(metaBtnDisabledEx.message, is('Unable to click on disabled component'))

        // Groovy metaclass override on provider instance must not be bypassed
        SeleniumProvider metaProvider = new SeleniumProvider(driver)
        metaProvider.metaClass.enabled = { Component c -> false }
        Button metaProvBtn = (Button) new Component(metaProvider, new CachedMetaData(metaInfo: info, verifiedType: Button, idProvider: { [info] } as IdProvider)).asType(Button)
        reset(js)
        when(js.executeScript(anyString())).thenReturn('ok')
        ComponentException metaProvDisabledEx = assertThrows(ComponentException, { Tyro.clickOn(metaProvBtn) })
        assertThat(metaProvDisabledEx.message, is('Unable to click on disabled component'))
    }
}
