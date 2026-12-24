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
import sc.tyro.core.component.DescriptionDetail
import sc.tyro.core.component.DescriptionList
import sc.tyro.core.component.DescriptionTerm
import sc.tyro.web.TyroWebTestExtension

import static sc.tyro.core.Tyro.*
import static sc.tyro.web.TyroWebTestExtension.BASE_URL

/**
 * @author David Avenante
 * @since 1.0.0
 */
@ExtendWith(TyroWebTestExtension)
@DisplayName("DescriptionList Tests")
class DlTest {
    @BeforeAll
    static void before() {
        visit BASE_URL + 'components.html'
    }

    @Test
    @DisplayName("Should have expected behaviours for Dl, Dt, and Dd")
    void descriptionList() {
        assert Dl in DescriptionList
        assert Dt in DescriptionTerm
        assert Dd in DescriptionDetail

        DescriptionList emptyDl = $('#empty_description_list') as Dl
        emptyDl.should { be empty }
        assert emptyDl.terms().empty
        assert emptyDl.descriptions('Order ID').empty
        assert emptyDl.description('Order ID') == null

        DescriptionList dl = $('#description_list') as Dl
        dl.should { be filled }

        // Direct and div-wrapped terms only (nested <dl> term must not leak)
        assert dl.terms()*.text() == ['Order ID', 'Tags', 'Color', 'Colour', 'Status', 'Details']
        assert dl.term('Order ID').text() == 'Order ID'
        assert dl.term('Inner Term') == null

        // Single dd
        dl.description('Order ID').should { have text('#1234') }

        // Multiple dd for a single dt
        assert dl.descriptions('Tags')*.text() == ['Express', 'Gift']
        assert dl.description('Tags').text() == 'Express'

        // Multiple dt sharing a dd
        assert dl.description('Color').text() == 'Blue'
        assert dl.description('Colour').text() == 'Blue'

        // div-wrapped dt/dd group
        dl.description('Status').should { have text('Shipped') }

        // Unknown term
        assert dl.descriptions('Missing').empty
        assert dl.description('Missing') == null

        // Nested dl works independently
        DescriptionList nested = $('#nested_description_list') as Dl
        assert nested.terms()*.text() == ['Inner Term']
        nested.description('Inner Term').should { have text('Inner Detail') }
    }
}
