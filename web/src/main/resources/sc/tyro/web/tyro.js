(function () {
  let seq = 0;
  function ensureId(el) {
    let id = el.getAttribute('id');
    if (!id) {
      do {
        id = 'gen-' + Date.now() + '-' + (++seq);
      } while (document.getElementById(id));
      el.setAttribute('id', id);
    }
    return id;
  }
  window.__tyro = {
    ensureId: ensureId,
    metaInfos: function (selector, parentId) {
      let elements;
      if (parentId) {
        let root = document.getElementById(parentId);
        if (!root) {
          return [];
        }
        if (/:scope(?![\w-])/i.test(selector) || selector.indexOf('\\') !== -1) {
          elements = Array.prototype.filter.call(
            document.querySelectorAll(selector),
            function (el) {
              return root !== el && Node.prototype.contains.call(root, el);
            }
          );
        } else {
          elements = Element.prototype.querySelectorAll.call(root, selector);
        }
      } else {
        elements = document.querySelectorAll(selector);
      }
      let metaInfos = [];
      elements.forEach(function (el) {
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
    }
  };
}());
