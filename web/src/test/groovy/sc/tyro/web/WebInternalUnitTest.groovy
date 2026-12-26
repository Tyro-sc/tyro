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
}
