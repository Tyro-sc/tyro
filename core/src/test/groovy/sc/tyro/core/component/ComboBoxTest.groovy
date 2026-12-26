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
package sc.tyro.core.component

import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import sc.tyro.core.ComponentException
import sc.tyro.core.component.field.Field
import sc.tyro.core.support.Selectable
import sc.tyro.core.support.property.ItemSupport

import static org.junit.jupiter.api.Assertions.assertThrows
import static org.mockito.Mockito.*

/**
 * @author David Avenante
 * @since 1.0.0
 */
@DisplayName("ComboBox Component Tests")
class ComboBoxTest {
    @Test
    @DisplayName("Should have expected inheritance")
    void inheritance() {
        assert ComboBox in Component
        assert ComboBox in Field
        assert ComboBox in ItemSupport
        assert ComboBox in Selectable
    }

    @Test
    @DisplayName("Should select enabled item by value or Item and reject invalid selections")
    void selectItem() {
        Item enabledItem = mock(Item)
        when(enabledItem.id()).thenReturn('opt_1')
        when(enabledItem.value()).thenReturn('Chocolate')
        when(enabledItem.enabled()).thenReturn(true)

        Item disabledItem = mock(Item)
        when(disabledItem.id()).thenReturn('opt_2')
        when(disabledItem.value()).thenReturn('Vanilla')
        when(disabledItem.enabled()).thenReturn(false)

        Item foreignItem = mock(Item)
        when(foreignItem.id()).thenReturn('opt_foreign')
        when(foreignItem.value()).thenReturn('Vanilla')
        when(foreignItem.enabled()).thenReturn(true)

        ComboBox comboBox = mock(ComboBox, CALLS_REAL_METHODS)
        doReturn('combo_1').when(comboBox).id()
        when(comboBox.items()).thenReturn([enabledItem, disabledItem])

        comboBox.select('Chocolate')
        verify(comboBox).value('Chocolate')

        comboBox.select(enabledItem)
        verify(comboBox, times(2)).value('Chocolate')

        assertThrows(ComponentException, { comboBox.select('Missing') })
        assertThrows(ComponentException, { comboBox.select('Vanilla') })
        assertThrows(ComponentException, { comboBox.select(foreignItem) })
        assertThrows(ComponentException, { comboBox.select((Item) null) })
        assertThrows(ComponentException, { comboBox.select((String[]) null) })
        assertThrows(ComponentException, { comboBox.select((Item[]) null) })
        assertThrows(ComponentException, { comboBox.select('Chocolate', 'Vanilla') })
        assertThrows(ComponentException, { comboBox.select(enabledItem, disabledItem) })

        // Different instance with the same non-null id should match contained item
        Item sameIdItem = mock(Item)
        when(sameIdItem.id()).thenReturn('opt_1')
        comboBox.select(sameIdItem)
        verify(comboBox, times(3)).value('Chocolate')

        when(comboBox.readOnly()).thenReturn(true)
        assertThrows(ComponentException, { comboBox.select('Chocolate') })
    }
}

