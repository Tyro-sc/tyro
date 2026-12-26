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
}
