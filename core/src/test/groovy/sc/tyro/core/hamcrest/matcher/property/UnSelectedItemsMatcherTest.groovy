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

import org.hamcrest.MatcherAssert
import org.hamcrest.StringDescription
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import sc.tyro.core.component.Item
import sc.tyro.core.support.property.ItemSupport

import static org.hamcrest.MatcherAssert.assertThat
import static org.hamcrest.Matchers.is
import static org.junit.jupiter.api.Assertions.assertFalse
import static org.junit.jupiter.api.Assertions.assertThrows
import static org.mockito.Mockito.mock
import static org.mockito.Mockito.when
import static sc.tyro.core.hamcrest.Matchers.has
import static sc.tyro.core.hamcrest.Matchers.unSelectedItems

/**
 * @author David Avenante
 * @since 1.0.0
 */
@DisplayName("UnSelected Items Property Matcher")
class UnSelectedItemsMatcherTest {
    @Test
    @DisplayName("Should support matcher UnSelectedItems")
    void matcher() {
        ItemSupport cmp = mock(ItemSupport)
        Item item_1 = mock(Item)
        Item item_2 = mock(Item)
        Item item_3 = mock(Item)
        Item item_4 = mock(Item)

        when(item_1.value()).thenReturn('item_1_value')
        when(item_1.selected()).thenReturn(true)
        when(item_2.value()).thenReturn('item_2_value')
        when(item_2.selected()).thenReturn(true)
        when(item_3.value()).thenReturn('item_3_value')
        when(item_3.selected()).thenReturn(false)
        when(item_4.value()).thenReturn('item_4_value')
        when(item_4.selected()).thenReturn(false)

        when(cmp.item('item_1_value')).thenReturn(item_1)
        when(cmp.item('item_2_value')).thenReturn(item_2)
        when(cmp.item('item_3_value')).thenReturn(item_3)
        when(cmp.item('item_4_value')).thenReturn(item_4)
        when(cmp.items()).thenReturn([item_1, item_2, item_3, item_4])

        assertThat(cmp, has(unSelectedItems('item_3_value', 'item_4_value')))
        assertThat(cmp, has(unSelectedItems(item_3, item_4)))

        Error error = assertThrows(AssertionError, { assertThat(cmp, has(unSelectedItems('item_1_value', 'item_2_value'))) })
        MatcherAssert.assertThat(error.message, is('\nExpected: has unselected item(s) ["item_1_value", "item_2_value"]\n     but: has unselected item(s) ["item_3_value", "item_4_value"]'))

        error = assertThrows(AssertionError, { assertThat(cmp, has(unSelectedItems(item_1, item_2))) })
        MatcherAssert.assertThat(error.message, is('\nExpected: has unselected item(s) ["item_1_value", "item_2_value"]\n     but: has unselected item(s) ["item_3_value", "item_4_value"]'))
    }

    @Test
    @DisplayName("Should describe mismatch using only supplied parent unselected items")
    void statelessMismatchReporting() {
        ItemSupport parentA = mock(ItemSupport)
        ItemSupport parentB = mock(ItemSupport)
        Item selectedA = mock(Item)
        Item unselectedA = mock(Item)
        Item selectedB = mock(Item)
        Item unselectedB = mock(Item)
        when(selectedA.value()).thenReturn('selected_a')
        when(selectedA.selected()).thenReturn(true)
        when(unselectedA.value()).thenReturn('unselected_a')
        when(unselectedA.selected()).thenReturn(false)
        when(selectedB.value()).thenReturn('selected_b')
        when(selectedB.selected()).thenReturn(true)
        when(unselectedB.value()).thenReturn('unselected_b')
        when(unselectedB.selected()).thenReturn(false)
        when(parentA.items()).thenReturn([selectedA, unselectedA])
        when(parentB.items()).thenReturn([selectedB, unselectedB])

        UnSelectedItemsMatcher matcher = new UnSelectedItemsMatcher('expected')

        StringDescription beforeMatch = new StringDescription()
        matcher.describeMismatch(parentB, beforeMatch)
        assertThat(beforeMatch.toString(), is('has unselected item(s) ["unselected_b"]'))

        assertFalse(matcher.matches(parentA))

        StringDescription afterOtherParent = new StringDescription()
        matcher.describeMismatch(parentB, afterOtherParent)
        assertThat(afterOtherParent.toString(), is('has unselected item(s) ["unselected_b"]'))
    }
}
