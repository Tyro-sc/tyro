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
import sc.tyro.core.component.DescriptionDetail
import sc.tyro.core.component.DescriptionList
import sc.tyro.core.component.DescriptionTerm

import static org.hamcrest.MatcherAssert.assertThat
import static org.hamcrest.Matchers.is
import static org.junit.jupiter.api.Assertions.assertThrows
import static org.mockito.Mockito.mock
import static org.mockito.Mockito.when
import static sc.tyro.core.hamcrest.Matchers.*

/**
 * @author David Avenante
 * @since 1.8.0
 */
@DisplayName("DescriptionList Property Matchers")
class DescriptionListMatcherTest {
    @Test
    @DisplayName("Should support TermMatcher and TermSizeMatcher")
    void termMatchers() {
        DescriptionList dl = mock(DescriptionList)
        DescriptionTerm t1 = mock(DescriptionTerm)
        DescriptionTerm t2 = mock(DescriptionTerm)
        when(t1.text()).thenReturn('Order ID')
        when(t2.text()).thenReturn('Status')
        when(dl.terms()).thenReturn([t1, t2])

        assertThat(dl, has(terms('Order ID', 'Status')))
        assertThat(dl, has(terms(t1, t2)))
        assertThat(dl, has(new TermSizeMatcher(2)))

        Error error = assertThrows(AssertionError, { assertThat(dl, has(terms('Order ID'))) })
        assertThat(error.message, is('\nExpected: has term(s) ["Order ID"]\n     but: has term(s) ["Order ID", "Status"]'))

        error = assertThrows(AssertionError, { assertThat(dl, has(terms('Order ID', 'Order ID'))) })
        assertThat(error.message, is('\nExpected: has term(s) ["Order ID", "Order ID"]\n     but: has term(s) ["Order ID", "Status"]'))

        error = assertThrows(AssertionError, { assertThat(dl, has(new TermSizeMatcher(3))) })
        assertThat(error.message, is('\nExpected: has 3 term(s)\n     but: has 2 term(s)'))
    }

    @Test
    @DisplayName("Should support DescriptionMatcher and DescriptionsMatcher")
    void descriptionMatchers() {
        DescriptionList dl = mock(DescriptionList)
        DescriptionDetail d1 = mock(DescriptionDetail)
        DescriptionDetail d2 = mock(DescriptionDetail)
        when(d1.text()).thenReturn('Express')
        when(d2.text()).thenReturn('Gift')
        when(dl.description('Tags')).thenReturn(d1)
        when(dl.descriptions('Tags')).thenReturn([d1, d2])
        when(dl.description('Missing')).thenReturn(null)
        when(dl.descriptions('Missing')).thenReturn([])

        assertThat(dl, has(description('Tags', 'Express')))
        assertThat(dl, has(descriptions('Tags', 'Express', 'Gift')))
        assertThat(dl, has(descriptions('Tags', d1, d2)))

        Error error = assertThrows(AssertionError, { assertThat(dl, has(description('Tags', 'Standard'))) })
        assertThat(error.message, is('\nExpected: has description for "Tags" "Standard"\n     but: has description for "Tags" "Express"'))

        error = assertThrows(AssertionError, { assertThat(dl, has(description('Missing', 'Any'))) })
        assertThat(error.message, is('\nExpected: has description for "Missing" "Any"\n     but: has description for "Missing" null'))

        error = assertThrows(AssertionError, { assertThat(dl, has(descriptions('Tags', 'Express'))) })
        assertThat(error.message, is('\nExpected: has description(s) for \'Tags\' ["Express"]\n     but: has description(s) for \'Tags\' ["Express", "Gift"]'))

        error = assertThrows(AssertionError, { assertThat(dl, has(descriptions('Tags', 'Express', 'Express'))) })
        assertThat(error.message, is('\nExpected: has description(s) for \'Tags\' ["Express", "Express"]\n     but: has description(s) for \'Tags\' ["Express", "Gift"]'))
    }
}
