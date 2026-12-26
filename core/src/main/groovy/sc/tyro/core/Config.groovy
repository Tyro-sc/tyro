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

import sc.tyro.core.component.Component
import sc.tyro.core.provider.ScreenshotProvider

import java.time.Duration

/**
 * @author David Avenante
 * @since 1.0.0
 * @deprecated Use {@link Tyro#configure(Closure)}, {@link Tyro#withConfig(Closure, Closure)},
 *             {@link Tyro#config()}, and {@link Tyro#resetConfig()} instead.
 */
@Deprecated(since = "1.8.0")
class Config {
    static Duration getWaitUntil() {
        TyroConfig.current().waitUntil
    }

    static void setWaitUntil(Duration waitUntil) {
        TyroConfig.current().waitUntil = waitUntil
    }

    static Provider getProvider() {
        TyroConfig.current().provider
    }

    static void setProvider(Provider provider) {
        TyroConfig.current().provider = provider
    }

    static ScreenshotProvider getScreenshotProvider() {
        TyroConfig.current().screenshotProvider
    }

    static void setScreenshotProvider(ScreenshotProvider screenshotProvider) {
        TyroConfig.current().screenshotProvider = screenshotProvider
    }

    static MetaDataProvider getMeta() {
        TyroConfig.current().meta
    }

    static void setMeta(MetaDataProvider meta) {
        TyroConfig.current().meta = meta
    }

    static Identifiers getIdentifiers() {
        TyroConfig.current().identifiers
    }

    static void setIdentifiers(Identifiers identifiers) {
        TyroConfig.current().identifiers = identifiers
    }

    static String[] getScannedPackages() {
        Set<String> packages = TyroConfig.current().scannedPackages
        packages.empty ? null : (packages as String[])
    }

    static void setScannedPackages(String[] packageNames) {
        TyroConfig.current().scannedPackages = packageNames ? Arrays.asList(packageNames) : []
    }

    static Collection<Class<Component>> getComponentTypes() {
        TyroConfig.current().mutableComponentTypes()
    }

    static void scan(String... packageNames) {
        TyroConfig.current().scan(packageNames)
    }
}
