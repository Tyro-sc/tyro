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

import groovy.json.JsonOutput
import sc.tyro.bundle.html5.input.Input
import sc.tyro.core.By
import sc.tyro.core.component.ComboBox
import sc.tyro.web.CssIdentifier

/**
 * @author David Avenante
 * @since 1.0.0
 */
@CssIdentifier('input[list]')
class DataList extends ComboBox implements Input {
    @Override
    List<Option> items() {
        String listId = provider.eval(id(), "it.list ? window.__tyro.ensureId(it.list) : ''")
        if (!listId) {
            return []
        }
        String inputId = id()
        List<Option> options = provider.findAll(Option, By.expression("[id=${JsonOutput.toJson(listId)}] option"))
        options.each { it.ownerInputId = inputId }
        return options
    }

    @Override
    Option item(String value) {
        items().find { it.value() == value }
    }
}
