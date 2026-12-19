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
package sc.tyro.bundle.html5

import sc.tyro.core.By
import sc.tyro.core.ComponentException
import sc.tyro.web.CssIdentifier

/**
 * @author David Avenante
 * @since 1.0.0
 */
@CssIdentifier('form')
class Form extends sc.tyro.core.component.Form {
    @Override
    void reset() {
        List<Button> resetButtons = provider.findAll(Button, By.expression('[id="' + id() + '"] [type=reset]'))
        if (resetButtons && resetButtons[0].available())
            resetButtons[0].click()
        else
            throw new ComponentException('Cannot reset form without reset button')
    }

    @Override
    void submit() {
        List<Button> submitButtons = provider.findAll(Button, By.expression('[id="' + id() + '"] [type=submit]'))
        if (submitButtons && submitButtons[0].available())
            submitButtons[0].click()
        else
            throw new ComponentException('Cannot submit form without submit button')
    }

    @Override
    boolean valid() {
        provider.check(id(), "it.reportValidity()")
    }

    @Override
    String errorMessage() {
        return ""
    }
}
