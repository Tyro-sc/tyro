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

import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import sc.tyro.core.component.Component
import sc.tyro.core.support.property.TextSupport
import sc.tyro.core.support.property.TitleSupport
import sc.tyro.core.support.property.ValueSupport
import sc.tyro.web.TyroWebTestExtension

import static sc.tyro.core.Tyro.*
import static sc.tyro.web.TyroWebTestExtension.BASE_URL

/**
 * @author David Avenante
 * @since 1.8.0
 */
@ExtendWith(TyroWebTestExtension)
@DisplayName("Html5 Text & Inline Elements Tests")
class TextElementsTest {
    @BeforeAll
    static void before() {
        visit BASE_URL + 'components.html'
    }

    @Test
    @DisplayName("Should support text and inline HTML5 elements with should DSL")
    void textAndInlineElements() {
        [B, BlockQuote, Code, Data, Del, Dfn, Em, I, Ins, Kbd, Mark, Q, S, Samp, Small, Strong, Sub, Sup, Time, U, Var].each {
            assert it in Component
            assert it in TextSupport
        }
        assert Dfn in TitleSupport
        assert Data in ValueSupport

        BlockQuote blockQuote = $('#blockquote_el') as BlockQuote
        blockQuote.should { have text('To be or not to be') }
        assert blockQuote.cite() == 'https://example.org/quote'

        ($('#b_el') as B).should { have text('Bold') }
        ($('#code_el') as Code).should { have text("println 'hi'") }

        Data data = $('#data_el') as Data
        data.should {
            have text('Forty-two')
            have value('42')
        }

        ($('#del_el') as Del).should { have text('Removed') }

        Dfn dfn = $('#dfn_el') as Dfn
        dfn.should {
            have text('HTML')
            have title('HyperText Markup Language')
        }

        ($('#em_el') as Em).should { have text('Emphasized') }
        ($('#i_el') as I).should { have text('Italic') }
        ($('#ins_el') as Ins).should { have text('Inserted') }
        ($('#kbd_el') as Kbd).should { have text('Ctrl+C') }
        ($('#mark_el') as Mark).should { have text('Highlighted') }

        Q q = $('#q_el') as Q
        q.should { have text('Short quote') }
        assert q.cite() == 'https://example.org/inline'

        ($('#s_el') as S).should { have text('Strikethrough') }
        ($('#samp_el') as Samp).should { have text('OK 200') }
        ($('#small_el') as Small).should { have text('Fine print') }
        ($('#strong_el') as Strong).should { have text('Important') }
        ($('#sub_el') as Sub).should { have text('2') }
        ($('#sup_el') as Sup).should { have text('3') }

        Time time = $('#time_el') as Time
        time.should { have text('December 24, 2026') }
        assert time.dateTime() == '2026-12-24'

        ($('#u_el') as U).should { have text('Underlined') }
        ($('#var_el') as Var).should { have text('x') }
    }
}
