/**
 * 螺旋型布局
 * @author
 * @param lm
 * @param dm
 * @constructor
 */
function SpiralLayout(lm, dm) {

    // SVG 标签
    let svg = lm.getConfig().svg;
    // SVG 标签宽度
    let width = lm.getConfig().width;
    // SVG 标签高度
    let height = lm.getConfig().height;
    // 树（经过 d3.hierarchy 后的数据）
    let tree = dm.getTree();
    // 树中是否有包含外群
    let hasOutGroup = tree.hasOutGroup()
    // 树中不包含外群的那条分支
    let exclusiveOutGroup = tree.getSubTreeExclusiveOutGroup()

    // --------------------------------------


    // --------------------------------------

    // 根标签，G 标签
    let rootG = lm.getRootG()

    // 连线组，所有的线条（path）都放在这个组下面
    let linkG = lm.getLinkG()

    // 节点组
    let nodeG = lm.getNodeG()

    // 标签文字组
    let labelG = lm.getLabelG()

    // 背景网格
    let backgroundGridG = lm.getBackgroundGridG()

    /**
     * 切换到该布局时，会调用该方法
     * @private
     */
    this._onResume = function () {
        console.log("SpiralLayout onResume")
        this.refresh()
    }

    /**
     * 切换其他布局时，会调用该方法
     * @private
     */
    this._onPause = function () {
        console.log("SpiralLayout onPause")
    }

    this.refresh = function () {
        // TODO
    }

    /**
     * 设置比例尺
     * @param mode
     */
    this.setScaleMode = function (mode) {
        // 只有 Phylogram 模式下才支持切换比例尺
        // TODO
        console.log(`SpiralLayout setScaleMode to ${mode}`)
    }
    /**
     * 不显示文字标签
     */
    this.hideLabels = function () {
        // TODO
        console.log("SpiralLayout hideLabels")
    }

    /**
     * 显示文字标签
     */
    this.showLabels = function () {
        // TODO
        console.log("SpiralLayout showLabels")
    }

    /**
     * 设置标签显示什么
     */
    this.setLabelType = function (type) {
        // TODO
        console.log(`SpiralLayout setLabelType to ${type}`)
    }

    /**
     * 显示外群
     */
    this.showOutGroup = function () {
        // TODO
        console.log("SpiralLayout showOutGroup")
    }

    /**
     * 隐藏外群
     */
    this.hideOutGroup = function () {
        // TODO
        console.log("SpiralLayout hideOutGroup")
    }

    /**
     * 设置进化树 横向放大比例（水平方向）
     * @param val -50 ~ 50 的整数
     */
    this.setVerticalZoom = function (val) {
        // TODO
        console.log(`SpiralLayout setVerticalZoom to ${val}`)
    }

    /**
     * 设置进化树 纵向放大比例（垂直方向）
     * @param val -50 ~ 50 的整数
     */
    this.setHorizontalZoom = function (val) {
        // TODO
        console.log(`SpiralLayout setHorizontalZoom to ${val}`)
    }

    /**
     * 设置进化树 旋转角度
     * @param val 0 ~ 360 的整数
     */
    this.setRotate = function (val) {
        // TODO
        console.log(`SpiralLayout setRotate to ${val}`)
    }

    // ---------------------------------------------------------------------------------------


}