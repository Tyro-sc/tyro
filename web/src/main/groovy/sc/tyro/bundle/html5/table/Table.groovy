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

import sc.tyro.core.By
import sc.tyro.core.component.datagrid.DataGrid
import sc.tyro.web.CssIdentifier
import sc.tyro.web.internal.CssSelectors

/**
 * @author David Avenante
 * @since 1.0.0
 */
@CssIdentifier('table')
class Table extends DataGrid {
    @Override
    List<Th> columns() {
        provider.findAll(Th, By.expression("${CssSelectors.byId(id())} > thead > tr:last-of-type > th"))
    }

    @Override
    List<Tr> rows() {
        provider.findAll(Tr, By.expression("${CssSelectors.byId(id())} tbody tr"))
    }

    @Override
    Tr row(String title) {
        if (!TableQueries.usesDefaultMethod(this, Table, 'rows')) {
            return rows().find { it.title() == title }
        }
        TableQueries.rowByTitle(this, ':scope tbody tr', title)
    }

    @Override
    Th column(String title) {
        if (!TableQueries.usesDefaultMethod(this, Table, 'columns')) {
            return columns().find { it.title() == title }
        }
        TableQueries.columnByTitle(this, title)
    }

    @Override
    List<Tr> footerRows() {
        provider.findAll(Tr, By.expression("${CssSelectors.byId(id())} > tfoot > tr"))
    }

    @Override
    Tr footerRow(String title) {
        if (!TableQueries.usesDefaultMethod(this, Table, 'footerRows')) {
            return footerRows().find { it.title() == title }
        }
        TableQueries.rowByTitle(this, ':scope > tfoot > tr', title)
    }

    @Override
    String title() {
        provider.eval(id(), "it.caption?.textContent?.trim() ?? ''")
    }

    @Override
    boolean empty() {
        provider.check(id(), "!it.querySelector(':scope tbody tr')")
    }
}
