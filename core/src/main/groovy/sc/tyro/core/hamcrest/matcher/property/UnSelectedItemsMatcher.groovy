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

import sc.tyro.core.component.Item
import sc.tyro.core.hamcrest.matcher.property.dummy.DummyItem
import sc.tyro.core.support.property.ItemQuerySupport
import sc.tyro.core.support.property.ItemSupport

import static java.lang.String.valueOf

/**
 * @author David Avenante
 * @since 1.0.0
 */
class UnSelectedItemsMatcher extends CollectionPropertyMatcher<ItemSupport, Item> {
    private final boolean valueBased

    UnSelectedItemsMatcher(String... values) {
        super(ItemSupport, values ? values.collect { new DummyItem(it) } : [])
        this.valueBased = true
    }

    UnSelectedItemsMatcher(Item... items) {
        super(ItemSupport, items ? Arrays.asList(items) : [])
        this.valueBased = false
    }

    @Override
    protected List<Item> actualElements(ItemSupport component) {
        if (component instanceof ItemQuerySupport) {
            ItemQuerySupport query = (ItemQuerySupport) component
            return valueBased
                    ? query.unselectedItemValues().collect { new DummyItem(it) } as List<Item>
                    : (List<Item>) query.unselectedItems()
        }
        component.items().findAll { item -> !item.selected() }
    }

    @Override
    protected String elementLabel(Item element) {
        valueOf(element.value())
    }

    @Override
    protected Object comparisonKey(Item element) {
        element.value()
    }

    @Override
    protected String propertyName() {
        'unselected item(s)'
    }
}
