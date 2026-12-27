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
      let root = parentId ? document.getElementById(parentId) : document;
      if (!root) {
        return [];
      }
      let metaInfos = [];
      root.querySelectorAll(selector).forEach(function (el) {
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
