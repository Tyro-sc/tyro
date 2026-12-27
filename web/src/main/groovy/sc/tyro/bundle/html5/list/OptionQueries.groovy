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
import sc.tyro.core.MetaInfo
import sc.tyro.core.component.Component
import sc.tyro.web.IdProvider
import sc.tyro.web.SeleniumProvider
import sc.tyro.web.internal.CachedMetaData
import sc.tyro.web.internal.CssSelectors

/**
 * Shared single-round-trip DOM query helpers for {@link Select}, {@link MultiSelect}, and {@link OptionGroup}.
 */
@PackageScope
final class OptionQueries {
    private static final String ID_PREFIX = 'id:'

    private static final String OPTION_VALUE_FN =
            "const optValue = (opt, inDatalist) => inDatalist ? (opt.value || '') : (opt.textContent.trim().length > 0 ? opt.textContent.trim() : (opt.getAttribute('label') || ''));"

    private static final String OPTION_SELECTED_FN =
            "const isSelected = (opt, dl, listInputs) => { if (!dl) return Boolean(opt.selected); const v = opt.value || ''; return Boolean(v && listInputs.some(inp => inp.value === v)); };"

    private OptionQueries() {
    }

    static List<Option> items(Component owner) {
        owner.provider.findAll(Option, By.expression("${CssSelectors.byId(owner.id())} option"))
    }

    static Option item(Component owner, String value) {
        String encoded = owner.provider.eval(
                owner.id(),
                "(() => { if (!it) return ''; const target = ${JsonOutput.toJson(value)}; const inDatalist = Boolean(it.closest('datalist')); ${OPTION_VALUE_FN} const opts = Element.prototype.querySelectorAll.call(it, 'option'); for (const opt of opts) { const raw = optValue(opt, inDatalist); const norm = (raw === 'null' || raw === 'undefined') ? null : raw; if (norm === target) return '${ID_PREFIX}' + window.__tyro.ensureId(opt); } return ''; })()"
        )
        if (!encoded || !encoded.startsWith(ID_PREFIX)) {
            return null
        }
        String optionId = encoded.substring(ID_PREFIX.length())
        optionId ? buildOption(owner, optionId) : null
    }

    private static final String VISIBLE_OPTIONS_FN =
            "const isVisibleNode = (n) => { const s = window.getComputedStyle(n); return !n.hidden && s.display !== 'none' && s.visibility !== 'hidden'; }; " +
            "const collectVisibleOptions = (el) => { " +
                "if (!el || !(el.offsetWidth || el.offsetHeight || el.getClientRects().length)) return []; " +
                "const effectiveSize = el.size > 0 ? el.size : 4; " +
                "const rows = []; const visibleOpts = []; " +
                "for (const child of el.children) { " +
                    "const tag = child.tagName; " +
                    "if (tag === 'OPTGROUP') { " +
                        "if (!isVisibleNode(child)) continue; " +
                        "rows.push(null); " +
                        "for (const opt of Element.prototype.querySelectorAll.call(child, 'option')) { " +
                            "if (isVisibleNode(opt)) { rows.push(opt); visibleOpts.push(opt); } " +
                        "} " +
                    "} else if (tag === 'OPTION' && isVisibleNode(child)) { " +
                        "rows.push(child); visibleOpts.push(child); " +
                    "} " +
                "} " +
                "if (visibleOpts.length <= effectiveSize) return visibleOpts; " +
                "let startOpt = 0; " +
                "if (el.scrollTop > 0 && el.scrollHeight > 0 && rows.length > 0) { " +
                    "const rowHeight = el.scrollHeight / rows.length; " +
                    "const startRow = Math.max(0, Math.round(el.scrollTop / rowHeight)); " +
                    "for (let i = 0; i < Math.min(startRow, rows.length); i++) { if (rows[i]) startOpt++; } " +
                    "startOpt = Math.min(startOpt, Math.max(0, visibleOpts.length - effectiveSize)); " +
                "} " +
                "return visibleOpts.slice(startOpt, startOpt + effectiveSize); " +
            "};"

    static List<Option> visibleItems(Component owner) {
        String ownerIdJson = JsonOutput.toJson(owner.id())
        List<String> ids = owner.provider.getJson(
                "(() => { const el = document.getElementById(${ownerIdJson}); ${VISIBLE_OPTIONS_FN} return collectVisibleOptions(el).map(opt => window.__tyro.ensureId(opt)); })()"
        )
        buildOptions(owner, ids)
    }

