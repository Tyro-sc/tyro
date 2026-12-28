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
package sc.tyro.bundle.html5.table

import groovy.json.JsonOutput
import groovy.transform.PackageScope
import org.codehaus.groovy.reflection.CachedMethod
import sc.tyro.core.By
import sc.tyro.core.MetaInfo
import sc.tyro.core.component.Component
import sc.tyro.web.IdProvider
import sc.tyro.web.SeleniumProvider
import sc.tyro.web.internal.CachedMetaData
import sc.tyro.web.internal.CssSelectors

/**
 * Shared single-round-trip DOM query helpers for {@link Table}, {@link Tr}, and {@link Th}.
 */
@PackageScope
final class TableQueries {
    private static final String ID_PREFIX = 'id:'
    private static final Class[] NO_ARGS = new Class[0]

    private TableQueries() {
    }

    static boolean usesDefaultMethod(Object target, Class<?> expectedOwner, String methodName) {
        try {
            if (target.getClass().getMethod(methodName).declaringClass != expectedOwner) {
                return false
            }
        } catch (NoSuchMethodException ignored) {
            return false
        }
        if (target instanceof GroovyObject) {
            MetaMethod mm = ((GroovyObject) target).getMetaClass().pickMethod(methodName, NO_ARGS)
            if (!(mm instanceof CachedMethod)) {
                return false
            }
            Class<?> owner = mm.declaringClass.theClass
            return owner == expectedOwner || (owner.isInterface() && owner.isAssignableFrom(expectedOwner))
        }
        return true
    }

    static Th columnByTitle(Table table, String title) {
        findMatchingElement(
                table,
                "(() => { if (!it) return ''; const target = ${JsonOutput.toJson(title)}; const ths = Element.prototype.querySelectorAll.call(it, ':scope > thead > tr:last-of-type > th'); for (const th of ths) { const raw = th.textContent.trim(); const norm = (raw === 'null' || raw === 'undefined') ? null : raw; if (norm === target) return '${ID_PREFIX}' + window.__tyro.ensureId(th); } return ''; })()",
                Th,
                'th'
        )
    }

    static Tr rowByTitle(Table table, String rowSelector, String title) {
        findMatchingElement(
                table,
                "(() => { if (!it) return ''; const target = ${JsonOutput.toJson(title)}; const trs = Element.prototype.querySelectorAll.call(it, ${JsonOutput.toJson(rowSelector)}); for (const tr of trs) { const th = tr.querySelector('th'); const raw = th ? th.textContent.trim() : ''; const norm = (raw === 'null' || raw === 'undefined') ? null : raw; if (norm === target) return '${ID_PREFIX}' + window.__tyro.ensureId(tr); } return ''; })()",
                Tr,
                'tr'
        )
    }

    static Td rowCellByValue(Tr row, Object value) {
        if (value != null && !(value instanceof String)) {
            return row.cells().find { it.value() == value }
        }
        findMatchingElement(
                row,
                "(() => { if (!it) return ''; const target = ${JsonOutput.toJson(value)}; const tds = Element.prototype.querySelectorAll.call(it, 'td'); for (const td of tds) { const raw = td.textContent.trim(); const norm = (raw === 'null' || raw === 'undefined') ? null : raw; if (norm === target) return '${ID_PREFIX}' + window.__tyro.ensureId(td); } return ''; })()",
                Td,
                'td'
        )
    }

    static Td columnCellByValue(Th column, Object value) {
        if (value != null && !(value instanceof String)) {
            return column.cells().find { it.value() == value }
        }
        findMatchingElement(
                column,
                "(() => { if (!it || !it.parentElement) return ''; const t = it.closest('table'); if (!t) return ''; const idx = Array.from(it.parentElement.children).indexOf(it) + 1; const target = ${JsonOutput.toJson(value)}; const tds = Element.prototype.querySelectorAll.call(t, ':scope tbody tr td:nth-child(' + idx + ')'); for (const td of tds) { const raw = td.textContent.trim(); const norm = (raw === 'null' || raw === 'undefined') ? null : raw; if (norm === target) return '${ID_PREFIX}' + window.__tyro.ensureId(td); } return ''; })()",
                Td,
                'td'
        )
    }

    private static <T extends Component> T findMatchingElement(Component owner, String script, Class<T> type, String nodeName) {
        String encoded = owner.provider.eval(owner.id(), script)
        if (!encoded || !encoded.startsWith(ID_PREFIX)) {
            return null
        }
        String elementId = encoded.substring(ID_PREFIX.length())
        elementId ? buildComponent(owner, elementId, type, nodeName) : null
    }

    private static <T extends Component> T buildComponent(Component owner, String elementId, Class<T> type, String nodeName) {
        if (owner.provider instanceof SeleniumProvider) {
            MetaInfo info = new MetaInfo(id: elementId, node: nodeName)
            IdProvider preloaded = { [info] } as IdProvider
            CachedMetaData cached = new CachedMetaData(metaInfo: info, verifiedType: type, idProvider: preloaded)
            return (T) new Component(owner.provider, cached).asType(type)
        }
        owner.provider.find(type, By.expression(CssSelectors.byId(elementId)))
    }
}
