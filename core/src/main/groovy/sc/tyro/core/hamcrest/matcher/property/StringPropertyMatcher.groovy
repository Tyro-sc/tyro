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

/**
 * Shared base class for property matchers that compare a component's string
 * property against either an exact expected string or a Hamcrest {@link Matcher}.
 *
 * @param <S> the support interface of the component being matched
 *
 * @author David Avenante
 * @since 1.8.0
 */
abstract class StringPropertyMatcher<S> extends PropertyMatcher<S> {
    private final String expected
    private final Matcher<? super String> matcher

    protected StringPropertyMatcher(Class<S> expectedType, String expected) {
        super(expectedType)
        this.expected = expected
        this.matcher = null
    }

    protected StringPropertyMatcher(Class<S> expectedType, Matcher<? super String> matcher) {
        super(expectedType)
        this.expected = null
        this.matcher = matcher
    }

    protected abstract String actualValue(S component)

    protected abstract String propertyName()

    @Override
    protected boolean matchesSafely(S component) {
        String actual = actualValue(component)
        matcher != null ? matcher.matches(actual) : actual == expected
    }

    @Override
    void describeTo(Description description) {
        description.appendText("${propertyName()} ")
        if (matcher != null) {
            description.appendDescriptionOf(matcher)
        } else {
            description.appendValue(expected)
        }
    }

    @Override
    protected void describeMismatchSafely(S component, Description mismatchDescription) {
        mismatchDescription.appendText("has ${propertyName()} ").appendValue(actualValue(component))
    }
}
