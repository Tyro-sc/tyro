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
import sc.tyro.core.support.property.FooterSupport

/**
 * @author David Avenante
 * @since 1.8.0
 */
class FooterRowSizeMatcher extends PropertyMatcher<FooterSupport> {
    private final Integer number

    FooterRowSizeMatcher(Integer number) {
        super(FooterSupport)
        this.number = number
    }

    @Override
    protected boolean matchesSafely(FooterSupport component) {
        component.footerRows().size() == number
    }

    @Override
    void describeTo(Description description) {
        description.appendText(number + ' footer row(s)')
    }

    @Override
    protected void describeMismatchSafely(FooterSupport component, Description mismatchDescription) {
        mismatchDescription.appendText('has ' + component.footerRows().size()).appendText(' footer row(s)')
    }
}
