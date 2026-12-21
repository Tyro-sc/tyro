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
package sc.tyro.core.hamcrest

import org.hamcrest.Matcher
import sc.tyro.core.component.Component
import sc.tyro.core.component.Group
import sc.tyro.core.component.Item
import sc.tyro.core.component.datagrid.Cell
import sc.tyro.core.component.datagrid.Column
import sc.tyro.core.component.datagrid.Row
import sc.tyro.core.hamcrest.matcher.property.*
import sc.tyro.core.hamcrest.matcher.state.*
import sc.tyro.core.support.property.*
import sc.tyro.core.support.state.*

/**
 * @author David Avenante
 * @since 1.0.0
 */
class Matchers {
    static <T> Matcher<T> has(Matcher<T> matcher) { new Has(matcher) }

    // States
    static Matcher<Component> enabled() { new EnabledMatcher() }

    static Matcher<Component> disabled() { new DisabledMatcher() }

    static Matcher<Component> available() { new AvailableMatcher() }

    static Matcher<Component> missing() { new MissingMatcher() }

    static Matcher<Component> visible() { new VisibleMatcher() }

    static Matcher<Component> hidden() { new HiddenMatcher() }

    static Matcher<EmptySupport> empty() { new EmptyMatcher() }

    static Matcher<EmptySupport> filled() { new FilledMatcher() }

    static Matcher<FocusSupport> focused() { new FocusedMatcher() }

    static Matcher<ReadOnlySupport> readOnly() { new ReadOnlyMatcher() }

    static Matcher<RequiredSupport> required() { new RequiredMatcher() }

    static Matcher<RequiredSupport> optional() { new OptionalMatcher() }

    static Matcher<CheckSupport> checked() { new CheckedMatcher() }

    static Matcher<CheckSupport> unchecked() { new UnCheckedMatcher() }

    static Matcher<SelectSupport> selected() { new SelectedMatcher() }

    static Matcher<SelectSupport> unselected() { new UnSelectedMatcher() }

    static Matcher<SwitchSupport> on() { new SwitchedOnMatcher() }

    static Matcher<SwitchSupport> off() { new SwitchedOffMatcher() }

    static Matcher<RangeSupport> inRange() { new InRangeMatcher() }

    static Matcher<RangeSupport> outOfRange() { new OutOfRangeMatcher() }

    static Matcher<ValiditySupport> valid() { new ValidMatcher() }

    static Matcher<ValiditySupport> invalid() { new InvalidMatcher() }

    static Matcher<Component> contain(Component... components) { new ContainMatcher(components) }

    static Matcher<CollapseSupport> expanded() { new ExpandedMatcher() }

    static Matcher<CollapseSupport> collapsed() { new CollapsedMatcher() }

    static Matcher<LevelSupport> low() { new LowMatcher() }

    static Matcher<LevelSupport> high() { new HighMatcher() }

    static Matcher<LevelSupport> optimum() { new OptimumMatcher() }

    // Properties
    static Matcher<LabelSupport> label(String label) { new LabelMatcher(label) }

    static Matcher<PlaceholderSupport> placeholder(String placeholder) { new PlaceholderMatcher(placeholder) }

    static Matcher<MaximumSupport> maximum(Object maximum) { new MaximumMatcher(maximum) }

    static Matcher<MinimumSupport> minimum(Object minimum) { new MinimumMatcher(minimum) }

    static Matcher<LengthSupport> length(Object length) { new LengthMatcher(length) }

    static Matcher<StepSupport> step(Object minimum) { new StepMatcher(minimum) }

    static Matcher<TextSupport> text(String text) { new TextMatcher(text) }

    static Matcher<ValueSupport> value(Object value) { new ValueMatcher(value) }

    static Matcher<ReferenceSupport> reference(String source) { new ReferenceMatcher(source) }

    static Matcher<TitleSupport> title(String title) { new TitleMatcher(title) }

    static Matcher<ItemSupport> items(String... items) { new ItemMatcher(items) }

    static Matcher<ItemSupport> items(Item... items) { new ItemMatcher(items) }

    static Matcher<ItemSupport> selectedItem(String value) { new SelectedItemMatcher(value) }

    static Matcher<ItemSupport> selectedItem(Item value) { new SelectedItemMatcher(value) }

    static Matcher<ItemSupport> selectedItems(String... values) { new SelectedItemsMatcher(values) }

    static Matcher<ItemSupport> selectedItems(Item... values) { new SelectedItemsMatcher(values) }

    static Matcher<ItemSupport> unSelectedItem(String value) { new UnSelectedItemMatcher(value) }

    static Matcher<ItemSupport> unSelectedItem(Item value) { new UnSelectedItemMatcher(value) }

    static Matcher<ItemSupport> unSelectedItems(String... values) { new UnSelectedItemsMatcher(values) }

    static Matcher<ItemSupport> unSelectedItems(Item... values) { new UnSelectedItemsMatcher(values) }

    static DisabledItemMatcher disabledItem(String item) { new DisabledItemMatcher(item) }

    static DisabledItemMatcher disabledItem(Item item) { new DisabledItemMatcher(item) }

    static DisabledItemsMatcher disabledItems(String... items) { new DisabledItemsMatcher(items) }

    static DisabledItemsMatcher disabledItems(Item... items) { new DisabledItemsMatcher(items) }

    static Matcher<ItemSupport> visibleItem(String value) { new VisibleItemMatcher(value) }

    static Matcher<ItemSupport> visibleItem(Item value) { new VisibleItemMatcher(value) }

    static Matcher<ItemSupport> visibleItems(String... values) { new VisibleItemsMatcher(values) }

    static Matcher<ItemSupport> visibleItems(Item... values) { new VisibleItemsMatcher(values) }

    static Matcher<GroupSupport> groups(String... values) { new GroupMatcher(values) }

    static Matcher<GroupSupport> groups(Group... values) { new GroupMatcher(values) }

    static Matcher<ColumnSupport> columns(String... values) { new ColumnMatcher(values) }

    static Matcher<ColumnSupport> columns(Column... values) { new ColumnMatcher(values) }

    static Matcher<RowSupport> rows(String... values) { new RowMatcher(values) }

    static Matcher<RowSupport> rows(Row... values) { new RowMatcher(values) }

    static Matcher<CellSupport> cells(String... values) { new CellMatcher(values) }

    static Matcher<CellSupport> cells(Cell... values) { new CellMatcher(values) }

    static Matcher<ValiditySupport> errorMessage(String message) { new ErrorMessageMatcher(message) }
}