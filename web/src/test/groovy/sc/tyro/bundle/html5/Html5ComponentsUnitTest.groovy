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
package sc.tyro.bundle.html5

import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import sc.tyro.bundle.html5.input.InputTypeFile
import sc.tyro.bundle.html5.list.DataList
import sc.tyro.bundle.html5.list.Li
import sc.tyro.bundle.html5.list.MultiSelect
import sc.tyro.bundle.html5.list.Option
import sc.tyro.bundle.html5.list.OptionGroup
import sc.tyro.core.By
import sc.tyro.core.ComponentException
import sc.tyro.core.MetaDataProvider
import sc.tyro.core.MetaInfo
import sc.tyro.core.Provider
import sc.tyro.web.SeleniumProvider

import java.nio.file.Path

import static org.hamcrest.MatcherAssert.assertThat
import static org.hamcrest.Matchers.*
import static org.junit.jupiter.api.Assertions.assertThrows
import static org.mockito.ArgumentMatchers.any
import static org.mockito.ArgumentMatchers.anyString
import static org.mockito.ArgumentMatchers.contains
import static org.mockito.ArgumentMatchers.eq
import static org.mockito.Mockito.*

/**
 * Fast unit tests covering edge cases and error paths of HTML5 components.
 */
@DisplayName("HTML5 Components Unit Tests")
class Html5ComponentsUnitTest {

    private static MetaDataProvider metaFor(String id) {
        MetaDataProvider meta = mock(MetaDataProvider)
        when(meta.metaInfo(any())).thenReturn(new MetaInfo(id: id, node: 'INPUT'))
        return meta
    }

    @Test
    @DisplayName("Should handle InputTypeFile disabled state, empty/null clearing, Path/String resolution, and non-Selenium provider")
    void inputTypeFileEdgeCases() {
        SeleniumProvider sp = mock(SeleniumProvider)
        InputTypeFile fileInput = new InputTypeFile()
        fileInput.provider = sp
        fileInput.meta = metaFor('file-input')

        // Disabled input rejects value() and clear()
        when(sp.enabled(fileInput)).thenReturn(false)
        ComponentException disabledFill = assertThrows(ComponentException, { fileInput.value('/tmp/a.txt') })
        assertThat(disabledFill.message, containsString('is disabled and cannot be filled'))

        ComponentException disabledClear = assertThrows(ComponentException, { fileInput.clear() })
        assertThat(disabledClear.message, containsString('is disabled and cannot be cleared'))

        // Enabled input: null, empty string, and empty collection delegate to clear()
        when(sp.enabled(fileInput)).thenReturn(true)
        fileInput.value(null)
        fileInput.value('')
        fileInput.value([])
        verify(sp, times(3)).runScript(contains("el.value = ''"))
        verify(sp, never()).sendKeys(any(), any())

        // Path and String resolution
        Path p = Path.of('sample.txt')
        fileInput.value(p)
        verify(sp).sendKeys(fileInput, p.toAbsolutePath().toString())

        fileInput.value('/tmp/direct.txt')
        verify(sp).sendKeys(fileInput, '/tmp/direct.txt')

        // Non-SeleniumProvider throws ComponentException
        Provider genericProvider = mock(Provider)
        when(genericProvider.enabled(fileInput)).thenReturn(true)
        fileInput.provider = genericProvider
        ComponentException unsupported = assertThrows(ComponentException, { fileInput.value('/tmp/a.txt') })
        assertThat(unsupported.message, containsString('does not support file input'))
    }

    @Test
    @DisplayName("Should return empty errorMessage on Form and reject missing/unavailable reset or submit buttons")
    void formEdgeCases() {
        Provider provider = mock(Provider)
        Form form = new Form()
        form.provider = provider
        form.meta = metaFor('form-1')

        assertThat(form.errorMessage(), is(''))

        when(provider.findAll(eq(Button), any(By))).thenReturn([])
        assertThrows(ComponentException, { form.reset() })
        assertThrows(ComponentException, { form.submit() })
    }