    static List<String> visibleItemValues(Component owner) {
        String ownerIdJson = JsonOutput.toJson(owner.id())
        List<String> values = owner.provider.getJson(
                "(() => { const el = document.getElementById(${ownerIdJson}); if (!el) return []; const inDatalist = Boolean(el.closest('datalist')); ${OPTION_VALUE_FN} ${VISIBLE_OPTIONS_FN} return collectVisibleOptions(el).map(opt => optValue(opt, inDatalist)); })()"
        )
        normalizeValues(values)
    }

    static List<Option> selectedItems(Component owner) {
        findOptionsBySelectedState(owner, true)
    }

    static List<Option> unselectedItems(Component owner) {
        findOptionsBySelectedState(owner, false)
    }

    static List<Option> disabledItems(Component owner, boolean insideSelect = false) {
        String sel = CssSelectors.byId(owner.id())
        String expr = insideSelect
                ? "select:disabled ${sel} option, ${sel}:disabled option, ${sel} option:disabled, ${sel} option[disabled]"
                : "${sel}:disabled option, ${sel} option:disabled, ${sel} option[disabled]"
        owner.provider.findAll(Option, By.expression(expr))
    }

    static List<String> selectedItemValues(Component owner) {
        findOptionValuesBySelectedState(owner, true)
    }

    static List<String> unselectedItemValues(Component owner) {
        findOptionValuesBySelectedState(owner, false)
    }

    static List<String> disabledItemValues(Component owner) {
        String ownerIdJson = JsonOutput.toJson(owner.id())
        List<String> values = owner.provider.getJson(
                "(() => { const el = document.getElementById(${ownerIdJson}); if (!el) return []; const inDatalist = Boolean(el.closest('datalist')); const selDisabled = Boolean(el.closest('select')?.matches(':disabled')); ${OPTION_VALUE_FN} const out = []; const opts = Element.prototype.querySelectorAll.call(el, 'option'); for (const opt of opts) { if (selDisabled || opt.matches(':disabled') || opt.hasAttribute('disabled')) { out.push(optValue(opt, inDatalist)); } } return out; })()"
        )
        normalizeValues(values)
    }

    private static List<Option> findOptionsBySelectedState(Component owner, boolean wantSelected) {
        String ownerIdJson = JsonOutput.toJson(owner.id())
        List<String> ids = owner.provider.getJson(
                "(() => { const el = document.getElementById(${ownerIdJson}); if (!el) return []; const dl = el.closest('datalist'); const listInputs = dl ? Array.from(document.querySelectorAll('input[list]')).filter(inp => inp.list === dl) : []; ${OPTION_SELECTED_FN} const out = []; const opts = Element.prototype.querySelectorAll.call(el, 'option'); for (const opt of opts) { if (isSelected(opt, dl, listInputs) === ${wantSelected}) { out.push(window.__tyro.ensureId(opt)); } } return out; })()"
        )
        buildOptions(owner, ids)
    }

    private static List<String> findOptionValuesBySelectedState(Component owner, boolean wantSelected) {
        String ownerIdJson = JsonOutput.toJson(owner.id())
        List<String> values = owner.provider.getJson(
                "(() => { const el = document.getElementById(${ownerIdJson}); if (!el) return []; const dl = el.closest('datalist'); const inDatalist = Boolean(dl); const listInputs = dl ? Array.from(document.querySelectorAll('input[list]')).filter(inp => inp.list === dl) : []; ${OPTION_VALUE_FN} ${OPTION_SELECTED_FN} const out = []; const opts = Element.prototype.querySelectorAll.call(el, 'option'); for (const opt of opts) { if (isSelected(opt, dl, listInputs) === ${wantSelected}) { out.push(optValue(opt, inDatalist)); } } return out; })()"
        )
        normalizeValues(values)
    }

    private static List<String> normalizeValues(List<String> values) {
        if (!values) {
            return Collections.emptyList()
        }
        values.collect { String v -> (v == 'null' || v == 'undefined') ? null : v }
    }

    private static List<Option> buildOptions(Component owner, List<String> ids) {
        if (!ids) {
            return Collections.emptyList()
        }
        ids.collect { String id -> buildOption(owner, id) }
    }

    private static Option buildOption(Component owner, String optionId) {
        if (owner.provider instanceof SeleniumProvider) {
            MetaInfo info = new MetaInfo(id: optionId, node: 'option')
            IdProvider preloaded = { [info] } as IdProvider
            CachedMetaData cached = new CachedMetaData(metaInfo: info, verifiedType: Option, idProvider: preloaded)
            return (Option) new Component(owner.provider, cached).asType(Option)
        }
        owner.provider.find(Option, By.expression(CssSelectors.byId(optionId)))
    }
}
