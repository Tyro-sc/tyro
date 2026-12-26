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
import org.mockito.InOrder
import org.openqa.selenium.JavascriptExecutor
import org.openqa.selenium.NoSuchElementException
import org.openqa.selenium.NoSuchFrameException
import org.openqa.selenium.WebDriver
import org.openqa.selenium.WebElement
import sc.tyro.core.ComponentException
import sc.tyro.core.MetaDataProvider
import sc.tyro.core.MetaInfo
import sc.tyro.core.Provider
import sc.tyro.core.Tyro
import sc.tyro.core.component.Component

import java.time.Duration

import static org.hamcrest.MatcherAssert.assertThat
import static org.hamcrest.Matchers.is
import static org.junit.jupiter.api.Assertions.assertThrows
import static org.mockito.ArgumentMatchers.anyString
import static org.mockito.Mockito.inOrder
import static org.mockito.Mockito.mock
import static org.mockito.Mockito.never
import static org.mockito.Mockito.times
import static org.mockito.Mockito.verify
import static org.mockito.Mockito.verifyNoInteractions
import static org.mockito.Mockito.when
import static org.mockito.Mockito.withSettings
import static sc.tyro.web.WebBundle.inFrame

@DisplayName('inFrame Unit Tests')
class InFrameUnitTest {

    @AfterEach
    void cleanup() {
        Tyro.resetConfig()
    }

    private static WebDriver mockWebDriver() {
        mock(WebDriver, withSettings().extraInterfaces(JavascriptExecutor))
    }

    @Test
    @DisplayName('Should switch into frame by CSS selector and restore parentFrame')
    void inFrameBySelectorSwitchesAndRestoresParentFrame() {
        WebDriver driver = mockWebDriver()
        WebDriver.TargetLocator targetLocator = mock(WebDriver.TargetLocator)
        WebElement frameElement = mock(WebElement)
        when(driver.switchTo()).thenReturn(targetLocator)
        when(((JavascriptExecutor) driver).executeScript(anyString())).thenReturn('[{"id":"outer-frame","node":"iframe"}]')
        when(driver.findElement(org.openqa.selenium.By.id('outer-frame'))).thenReturn(frameElement)

        Tyro.configure { it.provider = new SeleniumProvider(driver) }

        String result = inFrame('#outer-frame') {
            'inside-outer'
        }

        assertThat(result, is('inside-outer'))
        InOrder order = inOrder(targetLocator)
        order.verify(targetLocator).frame(frameElement)
        order.verify(targetLocator).parentFrame()
        verify(targetLocator, never()).defaultContent()
    }

    @Test
    @DisplayName('Should re-resolve selector on each polling attempt when an unnamed iframe is replaced')
    void inFrameBySelectorReResolvesWhenUnnamedFrameIsReplaced() {
        WebDriver driver = mockWebDriver()
        WebDriver.TargetLocator targetLocator = mock(WebDriver.TargetLocator)
        WebElement replacementElement = mock(WebElement)
        when(driver.switchTo()).thenReturn(targetLocator)
        when(((JavascriptExecutor) driver).executeScript(anyString()))
                .thenReturn('[{"id":"gen-1","node":"iframe"}]')
                .thenReturn('[{"id":"gen-2","node":"iframe"}]')
        when(driver.findElement(org.openqa.selenium.By.id('gen-1')))
                .thenThrow(new NoSuchElementException('removed unnamed iframe'))
        when(driver.findElement(org.openqa.selenium.By.id('gen-2')))
                .thenReturn(replacementElement)

        Tyro.configure {
            it.provider = new SeleniumProvider(driver)
            it.waitUntil = Duration.ofSeconds(1)
        }

        String result = inFrame('iframe.dynamic') { 'replaced' }

        assertThat(result, is('replaced'))
        InOrder order = inOrder(targetLocator)
        order.verify(targetLocator).frame(replacementElement)
        order.verify(targetLocator).parentFrame()
    }