    @Test
    @DisplayName("Should compute Li hashCode and identity equality")
    void liEqualityAndHashCode() {
        Provider provider = mock(Provider)
        Li li1 = new Li()
        li1.provider = provider
        li1.meta = metaFor('li-1')

        Li li2 = new Li()
        li2.provider = provider
        li2.meta = metaFor('li-2')

        when(provider.eval('li-1', 'it.textContent.trim()')).thenReturn('First')
        when(provider.eval('li-2', 'it.textContent.trim()')).thenReturn('First')

        assert li1.equals(li1)
        assert li1 == li2
        assert li1.hashCode() == 'First'.hashCode()
    }

    @Test
    @DisplayName("Should return empty items when DataList has no associated datalist element")
    void dataListWithoutListElement() {
        Provider provider = mock(Provider)
        DataList dl = new DataList()
        dl.provider = provider
        dl.meta = metaFor('dl-1')

        when(provider.eval(eq('dl-1'), anyString())).thenReturn('')
        assertThat(dl.items(), is(empty()))
    }

    @Test
    @DisplayName("Should find group by value and return selectedItems on MultiSelect")
    void multiSelectGroupAndSelectedItems() {
        Provider provider = mock(Provider)
        MultiSelect ms = new MultiSelect()
        ms.provider = provider
        ms.meta = metaFor('ms-1')

        OptionGroup group1 = mock(OptionGroup)
        when(group1.value()).thenReturn('Fruits')
        OptionGroup group2 = mock(OptionGroup)
        when(group2.value()).thenReturn('Vegetables')
        when(provider.findAll(eq(OptionGroup), any(By))).thenReturn([group1, group2])

        assertThat(ms.group('Fruits'), is(group1))
        assertThat(ms.group('Missing'), is(nullValue()))

        Option opt1 = mock(Option)
        when(provider.getJson(contains('"ms-1"'))).thenReturn(['opt-1'])
        when(provider.find(Option, By.expression('[id="opt-1"]'))).thenReturn(opt1)

        assert ms.selectedItems() == [opt1]
        verify(opt1, never()).selected()
    }

    @Test
    @DisplayName("Should evaluate inRange() and empty() in a single provider.check() call")
    void singleCheckForInRangeAndEmpty() {
        Provider provider = mock(Provider)
        when(provider.check(anyString(), anyString())).thenReturn(true)

        sc.tyro.bundle.html5.input.InputTypeNumber num = new sc.tyro.bundle.html5.input.InputTypeNumber()
        num.provider = provider
        num.meta = metaFor('num-1')
        assert num.inRange()
        verify(provider, times(1)).check(eq('num-1'), anyString())

        sc.tyro.bundle.html5.input.InputTypeRange range = new sc.tyro.bundle.html5.input.InputTypeRange()
        range.provider = provider
        range.meta = metaFor('range-1')
        assert range.inRange()
        verify(provider, times(1)).check(eq('range-1'), anyString())

        sc.tyro.bundle.html5.input.InputTypeDate date = new sc.tyro.bundle.html5.input.InputTypeDate()
        date.provider = provider
        date.meta = metaFor('date-1')
        assert date.inRange()
        verify(provider, times(1)).check(eq('date-1'), anyString())

        sc.tyro.bundle.html5.table.Table table = new sc.tyro.bundle.html5.table.Table()
        table.provider = provider
        table.meta = metaFor('tbl-1')
        assert table.empty()
        verify(provider, times(1)).check('tbl-1', "!it.querySelector(':scope tbody tr')")
        verify(provider, never()).findAll(any(), any())

        sc.tyro.bundle.html5.list.Select select = new sc.tyro.bundle.html5.list.Select()
        select.provider = provider
        select.meta = metaFor('sel-1')
        assert select.empty()
        verify(provider, times(1)).check(eq('sel-1'), anyString())
        verify(provider, never()).findAll(any(), any())
    }

