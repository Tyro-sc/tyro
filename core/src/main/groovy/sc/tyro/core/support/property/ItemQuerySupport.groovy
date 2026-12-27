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
package sc.tyro.core.support.property

import sc.tyro.core.component.Item

/**
 * Optional capability for {@link ItemSupport} components that can query filtered subsets of items
 * directly (for example via CSS selectors) instead of scanning every item individually.
 *
 * @since 1.8.0
 */
interface ItemQuerySupport extends ItemSupport {
    List<? extends Item> selectedItems()

    List<? extends Item> unselectedItems()

    List<? extends Item> disabledItems()

    List<?> selectedItemValues()

    List<?> unselectedItemValues()

    List<?> disabledItemValues()
}
