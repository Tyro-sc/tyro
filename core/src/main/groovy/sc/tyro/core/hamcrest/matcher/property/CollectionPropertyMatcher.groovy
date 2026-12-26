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

    protected CollectionPropertyMatcher(Class<S> expectedType, List<E> expected) {
        super(expectedType)
        this.expected = expected != null
                ? Collections.unmodifiableList(new ArrayList<>(expected))
                : Collections.emptyList()
    }

    protected abstract List<E> actualElements(S component)

    protected abstract String elementLabel(E element)

    protected Object comparisonKey(E element) {
        elementLabel(element)
    }

    protected abstract String propertyName()

    @Override
    protected boolean matchesSafely(S component) {
        List<E> actual = actualElements(component)
        if (actual.size() != expected.size()) {
            return false
        }
        Map<Object, Integer> counts = new HashMap<>(actual.size() * 2)
        for (E element : actual) {
            Object key = normalizeKey(comparisonKey(element))
            Integer current = counts.get(key)
            counts.put(key, current == null ? 1 : current + 1)
        }
        for (E item : expected) {
            Object key = normalizeKey(comparisonKey(item))
            Integer remaining = counts.get(key)
            if (remaining == null || remaining == 0) {
                return false
            }
            counts.put(key, remaining - 1)
        }
        return true
    }

    private static Object normalizeKey(Object key) {
        key instanceof GString ? key.toString() : key
    }

    @Override
    void describeTo(Description description) {
        description.appendText("${propertyName()} ")
        description.appendValueList('[', ', ', ']', expected.collect { elementLabel(it) })
    }

    @Override
    protected void describeMismatchSafely(S component, Description mismatchDescription) {
        mismatchDescription.appendText("has ${propertyName()} ")
        mismatchDescription.appendValueList('[', ', ', ']', actualElements(component).collect { elementLabel(it) })
    }
}
