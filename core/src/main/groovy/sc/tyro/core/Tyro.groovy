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
package sc.tyro.core

import com.mitchtalmadge.asciidata.table.ASCIITable
import org.hamcrest.Matcher
import sc.tyro.core.component.*
import sc.tyro.core.component.datagrid.Cell
import sc.tyro.core.component.datagrid.Column
import sc.tyro.core.component.datagrid.DataGrid
import sc.tyro.core.component.datagrid.Row
import sc.tyro.core.component.field.Field
import sc.tyro.core.hamcrest.matcher.property.*
import sc.tyro.core.hamcrest.matcher.state.*
import sc.tyro.core.input.DragBuilder
import sc.tyro.core.input.Key
import sc.tyro.core.input.Keyboard
import sc.tyro.core.input.Mouse
import sc.tyro.core.internal.Wait
import sc.tyro.core.provider.ComponentStateProvider
import sc.tyro.core.provider.PropertyFindProvider
import sc.tyro.core.provider.ScopedFindProvider
import sc.tyro.core.support.*
import sc.tyro.core.support.property.*

import java.lang.reflect.Method
import java.time.Duration
import java.util.regex.Pattern

import static sc.tyro.core.By.expression
import static sc.tyro.core.input.Key.COMMAND
import static sc.tyro.core.input.Key.CTRL

/**
 * @author David Avenante
 * @since 1.0.0
 */
class Tyro {
    static TyroConfig config() {
        TyroConfig.current()
    }

    static TyroConfig configure(@DelegatesTo(value = TyroConfig, strategy = Closure.DELEGATE_FIRST) Closure closure) {
        TyroConfig.configure(closure)
    }

    static void resetConfig() {
        TyroConfig.reset()
    }

    static <T> T withConfig(@DelegatesTo(value = TyroConfig, strategy = Closure.DELEGATE_FIRST) Closure overrides, Closure<T> action) {
        TyroConfig.withConfig(overrides, action)
    }

    static Component $(String expression) {
        TyroConfig.current().provider.find(Component, By.expression(expression))
    }

    static <T extends Component> List<T> $$(String expression, Class<T> clazz = Component) {
        TyroConfig.current().provider.findAll(clazz, By.expression(expression))
    }

    static <T extends Component> List<T> findAll(Class<T> clazz = Component) {
        TyroConfig.current().provider.findAll(clazz)
    }

    static mouse = new Mouse()
    static keyboard = new Keyboard()

    /**
     * States
     */
    static Class available = AvailableMatcher
    static Class checked = CheckedMatcher
    static Class disabled = DisabledMatcher
    static Class empty = EmptyMatcher
    static Class enabled = EnabledMatcher
    static Class filled = FilledMatcher
    static Class hidden = HiddenMatcher
    static Class inRange = InRangeMatcher
    static Class invalid = InvalidMatcher
    static Class missing = MissingMatcher
    static Class optional = OptionalMatcher
    static Class outOfRange = OutOfRangeMatcher
    static Class readOnly = ReadOnlyMatcher
    static Class required = RequiredMatcher
    static Class selected = SelectedMatcher
    static Class unchecked = UnCheckedMatcher
    static Class unselected = UnSelectedMatcher
    static Class valid = ValidMatcher
    static Class visible = VisibleMatcher
    static Class focused = FocusedMatcher
    static Class expanded = ExpandedMatcher
    static Class collapsed = CollapsedMatcher
    static Class on = SwitchedOnMatcher
    static Class off = SwitchedOffMatcher
    static Class low = LowMatcher
    static Class high = HighMatcher
    static Class optimum = OptimumMatcher

    static <T> Matcher<T> not(Matcher<T> matcher) { org.hamcrest.Matchers.not(matcher) }

    /**
     * Properties
     */
    static LabelMatcher label(String label) { new LabelMatcher(label) }

    static LabelMatcher label(Matcher<? super String> matcher) { new LabelMatcher(matcher) }

    static MaximumMatcher maximum(object) { new MaximumMatcher(object) }

    static MinimumMatcher minimum(object) { new MinimumMatcher(object) }