    @Test
    @DisplayName("Should escape CSS attribute IDs and avoid extra eval round-trips in Table.footerRows, Dl.terms, and Th.cells")
    void cssSelectorEscapingAndSingleEvalQueries() {
        assertThat(sc.tyro.web.internal.CssSelectors.byId('a.b"c\\d\ne\ff'), is('[id="a.b\\"c\\\\d\\a e\\c f"]'))

        Provider provider = mock(Provider)

        sc.tyro.bundle.html5.table.Table table = new sc.tyro.bundle.html5.table.Table()
        table.provider = provider
        table.meta = metaFor('tbl"1')
        when(provider.findAll(sc.tyro.bundle.html5.table.Tr, By.expression('[id="tbl\\"1"] > tfoot > tr'))).thenReturn([])
        assertThat(table.footerRows(), is(empty()))
        verify(provider, never()).eval(anyString(), anyString())

        sc.tyro.bundle.html5.list.Dl dl = new sc.tyro.bundle.html5.list.Dl()
        dl.provider = provider
        dl.meta = metaFor('dl.1')
        when(provider.findAll(sc.tyro.bundle.html5.list.Dt, By.expression('[id="dl.1"] > dt, [id="dl.1"] > div > dt'))).thenReturn([])
        assertThat(dl.terms(), is(empty()))
        verify(provider, never()).eval(anyString(), anyString())

        sc.tyro.bundle.html5.table.Th th = new sc.tyro.bundle.html5.table.Th()
        th.provider = provider
        th.meta = metaFor('th-1')
        when(provider.eval(eq('th-1'), anyString())).thenReturn('#tbl-1 tbody tr td:nth-child(2)')
        when(provider.findAll(sc.tyro.bundle.html5.table.Td, By.expression('#tbl-1 tbody tr td:nth-child(2)'))).thenReturn([])
        assertThat(th.cells(), is(empty()))
        verify(provider, times(1)).eval(eq('th-1'), anyString())

        // Detached th (no enclosing table) returns empty without calling findAll
        reset(provider)
        when(provider.eval(eq('th-1'), anyString())).thenReturn('')
        assertThat(th.cells(), is(empty()))
        verify(provider, never()).findAll(any(), any())
    }

