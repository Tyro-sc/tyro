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

import sc.tyro.core.component.Gauge
import sc.tyro.web.CssIdentifier

import static sc.tyro.bundle.html5.input.Label.findFor

/**
 * @author David Avenante
 * @since 1.0.0
 */
@CssIdentifier('meter')
class Meter extends Gauge {
    @Override
    Object value() {
        provider.eval(id(), "it.value") as BigDecimal
    }

    @Override
    String label() {
        findFor(this)
    }

    @Override
    boolean low() {
        provider.check(id(), "it.value < it.low")
    }

    @Override
    boolean high() {
        provider.check(id(), "it.value > it.high")
    }

    @Override
    boolean optimum() {
        provider.check(id(), "(() => { if (it.optimum < it.low) return it.value <= it.low; if (it.optimum > it.high) return it.value >= it.high; return it.value >= it.low && it.value <= it.high; })()")
    }
}
