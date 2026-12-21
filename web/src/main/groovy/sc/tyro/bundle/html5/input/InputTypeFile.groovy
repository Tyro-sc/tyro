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
package sc.tyro.bundle.html5.input

import groovy.json.JsonOutput
import sc.tyro.core.ComponentException
import sc.tyro.core.component.field.FileField
import sc.tyro.web.CssIdentifier
import sc.tyro.web.SeleniumProvider

import java.nio.file.Path

/**
 * @author David Avenante
 * @since 1.0.0
 */
@CssIdentifier('input[type=file]')
class InputTypeFile extends FileField implements Input {
    @Override
    void value(Object value) {
        if (!this.enabled()) {
            throw new ComponentException("${this.class.simpleName} ${this} is disabled and cannot be filled")
        }
        if (value == null || (value instanceof Collection && ((Collection) value).isEmpty()) || String.valueOf(value).isEmpty()) {
            clear()
            return
        }
        String paths = value instanceof Collection
                ? ((Collection) value).collect { resolvePath(it) }.join('\n')
                : resolvePath(value)
        if (provider instanceof SeleniumProvider) {
            provider.runScript("document.getElementById(${JsonOutput.toJson(id())}).value = ''")
            ((SeleniumProvider) provider).sendKeys(this, paths)
        } else {
            throw new ComponentException("Provider ${provider.class.name} does not support file input")
        }
    }

    @Override
    void clear() {
        if (!this.enabled()) {
            throw new ComponentException("${this.class.simpleName} ${this} is disabled and cannot be cleared")
        }
        provider.runScript("""
            (() => {
                const el = document.getElementById(${JsonOutput.toJson(id())});
                const hadSelection = el.value !== '' || (el.files && el.files.length > 0);
                el.value = '';
                if (hadSelection) {
                    el.dispatchEvent(new Event('input', { bubbles: true }));
                    el.dispatchEvent(new Event('change', { bubbles: true }));
                }
            })();
        """)
    }

    String accept() {
        provider.eval(id(), "it.accept")
    }

    boolean multiple() {
        provider.check(id(), "it.multiple")
    }

    List<String> files() {
        provider.getJson("Array.from(document.getElementById(${JsonOutput.toJson(id())}).files).map(f => f.name)")
    }

    private static String resolvePath(Object value) {
        if (value instanceof File) {
            return ((File) value).absolutePath
        }
        if (value instanceof Path) {
            return ((Path) value).toAbsolutePath().toString()
        }
        return String.valueOf(value)
    }
}
