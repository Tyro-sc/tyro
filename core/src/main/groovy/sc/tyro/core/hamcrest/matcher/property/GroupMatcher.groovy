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

import sc.tyro.core.component.Group
import sc.tyro.core.hamcrest.matcher.property.dummy.DummyGroup
import sc.tyro.core.support.property.GroupSupport

import static java.lang.String.valueOf

/**
 * @author David Avenante
 * @since 1.0.0
 */
class GroupMatcher extends CollectionPropertyMatcher<GroupSupport, Group> {
    GroupMatcher(String... values) {
        super(GroupSupport, values ? values.collect { new DummyGroup(it) } : [])
    }

    GroupMatcher(Group... groups) {
        super(GroupSupport, groups ? Arrays.asList(groups) : [])
    }

    @Override
    protected List<Group> actualElements(GroupSupport component) {
        component.groups()
    }

    @Override
    protected String elementLabel(Group element) {
        valueOf(element.value())
    }

    @Override
    protected Object comparisonKey(Group element) {
        element.value()
    }

    @Override
    protected String propertyName() {
        'group(s)'
    }
}
