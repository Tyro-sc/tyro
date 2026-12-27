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
package sc.tyro.web.internal

/**
 * Utility for safely building CSS attribute selectors from DOM IDs without extra browser round-trips.
 *
 * @since 1.8.0
 */
final class CssSelectors {
    private CssSelectors() {
    }

    static String byId(String id) {
        StringBuilder sb = new StringBuilder(id.length() + 8)
        sb.append('[id="')
        for (int i = 0; i < id.length(); i++) {
            char ch = id.charAt(i)
            switch (ch) {
                case '\\':
                    sb.append('\\\\')
                    break
                case '"':
                    sb.append('\\"')
                    break
                case '\n':
                    sb.append('\\a ')
                    break
                case '\f':
                    sb.append('\\c ')
                    break
                case '\r':
                    sb.append('\\d ')
                    break
                case '\0':
                    sb.append('\\fffd ')
                    break
                default:
                    sb.append(ch)
                    break
            }
        }
        sb.append('"]')
        sb.toString()
    }
}
