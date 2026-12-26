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

/**
 * @author David Avenante
 * @since 1.0.0
 */
@CssIdentifier('table')
class Table extends DataGrid {
    @Override
    List<Th> columns() {
        provider.findAll(Th, By.expression('[id="' + id() + '"] > thead > tr:last-of-type > th'))
    }

    @Override
    List<Tr> rows() {
        provider.findAll(Tr, By.expression('[id="' + id() + '"] tbody tr'))
    }

    @Override
    Tr row(String title) {
        rows().find { it.title() == title }
    }

    @Override
    Th column(String title) {
        columns().find { it.title() == title }
    }

    @Override
    List<Tr> footerRows() {
        String selector = provider.eval(id(), "'#' + CSS.escape(it.id) + ' > tfoot > tr'")
        provider.findAll(Tr, By.expression(selector))
    }

    @Override
    Tr footerRow(String title) {
        footerRows().find { it.title() == title }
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
