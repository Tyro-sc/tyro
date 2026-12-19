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

import org.openqa.selenium.Keys
import sc.tyro.core.input.Key

import static sc.tyro.core.input.Key.CTRL
import static sc.tyro.core.input.Key.LEFT_CTRL

/**
 * @author David Avenante
 * @since 1.0.0
 */
class KeyConverter {
    private static final Map<Key, Keys> OVERRIDES = [
            (CTRL)     : Keys.CONTROL,
            (LEFT_CTRL): Keys.LEFT_CONTROL
    ]

    private static final Map<Key, Keys> KEY_MAP = buildKeyMap()

    private static Map<Key, Keys> buildKeyMap() {
        Map<Key, Keys> map = new EnumMap<>(Key)
        for (Key key : Key.values()) {
            Keys mapped = OVERRIDES.containsKey(key) ? OVERRIDES.get(key) : Keys.valueOf(key.name())
            map.put(key, mapped)
        }
        Collections.unmodifiableMap(map)
    }

    static Keys convert(Key key) {
        key == null ? null : KEY_MAP.get(key)
    }
}