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

import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import sc.tyro.core.component.datagrid.Cell
import sc.tyro.core.component.datagrid.Column
import sc.tyro.core.component.datagrid.DataGrid
import sc.tyro.web.TyroWebTestExtension

import static sc.tyro.core.Tyro.*
import static sc.tyro.web.TyroWebTestExtension.BASE_URL

/**
 * @author David Avenante
 * @since 1.0.0
 */
@DisplayName("Table Tests")
@ExtendWith(TyroWebTestExtension)
class TableTest {
    @BeforeAll
    static void before() {
        visit BASE_URL + 'components.html'
    }

    @Test
    @DisplayName("Should have expected behaviours for Table")
    void table() {
        assert Table in DataGrid

        Table data_grid = $('#empty_data_grid') as Table
        assert data_grid.empty()
        assert data_grid.title() == ''
        assert data_grid.footerRows().empty

        data_grid = $('#data_grid') as Table

        assert data_grid.title() == 'DataGrid Caption'
        assert data_grid.columns().size() == 4
        assert data_grid.rows().size() == 4
        assert data_grid.footerRows().size() == 1

        List<Column> columns = data_grid.columns()

        assert columns[0].title() == ''
        assert columns[1].title() == 'Column 1 title'
        assert columns[2].title() == 'Column 2 title'
        assert columns[3].title() == 'Column 3 title'

        assert columns[1].cells().size() == 4

        List<Cell> cells = columns[1].cells()

        assert cells[0].value() == 'cell 11'
        assert cells[1].value() == 'cell 21'
        assert cells[2].value() == 'cell 31'
        assert cells[3].value() == 'cell 41'

        assert columns[2].cells()[3].value() == 'cell 42'
        assert columns[2].cell('cell 42').value() == 'cell 42'

        List<Tr> rows = data_grid.rows()
        assert rows[0].cells().size() == 3

        assert rows[0].title() == 'Row 1'
        assert rows[1].title() == 'Row 2'
        assert rows[2].title() == 'Row 3'
        assert rows[3].title() == 'Row 4'

        cells = rows[1].cells()

        assert cells[0].value() == 'cell 21'
        assert cells[1].value() == 'cell 22'
        assert cells[2].value() == 'cell 23'

        assert rows[2].cells()[1].value() == 'cell 32'
        assert rows[2].cell('cell 32').value() == 'cell 32'
    }

    @Test
    @DisplayName("Should access table column by title")
    void columnByTitle() {
        DataGrid data_grid = $('#data_grid') as Table

        assert data_grid.column('').title() == ''
        assert data_grid.column('Column 1 title').title() == 'Column 1 title'
        assert data_grid.column('Column 2 title').title() == 'Column 2 title'
        assert data_grid.column('Column 3 title').title() == 'Column 3 title'
    }

    @Test
    @DisplayName("Should access table row by title")
    void rowByTitle() {
        DataGrid data_grid = $('#data_grid') as Table

        assert data_grid.row('Row 1').title() == 'Row 1'
        assert data_grid.row('Row 2').title() == 'Row 2'
        assert data_grid.row('Row 3').title() == 'Row 3'
        assert data_grid.row('Row 4').title() == 'Row 4'
    }

    @Test
    @DisplayName("Should find table by caption and access footer rows")
    void captionAndFooterRows() {
        DataGrid grid = dataGrid('DataGrid Caption')
        assert grid.id() == 'data_grid'
        assert grid.title() == 'DataGrid Caption'

        assert grid.footerRows().size() == 1
        assert grid.footerRows()[0].title() == 'Total'
        assert grid.footerRow('Total').title() == 'Total'
        assert grid.footerRow('Total').cells().collect { it.value() } == ['footer 1', 'footer 2', 'footer 3']
        assert grid.footerRow('Missing') == null

        grid.should {
            have title('DataGrid Caption')
            have 1.footerRows
            have footerRows('Total')
        }

        grid.footerRow('Total').should {
            have title('Total')
            have 3.cells
            have cells('footer 1', 'footer 2', 'footer 3')
        }
    }

    @Test
    @DisplayName("Should normalize trimmed 'null' and 'undefined' cell captions consistently in Tr.cell() and Th.cell()")
    void nullNormalizedCellLookups() {
        sc.tyro.core.Config.provider.runScript("""
            const existing = document.getElementById('null_norm_table');
            if (existing) existing.remove();
            const tbl = document.createElement('table');
            tbl.id = 'null_norm_table';
            tbl.innerHTML = `
                <thead><tr><th></th><th>NullCol</th><th>UndefCol</th><th>PlainCol</th></tr></thead>
                <tbody>
                    <tr><th>NullRow</th><td id="td_null">  null  </td><td id="td_undef">  undefined  </td><td id="td_plain">hello</td></tr>
                    <tr><th>PlainRow</th><td>alpha</td><td>beta</td><td>gamma</td></tr>
                </tbody>
            `;
            document.body.appendChild(tbl);
        """)
        try {
            Table tbl = $('#null_norm_table') as Table
            Tr nullRow = tbl.row('NullRow')
            Tr plainRow = tbl.row('PlainRow')
            Th nullCol = tbl.column('NullCol')
            Th undefCol = tbl.column('UndefCol')
            Th plainCol = tbl.column('PlainCol')

            assert nullRow.cell(null).id() == 'td_null'
            assert nullRow.cell('null') == null
            assert nullRow.cell('undefined') == null
            assert plainRow.cell(null) == null

            assert nullCol.cell(null).id() == 'td_null'
            assert nullCol.cell('null') == null
            assert undefCol.cell(null).id() == 'td_undef'
            assert undefCol.cell('undefined') == null
            assert plainCol.cell(null) == null
        } finally {
            sc.tyro.core.Config.provider.runScript("document.getElementById('null_norm_table')?.remove()")
        }
    }
}
