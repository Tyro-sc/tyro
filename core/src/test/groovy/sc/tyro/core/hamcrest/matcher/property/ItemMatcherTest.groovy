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

import org.hamcrest.StringDescription
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import sc.tyro.core.component.Item
import sc.tyro.core.support.property.ItemSupport

import static org.hamcrest.MatcherAssert.assertThat
import static org.hamcrest.Matchers.is
import static org.junit.jupiter.api.Assertions.assertFalse
import static org.junit.jupiter.api.Assertions.assertThrows
import static org.junit.jupiter.api.Assertions.assertTrue
import static org.mockito.Mockito.mock
import static org.mockito.Mockito.when
import static sc.tyro.core.hamcrest.Matchers.has
import static sc.tyro.core.hamcrest.Matchers.items

/**
 * @author David Avenante
 * @since 1.0.0
 */
@DisplayName("Item Property Matcher")
class ItemMatcherTest {
    @Test
    @DisplayName("Should support matcher Item")
    void matcher() {
        ItemSupport cmp = mock(ItemSupport)

        Item item_1 = mock(Item)
        when(item_1.value()).thenReturn('item_1')
        Item item_2 = mock(Item)
        when(item_2.value()).thenReturn('item_2')
        Item item_3 = mock(Item)
        when(item_3.value()).thenReturn('item_3')

        when(cmp.item('item_1')).thenReturn(item_1)
        when(cmp.item('item_2')).thenReturn(item_2)
        when(cmp.items()).thenReturn([item_1, item_2])

        assertThat(cmp, has(items('item_1', 'item_2')))
        assertThat(cmp, has(items(item_1, item_2)))

        Error error = assertThrows(AssertionError, { assertThat(cmp, has(items('item_1', 'item_3'))) })
        assertThat(error.message, is('\nExpected: has item(s) ["item_1", "item_3"]\n     but: has item(s) ["item_1", "item_2"]'))

        error = assertThrows(AssertionError, { assertThat(cmp, has(items(item_1, item_3))) })
        assertThat(error.message, is('\nExpected: has item(s) ["item_1", "item_3"]\n     but: has item(s) ["item_1", "item_2"]'))
    }

    @Test
    @DisplayName("Should reject unsupported types and describe mismatch for supplied component")
    void typeSafetyAndStatelessMismatch() {
        ItemMatcher matcher = new ItemMatcher('item_1')
        assertFalse(matcher.matches(new Object()))

        ItemSupport parentA = mock(ItemSupport)
        ItemSupport parentB = mock(ItemSupport)
        Item itemA = mock(Item)
        Item itemB = mock(Item)
        when(itemA.value()).thenReturn('item_a')
        when(itemB.value()).thenReturn('item_b')
        when(parentA.items()).thenReturn([itemA])
        when(parentB.items()).thenReturn([itemB])

        assertFalse(matcher.matches(parentA))

        StringDescription description = new StringDescription()
        matcher.describeMismatch(parentB, description)
        assertThat(description.toString(), is('has item(s) ["item_b"]'))
    }

    @Test
    @DisplayName("Should support repeated matching and defensive copy for both constructors")
    void retryAndDefensiveCopy() {
        ItemSupport cmp = mock(ItemSupport)
        Item item1 = mock(Item)
        Item item2 = mock(Item)
        Item item3 = mock(Item)
        when(item1.value()).thenReturn('item_1')
        when(item2.value()).thenReturn('item_2')
        when(item3.value()).thenReturn('item_3')

        // String... overload reused across failed then successful match
        ItemMatcher byValues = new ItemMatcher('item_1', 'item_2')
        when(cmp.items()).thenReturn([item1])
        assertFalse(byValues.matches(cmp))
        when(cmp.items()).thenReturn([item1, item2])
        assertTrue(byValues.matches(cmp))
        StringDescription valuesDesc = new StringDescription()
        byValues.describeTo(valuesDesc)
        assertThat(valuesDesc.toString(), is('item(s) ["item_1", "item_2"]'))

        // Item... overload reused across failed then successful match + defensive copy against array mutation
        Item[] expectedItems = [item1, item2] as Item[]
        ItemMatcher byItems = new ItemMatcher(expectedItems)
        expectedItems[0] = item3

        when(cmp.items()).thenReturn([item3, item2])
        assertFalse(byItems.matches(cmp))
        when(cmp.items()).thenReturn([item1, item2])
        assertTrue(byItems.matches(cmp))
        StringDescription itemsDesc = new StringDescription()
        byItems.describeTo(itemsDesc)
        assertThat(itemsDesc.toString(), is('item(s) ["item_1", "item_2"]'))
    }

