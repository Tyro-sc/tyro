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
    private static final Object UNSUPPORTED_KEY = new Object()
    private static final Set<String> STANDARD_EQUALITY_CLASSES = Collections.unmodifiableSet(new HashSet<>([
            'sc.tyro.core.component.Component',
            'sc.tyro.core.component.Item',
            'sc.tyro.core.component.Group',
            'sc.tyro.core.component.DescriptionTerm',
            'sc.tyro.core.component.DescriptionDetail',
            'sc.tyro.core.component.datagrid.Row',
            'sc.tyro.core.component.datagrid.Column',
            'sc.tyro.core.component.datagrid.Cell',
            'sc.tyro.core.hamcrest.matcher.property.dummy.DummyItem',
            'sc.tyro.core.hamcrest.matcher.property.dummy.DummyGroup',
            'sc.tyro.core.hamcrest.matcher.property.dummy.DummyDescriptionTerm',
            'sc.tyro.core.hamcrest.matcher.property.dummy.DummyDescriptionDetail',
            'sc.tyro.core.hamcrest.matcher.property.dummy.DummyRow',
            'sc.tyro.core.hamcrest.matcher.property.dummy.DummyColumn',
            'sc.tyro.core.hamcrest.matcher.property.dummy.DummyCell',
            'sc.tyro.bundle.html5.list.Option',
            'sc.tyro.bundle.html5.list.Li'
    ]))
    private static final ClassValue<Boolean> USES_STANDARD_EQUALITY = new ClassValue<Boolean>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            try {
                Class<?> target = type.name.contains('$MockitoMock$') && type.superclass != null ? type.superclass : type
                Class<?> declaring = target.getMethod('equals', Object).declaringClass
                return STANDARD_EQUALITY_CLASSES.contains(declaring.name)
            } catch (NoSuchMethodException ignored) {
                return false
            }
        }
    }

    private final List<E> expected

    protected CollectionPropertyMatcher(Class<S> expectedType, List<E> expected) {
        super(expectedType)
        this.expected = expected != null
                ? Collections.unmodifiableList(new ArrayList<>(expected))
                : Collections.emptyList()
    }

    protected abstract List<E> actualElements(S component)

    protected abstract String elementLabel(E element)

    @SuppressWarnings('UnusedMethodParameter')
    protected Object comparisonKey(E element) {
        UNSUPPORTED_KEY
    }

    protected abstract String propertyName()

    @Override
    protected boolean matchesSafely(S component) {
        List<E> actual = actualElements(component)
        if (actual.size() != expected.size()) {
            return false
        }
        if (actual.empty) {
            return true
        }
        if (!allUseStandardEquality(actual) || !allUseStandardEquality(expected)) {
            return matchesByEquals(actual)
        }
        List<Object> actualKeys = new ArrayList<>(actual.size())
        boolean hasCompositeKey = false
        for (E element : actual) {
            Object raw = comparisonKey(element)
            if (raw.is(UNSUPPORTED_KEY)) {
                return matchesByEquals(actual)
            }
            if (isCompositeKey(raw)) {
                hasCompositeKey = true
            }
            actualKeys.add(raw)
        }
        List<Object> expectedKeys = new ArrayList<>(expected.size())
        for (E item : expected) {
            Object raw = comparisonKey(item)
            if (raw.is(UNSUPPORTED_KEY)) {
                return matchesByEquals(actual)
            }
            if (isCompositeKey(raw)) {
                hasCompositeKey = true
            }
            expectedKeys.add(raw)
        }
        if (hasCompositeKey) {
            return matchesCachedKeysByGroovyEquals(actualKeys, expectedKeys)
        }
        Map<Object, Integer> counts = new HashMap<>(actualKeys.size() * 2)
        for (Object raw : actualKeys) {
            Object key = normalizeKey(raw)
            Integer current = counts.get(key)
            counts.put(key, current == null ? 1 : current + 1)
        }
        for (Object raw : expectedKeys) {
            Object key = normalizeKey(raw)
            Integer remaining = counts.get(key)
            if (remaining == null || remaining == 0) {
                return false
            }
            counts.put(key, remaining - 1)
        }
        return true
    }

    private boolean matchesByEquals(List<E> actual) {
        List<E> remaining = new ArrayList<>(actual)
        for (E item : expected) {
            if (!remaining.remove(item)) {
                return false
            }
        }
        return true
    }

    private static boolean matchesCachedKeysByGroovyEquals(List<Object> actualKeys, List<Object> expectedKeys) {
        List<Object> remaining = new ArrayList<>(actualKeys)
        for (Object expectedKey : expectedKeys) {
            int matchIdx = -1
            for (int i = 0; i < remaining.size(); i++) {
                if (remaining.get(i) == expectedKey) {
                    matchIdx = i
                    break
                }
            }
            if (matchIdx < 0) {
                return false
            }
            remaining.remove(matchIdx)
        }
        return true
    }

    private static boolean allUseStandardEquality(List<?> elements) {
        for (Object element : elements) {
            if (element != null && !USES_STANDARD_EQUALITY.get(element.class)) {
                return false
            }
        }
        return true
    }

    private static boolean isCompositeKey(Object key) {
        key != null && (key instanceof Collection || key instanceof Map || key.getClass().isArray())
    }

    private static Object normalizeKey(Object key) {
        if (key instanceof GString) {
            return key.toString()
        }
        if (key instanceof Number) {
            if (key instanceof Double && (key.isNaN() || key.isInfinite())) {
                return key
            }
            if (key instanceof Float && (key.isNaN() || key.isInfinite())) {
                return Double.valueOf(key.doubleValue())
            }
            BigDecimal bd
            if (key instanceof BigDecimal) {
                bd = (BigDecimal) key
            } else if (key instanceof BigInteger) {
                bd = new BigDecimal((BigInteger) key)
            } else if (key instanceof Integer || key instanceof Long || key instanceof Short || key instanceof Byte) {
                bd = BigDecimal.valueOf(key.longValue())
            } else {
                bd = BigDecimal.valueOf(key.doubleValue())
            }
            return bd.compareTo(BigDecimal.ZERO) == 0 ? BigDecimal.ZERO : bd.stripTrailingZeros()
        }
        return key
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
