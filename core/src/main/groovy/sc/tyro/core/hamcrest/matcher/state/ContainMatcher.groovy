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
package sc.tyro.core.hamcrest.matcher.state

import org.hamcrest.Description
import sc.tyro.core.component.Component
import sc.tyro.core.hamcrest.StateMatcher

/**
 * @author David Avenante
 * @since 1.0.0
 */
class ContainMatcher extends StateMatcher<Component> {
    private final List<Component> components

    ContainMatcher(Component... components) {
        this(components ? Arrays.asList(components) : [])
    }

    ContainMatcher(Collection<? extends Component> components) {
        super(Component)
        this.components = components ? Collections.unmodifiableList(new ArrayList<>(components)) : Collections.emptyList() as List<Component>
    }

    @Override
    protected boolean matchesSafely(Component container, Description mismatchDescription) {
        List<Component> missing = components.findAll { !container.contains(it) }
        if (missing.empty) {
            return true
        }
        mismatchDescription.appendText("does not contain expected component(s): ${missing}")
        false
    }

    @Override
    void describeTo(Description description) {
        description.appendText("contain ${components}")
    }
}