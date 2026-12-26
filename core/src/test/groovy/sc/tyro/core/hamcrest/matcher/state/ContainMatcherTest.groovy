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
package sc.tyro.core.hamcrest.matcher.state

import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import sc.tyro.core.component.Component

import static org.hamcrest.MatcherAssert.assertThat
import static org.hamcrest.Matchers.is
import static org.junit.jupiter.api.Assertions.assertThrows
import static org.mockito.Mockito.mock
import static org.mockito.Mockito.when
import static sc.tyro.core.hamcrest.Matchers.*

/**
 * @author David Avenante
 * @since 1.0.0
 */
@DisplayName("Contain State Matcher")
class ContainMatcherTest {
    @Test
    @DisplayName("Should support matcher Contain")
    void matcher() {
        Component container = mock(Component)
        Component cmp_1 = mock(Component)
        Component cmp_2 = mock(Component)

        when(container.toString()).thenReturn("Component:container")
        when(cmp_1.toString()).thenReturn("Component:1")
        when(cmp_2.toString()).thenReturn("Component:2")

        when(container.contains(cmp_1)).thenReturn(true)
        when(container.contains(cmp_2)).thenReturn(true)

        assertThat(container, contain(cmp_1, cmp_2))
        assertThat(container, contain([cmp_1, cmp_2]))

        when(container.contains(cmp_2)).thenReturn(false)

        assertThat(container, not(contain(cmp_2)))
        assertThat(container, not(contain(cmp_1, cmp_2)))

        Error error = assertThrows(AssertionError, { assertThat(container, contain(cmp_1, cmp_2)) })
        assertThat(error.message, is('\nExpected: contain [Component:1, Component:2]\n     but: does not contain expected component(s): [Component:2]'))
    }

    @Test
    @DisplayName("Should be stateless across retries and defensively copy expected components")
    void statelessAndDefensiveCopy() {
        Component container = mock(Component)
        Component cmp_1 = mock(Component)
        Component cmp_2 = mock(Component)

        when(cmp_1.toString()).thenReturn("Component:1")
        when(cmp_2.toString()).thenReturn("Component:2")
        when(container.contains(cmp_1)).thenReturn(false)
        when(container.contains(cmp_2)).thenReturn(false)

        List<Component> expected = new ArrayList<>([cmp_1])
        ContainMatcher matcher = new ContainMatcher(expected)
        expected.add(cmp_2)

        assertThat(matcher.toString(), is('contain [Component:1]'))

        Error error = assertThrows(AssertionError, { assertThat(container, matcher) })
        assertThat(error.message, is('\nExpected: contain [Component:1]\n     but: does not contain expected component(s): [Component:1]'))

        when(container.contains(cmp_1)).thenReturn(true)
        assertThat(container, matcher)
        assertThat(matcher.toString(), is('contain [Component:1]'))
    }

    @Test
    @DisplayName("Should treat null expected arrays or collections as empty")
    void nullInputs() {
        Component container = mock(Component)
        assertThat(container, new ContainMatcher((Component[]) null))
        assertThat(container, new ContainMatcher((Collection<Component>) null))
    }
}