    static PlaceholderMatcher placeholder(String placeholder) { new PlaceholderMatcher(placeholder) }

    static PlaceholderMatcher placeholder(Matcher<? super String> matcher) { new PlaceholderMatcher(matcher) }

    static LengthMatcher length(object) { new LengthMatcher(object) }

    static ItemMatcher items(String... values) { new ItemMatcher(values) }

    static ItemMatcher items(Item... items) { new ItemMatcher(items) }

    static ColumnMatcher columns(String... values) { new ColumnMatcher(values) }

    static ColumnMatcher columns(Column... columns) { new ColumnMatcher(columns) }

    static RowMatcher rows(String... values) { new RowMatcher(values) }

    static RowMatcher rows(Row... rows) { new RowMatcher(rows) }

    static FooterRowMatcher footerRows(String... values) { new FooterRowMatcher(values) }

    static FooterRowMatcher footerRows(Row... rows) { new FooterRowMatcher(rows) }

    static CellMatcher cells(String... values) { new CellMatcher(values) }

    static CellMatcher cells(Cell... cells) { new CellMatcher(cells) }

    static GroupMatcher groups(String... values) { new GroupMatcher(values) }

    static GroupMatcher groups(Group... groups) { new GroupMatcher(groups) }

    static SelectedItemMatcher selectedItem(String item) { new SelectedItemMatcher(item) }

    static SelectedItemMatcher selectedItem(Item item) { new SelectedItemMatcher(item) }

    static SelectedItemsMatcher selectedItems(String... items) { new SelectedItemsMatcher(items) }

    static SelectedItemsMatcher selectedItems(Item... items) { new SelectedItemsMatcher(items) }

    static UnSelectedItemMatcher unSelectedItem(String value) { new UnSelectedItemMatcher(value) }

    static UnSelectedItemMatcher unSelectedItem(Item value) { new UnSelectedItemMatcher(value) }

    static UnSelectedItemsMatcher unSelectedItems(String... values) { new UnSelectedItemsMatcher(values) }

    static UnSelectedItemsMatcher unSelectedItems(Item... values) { new UnSelectedItemsMatcher(values) }

    static DisabledItemMatcher disabledItem(String item) { new DisabledItemMatcher(item) }

    static DisabledItemMatcher disabledItem(Item item) { new DisabledItemMatcher(item) }

    static DisabledItemsMatcher disabledItems(String... items) { new DisabledItemsMatcher(items) }

    static DisabledItemsMatcher disabledItems(Item... items) { new DisabledItemsMatcher(items) }

    static VisibleItemMatcher visibleItem(String item) { new VisibleItemMatcher(item) }

    static VisibleItemMatcher visibleItem(Item item) { new VisibleItemMatcher(item) }

    static VisibleItemsMatcher visibleItems(String... items) { new VisibleItemsMatcher(items) }

    static VisibleItemsMatcher visibleItems(Item... items) { new VisibleItemsMatcher(items) }

    static StepMatcher step(object) { new StepMatcher(object) }

    static TextMatcher text(String text) { new TextMatcher(text) }

    static TextMatcher text(Matcher<? super String> matcher) { new TextMatcher(matcher) }

    static ValueMatcher value(Object value) { new ValueMatcher(value) }

    static ValueMatcher value(Matcher<?> matcher) { new ValueMatcher(matcher) }

    static ReferenceMatcher reference(String reference) { new ReferenceMatcher(reference) }

    static ReferenceMatcher reference(Matcher<? super String> matcher) { new ReferenceMatcher(matcher) }

    static TitleMatcher title(String title) { new TitleMatcher(title) }

    static TitleMatcher title(Matcher<? super String> matcher) { new TitleMatcher(matcher) }

    static ErrorMessageMatcher errorMessage(String message) { new ErrorMessageMatcher(message) }

    static ErrorMessageMatcher errorMessage(Matcher<? super String> matcher) { new ErrorMessageMatcher(matcher) }

    static TermMatcher terms(String... values) { new TermMatcher(values) }

    static TermMatcher terms(DescriptionTerm... terms) { new TermMatcher(terms) }

