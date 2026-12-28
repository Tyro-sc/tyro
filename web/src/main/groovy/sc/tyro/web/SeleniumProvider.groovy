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
package sc.tyro.web

import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import org.openqa.selenium.JavascriptExecutor
import org.openqa.selenium.WebDriver
import org.openqa.selenium.WebElement
import org.openqa.selenium.interactions.Actions
import org.openqa.selenium.remote.LocalFileDetector
import org.openqa.selenium.remote.RemoteWebDriver
import org.openqa.selenium.remote.RemoteWebElement
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import sc.tyro.core.*
import sc.tyro.core.component.Component
import sc.tyro.core.input.Key
import sc.tyro.core.input.MouseModifiers
import sc.tyro.core.internal.Wait
import sc.tyro.core.provider.ComponentStateProvider
import sc.tyro.core.provider.PropertyFindProvider
import sc.tyro.core.provider.ScopedFindProvider
import sc.tyro.web.internal.CachedMetaData
import sc.tyro.web.internal.DomIdProvider
import sc.tyro.web.internal.PropertyExtractors

import java.lang.annotation.Annotation
import java.lang.reflect.Modifier

import static sc.tyro.core.By.expression
import static sc.tyro.core.input.MouseModifiers.*
import static sc.tyro.web.KeyConverter.convert

/**
 * @author Mathieu Carbou
 * @since 1.0.0
 */
class SeleniumProvider implements Provider, ScopedFindProvider, ComponentStateProvider, PropertyFindProvider {
    private static final Logger LOGGER = LoggerFactory.getLogger(SeleniumProvider)
    private static final String TYRO_JS = SeleniumProvider.getResource('tyro.js').text
    private static final ThreadLocal<JsonSlurper> JSON_SLURPER = ThreadLocal.withInitial { new JsonSlurper() }
    private final List<String> registeredScripts = new ArrayList<>()

    private final WebDriver webDriver
    private final JavascriptExecutor js

    SeleniumProvider(WebDriver webDriver) {
        this.webDriver = webDriver
        this.js = (JavascriptExecutor) webDriver
    }

    @Override
    <T extends Component> T find(Class<T> clazz, By by) {
        (T) new Component(this, new CachedMetaData(idProvider: new DomIdProvider(convertToExpression(by), true))).asType(clazz)
    }

    @Override
    <T extends Component> List<T> findAll(Class<T> clazz) {
        findAllScoped(clazz, null)
    }

    @Override
    <T extends Component> List<T> findAll(Class<T> clazz, Component parent) {
        if (parent == null) {
            return findAllScoped(clazz, null)
        }
        String parentId
        try {
            parentId = parent.id()
        } catch (ComponentException ignored) {
            return new ArrayList<>()
        }
        findAllScoped(clazz, parentId)
    }

    private static final Class[] FIND_ALL_CLASS_ARG = [Class] as Class[]
    private static final Class[] FIND_ALL_SCOPED_ARGS = [Class, Component] as Class[]

    private boolean usesDefaultFindAll(boolean scoped) {
        Class[] args = scoped ? FIND_ALL_SCOPED_ARGS : FIND_ALL_CLASS_ARG
        try {
            if (this.getClass().getMethod('findAll', args).declaringClass != SeleniumProvider) {
                return false
            }
        } catch (NoSuchMethodException ignored) {
            return false
        }
        isDefaultCachedMethod(this.getMetaClass().pickMethod('findAll', args))
    }

