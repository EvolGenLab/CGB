/**
 * CGB 支持通过 URL 打开时触发动作
 *
 * 传参方式
 * https://www.biosino.org/cgb/?cgb.search-criteria=A23403G%2bC3037T%3bEPI_ISL_596489%3bCGB1234
 *
 * 参数列表（注意：所有参数值都需要先做 url 编码，否则行为可能会与预期不一致）
 * cgb.search-criteria: 刚打开 CGB 时立即触发搜索操作的 search-criteria
 * cgb.search-criteria.result-highlight: search-criteria 搜索结果的高亮策略
 *      GRAY_OTHER  [URL的默认值] 使除搜索结果之外的都变灰
 *      NORMAL      [用户触发搜索时的默认值] 普通的样式
 * cgb.search-criteria.auto-select: 如果搜索结果只有一个的话，是否自动选中搜索结果
 *      YES
 *      NO          [URL的默认值]
 */

let UrlControl = {}

UrlControl.searchCriteria = null;
UrlControl.searchCriteriaResultHighlight = 'GRAY_OTHER';
UrlControl.searchCriteriaAutoSelect = false;

{
    let searchParams = new URL(window.location.href).searchParams
    for (let key of searchParams.keys()) {
        if (key === 'cgb.search-criteria') {
            UrlControl.searchCriteria = searchParams.get(key)
        } else if (key === 'cgb.search-criteria.result-highlight') {
            UrlControl.searchCriteriaResultHighlight = (searchParams.get(key) || '').toUpperCase()
        } else if (key === 'cgb.search-criteria.auto-select') {
            UrlControl.searchCriteriaAutoSelect = (searchParams.get(key) || '').toUpperCase() === 'YES'
        }
    }
}

UrlControl.beforeInitTreeData = function (sampleParam) {
    if (UrlControl.searchCriteria !== null) {
        sampleParam.getData().searchCriteria.push(UrlControl.searchCriteria)
        sampleParam.getData().isSearchCriteriaFiltered.push(false)
        $("#search-val").val(UrlControl.searchCriteria)
    }
}

UrlControl.setupLayoutManager = function (lm_) {
    if (UrlControl.searchCriteria !== null && UrlControl.searchCriteriaResultHighlight !== null) {
        lm_.getConfig().highlightStrategy = UrlControl.searchCriteriaResultHighlight
    }
}

UrlControl.beforeLayoutManagerRefresh = function () {
    if (UrlControl.searchCriteriaAutoSelect) {
        let sn = cgb.dm.getCurrentTree().getSearchedNodes()
        if (sn.length === 1) {
            cgb.lm.getCommonDrawFunctions().nodeClick(cgb.dm.getCurrentTree().findById("i" + sn[0]))
        }
    }
}