    @Test
    @DisplayName("Should evaluate each element property once (O(N)) and respect duplicates")
    void linearPropertyEvaluationAndDuplicates() {
        List<CountingItem> actual = ['a', 'b', 'c', 'a'].collect { new CountingItem(it) }
        ItemSupport cmp = mock(ItemSupport)
        when(cmp.items()).thenReturn(actual as List<Item>)

        ItemMatcher matcher = new ItemMatcher('a', 'c', 'b', 'a')
        assertTrue(matcher.matches(cmp))
        actual.each { CountingItem item ->
            assertThat("value() should be called once for ${item.val}", item.calls, is(1))
        }

        // Duplicate mismatch: ['a', 'b', 'c', 'a'] vs ['a', 'b', 'c', 'b']
        ItemMatcher duplicateMismatch = new ItemMatcher('a', 'b', 'c', 'b')
        assertFalse(duplicateMismatch.matches(cmp))

        // Type-preserving equality: Integer 1 must not match String '1'
        Item intItem = mock(Item)
        when(intItem.value()).thenReturn(1)
        when(cmp.items()).thenReturn([intItem])
        assertFalse(new ItemMatcher('1').matches(cmp))

        // Groovy numeric equality: 1 == 1L and 1.0G == 1.00G
        Item longItem = mock(Item)
        when(longItem.value()).thenReturn(1L)
        assertTrue(new ItemMatcher(longItem).matches(cmp))

        Item decA = mock(Item)
        Item decB = mock(Item)
        when(decA.value()).thenReturn(1.0G)
        when(decB.value()).thenReturn(1.00G)
        when(cmp.items()).thenReturn([decA])
        assertTrue(new ItemMatcher(decB).matches(cmp))

        // Nullable property: null title must not match literal 'null'
        sc.tyro.core.support.property.RowSupport grid = mock(sc.tyro.core.support.property.RowSupport)
        sc.tyro.core.component.datagrid.Row nullRow = mock(sc.tyro.core.component.datagrid.Row)
        when(nullRow.title()).thenReturn(null)
        when(grid.rows()).thenReturn([nullRow])
        assertFalse(new RowMatcher('null').matches(grid))
    }

    static class CountingItem extends Item {
        final String val
        int calls = 0

        CountingItem(String val) {
            this.val = val
        }

        @Override
        Object value() {
            calls++
            val
        }

        @Override
        boolean selected() {
            false
        }
    }

    static class CaseInsensitiveItem extends Item {
        final String val

        CaseInsensitiveItem(String val) {
            this.val = val
        }

        @Override
        Object value() { val }

        @Override
        boolean selected() { false }

        @Override
        boolean equals(Object o) {
            o instanceof Item && String.valueOf(val).equalsIgnoreCase(String.valueOf(((Item) o).value()))
        }
    }

    static class LegacyItemMatcher extends CollectionPropertyMatcher<ItemSupport, Item> {
        LegacyItemMatcher(Item... items) {
            super(ItemSupport, Arrays.asList(items))
        }

        @Override
        protected List<Item> actualElements(ItemSupport component) { component.items() }

        @Override
        protected String elementLabel(Item element) { String.valueOf(element.value()) }

        @Override
        protected String propertyName() { 'legacy item(s)' }
    }

    @Test
    @DisplayName("Should preserve custom equals(), legacy CollectionPropertyMatcher subclasses, and array equality")
    void customEqualsLegacySubclassAndArrays() {
        ItemSupport cmp = mock(ItemSupport)

        // Custom equals() override (case-insensitive)
        Item actualUpper = new CountingItem('ABC')
        Item expectedLower = new CaseInsensitiveItem('abc')
        when(cmp.items()).thenReturn([actualUpper])
        assertTrue(new ItemMatcher(expectedLower).matches(cmp))

        // Legacy subclass not overriding comparisonKey()
        Item legacyActual = new CountingItem('x')
        Item legacyExpected = new CountingItem('x')
        when(cmp.items()).thenReturn([legacyActual])
        assertTrue(new LegacyItemMatcher(legacyExpected).matches(cmp))

        // Separate array instances with equal contents match via Groovy == and only evaluate value() once
        CountingItem arrActual = new CountingItem('unused') {
            @Override
            Object value() {
                calls++
                ['a', 'b'] as String[]
            }
        }
        Item arrExpected = mock(Item)
        when(arrExpected.value()).thenReturn(['a', 'b'] as String[])
        when(cmp.items()).thenReturn([arrActual as Item])
        assertTrue(new ItemMatcher(arrExpected).matches(cmp))
        assertThat(arrActual.calls, is(1))

        // Map-valued items (Groovy map.class reads 'class' entry, must use getClass())
        Item mapActual = mock(Item)
        Item mapExpected = mock(Item)
        when(mapActual.value()).thenReturn([code: 'a'])
        when(mapExpected.value()).thenReturn([code: 'a'])
        when(cmp.items()).thenReturn([mapActual])
        assertTrue(new ItemMatcher(mapExpected).matches(cmp))
    }
}
