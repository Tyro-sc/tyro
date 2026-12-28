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
package sc.tyro.web.internal

import org.codehaus.groovy.reflection.CachedMethod
import sc.tyro.bundle.html5.*
import sc.tyro.bundle.html5.heading.*
import sc.tyro.bundle.html5.input.*
import sc.tyro.bundle.html5.list.*
import sc.tyro.bundle.html5.table.Table
import sc.tyro.bundle.html5.table.Td
import sc.tyro.bundle.html5.table.Th
import sc.tyro.bundle.html5.table.Tr
import sc.tyro.core.component.Component
import sc.tyro.core.support.property.LabelSupport
import sc.tyro.core.support.property.PlaceholderSupport

/**
 * Maps exact built-in HTML5 component types and property lookup names to CSP-safe extractor keys
 * defined in {@code tyro.js}. Returns {@code null} for any custom subclass or dynamically
 * overridden {@link MetaClass} method so callers safely fall back to Groovy evaluation.
 */
final class PropertyExtractors {
    private static final Class[] NO_ARGS = new Class[0]

    private static final Set<Class<? extends Component>> TEXT_CONTENT_TYPES = [
            A, H1, H2, H3, H4, H5, H6, P, Span, sc.tyro.bundle.html5.Label, Pre, Small, Strong,
            B, I, U, S, Code, Kbd, Mark, Del, Samp, Cite, Q, Time, Dfn, Data, Legend
    ] as Set<Class<? extends Component>>

    private static final Set<Class<? extends Component>> TEXT_CONTENT_TRIM_TYPES = [
            Li, Dd, Dt
    ] as Set<Class<? extends Component>>

    private static final Set<Class<? extends Component>> BUILTIN_STRING_VALUE_INPUT_TYPES = [
            InputTypeColor, InputTypeDate, InputTypeDateTimeLocal, InputTypeEmail,
            InputTypeFile, InputTypeMonth, InputTypePassword, InputTypeSearch,
            InputTypeTel, InputTypeText, InputTypeTime, InputTypeURL, InputTypeWeek,
            TextArea, DataList
    ] as Set<Class<? extends Component>>

    private static final Set<Class<? extends Component>> BUILTIN_INPUT_TYPES = (
            BUILTIN_STRING_VALUE_INPUT_TYPES + [InputTypeNumber, InputTypeRange]
    ) as Set<Class<? extends Component>>

    private static final Set<Class<? extends Component>> LABEL_FOR_TYPES = (
            BUILTIN_INPUT_TYPES + [InputTypeCheckBox, InputTypeRadio, Select, MultiSelect, Meter, Progress]
    ) as Set<Class<? extends Component>>

    private PropertyExtractors() {
    }

    static String matcherFor(Class<? extends Component> type, String property) {
        if (type == null) {
            return null
        }
        switch (property) {
            case 'text':
                return textMatcherFor(type)
            case 'title':
                return titleMatcherFor(type)
            case 'value':
                return valueMatcherFor(type)
            case 'label':
                return labelMatcherFor(type)
            case 'placeholder':
                return placeholderMatcherFor(type)
            case 'labelOrPlaceholder':
                return labelOrPlaceholderMatcherFor(type)
            default:
                return null
        }
    }

    private static boolean hasUnmodifiedGroovyMethod(Class<?> type, String methodName) {
        MetaMethod mm = GroovySystem.metaClassRegistry.getMetaClass(type).pickMethod(methodName, NO_ARGS)
        mm instanceof CachedMethod
    }

    private static String textMatcherFor(Class<?> type) {
        if (!hasUnmodifiedGroovyMethod(type, 'text')) {
            return null
        }
        if (type == Button) {
            return 'buttonText'
        }
        if (TEXT_CONTENT_TYPES.contains(type)) {
            return 'textContent'
        }
        if (TEXT_CONTENT_TRIM_TYPES.contains(type)) {
            return 'textContentTrim'
        }
        if (type == Details) {
            return 'detailsText'
        }
        return null
    }

    private static String titleMatcherFor(Class<?> type) {
        if (!hasUnmodifiedGroovyMethod(type, 'title')) {
            return null
        }
        if (type == Table) {
            return 'tableTitle'
        }
        if (type == Tr) {
            return 'trTitle'
        }
        if (type == Th) {
            return 'textContentTrim'
        }
        if (type == Div) {
            return 'emptyString'
        }
        if (type == Dfn || type == Abbr) {
            return 'attrTitle'
        }
        return null
    }

    private static String valueMatcherFor(Class<?> type) {
        if (!hasUnmodifiedGroovyMethod(type, 'value')) {
            return null
        }
        if (type == Option) {
            return 'optionValue'
        }
        if (type == OptionGroup) {
            return 'attrLabel'
        }
        if (type == Td || type == Li) {
            return 'textContentTrim'
        }
        if (type == Data || BUILTIN_STRING_VALUE_INPUT_TYPES.contains(type)) {
            return 'elValue'
        }
        return null
    }

    private static String labelMatcherFor(Class<?> type) {
        if (!LabelSupport.isAssignableFrom(type) || !hasUnmodifiedGroovyMethod(type, 'label')) {
            return null
        }
        if (LABEL_FOR_TYPES.contains(type)) {
            return 'labelFor'
        }
        return null
    }

    private static String placeholderMatcherFor(Class<?> type) {
        if (!PlaceholderSupport.isAssignableFrom(type) || !hasUnmodifiedGroovyMethod(type, 'placeholder')) {
            return null
        }
        if (BUILTIN_INPUT_TYPES.contains(type)) {
            return 'placeholder'
        }
        return null
    }

    private static String labelOrPlaceholderMatcherFor(Class<?> type) {
        String labelMatcher = labelMatcherFor(type)
        if (labelMatcher == null) {
            return null
        }
        if (BUILTIN_INPUT_TYPES.contains(type)) {
            return hasUnmodifiedGroovyMethod(type, 'placeholder') ? 'labelOrPlaceholder' : null
        }
        return labelMatcher
    }
}
