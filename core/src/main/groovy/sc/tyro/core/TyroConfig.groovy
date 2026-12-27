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

import io.github.classgraph.ClassGraph
import sc.tyro.core.component.Component
import sc.tyro.core.provider.NullScreenshotProvider
import sc.tyro.core.provider.ScreenshotProvider

import java.lang.ref.WeakReference
import java.time.Duration
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CompletionException
import java.util.concurrent.atomic.AtomicLong

/**
 * Thread-scoped runtime configuration for Tyro.
 *
 * @author David Avenante
 * @since 1.8.0
 */
class TyroConfig {
    static final Duration DEFAULT_WAIT_UNTIL = Duration.ofSeconds(2)

    private static final int MAX_SCAN_CACHE_SIZE = 64
    private static final Map<ScanCacheKey, List<WeakReference<Class<Component>>>> SCAN_CACHE =
            new LinkedHashMap<ScanCacheKey, List<WeakReference<Class<Component>>>>(16, 0.75f, true) {
                @Override
                @SuppressWarnings('UnusedMethodParameter')
                protected boolean removeEldestEntry(Map.Entry<ScanCacheKey, List<WeakReference<Class<Component>>>> eldest) {
                    size() > TyroConfig.MAX_SCAN_CACHE_SIZE
                }
            }
    private static final Map<ScanCacheKey, CompletableFuture<List<Class<Component>>>> IN_FLIGHT_SCANS = new HashMap<>()
    private static long scanCacheEpoch = 0L
    private static final AtomicLong CLASSGRAPH_SCAN_COUNT = new AtomicLong(0L)

    private static final ThreadLocal<TyroConfig> ACTIVE = ThreadLocal.withInitial { new TyroConfig() }

    private Duration waitUntil = DEFAULT_WAIT_UNTIL
    private Provider provider
    private ScreenshotProvider screenshotProvider = new NullScreenshotProvider()
    private MetaDataProvider meta
    private Identifiers identifiers
    private final Set<String> _scannedPackages = new LinkedHashSet<>()
    private final Set<Class<Component>> _componentTypes = new LinkedHashSet<>()

    private boolean deferScan = false
    private final List<Map<String, Object>> pendingScans = new ArrayList<>()

    /**
     * Clears the cached {@code ClassGraph} package scan results.
     * Callers that dynamically mutate a {@link ClassLoader}'s classpath (for example, adding a component JAR
     * without changing loader identity) must invoke this method before rescanning.
     */
    static void clearScanCache() {
        synchronized (SCAN_CACHE) {
            SCAN_CACHE.clear()
            IN_FLIGHT_SCANS.clear()
            scanCacheEpoch++
        }
    }

    @groovy.transform.PackageScope
    static long scanExecutionCount() {
        CLASSGRAPH_SCAN_COUNT.get()
    }

    static TyroConfig current() {
        ACTIVE.get()
    }

    static void reset() {
        ACTIVE.set(new TyroConfig())
    }

    static TyroConfig configure(@DelegatesTo(value = TyroConfig, strategy = Closure.DELEGATE_FIRST) Closure closure) {
        current().apply(closure)
    }

    static <T> T withConfig(@DelegatesTo(value = TyroConfig, strategy = Closure.DELEGATE_FIRST) Closure overrides, Closure<T> action) {
        TyroConfig previous = ACTIVE.get()
        TyroConfig scoped = previous.copy()
        ACTIVE.set(scoped)
        try {
            if (overrides != null) {
                scoped.apply(overrides)
            }
            return action.call()
        } finally {
            ACTIVE.set(previous)
        }
    }

    TyroConfig apply(@DelegatesTo(value = TyroConfig, strategy = Closure.DELEGATE_FIRST) Closure closure) {
        if (closure == null) {
            return this
        }
        boolean outerDefer = deferScan
        deferScan = true
        try {
            Closure copy = closure.rehydrate(this, closure.owner, closure.thisObject)
            copy.resolveStrategy = Closure.DELEGATE_FIRST
            copy.call(this)
            if (!outerDefer) {
                flushPendingScans()
            }
        } finally {
            if (!outerDefer) {
                pendingScans.clear()
            }
            deferScan = outerDefer
        }
        return this
    }

    TyroConfig copy() {
        TyroConfig clone = new TyroConfig()
        clone.waitUntil = this.waitUntil
        clone.provider = this.provider
        clone.screenshotProvider = this.screenshotProvider
        clone.meta = this.meta
        clone.identifiers = this.identifiers
        clone._scannedPackages.addAll(this._scannedPackages)
        clone._componentTypes.addAll(this._componentTypes)
        return clone
    }

    Duration getWaitUntil() {
        waitUntil
    }

