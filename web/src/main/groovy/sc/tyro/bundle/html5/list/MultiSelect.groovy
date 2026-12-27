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
package sc.tyro.bundle.html5.list

import sc.tyro.bundle.html5.input.Validity
import sc.tyro.core.By
import sc.tyro.core.component.ListBox
import sc.tyro.core.support.property.ItemQuerySupport
import sc.tyro.web.CssIdentifier
import sc.tyro.web.internal.CssSelectors

import static sc.tyro.bundle.html5.input.Label.findFor

/**
 * @author David Avenante
 * @since 1.0.0
 */
@CssIdentifier("select[multiple]")
class MultiSelect extends ListBox implements Validity, ItemQuerySupport {
    @Override
    List<Option> items() {
        OptionQueries.items(this)
    }

    @Override
    Option item(String value) {
        OptionQueries.item(this, value)
    }

    private static final Class[] NO_ARGS = new Class[0]

    private static final ClassValue<Boolean> USES_DEFAULT_VISIBLE_ITEMS = new ClassValue<Boolean>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            try {
                return type.getMethod('visibleItems').declaringClass == MultiSelect
            } catch (NoSuchMethodException ignored) {
                return false
            }
        }
    }

    private boolean usesDefaultVisibleItems() {
        if (!USES_DEFAULT_VISIBLE_ITEMS.get(this.getClass())) {
            return false
        }
        MetaMethod mm = this.getMetaClass().pickMethod('visibleItems', NO_ARGS)
        mm instanceof org.codehaus.groovy.reflection.CachedMethod && mm.declaringClass.theClass == MultiSelect
    }

    List<Option> visibleItems() {
        OptionQueries.visibleItems(this)
    }

    List<Object> visibleItemValues() {
        if (!usesDefaultVisibleItems()) {
            return this.visibleItems().collect { it.value() }
        }
        OptionQueries.visibleItemValues(this)
    }

    @Override
    List<OptionGroup> groups() {
        provider.findAll(OptionGroup, By.expression("${CssSelectors.byId(id())} optgroup"))
    }

    @Override
    OptionGroup group(String value) {
        groups().find { it.value() == value }
    }

    @Override
    List<Option> selectedItems() {
        OptionQueries.selectedItems(this)
    }

    @Override
    List<Option> unselectedItems() {
        OptionQueries.unselectedItems(this)
    }

    @Override
    List<Option> disabledItems() {
        OptionQueries.disabledItems(this)
    }

    @Override
    List<String> selectedItemValues() {
        OptionQueries.selectedItemValues(this)
    }

    @Override
    List<String> unselectedItemValues() {
        OptionQueries.unselectedItemValues(this)
    }

    @Override
    List<String> disabledItemValues() {
        OptionQueries.disabledItemValues(this)
    }

    @Override
    String label() {
        findFor(this)
    }

    @Override
    boolean empty() {
        provider.check(id(), "!it.querySelector('option')")
    }
}
