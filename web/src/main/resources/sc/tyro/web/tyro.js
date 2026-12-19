(function () {
  let seq = 0;
  window.__tyro = {
    metaInfos: function (selector) {
      let metaInfos = [];
      document.querySelectorAll(selector).forEach(function (el) {
        let id = el.getAttribute('id');
        if (!id) {
          id = 'gen-' + Date.now() + '-' + (++seq);
          el.setAttribute('id', id);
        }
        metaInfos.push({
          id: id,
          node: el.nodeName.toLowerCase()
        });
      });
      return metaInfos;
    }
  };
}());