    @Test
    @DisplayName("Should query selected/unselected/disabled options, bulk values, and item(value) in single round-trips")
    void selectAndOptionGroupItemQueries() {
        Provider provider = mock(Provider)
        sc.tyro.bundle.html5.list.Select select = new sc.tyro.bundle.html5.list.Select()
        select.provider = provider
        select.meta = metaFor('sel-1')

        Option optA = mock(Option)
        Option optB = mock(Option)
        when(provider.getJson(contains('=== true'))).thenReturn(['opt-a'])
        when(provider.getJson(contains('=== false'))).thenReturn(['opt-b'])
        when(provider.find(Option, By.expression('[id="opt-a"]'))).thenReturn(optA)
        when(provider.find(Option, By.expression('[id="opt-b"]'))).thenReturn(optB)
        when(provider.findAll(Option, By.expression('[id="sel-1"]:disabled option, [id="sel-1"] option:disabled, [id="sel-1"] option[disabled]'))).thenReturn([optB])

        assert select.selectedItems() == [optA]
        assert select.unselectedItems() == [optB]
        assert select.disabledItems() == [optB]

        // Bulk values (including 'null' and 'undefined' normalization to null)
        when(provider.getJson(contains('optValue(opt, inDatalist)'))).thenReturn(['Canada', 'null', 'undefined'])
        assert select.selectedItemValues() == ['Canada', null, null]
        assert select.unselectedItemValues() == ['Canada', null, null]
        assert select.disabledItemValues() == ['Canada', null, null]

        // Prefixed option IDs avoid collisions with null/undefined/__TYRO_MISSING__, and item(null) queries DOM
        when(provider.eval(eq('sel-1'), contains('"Canada"'))).thenReturn('id:opt-ca')
        when(provider.find(Option, By.expression('[id="opt-ca"]'))).thenReturn(optA)
        assertThat(select.item('Canada'), is(optA))

        when(provider.eval(eq('sel-1'), contains('const target = null'))).thenReturn('id:opt-null')
        when(provider.find(Option, By.expression('[id="opt-null"]'))).thenReturn(optB)
        assertThat(select.item(null), is(optB))

        when(provider.eval(eq('sel-1'), contains('"Sentinel"'))).thenReturn('id:__TYRO_MISSING__')
        when(provider.find(Option, By.expression('[id="__TYRO_MISSING__"]'))).thenReturn(optB)
        assertThat(select.item('Sentinel'), is(optB))

        when(provider.eval(eq('sel-1'), contains('"Missing"'))).thenReturn('')
        assertThat(select.item('Missing'), is(nullValue()))

        OptionGroup group = new OptionGroup()
        group.provider = provider
        group.meta = metaFor('grp-1')
        when(provider.findAll(Option, By.expression('select:disabled [id="grp-1"] option, [id="grp-1"]:disabled option, [id="grp-1"] option:disabled, [id="grp-1"] option[disabled]'))).thenReturn([optB])
        assert group.disabledItems() == [optB]

        // MultiSelect.visibleItems() and visibleItemValues() use distinct ID vs value queries
        MultiSelect ms = new MultiSelect()
        ms.provider = provider
        ms.meta = metaFor('ms-vis')
        when(provider.getJson(contains('collectVisibleOptions(el).map(opt => window.__tyro.ensureId(opt))'))).thenReturn([])
        assertThat(ms.visibleItems(), is(empty()))

        when(provider.getJson(contains('collectVisibleOptions(el).map(opt => window.__tyro.ensureId(opt))'))).thenReturn(['opt-a', 'opt-b'])
        when(provider.getJson(contains('collectVisibleOptions(el).map(opt => optValue(opt, inDatalist))'))).thenReturn(['Montreal', 'Quebec'])
        assert ms.visibleItems() == [optA, optB]
        assert ms.visibleItemValues() == ['Montreal', 'Quebec']

        // MultiSelect subclass overriding visibleItems() must not be bypassed by visibleItemValues()
        when(optA.value()).thenReturn('CustomA')
        MultiSelect customMs = new MultiSelect() {
            @Override
            List<Option> visibleItems() {
                [optA]
            }
        }
        customMs.provider = provider
        customMs.meta = metaFor('ms-custom')
        assert customMs.visibleItemValues() == ['CustomA']

        // Pre-populated CachedMetaData on SeleniumProvider avoids extra metadata lookups on id()
        org.openqa.selenium.WebDriver driver = mock(org.openqa.selenium.WebDriver, withSettings().extraInterfaces(org.openqa.selenium.JavascriptExecutor))
        org.openqa.selenium.JavascriptExecutor js = (org.openqa.selenium.JavascriptExecutor) driver
        sc.tyro.web.SeleniumProvider sp = new sc.tyro.web.SeleniumProvider(driver)
        sc.tyro.bundle.html5.list.Select spSelect = new sc.tyro.bundle.html5.list.Select()
        spSelect.provider = sp
        spSelect.meta = metaFor('sp-sel')

        when(js.executeScript(anyString())).thenReturn('["opt-1","opt-2"]')
        List<Option> preloaded = spSelect.selectedItems()
        assert preloaded*.id() == ['opt-1', 'opt-2']
        verify(js, times(1)).executeScript(anyString())
    }

