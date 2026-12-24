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
import sc.tyro.core.By
import sc.tyro.core.component.DescriptionList
import sc.tyro.web.CssIdentifier

/**
 * @author David Avenante
 * @since 1.0.0
 */
@CssIdentifier('dl')
class Dl extends DescriptionList {
    @Override
    List<Dt> terms() {
        String selector = provider.eval(id(), "(() => { const s = '#' + CSS.escape(it.id); return s + ' > dt, ' + s + ' > div > dt'; })()")
        provider.findAll(Dt, By.expression(selector))
    }

    @Override
    Dt term(String text) {
        terms().find { it.text() == text }
    }

    @Override
    List<Dd> descriptions(String term) {
        String selector = provider.eval(id(), """
            (() => {
                const target = ${JsonOutput.toJson(term)};
                const groups = [];
                const collectFrom = (container) => {
                    let dts = [], dds = [];
                    for (const child of container.children) {
                        const tag = child.tagName.toLowerCase();
                        if (tag === 'dt') {
                            if (dds.length > 0) { groups.push({ dts, dds }); dts = []; dds = []; }
                            dts.push(child);
                        } else if (tag === 'dd') {
                            dds.push(child);
                        }
                    }
                    if (dts.length > 0 || dds.length > 0) groups.push({ dts, dds });
                };
                let directDts = [], directDds = [];
                for (const child of it.children) {
                    const tag = child.tagName.toLowerCase();
                    if (tag === 'div') {
                        if (directDts.length > 0 || directDds.length > 0) {
                            groups.push({ dts: directDts, dds: directDds });
                            directDts = []; directDds = [];
                        }
                        collectFrom(child);
                    } else if (tag === 'dt') {
                        if (directDds.length > 0) {
                            groups.push({ dts: directDts, dds: directDds });
                            directDts = []; directDds = [];
                        }
                        directDts.push(child);
                    } else if (tag === 'dd') {
                        directDds.push(child);
                    }
                }
                if (directDts.length > 0 || directDds.length > 0) {
                    groups.push({ dts: directDts, dds: directDds });
                }
                const selectors = [];
                for (const g of groups) {
                    if (g.dts.some(dt => dt.textContent.trim() === target)) {
                        for (const dd of g.dds) {
                            selectors.push('#' + CSS.escape(window.__tyro.ensureId(dd)));
                        }
                    }
                }
                return selectors.join(',');
            })()
        """)
        if (!selector) {
            return []
        }
        provider.findAll(Dd, By.expression(selector))
    }

    @Override
    Dd description(String term) {
        descriptions(term).find()
    }

    @Override
    boolean empty() {
        provider.check(id(), "!it.querySelector(':scope > dt, :scope > dd, :scope > div > dt, :scope > div > dd')")
    }
}
