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
package sc.tyro.web

import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.openqa.selenium.Keys
import sc.tyro.core.input.Key

import static org.hamcrest.MatcherAssert.assertThat
import static org.hamcrest.Matchers.is
import static org.hamcrest.Matchers.notNullValue
import static org.hamcrest.Matchers.nullValue

/**
 * @author David Avenante
 * @since 1.8.0
 */
@DisplayName("Key Converter Tests")
class KeyConverterTest {
    @Test
    @DisplayName("Should convert every Key enum value to a Selenium Keys value")
    void convertAllKeys() {
        for (Key key : Key.values()) {
            assertThat("Key ${key} should map to a Selenium Keys value", KeyConverter.convert(key), is(notNullValue()))
        }
    }

    @Test
    @DisplayName("Should convert overridden and standard keys accurately")
    void convertSpecificKeys() {
        assertThat(KeyConverter.convert(Key.CTRL), is(Keys.CONTROL))
        assertThat(KeyConverter.convert(Key.LEFT_CTRL), is(Keys.LEFT_CONTROL))
        assertThat(KeyConverter.convert(Key.ESCAPE), is(Keys.ESCAPE))
        assertThat(KeyConverter.convert(Key.ENTER), is(Keys.ENTER))
        assertThat(KeyConverter.convert(Key.F12), is(Keys.F12))
        assertThat(KeyConverter.convert(Key.NUMPAD0), is(Keys.NUMPAD0))
        assertThat(KeyConverter.convert(Key.ARROW_LEFT), is(Keys.ARROW_LEFT))
        assertThat(KeyConverter.convert(Key.SHIFT), is(Keys.SHIFT))
        assertThat(KeyConverter.convert(Key.COMMAND), is(Keys.COMMAND))
        assertThat(KeyConverter.convert(null), is(nullValue()))
    }
}
