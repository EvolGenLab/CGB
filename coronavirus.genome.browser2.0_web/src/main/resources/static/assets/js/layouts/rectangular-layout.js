/**
 * 直角矩形布局
 *
 * @author Yang Xiao
 * @param lm_ 布局管理器
 * @param dm_ 数据管理器
 * @constructor
 */
function RectangularLayout(lm_, dm_) {
    'use strict';

    let instance = this,                                            // 布局本身的实例，在一些没有 this 指针的函数中可以使用 instance
        lm = lm_,                                                   // 布局管理器
        dm = dm_,                                                   // 数据管理器
        cf = lm.getCommonDrawFunctions(),                           // 一些公共函数
        groups = lm.getGroups(),                                    // SVG Groups
        rootLength = 10,                                            // 根节点长度
        curvature = 0,                                              // 圆角程度
        sw = {                                                      // 开关
            root: true,                                             // 根节点是否显示
            outGroup: true,                                         // 外群是否显示
            alignToTip: false,                                      // Align to tip 是否开启
        },
        currentMode = c.MODE_PHYLOGRAM,                             // 当前的模式
        axisXHeight = 20,                                           // 刻度尺高度
        axisXMarginToTree = 8,                                      // 刻度尺与树的距离
        padding = 0.05,                                             // 整体内边距
        rotateAngle = 0,                                            // 布局的旋转角度
        outGroupHigh = 20,                                          // 外群占用高度（像素）
        layoutCalcFunctions = {                                     // 一些计算布局的方法
            [c.MODE_PHYLOGRAM]: calcPhylogramLayout,
            [c.MODE_CLADOGRAM_ALIGN_TO_TIP]: calcCladogramAlignToTipLayout,
            [c.MODE_CLADOGRAM_EQUAL_LENGTH]: calcCladogramWithEqualLengthLayout,
        }

    Object.assign(this, {
        name: c.LAYOUT_RECTANGULAR
    })

    /**
     * 切换到该布局时，会调用该方法
     * @private
     */
    this._onResume = function () {

        // 为了恢复之前设置的角度和是否显示外群，这里需要将之前的参数重新设置一下，否则这两块可能仍然还是其他布局的参数
        dm.getCurrentTree().setUseOutgroupTree(sw.outGroup)
        Utils.transformHelper(groups.root)
            .setRotate(rotateAngle, [lm.getScreenCenter().x, lm.getScreenCenter().y])
            .apply()

        this.refresh()
    }

    /**
     * 切换其他布局时，会调用该方法
     * @private
     */
    this._onPause = function () {
    }

    /**
     * 刷新布局
     */
    this.refresh = function () {
        draw()
    }

    /***
     *
     ***/
    this.searchFilterAndDraw = function (fdata) {

        //set all draw line to grey

        /*groups.node.selectAll("circle").attr("fill", function(d,i){
                let did = d.data.id;

                let found =0 ;
                for(var i=0;i<fdata.length;i++){
                    var sdata = fdata[i];
                    console.log("sdata.data.id "+sdata.data.id+" "+did)
                    if(sdata.data.id == did){
                        console.log("found="+did);
                        found=1;
                        break;
                    }
                }
                if(found == 1 ){
                   console.log(d.data.id) ;
                    return "#CC0000";
                }else{
                    return "#FFFFFF";
                }
        })

        groups.node.selectAll("circle").style("visibility", function(d,i){
                let did = d.data.id;
                //console.log(d);
                let found =0 ;
                for(var i=0;i<fdata.length;i++){
                    var sdata = fdata[i];
                    if(sdata.data.id == did){
                        found=1;
                        break;
                    }
                }
                if(found == 1 ){
                    console.log(d.data.id) ;
                    return "visible"
                }else{
                    return "hidden";
                }
        })*/


        groups.node.selectAll("circle").style("visibility", "hidden");
        //groups.node.selectAll("circle").attr("style","visibility:hidden");
        if (fdata != null) {
            var addSvg = [];
            for (var i = 0; i < fdata.length; i++) {
                var sdata = fdata[i];
                console.log("c sdata.data.id" + sdata.data.id)
                //if($("circle #"+sdata.data.id).length > 0 ){
                if ($("node-g #" + sdata.data.id).length > 0) {
                    console.log("node" + groups.node.select("#" + sdata.data.id));
                    groups.node.select("#" + sdata.data.id).attr("style", "visibility:visible");
                    //groups.node.select("#"+sdata.data.id).style("visibility","visible");
                } else {
                    console.log("not show" + sdata.data.id);
                    addSvg.push(sdata);
                    let acircle_enter = groups.node.append("circle")
                    acircle_enter.attr("id", sdata.data.id);

                    let acircel_bind = groups.node.select("#" + sdata.data.id);
                    acircel_bind.datum(sdata);
                    //let acircle = groups.node.append("circle");
                    // 	log(sdata.data.attr.accessionNumber);

                    acircel_bind.on("mouseover", function (d, i) {
                        lm.showTooltip(d);
                    })
                        .on("mouseout", function (d, i) {
                            lm.hideTooltip(true);
                        });

                    acircel_bind.attr("fill", function (d, i) {
                        return "#FF0000";

                    })
                        .attr("r", function (d, i) {
                            return lm.nodeSize(d);
                        })
                        .attr("id", function (d, i) {
                            return d.data.id;
                        })
                        .attr("cx", function (d, i) {
                            console.log("d.x" + d.x);
                            return d.x;
                        })
                        .attr("cy", function (d, i) {
                            console.log("d.y" + d.y);
                            return d.y
                        }).attr("style", "visibility:visible")

                }

            }

            if (addSvg.length > 0) {
                dm.setClearSVGData(addSvg);
            }
        }

        //show searched nodes to puplr
        groups.link.selectAll("path").attr("stroke", "#C0C0C088");

    }

    /**
     * Phylogram 模式下，开启 Align to tip
     */
    this.enableAlignToTip = function () {
        if (currentMode !== c.MODE_PHYLOGRAM) {
            console.log(`该功能只能在 Phylogram 模式下使用，当前模式：${currentMode}`)
            return
        }

        sw.alignToTip = true
        if (isShowLeafs()) drawLeafsName()
        wrapDrawAlignToTipP()
    }

    this.resetFilterSearch = function (cnode) {

        //groups.node.selectAll("circle").style("visibility","visible");
        groups.node.selectAll("circle").attr("style", "visibility:visible");
        groups.node.selectAll("circle").attr("fill", function (d, i) {
            return lm.nodeColor(d);
        })
        if (dm.getClearSVGData() != null) {
            for (var i = 0; i < dm.getClearSVGData().length; i++) {
                var sdata = dm.getClearSVGData()[i];
                // console.log(sdata.data.id);
                groups.node.select("#" + sdata.data.id).remove();
            }
            dm.setClearSVGData([]);
        }

        groups.link.selectAll("path").attr("stroke", function (d, i) {
            //	log("line color "+lm.lineColor(d));
            return lm.lineColor(d)
        });


    }

    /**
     * 当改变了配色方案后，不需要重新画整个布局，
     * 只是更改节点 和 线的颜色
     */
    this.reAssignColorDraw = function () {

        //reassign node
        groups.node.selectAll("circle").attr("fill", function (d, i) {
            console.log("color=====  " + lm.nodeColor(d));
            return lm.nodeColor(d)

        });


        //reassign links
        groups.link.selectAll("path").attr("stroke", function (d, i) {
            //	log("line color "+lm.lineColor(d));
            return lm.lineColor(d)
        });
    }


    /**
     * Phylogram 模式下，关闭 Align to tip
     */
    this.disableAlignToTip = function () {
        sw.alignToTip = false
        wrapDrawAlignToTipP()
        if (isShowLeafs()) drawLeafsName()
    }

    /**
     * 显示根节点
     */
    this.showRoot = function () {
        sw.root = true
        cf.drawRootLineP(rootLinePathGenerate)
    }

    /**
     * 不显示根节点
     */
    this.hideRoot = function () {
        sw.root = false
        cf.removeRootLineP()
    }

    /**
     * 显示外群
     */
    this.showOutGroup = function () {
        if (!dm.getCurrentTree().isThereAnOutgroup()) {
            console.log("树中并不包含外群分支，所以无法显示外群分支")
            return false
        }
        sw.outGroup = true
        dm.getCurrentTree().setUseOutgroupTree(sw.outGroup)
        draw()
        return true
    }

    /**
     * 隐藏外群
     */
    this.hideOutGroup = function () {
        if (!dm.getCurrentTree().isThereAnOutgroup()) {
            console.log("树中并不包含外群分支，所以无法隐藏外群分支")
            return false
        }
        if (!sw.outGroup) {
            console.log("当前并未显示外群，所以无需隐藏")
            return false
        }
        sw.outGroup = false
        dm.getCurrentTree().setUseOutgroupTree(sw.outGroup)
        draw()
        return true
    }

    /**
     * 显示根节点时，设置根节点的长度
     * @param length
     */
    this.setRootLength = function (length) {
        if (sw.root) {
            rootLength = length
            sw.root ? cf.drawRootLineP(rootLinePathGenerate) : cf.removeRootLineP()
        }
    }

    this.setCurvature = function (num) {
        curvature = +num / 100
        cf.drawLinesP(rectangularLine)
        cf.drawSelectedMask()
    }

    this.highlightLineage = function (cgbids) {

    }

    /**
     * 设置进化树 旋转角度
     * @param val
     */
    this.setRotate = function (val) {
        rotateAngle = val
        Utils.transformHelper(groups.root).setRotate(val, [lm.getScreenCenter().x, lm.getScreenCenter().y]).apply()
    }

    /**
     * 切换到 Cladogram align to tip 模式
     */
    this.switch2CladogramAlignToTipMode = function () {
        const modeName = c.MODE_CLADOGRAM_ALIGN_TO_TIP
        const lastModeName = currentMode
        switch (lastModeName) {
            case modeName:
                return
            default:
                break
        }
        currentMode = modeName
        draw()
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
        draw()
    }

    /**
     * 切换到 Cladogram with eEqual length 模式
     */
    this.switch2EqualLengthMode = function () {
        const modeName = c.MODE_CLADOGRAM_EQUAL_LENGTH
        const lastModeName = currentMode
        switch (lastModeName) {
            case modeName:
                return
            default:
                break
        }
        currentMode = modeName
        draw()
    }

    // -------------------------------------------------------------------------------------------------------------

    function draw() {
        cgb.contr.setDataLoadingHint("Drawing...")
        cgb.event.emit(c.EB_DRAWING)
        wait(100).then(() => {
            new Promise(resolve => {
                realDraw()
                resolve()
            }).then(() => {
                cgb.event.emit(c.EB_DRAWING_DONE)
                cgb.contr.setDataLoadingHint("Done", c.DATA_LOADING_DONE)
            })
        })
    }

    function realDraw() {

        // 画背景
        if (currentMode === c.MODE_PHYLOGRAM) drawBackgroundGrid()
        else removeBackgroundGrid()

        // 对节点布局，生成 x、y、angle、radius 等等
        layoutCalcFunctions[currentMode]()

        // let root = currentTree()
        // console.log(root.leaves()[0].data)
        // Utils.crowdFilter(root)

        // 将绘制过程拆分成异步，同时执行
        // console.time("[耗时]画矩形布局")

        Promise.all([
            cf.drawNodesP(),
            cf.drawMarksP(),
            cf.drawLinesP(rectangularLine),
            Utils.functionToPromise(drawAnnotations),
            sw.root ? cf.drawRootLineP(rootLinePathGenerate) : cf.removeRootLineP(),
            wrapDrawAlignToTipP(),
            cf.handleLabelsP(),

            Utils.functionToPromise(() => {
                isShowLeafs() ? drawLeafsName() : removeLeafsName()
            })
        ]).then(() => {
            // console.timeEnd("[耗时]画矩形布局")
            lm.bindContentMenu()
            cf.drawSelectedMask()
            cf.drawLineageMask()
        })
    }

    function wrapDrawAlignToTipP() {
        let scale = currentScale()

        return sw.alignToTip
            ? cf.drawAlignToTipLinesP(scale.range()[1], d => d.y)
            : cf.removeAlignToTipLinesP()
    }

    function drawBackgroundGrid() {
        let scale = currentScale()
        let tickFormat;
        let tickValues;
        let ticksCount = 5;

        switch (lm.getCurrentScaleType()) {
            case c.SCALE_COLLECTION_DATE:
                // 计算刻度间隔（此处不适用d3自动计算的结果）
                let domainStartTs = scale.domain()[0].getTime()
                let domainEndTs = scale.domain()[1].getTime()
                let step = (domainEndTs - domainStartTs) / ticksCount
                tickValues = []
                for (let i = 0; i < ticksCount; i++) {
                    tickValues.push(new Date(Math.floor(domainStartTs + i * step)))
                }
                tickValues.push(scale.domain()[1])
                tickFormat = d3.timeFormat(c.DATA_FORMATTER)
                break
            default:
                tickValues = scale.ticks(ticksCount)
                tickFormat = d => d
                break
        }

        let axisX = d3.axisBottom(scale).tickSizeOuter(0)
            .tickValues(tickValues).tickFormat(tickFormat)

        let axisG = groups.backgroundGrid.select("g.axis-x")
        if (axisG.empty()) {
            axisG = groups.backgroundGrid.append("g").attr("class", "axis-x")
        }

        let axisYPosition = lm.getConfig().height * (1 - padding / 2) - axisXHeight + axisXMarginToTree

        axisG.attr('transform', `translate(0,${axisYPosition})`)
        axisG.call(axisX)
        // 将第一个刻度对齐到刻度尺的开始位置
        groups.backgroundGrid.select(".tick").attr("text-anchor", "start")
        groups.backgroundGrid.select("g.tick:last-child").attr("text-anchor", "end")

        // 画竖线
        // let ticks = scale.ticks()
        let update = groups.backgroundGrid.selectAll("line.tip-line").data(tickValues)
        let enter = update.enter().append("line").attr("class", "tip-line")
        update.exit().remove()

        for (let it of [update, enter]) {
            it.attr("x1", d => scale(d))
                .attr("y1", lm.getConfig().height * padding / 2)
                .attr("x2", d => scale(d))
                .attr("y2", axisYPosition)
                .attr("fill", "transparent")
                .attr("stroke-width", 1)
                .attr("stroke", "#DDDDDD")
                .attr("stroke-opacity", .5)
        }
    }

    function drawLeafsName() {
        let root = currentTree()
        let update = groups.label.selectAll("text.leaf").data(root.leaves().filter(d => !d.data.isFiltered))
        update.exit().remove()
        let enter = update.enter()

        enter = enter.append("text").attr("class", "leaf")

        const margin = 10
        let scale = currentScale()

        /**
         * 起始点坐标其实就是叶子节点的坐标
         * 结束点的坐标需要根据起始点的角度和最大半径值来计算
         */
        for (const it of [update, enter]) {
            it.attr("font-size", 10)
                .attr("x", function (d) {
                    switch (currentMode) {
                        case c.MODE_PHYLOGRAM:
                            return sw.alignToTip ? scale.range()[1] + margin : d.x
                        default:
                            return d.x
                    }
                })
                .attr("y", d => d.y)
                .attr("dominant-baseline", "middle")
                .attr("dx", "8")
                .attr("filter", function (d) {
                    if (d.data.custom.hasOwnProperty("tbc")) {
                        return `url(#${d.data.custom.tbc})`
                    } else {
                        return null
                    }
                })
                .attr("transform", null)
                .text(d => d.data.name)
        }
    }

    function rootLinePathGenerate(relation) {
        return `M${relation.target.x - rootLength}, ${relation.target.y} L${relation.target.x},${relation.target.y}`
    }

    /**
     * 画 Annotation
     */
    function drawAnnotations() {
        let root = currentTree()
        groups.mark.selectAll("g.anno").remove()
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
        if (isShowLeafs()) {
            drawLeafsName()
        }
    }

    function isShowLeafs() {
        return dm.getCurrentTree().getIsLeafsLoaded()
    }

    /**
     * 注释 Internal node to leaf
     * @param branch
     * @param args
     */
    function annotationInternalNodeToLeaf(branch, args) {

        const scale = currentScale()

        const leaves = branch.leaves()
        const startNode = leaves[0]
        const endNode = leaves[leaves.length - 1]
        const startY = startNode.y
        const endY = endNode.y

        const startX = branch.x
        const endX = scale.range()[1]

        const d = `M${startX},${startY}
        L${endX},${startY}
        L${endX},${endY}
        L${startX},${endY}
        `

        const g = groups.mark.append("g").attr("class", "anno").attr("pointer-events", "none")

        g.append("path")
            .attr("fill", args.shapeColor)
            .attr("d", d)

        if (args.annoText) {
            // 往外围偏移 10 个像素
            const padding = 10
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
     * 注释 Internal node in-situ
     * @param branch
     * @param args
     */
    function annotationInternalNodeInSitu(branch, args) {

        const g = groups.mark.append("g").attr("class", "anno").attr("pointer-events", "none")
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
     * 注释 Sideward clade
     * @param branch
     * @param args
     */
    function annotationBySidewardClade(branch, args) {
        const scale = currentScale()

        const ySet = branch.leaves().map(d => d.y)
        const startY = d3.min(ySet)
        const endY = d3.max(ySet)

        const x = scale.range()[1]

        const d = `M${x},${startY} L${x},${endY}`

        const g = groups.mark.append("g").attr("class", "anno").attr("pointer-events", "none")

        g.append("path")
            .attr("fill", "none")
            .attr("stroke-linecap", args.lineStyle)
            .attr("stroke-width", args.lineWidth)
            .attr("stroke", args.lineColor)
            .attr("d", d)

        if (args.annoText) {
            // 往外围偏移 10 个像素
            const padding = 10
            const textX = x + padding
            const textY = (startY + endY) / 2
            const text = g.append("text")
                .attr("text-anchor", "middle")
                .attr("transform", function () {
                    if (args.textStyle === "auto") {
                        return `rotate(90,${textX},${textY})`
                    }
                    return args.textStyle === "h" ? null : `rotate(90,${textX},${textY})`
                })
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
        groups.backgroundGrid.selectAll("*").remove()
    }

    function removeLeafsName() {
        groups.label.selectAll("text.leaf").remove("*")
    }

    function currentScale() {
        let scale = lm.getCurrentScale().copy()
        scale.range([scale.range()[0] * padding / 2, scale.range()[1] * (1 - padding / 2)])
        return scale
    }

    function currentTree() {
        return dm.getCurrentTree().getTreeData()
    }

    function calcPhylogramLayout() {
        const outGroupHighNow = dm.getCurrentTree().isThereAnOutgroup() ? outGroupHigh : 0
        const scale = currentScale()
        const root = currentTree()
        const paddingTop = lm.getConfig().height * padding / 2
        let treeHigh = lm.getConfig().height * (1 - padding) - axisXHeight
        const pixPerSize = (treeHigh - outGroupHighNow) / root.data.attr.size
        const outGroupSize = outGroupHighNow / pixPerSize

        function recursionCalcVisualizeSize(node) {
            if (!node.children) {
                node.data.attr.visualizeSize = 1
                return 1
            }
            let cumulate = 0;
            for (const child of node.children) {
                cumulate += recursionCalcVisualizeSize(child)
            }
            node.data.attr.visualizeSize = cumulate
            return cumulate
        }

        function calcPhylogramX(node) {
            if (!node.parent) {
                // 如果是根节点，设置一个默认值
                node.x = scale.range()[0]
            } else if (node.data.isOutGroup) {
                // 如果是外群，设置一个默认值
                node.x = scale.range()[1]
            } else {
                // 普通节点，直接计算半径
                switch (lm.getCurrentScaleType()) {
                    case c.SCALE_COLLECTION_DATE:
                        node.x = scale(node.data.attr.collectionDate)
                        break
                    case c.SCALE_DIVERGENCE:
                        node.x = node.data.attr.divergence === 0 ? scale.range()[0] : scale(node.data.attr.divergence)
                        break
                    case c.SCALE_MUTATION:
                        node.x = node.data.attr.mutationSizeSum === 0 ? scale.range()[0] : scale(node.data.attr.mutationSizeSum)
                        break
                    default:
                        throw new Error(`不支持当前的比例尺模式：${lm.getCurrentScaleType()}`)
                }
            }
        }

        /**
         * 获取节点下面 (真实树|抽样树) 叶节点数量
         * @param node
         * @returns {number|*}
         */
        function getLeafChildSize(node) {
            let nodeSize = node.data.attr.size
            let nodeVisualizeSize = node.data.attr.visualizeSize
            if (node.children) {
                for (const child of node.children) {
                    if (child.children) {
                        nodeSize -= child.data.attr.size
                        nodeVisualizeSize -= child.data.attr.visualizeSize
                    }
                }
            }
            return [nodeSize, nodeVisualizeSize]
        }

        function getCladeUpBound(node) {
            if (!node.children){
                return node.y
            }
            return getCladeUpBound(node.children[0])
        }

        function recursionCalcXY(node, leafSizeWalked) {
            calcPhylogramX(node)
            node.x = Utils.fixPixel(node.x)
            if (!node.children) {
                node.y = Utils.fixPixel(paddingTop + leafSizeWalked * pixPerSize)
                return
            }
            let visualizedLeafChildSize = 1
            let leafChildSize = 1
            let nextRealGap = 1
            if (!node.data.isOutGroup) {
                let v = getLeafChildSize(node)
                leafChildSize = v[0]
                visualizedLeafChildSize = v[1]
            }
            if (visualizedLeafChildSize !== 0 && leafChildSize !== 0){
                nextRealGap = leafChildSize / visualizedLeafChildSize
            }
            for (const child of node.children) {
                recursionCalcXY(child, leafSizeWalked)
                if (!child.children) {
                    leafSizeWalked += child.data.isOutGroup ? outGroupSize : nextRealGap
                }else{
                    leafSizeWalked += (child.data.attr.size || 1)
                }
            }
            node.y = Utils.fixPixel((node.children[node.children.length - 1].y + node.children[0].y) / 2)
            // 修复因为抽样导致一叉树失真的问题
            if (node.children.length === 1 && node.data.attr.numOfChildren !== 1) {
                node.cladeUpBound = getCladeUpBound(node.children[0])
                node.y -= Utils.fixPixel((node.children[0].y - node.cladeUpBound) / 2)
            }
        }

        recursionCalcVisualizeSize(root)
        recursionCalcXY(root, 0)
    }

    /**
     * @deprecated
     */
    function calcPhylogramLayout_deprecated() {
        let scale = currentScale()
        let cluster = d3.cluster()
            .size([
                lm.getConfig().height * (1 - padding) - axisXHeight,
                scale.range()[1] - scale.range()[0]
            ])
            .separation(lm.basicSeparation)

        let root = currentTree()
        cluster(root)

        root.each(function (d) {
            [d.x, d.y] = [d.y, d.x]

            if (!d.parent) {
                // 如果是根节点，设置一个默认值
                d.x = scale.range()[0]
            } else if (d.data.isOutGroup) {
                // 如果是外群，设置一个默认值
                d.x = scale.range()[1]
            } else {
                // 普通节点，直接计算半径
                switch (lm.getCurrentScaleType()) {
                    case c.SCALE_COLLECTION_DATE:
                        d.x = scale(d.data.attr.collectionDate)
                        break
                    case c.SCALE_DIVERGENCE:
                        d.x = d.data.attr.divergence === 0 ? scale.range()[0] : scale(d.data.attr.divergence)
                        break
                    case c.SCALE_MUTATION:
                        d.x = d.data.attr.mutationSizeSum === 0 ? scale.range()[0] : scale(d.data.attr.mutationSizeSum)
                        break
                    default:
                        throw new Error(`不支持当前的比例尺模式：${lm.getCurrentScaleType()}`)
                }
            }
            d.y += lm.getConfig().height * padding / 2
        })
    }

    /**
     * @deprecated
     * 该算法暂未修复 gap 问题
     */
    function calcCladogramAlignToTipLayout() {
        let scale = currentScale()
        let cluster = d3.cluster()
            .size([
                lm.getConfig().height * (1 - padding),
                scale.range()[1] - scale.range()[0]
            ]).separation(lm.basicSeparation)

        let root = currentTree()
        cluster(root)

        root.each(function (d) {
            [d.x, d.y] = [d.y, d.x]

            if (!d.parent) {
                // 如果是根节点，设置一个默认值
                d.x = scale.range()[0]
            } else if (!d.hasOwnProperty("children")) {
                d.x = scale.range()[1]
            } else {
                d.x += scale.range()[0]
            }
        })

        const paddingTop = lm.getConfig().height * padding / 2
        const outGroupHighNow = dm.getCurrentTree().isThereAnOutgroup() ? outGroupHigh : 0
        let treeHigh = lm.getConfig().height * (1 - padding)
        const pixPerSize = (treeHigh - outGroupHighNow) / root.data.attr.size
        const outGroupSize = outGroupHighNow / pixPerSize

        function recursionCalcXY(node, leafSizeWalked) {
            if (!node.children) {
                node.y = paddingTop + leafSizeWalked * pixPerSize
                return
            }
            for (const child of node.children) {
                recursionCalcXY(child, leafSizeWalked)
                leafSizeWalked += child.data.isOutGroup ? outGroupSize : (child.data.attr.size || 1)
            }
            node.y = (node.children[node.children.length - 1].y + node.children[0].y) / 2

            node.x = parseFloat(node.x.toFixed(0))
            node.y = parseFloat(node.y.toFixed(0))
        }

        recursionCalcXY(root, 0)
    }

    /**
     * @deprecated
     */
    function calcCladogramAlignToTipLayout_deprecated() {
        let scale = currentScale()
        let cluster = d3.cluster()
            .size([
                lm.getConfig().height * (1 - padding),
                scale.range()[1] - scale.range()[0]
            ]).separation(lm.basicSeparation)

        let root = currentTree()
        cluster(root)

        root.each(function (d) {
            [d.x, d.y] = [d.y, d.x]

            if (!d.parent) {
                // 如果是根节点，设置一个默认值
                d.x = scale.range()[0]
            } else if (!d.hasOwnProperty("children")) {
                d.x = scale.range()[1]
            } else {
                d.x += scale.range()[0]
            }
            d.y += lm.getConfig().height * padding / 2
        })
    }

    /**
     * @deprecated
     * 该算法暂未修复 gap 问题
     */
    function calcCladogramWithEqualLengthLayout() {
        let scale = currentScale()
        let cluster = d3.tree()
            .size([lm.getConfig().height * (1 - padding),
                scale.range()[1] - scale.range()[0]])
            .separation(lm.basicSeparation)

        let root = currentTree()
        cluster(root)

        root.each(function (d) {
            [d.x, d.y] = [d.y, d.x]
            if (!d.parent) {
                // 如果是根节点，设置一个默认值
                d.x = scale.range()[0]
            } else {
                d.x += scale.range()[0]
            }
        })

        const paddingTop = lm.getConfig().height * padding / 2
        const outGroupHighNow = dm.getCurrentTree().isThereAnOutgroup() ? outGroupHigh : 0
        let treeHigh = lm.getConfig().height * (1 - padding)
        const pixPerSize = (treeHigh - outGroupHighNow) / root.data.attr.size
        const outGroupSize = outGroupHighNow / pixPerSize

        function recursionCalcXY(node, leafSizeWalked) {
            if (!node.children) {
                node.y = paddingTop + leafSizeWalked * pixPerSize
                return
            }
            for (const child of node.children) {
                recursionCalcXY(child, leafSizeWalked)
                leafSizeWalked += child.data.isOutGroup ? outGroupSize : (child.data.attr.size || 1)
            }
            node.y = (node.children[node.children.length - 1].y + node.children[0].y) / 2

            node.x = parseFloat(node.x.toFixed(0))
            node.y = parseFloat(node.y.toFixed(0))
        }

        recursionCalcXY(root, 0)
    }

    /**
     * @deprecated
     */
    function calcCladogramWithEqualLengthLayout_deprecated() {
        let scale = currentScale()
        let cluster = d3.tree()
            .size([lm.getConfig().height * (1 - padding),
                scale.range()[1] - scale.range()[0]])
            .separation(lm.basicSeparation)

        let root = currentTree()
        cluster(root)

        root.each(function (d) {
            [d.x, d.y] = [d.y, d.x]
            if (!d.parent) {
                // 如果是根节点，设置一个默认值
                d.x = scale.range()[0]
            } else {
                d.x += scale.range()[0]
            }
            d.y += lm.getConfig().height * padding / 2
        })
    }

    function rectangularLine(d) {
        let x = d.source.x
        if (d.target.data.isOutGroup) {
            x -= sw.root ? rootLength : 0
        }

        if (d.target.data.isOutGroup || curvature === 0) {
            return `M${x},${d.source.y} L${x},${d.target.y} L${d.target.x},${d.target.y}`
        }

        const point = [d.source.x, d.target.y]

        // 此处 .5 系数防止曲线过于平直
        point[1] -= curvature * (d.target.y - d.source.y) * .5

        const path = d3.path()
        path.moveTo(x, d.source.y)
        path.quadraticCurveTo(point[0], point[1], d.target.x, d.target.y)
        return path.toString()
    }
}