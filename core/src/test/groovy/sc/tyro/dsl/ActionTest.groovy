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
package sc.tyro.dsl

import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import sc.tyro.core.*
import sc.tyro.core.component.*
import sc.tyro.core.component.field.RangeField
import sc.tyro.core.component.field.TextField
import sc.tyro.core.input.MouseModifiers
import sc.tyro.core.provider.ScreenshotProvider
import sc.tyro.core.support.Clearable
import sc.tyro.core.support.Selectable

import java.time.Duration

import static org.hamcrest.MatcherAssert.assertThat
import static org.hamcrest.Matchers.containsString
import static org.hamcrest.Matchers.is
import static org.junit.jupiter.api.Assertions.assertThrows
import static org.mockito.ArgumentMatchers.any
import static org.mockito.Mockito.*
import static sc.tyro.core.Config.*
import static sc.tyro.core.Tyro.*
import static sc.tyro.core.input.Key.*
import static sc.tyro.core.input.MouseModifiers.DOUBLE
import static sc.tyro.core.input.MouseModifiers.LEFT
import static sc.tyro.core.input.MouseModifiers.RIGHT
import static sc.tyro.core.input.MouseModifiers.SINGLE

/**
 * @author David Avenante
 * @since 1.0.0
 */
@DisplayName("Test actions on components")
class ActionTest {
    @BeforeEach
    void setUp() {
        provider = mock(Provider)
        screenshotProvider = spy(ScreenshotProvider)
    }

    @Test
    @DisplayName("Should visit")
    void visit() {
        verify(provider, times(0)).open('http://myUrl')

        visit('http://myUrl')

        verify(provider, times(1)).open('http://myUrl')
    }

    @Test
    @DisplayName("Should fill field")
    void fill() {
        TextField field = spy(TextField)

        fill field with 'Some value'

        verify(field, times(1)).value('Some value')
    }

    @Test
    @DisplayName("Should clear field")
    void clear() {
        Clearable clearable = spy(Clearable)

        clear clearable

        verify(clearable, times(1)).clear()
    }

    @Test
    @DisplayName("Should set")
    void set() {
        RangeField range = spy(RangeField)

        set range to 10

        verify(range, times(1)).value(10)
    }

    @Test
    @DisplayName("Should have on as placeholder")
    void on() {
        CheckBox checkBox = spy(CheckBox)

        assert on(checkBox).is(checkBox)
    }

    @Test
    @DisplayName("Should submit and reset a form")
    void submitAndReset() {
        Form form = spy(Form)

        Tyro.reset form // Explicit call to forbid Mockito reset method call
        verify(form, times(1)).reset()

        submit form
        verify(form, times(1)).submit()
    }

    @Test
    @DisplayName("Should check a checkable component")
    void check() {
        CheckBox checkBox_1 = mock(CheckBox)
        when(checkBox_1.enabled()).thenReturn(true)
        when(checkBox_1.checked()).thenReturn(false)

        CheckBox checkBox_2 = mock(CheckBox)
        when(checkBox_2.enabled()).thenReturn(true)
        when(checkBox_2.checked()).thenReturn(false)

        check checkBox_1, checkBox_2

        verify(checkBox_1, times(1)).click()
        verify(checkBox_2, times(1)).click()

        // Cannot check disabled component
        when(checkBox_1.enabled()).thenReturn(false)

        Exception ex = assertThrows(ComponentException, { check checkBox_1 })
        assertThat(ex.message, containsString('is disabled and cannot be checked'))

        // Cannot check already checked component
        when(checkBox_1.enabled()).thenReturn(true)
        when(checkBox_1.checked()).thenReturn(true)

        ex = assertThrows(ComponentException, { check checkBox_1 })
        assertThat(ex.message, containsString('is already checked and cannot be checked'))
    }

