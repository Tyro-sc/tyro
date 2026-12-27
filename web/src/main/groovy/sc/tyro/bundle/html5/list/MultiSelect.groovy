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

    List<Option> visibleItems() {
        if (!visible()) {
            return Collections.emptyList()
        }
        int size = provider.eval(id(), "it.size") as Integer
        List<Option> all = items()
        if (all.isEmpty()) {
            return Collections.emptyList()
        }
        size > 0 ? all.take(size) : all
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