    @Override
    <T extends Component> List<T> findAllByProperty(Class<T> clazz, String property, String expectedValue, Component parent) {
        if (!usesDefaultFindAll(parent != null)) {
            return null
        }
        String parentId = null
        if (parent != null) {
            try {
                parentId = parent.id()
            } catch (ComponentException ignored) {
                return new ArrayList<>()
            }
        }
        Map<Class, String> selectors = findSelectorsFor(clazz)
        if (selectors.empty) {
            return new ArrayList<>()
        }
        List<Map.Entry<Class, String>> entries = new ArrayList<>(selectors.entrySet())
        List<Map<String, String>> jsEntries = new ArrayList<>(entries.size())
        for (Map.Entry<Class, String> entry : entries) {
            String matcher = PropertyExtractors.matcherFor(entry.key, property)
            if (matcher == null) {
                return null
            }
            jsEntries.add([selector: entry.value, matcher: matcher])
        }
        String expr = "window.__tyro.metaInfosByProperty(${JsonOutput.toJson(jsEntries)}, ${JsonOutput.toJson(parentId)}, ${JsonOutput.toJson(expectedValue)})"
        Map<String, List<Map>> batched = getJson(expr)
        if (batched == null) {
            return null
        }
        List<T> result = new ArrayList<>()
        entries.eachWithIndex { Map.Entry<Class, String> entry, int idx ->
            boolean cssVerified = entry.key.getDeclaredAnnotation(CssIdentifier) != null
            List<Map> infos = batched?.get(String.valueOf(idx)) ?: Collections.emptyList()
            result.addAll(buildComponentsFromInfos(infos, entry.key, cssVerified))
        }
        return result
    }

    private <T extends Component> List<T> findAllScoped(Class<T> clazz, String parentId) {
        Map<Class, String> selectors = findSelectorsFor(clazz)
        if (selectors.empty) {
            return new ArrayList<>()
        }
        if (selectors.size() == 1) {
            Map.Entry<Class, String> entry = selectors.entrySet().iterator().next()
            boolean cssVerified = entry.key.getDeclaredAnnotation(CssIdentifier) != null
            if (parentId == null) {
                Components components = new Components(this, entry.key, new CachedMetaData(idProvider: new DomIdProvider(expression(entry.value), false)), cssVerified)
                return new ArrayList<>(components.list() as List<T>)
            }
            List<Map> infos = getJson("window.__tyro.metaInfos(${JsonOutput.toJson(entry.value)}, ${JsonOutput.toJson(parentId)})") ?: Collections.emptyList()
            return buildComponentsFromInfos(infos, entry.key, cssVerified)
        }
        List<Map.Entry<Class, String>> entries = new ArrayList<>(selectors.entrySet())
        List<String> selectorList = entries.collect { it.value }
        String batchExpr = parentId == null
                ? "window.__tyro.metaInfosBatch(${JsonOutput.toJson(selectorList)})"
                : "window.__tyro.metaInfosBatch(${JsonOutput.toJson(selectorList)}, ${JsonOutput.toJson(parentId)})"
        Map<String, List<Map>> batched = getJson(batchExpr)
        List<T> result = new ArrayList<>()
        entries.eachWithIndex { Map.Entry<Class, String> entry, int idx ->
            boolean cssVerified = entry.key.getDeclaredAnnotation(CssIdentifier) != null
            List<Map> infos = batched?.get(String.valueOf(idx)) ?: Collections.emptyList()
            result.addAll(buildComponentsFromInfos(infos, entry.key, cssVerified))
        }
        return result
    }

    private <T extends Component> List<T> buildComponentsFromInfos(List<Map> infos, Class targetType, boolean cssVerified) {
        List<T> result = new ArrayList<>(infos.size())
        infos.each { Map raw ->
            MetaInfo info = new MetaInfo(id: raw.id, node: raw.node)
            IdProvider preloaded = { [info] } as IdProvider
            CachedMetaData cached = cssVerified
                    ? new CachedMetaData(metaInfo: info, verifiedType: targetType, idProvider: preloaded)
                    : new CachedMetaData(idProvider: preloaded)
            result.add((T) new Component(this, cached).asType(targetType))
        }
        return result
    }

    @Override
    List findAll(Class clazz, By by) {
        Components components = new Components(this, clazz, new CachedMetaData(idProvider: new DomIdProvider(convertToExpression(by), false)), false)
        components.list()
    }

    @Override
    List<MetaInfo> metaInfo(By.ByExpression expression) {
        List<Map> infos = getJson("window.__tyro.metaInfos(${JsonOutput.toJson(expression.expression)})")
        return infos.collect {
            new MetaInfo(
                    id: it.id,
                    node: it.node
            )
        }
    }

