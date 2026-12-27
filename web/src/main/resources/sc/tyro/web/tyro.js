if (!window.__tyro) {
  function ensureId(el) {
    if (!el.id) {
      if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
        el.id = crypto.randomUUID();
      } else {
        el.id = 'tyro-' + Math.random().toString(36).slice(2) + '-' + Date.now();
      }
    }
    return el.id;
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

  function labelForEl(el) {
    let labelsFor = el.labels
      ? Array.from(el.labels).filter(function (l) { return l.htmlFor === el.id; })
      : (el.id ? Array.from(document.querySelectorAll('label[for="' + CSS.escape(el.id) + '"]')) : []);
    if (labelsFor.length > 0) {
      return labelsFor.map(function (l) { return l.textContent; }).join('').trim();
    }
    let prev = el.previousElementSibling;
    if (prev && prev.matches('label')) {
      return prev.textContent.trim();
    }
    let next = el.nextElementSibling;
    if (next && next.matches('label')) {
      return next.textContent.trim();
    }
    return el.parentElement ? el.parentElement.textContent.trim() : '';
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
      return normVal(labelForEl(el)) === target;
    },
    placeholder: function (el, target) {
      return normVal(el.placeholder) === target;
    },
    labelOrPlaceholder: function (el, target) {
      return normVal(labelForEl(el)) === target || normVal(el.placeholder) === target;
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
          queryElements(entry.selector, parentId).forEach(function (el) {
            if (matcher(el, target)) {
              matched.push({
                id: ensureId(el),
                node: el.nodeName.toLowerCase()
              });
            }
          });
        }
        result[String(i)] = matched;
      }
      return result;
    }
  };
}
