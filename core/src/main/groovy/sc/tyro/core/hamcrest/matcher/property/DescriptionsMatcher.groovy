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

import sc.tyro.core.component.DescriptionDetail
import sc.tyro.core.component.DescriptionList
import sc.tyro.core.hamcrest.matcher.property.dummy.DummyDescriptionDetail

import static java.lang.String.valueOf

/**
 * @author David Avenante
 * @since 1.8.0
 */
class DescriptionsMatcher extends CollectionPropertyMatcher<DescriptionList, DescriptionDetail> {
    private final String term

    DescriptionsMatcher(String term, String... values) {
        super(DescriptionList, values ? values.collect { new DummyDescriptionDetail(it) } : [])
        this.term = term
    }

    DescriptionsMatcher(String term, DescriptionDetail... details) {
        super(DescriptionList, details ? Arrays.asList(details) : [])
        this.term = term
    }

    @Override
    protected List<DescriptionDetail> actualElements(DescriptionList component) {
        component.descriptions(term)
    }

    @Override
    protected String elementLabel(DescriptionDetail element) {
        valueOf(element.text())
    }

    @Override
    protected Object comparisonKey(DescriptionDetail element) {
        element.text()
    }

    @Override
    protected String propertyName() {
        "description(s) for '${term}'"
    }
}
