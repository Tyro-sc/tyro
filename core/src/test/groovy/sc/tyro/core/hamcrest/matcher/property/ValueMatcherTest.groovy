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
import sc.tyro.core.support.property.ValueSupport

import static org.hamcrest.MatcherAssert.assertThat
import static org.hamcrest.Matchers.greaterThan
import static org.hamcrest.Matchers.is
import static org.junit.jupiter.api.Assertions.assertThrows
import static org.mockito.Mockito.mock
import static org.mockito.Mockito.when
import static sc.tyro.core.hamcrest.Matchers.*

/**
 * @author David Avenante
 * @since 1.0.0
 */
@DisplayName("Value Property Matcher")
class ValueMatcherTest {
    @Test
    @DisplayName("Should support matcher Value")
    void matcher() {
        ValueSupport cmp = mock(ValueSupport)
        when(cmp.value()).thenReturn('MyValue')

        assertThat(cmp, has(value('MyValue')))

        Error error = assertThrows(AssertionError, { assertThat(cmp, has(value('OtherValue'))) })
        assertThat(error.message, is('\nExpected: has value "OtherValue"\n     but: has value "MyValue"'))
    }

    @Test
    @DisplayName("Should support Hamcrest matchers on Value")
    void hamcrestMatchers() {
        ValueSupport cmp = mock(ValueSupport)
        when(cmp.value()).thenReturn('Hi Value')

        assertThat(cmp, has(value(startsWith('Hi'))))
        assertThat(cmp, has(value(endsWith('Value'))))
        assertThat(cmp, has(value(contains('Val'))))
        assertThat(cmp, has(value(equalToIgnoringCase('hi value'))))
        assertThat(cmp, has(new ValueMatcher((Object) startsWith('Hi'))))

        Error error = assertThrows(AssertionError, { assertThat(cmp, has(value(endsWith('Other')))) })
        assertThat(error.message, is('\nExpected: has value a string ending with "Other"\n     but: has value "Hi Value"'))

        when(cmp.value()).thenReturn(42)
        assertThat(cmp, has(value(42)))
        assertThat(cmp, has(value(greaterThan(10))))
        assertThrows(AssertionError, { assertThat(cmp, has(value(startsWith('4')))) })
    }
}
