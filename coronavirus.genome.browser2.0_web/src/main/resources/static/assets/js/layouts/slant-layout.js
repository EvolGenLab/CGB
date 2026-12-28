/**
 * 倾斜型布局
 * @author
 * @param lm 布局管理
 * @param dm 数据管理
 * @constructor
 */
function SlantLayout(lm, dm) {

    // SVG 标签
    let svg = lm.getConfig().svg;
    // SVG 标签宽度
    let width = lm.getConfig().width;
    // SVG 标签高度
    let height = lm.getConfig().height;
    // 树（经过 d3.hierarchy 后的数据）
    let tree = dm.getTree();
    // 树中是否有包含外群
    let hasOutGroup = tree.hasOutGroup();
    // 树中不包含外群的那条分支
    let exclusiveOutGroup = tree.getSubTreeExclusiveOutGroup();


    // 需要显示的根节点
    let root = tree

    // 根节点长度
    let rootLength = 0

    // 根节点是否显示
    let rootShowing = true

    // 外群是否显示
    let outGroupShowing = true

    // 动画是否开启
    let animationEnabled = false

    // Label 是否显示
    let labelShowing = false

    //当前的模式
    let currentMode = c.MODE_PHYLOGRAM

    // 当前使用的比例尺名称
    let currentScaleName = c.SCALE_COLLECTION_DATE

    // 放大缩小比例
    let zoomRange = [0.1, 1.9]


    let scaleX = null

    // 当前 Label 显示什么
    let currentLabelType = c.STR_NAME

    // 由于根节点没有采集时间、没有mutation，没办法用比例尺确定其位置，所以直接写死根节点与其子节点的间隔
    let rootMarginToChildren = 10

    let maxWidth = width * 0.8
    let minWidth = 20;


    //
    //let angle=Math.PI/4;
    let angle = Math.PI / 4;

    // 比例尺
    let scales = {
        collectionDate: d3.scaleTime()
            .domain(dm.getCollectionDateRange())
            .range([0, maxWidth]),

        mutation: d3.scaleLinear()
            .domain(dm.getMutationSizeRange())
            .range([0, maxWidth]),

        divergence: d3.scaleLinear()
            .domain(dm.getDivergenceRange())
            .range([0, maxWidth]),

        // 缩放比例尺
        /*zoom: d3.scaleLinear()
             .domain([-50, 50])
             .range(zoomRange),*/
    }


    // --------------------------------------

    // --------------------------------------

    // 根标签，G 标签
    let rootG = lm.getRootG()

    // 连线组
    let linkG = lm.getLinkG()

    // 节点组
    let nodeG = lm.getNodeG()

    let markG = lm.getMarkG()

    // 标签文字组
    let labelG = lm.getLabelG()

    // 背景网格
    let backgroundGridG = lm.getBackgroundGridG()
 
    svg.call(d3.zoom().translateBy, -lm.getConfig().width / 2, -lm.getConfig().height / 2)

    //svg.call(zoom.translateBy,0, 0);
    //svg.call(zoom);

    /**
     * 切换到该布局时，会调用该方法
     * @private
     */
    this._onResume = function () {
        console.log("SlantLayout onResume")

        // TODO 暂时在此处移除不需要的元素
        markG.selectAll("*").remove()
        //移除其他样式的label
        //labelG.selectAll('*').remove()
        backgroundGridG.selectAll("*").remove()

        this.refresh()
        //如果设置了显示label则重新绘制label


        //重新切换到该布局时把纵横旋转值重新初始化
        this.barInitial()
    }

    this.refresh = function () {
        draw()
    }
    this._onResize = function () {

        this.refresh()
    }

    /**
     * 初始化所有纵横旋转和叶子节点位置比例bar的值
     */
    this.barInitial = function(){
        $('#s-v-r')[0].value = '0';
        $('#s-v-i')[0].value = '0';
        
        $('#s-h-r')[0].value = '0';
        $('#s-h-i')[0].value = '0';

        $('#s-r-r')[0].value = '0';
        $('#s-r-i')[0].value = '0';

        $('#s-llr-r')[0].value = '100';
        $('#s-llr-i')[0].value = '100';
        //初始设置为显示外群
        $('#s-so')[0].checked = true;
    }

    



    /**
     * 设置比例尺
     * @param mode
     */

    /*  this.setScaleMode = function (mode) {
          // 只有 Phylogram 模式下才支持切换比例尺
          if (currentMode !== c.MODE_PHYLOGRAM) {
              console.log("只有 Phylogram 模式下才支持切换比例尺")
              return false
          }
          console.log("====mode="+mode);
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
      }*/





    /**
     * 设置进化树 旋转角度
     * @param val
     */
    this.setRotate = function (val) {
        let ele = new TransformHelper(rootG).setRotate(val).toCenter();
    }  
   
    /**
     *  设置进化树横向放大比例
     * @param val
     */
    let lastyval;
    let lastxval;
    this.setVerticalZoom = function (val) {
        
        val = 1 + val/100
        setVertical(root, val, lastyval)

         //添加节点连线
        drawLines();

         //添加节点组
 
        drawNodes();
        drawMarks()

        lastyval = val

    }



    //----------------------------------------------------------------------------------------------------
    /**
     * 设置显示label时
     * 绘制文字标签
     */
    function drawLabels() {
        let labelUpdate = labelG.selectAll("text").data(root.descendants());
        let labelExit = labelUpdate.exit();
        let labelEnter = labelUpdate.enter();

        labelExit.remove();
        labelEnter = labelEnter.append("text").attr("class", c.CSS_LABEL_TEXT)


        for (let it of [labelUpdate, labelEnter]) {
            // if (animationEnabled) {
            //     it = it.transition()
            // }
            it.attr("x", d => d.x)
                .attr("y", d => d.y)
                .attr("font-size", labelSize)
                .attr("font-weight", labelColor)
                .text(d => d.data.name)
                
                
                .on("mouseover", labelMouseover)
                .on("mouseout", labelMouseout);
                
        }
    }
    function labelText(d) {
        d = d.target
        switch (currentLabelType) {
            case c.STR_NAME:
                return d.data.name
            case c.STR_MUTATION:
                return d.data.attr.mutation.join("|")
        }
    }
    function removeLabels() {
        labelG.selectAll("*").remove()
    }

    /**
     * 显示文字标签
     */
    this.showLabels = function () {
        labelShowing = true
        drawLabels()
    }

    /**
     * 不显示文字标签
     */
    this.hideLabels = function () {
        labelShowing = false
        removeLabels()
    }

    /**
     * 文字标签鼠标移出事件
     * @param d
     */
    function labelMouseout(d) {
        lm.hideTooltip();
    }

    /**
     * 文字标签鼠标移入事件
     * @param d
     */
    function labelMouseover(d) {
        lm.showTooltip(d);
    }
    function labelSize(d) {
        if (d.data.custom && d.data.custom.lf) {
            return d.data.custom.lf * lm.getConfig().labelSize;
        } else if (lm.getConfig().labelSize) {
            return lm.getConfig().labelSize
        } else {
            return "#000000"
        }
    }
    function labelColor(d) {
        if (d.data.custom && d.data.custom.lc) {
            return d.data.custom.lc
        } else if (lm.getConfig().labelColor) {
            return lm.getConfig().labelColor
        } else {
            return "#000000"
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

    //----------------------------------------------------------------------------------------------------
    /**
     * 设置页节点位置长度比例
     * @param {*} v 
     */
    let laval;
    this.setLeafLocationRatio = function(v){
        if(v == 0){
            v += 0.1;
        }
        v =  v/100;
        setHorizontal(root, v, laval)

        //添加节点连线
        drawLines();

        //添加节点组

        drawNodes();
        drawMarks();

        laval = v;
    }
    





    /**
     * 
     * 设置进化树纵向放大比例
     * @param val
     */
    this.setHorizontalZoom = function (val) {
        
        val = 1 + val/100
        setHorizontal(root, val, lastxval)

        //添加节点连线
        drawLines(root, linkG);

        //添加节点组

        drawNodes(root, nodeG);
        drawMarks()

        lastxval = val

    }


    function setVertical (d, k, l) {
        if (l == undefined){
            d.y = d.y * k
        }
        else{
            d.y = (d.y / l) * k
        }
        //d.radius = (y0 += d.data.attr.divergence) * k;
        if (d.children) d.children.forEach(d => setVertical(d, k, l));
    }
    function setHorizontal (d, k, l) {
        if (l == undefined){
            d.x = d.x * k
        }
        else{
            d.x = (d.x / l) * k
        }
        //d.radius = (y0 += d.data.attr.divergence) * k;
        if (d.children) d.children.forEach(d => setHorizontal(d, k, l));
        
    }




    function enableAnimation() {
        animationEnabled = true
    }

    function disableAnimation() {
        animationEnabled = false
    }

    function setScale(scale) {
        scaleX = scale
    }

    /**************
     *绘制
     */
    function draw() {

        computeLayout();
        // 画节点
        drawNodes();

        drawMarks();

        // 画连线
        drawLines();

        disableAnimation();


    }

    /**
     * 显示外群
     */
    this.showOutGroup = function () {
        if (!hasOutGroup) {
            console.log("树中并不包含外群分支，所以无法显示外群分支")
            return false
        }

        root = tree;
        outGroupShowing = true;
        drawLines(root, linkG);
        drawNodes(root, nodeG);
        drawMarks()
        return true;
        
        
    }
    /**
     * 隐藏外群
     */

    this.hideOutGroup = function () {
        if (!hasOutGroup) {
            console.log("树中并不包含外群分支，所以无法隐藏外群分支");
            return false;
        }
        if (!outGroupShowing) {
            console.log("当前并未显示外群，所以无需隐藏");
            return false;
        }
        outGroupShowing = false;
        root = exclusiveOutGroup;
        drawLines(root, linkG);
        drawNodes(root, nodeG);
        drawMarks()
        return true
    }


    
    /***********
     *计算布局
     */
   
    function computeLayout() {

        if (!scaleX) {
            scaleX = scales.collectionDate
        }

        // 排序数据
        sortData()

        let cluster = d3.cluster().size([height * 0.9, width * 0.98]).separation((a, b) => 1);

        cluster(root);

        svg.attr("viewBox", [0, 0, width, height])
        rootG.attr("transform", null)


        
        svg.call(d3.zoom()
            .scaleExtent([0.5, 2])  
            
            .on('zoom', function () {
                rootG.attr('transform', d3.event.transform);
                let val = $('#s-r-i')[0].value
                if (val !== 0) {        
                    let ele = new TransformHelper(rootG).setRotate(val).toCenter();
                } 
                }));
 
        
        root.each(function (d) {

            // 翻转一下 X、Y 坐标
            const a = d.y
            const b = d.x
            d.x = a
            d.y = b

            // 清除 handled 标记
            delete d.handled
        })

        const rootLeaves = root.leaves()
        const rootFirstLeave = rootLeaves[0]
        const rootLastLeave = rootLeaves[rootLeaves.length - 1]

        // 第一步，确定一下根节点的位置
        root.y = (rootFirstLeave.y + rootLastLeave.y) / 2

        // 第二步，用根节点和叶子节点最下边的一个点生成一条直线函数
        const rootToLastLeaveLineFunc = getLineFunction(root, rootLastLeave)

        // 第三步，把根节点至叶子节点最下边的一个点全部用直线方程重新计算一个 Y 坐标，并且标记 handled
        rootLastLeave.ancestors().forEach(function (it) {
            it.y = rootToLastLeaveLineFunc(it.x)
            it.handled = true
        })

        // 第四步，从根节点开始前序遍历
        root.eachBefore(function (it) {

            // 忽略掉已经被标记的数据
            if (it.handled) {
                return
            }

            // 拿到当前节点的所有叶子节点，拿到最上边一个节点和最下边一个节点
            const leaves = it.leaves()
            const firstLeave = leaves[0]
            const lastLeave = leaves[leaves.length - 1]

            // 用该节点的父节点和最下边的一个节点生成一个直线函数，重新计算该节点的 Y 坐标并标记 handled
            const lineFunc = getLineFunction(it.parent, lastLeave)
            it.y = lineFunc(it.x)
            it.handled = true
        })

        // 显示一个计算过程的动画，这个得删掉
        // setTimeout(function () {
        //     const t = d3.transition()
        //         .duration(200)
        //         .ease(d3.easeLinear)

        //     let a = 500

        //     root.eachBefore(function (it) {

        //         setTimeout(function () {

        //             const n = d3.select("circle#i" + it.data.branchIndex)
        //             const r = +n.attr("r")
        //             const r2 = r * 5
        //             n.transition(t).attr("r", r2)
        //                 .transition(t).attr("r", r)
        //         }, a)

        //         a += 5

        //     })
        // }, 1000)

    }

    




    //绘制节点
    function drawNodes() {

        let nodeUpdate = nodeG.selectAll("circle").data(root.descendants().filter(d => !d.data.isFiltered))
        let nodeExit = nodeUpdate.exit()
        let nodeEnter = nodeUpdate.enter()

        nodeExit.remove()
        nodeEnter = nodeEnter.append("circle")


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


    function drawMarks() {
        // 画折叠标记 =================================================================================
        const collapseNodes = root.descendants().filter(d => d.data.isCollapse)
        // console.log(collapseNodes)
        let u = markG.selectAll("use.mark").data(collapseNodes)
        u.exit().remove()
        let e = u.enter()

        e = e.append("use").attr("class", "mark")

        /*  e.on("mouseover", nodeMouseOver)
              .on("mouseout", nodeMouseOut)*/

        for (let it of [u, e]) {
            if (animationEnabled) {
                it = it.transition()
            }
            it.attr("xlink:href", "#collapse-mark")
                .attr("id", d => "i" + d.data.branchIndex)
                .attr("x", d => d.x)
                .attr("y", d => d.y)
                .attr("fill", nodeColor);
            //  .attr("transform", d => `rotate(${d.angle}, ${d.x} ${d.y})`)
        }
    }


    //绘制连线
    function drawLines() {
        let linkUpdate = linkG.selectAll("path").data(root.links())
        let linkExit = linkUpdate.exit()
        let linkEnter = linkUpdate.enter()

        linkExit.remove()
        linkEnter = linkEnter.append("path")

        for (let it of [linkUpdate, linkEnter]) {
            if (animationEnabled) {
                it = it.transition()
            }
            //console.log("link it="+it);
            it
                .attr('fill', 'none')
                .attr("id", d => "i" + d.target.data.branchIndex)
                .attr("stroke-width", lineSize)
                .attr("stroke", lineColor)
                .attr("stroke-dasharray", lineDash)
                .attr("class", d => d.target.data.isFiltered ? c.CSS_FILTERED_LINK : "")
                .attr('d', function (d) {
                    if (d.source.isCollapse) {
                        return "";
                    } else {
                        let start = {x: d.source.x, y: d.source.y};
                        let end = {x: d.target.x, y: d.target.y};
                        //let middle = {x: d.source.x, y: d.source.y + (d.target.y - d.source.y) / 2}
                        return "M " + start.x + " " + start.y + " L " + end.x + " " + end.y
                    }

                    //console.log("====link start="+d.source.x+","+d.source.y+",end="+end.x+","+end.y);

                });
        }

    }


    function nodeColor(d) {
        if (d.data.custom && d.data.custom.nc) {
            return d.data.custom.nc
        } else if (lm.getConfig().nodeColor) {
            return lm.getConfig().nodeColor
        } else {
            return "#000000"
        }
    }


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

    function lineDash(d) {
        d = d.target
        if (d.data.isOutGroup) {
            return lm.getConfig().outGroupDash
        } else if (d.data.custom && d.data.custom.ls) {
            return d.data.custom.ls
        } else {
            return ""
        }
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
     * 切换其他布局时，会调用该方法
     * @private
     */
    this._onPause = function () {
        console.log("CircularLayout onPause")
    }

    // ---------------------------------------------------------------


    /**
     * 把数据排序，否则画出来的图会有交叉
     */
    function sortData() {
        // 升序
        // root.sort((a, b) => a.value === b.value ? 0 : a.value < b.value ? 1 : -1)

        // 降序
        root.sort((a, b) => a.value === b.value ? 0 : a.value < b.value ? -1 : 1)
    }


}