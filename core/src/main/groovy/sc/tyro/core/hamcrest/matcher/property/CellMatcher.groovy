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
package sc.tyro.core.hamcrest.matcher.property

import sc.tyro.core.component.datagrid.Cell
import sc.tyro.core.hamcrest.matcher.property.dummy.DummyCell
import sc.tyro.core.support.property.CellSupport

import static java.lang.String.valueOf

/**
 * @author David Avenante
 * @since 1.0.0
 */
class CellMatcher extends CollectionPropertyMatcher<CellSupport, Cell> {
    CellMatcher(String... values) {
        super(CellSupport, values ? values.collect { new DummyCell(it) } : [])
    }

    CellMatcher(Cell... cells) {
        super(CellSupport, cells ? Arrays.asList(cells) : [])
    }

    @Override
    protected List<Cell> actualElements(CellSupport component) {
        component.cells()
    }

    @Override
    protected String elementLabel(Cell element) {
        valueOf(element.value())
    }

    @Override
    protected Object comparisonKey(Cell element) {
        element.value()
    }

    @Override
    protected String propertyName() {
        'cell(s)'
    }
}
