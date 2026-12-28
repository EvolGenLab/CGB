/**
 * 布局管理器
 *
 * @author Yang Xiao
 * @param containerSelector_    容纳净化树的选择器
 * @param dm_                    DataManager
 * @constructor
 */
function LayoutManager(containerSelector_, dm_) {
    'use strict';

    let instance = this,                                    // 布局管理器本身的实例，在一些没有 this 指针的函数中可以使用 instance
        dm = dm_,                                           // 数据管理器
        containerSelector = containerSelector_,             // 根容器选择路径
        container = d3.select(containerSelector),           // 根容器，也就是SVG 的父元素
        svg = container.insert("svg", ":first-child"),      // SVG 元素
        listeners = {},                                     // 注册的自定义事件监听器
        config = {                                          // 基础配置
            width: null,                                    // 进化树布局的宽，实际情况会动态获取大小
            height: null,                                   // 进化树布局的高，实际情况会动态获取大小
            filteredColor: "#C0C0C088",                     // 被过滤了的颜色
            innerNodeMatchedColor: "#ff0000aa",             // 被过滤了的颜色
            highlightColor: "#ff0000",                      // 高亮颜色
            alignToTipLineColor: "#C0C0C0",                 // Align To Tip 线条颜色
            alignToTipLineWidth: 1,                         // Align To Tip 线条粗细
            alignToTipLineDash: "1,2",                      // Align To Tip 线条虚线样式
            outGroupDash: "2,2",                            // 外群虚线
            outgroupColor: "#000000",                       // 外群颜色
            nodeSize: 3.5,                                  // 正常情况下的节点半径（节点大小）
            nodeColor: "#C0C0C0",                           // 默认的节点颜色
            nodeStrokeWidth: 0.1,                           // 节点边框宽度
            nodeStrokeColor: "#aaaaaa",                     // 节点边框颜色
            mouseHoverColor: "#0779e4",                     // 鼠标移入节点或分支的颜色
            selectedColor: "#0779e4",                       // 节点选择后的颜色
            lineSize: 2,                                    // 正常情况下的连线粗细
            lineColor: "#C0C0C0",                           // 默认的连线颜色
            labelColor: "#696969",                          // 标签前景色（文字颜色）
            labelSize: 28,                                  // 标签文字大小
            labelMargin: 24,                                // 标签文字外边距
            userSearchedCount: 0,                           // 用户触发的搜索次数，如果用户未曾触发搜索，则某些行为可能来自于 url 参数控制
            highlightStrategyDefault: 'NORMAL',             // 默认高亮策略
            highlightStrategy: 'NORMAL',                    // 高亮策略，支持 NORMAL、GRAY_OTHER
            highlightGrayOtherColor: '#C0C0C0',
        },
        currentScaleType = c.SCALE_COLLECTION_DATE,         // 当前使用的比例尺
        scales = {},                                        // 比例尺
        layouts = {},                                       // 布局
        groups = {},                                        // SVG 中的组元素
        currentLayout = null,                               // 当前正在显示的布局
        sw = {                                              // 开关
            label: false,                                   // 是否显示 Label
            innerNode: false,                               // 是否显示内节点
        },
        currentLabelType = c.STR_NAME,                      // 当前 Label 显示什么
        tooltip = null,                                     // Tooltip 元素
        tooltipLoadingDiv = null,                           // Tooltip 元素
        tooltipDataDiv = null,                              // Tooltip 元素
        zoomRange = [0.5, 10],                              // 缩放范围
        zoomScale = d3.scaleLinear().domain([0, 100]).range(zoomRange),
        zoom = d3.zoom().scaleExtent(zoomScale.range()).on('zoom', zoomed),
        currentZoomRatio = 1,                               // 当前放大比例
        zoomStep = 0.5,                                     // 放大或缩小每次操作幅度
        commonDrawFunctions = createCommonFunctions(),
        tooltipLoadingId = null,                             // 正在加载的 tooltip 延迟触发器的ID
        tooltipDelayReq = 800,                               // tooltip 延迟触发请求时间，避免频繁调接口
        highlightNodesAnimationLimit = 100,                  // 高亮动画最多支持节点限制，否则不做动画
        lineageShown = null                                  // 正在显示的 Lineage，当窗口大小变化 refresh 时需要重画

    Object.assign(this, {
        getSVG: () => svg,
        getContainer: () => container,
        getConfig: () => config,
        getGroups: () => groups,
        getRootG: () => groups.root,
        getBackgroundGridG: () => groups.backgroundGrid,
        getLinkG: () => groups.link,
        getNodeG: () => groups.node,
        getLabelG: () => groups.label,
        getMarkG: () => groups.mark,
        getSelectG: () => groups.select,
        getDefs: () => groups.defs,
        getCurrentLayout: () => currentLayout,
        getListeners: () => listeners,
        getCommonDrawFunctions: () => commonDrawFunctions,
        setLabelType: (labelType) => currentLabelType = labelType,
        getLabelType: () => currentLabelType,
        getCurrentScale: () => scales[currentScaleType],
        getCurrentScaleType: () => currentScaleType,
        setShowInnerNodes: (bool) => sw.innerNode = bool,
        getShowInnerNodes: () => sw.innerNode,
    })

    // -------------------------------------------------------------------------------------------------------

    /**
     * 节点之间间隙
     * @param nodeA
     * @param nodeB
     * @returns {number}
     */
    this.basicSeparation = (nodeA, nodeB) => {
        return (nodeA.data.isCollapsed || nodeB.data.isCollapsed ||
            nodeA.data.attr.isOutGroup || nodeB.data.attr.isOutGroup) ? 3 : 1
    }

    /**
     * 屏幕中心点
     * @returns {{x: number, y: number}}
     */
    this.getScreenCenter = () => {
        return {
            x: config.width / 2,
            y: config.height / 2
        }
    }

    /**
     * 刷新
     */
    this.refresh = () => {
        zoom.transform(svg, d3.zoomIdentity.scale(1).translate(0, 0))
        resetBranchScales() // 2.0 版本中由于抽样树实时从接口返回，需要重新根据数据调整比例尺
        currentLayout ? currentLayout.refresh() : null
        groups.root.attr("transform-origin", null)
    }

    /**
     *search
     **/
    this.searchFilterAndDraw = (fdata) => {
        currentLayout ? currentLayout.searchFilterAndDraw(fdata) : null
        zoom.transform(svg, d3.zoomIdentity.scale(1).translate(0, 0))
        groups.root.attr("transform-origin", null)
    }

    this.resetFilterSearch = (cnode) => {
        currentLayout ? currentLayout.resetFilterSearch(cnode) : null
        zoom.transform(svg, d3.zoomIdentity.scale(1).translate(0, 0))
        groups.root.attr("transform-origin", null)
    }

    /**
     * 当浏览器窗口大小变化时，需要调用该方法来重画布局适应屏幕
     */
    this.resize = () => {
        regainWidthAndHeight()
        // resetBranchScales()
        // this.refresh()
    }

    /**
     * 根据布局名称切换到布局
     * @param layoutName
     */
    this.switchLayout = (layoutName) => {
        if (!layouts.hasOwnProperty(layoutName)) {
            throw new Error(`未知布局类型： ${layoutName}`)
        }
        currentLayout ? currentLayout._onPause() : null
        currentLayout = layouts[layoutName]
        currentLayout._onResume()
    }

    /**
     * 显示 tooltip
     * @param d
     */
    this.showTooltip = (d) => {

        const cgbid = Utils.safeId2id(d.data.id)

        let mouseXY = [d3.event.x, d3.event.y]

        let leftOrRight;
        const windowW = window.innerWidth || document.documentElement.clientWidth || document.body.clientWidth;

        if (mouseXY[0] > windowW / 2) {
            leftOrRight = "right"
            mouseXY[0] = windowW - mouseXY[0]
        } else {
            leftOrRight = "left"
        }
        mouseXY[0] += 5
        mouseXY[1] += 5

        tooltipDataDiv.style("display", "none")
        tooltipLoadingDiv.style("display", "flex")

        // 先移除全部的定位样式
        tooltip.interrupt()
            .style("left", null)
            .style("right", null)
            .style("top", null)
            .style("bottom", null)

        tooltip.interrupt()
            .classed("tooltip-tree-loaded", false)
            .classed("tooltip-tree-loading", true)
            .style("display", null)
            .style(leftOrRight, mouseXY[0] + "px")
            .style("top", mouseXY[1] + "px")

        if (d.data.isOutGroup) {
            updateTooltipElement(d, {
                "formatted": {},
                "raw": {
                    "strainName": d.data["strainName"]
                }
            })
        } else {
            cancelMetaReqIfRequesting()
            tooltipLoadingId = setTimeout(function () {
                dm.getMetaByID(cgbid).then(meta => {
                    updateTooltipElement(d, meta)
                })
            }, tooltipDelayReq || 1000)
        }
    }

    function cancelMetaReqIfRequesting() {
        if (!tooltipLoadingId) return
        clearTimeout(tooltipLoadingId)
        tooltipLoadingId = null
    }

    function updateTooltipElement(node, metaWarp) {
        const metaFormatted = metaWarp["formatted"]
        const meta = metaWarp["raw"]
        const data = node.data
        const cgbid = Utils.safeId2id(data.id)
        const isInnerNode = Utils.isInnerNode(node)

        if (!node.parent) {
            // 判断如果是根节点，则直接显示为 Root
            tooltip.select(".tooltip-title").text("Root")
        } else if (isInnerNode) {
            // 内节点不显示 title
            tooltip.select(".tooltip-title").text("")
        } else if (meta["strainName"]) {
            tooltip.select(".tooltip-title").text(
                data.isOutGroup ? cgb.translator.str("outgroup_name", meta["strainName"]) : meta["strainName"])
        }

        tooltip.select(".ttip-v-id").text(cgbid ? ("CGB" + cgbid) : "-")
        tooltip.select(".ttip-v-no_of_children").text(metaFormatted["numOfChildren"] || "")
        tooltip.select(".ttip-v-no_of_leaves").text(metaFormatted["numOfLeaves"] || "")
        tooltip.select(".ttip-v-branch_length").text(metaFormatted["branchLength"])
        tooltip.select(".ttip-v-mutation-nt").text(metaFormatted["ntMut"])
        tooltip.select(".ttip-v-mutation-aa").html(metaFormatted["aaMut"])
        tooltip.select(".ttip-v-coll-date").text(metaFormatted["date"])
        tooltip.select(".ttip-v-gender").text(metaFormatted["gender"])
        tooltip.select(".ttip-v-age").text(metaFormatted["age"])
        tooltip.select(".ttip-v-country").text(metaFormatted["countryName"])
        tooltip.select(".ttip-v-province").text(metaFormatted["province"])
        tooltip.select(".ttip-v-acc-num").text(metaFormatted["accessionNumber"])
        tooltip.select(".ttip-v-inf-date").text(metaFormatted["inferedDate"])
        tooltip.select(".ttip-v-confidence-in").text(metaFormatted["confidence"])
        tooltip.select(".ttip-v-pango_lineage").text(metaFormatted["pangoLineage"])

        if (isInnerNode) {
            tooltip.selectAll(".leaf-items").style("display", "none")
            tooltip.selectAll(".inner-items").style("display", null)
        } else {
            tooltip.selectAll(".leaf-items").style("display", null)
            tooltip.selectAll(".inner-items").style("display", "none")
        }

        if (data.isOutGroup) {
            tooltip.selectAll(".leaf-items").style("display", "none")
            tooltip.selectAll(".inner-items").style("display", "none")
            tooltip.selectAll(".other-items").style("display", null)
            tooltip.selectAll(".common-items").style("display", "none")
        } else {
            tooltip.selectAll(".other-items").style("display", "none")
            tooltip.selectAll(".common-items").style("display", null)
        }

        tooltip.classed("tooltip-tree-loaded", true)
            .classed("tooltip-tree-loading", false)
        tooltipDataDiv.style("display", null)
        tooltipLoadingDiv.style("display", "none")
    }

    this.highlightLineage = function (cgbids) {
        currentLayout ? currentLayout.highlightLineage(cgbids) : null
    }

    /**
     * 隐藏 tooltip
     * @param delay
     */
    this.hideTooltip = function (delay) {
        let delayV;
        if (delay === undefined) {
            // 如果数据还没加载出来，则立即隐藏
            delayV = tooltipLoadingDiv.style("display") === "none" ? 1000 : 0
        } else {
            delayV = delay
        }
        cancelMetaReqIfRequesting()
        tooltip.transition()
            .delay(delayV)
            .style("display", "none")
    }

    this.nodeSize = (node) => {
        if (node != null) {
            if (node.data.custom && node.data.custom.nf) return node.data.custom.nf * config.nodeSize
            else if (config.nodeSize) return config.nodeSize
            else return 3
        } else {
            return 3
        }

    }

    this.nodeColor = (node) => {
        if (node != null && node.data !== undefined) {
            if (node.data.isOutGroup) return "#000000"
            else if (node.data.isMatched && node.children !== undefined) return config.innerNodeMatchedColor
            else if (node.data.isHighlight) return config.highlightColor
            else if (node.data.custom && node.data.custom.nc) return node.data.custom.nc
        } else {
            if (config.nodeColor) return config.nodeColor
            else return "#000000"
        }
    }

    this.lineColor = (node) => {
        if (node != null) {
            node = node.target
            if (node.data.isOutGroup) return config.outgroupColor
            else if (node.data.isFiltered) return config.filteredColor
            else if (node.data.isMatched && node.children !== undefined) return config.innerNodeMatchedColor
            else if (node.data.isHighlight) return config.highlightColor
            else if (node.data.custom && node.data.custom.lc) return node.data.custom.lc
            else if (config.lineColor) return config.lineColor
            else return "#000000"
        } else {
            if (config.lineColor) return config.lineColor
            else return "#000000"
        }

    }


    /**
     * 绑定右键菜单
     */
    this.bindContentMenu = () => {

        $.contextMenu({
            selector: '#node-g circle,#link-g path[is_leaf="true"]',
            build: function () {
                return {
                    items: leafNodeContentMenu(),
                    events: {
                        show: function (options) {
                            instance.hideTooltip(0)
                            return true
                        }
                    }
                }
            }
        })

        $.contextMenu({
            // 去掉了#node-g circle ，在叶子节点点击不能打开新分支页面
            selector: '#link-g path[is_leaf="false"]',
            build: function () {
                return {
                    items: innerNodeContentMenu(),
                    events: {
                        show: function (options) {
                            instance.hideTooltip(0)
                            return true
                        }
                    }
                }
            }
        })

        $.contextMenu({
            selector: 'use.mark',
            build: function () {
                return {
                    items: {
                        c: {
                            name: cgb.translator.str("t_recover"),
                            icon: "fa-expand",
                            callback: collapse,
                        },
                        ca: {
                            name: cgb.translator.str("clear_an"),
                            icon: "fa-trash",
                            callback: clearAnnotation
                        },
                        ch: {
                            name: cgb.translator.str("clear_hi"),
                            callback: clearHighlight,
                        },
                        sep3: "---",
                        r: {
                            name: cgb.translator.str("recolor"),
                            icon: "fa-tint",
                            callback: showRecolorDialog,
                        },
                        sep4: "---",
                        refresh: {
                            name: cgb.translator.str("refresh"),
                            icon: "fa-refresh",
                            callback: instance.refresh,
                        },
                    },
                    events: {
                        show: function (options) {
                            instance.hideTooltip(0)
                            return true
                        }
                    }
                }
            },
        })

        // 空白区域右键
        $.contextMenu({
            selector: '#tree-div',
            build: function ($triggerElement, e) {
                return {
                    items: {
                        refresh: {
                            name: cgb.translator.str("refresh"),
                            icon: "fa-refresh",
                            callback: instance.refresh,
                        },
                        ca: {
                            name: cgb.translator.str("clear_an"),
                            icon: "fa-trash",
                            callback: clearAnnotation
                        },
                        ch: {
                            name: cgb.translator.str("clear_hi"),
                            callback: clearHighlight,
                        },
                        refresh_mut: {
                            name: cgb.translator.str("refresh_mut_req"),
                            callback: refreshMutFreq,
                        },
                        unc_all_nodes: {
                            name: cgb.translator.str("unc_all_nodes"),
                            callback: UncollapseAllNodes,
                        },
                        select_descendants: {
                            name: cgb.translator.str("select_descendants"),
                            callback: selectDescendants,
                        },
                    },
                    events: {
                        show: function (options) {
                            instance.hideTooltip(0)
                            return true
                        }
                    }
                }
            },
        })
    }

    /**
     * 控制文字标签显示或不显示
     * @returns {boolean}
     */
    this.toggleLabel = () => {
        sw.label = !sw.label
        commonDrawFunctions.handleLabelsP()
        return sw.label
    }

    /**
     * 切换 Branch Length 到指定模式
     * @param type
     */
    this.switchBranchScaleTo = (type) => {
        currentScaleType = type
    }

    /**
     * 放大画布
     */
    this.zoomIn = () => {
        if (currentZoomRatio === zoomRange[1]) {
            // 已放大到最大程度
            return
        }
        currentZoomRatio = Math.min(zoomRange[1], currentZoomRatio + zoomStep)
        zoom.scaleTo(svg, currentZoomRatio)
    }

    /**
     * 缩小画布
     */
    this.zoomOut = () => {
        if (currentZoomRatio === zoomRange[0]) {
            // 已缩小到最小程度
            return
        }
        currentZoomRatio = Math.max(zoomRange[0], currentZoomRatio - zoomStep)
        zoom.scaleTo(svg, currentZoomRatio)
    }

    /**
     * 重置缩放大小
     */
    this.zoomReset = () => {
        zoom.transform(svg, d3.zoomIdentity.scale(1).translate(0, 0))
    }

    // -------------------------------------------------------------------------------------------------------

    /**
     * 内节点的右键菜单
     */
    function innerNodeContentMenu() {
        let menu = {
            openAndInherit: {
                name: cgb.translator.str("scint"),
                icon: "fa-share-square-o",
                callback: openInNewTab,
            },
            openPure: {
                name: cgb.translator.str("vcint"),
                icon: "fa-share-square-o",
                callback: openInNewTab,
            },
            sep10: "---",
            disMore: {
                name: cgb.translator.str("d_more_info"),
                icon: "fa-info-circle",
                callback: displayMoreInformation,
            },
            expLeafInfo: {
                name: cgb.translator.str("S0008"),
                callback: exportLeafInformation,
            },
            mk: {
                name: cgb.translator.str("mark_node"),
                callback: markOrUnmarkThisNode,
            },
            sled: {
                name: cgb.translator.str("mark_descendent_node"),
                callback: selectOrUnselectDescendent,
            },
            sep1: "---",
            lu: {
                name: cgb.translator.str("lad_up"),
                icon: "fa-level-up",
                callback: sortUp,
            },
            ld: {
                name: cgb.translator.str("lad_down"),
                icon: "fa-level-down",
                callback: sortDown,
            },
            sep2: "---",
            c: {
                name: cgb.translator.str("collapse"),
                icon: "fa-compress",
                callback: collapse,
            },
            sep3: "---",
            a: {
                name: cgb.translator.str("annotat"),
                icon: "fa-file-text-o",
                callback: showAnnotationDialog
            },
            ca: {
                name: cgb.translator.str("clear_an"),
                icon: "fa-trash",
                callback: clearAnnotation
            },
            ch: {
                name: cgb.translator.str("clear_hi"),
                callback: clearHighlight,
            },
            r: {
                name: cgb.translator.str("recolor"),
                icon: "fa-tint",
                callback: showRecolorDialog,
            },
            sep4: "---",
            refresh: {
                name: cgb.translator.str("refresh"),
                icon: "fa-refresh",
                callback: instance.refresh,
            },
        }

        // 在 new Tab 中的子树不允许使用这个功能
        /* if (!dm.getCurrentTree().isGlobalTree()) {
             if(menu["umf"] !=== undefined ){
                 menu["umf"].disabled = true
             }
             if(menu["ufgs"] !== undefined){
                 menu["ufgs"].disabled = true
             }

         }*/

        return menu
    }

    /**
     * 叶节点的右键菜单
     */
    function leafNodeContentMenu() {
        let menu = {
            disMore: {
                name: cgb.translator.str("d_more_info"),
                icon: "fa-info-circle",
                callback: displayMoreInformation,
            },
            mk: {
                name: cgb.translator.str("mark_node"),
                callback: markOrUnmarkThisNode,
            },
            r: {
                name: cgb.translator.str("recolor"),
                icon: "fa-tint",
                callback: showRecolorDialog,
            },
        }
        return menu
    }

    /**
     * 初始化 SVG 各类标签组
     */
    function initGroups() {

        // 根标签，G 标签
        groups.root = svg.select("g#root")
        if (groups.root.empty()) groups.root = svg.append("g").attr("id", "root")

        // 背景网格
        groups.backgroundGrid = groups.root.select("g#bg-g")
        if (groups.backgroundGrid.empty()) groups.backgroundGrid = groups.root.append("g").attr('id', 'bg-g')

        // 虚拟连线组（不响应用户交互，用于一叉树失真修复）
        groups.vlink = groups.root.select("g#vlink-g")
        if (groups.vlink.empty())
            groups.vlink = groups.root.append("g")
                .attr("id", "vlink-g")
                .attr("fill", "none")
                .attr("stroke", "#000")

        // 连线组
        groups.link = groups.root.select("g#link-g")
        if (groups.link.empty())
            groups.link = groups.root.append("g")
                .attr("id", "link-g")
                .attr("fill", "none")
                .attr("stroke", "#000")

        groups.link.append("path").attr("id", "big-path").attr("class", "special")
            .attr("stroke", config.lineColor).attr("stroke-width", config.lineSize)

        // 节点组
        groups.node = groups.root.select("g#node-g")
        if (groups.node.empty())
            groups.node = groups.root.append("g")
                .attr("id", "node-g")
                .attr("stroke-width", config.nodeStrokeWidth)
                .attr("stroke", config.nodeStrokeColor)

        // 标签文字组
        groups.label = groups.root.select("g#label-g")
        if (groups.label.empty()) groups.label = groups.root.append("g").attr("id", "label-g")

        // 选择组
        groups.lineage = groups.root.select("g#lineage-g")
        if (groups.lineage.empty()) groups.lineage = groups.root.append("g").attr("id", "lineage-g").style("pointer-events", "none")

        // 选择组
        groups.select = groups.root.select("g#select-g")
        if (groups.select.empty()) groups.select = groups.root.append("g").attr("id", "select-g")

        // 标记组(折叠标记)
        groups.mark = groups.root.select("g#mark-g")
        if (groups.mark.empty()) groups.mark = groups.root.append("g").attr("id", "mark-g")

        groups.defs = svg.select("defs")
        if (groups.defs.empty()) groups.defs = svg.append("defs")

    }

    /**
     * 自定义 SVG 元素
     */
    function initDefs() {
        groups.defs.html(`

        <!-- 白色背景 -->
        <filter x="0" y="0" width="1" height="1" id="${c.ID_LABEL_TEXT_BG_WHITE}">
            <feFlood flood-color="white"/>
            <feComposite in="SourceGraphic" in2=""/>
        </filter>
    `)

        svg.append("symbol")
            .attr("id", "collapse-mark")
            .attr("viewBox", "0 0 1024 1024")
            .html(`
                <title>Collapsed</title>
                <circle cx="512" cy="512" r="420" fill="#ffffff"></circle>
                <path d="M512 85.333333C276.48 85.333333 85.333333 276.48 85.333333 512s191.146667 426.666667 426.666667 426.666667 426.666667-191.146667 426.666667-426.666667S747.52 85.333333 512 85.333333z m0 785.066667c-197.546667 0-358.4-160.853333-358.4-358.4s160.853333-358.4 358.4-358.4 358.4 160.853333 358.4 358.4-160.853333 358.4-358.4 358.4z"></path>
                <path d="M307.2 512m-59.733333 0a59.733333 59.733333 0 1 0 119.466666 0 59.733333 59.733333 0 1 0-119.466666 0Z"></path>
                <path d="M512 512m-59.733333 0a59.733333 59.733333 0 1 0 119.466666 0 59.733333 59.733333 0 1 0-119.466666 0Z"></path>
                <path d="M716.8 512m-59.733333 0a59.733333 59.733333 0 1 0 119.466666 0 59.733333 59.733333 0 1 0-119.466666 0Z"></path>
        `)
    }

    /**
     * 初始化布局，和一些七七八八
     */
    function initLayouts() {

        layouts = {
            // [c.LAYOUT_CIRCULAR]: new CircularLayout(instance, dm),  暂时隐藏圆形布局
            [c.LAYOUT_RECTANGULAR]: new RectangularLayout(instance, dm)
        }

        currentLayout = layouts[c.LAYOUT_RECTANGULAR]

        // 屏蔽原生的右键事件
        container
            .on("contextmenu", function (event) {
                d3.event.preventDefault();
            })
            .on("click", function () {
                if (dm.getCurrentTree().getCurrentSelect()) {
                    dm.getCurrentTree().setCurrentSelect(null)
                    groups.select.selectAll("*").remove()
                    cgb.event.emit(c.EB_NODE_SELECT_CHANGED, null)
                }
            })

        // groups.link.on("mousemove", function () {
        //     const x = d3.event.x
        //     const y = d3.event.y
        //     // const show = [], hide = []
        //     // dm.getCurrentTree().getTreeData().each(d => {
        //     //     let dis = Math.sqrt(Math.pow(Math.abs(x - d.x), 2) + Math.pow(Math.abs(y - d.y), 2));
        //     //     if (dis > 500) hide.push("#" + d.data.id)
        //     //     else show.push("#" + d.data.id)
        //     //
        //     // })
        //     // groups.link.selectAll(show.join(",")).style("display", null)
        //     // groups.link.selectAll(hide.join(",")).style("display", "none")
        // })

        tooltip = container.select(".tooltip-tree")
            .on("mouseover", function () {
                tooltip.interrupt().style("display", null)
            })
            .on("mouseout", function () {
                instance.hideTooltip()
            })

        tooltipLoadingDiv = container.select("#tooltip-loading")
        tooltipDataDiv = container.select("#tooltip-data")

        d3.select("#tree-nav-tabs a[data-name='Global Tree']").on("click", () => switchToTab('Global Tree'))
    }

    /**
     * 初始化放大缩小控件
     */
    function initZoom() {
        zoom.transform(svg, d3.zoomIdentity.scale(1).translate(0, 0))
        groups.root.attr("transform-origin", null)
        svg.call(zoom)
    }

    /**
     * 触发放大的回调
     */
    function zoomed() {
        if (d3.event.transform) {

            // 该方式缺少 rotate，不采用
            // rootG.attr("transform", d3.event.transform)

            // 由于 d3.event.transform 中不包含 rotate ，所以为了避免丢失 rotate 信息，此处封装了一下 Transform
            Utils.transformHelper(groups.root)
                .setScale(d3.event.transform.k, d3.event.transform.k)
                .setTranslate(d3.event.transform.x, d3.event.transform.y)
                .apply()

            currentZoomRatio = d3.event.transform.k
            log.debug("currentZoomRatio = ", currentZoomRatio)

            // 回调
            instance ? cgb.event.emit(c.EB_ZOOM, zoomScale.invert(d3.event.transform.k)) : null
        }
    }

    /**
     * 初始化比例尺
     */
    function initBranchScales() {
        // 采样时间比例尺
        scales[c.SCALE_COLLECTION_DATE] = d3.scaleTime()
        // mutation 比例尺
        scales[c.SCALE_MUTATION] = d3.scaleLinear()
        // divergence 比例尺
        scales[c.SCALE_DIVERGENCE] = d3.scaleLinear()
        // resetBranchScales()
    }

    /**
     * 重新设置比例尺
     */
    function resetBranchScales() {
        switch (dm.getCurrentSampleParam().getData().branchLengthType) {
            case c.BRANCH_LENGTH_TYPE_TIME:
                currentScaleType = c.SCALE_COLLECTION_DATE
                break
            case c.BRANCH_LENGTH_TYPE_MUTATION:
                currentScaleType = c.SCALE_MUTATION
                break
            case c.BRANCH_LENGTH_TYPE_DIVERGENCE:
                currentScaleType = c.SCALE_DIVERGENCE
                break
        }

        switch (currentScaleType) {
            case c.SCALE_COLLECTION_DATE:
                scales[c.SCALE_COLLECTION_DATE]
                    .domain(dm.getCurrentTree().getTreeStat().calc.collectionDateRange)
                    .range([config.height * currentZoomRatio, config.width * currentZoomRatio])
                break
            case c.SCALE_MUTATION:
                scales[c.SCALE_MUTATION]
                    .domain(dm.getCurrentTree().getTreeStat().calc.mutationSizeRange)
                    .range([config.height * currentZoomRatio, config.width * currentZoomRatio])
                break
            case c.SCALE_DIVERGENCE:
                scales[c.SCALE_DIVERGENCE]
                    .domain(dm.getCurrentTree().getTreeStat().calc.divergenceRange)
                    .range([config.height * currentZoomRatio, config.width * currentZoomRatio])
                break
        }

        log.debug("currentScaleType = ", currentScaleType)
        log.debug("currentScale.domain = ", scales[currentScaleType].domain())
        log.debug("currentScale.range = ", scales[currentScaleType].range())
    }

    /**
     * 重新获取当前窗口的宽度高度，设置给 SVG
     */
    function regainWidthAndHeight() {
        // 获取容器宽高
        config.width = container.node().getBoundingClientRect().width || 500
        config.height = container.node().getBoundingClientRect().height || 500
        // console.log("width:" + config.width, "height:" + config.height)
        svg.attr("width", config.width)
            .attr("height", config.height)
            .attr("viewBox", `0,0,${config.width},${config.height}`)
    }

    /**
     * 右键菜单-根据当前节点更新变异频率
     * @param itemKey
     * @param opt
     * @param e
     */
    function updateMutationFrequency(itemKey, opt, e) {
        const id = opt.$trigger.attr("id")
        dm.calcMutationRate(id)
    }

    /**
     * 右键菜单-根据根节点更新变异频率
     * @param itemKey
     * @param opt
     * @param e
     */
    function updateMutationFrequencyForGlobal(itemKey, opt, e) {
        dm.calcMutationRate(dm.getGlobalTree().getTreeData().data.id)
    }

    /**
     * 右键菜单-折叠当前节点
     * @param itemKey
     * @param opt
     * @param e
     */
    function collapse(itemKey, opt, e) {
        const id = Utils.safeId2id(opt.$trigger.attr("id"))
        dm.toggleCollapse(id)
    }

    /**
     * 右键菜单-升序排序
     * @param itemKey
     * @param opt
     * @param e
     */
    function sortUp(itemKey, opt, e) {
        const id = opt.$trigger.attr("id")
        dm.sortBranches(id, c.STR_SORT_ASC)
        instance.refresh()
    }

    /**
     * 右键菜单-降序排序
     * @param itemKey
     * @param opt
     * @param e
     */
    function sortDown(itemKey, opt, e) {
        const id = opt.$trigger.attr("id")
        dm.sortBranches(id, c.STR_SORT_DESC)
        instance.refresh()
    }

    /**
     * 右键菜单-选中或取消选中该节点
     * @param itemKey
     * @param opt
     * @param e
     */
    function markOrUnmarkThisNode(itemKey, opt, e) {
        const id = Utils.safeId2id(opt.$trigger.attr("id"))
        const param = dm.getCurrentSampleParam().getData()

        if (!param.selfSelectedNodes) {
            return
        }

        const idx = param.selfSelectedNodes.indexOf(id)
        if (idx === -1) {
            param.selfSelectedNodes.push(id)
        } else {
            param.selfSelectedNodes.splice(idx, 1)
        }
        cgb.event.emit(c.EB_VIEWING_TREE_CHANGED)
        dm.highlightBySelectedNodes()
        instance.refresh()
    }

    function selectOrUnselectDescendent(itemKey, opt, e) {
        const id = Utils.safeId2id(opt.$trigger.attr("id"))
        const param = dm.getCurrentSampleParam().getData()

        if (!param.descendantSelectedNode) {
            return
        }

        const idx = param.descendantSelectedNode.indexOf(id)
        if (idx === -1) {
            param.descendantSelectedNode.push(id)

            // 子代选中需要同时往 searchCriteria 添加一组为 false 的搜索记录
            param.searchCriteria.push("@" + id)
            param.isSearchCriteriaFiltered.push(false)

        } else {
            param.descendantSelectedNode.splice(idx, 1)
        }
        cgb.event.emit(c.EB_VIEWING_TREE_CHANGED)
        dm.highlightBySelectedNodes()
        instance.refresh()
    }

    function displayMoreInformation(itemKey, opt, e) {
        const id = Utils.safeId2id(opt.$trigger.attr("id"))
        cgb.event.emit(c.EB_DISPLAY_MORE_INFORMATION, id)
        dm.getMetaByID(id, true).then((meta, metaFormatted) => {
            cgb.event.emit(c.EB_DISPLAY_MORE_INFORMATION_DATA, meta, metaFormatted)
        })
    }

    function exportLeafInformation(itemKey, opt, e) {
        const id = Utils.safeId2id(opt.$trigger.attr("id"))
        dm.exportLeafInfoAsFile(id)
    }

    /**
     * 右键菜单-Show some subtree in new tab
     * @param itemKey
     * @param opt
     * @param e
     */
    function openInNewTab(itemKey, opt, e) {
        let id = opt.$trigger.attr("id")
        let cgbid = Utils.safeId2id(id)

        let node = dm.getCurrentTree().findById(id)
        if (!Utils.isInnerNode(node)) {
            // 如果尝试把叶节点在新标签页中打开，则将根节点指定到其父节点
            if (node.parent) {
                node = node.parent
                id = node.data.id
                cgbid = Utils.safeId2id(id)
            } else {
                console.error("you cannot open it")
                return
            }
        }

        let inheritParam = itemKey === "openAndInherit"

        dm.createTreeWithId(cgbid, inheritParam).then((newTree) => {
            d3.select("#tree-nav-tabs .nav-link.active").classed("active", false)
            let a = d3.select("#tree-nav-tabs")
                .insert("li", "#tabs-right-menu")
                .datum(newTree.getName())
                .attr("data-name", d => d)
                .attr("class", "nav-item")
                .append('a')
                .datum(newTree.getName())
                .attr('class', "nav-link active")
                .attr('data-toggle', "tab")
                .attr("data-name", d => d)
                .attr("href", "#")
                .on("click", switchToTab)

            a.append("span").attr("data-lang", "subtree").text(cgb.translator.str("subtree"))
            a.append("span").text(" " + newTree.getName())

            a.append("small")
                .on("click", closeTab)
                .attr("class", "text-danger font-12")
                .append("i")
                .attr("class", "fa fa-times  pl-2")

            switchToTab(newTree.getName())
        })
    }

    /**
     * 关闭某个标签页
     * @param treeName
     */
    function closeTab(treeName) {
        // console.log("closeTab", treeName)
        const prevTreeName = dm.deleteTreeByName(treeName)
        // console.log(prevTreeName)
        d3.select(`#tree-nav-tabs li[data-name="${treeName}"]`).remove()
        d3.select(`#tree-nav-tabs a[data-name="${prevTreeName}"]`).classed("active", true)
        dm.switchToTreeByName(prevTreeName)
        resetBranchScales()
        instance.refresh()
        d3.event.stopPropagation()
    }

    /**
     * 切换到某个标签页
     * @param treeName
     */
    function switchToTab(treeName) {
        d3.selectAll("#tree-nav-tabs .nav-link.active").classed("active", false)
        d3.select(`#tree-nav-tabs a[data-name="${treeName}"]`).classed("active", true)
        dm.switchToTreeByName(treeName)
        resetBranchScales()
        instance.refresh()
    }

    /**
     * 右键菜单-显示设置颜色的弹框
     * @param itemKey
     * @param opt
     * @param e
     */
    function showRecolorDialog(itemKey, opt, e) {
        const id = opt.$trigger.attr("id")
        $('#branch-recolor-id').val(id)
        $('.recolor').modal('show')
    }

    /**
     * 右键菜单-显示注释的对话框
     * @param itemKey
     * @param opt
     * @param e
     */
    function showAnnotationDialog(itemKey, opt, e) {
        const id = opt.$trigger.attr("id")
        $('#annotation-branch-id').val(id)
        $('.annotation').modal('show')
    }

    /**
     * 右键菜单-清楚注释效果
     * @param itemKey
     * @param opt
     * @param e
     */
    function clearAnnotation(itemKey, opt, e) {
        dm.clearAnnotations()
        instance.refresh()
    }

    /**
     * 右键菜单-清除高亮效果
     * @param itemKey
     * @param opt
     * @param e
     */
    function clearHighlight(itemKey, opt, e) {
        dm.clearAllHighlightAndMarked()
        instance.refresh()
        cgb.event.emit(c.EB_VIEWING_TREE_CHANGED)
    }

    function openLink(itemKey, opt, e) {
        const id = opt.$trigger.attr("id")
        const branch = dm.getCurrentTree.findById(id)
        if (branch.data.attr.link) {
            window.open(branch.data.attr.link)
        }
    }

    function refreshMutFreq(itemKey, opt, e) {
        dm.getGenomeMutFreqByID()
    }

    function UncollapseAllNodes(itemKey, opt, e) {
        dm.UncollapseAllNodes()
        cgb.refreshDmThenLm()
    }

    function selectDescendants(itemKey, opt, e) {
        dm.selectDescendants()
        cgb.refreshDmThenLm()
    }

    this.clearAllLineage = function () {
        groups.lineage.selectAll("*").remove()
        lineageShown = null
    }

    this.setLineageColor = function (lineageId, color) {
        groups.lineage.selectAll(`path[lineage-id=${lineageId}]`).attr("stroke", color)
    }

    this.setLineages = function (nodesAndColor) {
        this.clearAllLineage()

        let targetNotInThisTree = []
        // 复制 path
        nodesAndColor.forEach(it => {
            let node = dm.getCurrentTree().findById(Utils.id2safeId(it.cgbid))
            if (!node) {
                targetNotInThisTree.push(it.cgbid)
                return
            }
            let paths;
            if (node) {
                paths = node.ancestors().map(subNode => {
                    let n = groups.link.select("#" + subNode.data.id)
                    return n.empty() ? "" : n.attr("d")
                })
            } else {
                paths = []
            }
            it.d = paths.join(" ")
            if (!Utils.isInnerNode(node)) {
                it.cx = node.x
                it.cy = node.y
            }
        })

        if (targetNotInThisTree.length > 0) {
            console.log(`${targetNotInThisTree}, there are some cgbid not in current tree, dialog hinted`)
            new SampleMsgDialog({
                msg: cgb.translator.str("target_not_in_tree", targetNotInThisTree.map(x => "CGB" + x).join(",")),
                showPositiveBtn: false,
            })
            return
        }
        lineageShown = nodesAndColor

        // groups.select.append("path")
        //     .attr("id", node.data.id)
        //     .attr("fill", "none")
        //     .attr("d", paths.join(" "))
        //     .attr("stroke", config.selectedColor)
        //     .attr("stroke-width", 4)
        //
        // // 如果有点的话，点也画出来
        // let circle = groups.node.select("#" + node.data.id)
        // if (!circle.empty()) {
        //     groups.select.append("circle")
        //         .attr("id", node.data.id)
        //         .attr("fill", config.selectedColor)
        //         .attr("r", 5)
        //         .attr("cx", node.x)
        //         .attr("cy", node.y)
        // }

        let pathUpdate = groups.lineage.selectAll("path").data(nodesAndColor)
        let pathExit = pathUpdate.exit()
        let pathEnter = pathUpdate.enter()

        pathExit.remove()
        pathEnter = pathEnter.append("path")

        // pathEnter.attr("lineage-id", d => d.id)
        // .on("mouseover", (d) => {
        //     groups.select.select("path").attr("stroke-width", 6)
        //     groups.select.select("circle").attr("r", 7)
        //     instance.showTooltip(d)
        // })
        // .on("mouseout", () => {
        //     groups.select.select("path").attr("stroke-width", 4)
        //     groups.select.select("circle").attr("r", 5)
        //     instance.hideTooltip()
        // })

        for (let it of [pathUpdate, pathEnter]) {
            it.attr("lineage-id", x => x.id)
                .attr("fill", "none")
                .attr("d", x => x.d)
                .attr("stroke", x => x.color)
                .attr("stroke-width", 3)
        }

        let nodeUpdate = groups.lineage.selectAll("circle").data(nodesAndColor.filter(it => it.hasOwnProperty("cx")))
        let nodeExit = nodeUpdate.exit()
        let nodeEnter = nodeUpdate.enter()

        nodeExit.remove()
        nodeEnter = nodeEnter.append("circle")
        for (let it of [nodeUpdate, nodeEnter]) {
            it.attr("id", x => x.id)
                .attr("fill", x => x.color)
                .attr("r", 5)
                .attr("cx", x => x.cx)
                .attr("cy", x => x.cy)
        }

        // a.attr("current-select-id", d => d.data.id)
        //     .on("mouseover", (d) => {
        //         groups.select.select("path").attr("stroke-width", 6)
        //         groups.select.select("circle").attr("r", 7)
        //         instance.showTooltip(d)
        //     })
        //     .on("mouseout", () => {
        //         groups.select.select("path").attr("stroke-width", 4)
        //         groups.select.select("circle").attr("r", 5)
        //         instance.hideTooltip()
        //     })

        // if (node.children !== undefined) {
        //     $.contextMenu({
        //         selector: '#select-g path,#select-g circle',
        //         build: function () {
        //             return {
        //                 items: innerNodeContentMenu(),
        //                 events: {
        //                     show: function (options) {
        //                         instance.hideTooltip(0)
        //                         return true
        //                     }
        //                 }
        //             }
        //         }
        //     })
        // }
    }


    /**
     * 【所有布局共用函数】
     *
     */
    function createCommonFunctions() {

        /**
         * 文字标签大小
         * @param d
         * @returns number
         */
        function labelSize(d) {
            d = d.target
            if (d.data.custom && d.data.custom.lf) return d.data.custom.lf * config.labelSize
            else if (config.labelSize) return config.labelSize
            else return 28
        }

        /**
         * 文字标签颜色
         * @param d
         * @returns {string|*}
         */
        function labelColor(d) {
            d = d.target
            if (d.data.custom && d.data.custom.lc) return d.data.custom.lc
            else if (config.labelColor) return config.labelColor
            else return "#000000"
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
         * 文字标签的 X 坐标
         * @param d
         * @returns {number}
         */
        function labelX(d) {
            return (d.target.x + d.source.x) / 2
        }

        /**
         * 文字标签的 Y 坐标
         * @param d
         * @returns {number}
         */
        function labelY(d) {
            return d.target.y
        }

        /**
         * 文字标签鼠标移出事件
         * @param d
         */
        function labelMouseout(d) {
            instance.hideTooltip();
        }

        /**
         * 文字标签鼠标移入事件
         * @param d
         */
        function labelMouseover(d) {
            instance.showTooltip(d.target)
        }

        /**
         * alignToTip 连线的颜色
         * @param node
         * @returns {string|*}
         */
        function alignToTipLineStroke(node) {
            if (node.data.custom && node.data.custom.hasOwnProperty("nc")) return node.data.custom.nc
            else return config.alignToTipLineColor
        }

        /**
         * 连线透明度
         * @param d
         * @returns {number}
         */
        function lineStrokeOpacity(d) {
            return d.target.data.isFiltered ? .1 : .5
        }

        /**
         * 连线颜色
         * @param node
         * @returns {string|*}
         */
        function lineColor(node) {
            node = node.target
            if (node.data.isOutGroup) return config.outgroupColor
            else if (node.data.isFiltered) return config.filteredColor
            else if (node.data.isMatched && node.children !== undefined) return config.innerNodeMatchedColor
            else if (node.data.isHighlight) return config.highlightColor
            else if (config.highlightStrategy === 'NORMAL' && node.data.custom && node.data.custom.nc) return node.data.custom.nc
            else if (config.highlightStrategy === 'GRAY_OTHER') return config.highlightGrayOtherColor
            else if (config.lineColor) return config.lineColor
            else return "#000000"
        }

        /**
         * 连线大小
         * @param node
         * @returns {number}
         */
        function lineSize(node) {
            node = node.target
            if (node.data.custom && node.data.custom.lf) return node.data.custom.lf * config.lineSize
            else if (config.lineSize) return config.lineSize
            else return 1
        }

        /**
         * 连线是否虚线
         * @param node
         * @returns {string|*}
         */
        function lineDash(node) {
            node = node.target
            if (node.data.isOutGroup) return config.outGroupDash
            else if (node.data.custom && node.data.custom.ls) return node.data.custom.ls
            else return null
        }

        /**
         * 节点大小
         * @param node
         * @returns {number}
         */
        function nodeSize(node) {
            if (node.data.custom && node.data.custom.nf) return node.data.custom.nf * config.nodeSize
            else if (config.nodeSize) return config.nodeSize
            else return 3
        }

        /**
         * 节点颜色
         * @param node
         * @returns {string|*}
         */
        // function nodeColor(node) {
        //     // console.log("nodeColor", node)
        //     if (node.data.isOutGroup) return "#000000"
        //     else if (node.data.isMatched && node.children !== undefined) return config.innerNodeMatchedColor
        //     else if (node.data.isHighlight) return config.highlightColor
        //     else if (node.data.custom && node.data.custom.nc) return node.data.custom.nc
        //     else if (config.nodeColor) return config.nodeColor
        //     else return "#000000"
        // }

        /**
         * 节点颜色（并且考虑高亮策略）
         * @param node
         * @returns {string|*}
         */
        function nodeColor(node) {
            if (node.data.isOutGroup) return "#000000"
            else if (node.data.isMatched && node.children !== undefined) return config.innerNodeMatchedColor
            else if (node.data.isHighlight) return config.highlightColor
            else if (config.highlightStrategy === 'NORMAL' && node.data.custom && node.data.custom.nc) return node.data.custom.nc
            else if (config.highlightStrategy === 'GRAY_OTHER') return config.highlightGrayOtherColor
            else if (config.nodeColor) return config.nodeColor
            else return "#000000"
        }

        /**
         * 节点鼠标移入事件
         * @param node
         */
        function nodeMouseOver(node) {

            if (node.data.isHighlight) {
                d3.select(`circle#${node.data.id}`)
                    .style("animation-play-state", "paused")
            }

            node.ancestors().forEach(node => {
                let id = node.data.id
                d3.select(`circle#${id},use#${id}`).attr("fill", config.mouseHoverColor)
                d3.select("path#" + id)
                    .attr("stroke", config.mouseHoverColor)
                    .attr("stroke-opacity", 1)
            })
            instance.showTooltip(node)
        }

        /**
         * 节点鼠标移出事件
         * @param node
         */
        function nodeMouseOut(node) {

            if (node.data.isHighlight) {
                d3.select(`circle#${node.data.id}`)
                    .style("animation-play-state", null)
            }

            node.ancestors().forEach(node => {
                let id = node.data.id
                d3.select(`circle#${id},use#${id}`).attr("fill", nodeColor)
                d3.select("path#" + id)
                    .attr("stroke", lineColor)
                    .attr("stroke-opacity", lineStrokeOpacity)
            })
            instance.hideTooltip()
        }

        /**
         * 节点点击事件
         * @param node
         */
        function nodeClick(node) {
            dm.getCurrentTree().setCurrentSelect(node)
            drawSelectedMask(node)
            if (d3.event) d3.event.stopPropagation()
            cgb.event.emit(c.EB_NODE_CLICK, node)
            cgb.event.emit(c.EB_NODE_SELECT_CHANGED, node)
        }

        /**
         * 画选中节点的遮罩
         * @param node
         */
        function drawSelectedMask(node) {
            groups.select.selectAll("*").remove()

            // 复制 path
            let paths = []
            node.ancestors().forEach(node => {
                let n = groups.link.select("#" + node.data.id)
                if (n.empty()) return
                paths.push(n.attr("d"))
            })

            groups.select.append("path")
                .attr("id", node.data.id)
                .attr("fill", "none")
                .attr("d", paths.join(" "))
                .attr("stroke", config.selectedColor)
                .attr("stroke-width", 4)

            // 如果有点的话，点也画出来
            let circle = groups.node.select("#" + node.data.id)
            if (!circle.empty()) {
                groups.select.append("circle")
                    .attr("id", node.data.id)
                    .attr("fill", config.selectedColor)
                    .attr("r", 5)
                    .attr("cx", circle.attr('cx'))
                    .attr("cy", circle.attr('cy'))
            }

            groups.select
                .datum(node)
                .attr("current-select-id", d => d.data.id)
                .on("mouseover", (d) => {
                    groups.select.select("path").attr("stroke-width", 6)
                    groups.select.select("circle").attr("r", 7)
                    instance.showTooltip(d)
                })
                .on("mouseout", () => {
                    groups.select.select("path").attr("stroke-width", 4)
                    groups.select.select("circle").attr("r", 5)
                    instance.hideTooltip()
                })

            // 根据是否叶节点，给出不同的右键菜单框
            let menu = node.children !== undefined ? innerNodeContentMenu : leafNodeContentMenu;
            $.contextMenu('destroy', '#select-g path,#select-g circle');
            $.contextMenu({
                selector: '#select-g path,#select-g circle',
                build: function () {
                    return {
                        items: menu(),
                        events: {
                            show: function (options) {
                                instance.hideTooltip(0)
                                return true
                            }
                        }
                    }
                }
            })
        }

        /**
         * 绘制节点
         */
        function drawNodes() {
            // console.time("[耗时]绘制节点")

            let highlightNodes = []
            let normalNodes = []
            dm.getCurrentTree().getTreeData().descendants().forEach(d => {
                    if (d.data.isHighlight) {
                        highlightNodes.push(d)
                        return
                    }

                    // 加判断是否为叶子节点，只显示叶子节点的node。
                    if (d.children === undefined) {
                        if (!d.data.isFiltered && !d.data.isCollapse && !d.invisible) {
                            normalNodes.push(d);
                        }
                    } else if (d.data.isMatched) {
                        // 但是，如果内节点也被匹配上了的话，内节点也需要显示
                        normalNodes.push(d);
                    }
                }
            )

            // 过滤掉被过滤的数据
            let nodeUpdate = groups.node
                .selectAll("circle")
                .data(normalNodes)
            let nodeExit = nodeUpdate.exit()
            let nodeEnter = nodeUpdate.enter()

            nodeExit.remove()
            nodeEnter = nodeEnter.append("circle")

            nodeEnter.on("mouseover", nodeMouseOver)
                .on("mouseout", nodeMouseOut)
                .on("click", nodeClick)

            for (let it of [nodeUpdate, nodeEnter]) {
                it.attr("fill", nodeColor)
                    .attr("r", nodeSize)
                    .attr("id", d => d.data.id)
                    .attr("cx", d => d.x)
                    .attr("cy", d => d.y)
                    .attr("class", null)
            }

            // 再绘制高亮的节点
            if (highlightNodes.length > 0) {
                let higClass = highlightNodes.length < highlightNodesAnimationLimit ? "hh" : "hh-s"
                groups.node.selectAll("x-null")
                    .data(highlightNodes).enter()
                    .append("circle")
                    .on("mouseover", nodeMouseOver)
                    .on("mouseout", nodeMouseOut)
                    .on("click", nodeClick)
                    .attr("fill", nodeColor)
                    .attr("r", nodeSize)
                    .attr("id", d => d.data.id)
                    .attr("cx", d => d.x)
                    .attr("cy", d => d.y)
                    .attr("class", higClass)
            }

            // console.timeEnd("[耗时]绘制节点")
        }

        /**
         * 绘制标记（折叠标记...）
         */
        function drawMarks() {

            const collapseNodes = dm.getCurrentTree().getTreeData().descendants().filter(d => d.data.isCollapse)

            let u = groups.mark.selectAll("use.mark").data(collapseNodes)
            u.exit().remove()
            let e = u.enter()

            const markSize = 30

            e = e.append("use")
                .attr("class", "mark")
                .attr("width", markSize)
                .attr("height", markSize)

            e.on("mouseover", nodeMouseOver)
                .on("mouseout", nodeMouseOut)
                .on("click", nodeClick)

            for (let it of [u, e]) {
                it.attr("xlink:href", "#collapse-mark")
                    .attr("id", d => d.data.id)
                    .attr("x", d => d.x)
                    .attr("y", d => d.y)
                    .attr("fill", nodeColor)
                    .attr("transform", `translate(${-markSize / 2},${-markSize / 2})`)
            }
        }

        /**
         * 绘制节点之间的连线
         */
        function drawLines(genLinePathFunc) {
            // console.time("[耗时]绘制连线")
            let linkUpdate = groups.link.selectAll("path:not([class=special])")
                .data(dm.getCurrentTree().getTreeData().links().filter(d => !d.target.invisible))
            let linkExit = linkUpdate.exit()
            let linkEnter = linkUpdate.enter()

            linkExit.remove()
            linkEnter = linkEnter.append("path")

            let bigPath = []

            for (let it of [linkUpdate, linkEnter]) {
                it.on("mouseover", function (d) {
                    if (!d.target.data.isFiltered) {
                        nodeMouseOver(d.target)
                    }
                }).on("mouseout", function (d) {
                    if (!d.target.data.isFiltered) {
                        nodeMouseOut(d.target)
                    }
                }).on("click", function (d) {
                    if (!d.target.data.isFiltered) {
                        nodeClick(d.target)
                    }
                })
                it.attr("d", d => {
                    let pa = genLinePathFunc(d)
                    // bigPath.push(pa)
                    return pa
                })
                    .attr("id", d => d.target.data.id)
                    .attr("stroke-width", lineSize)
                    .attr("stroke", lineColor)
                    .attr("stroke-dasharray", lineDash)
                    .attr("stroke-opacity", lineStrokeOpacity)
                    .attr("is_leaf", d => d.target.data.is_leaf)
                // .style("display", d => {
                //     const special = d.target.data.isOutGroup
                //     return special ? null : "none"
                // })
            }

            // groups.link.select("path#big-path").attr("d", bigPath.join(" "))
            // console.timeEnd("[耗时]绘制连线")

            // -------- 绘制由于一叉树失真的辅助线
            // 如果辅助线长度小于 4 像素，就不画了，太小了没意义看不到
            let vlinkUpdate = groups.vlink.selectAll("path")
                .data(dm.getCurrentTree().getTreeData().descendants()
                    .filter(d => d.children && d.children.length === 1 && d.data.attr.numOfChildren !== 1 && d.y - d.cladeUpBound > 4))
            let vlinkExit = vlinkUpdate.exit()
            let vlinkEnter = vlinkUpdate.enter()

            vlinkExit.remove()
            vlinkEnter = vlinkEnter.append("path")

            for (let it of [vlinkUpdate, vlinkEnter]) {
                it.on("mouseover", function (d) {
                    d3.select(this).attr("stroke-opacity", .28)
                })
                    .on("mouseout", function (d) {
                        d3.select(this).attr("stroke-opacity", .5)
                    })
                    .attr("d", d => `M${d.x},${d.y} L${d.x},${d.cladeUpBound}`)
                    .attr("stroke-width", config.lineSize)
                    .attr("stroke", nodeColor)
                    // .attr("stroke-dasharray", lineDash)
                    .attr("stroke-opacity", .5)
            }
        }

        /**
         * 绘制根节点的连线
         */
        function drawRootLine(genLinePathFunc) {
            const root = dm.getCurrentTree().getTreeData()
            const data = [{
                source: null,
                target: root,
            }]

            let rootLineUpdate = groups.link.selectAll("path[data-t=root]").data(data)
            let rootLineExit = rootLineUpdate.exit()
            let rootLineEnter = rootLineUpdate.enter()

            rootLineExit.remove()
            rootLineEnter = rootLineEnter.append("path")
                .attr("data-t", "root")
                .attr("class", "special")
                .attr("id", root.data.id)

            for (let it of [rootLineUpdate, rootLineEnter]) {
                it.attr("d", genLinePathFunc)
                    .attr("stroke-width", lineSize)
                    .attr("stroke", lineColor)
                    .on("mouseover", function (d) {
                        if (!d.target.data.isFiltered) nodeMouseOver(d.target)
                    })
                    .on("mouseout", function (d) {
                        if (!d.target.data.isFiltered) nodeMouseOut(d.target)
                    })
                    .on("click", function (d) {
                        if (!d.target.data.isFiltered) nodeClick(d.target)
                    })
            }
        }

        /**
         * 移除根节点的连线
         */
        function removeRootLine() {
            let rootLine = groups.link.select("path[data-t=root]")
            if (!rootLine.empty()) {
                rootLine.remove()
            }
        }

        function drawAlignToTipLines(x1Function, y1Function) {
            let alignLineUpdate = groups.link.selectAll("line.att")
                .data(dm.getCurrentTree().getTreeData().leaves().filter(d => !d.data.isFiltered && !d.invisible))
            let alignLineExit = alignLineUpdate.exit()
            let alignLineEnter = alignLineUpdate.enter()

            alignLineExit.remove()
            alignLineEnter = alignLineEnter.append("line").attr("class", "att")

            /**
             * 起始点坐标其实就是叶子节点的坐标
             * 结束点的坐标需要根据起始点的角度和最大半径值来计算
             */
            for (const it of [alignLineUpdate, alignLineEnter]) {
                it.attr("stroke", alignToTipLineStroke)
                    .attr("stroke-width", config.alignToTipLineWidth)
                    .attr("stroke-dasharray", config.alignToTipLineDash)
                    .attr("x2", d => d.x)
                    .attr("y2", d => d.y)
                    .attr("x1", x1Function)
                    .attr("y1", y1Function)
            }
        }

        function removeAlignToTipLines() {
            groups.link.selectAll("line.att").remove()
        }

        /**
         * 绘制文字标签
         */
        function drawLabels() {
            let labelUpdate = groups.label.selectAll("text")
                .data(dm.getCurrentTree().getTreeData().links().filter(d => !d.target.invisible))

            let labelExit = labelUpdate.exit()
            let labelEnter = labelUpdate.enter()

            labelExit.remove()
            labelEnter = labelEnter.append("text").attr("class", c.CSS_LABEL_TEXT)

            labelEnter.on("mouseover", labelMouseover)
                .on("mouseout", labelMouseout)

            for (let it of [labelUpdate, labelEnter]) {
                it.attr("x", labelX)
                    .attr("y", labelY)
                    .attr("font-size", labelSize)
                    .attr("font-weight", labelColor)
                    .attr("text-anchor", "middle")
                    .attr("fill", "#969696")
                    .attr("font-size", "10px")
                    .text(labelText)
            }
        }

        /**
         * 移除文字标签
         */
        function removeLabels() {
            groups.label.selectAll("*").remove()
        }

        return {
            /**
             * 函数末尾的 P 标志，表示该函数为 Promise
             */
            drawNodesP: () => Utils.functionToPromise(drawNodes),
            drawMarksP: () => Utils.functionToPromise(drawMarks),
            drawLinesP: (genLinePathFunc) => Utils.functionToPromise(() => drawLines(genLinePathFunc)),
            drawRootLineP: (genLinePathFunc) => Utils.functionToPromise(() => drawRootLine(genLinePathFunc)),
            removeRootLineP: () => Utils.functionToPromise(removeRootLine),
            drawAlignToTipLinesP: (x1Function, y1Function) => Utils.functionToPromise(() => drawAlignToTipLines(x1Function, y1Function)),
            removeAlignToTipLinesP: () => Utils.functionToPromise(removeAlignToTipLines),
            handleLabelsP: () => (sw.label ? Utils.functionToPromise(drawLabels) : Utils.functionToPromise(removeLabels)),
            drawSelectedMask: () => {
                let s = dm.getCurrentTree().getCurrentSelect()
                s ? drawSelectedMask(s) : groups.select.selectAll("*").remove()
            },
            drawLineageMask: () => {
                lineageShown ? instance.setLineages(lineageShown) : null
            },
            nodeClick: (node) => nodeClick(node)
        }
    }

    // Init something ----------------------------------------------------------------------------------------

    regainWidthAndHeight()
    initGroups()
    initDefs()
    initLayouts()
    initZoom()
    initBranchScales()
}