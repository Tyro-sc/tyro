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

import java.time.Duration

/**
 * @author David Avenante
 * @since 1.0.0
 */
class Config {
    /**
     * Change default time to wait for wait for assertions to complete (waitUntil)
     */
    static Duration waitUntil = 2.seconds

    static Provider provider

    static ScreenshotProvider screenshotProvider = new NullScreenshotProvider()

    static MetaDataProvider meta

    static Identifiers identifiers

    static String[] scannedPackages

    final static Collection<Class<Component>> componentTypes = new HashSet()

    static void scan(String... packageNames) {
        scannedPackages = packageNames
        componentTypes.clear()
        if (!packageNames) {
            return
        }
        Set<ClassLoader> classLoaders = collectClassLoaders()
        new ClassGraph()
                .enableClassLoaders(classLoaders as ClassLoader[])
                .enableNonSystemModules()
                .enableClassInfo()
                .acceptPackages(packageNames)
                .scan()
                .withCloseable { scanResult ->
                    componentTypes.addAll(scanResult
                            .getAllSubclasses(Component)
                            .filter { !it.isInterface() && !it.isAbstract() }
                            .collect { loadComponentClass(it.name, classLoaders) }
                            .findAll { it != null && identifiers.hasIdentifier(it) })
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
        if (Config.classLoader != null) {
            classLoaders.add(Config.classLoader)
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