    @Test
    @DisplayName("Should resolve Table.column/row/footerRow and Tr/Th.cell in a single round-trip")
    void tableSingleRoundTripLookups() {
        Provider provider = mock(Provider)
        sc.tyro.bundle.html5.table.Table table = new sc.tyro.bundle.html5.table.Table()
        table.provider = provider
        table.meta = metaFor('tbl-1')

        sc.tyro.bundle.html5.table.Th th = mock(sc.tyro.bundle.html5.table.Th)
        sc.tyro.bundle.html5.table.Tr tr = mock(sc.tyro.bundle.html5.table.Tr)
        sc.tyro.bundle.html5.table.Td td = mock(sc.tyro.bundle.html5.table.Td)

        when(provider.eval(eq('tbl-1'), contains(':scope > thead > tr:last-of-type > th'))).thenReturn('id:th-1')
        when(provider.find(sc.tyro.bundle.html5.table.Th, By.expression('[id="th-1"]'))).thenReturn(th)
        assertThat(table.column('Col 1'), is(th))

        when(provider.eval(eq('tbl-1'), contains('":scope tbody tr"'))).thenReturn('id:tr-1')
        when(provider.find(sc.tyro.bundle.html5.table.Tr, By.expression('[id="tr-1"]'))).thenReturn(tr)
        assertThat(table.row('Row 1'), is(tr))

        // Table subclass overriding rows() must not be bypassed by row(title)
        when(tr.title()).thenReturn('Filtered Row')
        sc.tyro.bundle.html5.table.Table customTable = new sc.tyro.bundle.html5.table.Table() {
            @Override
            List<sc.tyro.bundle.html5.table.Tr> rows() {
                [tr]
            }
        }
        customTable.provider = provider
        customTable.meta = metaFor('tbl-custom')
        assertThat(customTable.row('Filtered Row'), is(tr))
        assertThat(customTable.row('Row 1'), is(nullValue()))

        when(provider.eval(eq('tbl-1'), contains('":scope > tfoot > tr"'))).thenReturn('id:__TYRO_MISSING__')
        when(provider.find(sc.tyro.bundle.html5.table.Tr, By.expression('[id="__TYRO_MISSING__"]'))).thenReturn(tr)
        assertThat(table.footerRow('Total'), is(tr))

        // Row.cell(String) and Row.cell(null) use single eval; non-String falls back to cells()
        sc.tyro.bundle.html5.table.Tr realTr = new sc.tyro.bundle.html5.table.Tr()
        realTr.provider = provider
        realTr.meta = metaFor('row-1')
        when(provider.eval(eq('row-1'), contains('"cell 11"'))).thenReturn('id:td-1')
        when(provider.find(sc.tyro.bundle.html5.table.Td, By.expression('[id="td-1"]'))).thenReturn(td)
        assertThat(realTr.cell('cell 11'), is(td))

        when(provider.eval(eq('row-1'), contains('const target = null'))).thenReturn('')
        assertThat(realTr.cell(null), is(nullValue()))

        when(td.value()).thenReturn(42)
        when(provider.findAll(sc.tyro.bundle.html5.table.Td, By.expression('[id="row-1"] td'))).thenReturn([td])
        assertThat(realTr.cell(42), is(td))

        // Th.cell(String) uses single eval without calling cells()
        sc.tyro.bundle.html5.table.Th realTh = new sc.tyro.bundle.html5.table.Th()
        realTh.provider = provider
        realTh.meta = metaFor('col-1')
        when(provider.eval(eq('col-1'), contains('"cell 42"'))).thenReturn('id:td-42')
        when(provider.find(sc.tyro.bundle.html5.table.Td, By.expression('[id="td-42"]'))).thenReturn(td)
        assertThat(realTh.cell('cell 42'), is(td))

        // Pre-populated CachedMetaData on SeleniumProvider avoids extra metadata lookup on id()
        org.openqa.selenium.WebDriver driver = mock(org.openqa.selenium.WebDriver, withSettings().extraInterfaces(org.openqa.selenium.JavascriptExecutor))
        org.openqa.selenium.JavascriptExecutor js = (org.openqa.selenium.JavascriptExecutor) driver
        sc.tyro.web.SeleniumProvider sp = new sc.tyro.web.SeleniumProvider(driver)
        sc.tyro.bundle.html5.table.Table spTable = new sc.tyro.bundle.html5.table.Table()
        spTable.provider = sp
        spTable.meta = metaFor('sp-tbl')

        when(js.executeScript(anyString())).thenReturn('id:tr-9')
        sc.tyro.bundle.html5.table.Tr foundRow = spTable.row('Row 9')
        assertThat(foundRow.id(), is('tr-9'))
        verify(js, times(1)).executeScript(anyString())
    }
}
