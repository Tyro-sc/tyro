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
import groovy.transform.PackageScope
import sc.tyro.core.By
import sc.tyro.core.component.Component
import sc.tyro.web.internal.CssSelectors

/**
 * Shared single-round-trip DOM query helpers for {@link Select}, {@link MultiSelect}, and {@link OptionGroup}.
 */
@PackageScope
final class OptionQueries {
    private OptionQueries() {
    }

    static List<Option> items(Component owner) {
        owner.provider.findAll(Option, By.expression("${CssSelectors.byId(owner.id())} option"))
    }

    static Option item(Component owner, String value) {
        if (value == null) {
            return null
        }
        String optionId = owner.provider.eval(
                owner.id(),
                "(() => { if (!it) return ''; const target = ${JsonOutput.toJson(value)}; const opts = Element.prototype.querySelectorAll.call(it, 'option'); for (const opt of opts) { const t = opt.textContent.trim(); const v = t.length > 0 ? t : (opt.getAttribute('label') || ''); if (v === target) return window.__tyro.ensureId(opt); } return ''; })()"
        )
        optionId ? owner.provider.find(Option, By.expression(CssSelectors.byId(optionId))) : null
    }

    static List<Option> selectedItems(Component owner) {
        owner.provider.findAll(Option, By.expression("${CssSelectors.byId(owner.id())} option:checked"))
    }

    static List<Option> unselectedItems(Component owner) {
        owner.provider.findAll(Option, By.expression("${CssSelectors.byId(owner.id())} option:not(:checked)"))
    }

    static List<Option> disabledItems(Component owner, boolean insideSelect = false) {
        String sel = CssSelectors.byId(owner.id())
        String expr = insideSelect
                ? "select:disabled ${sel} option, ${sel}:disabled option, ${sel} option:disabled, ${sel} option[disabled]"
                : "${sel}:disabled option, ${sel} option:disabled, ${sel} option[disabled]"
        owner.provider.findAll(Option, By.expression(expr))
    }
}
