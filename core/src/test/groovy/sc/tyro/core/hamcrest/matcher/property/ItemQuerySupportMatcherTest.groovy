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
package sc.tyro.core.hamcrest.matcher.property

import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import sc.tyro.core.component.Item
import sc.tyro.core.support.property.ItemQuerySupport

import static org.hamcrest.MatcherAssert.assertThat
import static org.hamcrest.Matchers.is
import static org.junit.jupiter.api.Assertions.assertThrows
import static org.mockito.Mockito.*
import static sc.tyro.core.hamcrest.Matchers.*

@DisplayName("ItemQuerySupport Fast-Path Matcher Tests")
class ItemQuerySupportMatcherTest {

    @Test
    @DisplayName("Should delegate selected/unselected/disabled item matchers to ItemQuerySupport without scanning items()")
    void itemQuerySupportFastPaths() {
        Item selected = mock(Item)
        when(selected.value()).thenReturn('A')
        Item unselected = mock(Item)
        when(unselected.value()).thenReturn('B')
        Item disabled = mock(Item)
        when(disabled.value()).thenReturn('C')

        ItemQuerySupport cmp = mock(ItemQuerySupport)
        when(cmp.selectedItems()).thenReturn([selected])
        when(cmp.unselectedItems()).thenReturn([unselected])
        when(cmp.disabledItems()).thenReturn([disabled])
        when(cmp.selectedItemValues()).thenReturn(['A'])
        when(cmp.unselectedItemValues()).thenReturn(['B'])
        when(cmp.disabledItemValues()).thenReturn(['C'])

        assertThat(cmp, has(selectedItem('A')))
        assertThat(cmp, has(selectedItems('A')))
        assertThat(cmp, has(1.selectedItems))

        assertThat(cmp, has(unSelectedItem('B')))
        assertThat(cmp, has(unSelectedItems('B')))
        assertThat(cmp, has(1.unSelectedItems))

        assertThat(cmp, has(disabledItem('C')))
        assertThat(cmp, has(disabledItems('C')))
        assertThat(cmp, has(1.disabledItems))

        verify(cmp, never()).items()
        verify(selected, never()).selected()
        verify(selected, never()).value()
        verify(unselected, never()).selected()
        verify(unselected, never()).value()
        verify(disabled, never()).enabled()
        verify(disabled, never()).value()

        // Item... overloads must use real Item lists (not DummyItem) to preserve identity/subtype equals()
        assertThat(cmp, has(selectedItems(selected)))
        assertThat(cmp, has(unSelectedItems(unselected)))
        assertThat(cmp, has(disabledItems(disabled)))
        verify(cmp, times(1)).selectedItems()
        verify(cmp, times(1)).unselectedItems()
        verify(cmp, times(1)).disabledItems()
    }

    @Test
    @DisplayName("Should handle empty results null-safely and reuse size matchers statelessly across components")
    void emptyAndStatelessMatcherReuse() {
        ItemQuerySupport empty = mock(ItemQuerySupport)
        when(empty.selectedItems()).thenReturn([])
        when(empty.unselectedItems()).thenReturn([])
        when(empty.disabledItems()).thenReturn([])
        when(empty.selectedItemValues()).thenReturn([])
        when(empty.unselectedItemValues()).thenReturn([])
        when(empty.disabledItemValues()).thenReturn([])

        ItemQuerySupport one = mock(ItemQuerySupport)
        when(one.selectedItemValues()).thenReturn(['A'])
        when(one.disabledItemValues()).thenReturn(['A'])

        assertThrows(AssertionError, { assertThat(empty, has(selectedItem('A'))) })
        assertThrows(AssertionError, { assertThat(empty, has(unSelectedItem('A'))) })
        assertThrows(AssertionError, { assertThat(empty, has(disabledItem('A'))) })

        def selectedSizeMatcher = 1.selectedItems
        assertThat(one, has(selectedSizeMatcher))
        AssertionError err1 = assertThrows(AssertionError, { assertThat(empty, has(selectedSizeMatcher)) })
        assertThat(err1.message.contains('has 0 selected item(s)'), is(true))

        def disabledSizeMatcher = 1.disabledItems
        assertThat(one, has(disabledSizeMatcher))
        AssertionError err2 = assertThrows(AssertionError, { assertThat(empty, has(disabledSizeMatcher)) })
        assertThat(err2.message.contains('has 0 disabled item(s)'), is(true))
    }

    @Test
    @DisplayName("Should use visibleItemValues() / visibleItems() fast paths in VisibleItemMatcher and VisibleItemsMatcher")
    void visibleItemsFastPath() {
        Item visible = mock(Item)
        when(visible.value()).thenReturn('V1')

        def cmp = new VisibleListStub([visible], ['V1'])
        assertThat(cmp, has(visibleItem('V1')))
        assertThat(cmp, has(visibleItems('V1')))
        assertThat(cmp, has(1.visibleItems))
        assertThat(cmp.itemsCalled, is(false))
        assertThat(cmp.visibleItemsCalled, is(false))
        verify(visible, never()).visible()
        verify(visible, never()).value()

        // Item... overload uses real visibleItems() to preserve custom equals()
        assertThat(cmp, has(visibleItems(visible)))
        assertThat(cmp.visibleItemsCalled, is(true))
    }

    private static class VisibleListStub implements sc.tyro.core.support.property.ItemSupport {
        final List<Item> visible
        final List<String> visibleValues
        boolean itemsCalled = false
        boolean visibleItemsCalled = false

        VisibleListStub(List<Item> visible, List<String> visibleValues) {
            this.visible = visible
            this.visibleValues = visibleValues
        }

        List<Item> visibleItems() {
            visibleItemsCalled = true
            visible
        }

        List<String> visibleItemValues() {
            visibleValues
        }

        @Override
        List<Item> items() {
            itemsCalled = true
            visible
        }

        @Override
        Item item(String value) {
            visible.find { it.value() == value }
        }
    }
}
