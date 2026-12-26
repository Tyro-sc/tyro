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
    metaInfos: function (selector) {
      let metaInfos = [];
      document.querySelectorAll(selector).forEach(function (el) {
        metaInfos.push({
          id: ensureId(el),
          node: el.nodeName.toLowerCase()
        });
      });
      return metaInfos;
    },
    metaInfosBatch: function (selectors) {
      let result = {};
      for (let i = 0; i < selectors.length; i++) {
        result[String(i)] = this.metaInfos(selectors[i]);
      }
      return result;
    }
  };
}());
