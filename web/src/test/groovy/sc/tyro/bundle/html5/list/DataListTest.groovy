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
package sc.tyro.bundle.html5.list

import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import sc.tyro.core.ComponentException
import sc.tyro.core.component.ComboBox
import sc.tyro.web.TyroWebTestExtension

import static org.junit.jupiter.api.Assertions.assertThrows
import static sc.tyro.core.Tyro.*
import static sc.tyro.web.TyroWebTestExtension.BASE_URL

/**
 * @author David Avenante
 * @since 1.0.0
 */
@ExtendWith(TyroWebTestExtension)
@DisplayName("DataList Tests")
class DataListTest {
    @BeforeAll
    static void before() {
        visit BASE_URL + 'components.html'
    }

    @Test
    @DisplayName("Should have expected behaviours for DataList ComboBox")
    void dataList() {
        assert DataList in ComboBox

        ComboBox flavors = comboBox('Ice cream flavor')

        flavors.should {
            have label('Ice cream flavor')
            have placeholder('Choose a flavor')
            have 5.items
            have items('Chocolate', 'Coconut', 'Mint', 'van', 'Strawberry')
            be empty
            be valid
        }

        assert flavors.item('Chocolate').value() == 'Chocolate'
        assert flavors.item('van').value() == 'van'
        assert flavors.item('Chocolate').enabled()
        assert !flavors.item('Strawberry').enabled()

        ComboBox disabledComboBox = $('#disabled_combobox') as DataList

        flavors.select('Chocolate')
        flavors.should {
            have value('Chocolate')
            have selectedItem('Chocolate')
            be filled
        }
        // Shared datalist selection must not leak to another input sharing the same datalist
        assert disabledComboBox.items().every { !it.selected() }

        flavors.select('van')
        flavors.should {
            have value('van')
            have selectedItem('van')
        }

        flavors.select(flavors.item('Mint'))
        flavors.should {
            have value('Mint')
            have selectedItem('Mint')
        }

        // Free-text value not in datalist suggestions
        fill flavors with 'Pistachio'
        flavors.should {
            have value('Pistachio')
            be filled
        }
        assert flavors.items().every { !it.selected() }

        clear flavors
        flavors.should { be empty }

        // Selecting missing or disabled items fails
        assertThrows(ComponentException, { flavors.select('Unknown') })
        assertThrows(ComponentException, { flavors.select('Strawberry') })

        disabledComboBox.should { be disabled }
        assertThrows(ComponentException, { disabledComboBox.select('Chocolate') })

        // input[type=search][list] resolves as ComboBox via comboBox() factory
        ComboBox searchFlavors = comboBox('Search flavor')
        select(searchFlavors.item('Coconut'))
        searchFlavors.should {
            have value('Coconut')
            have selectedItem('Coconut')
        }
        assert flavors.items().every { !it.selected() }
        clear searchFlavors

        // Read-only ComboBox rejects select() without erasing its current value
        ComboBox readOnlyComboBox = $('#readonly_combobox') as DataList
        readOnlyComboBox.should {
            be readOnly
            have value('Chocolate')
        }
        assertThrows(ComponentException, { readOnlyComboBox.select('Mint') })
        readOnlyComboBox.should { have value('Chocolate') }

        // Non-ASCII datalist ID (CSS.escape) and empty-value option must not report selected when empty
        ComboBox dessert = comboBox('Dessert')
        assert dessert.items().every { !it.selected() }
        dessert.select('Brûlée')
        dessert.should {
            have value('Brûlée')
            have selectedItem('Brûlée')
        }
        clear dessert
        assert dessert.items().every { !it.selected() }
    }
}