    void setWaitUntil(Duration waitUntil) {
        if (waitUntil == null || waitUntil.isNegative()) {
            throw new IllegalArgumentException('waitUntil duration must be non-null and non-negative')
        }
        this.waitUntil = waitUntil
    }

    Provider getProvider() {
        provider
    }

    void setProvider(Provider provider) {
        this.provider = provider
    }

    ScreenshotProvider getScreenshotProvider() {
        screenshotProvider
    }

    void setScreenshotProvider(ScreenshotProvider screenshotProvider) {
        this.screenshotProvider = screenshotProvider ?: new NullScreenshotProvider()
    }

    MetaDataProvider getMeta() {
        meta
    }

    void setMeta(MetaDataProvider meta) {
        this.meta = meta
    }

    Identifiers getIdentifiers() {
        identifiers
    }

    void setIdentifiers(Identifiers identifiers) {
        this.identifiers = identifiers
    }

    Set<String> getScannedPackages() {
        Collections.unmodifiableSet(_scannedPackages)
    }

    void setScannedPackages(Collection<String> packageNames) {
        _scannedPackages.clear()
        if (packageNames) {
            _scannedPackages.addAll(packageNames.findAll { it != null })
        }
    }

    Set<Class<Component>> getComponentTypes() {
        Collections.unmodifiableSet(_componentTypes)
    }

    @groovy.transform.PackageScope
    Set<Class<Component>> mutableComponentTypes() {
        _componentTypes
    }

    void scan(String... packageNames) {
        if (deferScan) {
            pendingScans.add([replace: true, packages: packageNames ? Arrays.asList(packageNames) : []])
            return
        }
        performScan(true, packageNames ? Arrays.asList(packageNames) : [])
    }

    void addPackages(String... packageNames) {
        if (!packageNames) {
            return
        }
        if (deferScan) {
            pendingScans.add([replace: false, packages: Arrays.asList(packageNames)])
            return
        }
        performScan(false, Arrays.asList(packageNames))
    }

    private void flushPendingScans() {
        List<Map<String, Object>> toRun = new ArrayList<>(pendingScans)
        pendingScans.clear()
        toRun.each { Map<String, Object> op ->
            performScan(op.replace as boolean, op.packages as List<String>)
        }
    }

    private void performScan(boolean replace, List<String> packageNames) {
        List<String> validPackages = new ArrayList<>(new LinkedHashSet<>(packageNames.findAll { it != null && !it.empty }))
        if (replace) {
            _scannedPackages.clear()
            _componentTypes.clear()
        }
        if (validPackages.empty) {
            return
        }
        if (identifiers == null) {
            throw new IllegalStateException('Identifiers must be configured before scanning packages')
        }
        _scannedPackages.addAll(validPackages)
        Set<ClassLoader> classLoaders = collectClassLoaders()
        List<Class<Component>> candidates = scanComponentSubclasses(validPackages, classLoaders)
        _componentTypes.addAll(candidates.findAll { identifiers.hasIdentifier(it) })
    }

    @SuppressWarnings('CatchThrowable')
    private static List<Class<Component>> scanComponentSubclasses(List<String> validPackages, Set<ClassLoader> classLoaders) {
        ScanCacheKey key = new ScanCacheKey(validPackages, classLoaders)
        CompletableFuture<List<Class<Component>>> inFlight = null
        CompletableFuture<List<Class<Component>>> owned = null
        long epoch = 0L

        synchronized (SCAN_CACHE) {
            List<Class<Component>> cached = lookupCachedScanLocked(key)
            if (cached != null) {
                return cached
            }
            inFlight = IN_FLIGHT_SCANS.get(key)
            if (inFlight == null) {
                owned = new CompletableFuture<>()
                IN_FLIGHT_SCANS.put(key, owned)
                epoch = scanCacheEpoch
            }
        }

        if (inFlight != null) {
            try {
                return inFlight.join()
            } catch (CompletionException e) {
                Throwable cause = e.cause
                if (cause instanceof RuntimeException) {
                    throw (RuntimeException) cause
                }
                if (cause instanceof Error) {
                    throw (Error) cause
                }
                throw e
            }
        }

        try {
            CLASSGRAPH_SCAN_COUNT.incrementAndGet()
            List<Class<Component>> scanned
            new ClassGraph()
                    .enableClassLoaders(classLoaders as ClassLoader[])
                    .enableNonSystemModules()
                    .enableClassInfo()
                    .acceptPackages(validPackages as String[])
                    .scan()
                    .withCloseable { scanResult ->
                        scanned = scanResult
                                .getAllSubclasses(Component)
                                .filter { !it.isInterface() && !it.isAbstract() }
                                .collect { loadComponentClass(it.name, classLoaders) }
                                .findAll { it != null }
                    }
            List<WeakReference<Class<Component>>> refs = scanned.collect { new WeakReference<Class<Component>>(it) }
            synchronized (SCAN_CACHE) {
                if (scanCacheEpoch == epoch) {
                    SCAN_CACHE.put(key, refs)
                }
                IN_FLIGHT_SCANS.remove(key, owned)
            }
            owned.complete(scanned)
            return scanned
        } catch (Throwable t) {
            synchronized (SCAN_CACHE) {
                IN_FLIGHT_SCANS.remove(key, owned)
            }
            owned.completeExceptionally(t)
            throw t
        }
    }

