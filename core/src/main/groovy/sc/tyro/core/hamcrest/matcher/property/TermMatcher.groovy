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

import sc.tyro.core.component.DescriptionList
import sc.tyro.core.component.DescriptionTerm
import sc.tyro.core.hamcrest.matcher.property.dummy.DummyDescriptionTerm

import static java.lang.String.valueOf

/**
 * @author David Avenante
 * @since 1.8.0
 */
class TermMatcher extends CollectionPropertyMatcher<DescriptionList, DescriptionTerm> {
    TermMatcher(String... values) {
        super(DescriptionList, values ? values.collect { new DummyDescriptionTerm(it) } : [])
    }

    TermMatcher(DescriptionTerm... terms) {
        super(DescriptionList, terms ? Arrays.asList(terms) : [])
    }

    @Override
    protected List<DescriptionTerm> actualElements(DescriptionList component) {
        component.terms()
    }

    @Override
    protected String elementLabel(DescriptionTerm element) {
        valueOf(element.text())
    }

    @Override
    protected Object comparisonKey(DescriptionTerm element) {
        element.text()
    }

    @Override
    protected String propertyName() {
        'term(s)'
    }
}
