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

import org.hamcrest.Description
import sc.tyro.core.component.DescriptionList
import sc.tyro.core.hamcrest.PropertyMatcher

/**
 * @author David Avenante
 * @since 1.8.0
 */
class DescriptionMatcher extends PropertyMatcher<DescriptionList> {
    private final String term
    private final String value

    DescriptionMatcher(String term, String value) {
        super(DescriptionList)
        this.term = term
        this.value = value
    }

    @Override
    protected boolean matchesSafely(DescriptionList component) {
        component.description(term)?.text() == value
    }

    @Override
    void describeTo(Description description) {
        description.appendText("description for ").appendValue(term).appendText(' ').appendValue(value)
    }

    @Override
    protected void describeMismatchSafely(DescriptionList component, Description mismatchDescription) {
        mismatchDescription.appendText("has description for ").appendValue(term).appendText(' ').appendValue(component.description(term)?.text())
    }
}
