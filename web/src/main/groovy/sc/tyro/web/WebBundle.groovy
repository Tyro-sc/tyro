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

import org.openqa.selenium.WebDriver
import sc.tyro.core.Provider
import sc.tyro.core.Tyro
import sc.tyro.core.TyroConfig
import sc.tyro.core.component.Component
import sc.tyro.web.internal.WebIdentifiers

class WebBundle {
    static void init(WebDriver webDriver) {
        init(webDriver, null)
    }

    static TyroConfig init(WebDriver webDriver, @DelegatesTo(value = TyroConfig, strategy = Closure.DELEGATE_FIRST) Closure customizer) {
        Tyro.configure {
            provider = new SeleniumProvider(webDriver)
            screenshotProvider = new SeleniumScreenshotProvider(webDriver)
            identifiers = new WebIdentifiers()
            scan 'sc.tyro.bundle'
            if (customizer != null) {
                apply(customizer)
            }
        }
    }

    static <T> T inFrame(org.codehaus.groovy.runtime.NullObject target, Closure<T> action) {
        throw new IllegalArgumentException('Frame target must not be null')
    }

    static <T> T inFrame(String selector, Closure<T> action) {
        seleniumProvider().inFrame(selector, action)
    }

    static <T> T inFrame(Component frame, Closure<T> action) {
        seleniumProvider().inFrame(frame, action)
    }

    static <T> T inFrame(int index, Closure<T> action) {
        seleniumProvider().inFrame(index, action)
    }

    private static SeleniumProvider seleniumProvider() {
        Provider provider = TyroConfig.current().provider
        if (!(provider instanceof SeleniumProvider)) {
            throw new IllegalStateException(
                    "inFrame requires SeleniumProvider, but current provider is ${provider?.class?.name ?: 'null'}"
            )
        }
        return (SeleniumProvider) provider
    }
}