    @Test
    @DisplayName('Should switch into frame by Component and restore parentFrame')
    void inFrameByComponentSwitchesAndRestoresParentFrame() {
        WebDriver driver = mockWebDriver()
        WebDriver.TargetLocator targetLocator = mock(WebDriver.TargetLocator)
        WebElement frameElement = mock(WebElement)
        when(driver.switchTo()).thenReturn(targetLocator)
        when(driver.findElement(org.openqa.selenium.By.id('frame-cmp'))).thenReturn(frameElement)

        SeleniumProvider provider = new SeleniumProvider(driver)
        Tyro.configure { it.provider = provider }

        MetaDataProvider meta = mock(MetaDataProvider)
        Component frame = new Component(provider, meta)
        when(meta.metaInfo(frame)).thenReturn(new MetaInfo(id: 'frame-cmp', node: 'iframe'))

        int result = inFrame(frame) { 42 }

        assertThat(result, is(42))
        InOrder order = inOrder(targetLocator)
        order.verify(targetLocator).frame(frameElement)
        order.verify(targetLocator).parentFrame()
    }

    @Test
    @DisplayName('Should poll for live frame element when a previously resolved Component is remounted with the same ID')
    void inFrameByComponentPollsLiveElementWhenRemountedWithSameId() {
        WebDriver driver = mockWebDriver()
        WebDriver.TargetLocator targetLocator = mock(WebDriver.TargetLocator)
        WebElement frameElement = mock(WebElement)
        when(driver.switchTo()).thenReturn(targetLocator)
        when(driver.findElement(org.openqa.selenium.By.id('remount-frame')))
                .thenThrow(new NoSuchElementException('temporarily removed'))
                .thenReturn(frameElement)

        SeleniumProvider provider = new SeleniumProvider(driver)
        Tyro.configure {
            it.provider = provider
            it.waitUntil = Duration.ofSeconds(1)
        }

        MetaDataProvider meta = mock(MetaDataProvider)
        Component frame = new Component(provider, meta)
        when(meta.metaInfo(frame)).thenReturn(new MetaInfo(id: 'remount-frame', node: 'iframe'))

        String result = inFrame(frame) { 'remounted' }

        assertThat(result, is('remounted'))
        verify(driver, times(2)).findElement(org.openqa.selenium.By.id('remount-frame'))
        InOrder order = inOrder(targetLocator)
        order.verify(targetLocator).frame(frameElement)
        order.verify(targetLocator).parentFrame()
    }

    @Test
    @DisplayName('Should switch into frame by index and restore parentFrame')
    void inFrameByIndexSwitchesAndRestoresParentFrame() {
        WebDriver driver = mockWebDriver()
        WebDriver.TargetLocator targetLocator = mock(WebDriver.TargetLocator)
        when(driver.switchTo()).thenReturn(targetLocator)

        Tyro.configure { it.provider = new SeleniumProvider(driver) }

        String result = inFrame(0) { 'by-index' }

        assertThat(result, is('by-index'))
        InOrder order = inOrder(targetLocator)
        order.verify(targetLocator).frame(0)
        order.verify(targetLocator).parentFrame()
    }

    @Test
    @DisplayName('Should unwind nested inFrame calls one level at a time via parentFrame')
    void nestedInFrameUnwindsOneLevelAtATime() {
        WebDriver driver = mockWebDriver()
        WebDriver.TargetLocator targetLocator = mock(WebDriver.TargetLocator)
        WebElement outerEl = mock(WebElement)
        WebElement innerEl = mock(WebElement)
        when(driver.switchTo()).thenReturn(targetLocator)
        when(((JavascriptExecutor) driver).executeScript(anyString()))
                .thenReturn('[{"id":"outer-id","node":"iframe"}]')
                .thenReturn('[{"id":"inner-id","node":"iframe"}]')
        when(driver.findElement(org.openqa.selenium.By.id('outer-id'))).thenReturn(outerEl)
        when(driver.findElement(org.openqa.selenium.By.id('inner-id'))).thenReturn(innerEl)

        Tyro.configure { it.provider = new SeleniumProvider(driver) }

        List<String> events = []
        inFrame('#outer') {
            events << 'outer-before'
            inFrame('#inner') {
                events << 'inner'
            }
            events << 'outer-after'
        }

        assertThat(events, is(['outer-before', 'inner', 'outer-after']))
        InOrder order = inOrder(targetLocator)
        order.verify(targetLocator).frame(outerEl)
        order.verify(targetLocator).frame(innerEl)
        order.verify(targetLocator, times(2)).parentFrame()
        verify(targetLocator, never()).defaultContent()
    }

