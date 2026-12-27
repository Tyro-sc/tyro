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

import org.hamcrest.Description
import sc.tyro.core.component.Item
import sc.tyro.core.hamcrest.PropertyMatcher
import sc.tyro.core.support.property.ItemSupport

/**
 * @author David Avenante
 * @since 1.0.0
 */
class VisibleItemMatcher extends PropertyMatcher<ItemSupport> {
    private String value
    private Item item

    VisibleItemMatcher(String value) {
        this.value = value
    }

    VisibleItemMatcher(Item item) {
        this.item = item
    }

    @Override
    protected boolean matchesSafely(ItemSupport component) {
        if (value) {
            return firstVisibleValue(component) == value
        }
        firstVisible(component) == item
    }

    @Override
    void describeTo(Description description) {
        description.appendText('visible item ').appendValue(value ? value : item.value())
    }

    @Override
    protected void describeMismatchSafely(ItemSupport component, Description mismatchDescription) {
        mismatchDescription.appendText('has visible item ').appendValue(firstVisibleValue(component))
    }

    private static Object firstVisibleValue(ItemSupport component) {
        if (component.metaClass.respondsTo(component, 'visibleItemValues')) {
            List<?> values = (List<?>) component.visibleItemValues()
            return values ? values[0] : null
        }
        firstVisible(component)?.value()
    }

    private static Item firstVisible(ItemSupport component) {
        if (component.metaClass.respondsTo(component, 'visibleItems')) {
            List<? extends Item> visible = (List<? extends Item>) component.visibleItems()
            return visible ? visible[0] : null
        }
        component.items().find { item -> item.visible() }
    }
}
