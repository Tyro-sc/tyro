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
package sc.tyro.core.component

import sc.tyro.core.ComponentException
import sc.tyro.core.component.field.Field
import sc.tyro.core.support.Selectable
import sc.tyro.core.support.property.ItemSupport

/**
 * @author David Avenante
 * @since 1.0.0
 */
abstract class ComboBox extends Field implements ItemSupport, Selectable {
    void select(String... values) {
        if (values == null || values.length != 1) {
            throw new ComponentException("${this.class.simpleName} ${this} only supports selecting a single item")
        }
        Item item = items().find { it.value() == values[0] }
        if (item == null) {
            throw new ComponentException("Item with value '${values[0]}' is not contained by ${this.class.simpleName} ${this}")
        }
        select(item)
    }

    void select(Item... items) {
        if (items == null || items.length != 1) {
            throw new ComponentException("${this.class.simpleName} ${this} only supports selecting a single item")
        }
        Item item = items[0]
        if (item == null) {
            throw new ComponentException("Cannot select null item on ${this.class.simpleName} ${this}")
        }
        Item contained = this.items().find { it.is(item) || (it.id() != null && it.id() == item.id()) }
        if (contained == null) {
            throw new ComponentException("${item.class.simpleName} ${item} is not contained by ${this.class.simpleName} ${this}")
        }
        if (!contained.enabled()) {
            throw new ComponentException("${contained.class.simpleName} ${contained} is disabled and cannot be selected")
        }
        if (readOnly()) {
            throw new ComponentException("${this.class.simpleName} ${this} is read-only and cannot be selected")
        }
        value(contained.value())
    }
}
