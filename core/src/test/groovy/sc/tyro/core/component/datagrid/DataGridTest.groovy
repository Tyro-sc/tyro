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
package sc.tyro.core.component.datagrid

import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import sc.tyro.core.component.Component
import sc.tyro.core.support.property.ColumnSupport
import sc.tyro.core.support.property.FooterSupport
import sc.tyro.core.support.property.RowSupport
import sc.tyro.core.support.property.TitleSupport
import sc.tyro.core.support.state.EmptySupport

/**
 * @author David Avenante
 * @since 1.0.0
 */
@DisplayName("DataGrid Component Tests")
class DataGridTest {
    @Test
    @DisplayName("Should have expected Inheritance")
    void inheritance() {
        assert DataGrid in Component
        assert DataGrid in ColumnSupport
        assert DataGrid in RowSupport
        assert DataGrid in FooterSupport
        assert DataGrid in TitleSupport
        assert DataGrid in EmptySupport
    }
}