    @Test
    @DisplayName("Should uncheck a uncheckable component")
    void uncheck() {
        CheckBox checkBox_1 = mock(CheckBox)
        when(checkBox_1.enabled()).thenReturn(true)
        when(checkBox_1.checked()).thenReturn(true)

        CheckBox checkBox_2 = mock(CheckBox)
        when(checkBox_2.enabled()).thenReturn(true)
        when(checkBox_2.checked()).thenReturn(true)

        uncheck checkBox_1, checkBox_2

        verify(checkBox_1, times(1)).click()
        verify(checkBox_2, times(1)).click()

        // Cannot uncheck disabled component
        when(checkBox_1.enabled()).thenReturn(false)

        Exception ex = assertThrows(ComponentException, { uncheck checkBox_1 })
        assertThat(ex.message, containsString('is disabled and cannot be unchecked'))

        // Cannot uncheck already checked component
        when(checkBox_1.enabled()).thenReturn(true)
        when(checkBox_1.checked()).thenReturn(false)

        ex = assertThrows(ComponentException, { uncheck checkBox_1 })
        assertThat(ex.message, containsString('is already unchecked and cannot be unchecked'))
    }

    @Test
    @DisplayName("Should switch on a switchable component")
    void switchOn() {
        Switch switch_1 = mock(Switch)
        when(switch_1.enabled()).thenReturn(true)
        when(switch_1.on()).thenReturn(false)

        Switch switch_2 = mock(Switch)
        when(switch_2.enabled()).thenReturn(true)
        when(switch_2.on()).thenReturn(false)

        switchOn switch_1, switch_2

        verify(switch_1, times(1)).click()
        verify(switch_2, times(1)).click()

        // Cannot switch on disabled component
        when(switch_1.enabled()).thenReturn(false)

        Exception ex = assertThrows(ComponentException, { switchOn switch_1 })
        assertThat(ex.message, containsString('is disabled and cannot be switched on'))

        // Cannot switch on already switch on component
        when(switch_1.enabled()).thenReturn(true)
        when(switch_1.on()).thenReturn(true)

        ex = assertThrows(ComponentException, { switchOn switch_1 })
        assertThat(ex.message, containsString('is already switched on and cannot be switched on'))
    }

    @Test
    @DisplayName("Should switch off a un-switchable component")
    void switchOff() {
        Switch switch_1 = mock(Switch)
        when(switch_1.enabled()).thenReturn(true)
        when(switch_1.on()).thenReturn(true)

        Switch switch_2 = mock(Switch)
        when(switch_2.enabled()).thenReturn(true)
        when(switch_2.on()).thenReturn(true)

        switchOff switch_1, switch_2

        verify(switch_1, times(1)).click()
        verify(switch_2, times(1)).click()

        // Cannot switch off disabled component
        when(switch_1.enabled()).thenReturn(false)

        Exception ex = assertThrows(ComponentException, { switchOff switch_1 })
        assertThat(ex.message, containsString('is disabled and cannot be switched off'))

        // Cannot switch off already switch off component
        when(switch_1.enabled()).thenReturn(true)
        when(switch_1.on()).thenReturn(false)

        ex = assertThrows(ComponentException, { switchOff switch_1 })
        assertThat(ex.message, containsString('is already switched off and cannot be switched off'))
    }

    @Test
    @DisplayName("Should select an Item")
    void select() {
        Item item_1 = mock(Item)
        when(item_1.provider).thenReturn(provider)
        when(item_1.enabled()).thenReturn(true)

        Item item_2 = mock(Item)
        when(item_2.provider).thenReturn(provider)
        when(item_2.enabled()).thenReturn(true)

        select item_1, item_2

        verify(provider, times(1)).click(item_1, [LEFT, SINGLE], [CTRL])
        verify(provider, times(1)).click(item_2, [LEFT, SINGLE], [CTRL])

        // Cannot select disabled item
        when(item_1.enabled()).thenReturn(false)

        Exception ex = assertThrows(ComponentException, { select item_1 })
        assertThat(ex.message, containsString('is disabled and cannot be selected'))

        // Cannot select already selected item
        when(item_1.enabled()).thenReturn(true)
        when(item_1.selected()).thenReturn(true)

        ex = assertThrows(ComponentException, { select item_1 })
        assertThat(ex.message, containsString('is already selected and cannot be selected'))

        ex = assertThrows(ComponentException, { select item_1 })
        assertThat(ex.message, containsString('is already selected and cannot be selected'))
    }

