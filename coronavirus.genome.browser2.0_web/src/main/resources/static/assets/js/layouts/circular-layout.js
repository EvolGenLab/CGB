/**
 * 圆形布局
 *
 * @author Yang Xiao
 * @param lm_ 布局管理器
 * @param dm_ 数据管理器
 * @constructor
 */
function CircularLayout(lm_, dm_) {
    'use strict';

    let instance = this,
        lm = lm_,
        dm = dm_,
        cf = lm.getCommonDrawFunctions(),                                   // 一些公共函数
        groups = lm.getGroups(),                                            // 一些 SVG Groups
        startDegree = 0,                                                    // 起始角度
        extentDegree = 360,                                                 // 总角度
        rootLength = 10,                                                    // 根节点长度
        scaleRadius = null,                                                 // 半径比例尺
        currentMode = c.MODE_PHYLOGRAM,                                     // 当前的模式
        sw = {
            root: true,                                                     // 根节点是否显示
            outGroup: true,                                                 // 外群是否显示
            alignToTip: false,                                              // Align to tip 是否开启
        },
        rotateAngle = 0,                                                    // 布局的旋转角度
        minRadius = 20,                                                     // 最小半径
        rootMarginToChildren = 10,                                          // 由于根节点没有采集时间、没有mutation，没办法用比例尺确定其位置，所以直接写死根节点与其子节点的间隔，这个值必须要小于 minRadius
        backgroundTicks = 4,                                                // 背景要画几个圆圈圈，实际可能会大于这个值或者小于这个值
        layoutCalcFunctions = {
            [c.MODE_PHYLOGRAM]: calcPhylogramLayout,
            [c.MODE_CLADOGRAM_ALIGN_TO_TIP]: calcCladogramAlignToTipLayout,
            [c.MODE_CLADOGRAM_EQUAL_LENGTH]: calcCladogramWithEqualLengthLayout,
            [c.MODE_INNER_CLADOGRAM]: calcInnerCladogramLayout,
        }

    Object.assign(this, {
        name: c.LAYOUT_CIRCULAR
    })

    /**
     * 切换到该布局时，会调用该方法
     * @private
     */
    this._onResume = function () {
        // 当重新切换到该布局时，先移除其他布局可能产生的背景网格和标记
        removeBackgroundGrid()
        removeMark()

        dm.getCurrentTree().setUseOutgroupTree(sw.outGroup)
        Utils.transformHelper(groups.root).setRotate(rotateAngle, [lm.getScreenCenter().x, lm.getScreenCenter().y]).apply()

        this.refresh()
    }

    /**
     * 切换其他布局时，会调用该方法
     * @private
     */
    this._onPause = function () {
        removeBackgroundGrid()
        removeMark()
    }

    /**
     * 刷新布局
     */
    this.refresh = function () {
        draw()
    }

    this.searchFilterAndDraw = function (fdata) {

        //set all draw line to grey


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
     * 设置进化树 旋转角度
     * @param val
     */
    this.setRotate = function (val) {
        rotateAngle = val
        Utils.transformHelper(groups.root).setRotate(val, [lm.getScreenCenter().x, lm.getScreenCenter().y]).apply()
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
     * Phylogram 模式下，开启 Align to tip
     */
    this.enableAlignToTip = function () {
        if (currentMode !== c.MODE_PHYLOGRAM) {
            console.log(`该功能只能在 Phylogram 模式下使用，当前模式：${currentMode}`)
            return
        }
        sw.alignToTip = true
        wrapDrawAlignToTipP()
    }

    /**
     * Phylogram 模式下，关闭 Align to tip
     */
    this.disableAlignToTip = function () {
        sw.alignToTip = false
        wrapDrawAlignToTipP()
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

    /**
     * 切换到 Inner cladogram 模式
     */
    this.switch2InnerCladogramMode = function () {
        const modeName = c.MODE_INNER_CLADOGRAM
        const lastModeName = currentMode
        if (lastModeName === modeName) {
            return
        }
        currentMode = modeName
        draw()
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
     * 显示根节点时，设置根节点的长度
     * @param length
     */
    this.setRootLength = function (length) {
        if (sw.root) {
            rootLength = length
            draw()
        } else {
            console.log("当前并未展示根节点，所以不能设置根节点长度")
        }
    }

    /**
     * 设置进化树起始角度
     * @param val 0 ~ 360
     */
    this.setStartDegree = function (val) {
        startDegree = val
        draw()
    }

    /**
     * 设置进化树总角度
     * @param val 0 ~ 360
     */
    this.setExtentDegree = function (val) {
        if (val < 0 || val > 360) {
            throw new Error(`Extent Degree 必须 >= 0 and <= 360，错误值：${val}`)
        }
        extentDegree = val
        draw()
    }

    // -------------------------------------------------------------------------------------------------------------

    /**
     * 在 Phylogram 模式下计算布局
     */
    function calcPhylogramLayout() {
        let scale = currentScale(),
            screenCenter = lm.getScreenCenter(),
            root = currentTree()

        // size([degree, radius])
        // degree 角度范围
        // radius 半径范围
        // 100 这个 100 其实无所谓，用不上，后面会用 scaleRadius 覆盖掉
        let cluster = d3.cluster()
            .size([extentDegree, 100])
            .separation(lm.basicSeparation)

        cluster(root)

        root.each(function (d) {
            if (!d.parent) {
                // 如果是根节点，设置一个默认值
                d.radius = scale.range()[0] - rootMarginToChildren
            } else if (d.data.isOutGroup) {
                // 如果是外群，设置一个默认值
                d.radius = scale.range()[1]
            } else {
                // 普通节点，直接计算半径
                switch (lm.getCurrentScaleType()) {
                    case c.SCALE_COLLECTION_DATE:
                        d.radius = scale(d.data.attr.collectionDate)
                        break
                    case c.SCALE_DIVERGENCE:
                        d.radius = scale(d.data.attr.divergenceSum)
                        break
                    case c.SCALE_MUTATION:
                        d.radius = scale(d.data.attr.mutationSizeSum)
                        break
                    default:
                        throw new Error(`不支持当前的比例尺模式：${lm.getCurrentScaleType()}`)
                }
            }
            // 角度（默认 0 度的时候是 15:00 钟方向）
            d.angle = d.x
            // 此处将角度加上 startDegree
            d.angle += startDegree
            // 根据角度和半径计算出该节点的坐标
            d.y = Math.sin(d.angle * (Math.PI / 180)) * d.radius
            d.x = Math.cos(d.angle * (Math.PI / 180)) * d.radius

            // 移动到屏幕中间
            d.x += screenCenter.x
            d.y += screenCenter.y
        })
    }

    /**
     * 在 Cladogram Align To Tip 模式下计算布局
     */
    function calcCladogramAlignToTipLayout() {
        let scale = currentScale(),
            screenCenter = lm.getScreenCenter(),
            root = currentTree()

        let cladogramScaleRadius = d3.scaleLinear()
            .domain(dm.getCurrentTree().getTreeStat().depthRange)
            .range(scale.range())

        let cluster = d3.cluster()
            .size([extentDegree, 100])
            .separation(lm.basicSeparation)
        cluster(root)

        root.each(function (d) {
            // 半径
            if (d.hasOwnProperty("children")) {
                // 如果是内节点，则该在哪就在哪
                d.radius = cladogramScaleRadius(d.depth)
            } else {
                // 如果是叶子节点，则直接将半径定义到最大
                d.radius = cladogramScaleRadius.range()[1]
            }

            // 角度（默认 0 度的时候是 15:00 钟方向）
            d.angle = d.x
            // 此处将角度加上 startDegree
            d.angle += startDegree
            // 根据角度和半径计算出该节点的坐标
            d.y = Math.sin(d.angle * (Math.PI / 180)) * d.radius
            d.x = Math.cos(d.angle * (Math.PI / 180)) * d.radius

            // 移动到屏幕中间
            d.x += screenCenter.x
            d.y += screenCenter.y
        })
    }

    /**
     * 在 Cladogram With Equal Length 模式下计算布局
     */
    function calcCladogramWithEqualLengthLayout() {
        let scale = currentScale(),
            screenCenter = lm.getScreenCenter(),
            root = currentTree()

        let cladogramScaleRadius = d3.scaleLinear()
            .domain(dm.getCurrentTree().getTreeStat().depthRange)
            .range(scale.range())

        let cluster = d3.cluster()
            .size([extentDegree, 100])
            .separation(lm.basicSeparation)
        cluster(root)

        root.each(function (d) {
            // 半径
            d.radius = cladogramScaleRadius(d.depth)
            // 角度（默认 0 度的时候是 15:00 钟方向）
            d.angle = d.x
            // 此处将角度加上 startDegree
            d.angle += startDegree
            // 根据角度和半径计算出该节点的坐标
            d.y = Math.sin(d.angle * (Math.PI / 180)) * d.radius
            d.x = Math.cos(d.angle * (Math.PI / 180)) * d.radius

            // 移动到屏幕中间
            d.x += screenCenter.x
            d.y += screenCenter.y
        })
    }

    /**
     * 在 InnerCladogram 模式下计算布局
     */
    function calcInnerCladogramLayout() {
        let scale = currentScale(),
            screenCenter = lm.getScreenCenter(),
            root = currentTree()

        // 反转半径比例尺重画即可
        let cladogramScaleRadius = d3.scaleLinear()
            .domain(dm.getCurrentTree().getTreeStat().depthRange)
            .range(scale.range().reverse())

        let cluster = d3.cluster()
            .size([extentDegree, 100])
            .separation(lm.basicSeparation)
        cluster(root)

        root.each(function (d) {

            // 半径
            if (d.hasOwnProperty("children")) {
                // 如果是内节点，则该在哪就在哪
                d.radius = cladogramScaleRadius(d.depth)
            } else {
                // 如果是叶子节点，则直接将半径定义到最大
                d.radius = cladogramScaleRadius.range()[1]
            }

            // 角度（默认 0 度的时候是 15:00 钟方向）
            d.angle = d.x
            // 此处将角度加上 startDegree
            d.angle += startDegree
            // 根据角度和半径计算出该节点的坐标
            d.y = Math.sin(d.angle * (Math.PI / 180)) * d.radius
            d.x = Math.cos(d.angle * (Math.PI / 180)) * d.radius

            // 移动到屏幕中间
            d.x += screenCenter.x
            d.y += screenCenter.y
        })
    }

    function draw() {
        cgb.setDataLoadingHint("Drawing...")
        cgb.event.emit(c.EB_DRAWING)
        wait(100).then(() => {
            new Promise(resolve => {
                realDraw()
                resolve()
            }).then(() => {
                cgb.event.emit(c.EB_DRAWING_DONE)
                cgb.setDataLoadingHint("Done", c.DATA_LOADING_DONE)
            })
        })
    }

    /**
     * 绘制
     */
    function realDraw() {
        // 画背景
        if (currentMode === c.MODE_PHYLOGRAM) drawBackgroundGrid()
        else removeBackgroundGrid()

        layoutCalcFunctions[currentMode]()

        let root = currentTree()
        // Utils.crowdFilter(root)

        // console.time("[耗时]画圆形布局")

        // 将绘制过程拆分成异步，同时执行
        Promise.all([
            cf.drawNodesP(),
            cf.drawMarksP(),
            cf.drawLinesP(arcAndLine),
            Utils.functionToPromise(drawAnnotations),
            sw.root ? cf.drawRootLineP(rootLinePathGenerate) : cf.removeRootLineP(),
            wrapDrawAlignToTipP(),
            cf.handleLabelsP(),

            Utils.functionToPromise(() => {
                lm.getShowLeafsEnabled() ? drawLeavesName() : removeLeavesName()
            })
        ]).then(() => {
            // console.timeEnd("[耗时]画圆形布局")
            lm.bindContentMenu()
            cf.drawSelectedMask()
        })
    }

    function wrapDrawAlignToTipP() {
        let scale = currentScale(),
            screenCenter = lm.getScreenCenter()

        return sw.alignToTip
            ? cf.drawAlignToTipLinesP(
                (d) => Math.cos(d.angle * (Math.PI / 180)) * scale.range()[1] + screenCenter.x,
                (d) => Math.sin(d.angle * (Math.PI / 180)) * scale.range()[1] + screenCenter.y)
            : cf.removeAlignToTipLinesP()
    }

    /**
     * 获取当前使用的比例尺
     * @returns {*}
     */
    function currentScale() {
        // 计算最大半径
        let maxRadius = Math.min(lm.getConfig().width, lm.getConfig().height) / 2 * 0.95

        let scale = lm.getCurrentScale().copy()
        scale.range([minRadius + rootMarginToChildren + rootLength, maxRadius])
        return scale
    }

    /**
     * 根节点线段生成函数
     * @param relation
     * @returns {string}
     */
    function rootLinePathGenerate(relation) {
        let screenCenter = lm.getScreenCenter()
        return `M${screenCenter.x}, ${screenCenter.y} L${relation.target.x},${relation.target.y}`
    }

    /**
     * 绘制背景网格
     */
    function drawBackgroundGrid() {
        let screenCenter = lm.getScreenCenter()
        let scale = currentScale()
        let format = lm.getCurrentScaleType() === c.SCALE_COLLECTION_DATE ? formatDate : (d => d)
        let ticks = scale.ticks(backgroundTicks)

        // 画圈圈
        let circleUpdate = groups.backgroundGrid.selectAll("circle").data(ticks)
        let circleExit = circleUpdate.exit()
        let circleEnter = circleUpdate.enter()

        circleExit.remove()
        circleEnter = circleEnter.append('circle').attr("class", c.CSS_CIRCULAR_BG_CIRCLE)

        for (let it of [circleUpdate, circleEnter]) {
            it.attr("r", d => scale(d))
                .attr("cx", screenCenter.x)
                .attr("cy", screenCenter.y)
                .attr("fill", "transparent")
                .attr("stroke-width", 1)
                .attr("stroke", "#DDDDDD")
        }

        // 画文字
        let labelUpdate = groups.backgroundGrid.selectAll("text").data(ticks)
        let labelExit = labelUpdate.exit()
        let labelEnter = labelUpdate.enter()

        labelExit.remove()
        labelEnter = labelEnter.append("text").attr("class", c.CSS_CIRCULAR_BG_TEXT)
        let labelAngle = 90
        for (let it of [labelUpdate, labelEnter]) {
            it.attr("y", d => 3 + Math.sin(labelAngle * (Math.PI / 180)) * scale(d) + screenCenter.y)
                .attr("x", d => Math.cos(labelAngle * (Math.PI / 180)) * scale(d) + screenCenter.x)
                .text(d => ` ${format(d)}`)
                .attr("filter", `url(#${c.ID_LABEL_TEXT_BG_WHITE})`)
                .attr("text-anchor", "middle")
                .attr("fill", "#969696")
                .attr("font-size", "12px")
                .attr("background", "white")
        }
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

    /**
     * 画叶节点的名字
     */
    function drawLeavesName() {
        let scale = currentScale(),
            screenCenter = lm.getScreenCenter(),
            root = currentTree()

        let update = groups.label
            .selectAll("text.leaf")
            .data(root.leaves().filter(d => !d.data.isFiltered && !d.invisible))

        update.exit().remove()
        let enter = update.enter().append("text").attr("class", "leaf")

        const margin = 10

        /**
         * 起始点坐标其实就是叶子节点的坐标
         * 结束点的坐标需要根据起始点的角度和最大半径值来计算
         */
        for (const it of [update, enter]) {
            it.attr("font-size", 10)
                .attr("x", function (d) {
                    return (scale.range()[1] + margin) * Math.cos(d.angle * Math.PI / 180) + screenCenter.x
                })
                .attr("y", function (d) {
                    return (scale.range()[1] + margin) * Math.sin(d.angle * Math.PI / 180) + screenCenter.y
                })
                .attr("transform", function (d) {
                    const x = (scale.range()[1] + margin) * Math.cos(d.angle * Math.PI / 180) + screenCenter.x
                    const y = (scale.range()[1] + margin) * Math.sin(d.angle * Math.PI / 180) + screenCenter.y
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
     * 移除叶节点的名字
     */
    function removeLeavesName() {
        groups.label.selectAll("text.leaf").remove("*")
    }

    /**
     * 移除背景网格
     */
    function removeBackgroundGrid() {
        groups.backgroundGrid.selectAll("*").remove()
    }

    /**
     * 移除标记
     */
    function removeMark() {
        groups.mark.selectAll("*").remove()
    }

    function currentTree() {
        return dm.getCurrentTree().getTreeData()
    }

    function annotationLeafName(branch, args) {
        if (lm.getShowLeafsEnabled()) {
            drawLeavesName()
        }
    }

    /**
     * 注释 Internal node to leaf
     * @param branch
     * @param args
     */
    function annotationInternalNodeToLeaf(branch, args) {
        const scale = currentScale(),
            screenCenter = lm.getScreenCenter()

        const leaves = branch.leaves()
        const startNode = leaves[0]
        const endNode = leaves[leaves.length - 1]
        const startAngle = startNode.angle
        const endAngle = endNode.angle

        const sweepFlag = 1
        const largeArcFlag = endAngle - startAngle > 180 ? 1 : 0

        const p1Radius = scale.range()[currentMode === c.MODE_INNER_CLADOGRAM ? 0 : 1]
        const p1Angle = startAngle
        const p1x = p1Radius * Math.cos(p1Angle * Math.PI / 180) + screenCenter.x
        const p1y = p1Radius * Math.sin(p1Angle * Math.PI / 180) + screenCenter.y

        const p2Radius = p1Radius
        const p2Angle = endAngle
        const p2x = p2Radius * Math.cos(p2Angle * Math.PI / 180) + screenCenter.x
        const p2y = p2Radius * Math.sin(p2Angle * Math.PI / 180) + screenCenter.y

        const p3Radius = branch.radius
        const p3Angle = endAngle
        const p3x = p3Radius * Math.cos(p3Angle * Math.PI / 180) + screenCenter.x
        const p3y = p3Radius * Math.sin(p3Angle * Math.PI / 180) + screenCenter.y

        const p4Radius = branch.radius
        const p4Angle = startAngle
        const p4x = p4Radius * Math.cos(p4Angle * Math.PI / 180) + screenCenter.x
        const p4y = p4Radius * Math.sin(p4Angle * Math.PI / 180) + screenCenter.y

        const d = `M${p1x},${p1y}
        A${p1Radius},${p1Radius} 0 ${largeArcFlag} ${sweepFlag} ${p2x},${p2y} 
        L${p3x},${p3y}
        A${p4Radius},${p4Radius} 0 ${largeArcFlag} ${0} ${p4x},${p4y} 
        L${p1x},${p1y}`

        const g = groups.mark.append("g").attr("class", "anno").attr("pointer-events", "none")

        g.append("path")
            .attr("fill", args.shapeColor)
            .attr("d", d)

        if (args.annoText) {
            const middleAngle = (endAngle + startAngle) / 2
            // 往外围偏移 10 个像素
            const padding = 10
            const textRadius = scale.range()[1] + padding
            const textX = textRadius * Math.cos(middleAngle * Math.PI / 180) + screenCenter.x
            const textY = textRadius * Math.sin(middleAngle * Math.PI / 180) + screenCenter.y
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
        const scale = currentScale(),
            screenCenter = lm.getScreenCenter()

        const angles = branch.leaves().map(d => d.angle)
        const startAngle = d3.min(angles)
        const endAngle = d3.max(angles)

        const sweepFlag = 1
        const largeArcFlag = endAngle - startAngle > 180 ? 1 : 0

        const p1Radius = scale.range()[1]
        const p1Angle = startAngle
        const p1x = p1Radius * Math.cos(p1Angle * Math.PI / 180) + screenCenter.x
        const p1y = p1Radius * Math.sin(p1Angle * Math.PI / 180) + screenCenter.y

        const p2Radius = scale.range()[1]
        const p2Angle = endAngle
        const p2x = p2Radius * Math.cos(p2Angle * Math.PI / 180) + screenCenter.x
        const p2y = p2Radius * Math.sin(p2Angle * Math.PI / 180) + screenCenter.y

        const d = `M${p1x},${p1y}
        A${p1Radius},${p1Radius} 0 ${largeArcFlag} ${sweepFlag} ${p2x},${p2y} `

        const g = groups.mark.append("g").attr("class", "anno").attr("pointer-events", "none")

        g.append("path")
            .attr("fill", "none")
            .attr("stroke-linecap", args.lineStyle)
            .attr("stroke-width", args.lineWidth)
            .attr("stroke", args.lineColor)
            .attr("d", d)

        if (args.annoText) {
            const middleAngle = (endAngle + startAngle) / 2
            // 往外围偏移 10 个像素
            const padding = 10
            const textRadius = scaleRadius.range()[1] + padding
            const textX = textRadius * Math.cos(middleAngle * Math.PI / 180) + screenCenter.x
            const textY = textRadius * Math.sin(middleAngle * Math.PI / 180) + screenCenter.y
            const text = g.append("text")
                .attr("text-anchor", "middle")
                .attr("transform", function () {
                    if (args.textStyle === "auto") {
                        return null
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

    /**
     * 起始点画弧线到中间点，中间点画直线到结束点
     * @param d
     * @returns {string}
     */
    function arcAndLine(d) {
        const s = d.source,
            t = d.target,
            sweepFlag = t.angle > s.angle ? 1 : 0,                                 // 如果 t 角度大于 s 角度，则顺时针画，否则逆时针画
            largeArcFlag = Math.abs(t.angle - s.angle) > 180 ? 1 : 0,           // 如果之间角度差大于 180 度，则画大弧，否则就画小弧
            screenCenter = lm.getScreenCenter(),

            // 求中间点坐标
            // 已知角度、已知半径，求坐标
            pRadius = s.radius,
            pAngle = t.angle,
            px = pRadius * Math.cos(pAngle * Math.PI / 180) + screenCenter.x,
            py = pRadius * Math.sin(pAngle * Math.PI / 180) + screenCenter.y

        // SVG PATH d 画弧
        // 指令	A (绝对) a (相对)
        // 名称	elliptical arc 椭圆弧
        // 参数	(rx ry x-axis-rotation large-arc-flag sweep-flag x y)+
        //
        // rx ry 是椭圆的两个半轴的长度。
        // x-axis-rotation 是椭圆相对于坐标系的旋转角度，角度数而非弧度数。
        // large-arc-flag 是标记绘制大弧(1)还是小弧(0)部分。
        // sweep-flag 是标记向顺时针(1)还是逆时针(0)方向绘制。
        // x y 是圆弧终点的坐标。
        //
        // 描述：
        // 从当前点绘制一段椭圆弧到点 (x, y)，椭圆的大小和方向由 (rx, ry) 和 x-axis-rotation 参数决定，
        // x-axis-rotation 参数表示椭圆整体相对于当前坐标系统的旋转角度。椭圆的中心坐标 (cx, cy) 会自动进行计算从而满足其它参数约束。
        // large-arc-flag 和 sweep-flag 也被用于圆弧的计算与绘制。

        return `M${s.x},${s.y} 
         A${s.radius},${s.radius} 0 ${largeArcFlag} ${sweepFlag} ${px},${py} 
         L${t.x},${t.y}`
    }
}