    static DescriptionMatcher description(String term, String value) { new DescriptionMatcher(term, value) }

    static DescriptionsMatcher descriptions(String term, String... values) { new DescriptionsMatcher(term, values) }

    static DescriptionsMatcher descriptions(String term, DescriptionDetail... details) { new DescriptionsMatcher(term, details) }

    /**
     * String matchers
     */
    static Matcher<String> startsWith(String prefix) { org.hamcrest.Matchers.startsWith(prefix) }

    static Matcher<String> endsWith(String suffix) { org.hamcrest.Matchers.endsWith(suffix) }

    static Matcher<String> contains(String substring) { org.hamcrest.Matchers.containsString(substring) }

    static Matcher<String> matchesRegex(String regex) { org.hamcrest.Matchers.matchesRegex(regex) }

    static Matcher<String> matchesRegex(Pattern pattern) { org.hamcrest.Matchers.matchesRegex(pattern) }

    static Matcher<String> equalToIgnoringCase(String expected) { org.hamcrest.Matchers.equalToIgnoringCase(expected) }

    /**
     * Actions
     */
    static void visit(String uri) { browser().open(uri) }

    static void takeScreenshot(String name, Component component = null) {
        TyroConfig.current().screenshotProvider.takeScreenshot(name, component)
    }

    static void check(Checkable... items) {
        items.each {
            if (!it.enabled())
                throw new ComponentException("${it.class.simpleName} ${it} is disabled and cannot be checked")
            if (it.checked())
                throw new ComponentException("${it.class.simpleName} ${it} is already checked and cannot be checked")
            it.click()
        }
    }

    static void uncheck(UnCheckable... items) {
        items.each {
            if (!it.enabled())
                throw new ComponentException("${it.class.simpleName} ${it} is disabled and cannot be unchecked")
            if (!it.checked())
                throw new ComponentException("${it.class.simpleName} ${it} is already unchecked and cannot be unchecked")
            it.click()
        }
    }

    static void switchOn(Switchable... items) {
        items.each {
            if (!it.enabled())
                throw new ComponentException("${it.class.simpleName} ${it} is disabled and cannot be switched on")
            if (it.on())
                throw new ComponentException("${it.class.simpleName} ${it} is already switched on and cannot be switched on")
            it.click()
        }
    }

    static void switchOff(UnSwitchable... items) {
        items.each {
            if (!it.enabled())
                throw new ComponentException("${it.class.simpleName} ${it} is disabled and cannot be switched off")
            if (!it.on())
                throw new ComponentException("${it.class.simpleName} ${it} is already switched off and cannot be switched off")
            it.click()
        }
    }

    static void select(Item... items) {
        items.each { item ->
            if (!item.enabled())
                throw new ComponentException("${item.class.simpleName} ${item} is disabled and cannot be selected")
            if (item.selected()) {
                throw new ComponentException("${item.class.simpleName} ${item} is already selected and cannot be selected")
            }
            if (item instanceof CustomSelectable && ((CustomSelectable) item).selectSelf()) {
                return
            }
            withOsModifierClickOn(item)
        }
    }

    static void unselect(Item... items) {
        items.each { item ->
            if (!item.enabled())
                throw new ComponentException("${item.class.simpleName} ${item} is disabled and cannot be deselected")
            if (!item.selected()) {
                throw new ComponentException("${item.class.simpleName} ${item} is already unselected and cannot be deselected")
            }
            withOsModifierClickOn(item)
        }
    }

    static void clear(Clearable c) { c.clear() }

    static void reset(Resettable c) { c.reset() }

    static void submit(Submissible c) { c.submit() }

    static <T extends Component> T on(T c) { c as T }

    static final FillAction fill(Field c) { new FillAction(c) }

    static final FillAction set(Field c) { new FillAction(c) }

    // Delegate to Mouse
    static void clickOn(Component c) {
        checkComponentStateFor(c, "click")
        mouse.clickOn(c)
    }

    static void doubleClickOn(Component c) {
        checkComponentStateFor(c, "double click")
        mouse.doubleClickOn(c)
    }