    @Override
    void click(Component component, Collection<MouseModifiers> mouseModifiers, Collection<?> keys) {
        String id = component.id()
        WebElement element = webDriver.findElement(org.openqa.selenium.By.id(id))
        // https://github.com/mozilla/geckodriver/issues/776
        // Temporary hack until Selenium fix: scroll into view and check option-in-dropdown in one round-trip
        if (check(id, "(() => { it.scrollIntoView({behavior:'auto',block:'center',inline:'center'}); return it.tagName.toLowerCase() === 'option' && !it.closest('select')?.multiple; })()")) {
            element.click()
            return
        }

        Collection<Key> modifiers = []
        Collection<String> text = []
        keys.each { k ->
            if (k instanceof Key && text) throw new IllegalArgumentException('Cannot type a modifier after some text')
            if (k instanceof Key && k in [Key.SHIFT, Key.CTRL, Key.COMMAND, Key.ALT]) modifiers << k
            else text << k as String
        }

        Actions action = new Actions(webDriver)
        modifiers.each { action.keyDown(convert(it)) }
        text.each { it instanceof Key ? action.sendKeys(convert(it)) : action.sendKeys(it) }
        if (mouseModifiers == [LEFT, SINGLE]) {
            action.click(element)
        } else if (mouseModifiers == [RIGHT, SINGLE]) {
            action.contextClick(element)
        } else if (mouseModifiers == [LEFT, DOUBLE]) {
            action.doubleClick(element)
        } else {
            throw new IllegalArgumentException('Invalid click sequence')
        }
        modifiers.each { action.keyUp(convert(it)) }
        action.perform()
    }

    @Override
    void mouseOver(Component component) {
        new Actions(webDriver).moveToElement(webDriver.findElement(org.openqa.selenium.By.id(component.id()))).build().perform()
    }

    @Override
    void dragAndDrop(Component from, Component to) {
        new Actions(webDriver).dragAndDrop(webDriver.findElement(org.openqa.selenium.By.id(from.id())),
                webDriver.findElement(org.openqa.selenium.By.id(to.id())))
                .build()
                .perform()
    }

    @Override
    void type(Collection<?> keys) {
        Collection<Key> modifiers = []
        Collection<String> text = []
        keys.each { k ->
            if (k instanceof Key && text) throw new IllegalArgumentException('Cannot type a modifier after some text')
            if (k instanceof Key && k in [Key.SHIFT, Key.COMMAND, Key.CTRL, Key.ALT]) modifiers << k
            else text << k as String
        }

        Actions action = new Actions(webDriver)
        modifiers.each { action.keyDown(convert(it)) }
        text.each {
            it instanceof Key ? action.sendKeys(convert(it)) : action.sendKeys(it)
        }
        modifiers.each { action.keyUp(convert(it)) }
        action.build().perform()
    }

    void sendKeys(Component component, CharSequence... keys) {
        WebElement element = webDriver.findElement(org.openqa.selenium.By.id(component.id()))
        if (webDriver.class == RemoteWebDriver && element instanceof RemoteWebElement) {
            ((RemoteWebElement) element).setFileDetector(new LocalFileDetector())
        }
        element.sendKeys(keys)
    }

    @Override
    void open(String url) {
        webDriver.get(url)
    }

    @Override
    void navigateTo(String url) {
        webDriver.navigate().to(url)
    }

    @Override
    void back() {
        webDriver.navigate().back()
    }

    @Override
    void forward() {
        webDriver.navigate().forward()
    }

    @Override
    void refresh() {
        webDriver.navigate().refresh()
    }

    @Override
    String getPageTitle() {
        webDriver.title
    }

    @Override
    String getUrl() {
        webDriver.currentUrl
    }

    @Override
    void closeWindow(String id) {
        webDriver.switchTo().window(id).close()
    }

    @Override
    Set getWindowIds() {
        webDriver.windowHandles
    }

    @Override
    void switchToWindow(String id) {
        webDriver.switchTo().window(id)
    }

    @SuppressWarnings('UnusedMethodParameter')
    <T> T inFrame(org.codehaus.groovy.runtime.NullObject target, Closure<T> action) {
        throw new IllegalArgumentException('Frame target must not be null')
    }

