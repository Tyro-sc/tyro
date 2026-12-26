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
import sc.tyro.core.support.property.FooterSupport

import static java.lang.String.valueOf

/**
 * @author David Avenante
 * @since 1.8.0
 */
class FooterRowMatcher extends CollectionPropertyMatcher<FooterSupport, Row> {
    FooterRowMatcher(String... values) {
        super(FooterSupport, values ? values.collect { new DummyRow(it) } : [])
    }

    FooterRowMatcher(Row... rows) {
        super(FooterSupport, rows ? Arrays.asList(rows) : [])
    }

    @Override
    protected List<Row> actualElements(FooterSupport component) {
        component.footerRows()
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
        'footer row(s)'
    }
}
