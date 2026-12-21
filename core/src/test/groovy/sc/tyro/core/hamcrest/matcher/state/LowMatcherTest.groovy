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
import sc.tyro.core.support.state.LevelSupport

import static org.hamcrest.MatcherAssert.assertThat
import static org.hamcrest.Matchers.is
import static org.junit.jupiter.api.Assertions.assertThrows
import static org.mockito.Mockito.mock
import static org.mockito.Mockito.when
import static sc.tyro.core.hamcrest.Matchers.low

/**
 * @author David Avenante
 * @since 1.0.0
 */
@DisplayName("Low State Matcher")
class LowMatcherTest {
    @Test
    @DisplayName("Should support matcher Low")
    void matcher() {
        LevelSupport cmp = mock(LevelSupport)

        when(cmp.low()).thenReturn(true)
        assertThat(cmp, is(low()))

        when(cmp.low()).thenReturn(false)

        Error error = assertThrows(AssertionError, { assertThat(cmp, is(low())) })
        assertThat(error.message, is('\nExpected: is low\n     but: is not low'))
    }
}