    @Test
    @DisplayName("Should unselect an Item")
    void unselect() {
        Item item_1 = mock(Item)
        when(item_1.provider).thenReturn(provider)
        when(item_1.enabled()).thenReturn(true)
        when(item_1.selected()).thenReturn(true)

        Item item_2 = mock(Item)
        when(item_2.provider).thenReturn(provider)
        when(item_2.enabled()).thenReturn(true)
        when(item_2.selected()).thenReturn(true)

        unselect item_1, item_2

        verify(provider, times(1)).click(item_1, [LEFT, SINGLE], [CTRL])
        verify(provider, times(1)).click(item_2, [LEFT, SINGLE], [CTRL])

        // Cannot unselect disabled item
        when(item_1.enabled()).thenReturn(false)

        Exception ex = assertThrows(ComponentException, { unselect item_1 })
        assertThat(ex.message, containsString('is disabled and cannot be deselected'))

        // Cannot unselect already unselected item
        when(item_1.enabled()).thenReturn(true)
        when(item_1.selected()).thenReturn(false)

        ex = assertThrows(ComponentException, { unselect item_1 })
        assertThat(ex.message, containsString('is already unselected and cannot be deselected'))
    }

    @Test
    @DisplayName("Should select items in ListBox")
    void selectItemsInListBox() {
        ListBox listBox = mock(ListBox)

        Item item_1 = mock(Item)
        when(item_1.provider).thenReturn(provider)
        when(item_1.enabled()).thenReturn(true)
        when(item_1.value()).thenReturn("Item_1")

        Item item_2 = mock(Item)
        when(item_2.provider).thenReturn(provider)
        when(item_2.enabled()).thenReturn(true)
        when(item_2.value()).thenReturn("Item_2")

        Item item_3 = mock(Item)
        when(item_3.provider).thenReturn(provider)

        when(listBox.items()).thenReturn([item_1, item_2])
        when(listBox.contains(item_1)).thenReturn(true)
        when(listBox.contains(item_2)).thenReturn(true)

        listBox.select(item_1, item_2)
        verify(provider, times(1)).click(item_1, [LEFT, SINGLE] as Collection<MouseModifiers>, [CTRL])
        verify(provider, times(1)).click(item_2, [LEFT, SINGLE] as Collection<MouseModifiers>, [CTRL])

        listBox.select("Item_1", "Item_2")
        verify(provider, times(2)).click(item_1, [LEFT, SINGLE] as Collection<MouseModifiers>, [CTRL])
        verify(provider, times(2)).click(item_2, [LEFT, SINGLE] as Collection<MouseModifiers>, [CTRL])

        Exception ex = assertThrows(ComponentException, { listBox.select(item_3) })
        assertThat(ex.message, containsString('is not contained by'))

        ex = assertThrows(ComponentException, { listBox.select('Unknown') })
        assertThat(ex.message, containsString("Item with value 'Unknown' is not contained by"))
    }

    @Test
    @DisplayName("Should unselect items in ListBox")
    void unselectItemsInListBox() {
        ListBox listBox = mock(ListBox)

        Item item_1 = mock(Item)
        when(item_1.provider).thenReturn(provider)
        when(item_1.enabled()).thenReturn(true)
        when(item_1.selected()).thenReturn(true)
        when(item_1.value()).thenReturn("Item_1")

        Item item_2 = mock(Item)
        when(item_2.provider).thenReturn(provider)
        when(item_2.enabled()).thenReturn(true)
        when(item_2.selected()).thenReturn(true)
        when(item_2.value()).thenReturn("Item_2")

        Item item_3 = mock(Item)
        when(item_3.provider).thenReturn(provider)

        when(listBox.items()).thenReturn([item_1, item_2])
        when(listBox.contains(item_1)).thenReturn(true)
        when(listBox.contains(item_2)).thenReturn(true)

        listBox.unselect(item_1, item_2)
        verify(provider, times(1)).click(item_1, [LEFT, SINGLE] as Collection<MouseModifiers>, [CTRL])
        verify(provider, times(1)).click(item_2, [LEFT, SINGLE] as Collection<MouseModifiers>, [CTRL])

        listBox.unselect("Item_1", "Item_2")
        verify(provider, times(2)).click(item_1, [LEFT, SINGLE] as Collection<MouseModifiers>, [CTRL])
        verify(provider, times(2)).click(item_2, [LEFT, SINGLE] as Collection<MouseModifiers>, [CTRL])

        Exception ex = assertThrows(ComponentException, { listBox.unselect(item_3) })
        assertThat(ex.message, containsString('is not contained by'))

        ex = assertThrows(ComponentException, { listBox.unselect('Unknown') })
        assertThat(ex.message, containsString("Item with value 'Unknown' is not contained by"))
    }

