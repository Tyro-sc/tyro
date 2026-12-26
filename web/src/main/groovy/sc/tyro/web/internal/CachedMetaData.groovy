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
package sc.tyro.web.internal

import groovy.json.JsonOutput
import sc.tyro.core.ComponentException
import sc.tyro.core.MetaDataProvider
import sc.tyro.core.MetaInfo
import sc.tyro.core.Provider
import sc.tyro.core.TyroConfig
import sc.tyro.core.component.Component
import sc.tyro.web.IdProvider
import sc.tyro.web.SeleniumProvider

import static sc.tyro.web.internal.WebIdentifiers.identifyingExpression

/**
 * @author Mathieu Carbou
 * @since 1.0.0
 */
class CachedMetaData implements MetaDataProvider {
    private MetaInfo metaInfo
    private Class<? extends Component> verifiedType
    private IdProvider idProvider

    @Override
    MetaInfo metaInfo(Component c) {
        MetaInfo info = metaInfo ?: idProvider.metaInfos()[0]
        if (c.class != Component && verifiedType != c.class) {
            TyroConfig config = TyroConfig.current()
            Provider provider = config.provider
            String identifyingExpr = identifyingExpression(c.class)
            if (!provider.check(info.id, identifyingExpr)) {
                String actualType = findMatchingTypeName(provider, config, info.id)
                throw new ComponentException("Expected a ${c.class.simpleName} for component with id '${info.id}', but was: ${actualType ?: 'unknown'}")
            }
            verifiedType = c.class
        }
        metaInfo = info
        return metaInfo
    }

    @Override
    List<MetaInfo> metaInfos() {
        idProvider.metaInfos()
    }

    private static String findMatchingTypeName(Provider provider, TyroConfig config, String id) {
        if (provider instanceof SeleniumProvider) {
            if (config.componentTypes.empty) {
                return null
            }
            try {
                String checks = config.componentTypes.collect { Class<Component> type ->
                    String expr = identifyingExpression(type).trim()
                    if (expr.endsWith(';')) {
                        expr = expr.substring(0, expr.length() - 1)
                    }
                    "if (${expr}) return ${JsonOutput.toJson(type.simpleName)};"
                }.join(' ')
                return provider.eval(id, "(() => { ${checks} return null; })()")
            } catch (ComponentException ignored) {
                // Fall back to sequential lookup so an earlier matching type still resolves
            }
        }
        Class<Component> type = config.componentTypes.find {
            provider.check(id, identifyingExpression(it))
        }
        return type?.simpleName
    }
}
