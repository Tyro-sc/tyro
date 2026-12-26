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

import sc.tyro.core.component.datagrid.Row
import sc.tyro.core.hamcrest.matcher.property.dummy.DummyRow
import sc.tyro.core.support.property.RowSupport

import static java.lang.String.valueOf

/**
 * @author David Avenante
 * @since 1.0.0
 */
class RowMatcher extends CollectionPropertyMatcher<RowSupport, Row> {
    RowMatcher(String... values) {
        super(RowSupport, values ? values.collect { new DummyRow(it) } : [])
    }

    RowMatcher(Row... rows) {
        super(RowSupport, rows ? Arrays.asList(rows) : [])
    }

    @Override
    protected List<Row> actualElements(RowSupport component) {
        component.rows()
    }

    @Override
    protected String elementLabel(Row element) {
        valueOf(element.title())
    }

    @Override
    protected Object comparisonKey(Row element) {
        element.title()
    }

    @Override
    protected String propertyName() {
        'row(s)'
    }
}