    @Test
    @DisplayName("Should clear queued blocks when should() assertion fails")
    void shouldClearsBlocksOnFailure() {
        Duration previous = Config.waitUntil
        Config.waitUntil = Duration.ofMillis(50)
        try {
            Component cmp = new Component(provider, mock(MetaDataProvider))
            when(provider.enabled(cmp)).thenReturn(true)

            assertThrows(AssertionError, { cmp.should { be disabled } })
            assert cmp.blocks.isEmpty()

            // Subsequent should() on the same component must not re-run the stale failed matcher
            cmp.should { be enabled }
        } finally {
            Config.waitUntil = previous
        }
    }

    @Test
    @DisplayName("Should handle Component and interfaces safely in superClassOf")
    void superClassOfSafety() {
        assert Tyro.superClassOf(Component) == Component
        assert Tyro.superClassOf(Selectable) == Selectable
        assert Tyro.superClassOf(null) == null
    }

    @Test
    @DisplayName("Should delegate to mouse")
    void mouseDelegation() {
        Config.provider = provider
        Config.meta = mock(MetaDataProvider)

        Component cmp_1 = new Component()
        when(provider.enabled(cmp_1)).thenReturn(true)
        when(provider.visible(cmp_1)).thenReturn(true)

        Component cmp_2 = new Component()
        when(meta.metaInfo(any(Component))).thenReturn(new MetaInfo(id: '1', node: 'node'))

        clickOn cmp_1
        verify(provider, times(1)).click(cmp_1, [LEFT, SINGLE], [])

        doubleClickOn cmp_1
        verify(provider, times(1)).click(cmp_1, [LEFT, DOUBLE], [])

        rightClickOn cmp_1
        verify(provider, times(1)).click(cmp_1, [RIGHT, SINGLE], [])

        hoveringMouseOn cmp_1
        verify(provider, times(1)).mouseOver(cmp_1)

        drag cmp_1 on cmp_2
        verify(provider, times(1)).dragAndDrop(cmp_1, cmp_2)
    }

    @Test
    @DisplayName("Should fail to delegate to mouse if component has not expected state")
    void mouseDelegationFailure() {
        Config.provider = provider
        Config.meta = mock(MetaDataProvider)

        Component cmp = new Component()
        // Component is: unavailable, disabled and hidden
        when(meta.metaInfo(any(Component))).thenThrow(new ComponentException(""))
        when(provider.enabled(cmp)).thenReturn(false)
        when(provider.visible(cmp)).thenReturn(false)

        Exception ex = assertThrows(ComponentException, { clickOn cmp })
        assertThat(ex.message, is('Unable to click on unavailable component'))
        ex = assertThrows(ComponentException, { doubleClickOn cmp })
        assertThat(ex.message, is('Unable to double click on unavailable component'))

        // Component is now available
        when(meta.metaInfo(any(Component))).thenReturn(new MetaInfo(id: '1', node: 'node'))

        ex = assertThrows(ComponentException, { clickOn cmp })
        assertThat(ex.message, is('Unable to click on disabled component'))
        ex = assertThrows(ComponentException, { doubleClickOn cmp })
        assertThat(ex.message, is('Unable to double click on disabled component'))

        // Component is now enabled
        when(provider.enabled(cmp)).thenReturn(true)

        ex = assertThrows(ComponentException, { clickOn cmp })
        assertThat(ex.message, is('Unable to click on hidden component'))
        ex = assertThrows(ComponentException, { doubleClickOn cmp })
        assertThat(ex.message, is('Unable to double click on hidden component'))
    }

    @Test
    @DisplayName("Should delegate to Keyboard")
    void keyboardDelegation() {
        type 'Some input'
        verify(provider, times(1)).type(['Some input'])

        type CTRL
        verify(provider, times(1)).type([CTRL])

        type CTRL + SHIFT + DELETE
        verify(provider, times(1)).type([CTRL, SHIFT, DELETE])

        type CTRL + 'c'
        verify(provider, times(1)).type([CTRL, 'c'])
    }

    @Test
    @DisplayName("Should take a window screenshot")
    void windowScreenshot() {
        verify(screenshotProvider, times(0)).takeScreenshot('window', null)

        takeScreenshot('window')

        verify(screenshotProvider, times(1)).takeScreenshot('window', null)
    }

