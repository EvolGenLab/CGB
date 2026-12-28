/**
 * 辐射/雷达型布局
 * @author
 * @param lm
 * @param dm
 * @constructor
 */
function RadialLayout(lm, dm) {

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
    // 当前的模式
    let currentMode = c.MODE_PHYLOGRAM

    // 当前使用的比例尺名称
    let currentScaleName = c.SCALE_COLLECTION_DATE

    // 当前 Label 显示什么
    let currentLabelType = c.STR_NAME

    // 半径比例尺
    let scaleRadius = null

    let root = tree

    let maxWidth = width * 0.8


    //动画是否开启
    let animationEnabled = false

    // 总角度
    let extentDegree = 360

    // 是否展示 label 标签
    let labelEnabled = false;

    // 外群是否显示
    let outGroupShowing = false

    // 放大缩小比例
    let zoomRange = [0.1, 1.9]

    // 比例尺
    let scales = {
        collectionDate: d3.scaleTime()
            .domain(dm.getCollectionDateRange())
            .range([0, maxWidth/2]),

        mutation: d3.scaleLinear()
            .domain(dm.getMutationSizeRange())
            .range([0, maxWidth/2]),

        divergence: d3.scaleLinear()
            .domain(dm.getDivergenceRange())
            .range([0, maxWidth/2]),

        // 缩放比例尺
        zoom: d3.scaleLinear()
            .domain([-50, 50])
            .range(zoomRange),
    }
    // 缩放组件
    let zoom = d3.zoom().scaleExtent(scales.zoom.range()).on('zoom', zoomed)


    // 根节点是否显示
    let rootShowing = true

    let scaleX = null

    // Align to tip 是否开启
    let alignToTipEnabled = false

    // Label 是否显示
    let labelShowing = false
    //每个分叉处的最大角度
    let angle = 6

    let length1 = 25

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

    // 标记组
    let markG = lm.getMarkG()


    /**
     * 切换到该布局时，会调用该方法
     * @private
     */
    this._onResume = function () {
        console.log("RadialLayout onResume")

        // 当重新切换到该布局时，先移除其他布局可能产生的背景网格和标记
        markG.selectAll("*").remove()
        backgroundGridG.selectAll("*").remove()
        this.refresh()
    }

    /**
     * 切换其他布局时，会调用该方法
     * @private
     */
    this._onPause = function () {
        console.log("RadialLayout onPause")
        removeBackgroundGrid()
        removeMark()
    }

    this.refresh = function () {
        zoom.transform(svg, d3.zoomIdentity.scale(1).translate(width / 6, height /32))
        rootG.attr("transform-origin", null)
        svg.call(zoom)
        draw()
    }

    /**
     * 设置比例尺
     * @param mode
     */
    this.setScaleMode = function (mode) {
        // 只有 Phylogram 模式下才支持切换比例尺
        console.log(`RadialLayout setScaleMode to ${mode}`)
        if (currentMode !== c.MODE_PHYLOGRAM) {
            console.log("只有 Phylogram 模式下才支持切换比例尺")
            return false
        }
        switch (mode) {
            case c.SCALE_COLLECTION_DATE:
                setScale(scales.collectionDate)
                currentScaleName = c.SCALE_COLLECTION_DATE
                break
            case c.SCALE_MUTATION:
                setScale(scales.mutation)
                currentScaleName = c.SCALE_MUTATION
                break
            case c.SCALE_DIVERGENCE:
                setScale(scales.divergence)
                currentScaleName = c.SCALE_DIVERGENCE
                break
            default:
                // nothing in here
                break
        }
        enableAnimation()
        draw()
        return true
    }

    /**
     * 设置当前比例尺
     * @param scale
     */
    function setScale(scale) {
        scaleRadius = scale
    }

    /**
     * 不显示文字标签
     */
    this.hideLabels = function () {
        labelShowing = false
        removeLabels()
    }

    /**
     * 显示文字标签
     */
    this.showLabels = function () {
        labelShowing = true
        drawLabels()
    }

    /**
     * 设置标签显示什么
     */
    this.setLabelType = function (type) {
        switch (type) {
            case c.STR_NAME:
                currentLabelType = c.STR_NAME
                break
            case c.STR_MUTATION:
                currentLabelType = c.STR_MUTATION
                break
            default:
                // nothing in here
                break
        }
        if (labelShowing) {
            drawLabels()
        }
    }

    /**
     * 显示外群
     */

    this.showOutGroup = function () {
        // if (!hasOutGroup) {
        //     log("树中并不包含外群分支，所以无法显示外群分支")
        //     return false
        // }
        // //outGroupShowing = true
        // root = tree
        // draw()
        // console.log("RadialLayout showOutGroup")
    }

    /**
     * 隐藏外群
     */
    this.hideOutGroup = function () {
        // if (!hasOutGroup) {
        //     log("树中并不包含外群分支，所以无法隐藏外群分支")
        //     return false
        // }
        // if (!outGroupShowing) {
        //     log("当前并未显示外群，所以无需隐藏")
        //     return false
        // }
        // outGroupShowing = false
        // root = exclusiveOutGroup
        // draw()
        // return true
    }

    /**
     * 设置进化树 放大比例
     * @param val -50 ~ 50 的整数
     */
    this.setWholeZoom = function (val) {
        svg.call(zoom.scaleTo, scales.zoom(val))
    }

    /**
     * 设置进化树 旋转角度
     * @param val 0 ~ 360 的整数
     */
    this.setRotate = function (val) {
        new TransformHelper(rootG).setRotate(val,[height/2,width/2]).apply()
    }

    /**
     * 切换到 Phylogram 模式
     */
    this.switch2PhylogramMode = function () {
        const modeName = c.MODE_PHYLOGRAM
        const lastModeName = currentMode
        switch (lastModeName) {
            case modeName:
                return
            default:
                break
        }
        currentMode = modeName
        enableAnimation()
        draw()
    }

    /**
     * 切换到 Cladogram 模式
     */
    this.switch2CladogramMode = function () {
        const modeName = c.MODE_CLADOGRAM_EQUAL_LENGTH
        const lastModeName = currentMode
        switch (lastModeName) {
            case modeName:
                return
            default:
                break
        }
        currentMode = modeName
        enableAnimation()
        draw()
    }

    this._onResize = function () {

        // 将树居中
        const newX = lm.getConfig().width / 2
        const newY = lm.getConfig().height / 2
        zoom.translateBy(svg, newX, newY)

        this.refreshAndMoveToCenter()()
    }

    this.refreshAndMoveToCenter = function () {
        // 将整体移到中间
        zoom.transform(svg, d3.zoomIdentity.scale(1).translate(height / 2, width / 2))
        rootG.attr("transform-origin", null)
        svg.call(zoom)
        this.refresh()
    }

    // ---------------------------------------------------------------------------------------


    function computePhylogramLayout() {

        let cladogramScaleRadius = d3.scaleLinear().domain(dm.getDepthRange()).range(scaleRadius.range())

        let cluster = d3.cluster().size([height * 0.9, width * 0.95]).separation(function (a, b) {
            return (a.parent === b.parent ? 1 : 2) / a.depth;
        });

        cluster(root)

        if(root.leaves()[0].isComputerLeafNumber == null){
            console.log("enter CompuyterLeaf")
            root.eachAfter(function (d) {
                if(d.data.isOutGroup){
                    d.leafNumber = 0;
                }else if(!d.parent){

                }else if(d.children == undefined){
                    d.isComputerLeafNumber = true;
                    if(d.parent.leafNumber == undefined){
                        d.parent.leafNumber = 1;
                    }else{
                        d.parent.leafNumber = d.parent.leafNumber + 1;
                    }
                }else{
                    if(d.parent.leafNumber == undefined){
                        d.parent.leafNumber = d.leafNumber;
                    }else{
                        d.parent.leafNumber = d.parent.leafNumber + d.leafNumber;
                    }
                }
            })
        }

        let first = true;
        console.log("enter")

        root.each(function (d) {
            //将根节点移到图像中心
            d.radius = computeRadius(d);
            if(d.data.isOutGroup){
                d.x = height /2;
                d.y = width /2;
            }else if(first){
                first = false;
                d.x = height /2;
                d.y = width /2;
                //默认角度为0
                d.angle = 0;
                d.currentAngle = 0;
                d.lowAngle = 0;
                d.highAngle = 360;
            }else{
                let current = d.parent.leafNumber;
                let inner = 1;
                if(d.children == undefined){

                }else{
                    inner = d.leafNumber;
                }
                let ratios = inner / current;
                let arcSize = ratios * (d.parent.highAngle - d.parent.lowAngle);
                let currentAngle = d.parent.currentAngle;
                d.angle = currentAngle + arcSize / 2;

                d.x = d.parent.x + Math.cos(d.angle * Math.PI / 180) * d.radius

                d.y = d.parent.y + Math.sin(d.angle * Math.PI / 180) * d.radius

                d.lowAngle = currentAngle;

                d.highAngle = currentAngle + arcSize;
                d.currentAngle = d.lowAngle;

                d.parent.currentAngle = currentAngle + arcSize;
            }
        })
    }

    function computeRadius(d){
        switch (currentScaleName) {
            case c.SCALE_COLLECTION_DATE:
                return  scaleRadius(d.data.attr.collectionDate)/10
                break
            case c.SCALE_DIVERGENCE:
                return  scaleRadius(d.data.attr.divergence)/5
                break
            case c.SCALE_MUTATION:
                return scaleRadius(d.data.attr.mutationSize)/5
                break
            default:
                throw new Error(`
            不支持当前的比例尺模式：${currentScaleName}
            `)
        }
        return length1
    }

    /**
     * 绘制
     */
    function draw() {


        // 如果缺省，默认为时间比例尺
        if (!scaleRadius) {
            scaleRadius = scales.collectionDate
        }


        // 对节点布局，生成 x、y、angle、radius 等等
        switch (currentMode) {
            case c.MODE_PHYLOGRAM:
                computePhylogramLayout()
                break
            case c.MODE_CLADOGRAM_EQUAL_LENGTH:
                computeCladogramWithEqualLengthLayout()
                break
            default:
                // nothing in here
                break
        }
        // 画节点
        drawNodes()
        drawMarks()
        // 画连线
        drawLines()
        if (labelShowing) {
            drawLabels()
        }

        if (lm.getShowLeafsEnabled()) {
            drawLeafsName()
        } else {
            removeLeafsName()
        }

        if (lm.getSelectedNode()) {
            drawSelectedMark(lm.getSelectedNode())
        }

        drawAnnotations()

        lm.bindContentMenu()

        disableAnimation()
    }

    function drawSelectedMark(d) {
        const update = markG.selectAll("rect.selected").data([d])
        update.exit().remove()
        const enter = update.enter().append("rect")
            .attr("class", "selected")
            .attr("width", lm.getConfig().selectedBoxSize)
            .attr("height", lm.getConfig().selectedBoxSize)
            .attr("fill", "none")
            .attr("stroke-width", 1)
            .attr("stroke", "blue")

        for (const it of [update, enter]) {
            it.attr("x", d.x - lm.getConfig().selectedBoxSize / 2)
            it.attr("y", d.y - lm.getConfig().selectedBoxSize / 2)
        }
    }

    /**
     * 在 Cladogram With Equal Length 模式下计算布局
     */
    function computeCladogramWithEqualLengthLayout() {

        // let cladogramScaleRadius = d3.scaleLinear().domain(dm.getDepthRange()).range(scaleRadius.range())
        // log("enter cladogram")
        // let cluster = d3.cluster().size([height * 0.9, width * 0.95]).separation(function (a, b) {
        //     return (a.parent === b.parent ? 1 : 2) / a.depth;
        // });
        //
        // cluster(root)

        if(root.leaves()[0].isComputerLeafNumber == null){
            console.log("enter CompuyterLeaf")
            root.eachAfter(function (d) {
                if(d.data.isOutGroup){
                    d.leafNumber = 0;
                }else if(!d.parent){

                }else if(d.children == undefined){
                    d.isComputerLeafNumber = true;
                    if(d.parent.leafNumber == undefined){
                        d.parent.leafNumber = 1;
                    }else{
                        d.parent.leafNumber = d.parent.leafNumber + 1;
                    }
                }else{
                    if(d.parent.leafNumber == undefined){
                        d.parent.leafNumber = d.leafNumber;
                    }else{
                        d.parent.leafNumber = d.parent.leafNumber + d.leafNumber;
                    }
                }
            })
        }

        let first = true;

        root.each(function (d) {
            //将根节点移到图像中心
            d.radius = length1;
            if(d.data.isOutGroup){
                d.x = height /2;
                d.y = width /2;
            }else if(first){
                first = false
                d.x = height /2;
                d.y = width /2;
                //默认角度为0
                d.angle = 0;
                d.currentAngle = 0;
                d.lowAngle = 0;
                d.highAngle = 360;
            }else{
                let current = d.parent.leafNumber;
                let inner = 1;
                if(d.children == undefined){

                }else{
                    inner = d.leafNumber;
                }
                let ratios = inner / current;
                let arcSize = ratios * (d.parent.highAngle - d.parent.lowAngle);
                let currentAngle = d.parent.currentAngle;
                d.angle = currentAngle + arcSize / 2;

                d.x = d.parent.x + Math.cos(d.angle * Math.PI / 180) * d.radius

                d.y = d.parent.y + Math.sin(d.angle * Math.PI / 180) * d.radius

                d.lowAngle = currentAngle;

                d.highAngle = currentAngle + arcSize;
                d.currentAngle = d.lowAngle;

                d.parent.currentAngle = currentAngle + arcSize;
            }
        })
    }



    //平分每个辐射枝条的角度，返回一个数组
    function getAngel(n,currAngel) {
        // let anglesArray = [];
        // for (let i = 1; i <= n; i++) {
        //     anglesArray.push(currAngel / n * i);
        // }
        // return anglesArray;
        return currAngel / n;
    }



    function drawLine(d){
        if(d.source==null){
            return "";
        }
        const s = d.source
        const t = d.target

        return `M${s.x},${s.y} 
         L${t.x},${t.y}`
    }

    function drawRootLine() {
        const data = [{
            source: null,
            target: root,
        }]

        let rootLineUpdate = linkG.selectAll("path#root").data(data)
        let rootLineExit = rootLineUpdate.exit()
        let rootLineEnter = rootLineUpdate.enter()

        rootLineExit.remove()
        rootLineEnter = rootLineEnter.append("path").attr("id", "root")

        for (let it of [rootLineUpdate, rootLineEnter]) {
            if (animationEnabled) {
                it = it.transition()
            }
            it.attr("d", d => `M0, 0 L${d.target.x},${d.target.y}`)
                .attr("stroke-width", lineSize)
                .attr("stroke", lineColor)
        }
    }

    /**
     * 连线大小
     * @param d
     * @returns {number}
     */
    function lineSize(d) {
        d = d.target;
        if (d.data.isHighlight) {
            return lm.getConfig().lineSize * lm.getConfig().highlightLineFactor
        } else if (d.data.custom && d.data.custom.lf) {
            return d.data.custom.lf * lm.getConfig().lineSize
        } else if (lm.getConfig().lineSize) {
            return lm.getConfig().lineSize
        } else {
            return 1
        }
    }

    function drawNodes() {
        // 过滤掉被过滤的数据
        let nodeUpdate = nodeG.selectAll("circle")
            .data(root.descendants().filter(d => !d.data.isFiltered && !d.data.isCollapse))
        let nodeExit = nodeUpdate.exit()
        let nodeEnter = nodeUpdate.enter()

        nodeExit.remove()
        nodeEnter = nodeEnter.append("circle")

        nodeEnter.on("mouseover", nodeMouseOver)
            .on("mouseout", nodeMouseOut)
            .on("click", nodeClick)

        for (let it of [nodeUpdate, nodeEnter]) {
            if (animationEnabled) {
                it = it.transition()
            }
            it.attr("fill", nodeColor)
                .attr("r", nodeSize)
                .attr("id", d => "i" + d.data.branchIndex)
                .attr("cx", d => d.x)
                .attr("cy", d => d.y)
        }
    }

    function drawMarks(){
        // 画折叠标记 =================================================================================
        const collapseNodes = root.descendants().filter(d => d.data.isCollapse)

        let u = markG.selectAll("use.mark").data(collapseNodes)
        u.exit().remove()
        let e = u.enter()

        e = e.append("use").attr("class", "mark")

        e.on("mouseover", nodeMouseOver)
            .on("mouseout", nodeMouseOut)

        for (let it of [u, e]) {
            if (animationEnabled) {
                it = it.transition()
            }
            it.attr("xlink:href", "#collapse-mark")
                .attr("id", d => "i" + d.data.branchIndex)
                .attr("x", d => d.x)
                .attr("y", d => d.y)
                .attr("fill", nodeColor)
                .attr("transform", d => `
            rotate(${d.angle}, ${d.x} ${d.y})`)
        }
    }

    function drawLines(){
        let linkUpdate = linkG.selectAll("path").data(root.links())
        let linkExit = linkUpdate.exit()
        let linkEnter = linkUpdate.enter()

        linkExit.remove()
        linkEnter = linkEnter.append("path")

        for (let it of [linkUpdate, linkEnter]) {
            if (animationEnabled) {
                it = it.transition()
            }
            it.attr("d", drawLine)
                .attr("id", d => "i" + d.target.data.branchIndex)
                .attr("stroke-width", lineSize)
                .attr("stroke", lineColor)
                .attr("stroke-dasharray", lineDash)
                .attr("class", d => d.target.data.isFiltered ? c.CSS_FILTERED_LINK : null)
        }
    }

    function drawLeafsName() {
        let update = labelG.selectAll("text.leaf").data(root.leaves().filter(d => !d.data.isFiltered))
        update.exit().remove()
        let enter = update.enter()

        enter = enter.append("text").attr("class", "leaf")

        const margin = 10

        /**
         * 起始点坐标其实就是叶子节点的坐标
         * 结束点的坐标需要根据起始点的角度和最大半径值来计算
         */
        for (const it of [update, enter]) {
            it.attr("font-size", 10)
                .attr("x", function (d) {
                    return (scaleRadius.range()[1] + margin) * Math.cos(d.angle * Math.PI / 180)
                })
                .attr("y", function (d) {
                    return (scaleRadius.range()[1] + margin) * Math.sin(d.angle * Math.PI / 180)
                })
                .attr("transform", function (d) {
                    const x = (scaleRadius.range()[1] + margin) * Math.cos(d.angle * Math.PI / 180)
                    const y = (scaleRadius.range()[1] + margin) * Math.sin(d.angle * Math.PI / 180)
                    return `rotate(${d.angle},${x},${y})`
                })
                .attr("filter", function (d) {
                    if (d.data.custom.hasOwnProperty("tbc")) {
                        return `url(#${d.data.custom.tbc})`
                    } else {
                        return null
                    }
                })
                .text(d => d.data.name)
        }
    }

    function removeLeafsName() {
        labelG.selectAll("text.leaf").remove("*")
    }

    /**
     * 绘制文字标签
     */
    function drawLabels() {
        let labelUpdate = labelG.selectAll("text").data(root.links())
        let labelExit = labelUpdate.exit()
        let labelEnter = labelUpdate.enter()

        labelExit.remove()
        labelEnter = labelEnter.append("text").attr("class", c.CSS_LABEL_TEXT)

        labelEnter.on("mouseover", labelMouseover)
            .on("mouseout", labelMouseout)

        for (let it of [labelUpdate, labelEnter]) {
            if (animationEnabled) {
                it = it.transition()
            }
            it.attr("x", labelX)
                .attr("y", labelY)
                .attr("font-size", labelSize)
                .attr("font-weight", labelColor)
                .text(labelText)
        }
    }

    /**
     * 文字标签的文字
     * @param d
     * @returns {string|*}
     */
    function labelText(d) {
        d = d.target
        switch (currentLabelType) {
            case c.STR_NAME:
                return d.data.name
            case c.STR_MUTATION:
                return d.data.attr.mutation.join("|")
        }
    }

    /**
     * 文字标签大小
     * @param d
     * @returns number
     */
    function labelSize(d) {
        d = d.target
        if (d.data.custom && d.data.custom.lf) {
            return d.data.custom.lf * lm.getConfig().labelSize;
        } else if (lm.getConfig().labelSize) {
            return lm.getConfig().labelSize
        } else {
            return 28
        }
    }

    /**
     * 文字标签颜色
     * @param d
     * @returns {string|*}
     */
    function labelColor(d) {
        d = d.target
        if (d.data.custom && d.data.custom.lc) {
            return d.data.custom.lc
        } else if (lm.getConfig().labelColor) {
            return lm.getConfig().labelColor
        } else {
            return "#000000"
        }
    }



    /**
     * 文字标签的 X 坐标
     * @param d
     * @returns {number}
     */

    function labelX(d) {
        const s = d.source
        return s.x
    }

    /**
     * 文字标签的 Y 坐标
     * @param d
     * @returns {number}
     */
    function labelY(d) {
        const s = d.source
        return s.y
    }

    /**
     * 文字标签鼠标移入事件
     * @param d
     */
    function labelMouseover(d) {
        lm.showTooltip(d.target);
    }

    /**
     * 文字标签鼠标移出事件
     * @param d
     */
    function labelMouseout(d) {
        lm.hideTooltip();
    }

    /**
     * 画 Annotation
     */
    function drawAnnotations() {
        console.log("enter annotations")
        markG.selectAll("g.anno").remove()

        const annotationNodes = root.descendants().filter(d => d.data.hasOwnProperty("annotation"))
        for (const node of annotationNodes) {
            const annotation = node.data.annotation
            const type = annotation.type
            const args = annotation.args

            switch (type) {
                case c.ANNOTATION_SIDEWARD_CLADE:
                    annotationBySidewardClade(node, args)
                    break
                case c.ANNOTATION_INTERNAL_NODE_IN_SITU:
                    annotationInternalNodeInSitu(node, args)
                    break
                case c.ANNOTATION_INTERNAL_NODE_TO_LEAF:
                    annotationInternalNodeToLeaf(node, args)
                    break
                case c.ANNOTATION_LEAF_NAME:
                    annotationLeafName(node, args)
                    break
                default:
                    break
            }
        }
    }

    function annotationLeafName(branch, args) {
        if (lm.getShowLeafsEnabled()) {
            drawLeafsName()
        }
    }

    function drawLeafsName() {
        let update = labelG.selectAll("text.leaf").data(root.leaves().filter(d => !d.data.isFiltered))
        update.exit().remove()
        let enter = update.enter()

        enter = enter.append("text").attr("class", "leaf")

        const margin = 10

        /**
         * 起始点坐标其实就是叶子节点的坐标
         * 结束点的坐标需要根据起始点的角度和最大半径值来计算
         */
        for (const it of [update, enter]) {
            it.attr("font-size", 10)
                .attr("x", function (d) {
                    return d.x
                })
                .attr("y", function (d) {
                    return d.y
                })
                .attr("transform", function (d) {
                    const x = d.x
                    const y = d.y
                    return `rotate(${d.angle},${x},${y})`
                })
                .attr("filter", function (d) {
                    if (d.data.custom.hasOwnProperty("tbc")) {
                        return `url(#${d.data.custom.tbc})`
                    } else {
                        return null
                    }
                })
                .text(d => d.data.name)
        }
    }

    /**
     * 注释 Sideward clade
     * @param branch
     * @param args
     */
    function annotationBySidewardClade(branch, args) {

        const leaves = branch.leaves()

        let d = `M${branch.x},${branch.y}`
        for(let i = 0 ; i < leaves.length ; i++){
            d = d+`L${leaves[i].x},${leaves[i].y}`;
        }
        d = d + "Z";

        const g = markG.append("g").attr("class", "anno")

        g.append("path")
            .attr("fill", "none")
            .attr("stroke-linecap", args.lineStyle)
            .attr("stroke-width", args.lineWidth)
            .attr("stroke", args.lineColor)
            .attr("d", d)
        let padding = 10;
        let textX = leaves[leaves.length/2].x>branch.x ? leaves[leaves.length/2].x + padding : leaves[leaves.length/2].x - padding;
        let textY = leaves[leaves.length/2].y>branch.y ? leaves[leaves.length/2].y + padding : leaves[leaves.length/2].y - padding;
        if (args.annoText) {
            const text = g.append("text")
                .attr("text-anchor", "middle")
                .attr("font-size", args.fontSize)
                .attr("fill", args.textColor)
                .attr("x", textX)
                .attr("y", textY)
                .text(args.annoText)

            switch (args.fontStyle) {
                case "normal":
                    break
                case "bold":
                    text.attr("font-weight", "bold")
                    break
                case "italic":
                    text.attr("font-style", "italic")
                    break
            }
        }
    }

    function getLeafsPosition(d){
        if(d.children == null){
            annotationX.push(d.x);
            annotationY.push(d.y);
        }else{
            for(let i = 0 ; i < d.children.length; i++){
                getLeafsPosition(d.children[i]);
            }
        }
    }

    /**
     * 注释 Internal node in-situ
     * @param branch
     * @param args
     */
    function annotationInternalNodeInSitu(branch, args) {

        const g = markG.append("g").attr("class", "anno")
        let shape

        switch (args.shapeStyle) {
            case "rectangle":
                shape = g.append("rect")
                    .attr("x", branch.x - args.shapeSize / 2)
                    .attr("y", branch.y - args.shapeSize / 2)
                    .attr("width", args.shapeSize)
                    .attr("height", args.shapeSize)
                break
            case "circle":
                shape = g.append("circle")
                    .attr("cx", branch.x)
                    .attr("cy", branch.y)
                    .attr("r", args.shapeSize / 2)
                break
            case "triangle":
                shape = g.append("path")
                    .attr("d", `M ${branch.x},${branch.y - args.shapeSize / 2} 
                    L ${branch.x + args.shapeSize / 2},${branch.y + args.shapeSize / 2}
                    L ${branch.x - args.shapeSize / 2},${branch.y + args.shapeSize / 2}
                    L ${branch.x},${branch.y - args.shapeSize / 2}`)
                break
            default:
                break
        }
        shape.attr("fill", args.shapeColor)

        if (args.annoText) {
            const textX = branch.x
            const textY = branch.y
            const text = g.append("text")
                .attr("text-anchor", "middle")
                .attr("font-size", args.fontSize)
                .attr("fill", args.textColor)
                .attr("x", textX)
                .attr("y", textY)
                .text(args.annoText)

            switch (args.fontStyle) {
                case "normal":
                    break
                case "bold":
                    text.attr("font-weight", "bold")
                    break
                case "italic":
                    text.attr("font-style", "italic")
                    break
            }
        }
    }

    /**
     * 注释 Internal node to leaf
     * @param branch
     * @param args
     */
    function annotationInternalNodeToLeaf(branch, args) {
        const leaves = branch.leaves()

        let d = `M${branch.x},${branch.y}`
        for(let i = 0 ; i < leaves.length ; i++){
            d = d+`L${leaves[i].x},${leaves[i].y}`;
        }
        d = d + "Z";

        const g = markG.append("g").attr("class", "anno")


        g.append("path")
            .attr("fill", args.shapeColor)
            .attr("d", d)

        let padding = 10;

        let textX = leaves[leaves.length/2].x>branch.x ? leaves[leaves.length/2].x + padding : leaves[leaves.length/2].x - padding;
        let textY = leaves[leaves.length/2].y>branch.y ? leaves[leaves.length/2].y + padding : leaves[leaves.length/2].y - padding;

        if (args.annoText) {
            const text = g.append("text")
                .attr("text-anchor", "middle")
                .attr("font-size", args.fontSize)
                .attr("fill", args.textColor)
                .attr("x", textX)
                .attr("y", textY)
                .text(args.annoText)

            switch (args.fontStyle) {
                case "normal":
                    break
                case "bold":
                    text.attr("font-weight", "bold")
                    break
                case "italic":
                    text.attr("font-style", "italic")
                    break
            }
        }
    }



    function removeBackgroundGrid() {
        backgroundGridG.selectAll("*").remove()
    }
    function removeMark() {
        markG.selectAll("*").remove()
    }
    function removeRootLine() {
        let rootLine = linkG.select("path#root")
        if (!rootLine.empty()) {
            rootLine.remove()
        }
    }
    function removeAlignToTipLine() {
        // 如果当前没开启 Align to top 则不需要移除
        if (!alignToTipEnabled) {
            return
        }
        linkG.selectAll("line.att").remove()
    }

    function removeLabels() {
        labelG.selectAll("*").remove()
    }


    function enableAnimation() {
        animationEnabled = true
    }

    function disableAnimation() {
        animationEnabled = false
    }

    /**
     * 文字标签鼠标移入事件
     * @param d
     */
    function labelMouseover(d) {
        lm.showTooltip(d.target);
    }

    /**
     * 节点鼠标移入事件
     * @param d
     */
    function nodeMouseOver(d) {
        let i = d.data.branchIndex;

        let a = d3.select("circle#i" + i);
        if (a.size() > 0) {
            let or = parseInt(a.attr("r"));
            let r = or * lm.getConfig().mouseHoverFactor
            a.attr("or", or);
            a.attr("r", r);
        }

        a = d3.select("path#i" + i);
        if (a.size() > 0) {
            let ow = parseInt(a.attr("stroke-width"));
            let w = ow * lm.getConfig().mouseHoverFactor * 2
            a.attr("ow", ow);
            a.attr("stroke-width", w);
        }

        lm.showTooltip(d);
    }

    /**
     * 节点鼠标移出事件
     * @param d
     */
    function nodeMouseOut(d) {
        let i = d.data.branchIndex;

        let a = d3.select("circle#i" + i);
        if (a.size() > 0) {
            let or = parseInt(a.attr("or"));
            a.attr("r", or);
            a.attr("or", null);
        }

        a = d3.select("path#i" + i);
        if (a.size() > 0) {
            let ow = parseInt(a.attr("ow"));
            a.attr("ow", null);
            a.attr("stroke-width", ow);
        }

        lm.hideTooltip();
    }

    /**
     * 节点点击事件
     * @param d
     */
    function nodeClick(d) {
        if (lm.getListeners().hasOwnProperty(c.EB_NODE_CLICK)) {
            lm.getListeners()[c.EB_NODE_CLICK](d)
        }
    }

    /**
     * 节点大小
     * @param d
     * @returns {number}
     */
    function nodeSize(d) {
        if (d.data.isHighlight) {
            return lm.getConfig().nodeSize * lm.getConfig().highlightNodeFactor
        } else if (d.data.custom && d.data.custom.nf) {
            return d.data.custom.nf * lm.getConfig().nodeSize
        } else if (lm.getConfig().nodeSize) {
            return lm.getConfig().nodeSize
        } else {
            return 3
        }
    }

    /**
     * 节点颜色
     * @param d
     * @returns {string|*}
     */
    function nodeColor(d) {
        if (d.data.custom && d.data.custom.nc) {
            return d.data.custom.nc
        } else if (lm.getConfig().nodeColor) {
            return lm.getConfig().nodeColor
        } else {
            return "#000000"
        }
    }

    /**
     * 连线颜色
     * @param d
     * @returns {string|*}
     */
    function lineColor(d) {
        d = d.target;
        if (d.data.custom && d.data.custom.lc) {
            return d.data.custom.lc
        } else if (lm.getConfig().lineColor) {
            return lm.getConfig().lineColor
        } else {
            return "#000000"
        }
    }


    function Date2Scale(date) {
        if(date!==null){
            return date.getTime();
        }
        else{
            return 0;
        }
    }

    function zoomed() {
        if (d3.event.transform) {

            // 该方式缺少 rotate，不采用
            // rootG.attr("transform", d3.event.transform)

            // 由于 d3.event.transform 种不包含 rotate ，所以为了避免丢失 rotate 信息，此处封装了一下 Transform
            new TransformHelper(rootG)
                .setScale(d3.event.transform.k, d3.event.transform.k)
                .setTranslate(d3.event.transform.x, d3.event.transform.y)
                .apply()

            // 回调
            if (lm.getListeners().hasOwnProperty(c.EB_ZOOM)) {
                lm.getListeners()[c.EB_ZOOM](scales.zoom.invert(d3.event.transform.k))
            }
        }
    }

    /**
     * 连线是否虚线
     * @param d
     * @returns {string|*}
     */
    function lineDash(d) {
        d = d.target
        if (d.data.custom && d.data.custom.ls) {
            return d.data.custom.ls
        } else {
            return null
        }
    }
}