    private static List<Class<Component>> lookupCachedScanLocked(ScanCacheKey key) {
        SCAN_CACHE.keySet().removeIf { it.stale }
        List<WeakReference<Class<Component>>> refs = SCAN_CACHE.get(key)
        if (refs == null) {
            return null
        }
        List<Class<Component>> resolved = new ArrayList<>(refs.size())
        for (WeakReference<Class<Component>> ref : refs) {
            Class<Component> cls = ref.get()
            if (cls == null) {
                SCAN_CACHE.remove(key)
                return null
            }
            resolved.add(cls)
        }
        return resolved
    }

    private static final class ScanCacheKey {
        private final List<String> packages
        private final List<WeakReference<ClassLoader>> classLoaders
        private final int hash

        ScanCacheKey(List<String> packages, Set<ClassLoader> loaders) {
            this.packages = Collections.unmodifiableList(new ArrayList<>(packages))
            List<WeakReference<ClassLoader>> refs = new ArrayList<>(loaders.size())
            int h = this.packages.hashCode()
            for (ClassLoader loader : loaders) {
                refs.add(new WeakReference<ClassLoader>(loader))
                h = 31 * h + System.identityHashCode(loader)
            }
            this.classLoaders = Collections.unmodifiableList(refs)
            this.hash = h
        }

        boolean isStale() {
            for (WeakReference<ClassLoader> ref : classLoaders) {
                if (ref.get() == null) {
                    return true
                }
            }
            return false
        }

        @Override
        int hashCode() {
            hash
        }

        @Override
        boolean equals(Object o) {
            if (this.is(o)) {
                return true
            }
            if (!(o instanceof ScanCacheKey)) {
                return false
            }
            ScanCacheKey other = (ScanCacheKey) o
            if (hash != other.hash || packages != other.packages || classLoaders.size() != other.classLoaders.size()) {
                return false
            }
            for (int i = 0; i < classLoaders.size(); i++) {
                ClassLoader a = classLoaders.get(i).get()
                ClassLoader b = other.classLoaders.get(i).get()
                if (a == null || b == null || !a.is(b)) {
                    return false
                }
            }
            return true
        }
    }

    private static Set<ClassLoader> collectClassLoaders() {
        Set<ClassLoader> classLoaders = new LinkedHashSet<>()
        Set<ModuleLayer> visitedLayers = new HashSet<>()
        ClassLoader contextClassLoader = Thread.currentThread().contextClassLoader
        if (contextClassLoader != null) {
            classLoaders.add(contextClassLoader)
        }
        StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE).walk { stream ->
            stream.forEach { frame ->
                Class<?> caller = frame.declaringClass
                if (caller.classLoader != null) {
                    classLoaders.add(caller.classLoader)
                }
                addModuleLayerLoaders(caller.module?.layer, visitedLayers, classLoaders)
            }
        }
        addModuleLayerLoaders(ModuleLayer.boot(), visitedLayers, classLoaders)
        if (TyroConfig.classLoader != null) {
            classLoaders.add(TyroConfig.classLoader)
        }
        return classLoaders
    }

    private static void addModuleLayerLoaders(ModuleLayer layer, Set<ModuleLayer> visitedLayers, Set<ClassLoader> classLoaders) {
        if (layer == null || !visitedLayers.add(layer)) {
            return
        }
        layer.modules().each { mod ->
            if (mod.classLoader != null) {
                classLoaders.add(mod.classLoader)
            }
        }
        layer.parents().each { parent ->
            addModuleLayerLoaders(parent, visitedLayers, classLoaders)
        }
    }

    @SuppressWarnings('ClassForName')
    private static Class<Component> loadComponentClass(String className, Collection<ClassLoader> classLoaders) {
        for (ClassLoader loader : classLoaders) {
            try {
                Class<?> loaded = Class.forName(className, false, loader)
                if (Component.isAssignableFrom(loaded)) {
                    return (Class<Component>) loaded
                }
            } catch (ClassNotFoundException ignored) {
                // Try the next classloader
            }
        }
        return null
    }
}