    @Test
    @DisplayName("Should take a component screenshot")
    void componentScreenshot() {
        Component cmp = new Component()
        verify(screenshotProvider, times(0)).takeScreenshot('component', cmp)

        takeScreenshot('component', cmp)

        verify(screenshotProvider, times(1)).takeScreenshot('component', cmp)
    }

    private static abstract class CustomSelectableItem extends Item implements sc.tyro.core.support.CustomSelectable {
    }

    @Test
    @DisplayName("Should delegate to CustomSelectable.selectSelf when supported and fall back otherwise")
    void customSelectableItem() {
        CustomSelectableItem handled = mock(CustomSelectableItem)
        when(handled.provider).thenReturn(provider)
        when(handled.enabled()).thenReturn(true)
        when(handled.selected()).thenReturn(false)
        when(handled.selectSelf()).thenReturn(true)

        select handled
        verify(handled, times(1)).selectSelf()
        verify(provider, never()).click(eq(handled), any(), any())

        CustomSelectableItem fallback = mock(CustomSelectableItem)
        when(fallback.provider).thenReturn(provider)
        when(fallback.enabled()).thenReturn(true)
        when(fallback.selected()).thenReturn(false)
        when(fallback.selectSelf()).thenReturn(false)

        select fallback
        verify(fallback, times(1)).selectSelf()
        verify(provider, times(1)).click(eq(fallback), any(), any())
    }

    @Test
    @DisplayName("Should use COMMAND on Mac and CTRL on non-Mac for OS modifier helpers")
    void osModifierHelpers() {
        String originalOs = System.getProperty('os.name')
        Item item = mock(Item)
        when(item.provider).thenReturn(provider)
        try {
            System.setProperty('os.name', 'Mac OS X')
            withOsModifierClickOn(item)
            verify(provider, times(1)).click(item, [LEFT, SINGLE], [COMMAND])

            withOsModifierType('a')
            verify(provider, times(1)).type([COMMAND, 'a'])

            System.setProperty('os.name', 'Linux')
            withOsModifierClickOn(item)
            verify(provider, times(1)).click(item, [LEFT, SINGLE], [CTRL])

            withOsModifierType('a')
            verify(provider, times(1)).type([CTRL, 'a'])
        } finally {
            System.setProperty('os.name', originalOs)
        }
    }

    @Test
    @DisplayName("Should fetch component.items() only once when selecting or unselecting multiple values or items")
    void selectAndUnselectFetchesItemsOnce() {
        ListBox listBox = mock(ListBox)
        Item item1 = mock(Item)
        Item item2 = mock(Item)
        when(item1.provider).thenReturn(provider)
        when(item2.provider).thenReturn(provider)
        when(item1.enabled()).thenReturn(true)
        when(item2.enabled()).thenReturn(true)
        when(item1.value()).thenReturn('v1')
        when(item2.value()).thenReturn('v2')
        when(listBox.items()).thenReturn([item1, item2])

        when(item1.selected()).thenReturn(false)
        when(item2.selected()).thenReturn(false)
        on listBox select 'v1', 'v2'
        verify(listBox, times(1)).items()

        reset(listBox)
        when(listBox.items()).thenReturn([item1, item2])
        on listBox select item1, item2
        verify(listBox, times(1)).items()

        reset(listBox)
        when(listBox.items()).thenReturn([item1, item2])
        when(item1.selected()).thenReturn(true)
        when(item2.selected()).thenReturn(true)
        on listBox unselect 'v1', 'v2'
        verify(listBox, times(1)).items()

        reset(listBox)
        when(listBox.items()).thenReturn([item1, item2])
        on listBox unselect item1, item2
        verify(listBox, times(1)).items()

        // GString value normalization and short-circuiting on first match
        String dynamic = 'first'
        Item gstringItem = mock(Item)
        Item untouchedItem = mock(Item)
        when(gstringItem.provider).thenReturn(provider)
        when(gstringItem.enabled()).thenReturn(true)
        when(gstringItem.selected()).thenReturn(false)
        when(gstringItem.value()).thenReturn("${dynamic}")
        when(untouchedItem.value()).thenReturn('second')
        reset(listBox)
        when(listBox.items()).thenReturn([gstringItem, untouchedItem])

        on listBox select 'first'
        verify(listBox, times(1)).items()
        verify(gstringItem, times(1)).value()
        verify(untouchedItem, never()).value()
    }
}