    <T> T inFrame(String selector, Closure<T> action) {
        if (selector == null || selector.trim().isEmpty()) {
            throw new IllegalArgumentException('Frame selector must not be null or blank')
        }
        if (action == null) {
            throw new IllegalArgumentException('Frame action closure must not be null')
        }
        return enterFrame({ find(Component, expression(selector)) }, action)
    }

    <T> T inFrame(Component frame, Closure<T> action) {
        if (frame == null) {
            throw new IllegalArgumentException('Frame component must not be null')
        }
        if (action == null) {
            throw new IllegalArgumentException('Frame action closure must not be null')
        }
        return enterFrame({ frame }, action)
    }

    private <T> T enterFrame(Closure<Component> frameSupplier, Closure<T> action) {
        boolean entered = false
        try {
            try {
                Wait.waitUntil({
                    Component target = frameSupplier.call()
                    WebElement element = webDriver.findElement(org.openqa.selenium.By.id(target.id()))
                    webDriver.switchTo().frame(element)
                    entered = true
                    return true
                }, null)
            } catch (AssertionError e) {
                throw new ComponentException('Unable to switch to unavailable frame component', e)
            }
            return action.call()
        } finally {
            if (entered) {
                webDriver.switchTo().parentFrame()
            }
        }
    }

    <T> T inFrame(int index, Closure<T> action) {
        if (index < 0) {
            throw new IllegalArgumentException("Frame index must be non-negative: ${index}")
        }
        if (action == null) {
            throw new IllegalArgumentException('Frame action closure must not be null')
        }
        boolean entered = false
        try {
            webDriver.switchTo().frame(index)
            entered = true
            return action.call()
        } finally {
            if (entered) {
                webDriver.switchTo().parentFrame()
            }
        }
    }

    @Override
    boolean enabled(Component component) {
        !check(component.id(), "Element.prototype.matches.call(it, ':disabled') || Element.prototype.hasAttribute.call(it, 'disabled')")
    }

    @Override
    boolean visible(Component component) {
        check(component.id(), "Boolean(it.offsetWidth || it.offsetHeight || it.getClientRects().length)")
    }

    private static final Class[] COMPONENT_ARG = [Component] as Class[]

