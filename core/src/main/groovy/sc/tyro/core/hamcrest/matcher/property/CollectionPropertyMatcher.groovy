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
import sc.tyro.core.hamcrest.PropertyMatcher

/**
 * Shared base class for property matchers that compare an expected collection of
 * child components against the actual collection exposed by a parent component.
 *
 * @param <S> the support interface of the component being matched
 * @param <E> the element type in the matched collection
 *
 * @author David Avenante
 * @since 1.8.0
 */
abstract class CollectionPropertyMatcher<S, E> extends PropertyMatcher<S> {
    private final List<E> expected
    private List<E> actual

    protected CollectionPropertyMatcher(List<E> expected) {
        this.expected = expected != null
                ? Collections.unmodifiableList(new ArrayList<>(expected))
                : Collections.emptyList()
    }

    protected abstract List<E> actualElements(S component)

    protected abstract String elementLabel(E element)

    protected abstract String propertyName()

    @Override
    protected boolean matchesSafely(S component) {
        actual = actualElements(component)
        actual.size() == expected.size() && actual.containsAll(expected)
    }

    @Override
    void describeTo(Description description) {
        description.appendText("${propertyName()} ")
        description.appendValueList('[', ', ', ']', expected.collect { elementLabel(it) })
    }

    @Override
    protected void describeMismatchSafely(S component, Description mismatchDescription) {
        List<E> current = actual != null ? actual : actualElements(component)
        mismatchDescription.appendText("has ${propertyName()} ")
        mismatchDescription.appendValueList('[', ', ', ']', current.collect { elementLabel(it) })
    }
}
