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
package sc.tyro.bundle.html5.input

import sc.tyro.core.TyroConfig
import sc.tyro.core.component.Component

/**
 * @author David Avenante
 * @since 1.0.0
 */
class Label {
    private static final String expr =
        "(() => {" +
            "   const labelsFor = it.labels ? Array.from(it.labels).filter(l => l.htmlFor === it.id) : (it.id ? Array.from(document.querySelectorAll('label[for=\"' + CSS.escape(it.id) + '\"]')) : []);" +
            "   if (labelsFor.length > 0) return labelsFor.map(l => l.textContent).join('').trim();" +
            "   const prev = it.previousElementSibling;" +
            "   if (prev && prev.matches('label')) return prev.textContent;" +
            "   const next = it.nextElementSibling;" +
            "   if (next && next.matches('label')) return next.textContent;" +
            "   return it.parentElement ? it.parentElement.textContent.trim() : '';" +
            "})()"

    static String findFor(Component c) {
        TyroConfig.current().provider.eval(c.id(), expr).trim()
    }
}
