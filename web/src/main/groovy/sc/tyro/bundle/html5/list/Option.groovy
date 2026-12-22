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
import sc.tyro.core.component.ComboBox
import sc.tyro.core.component.Item
import sc.tyro.core.support.CustomSelectable
import sc.tyro.web.CssIdentifier

/**
 * @author David Avenante
 * @since 1.0.0
 */
@CssIdentifier('option')
class Option extends Item implements CustomSelectable {
    ComboBox ownerComboBox

    @Override
    boolean selectSelf() {
        if (ownerComboBox != null) {
            ownerComboBox.select(this)
            return true
        }
        return false
    }

    @Override
    boolean selected() {
        if (ownerComboBox != null) {
            return provider.check(id(), "(() => { const optVal = it.value || ''; if (!optVal) return false; const inp = document.getElementById(${JsonOutput.toJson(ownerComboBox.id())}); return Boolean(inp && inp.value === optVal); })()")
        }
        provider.check(id(), "(() => { const dl = it.closest('datalist'); if (!dl) return Boolean(it.selected); const optVal = it.value || ''; if (!optVal) return false; return Array.from(document.querySelectorAll('input[list]')).some(inp => inp.list === dl && inp.value === optVal); })()")
    }

    @Override
    Object value() {
        provider.eval(id(), "it.closest('datalist') ? (it.value || '') : (it.textContent.trim().length > 0 ? it.textContent.trim() : (it.getAttribute('label') || ''))")
    }

    @Override
    boolean enabled() {
        !provider.check(id(), "it.matches(':disabled') || it.hasAttribute('disabled') || Boolean(it.closest('select')?.matches(':disabled'))")
    }

    @Override
    boolean equals(Object o) {
        if (this.is(o)) return true
        value() == ((Option) o).value()
    }

    @Override
    int hashCode() {
        return value().hashCode()
    }

    @Override
    String toString() {
        return value()
    }
}