    static void rightClickOn(Component c) {
        mouse.rightClickOn(c)
    }

    static void hoveringMouseOn(Component c) { mouse.hoveringMouseOn(c) }

    static DragBuilder drag(Component c) { mouse.drag(c) }

    // Delegate to Keyboard
    static void type(Collection<?> keys) { keyboard.type(keys) }

    static void type(Key key) { type([key]) }

    static void type(String text) { type([text]) }

    // Generic Component Factory
    static Browser browser() { new Browser(TyroConfig.current().provider) }

    static Button button(String text, Component parent = null) { findByText(text, Button, parent) }

    static Radio radio(String label, Component parent = null) { findByLabel(label, Radio, parent) }

    static Field field(String label, Component parent = null) { findByLabel(label, Field, parent) }

    static <T extends Field> T field(String label, Class<T> clazz, Component parent = null) {
        findByLabel(label, clazz, parent)
    }

    static CheckBox checkbox(String label, Component parent = null) { findByLabel(label, CheckBox, parent) }

    static Dropdown dropdown(String label, Component parent = null) { findByLabel(label, Dropdown, parent) }

    static ListBox listBox(String label, Component parent = null) { findByLabel(label, ListBox, parent) }

    static Group group(String value, Component parent = null) { findByValue(value, Group, parent) }

    static Item item(String value, Component parent = null) { findByValue(value, Item, parent) }

    static Heading heading(String text, Component parent = null) { findByText(text, Heading, parent) }

    static Panel panel(String title, Component parent = null) { findByTitle(title, Panel, parent) }

    static Link link(String text, Component parent = null) { findByText(text, Link, parent) }

    static Gauge gauge(String label, Component parent = null) { findByLabel(label, Gauge, parent) }

    static ProgressBar progressBar(String label, Component parent = null) { findByLabel(label, ProgressBar, parent) }

    static ComboBox comboBox(String label, Component parent = null) { findByLabel(label, ComboBox, parent) }

    static DataGrid dataGrid(String title, Component parent = null) { findByTitle(title, DataGrid, parent) }

    static void waitUntil(Closure c, Matcher what, Duration duration = null) { Wait.waitUntil(c, what, duration) }

    static void waitUntil(Closure c, Duration duration = null) { Wait.waitUntil(c, duration) }

    private static class FillAction {
        private Field input

        FillAction(Field input) {
            this.input = input
        }

        void with(Object value) {
            input.value(value)
        }

        void to(Object value) {
            input.value(value)
        }
    }

    private static final Method MOCKITO_MOCKING_DETAILS = resolveMockitoMockingDetails()
    private static final Method MOCKITO_IS_MOCK = MOCKITO_MOCKING_DETAILS?.returnType?.getMethod('isMock')
    private static final Method MOCKITO_IS_SPY = MOCKITO_MOCKING_DETAILS?.returnType?.getMethod('isSpy')

    private static Method resolveMockitoMockingDetails() {
        Method result = null
        try {
            Class<?> mockito = Tyro.classLoader.loadClass('org.mockito.Mockito')
            result = mockito.getMethod('mockingDetails', Object)
        } catch (ClassNotFoundException | NoSuchMethodException | LinkageError ignored) {
            result = null
        }
        return result
    }

    private static boolean isMockitoProxy(Object instance) {
        if (instance == null) {
            return false
        }
        if (instance.getClass().name.contains('$MockitoMock$')) {
            return true
        }
        if (MOCKITO_MOCKING_DETAILS != null && MOCKITO_IS_MOCK != null && MOCKITO_IS_SPY != null) {
            try {
                Object details = MOCKITO_MOCKING_DETAILS.invoke(null, instance)
                return Boolean.TRUE == MOCKITO_IS_MOCK.invoke(details) || Boolean.TRUE == MOCKITO_IS_SPY.invoke(details)
            } catch (ReflectiveOperationException ignored) {
                return false
            }
        }
        return false
    }

    private static final Class[] NO_ARGS = new Class[0]

