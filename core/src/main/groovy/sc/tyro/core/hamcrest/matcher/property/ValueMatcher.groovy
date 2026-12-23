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
import org.hamcrest.Matcher
import sc.tyro.core.hamcrest.PropertyMatcher
import sc.tyro.core.support.property.ValueSupport

/**
 * @author David Avenante
 * @since 1.0.0
 */
class ValueMatcher extends PropertyMatcher<ValueSupport> {
    private final Object value
    private final Matcher<?> matcher

    ValueMatcher(Object value) {
        super(ValueSupport)
        if (value instanceof Matcher) {
            this.value = null
            this.matcher = (Matcher<?>) value
        } else {
            this.value = value
            this.matcher = null
        }
    }

    ValueMatcher(Matcher<?> matcher) {
        super(ValueSupport)
        this.value = null
        this.matcher = matcher
    }

    @Override
    protected boolean matchesSafely(ValueSupport component) {
        Object actual = component.value()
        matcher != null ? matcher.matches(actual) : actual == value
    }

    @Override
    void describeTo(Description description) {
        description.appendText('value ')
        if (matcher != null) {
            description.appendDescriptionOf(matcher)
        } else {
            description.appendValue(value)
        }
    }

    @Override
    protected void describeMismatchSafely(ValueSupport component, Description mismatchDescription) {
        mismatchDescription.appendText('has value ').appendValue(component.value())
    }
}