    @Test
    @DisplayName('Should unwind all entered frames and rethrow when nested closure throws')
    void exceptionInsideNestedInFrameStillUnwindsAndRethrows() {
        WebDriver driver = mockWebDriver()
        WebDriver.TargetLocator targetLocator = mock(WebDriver.TargetLocator)
        when(driver.switchTo()).thenReturn(targetLocator)

        Tyro.configure { it.provider = new SeleniumProvider(driver) }

        IllegalStateException thrown = assertThrows(IllegalStateException) {
            inFrame(0) {
                inFrame(1) {
                    throw new IllegalStateException('inner boom')
                }
            }
        }

        assertThat(thrown.message, is('inner boom'))
        InOrder order = inOrder(targetLocator)
        order.verify(targetLocator).frame(0)
        order.verify(targetLocator).frame(1)
        order.verify(targetLocator, times(2)).parentFrame()
    }

    @Test
    @DisplayName('Should not call parentFrame when frame entry itself fails')
    void failedFrameEntryDoesNotCallParentFrame() {
        WebDriver driver = mockWebDriver()
        WebDriver.TargetLocator targetLocator = mock(WebDriver.TargetLocator)
        when(driver.switchTo()).thenReturn(targetLocator)
        when(targetLocator.frame(0)).thenThrow(new NoSuchFrameException('missing frame'))

        Tyro.configure { it.provider = new SeleniumProvider(driver) }

        assertThrows(NoSuchFrameException) {
            inFrame(0) { 'never' }
        }

        verify(targetLocator, never()).parentFrame()
    }

    @Test
    @DisplayName('Should fail with ComponentException when iframe component never becomes available')
    void unavailableFrameComponentDoesNotCallParentFrame() {
        WebDriver driver = mockWebDriver()
        WebDriver.TargetLocator targetLocator = mock(WebDriver.TargetLocator)
        when(driver.switchTo()).thenReturn(targetLocator)

        SeleniumProvider provider = new SeleniumProvider(driver)
        Tyro.configure {
            it.provider = provider
            it.waitUntil = Duration.ofMillis(100)
        }

        MetaDataProvider meta = mock(MetaDataProvider)
        Component frame = new Component(provider, meta)
        when(meta.metaInfo(frame)).thenThrow(new ComponentException('not found'))

        assertThrows(ComponentException) {
            inFrame(frame) { 'never' }
        }

        verify(targetLocator, never()).parentFrame()
    }

    @Test
    @DisplayName('Should reject invalid arguments without interacting with WebDriver')
    void invalidArgumentsFailFastWithoutSwitching() {
        WebDriver driver = mockWebDriver()
        SeleniumProvider provider = new SeleniumProvider(driver)
        Tyro.configure { it.provider = provider }
        Component frame = new Component(provider, mock(MetaDataProvider))

        assertThrows(IllegalArgumentException) { inFrame(null) { 'x' } }
        assertThrows(IllegalArgumentException) { provider.inFrame(null) { 'x' } }
        assertThrows(IllegalArgumentException) { inFrame((String) null) { 'x' } }
        assertThrows(IllegalArgumentException) { inFrame('   ') { 'x' } }
        assertThrows(IllegalArgumentException) { inFrame('#ok', null) }
        assertThrows(IllegalArgumentException) { inFrame((Component) null) { 'x' } }
        assertThrows(IllegalArgumentException) { inFrame(frame, null) }
        assertThrows(IllegalArgumentException) { inFrame(-1) { 'x' } }
        assertThrows(IllegalArgumentException) { inFrame(0, null) }

        verifyNoInteractions(driver)
    }

    @Test
    @DisplayName('Should fail fast with IllegalStateException when provider is not SeleniumProvider')
    void nonSeleniumProviderThrowsIllegalStateException() {
        Tyro.configure { it.provider = mock(Provider) }

        assertThrows(IllegalStateException) { inFrame('#frame') { 'x' } }
        assertThrows(IllegalStateException) { inFrame(0) { 'x' } }
    }
}