    private static boolean usesDefaultGroovyMethod(Object target, String methodName, Class<?> expectedOwner) {
        if (!(target instanceof GroovyObject)) {
            return true
        }
        MetaMethod mm = ((GroovyObject) target).getMetaClass().pickMethod(methodName, NO_ARGS)
        if (!(mm instanceof org.codehaus.groovy.reflection.CachedMethod)) {
            return false
        }
        Class<?> owner = mm.declaringClass.theClass
        return owner == expectedOwner || (owner.isInterface() && owner.isAssignableFrom(expectedOwner))
    }

    private static boolean usesDefaultComponentStateChecks(Component cmp) {
        USES_DEFAULT_STATE_CHECKS.get(cmp.getClass()) &&
                usesDefaultGroovyMethod(cmp, 'available', Component) &&
                usesDefaultGroovyMethod(cmp, 'enabled', Component) &&
                usesDefaultGroovyMethod(cmp, 'visible', Component)
    }

    private static final ClassValue<Boolean> USES_DEFAULT_STATE_CHECKS = new ClassValue<Boolean>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            if (type.name.contains('$MockitoMock$')) {
                return false
            }
            try {
                return type.getMethod('available').declaringClass == Component &&
                        type.getMethod('enabled').declaringClass == Component &&
                        type.getMethod('visible').declaringClass == Component
            } catch (NoSuchMethodException ignored) {
                return false
            }
        }
    }

    private static <T extends Component> List<T> findCandidates(Provider provider, Class<T> clazz, Component parent) {
        if (parent != null && provider instanceof ScopedFindProvider) {
            return ((ScopedFindProvider) provider).findAll(clazz, parent)
        }
        return provider.findAll(clazz)
    }

    private static <T extends Component> List<T> findMatchedCandidates(Provider provider, Class<T> clazz, String property, String expectedValue, Component parent) {
        if (provider instanceof PropertyFindProvider && !isMockitoProxy(provider)) {
            return ((PropertyFindProvider) provider).findAllByProperty(clazz, property, expectedValue, parent)
        }
        return null
    }

    static <T extends Component> T findByLabel(String label, Class<T> clazz, Component parent) {
        Provider currentProvider = TyroConfig.current().provider
        boolean hasLabelSupport = LabelSupport.isAssignableFrom(clazz)
        boolean hasPlaceholderSupport = PlaceholderSupport.isAssignableFrom(clazz)
        List<T> matched
        if (!hasLabelSupport && !hasPlaceholderSupport) {
            matched = Collections.emptyList()
        } else {
            String prop = hasLabelSupport && hasPlaceholderSupport
                    ? 'labelOrPlaceholder'
                    : (hasLabelSupport ? 'label' : 'placeholder')
            matched = findMatchedCandidates(currentProvider, superClassOf(clazz), prop, label, parent)
            if (matched == null) {
                matched = findCandidates(currentProvider, superClassOf(clazz), parent)
                        .findAll {
                            (hasLabelSupport ? it.label() == label : false) || (hasPlaceholderSupport ? it.placeholder() == label : false)
                        }
            }
        }
        Map<String, T> byId = new LinkedHashMap<>()
        matched.each { T c ->
            T existing = byId.get(c.id())
            if (existing == null || (!clazz.isAssignableFrom(existing.class) && clazz.isAssignableFrom(c.class))) {
                byId.put(c.id(), c)
            }
        }
        Collection<T> components = byId.values()
        if (parent != null && !(currentProvider instanceof ScopedFindProvider)) {
            components = components.findAll { currentProvider.contains(parent, it) }
        }

        (T) getComponent(components, clazz, label, "label${hasPlaceholderSupport ? ' or placeholder' : ''}")
    }

    private static Object propertyEqualityKey(Component c, String property) {
        Class<?> eqDeclaring = null
        try {
            eqDeclaring = c.getClass().getMethod('equals', Object).declaringClass
        } catch (NoSuchMethodException ignored) {
            eqDeclaring = null
        }
        if (eqDeclaring == null) {
            return null
        }
        if (eqDeclaring == Component) {
            return ['id', c.id()]
        }
        if (property == 'value') {
            if (c instanceof Item && (eqDeclaring == Item || eqDeclaring.name == 'sc.tyro.bundle.html5.list.Option' || eqDeclaring.name == 'sc.tyro.bundle.html5.list.Li')) {
                return ['value', eqDeclaring == Item ? Item : c.getClass()]
            }
            if (c instanceof Group && eqDeclaring == Group) {
                return ['value', Group]
            }
            if (c instanceof Cell && eqDeclaring == Cell) {
                return ['value', Cell]
            }
        } else if (property == 'title') {
            if (c instanceof Row && eqDeclaring == Row) {
                return ['title', Row]
            }
            if (c instanceof Column && eqDeclaring == Column) {
                return ['title', Column]
            }
        } else if (property == 'text') {
            if (c instanceof DescriptionTerm && eqDeclaring == DescriptionTerm) {
                return ['text', DescriptionTerm]
            }
            if (c instanceof DescriptionDetail && eqDeclaring == DescriptionDetail) {
                return ['text', DescriptionDetail]
            }
        }
        return null
    }

    private static <T extends Component> Collection<T> deduplicateMatched(List<T> matched, boolean fromPropertyFind, String property, Class<T> clazz) {
        if (!fromPropertyFind) {
            return matched.toSet()
        }
        if (matched.size() <= 1) {
            return matched
        }
        Map<String, T> byId = new LinkedHashMap<>()
        matched.each { T c ->
            T existing = byId.get(c.id())
            if (existing == null || (!clazz.isAssignableFrom(existing.class) && clazz.isAssignableFrom(c.class))) {
                byId.put(c.id(), c)
            }
        }
        Collection<T> uniqueById = byId.values()
        if (uniqueById.size() <= 1) {
            return uniqueById
        }
        Map<Object, T> byEqKey = new LinkedHashMap<>()
        for (T c : uniqueById) {
            Object key = propertyEqualityKey(c, property)
            if (key == null) {
                return uniqueById.toSet()
            }
            if (!byEqKey.containsKey(key)) {
                byEqKey.put(key, c)
            }
        }
        byEqKey.values()
    }

    static <T extends Component> T findByText(String text, Class<T> clazz, Component parent) {
        Provider currentProvider = TyroConfig.current().provider
        List<T> matched
        boolean fromPropertyFind = false
        if (!TextSupport.isAssignableFrom(clazz)) {
            matched = Collections.emptyList()
        } else {
            matched = findMatchedCandidates(currentProvider, superClassOf(clazz), 'text', text, parent)
            if (matched != null) {
                fromPropertyFind = true
            } else {
                matched = findCandidates(currentProvider, superClassOf(clazz), parent)
                        .findAll { it.text() == text }
            }
        }
        Collection<T> components = deduplicateMatched(matched, fromPropertyFind, 'text', clazz)
        if (parent != null && !(currentProvider instanceof ScopedFindProvider)) {
            components = components.findAll { currentProvider.contains(parent, it) }
        }

        (T) getComponent(components, clazz, text, 'text')
    }

    static <T extends Component> T findByValue(String value, Class<T> clazz, Component parent) {
        Provider currentProvider = TyroConfig.current().provider
        List<T> matched
        boolean fromPropertyFind = false
        if (!ValueSupport.isAssignableFrom(clazz)) {
            matched = Collections.emptyList()
        } else {
            matched = findMatchedCandidates(currentProvider, superClassOf(clazz), 'value', value, parent)
            if (matched != null) {
                fromPropertyFind = true
            } else {
                matched = findCandidates(currentProvider, superClassOf(clazz), parent)
                        .findAll { it.value() == value }
            }
        }
        Collection<T> components = deduplicateMatched(matched, fromPropertyFind, 'value', clazz)
        if (parent != null && !(currentProvider instanceof ScopedFindProvider)) {
            components = components.findAll { currentProvider.contains(parent, it) }
        }

        (T) getComponent(components, clazz, value, 'value')
    }

    static <T extends Component> T findByTitle(String title, Class<T> clazz, Component parent) {
        Provider currentProvider = TyroConfig.current().provider
        List<T> matched
        boolean fromPropertyFind = false
        if (!TitleSupport.isAssignableFrom(clazz)) {
            matched = Collections.emptyList()
        } else {
            matched = findMatchedCandidates(currentProvider, superClassOf(clazz), 'title', title, parent)
            if (matched != null) {
                fromPropertyFind = true
            } else {
                matched = findCandidates(currentProvider, superClassOf(clazz), parent)
                        .findAll { it.title() == title }
            }
        }
        Collection<T> components = deduplicateMatched(matched, fromPropertyFind, 'title', clazz)
        if (parent != null && !(currentProvider instanceof ScopedFindProvider)) {
            components = components.findAll { currentProvider.contains(parent, it) }
        }

        (T) getComponent(components, clazz, title, 'title')
    }

    static withOsModifierClickOn(Component c) {
        if (System.getProperty("os.name").startsWith("Mac"))
            COMMAND.click c
        else
            CTRL.click c
    }

    static withOsModifierType(String text) {
        if (System.getProperty("os.name").startsWith("Mac"))
            type(COMMAND + text)
        else
            type(CTRL + text)
    }

    private static <T extends Component> T getComponent(Collection<T> components, Class<T> clazz, String value, String selector) {
        Collection assignable = components.findAll { clazz.isAssignableFrom(it.class) }

        if (assignable.size() == 1) return (T) assignable[0]
        if (assignable.size() > 1) throw new ComponentException(buildMessage("Find " + components.size(), components, clazz, "with " + selector + " '" + value + "'"))
        if (components.size() > 0) throw new ComponentException(buildMessage("Unable to find", components, clazz, "with " + selector + " '" + value + "'"))

        TyroConfig currentConfig = TyroConfig.current()
        currentConfig.provider.find(currentConfig.componentTypes.find { clazz.isAssignableFrom(it) }, expression("${clazz.name} with ${selector} '${value}'"))
    }

    // Find the first superclass that extend Component
    private static Class superClassOf(Class clazz) {
        if (clazz == null || clazz == Component || clazz.isInterface()) {
            return clazz
        }
        Class last = clazz
        while (last.superclass != null && last.superclass != Component) {
            last = last.superclass
        }
        return last.superclass == Component ? last : clazz
    }

    private static String buildMessage(String pre, Collection components, Class clazz, String selector) {
        String message = "${pre} Component(s) ${clazz.name} ${selector}" + System.lineSeparator()

        String[] headers = new String[]{"Type", "Selector", "ID"}
        String[][] data = new String[components.size()][]

        components.eachWithIndex { it, index -> data[index] = [it.class.name, selector, it.id()] }

        message += ASCIITable.fromData(headers, data).toString()
        return message
    }

    private static checkComponentStateFor(cmp, String action) {
        if (cmp instanceof Component &&
                cmp.provider instanceof ComponentStateProvider &&
                usesDefaultComponentStateChecks(cmp) &&
                !isMockitoProxy(cmp) &&
                !isMockitoProxy(cmp.provider)) {
            String lastState = 'unavailable'
            try {
                waitUntil({
                    if (!cmp.available()) {
                        lastState = 'unavailable'
                        return false
                    }
                    String state = ((ComponentStateProvider) cmp.provider).interactiveState(cmp)
                    if (state == 'ok') {
                        return true
                    }
                    lastState = (state == 'disabled' || state == 'hidden') ? state : 'unavailable'
                    return false
                })
                return
            } catch (AssertionError ignored) {
                throw new ComponentException("Unable to ${action} on ${lastState} component")
            }
        }

        try {
            waitUntil({ cmp.available() })
        } catch (AssertionError ignored) {
            throw new ComponentException("Unable to ${action} on unavailable component")
        }

        try {
            waitUntil({ cmp.enabled() })
        } catch (AssertionError ignored) {
            throw new ComponentException("Unable to ${action} on disabled component")
        }

        try {
            waitUntil({ cmp.visible() })
        } catch (AssertionError ignored) {
            throw new ComponentException("Unable to ${action} on hidden component")
        }
    }
}