    private static final ClassValue<Boolean> USES_DEFAULT_STATE_CHECKS = new ClassValue<Boolean>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            try {
                return type.getMethod('enabled', Component).declaringClass == SeleniumProvider &&
                        type.getMethod('visible', Component).declaringClass == SeleniumProvider
            } catch (NoSuchMethodException ignored) {
                return false
            }
        }
    }

    private static boolean isDefaultCachedMethod(MetaMethod mm) {
        if (!(mm instanceof org.codehaus.groovy.reflection.CachedMethod)) {
            return false
        }
        Class<?> owner = mm.declaringClass.theClass
        return owner == SeleniumProvider || (owner.isInterface() && owner.isAssignableFrom(SeleniumProvider))
    }

    private boolean usesDefaultProviderStateChecks() {
        if (!USES_DEFAULT_STATE_CHECKS.get(this.getClass())) {
            return false
        }
        MetaClass mc = this.getMetaClass()
        return isDefaultCachedMethod(mc.pickMethod('enabled', COMPONENT_ARG)) &&
                isDefaultCachedMethod(mc.pickMethod('visible', COMPONENT_ARG))
    }

    @Override
    String interactiveState(Component component) {
        if (!usesDefaultProviderStateChecks()) {
            try {
                if (!component.available()) {
                    return 'unavailable'
                }
                if (!this.enabled(component)) {
                    return 'disabled'
                }
                if (!this.visible(component)) {
                    return 'hidden'
                }
                return 'ok'
            } catch (ComponentException ignored) {
                return 'unavailable'
            }
        }
        String id
        try {
            id = component.id()
        } catch (ComponentException ignored) {
            return 'unavailable'
        }
        eval(id, "(() => { if (!it) return 'unavailable'; if (Element.prototype.matches.call(it, ':disabled') || Element.prototype.hasAttribute.call(it, 'disabled')) return 'disabled'; if (!Boolean(it.offsetWidth || it.offsetHeight || it.getClientRects().length)) return 'hidden'; return 'ok'; })()")
    }

    @Override
    boolean contains(Component parent, Component child) {
        check(parent.id(), "(() => { const child = document.getElementById(${JsonOutput.toJson(child.id())}); return Boolean(it && child && it !== child && Node.prototype.contains.call(it, child)); })()")
    }

    @Override
    String eval(String id, String expr) {
        execute(id, expr)
    }

    @Override
    Boolean check(String id, String expr) {
        Boolean.parseBoolean(eval(id, expr))
    }

    @Override
    <T> T getJson(String expression) {
        eval(null, "JSON.stringify(${removeTrailingChars(expression)})")?.with { JSON_SLURPER.get().parseText(it) as T }
    }

    @Override
    void runScript(String script) {
        js.executeScript(script)
    }

    @Override
    void registerScripts(String... scripts) {
        registeredScripts.addAll(scripts)
    }

    private static By.ByExpression convertToExpression(By by) {
        switch (by.class) {
            case By.ByExpression:
                return by as By.ByExpression
            case By.ById:
                return expression('[id="' + ((By.ById) by).id + '"]')
            default:
                throw new RuntimeException("Invalid By.xxx")
        }
    }

    private String execute(String id, String expression) {
        String element = ''
        if (id) {
            element = "const it = document.getElementById(${JsonOutput.toJson(id)});"
        }

        String expr = """
        return (function() {
            if (typeof window.__tyro?.metaInfos !== 'function' || typeof window.__tyro?.metaInfosByProperty !== 'function') { return '__TYRO_MISSING__'; }
            $element
            return ${removeTrailingChars(expression)};
        }());"""

        LOGGER.debug('====== Expression ======')
        LOGGER.debug(expr)

        String v = js.executeScript(expr)

        LOGGER.debug('======== RESULT ========')
        LOGGER.debug(v)

        if (v == '__TYRO_MISSING__') {
            String bootstrap = registeredScripts.empty
                    ? TYRO_JS
                    : TYRO_JS + '\nreturn (async function() {\n' +
                      registeredScripts.collect { "await (function() {\n${it}\n})();" }.join('\n') +
                      '\n})();'
            js.executeScript(bootstrap)
            return execute(id, expression)
        }

        return v == 'null' || v == 'undefined' ? null : v
    }

    private static String removeTrailingChars(String expr) {
        expr = expr.trim()
        expr.endsWith(';') ? expr.substring(0, expr.length() - 1) : expr
    }

    static class Components<T extends Component> {
        private final Provider provider
        private final MetaDataProvider meta
        private final Class<T> type
        private final boolean verified
        private List<T> components

        Components(Provider provider, Class<T> type, MetaDataProvider meta, boolean verified = false) {
            this.provider = provider
            this.meta = meta
            this.type = type
            this.verified = verified
        }

        List<T> list() {
            if (components == null) {
                components = meta.metaInfos().collect { MetaInfo info ->
                    IdProvider preloaded = { [info] } as IdProvider
                    CachedMetaData cached = verified
                            ? new CachedMetaData(metaInfo: info, verifiedType: type, idProvider: preloaded)
                            : new CachedMetaData(idProvider: preloaded)
                    new Component(provider, cached).asType(type)
                } as List<T>
            }
            return Collections.unmodifiableList(components)
        }
    }

    static Map<Class, String> findSelectorsFor(Class clazz) {
        Map<Class, String> selectors = new LinkedHashMap<>()
        Set<Class> matchingClasses = new LinkedHashSet<>()

        if (!Modifier.isAbstract(clazz.modifiers) && !clazz.isInterface()) {
            matchingClasses.add(clazz)
        }
        TyroConfig.current().componentTypes.each { type ->
            if (clazz.isAssignableFrom(type) && !Modifier.isAbstract(type.modifiers) && !type.isInterface()) {
                matchingClasses.add(type)
            }
        }

        matchingClasses.each { type ->
            Annotation annotation = type.declaredAnnotations.find { it.annotationType().isAnnotationPresent(Identifier) }
            if (annotation == null) {
                throw new ComponentException("Unable to find any component definition for: " + clazz)
            }
            selectors.put(type, annotation.value())
        }
        selectors
    }
}
