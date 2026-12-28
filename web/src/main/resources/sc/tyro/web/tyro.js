if (!window.__tyro || typeof window.__tyro.metaInfos !== 'function' || typeof window.__tyro.metaInfosByProperty !== 'function') {
  let idCounter = 0;

  function ensureId(el) {
    let id = Element.prototype.getAttribute.call(el, 'id');
    if (!id) {
      do {
        if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
          id = crypto.randomUUID();
        } else {
          id = 'tyro-' + (++idCounter) + '-' + Math.random().toString(36).slice(2) + '-' + Date.now();
        }
      } while (document.getElementById(id));
      Element.prototype.setAttribute.call(el, 'id', id);
    }
    return id;
  }

  function queryElements(selector, parentId) {
    if (parentId) {
      let root = document.getElementById(parentId);
      if (!root) {
        return [];
      }
      if (/:scope(?![\w-])/i.test(selector) || selector.indexOf('\\') !== -1) {
        return Array.prototype.filter.call(
          document.querySelectorAll(selector),
          function (el) {
            return root !== el && Node.prototype.contains.call(root, el);
          }
        );
      }
      return Element.prototype.querySelectorAll.call(root, selector);
    }
    return document.querySelectorAll(selector);
  }

  function normVal(v) {
    return (v === 'null' || v === 'undefined' || v === null || v === undefined) ? null : String(v);
  }

  function javaTrim(s) {
    return s.replace(/^[\x00-\x20]+|[\x00-\x20]+$/g, '');
  }

  function labelForEl(el) {
    let elId = Element.prototype.getAttribute.call(el, 'id') || '';
    let labelsFor = el.labels
      ? Array.from(el.labels).filter(function (l) { return l.htmlFor === elId; })
      : (elId ? Array.from(document.querySelectorAll('label[for="' + CSS.escape(elId) + '"]')) : []);
    let raw;
    if (labelsFor.length > 0) {
      raw = labelsFor.map(function (l) { return l.textContent; }).join('').trim();
    } else {
      let prev = el.previousElementSibling;
      if (prev && prev.matches('label')) {
        raw = prev.textContent;
      } else {
        let next = el.nextElementSibling;
        if (next && next.matches('label')) {
          raw = next.textContent;
        } else {
          raw = el.parentElement ? el.parentElement.textContent.trim() : '';
        }
      }
    }
    let normalized = normVal(raw);
    return normalized === null ? null : javaTrim(normalized);
  }

  const propMatchers = {
    buttonText: function (el, target) {
      return normVal(el.matches('input') ? el.value : el.textContent.trim()) === target;
    },
    textContent: function (el, target) {
      return normVal(el.textContent) === target;
    },
    textContentTrim: function (el, target) {
      return normVal(el.textContent.trim()) === target;
    },
    detailsText: function (el, target) {
      let raw = Array.from(el.childNodes)
        .filter(function (n) { return n.nodeType === Node.TEXT_NODE; })
        .map(function (n) { return n.textContent; })
        .join('')
        .trim();
      return normVal(raw) === target;
    },
    tableTitle: function (el, target) {
      return normVal(el.caption ? el.caption.textContent.trim() : '') === target;
    },
    trTitle: function (el, target) {
      let th = el.querySelector('th');
      return normVal(th ? th.textContent.trim() : '') === target;
    },
    attrTitle: function (el, target) {
      return normVal(el.title) === target;
    },
    emptyString: function (el, target) {
      return '' === target;
    },
    optionValue: function (el, target) {
      let raw = el.closest('datalist')
        ? (el.value || '')
        : (el.textContent.trim().length > 0 ? el.textContent.trim() : (el.getAttribute('label') || ''));
      return normVal(raw) === target;
    },
    attrLabel: function (el, target) {
      return normVal(el.getAttribute('label')) === target;
    },
    elValue: function (el, target) {
      return normVal(el.value) === target;
    },
    labelFor: function (el, target) {
      return labelForEl(el) === target;
    },
    placeholder: function (el, target) {
      return normVal(el.placeholder) === target;
    },
    labelOrPlaceholder: function (el, target) {
      return labelForEl(el) === target || normVal(el.placeholder) === target;
    }
  };

  window.__tyro = {
    ensureId: ensureId,
    metaInfos: function (selector, parentId) {
      let metaInfos = [];
      queryElements(selector, parentId).forEach(function (el) {
        metaInfos.push({
          id: ensureId(el),
          node: el.nodeName.toLowerCase()
        });
      });
      return metaInfos;
    },
    metaInfosBatch: function (selectors, parentId) {
      let result = {};
      for (let i = 0; i < selectors.length; i++) {
        result[String(i)] = this.metaInfos(selectors[i], parentId);
      }
      return result;
    },
    metaInfosByProperty: function (entries, parentId, target) {
      let result = {};
      for (let i = 0; i < entries.length; i++) {
        let entry = entries[i];
        let matcher = propMatchers[entry.matcher];
        let matched = [];
        if (matcher) {
          let elements = queryElements(entry.selector, parentId);
          for (let j = 0; j < elements.length; j++) {
            let el = elements[j];
            let id = ensureId(el);
            if (matcher(el, target)) {
              if (document.getElementById(id) !== el) {
                return null;
              }
              matched.push({
                id: id,
                node: el.nodeName.toLowerCase()
              });
            }
          }
        }
        result[String(i)] = matched;
      }
      return result;
    }
  };
}
