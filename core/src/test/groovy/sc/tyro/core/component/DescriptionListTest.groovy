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
package sc.tyro.core.component

import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import sc.tyro.core.support.property.TextSupport
import sc.tyro.core.support.state.EmptySupport

/**
 * @author David Avenante
 * @since 1.0.0
 */
@DisplayName("DescriptionList Component Tests")
class DescriptionListTest {
    @Test
    @DisplayName("Should have expected inheritance")
    void inheritance() {
        assert DescriptionList in Component
        assert DescriptionList in EmptySupport

        assert DescriptionTerm in Component
        assert DescriptionTerm in TextSupport

        assert DescriptionDetail in Component
        assert DescriptionDetail in TextSupport
    }

    @Test
    @DisplayName("Should compare DescriptionTerm and DescriptionDetail by text and compute hashCode")
    void equalityAndHashCode() {
        DescriptionTerm term1 = new DescriptionTerm() {
            @Override
            String text() { 'Coffee' }
        }
        DescriptionTerm term2 = new DescriptionTerm() {
            @Override
            String text() { 'Coffee' }
        }
        DescriptionTerm term3 = new DescriptionTerm() {
            @Override
            String text() { 'Tea' }
        }

        assert term1.equals(term1)
        assert term1 == term2
        assert term1 != term3
        assert !term1.equals('Coffee')
        assert term1.hashCode() == term2.hashCode()

        DescriptionDetail detail1 = new DescriptionDetail() {
            @Override
            String text() { 'Black hot drink' }
        }
        DescriptionDetail detail2 = new DescriptionDetail() {
            @Override
            String text() { 'Black hot drink' }
        }
        DescriptionDetail detail3 = new DescriptionDetail() {
            @Override
            String text() { 'Green drink' }
        }

        assert detail1.equals(detail1)
        assert detail1 == detail2
        assert detail1 != detail3
        assert !detail1.equals('Black hot drink')
        assert detail1.hashCode() == detail2.hashCode()
    }
}

