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
import sc.tyro.core.component.datagrid.Row
import sc.tyro.core.support.property.FooterSupport

import static org.hamcrest.MatcherAssert.assertThat
import static org.hamcrest.Matchers.is
import static org.junit.jupiter.api.Assertions.assertThrows
import static org.mockito.Mockito.mock
import static org.mockito.Mockito.when
import static sc.tyro.core.hamcrest.Matchers.footerRows
import static sc.tyro.core.hamcrest.Matchers.has

/**
 * @author David Avenante
 * @since 1.8.0
 */
@DisplayName("Footer Row Property Matchers")
class FooterRowMatcherTest {
    @Test
    @DisplayName("Should support FooterRowMatcher")
    void matcher() {
        FooterSupport cmp = mock(FooterSupport)

        Row row_1 = mock(Row)
        when(row_1.title()).thenReturn('Subtotal')
        Row row_2 = mock(Row)
        when(row_2.title()).thenReturn('Total')
        Row row_3 = mock(Row)
        when(row_3.title()).thenReturn('Grand Total')

        when(cmp.footerRows()).thenReturn([row_1, row_2])

        assertThat(cmp, has(footerRows('Subtotal', 'Total')))
        assertThat(cmp, has(footerRows(row_1, row_2)))

        Error error = assertThrows(AssertionError, { assertThat(cmp, has(footerRows('Subtotal', 'Grand Total'))) })
        assertThat(error.message, is('\nExpected: has footer row(s) ["Subtotal", "Grand Total"]\n     but: has footer row(s) ["Subtotal", "Total"]'))

        error = assertThrows(AssertionError, { assertThat(cmp, has(footerRows(row_1, row_3))) })
        assertThat(error.message, is('\nExpected: has footer row(s) ["Subtotal", "Grand Total"]\n     but: has footer row(s) ["Subtotal", "Total"]'))
    }

    @Test
    @DisplayName("Should support FooterRowSizeMatcher")
    void sizeMatcher() {
        FooterSupport cmp = mock(FooterSupport)

        when(cmp.footerRows()).thenReturn([mock(Row), mock(Row)])

        assertThat(cmp, has(2.footerRows))

        Error error = assertThrows(AssertionError, { assertThat(cmp, has(3.footerRows)) })
        assertThat(error.message, is('\nExpected: has 3 footer row(s)\n     but: has 2 footer row(s)'))
    }
}
