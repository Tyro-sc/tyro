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

import static sc.tyro.bundle.html5.input.Label.findFor
import static sc.tyro.core.Tyro.type
import static sc.tyro.core.Tyro.withOsModifierType
import static sc.tyro.core.input.Key.BACK_SPACE

/**
 * @author David Avenante
 * @since 1.0.0
 */
trait Input implements Validity {
    String placeholder() {
        provider.eval(id(), "it.placeholder")
    }

    boolean empty() {
        provider.check(id(), "it.value.trim().length === 0")
    }

    boolean readOnly() {
        provider.check(id(), "it.readOnly")
    }

    boolean required() {
        provider.check(id(), "it.required")
    }

    boolean focused() {
        provider.check(id(), "document.activeElement === it && document.hasFocus()")
    }

    void value(Object value) {
        if (!this.enabled()) {
            throw new ComponentException("${this.class.simpleName} ${this} is disabled and cannot be filled")
        }
        this.click()
        provider.runScript("document.getElementById(${JsonOutput.toJson(id())}).value = ''")
        type([String.valueOf(value)])
    }

    String label() {
        findFor(this)
    }

    void clear() {
        this.click()
        withOsModifierType('a')
        type(BACK_SPACE)
    }

    Object value() {
        provider.eval(id(), "it.value")
    }

    Number length() {
        BigDecimal length = provider.eval(id(), "it.maxLength") as BigDecimal
        if (length.signum() == -1) {
            throw new ComponentException("Not length defined for component ${this.class.simpleName} ${this}")
        }
        length
    }
}