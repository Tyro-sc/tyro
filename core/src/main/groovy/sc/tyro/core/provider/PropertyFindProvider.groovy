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
package sc.tyro.core.provider

import sc.tyro.core.component.Component

/**
 * Optional provider capability for filtering candidate components by a property value directly
 * in a single engine query instead of evaluating the property on every candidate individually.
 *
 * <p>Returning {@code null} signals that the provider cannot handle the query directly (for example
 * when a candidate subclass overrides the property method) and the caller must fall back to scanning
 * candidates via {@code findAll(...)}.
 *
 * @since 1.8.0
 */
interface PropertyFindProvider {
    def <T extends Component> List<T> findAllByProperty(Class<T> clazz, String property, String expectedValue, Component parent)
}
