/**
 * 数据管理器
 *
 * @author Yang Xiao
 * @constructor
 */
function DataManager() {
    'use strict';

    let instance = this, service = new Worker("assets/js/workers/data-service-worker.js"),
        globalTreeName = "Global Tree",
        currentTreeName = globalTreeName,                           // 当前使用的 tree 的名称，Entire Tree 表示默认最大的 tree
        trees = {},                                                 // 所有打开的 tree
        treeIdIndex = 1,                                            // tree 名称累加器
        treeIdIndexOrder = [currentTreeName,],                      // 记录 tree 打开的顺序，当关闭某个 tree 时，打开前一次的 tree
        filterFunctions = {},                                       // 数据过滤方法
        colorSchema = {},                                           // 着色方案
        // currentColorSchemaName = c.COLOR_SCHEMA_COLLECTION_DATE,    // 当前使用的着色方案名称
        lineageTypeData = null,
        leafFinalStates = null,
        genomeData = null,
        popularMutation = {},                                       // 热门突变
        listeners = {},                                             // 监听器
        countries = [],                                             // 国家表
        countryCodeMapping = {},                                    // 国家代码对照表 1 > USA
        regionsCountryMapping = {},
        clearSVGData = [],
        wholeStat = {},
        maxLeaves = 100                                             // 最多能展示的标签

    Object.assign(this, {
        setLineageTypeData: (d) => lineageTypeData = d,
        getLineageTypeData: () => lineageTypeData,
        setLeafFinalStates: (d) => leafFinalStates = d,
        getLeafFinalStates: () => leafFinalStates,
        setGenomeData: (d) => genomeData = d,
        getLineageTypesInTree: () => trees[currentTreeName].lineageTypes,
        getFilterFunctions: () => filterFunctions,
        getColorSchema: () => colorSchema,
        getCurrentTree: () => trees[currentTreeName],
        getCurrentSampleParam: () => trees[currentTreeName].getSampleParam(),
        refreshData: () => trees[currentTreeName].refreshData(),
        getGlobalTree: () => trees[globalTreeName],
        setCountries: (d) => countries = d,
        setPopularMutation: (d) => popularMutation = d,
        getCountries: () => countries,
        getRegionsCountryMapping: () => regionsCountryMapping,
        setClearSVGData: (d) => clearSVGData = d,
        getClearSVGData: () => clearSVGData,
        setWholeStat: (d) => wholeStat = d,
        getWholeStat: () => wholeStat,
        getMaxLeaves: () => maxLeaves
    })

    /**
     * tree 封装
     * @param name_
     * @param sampleParam_
     * @constructor
     */
    function Tree(name_, sampleParam_) {
        'use strict';

        const name = name_;                                                  // 名称

        let updatedOn = null,                                                // 数据上传时间
            totalSequence = null,
            isThereAnOutgroup = false,                                       // 树中是否存在外群
            outgroupBranchBackup = null,                                     // 外群分支备份
            id2Node = null,                                                  // ID > 节点的关系映射表
            tree = null,                                                     // 树
            stat = {},                                                       // 树的统计信息
            selected = null,                                                 // 树中选中的节点
            useOutgroupTree = true,                                          // 是否使用包含外群的树
            sampleParam = sampleParam_,                                      //
            searchedNodes = [],                                              // 搜索到的节点
            // 当前树使用的着色器（CGB2.0中分支长度如果不是时间的话，是不支持时间上色的，不能全局共用同一个染色器，所以着色器配置需跟随树走）
            currentColorSchemaName = c.COLOR_SCHEMA_COUNTRIES_AND_REGIONS,
            isLeafsLoaded = false                                            // 叶子名称是否已加载

        Object.assign(this, {
            getName: () => name,
            getTreeStat: () => stat,
            getSampleParam: () => sampleParam,
            findById: (id) => id2Node[id],
            isThereAnOutgroup: () => isThereAnOutgroup,
            getCurrentSelect: () => selected,
            setCurrentSelect: (node) => selected = node,
            setUseOutgroupTree: (bool) => useOutgroupTree = bool,
            isGlobalTree: () => name === globalTreeName,
            getUpdatedOn: () => updatedOn,
            getTotalSequence: () => totalSequence,
            getSearchedNodes: () => searchedNodes,
            clearSearchedNodes: () => searchedNodes = [],
            getIsLeafsLoaded: () => isLeafsLoaded,
            setIsLeafsLoaded: (bool) => isLeafsLoaded = bool,
            getColorSchemaName: () => currentColorSchemaName,
            setColorSchemaName: (name) => currentColorSchemaName = name,
        })

        this.getTreeData = function () {
            if (useOutgroupTree) {
                if (outgroupBranchBackup) {
                    tree.children.unshift(outgroupBranchBackup)
                    outgroupBranchBackup = null
                }
            } else {
                if (!outgroupBranchBackup) {
                    for (const child of tree.children) {
                        if (child.data.isOutGroup) {
                            outgroupBranchBackup = child
                            break
                        }
                    }
                    tree.children.splice(tree.children.indexOf(outgroupBranchBackup), 1)
                }
            }
            return tree
        }

        this.refreshData = function () {
            // 用户手动触发搜索操作之后，将高亮策略重置为默认策略
            if (cgb.lm.getConfig().userSearchedCount > 0) {
                cgb.lm.getConfig().highlightStrategy = cgb.lm.getConfig().highlightStrategyDefault
            }
            cgb.lm.getConfig().userSearchedCount += 1

            let this_ = this
            cgb.contr.setDataLoadingHint("Requesting...", c.DATA_LOADING_REQUESTING)

            // 触发新的抽样树时，清空掉 lineage 图层。抽样算法无法保证抽样结果中存在当前计算出来的 trace 结果。所以让用户再次手动触发 trace 更妥当
            cgb.lm.clearAllLineage()

            return new Promise((resolve, reject) => {

                let httpRequest = new XMLHttpRequest();
                httpRequest.responseType = 'blob';
                httpRequest.open('POST', appInfo.apiHost + "/tree/sample", true);
                //设置请求头 注：post方式必须设置请求头（在建立连接后设置请求头）
                httpRequest.setRequestHeader("Content-type", "application/json");

                // 监听下载进度
                httpRequest.addEventListener('progress', function (evt) {
                    let percent = Math.round(evt.loaded / evt.total * 100);
                    if (percent % 2 === 0) {
                        cgb.contr.setDataLoadingHint("Requesting... " + percent + "%")
                    }
                });
                httpRequest.addEventListener('error', (e) => cgb.event.emit(c.EB_REQ_OR_PARSE_ERROR, cgb.translator.str("S0016")) && reject())
                httpRequest.addEventListener('timeout', (e) => cgb.event.emit(c.EB_REQ_OR_PARSE_ERROR, cgb.translator.str("S0016")) && reject())

                httpRequest.onreadystatechange = function () {
                    this_.parseApiResult(httpRequest, resolve, reject)
                };

                httpRequest.send(JSON.stringify(sampleParam.getData())); //发送请求 将json写入send中
            })
        }

        this.parseApiResult = function (httpRequest, callback, errCallback) {

            if (httpRequest.readyState !== 4 || httpRequest.status !== 200) {
                return
            }
            cgb.contr.setDataLoadingHint("Parsing...")
            let this_ = this
            JSZip.loadAsync(httpRequest.response, {
                optimizedBinaryString: true
            }).then(res => {

                let files = Object.values(res.files).filter(x => !x.dir)
                let fileNames = files.map(x => x.name)
                let fileContents = files.map(x => res.file(x.name).async('string'))

                let unzip_files = {}
                Promise.all(fileContents).then(unzip_values => {
                    for (let i = 0; i < fileNames.length; i++) {
                        unzip_files[fileNames[i]] = unzip_values[i].trim()
                    }

                    cgb.contr.setDataLoadingHint("Building...")

                    log.debug("Result of /tree/sample:", unzip_files)

                    let mainDataFileName = "mainDataFile.txt"
                    let returnedStateFileName = "returnedState.json"
                    let tracingFileName = "tracing.json"
                    let tracingStateFileName = "tracingState.json"
                    let coldChainFileName = "coldChain.json"
                    let informationFileName = "information.json"

                    let parsedStat = parseReturnedState(unzip_files[returnedStateFileName])

                    if (!parsedStat) return;

                    if (!unzip_files.hasOwnProperty(mainDataFileName)) {
                        let msg = (parsedStat && parsedStat["information"]) ? parsedStat["information"] : "unknown error"
                        cgb.event.emit(c.EB_RETURNED_EMPTY_TREE, msg)
                        if (name === instance.getCurrentTree().getName()) {
                            cgb.event.emit(c.EB_VIEWING_TREE_CHANGED)
                        }
                        return
                    }

                    let appendOutGroup = name === globalTreeName
                    let parsedDat = parseTreeData2(unzip_files[mainDataFileName], appendOutGroup, this_)
                    log.debug("Tree parsed:", parsedStat)

                    isLeafsLoaded = false
                    tree = parsedDat.tree
                    id2Node = parsedDat.id2Node
                    updatedOn = parsedDat.updatedOn
                    totalSequence = parsedDat.totalSequence
                    isThereAnOutgroup = parsedDat.isThereAnOutgroup

                    // 记录接口返回的统计信息
                    stat.returned = {
                        collectionDateRange: [parsedStat.collectionDateStart, parsedStat.collectionDateEnd],
                        ageRange: [parsedStat.ageMin, parsedStat.ageMax,],
                    }

                    // 记录自己统计出来的信息
                    stat.calc = {
                        collectionDateRange: parsedDat.collectionDateRange,
                        divergenceRange: parsedDat.divergenceRange,
                        mutationSizeRange: parsedDat.mutationSizeRange,
                    }

                    searchedNodes = parsedStat.searchedNodes || []

                    // 如果当前是搜索操作，但是没搜到任何结果
                    if (sampleParam.isSearchAction() && searchedNodes.length === 0) {
                        cgb.event.emit(c.EB_NO_ANY_SEARCHED)
                    }

                    // param 中仅需记录首次服务端返回的统计信息
                    sampleParam.setFirstReturnedStateIfNone(parsedStat)

                    if (name === instance.getCurrentTree().getName()) {
                        cgb.event.emit(c.EB_VIEWING_TREE_CHANGED)
                    }

                    log.debug("Tree stat:", stat)

                    // 需要根据新数据更新着色器，使用新着色器对数据上色
                    if (sampleParam.getData().branchLengthType === c.BRANCH_LENGTH_TYPE_TIME) {
                        Object.values(colorSchema).forEach(it => it.update(stat))
                    } else {
                        for (let cs_name in colorSchema) {
                            if (cs_name === c.COLOR_SCHEMA_COLLECTION_DATE) {
                                // 分支类型非 Time 时，缺少时间信息，无法 update 对应的 colorSchema
                                continue
                            }
                            colorSchema[cs_name].update(stat)
                        }
                    }

                    applyColor(this_)

                    instance.highlightBySelectedNodes(this_)

                    // 将其他附加文件扔给下游处理
                    let otherData = {}
                    if (unzip_files.hasOwnProperty(tracingFileName)) {
                        otherData["tracing"] = unzip_files[tracingFileName]
                    }
                    if (unzip_files.hasOwnProperty(tracingStateFileName)) {
                        otherData["tracingState"] = unzip_files[tracingStateFileName]
                    }
                    if (unzip_files.hasOwnProperty(coldChainFileName)) {
                        otherData["coldChain"] = unzip_files[coldChainFileName]
                    }
                    if (unzip_files.hasOwnProperty(informationFileName)) {
                        otherData["information"] = unzip_files[informationFileName]
                    }
                    callback(otherData)
                }).catch((e) => console.trace(e) || cgb.event.emit(c.EB_REQ_OR_PARSE_ERROR, "Data parse failed") && errCallback(e))
            }).catch((e) => console.trace(e) || cgb.event.emit(c.EB_REQ_OR_PARSE_ERROR, "Data stream decompression failed") && errCallback(e));

        }

        this.getLeavesName = function () {
            cgb.event.emit(c.EB_LOADING_LEAFS)

            let promises = this.getTreeData().leaves().map(leaf => {
                return new Promise((resolve, reject) => {
                    $.ajax({
                        url: appInfo.apiHost + "/tree/nodeinfo",
                        data: {"CGBID": Utils.safeId2id(leaf.data.id)},
                        cache: false,
                        success: function (meta) {
                            leaf.data.name = meta["strainName"] || ""
                            resolve()
                        },
                        error: reject
                    })
                })
            })

            return Promise.all(promises).then(() => {
                return new Promise((resolve, reject) => {
                    isLeafsLoaded = true
                    cgb.event.emit(c.EB_LOADING_LEAFS_DONE)
                    resolve()
                })
            }).catch((e) => cgb.event.emit(c.EB_REQ_OR_PARSE_ERROR, "Request failed"))
        }

    }

    /**
     * 每棵树对应的参数封装
     * @constructor
     */
    function SampleParam(_data) {
        let dat = _data,                          // 实际数据
            firstReturnedState = null             // 首次 sample 接口返回的信息
        ;

        this.getDefault = function () {
            return {
                width: 500,  // 画布宽度（后端抽样依赖参数）
                height: 500, // 画布高度（后端抽样依赖参数）
                cgbid: "CGB1.3",
                // cgbid: "6594023.6601168",
                zip: true, // 返回流中的压缩方式是zip还是xz。
                xDensity: env.xDensity,
                yDensity: env.yDensity,
                searchCriteria: [],
                isSearchCriteriaFiltered: [],
                hasDoneSexFilter: false,
                sexSelect: null,
                hasDoneDateFilter: false, // boolean，指示是否进行了日期过滤。如果前一个游标为最小值，后一个游标为最大值则设置为false，否则为true。
                dateStart: null, // 采用yyyy-MM-dd的格式，起始日期
                dateEnd: null, // 采用yyyy-MM-dd的格式，终止日期
                hasDoneAgeFilter: false,
                ageStart: 0,
                ageEnd: 0,
                hasDoneCountryFilter: false,
                countryCodes: [],
                selfSelectedNodes: [],
                descendantSelectedNode: [],
                collapsedNodes: [],
                branchLengthType: c.BRANCH_LENGTH_TYPE_TIME,
            }
        }

        // 初始化全部参数
        if (!_data) {
            dat = this.getDefault()
        }

        Object.assign(this, {
            getData: () => dat,
            getFirstReturnedState: () => firstReturnedState,
            setData: (data) => dat = data
        })

        this.isSearchAction = function () {
            let scf = this.getData().isSearchCriteriaFiltered
            let sc = this.getData().searchCriteria
            return scf && scf.length > 0
                && scf[scf.length - 1] === false
                && !sc[sc.length - 1].startsWith("@")
        }

        this.getData = function () {
            try {
                // 尝试使用实际画布大小
                dat.width = cgb.lm.getConfig().width || dat.width
                dat.height = cgb.lm.getConfig().height || dat.height
            } catch (e) {

            }

            // 去重
            dat.collapsedNodes = Utils.sampleArrayUnique(dat.collapsedNodes)
            dat.selfSelectedNodes = Utils.sampleArrayUnique(dat.selfSelectedNodes)
            dat.descendantSelectedNode = Utils.sampleArrayUnique(dat.descendantSelectedNode)

            return dat
        }

        /**
         * 当前是否存在标记的节点
         * @return boolean
         */
        this.hasMarkedNodes = function () {
            return (dat.searchCriteria && dat.searchCriteria.length > 0)
                || (dat.collapsedNodes && dat.collapsedNodes.length > 0)
                || (dat.selfSelectedNodes && dat.selfSelectedNodes.length > 0)
                || (dat.descendantSelectedNode && dat.descendantSelectedNode.length > 0)
        }

        this.resetAsDefault = function () {
            let newParam = this.getDefault()
            // 这些参数需继承
            newParam.cgbid = dat.cgbid
            newParam.branchLengthType = dat.branchLengthType
            dat = newParam
            // 重新从接口获取统计信息
            firstReturnedState = false
        }

        this.releaseNodes = function () {
            dat.searchCriteria = []
            dat.isSearchCriteriaFiltered = []
            dat.selfSelectedNodes = []
            dat.descendantSelectedNode = []
        }

        this.setFirstReturnedStateIfNone = function (returnedData) {
            if (firstReturnedState) {
                return
            }
            firstReturnedState = returnedData

            if (!dat.dateStart && !dat.dateEnd) {
                dat.dateStart = Utils.date2YMD(returnedData.collectionDateStart)
                dat.dateEnd = Utils.date2YMD(returnedData.collectionDateEnd)
            }
            if (!dat.ageStart && !dat.ageEnd) {
                dat.ageStart = returnedData.ageMin
                dat.ageEnd = returnedData.ageMax
            }
        }

        this.setSexSelected = function (maleSelected, femaleSelected, unknownSelected) {

            let v = [maleSelected ? "M" : "", femaleSelected ? "F" : "", unknownSelected ? "U" : "",]

            let tmp_v = v.join("")

            dat.hasDoneSexFilter = tmp_v.length !== 0 && tmp_v.length !== 3
            dat.sexSelect = dat.hasDoneSexFilter ? tmp_v : null
        }

        this.getSexSelected = function () {
            let x = !dat.sexSelect
            let v = dat.sexSelect || ""
            return {
                "maleSelected": x || v.indexOf("M") !== -1,
                "femaleSelected": x || v.indexOf("F") !== -1,
                "unknownSelected": x || v.indexOf("U") !== -1,
            }
        }

        this.setDateRange = function (dateMin, dateMax) {
            console.log("param date change before", dat.dateStart, dat.dateEnd)
            dat.hasDoneDateFilter = (dateMin !== firstReturnedState.collectionDateStart || dateMax !== firstReturnedState.collectionDateEnd)
            if (dat.hasDoneDateFilter) {
                dat.dateStart = dateMin.format('yyyy-MM-dd')
                dat.dateEnd = dateMax.format('yyyy-MM-dd')
            } else {
                dat.dateStart = null
                dat.dateEnd = null
            }
            log.debug("param date change after", dat.dateStart, dat.dateEnd)
        }

        this.setAgeRange = function (ageMin, ageMax) {
            dat.hasDoneAgeFilter = (ageMin !== firstReturnedState.ageMin || ageMax !== firstReturnedState.ageMax)
            dat.ageStart = ageMin
            dat.ageEnd = ageMax
            // if (dat.hasDoneAgeFilter) {
            //     dat.ageStart = ageMin
            //     dat.ageEnd = ageMax
            // } else {
            //     dat.ageStart = null
            //     dat.ageEnd = null
            // }
        }
    }

    function parseReturnedState(returnedStateContent) {
        let obj
        try {
            obj = JSON.parse(returnedStateContent)
        } catch (e) {
            console.log("returnedStateContent 解析异常，" + returnedStateContent)
            cgb.event.emit(c.EB_REQ_OR_PARSE_ERROR, "returnedState.json parse failed")
        }

        if (!(obj["information"] || "").toLowerCase().includes("success")) {
            cgb.event.emit(c.EB_REQ_OR_PARSE_ERROR, "" + obj["information"])
            return null
        }

        obj.collectionDateStart = Utils.parseDate(obj["dateMin"])
        obj.collectionDateEnd = Utils.parseDate(obj["dateMax"])

        if (obj.ageMax === -1 && obj.ageMin === 2147483647) {
            obj.ageMin = obj.ageMax = 0
        }
        return obj
    }

    service.onmessage = function (event) {
        const message = event.data, action = message.action, data = message.data

        const handlers = {
            [c.ACTION_CALC_MUTATION_RATE_BEGINNING]: calcMutationRateBeginning,
            [c.ACTION_CALC_MUTATION_RATE_DONE]: calcMutationRateDone,
            [c.ACTION_CALC_SINGLE_POSITION_MUTATION_RATE_BEGINNING]: calcSinglePositionMutationRateBeginning,
            [c.ACTION_CALC_SINGLE_POSITION_MUTATION_RATE_DONE]: calcSinglePositionMutationRateDone,
        }

        if (!handlers.hasOwnProperty(action)) {
            console.error("Unknown action: " + action)
            return
        }
        if (data) handlers[action](data)
        else handlers[action]()
    }

    /**
     * 发送消息到子线程
     * @param action
     * @param data
     */
    function sendMsg(action, data) {
        const msg = {
            action: action
        }
        if (data) msg.data = data
        service.postMessage(msg)
    }

    /**
     * 导出某分支的叶节点信息
     * @param cgbid
     */
    this.exportLeafInfoAsFile = function (cgbid) {
        log.debug("Export leaf information with cgbid=" + cgbid)

        const baseMsgStr = cgb.translator.str("S0009")
        let msgAlert = new SampleMsgAlert({
            msg: baseMsgStr,
            delayDestroy: -1
        })

        let httpRequest = new XMLHttpRequest();
        httpRequest.responseType = 'blob';
        httpRequest.open('GET', appInfo.apiHost + "/tree/leafExportInfo?CGBID=" + cgbid, true);

        // 监听下载进度
        httpRequest.addEventListener('progress', function (evt) {
            let percent = Math.round(evt.loaded / evt.total * 100);
            if (percent % 2 === 0) {
                msgAlert.updateMsg(baseMsgStr + " " + percent + "%")
            }
        });
        httpRequest.addEventListener('error', (e) => msgAlert.updateMsg(cgbid + " " + e.toString()))
        httpRequest.addEventListener('timeout', (e) => msgAlert.updateMsg(cgbid + " " + e.toString()))

        httpRequest.onreadystatechange = function () {
            if (httpRequest.readyState !== 4 || httpRequest.status !== 200) {
                return
            }
            Utils.downloadArrayBufferAsFile(httpRequest.response, cgbid + "_leaf_info.zip")
            httpRequest = null
            msgAlert.updateMsg(baseMsgStr + " 100%")
            setTimeout(function () {
                msgAlert.destroy()
                msgAlert = null
            }, 2000)
        };

        httpRequest.send();
    }

    /**
     * 根据分支 ID 创建一颗新的子树
     * @param id
     * @param inheritParam
     * @returns {Tree}
     */
    this.createTreeWithId = function (id, inheritParam) {
        const name = treeIdIndex++
        let sampleParam;

        if (inheritParam) {
            // 基于 JSON 的深拷贝
            let dat = JSON.parse(JSON.stringify(this.getCurrentSampleParam().getData()))
            dat.cgbid = id
            sampleParam = new SampleParam(dat)
        } else {
            sampleParam = new SampleParam()
            sampleParam.getData().cgbid = id
        }

        log.info('createTreeWithId', 'inherit=', inheritParam, sampleParam.getData())

        const newTree = new Tree(name, sampleParam)
        trees[newTree.getName()] = newTree
        treeIdIndexOrder.push(newTree.getName())

        // 如果是继承方式，需要将 ColorSchema 一并继承过去
        newTree.setColorSchemaName(inheritParam ? this.getCurrentTree().getColorSchemaName() : newTree.getColorSchemaName())

        return new Promise((resolve, reject) => {
            newTree.refreshData().then(() => {
                resolve(newTree)
            }).catch(reject)
        })
    }

    /**
     * 根据子树名称删除掉一颗子树
     * @param treeName
     * @returns {string}
     */
    this.deleteTreeByName = function (treeName) {
        delete trees[treeName]
        treeIdIndexOrder.splice(treeIdIndexOrder.indexOf(treeName), 1)
        currentTreeName = treeIdIndexOrder[treeIdIndexOrder.length - 1]
        return currentTreeName
    }

    /**
     * 根据子树名称将当前树切换成指定的树
     * @param treeName
     */
    this.switchToTreeByName = function (treeName) {
        currentTreeName = treeName
        cgb.event.emit(c.EB_VIEWING_TREE_CHANGED)
    }

    /**
     * 初始化进化树数据
     * @returns {Promise<unknown>}
     */
    this.initTreeData = function () {
        let samp = new SampleParam();
        UrlControl.beforeInitTreeData(samp)
        const tree = new Tree(currentTreeName, samp)
        trees[tree.getName()] = tree

        return new Promise(resolve => {
            tree.refreshData().then(() => {
                cgb.event.emit(c.EB_TREE_INIT_LOADED)
                resolve()
            })
        })
    }

    /**
     * 解析 finalLeafStates.json
     * @param content
     */
    this.parseFinalLeafStates = JSON.parse

    /**
     * 解析 finalLeafStates.json
     * @param content
     */
    this.parseFirstSubmitter = JSON.parse

    /**
     * 解析 Lineage type 文件
     * @param content
     * @returns {{}}
     */
    this.parseLineageType = function (content) {
        const lines = Utils.toLines(content)
        const types = {}
        let typeName = null
        for (let line of lines) {
            line = line.trim()
            if ((!line.startsWith("NAME") && typeName === null) || line.length === 0) {
                // nothing in here
            } else if (line.startsWith("NAME")) {
                typeName = line.replace("NAME", "").trim()
                types[typeName] = {name: typeName, subTypes: []}
            } else {
                if ("S-D614G" === typeName) {
                    const args = line.split(/\s+/g)
                    types[typeName].subTypes.push({
                        name: args[2],
                    })
                } else if ("L/S" === typeName) {
                    const args = line.split(/\s+/g)
                    types[typeName].subTypes.push({
                        name: args[2],
                    })
                    types[typeName].subTypes.push({
                        name: args[4],
                    })
                } else if ("A/B/C" === typeName) {
                    const args = line.split(/\s+/g)
                    types[typeName].subTypes.push({
                        name: args[2],
                    })
                    types[typeName].subTypes.push({
                        name: args[4],
                    })
                    types[typeName].subTypes.push({
                        name: args[6],
                    })
                    types[typeName].subTypes.push({
                        name: args[8],
                    })
                }
            }
        }
        return Object.values(types)
    }

    this.parseRefGenome = function (content) {
        return d3.tsvParse(content, function (d) {
            d.startPoses = +d.startPoses
            d.endPoses = +d.endPoses
            d.color = `rgb(${d.color})`
            return d
        })
    }

    this.parseKeyDomains = function (content) {
        return d3.tsvParse(content, function (d) {
            d.aa_start = +d.aa_start
            d.aa_end = +d.aa_end
            d.startPos = +d.nt_start
            d.endPos = +d.nt_end
            d.name = d.name
            return d
        })
    }

    this.parsePrimers = function (content) {
        return d3.tsvParse(content, function (d) {
            d.Index = +d.Index
            d.F_Start = +d.F_Start
            d.F_End = +d.F_End
            d.R_Start = +d.R_Start
            d.R_End = +d.R_End
            return d
        })
    }

    this.parseSimilarity = function (content) {
        return JSON.parse(content)
    }

    this.parseCountries = function (content) {
        return JSON.parse(content)
    }

    this.parsePopularMutation = function (content) {
        return JSON.parse(content)
    }

    this.parseAlignment = function (content) {
        let name
        let result = {}
        for (const line of Utils.toLines(content)) {
            if (line.startsWith(">")) {
                name = line.trim().replace(">", "")
            } else {
                result[name] = line.trim()
            }
        }
        return result
    }

    this.parseUserOperation = function (content) {
        let operations = {}
        let currentParamName = null
        const tfMapping = {
            "TRUE": true,
            "FALSE": false,
            "NULL": null,
        }
        try {
            for (let line of Utils.toLines(content)) {
                line = line.trim()
                if (line.length === 0 || line.startsWith("#")) continue
                if (line.startsWith("$")) {
                    line = line.substring(1)
                    if (line.indexOf("=") === -1) {
                        currentParamName = line
                        operations[currentParamName] = []
                    } else {
                        let v = line.split("=")
                        currentParamName = v[0]
                        operations[currentParamName] = v[1]
                    }
                    continue
                }
                operations[currentParamName].push(line)
            }
        } catch (e) {
            console.log(e)
        }

        // check operations
        let errorMsg = []
        let formattedOperations = {}
        for (const key in operations) {
            let value = operations[key]
            switch (key) {
                case "searchCriteria":
                    let searchCriteria = []
                    let isSearchCriteriaFiltered = []
                    for (let sc of value) {
                        let wordArr = sc.split(/\s+/)
                        let lastWord = wordArr[wordArr.length - 1]
                        let iscf = false
                        if (tfMapping.hasOwnProperty(lastWord.toUpperCase())) {
                            sc = sc.substring(0, sc.length - lastWord.length).trim()
                            iscf = tfMapping[lastWord.toUpperCase()]
                        }
                        searchCriteria.push(sc)
                        isSearchCriteriaFiltered.push(iscf)
                    }
                    formattedOperations["searchCriteria"] = searchCriteria
                    formattedOperations["isSearchCriteriaFiltered"] = isSearchCriteriaFiltered
                    break
                case "hasDoneCountryFilter":
                case "hasDoneAgeFilter":
                case "hasDoneDateFilter":
                case "hasDoneSexFilter":
                    if (!tfMapping.hasOwnProperty(value.toUpperCase())) {
                        errorMsg.push(`Error: ${key}=${value}, Correct range ${Object.keys(tfMapping)}`)
                        break
                    }
                    formattedOperations[key] = tfMapping[value.toUpperCase()] || false
                    break
                case "sexSelectString":
                    let correctRange = ["M", "F", "U", "MF", "MU", "FU", "MFU"]
                    value = value.toUpperCase()
                    if (Utils.isNullStr(value)) {
                        value = "MFU"
                    }
                    if (correctRange.indexOf(value) === -1) {
                        errorMsg.push(`Error: ${key}=${value}, Correct range ${correctRange}`)
                        break
                    }
                    formattedOperations["sexSelect"] = value
                    break

                case "dateStart":
                case "dateEnd":
                    if (value.toUpperCase() === "NULL") {
                        formattedOperations[key] = null
                        break
                    }
                    if (/\d\d\d\d-\d\d-\d\d/.test(value)) {
                        formattedOperations[key] = value
                        break
                    }
                    errorMsg.push(`Error: ${key}=${value}, Correct range NULL,YYYY-MM-DD`)
                    break
                case "ageStart":
                case "ageEnd":
                    if (value.toUpperCase() === "NULL") {
                        formattedOperations[key] = null
                        break
                    }
                    let i = null
                    try {
                        i = parseInt(value)
                    } catch (e) {

                    }
                    if (isNaN(i) || i < 0 || i > 150) {
                        errorMsg.push(`Error: ${key}=${value}, Correct range 0 <= age <= 150`)
                        break
                    }
                    formattedOperations[key] = i
                    break
                case "continent":
                    if (!formattedOperations.hasOwnProperty("countryCodes")) {
                        formattedOperations["countryCodes"] = []
                    }
                    for (const continentName of value) {
                        if (!regionsCountryMapping.hasOwnProperty(continentName)) {
                            errorMsg.push(`Error: ${key}=${continentName}, Correct range ${Object.keys(regionsCountryMapping)}`)
                            continue
                        }
                        formattedOperations["countryCodes"].push(...regionsCountryMapping[continentName].map(c => c.diallingCode))
                    }
                    break
                case "country":
                    if (!formattedOperations.hasOwnProperty("countryCodes")) {
                        formattedOperations["countryCodes"] = []
                    }
                    let countryMapping = {}
                    for (const it of countries) {
                        countryMapping[it.countryName] = it.diallingCode
                    }
                    for (const countryName of value) {
                        if (!countryMapping.hasOwnProperty(countryName)) {
                            errorMsg.push(`Error: ${key}=${countryName}, Correct range ${Object.keys(countryMapping)}`)
                            continue
                        }
                        formattedOperations["countryCodes"].push(countryMapping[countryName])
                    }
                    break
                case "selfSelectedNodes":
                case "descendantSelectedNode":
                case "collapsedNodes":
                    formattedOperations[key] = value
                    break
                case "branchLengthType":
                    let correctRange1 = [
                        c.BRANCH_LENGTH_TYPE_TIME,
                        c.BRANCH_LENGTH_TYPE_MUTATION,
                        c.BRANCH_LENGTH_TYPE_DIVERGENCE,
                    ]
                    let x = null
                    try {
                        x = parseInt(value)
                    } catch (e) {

                    }
                    if (isNaN(x) || correctRange1.indexOf(x) === -1) {
                        errorMsg.push(`Error: ${key}=${value}, Correct range ${correctRange1}`)
                        break
                    }
                    formattedOperations[key] = x
                    break
            }
        }

        if (Object.keys(formattedOperations).length === 0) {
            errorMsg.push("Content cannot be parsed")
        }

        return {
            error: errorMsg,
            operations: formattedOperations
        }
    }

    this.setOperations = function (operations) {
        let param = this.getCurrentSampleParam().getData()
        for (const operationsKey in operations) {
            param[operationsKey] = operations[operationsKey]
        }
    }

    this.getCurrentParamAsUserOperation = function () {
        let lines = [
            "#This is the parameter setting panel.",
            "#Lines start with '#' is annotation, start with '$' is parameter.",
            "#The filter parameters only work when the \"hasDone\" parameter is \"true\".",
            "#For table-like data, each column is separated with tab key.",
            "",
            "#Important note: seperator should be tab key white spaces.",
            "#SearchTerms can be viral strain, accession number, mutation, CGB ID.",
            "#Use ';' to represent the relation of 'OR'. Use '+' to represent the relation of 'AND'.",
            "#Use \"\"  for exact search, no \"\" for fuzzy search. ",
            "#Use the prefix 'AccMut=' for a search of cumulative mutations."
        ]

        let param = this.getCurrentSampleParam().getData()
        lines.push("")
        lines.push("$searchCriteria")
        lines.push("#searchTerms isFiltered")
        for (let i = 0; i < param.searchCriteria.length; i++) {
            lines.push(param.searchCriteria[i] + "    " + param.isSearchCriteriaFiltered[i])
        }
        lines.push("")
        lines.push(`$hasDoneSexFilter=${param.hasDoneSexFilter}`)
        lines.push("#The sexSelectString can be (M,F,U,MF,MU,FU,MFU).")
        lines.push(`$sexSelectString=${param.sexSelect === null ? "MFU" : param.sexSelect}`)
        lines.push("")
        lines.push(`$hasDoneDateFilter=${param.hasDoneDateFilter}`)
        lines.push(`$dateStart=${param.dateStart}`)
        lines.push(`$dateEnd=${param.dateEnd}`)
        lines.push("")
        lines.push(`$hasDoneAgeFilter=${param.hasDoneAgeFilter}`)
        lines.push(`$ageStart=${param.ageStart}`)
        lines.push(`$ageEnd=${param.ageEnd}`)
        lines.push("")
        lines.push(`$hasDoneCountryFilter=${param.hasDoneCountryFilter}`)
        lines.push("$country")
        for (const countryCode of param.countryCodes) {
            lines.push(countryCodeMapping[countryCode].countryName)
        }
        lines.push("")
        lines.push("$selfSelectedNodes")
        for (const it of param.selfSelectedNodes) {
            lines.push(it)
        }
        lines.push("$descendantSelectedNode")
        for (const it of param.descendantSelectedNode) {
            lines.push(it)
        }
        lines.push("$collapsedNodes")
        for (const it of param.collapsedNodes) {
            lines.push(it)
        }
        lines.push("")
        lines.push(`$branchLengthType=${param.branchLengthType}`)
        return lines.join("\n")
    }

    /**
     * 根据位点将某些数据高亮（以及子孙节点也高亮了）
     * @param position
     * @returns {null}
     */
    this.highlightByPosition = function (position) {
        if (this.getCurrentTree() === null) {
            return null;
        }
        this.clearAllHighlight()
        this.getCurrentTree().getTreeData().each(function (d) {
            if (!d.data.attr.mutation) {
                return
            }
            if (d.data.attr.mutation.join("").includes(position)) {
                d.each(function (x) {
                    x.data.isHighlight = true
                })
            }
        })
    }

    /**
     * 根据搜索条件过滤
     * @param val
     * @returns {number}
     */
    this.filterBySearch = function (val) {
        checkTreeLoaded()

        if (/^CGB.+/i.test(val)) {
            // 2021-01-21 添加，CGB 为绝对条件搜索，匹配 CGBId 字段
            return this.filterByCGB(val)
        } else if (popularMutation.hasOwnProperty(val)) {
            val = "/" + popularMutation[val].join("|") + "/"
        } else {
            val = val.trim().replaceAll("/", "\/")
            val = "/" + val + "/"
        }

        const regex = eval(val)

        let highlightCount = 0;
        let searchedDataId = [];

        let func_normal = function (d) {
            delete d.data.isMatched
            delete d.data.isFiltered

            if (regex.test(d.data.attr.searchableText)) {
                d.data.isFiltered = false;
                // isMatched 这个字段是个补丁，由于之前过滤逻辑写反了，标记的是被过滤掉的数据，而现在由于需要显示匹配上的内节点的圆点，
                // 所以在此加上这个字段满足这个需求
                // 2020-11-10
                d.data.isMatched = true     // 这个字段表示当前数据被匹配上了
                highlightCount++;
                searchedDataId.push(d)
            } else {
                d.data.isFiltered = true;
            }
        }

        console.time("[用时]Search Text Tree");
        this.getCurrentTree().getTreeData().each(func_normal)
        console.timeEnd("[用时]Search Text Tree");
        return {
            highlightCount: highlightCount, searchedDataId: searchedDataId
        }
    }

    /**
     * 通过 CGB 检索
     * @param val
     * @returns {number}
     */
    this.filterByCGB = function (val) {
        if (!/^CGB.+/i.test(val)) {
            throw new Error('CGB检索必须以CGB开始')
        }
        let highlightCount = 0;
        let searchedDataId = [];

        let func_normal = function (d) {
            delete d.data.isMatched
            delete d.data.isFiltered

            if (d.data.id === val) {
                d.data.isFiltered = false;
                // isMatched 这个字段是个补丁，由于之前过滤逻辑写反了，标记的是被过滤掉的数据，而现在由于需要显示匹配上的内节点的圆点，
                // 所以在此加上这个字段满足这个需求
                // 2020-11-10
                d.data.isMatched = true     // 这个字段表示当前数据被匹配上了
                highlightCount++;
                searchedDataId.push(d)
            } else {
                d.data.isFiltered = true;
            }
        }
        this.getCurrentTree().getTreeData().each(func_normal)
        // return highlightCount
        return {
            highlightCount: highlightCount, searchedDataId: searchedDataId
        }
    }

    /**
     * 清除搜索条件
     */
    this.clearFilterBySearch = function () {
        let clearFilterNode = [];
        this.getCurrentTree().getTreeData().each(function (d) {
            d.data.isFiltered = false
            if (d.data.isMatched) {
                clearFilterNode.push(d);
            }
            d.data.isMatched = false


        })
        return clearFilterNode;
    }

    /**
     * 根据 返回结果高亮
     */
    this.highlightBySelectedNodes = function (treeInstance) {
        if (!treeInstance) {
            checkTreeLoaded()
            treeInstance = this.getCurrentTree()
        }

        let searchedNodes = treeInstance.getSearchedNodes()
        let selfSelectedNodes = treeInstance.getSampleParam().getData().selfSelectedNodes
        let descendantSelectedNode = treeInstance.getSampleParam().getData().descendantSelectedNode

        // 先删掉高亮标签
        treeInstance.getTreeData().each(node => {
            if (node.data.hasOwnProperty("isHighlight")) {
                delete node.data.isHighlight;
            }
        })

        if ((!searchedNodes || searchedNodes.length === 0)
            && (!selfSelectedNodes || selfSelectedNodes.length === 0)
            && (!descendantSelectedNode || descendantSelectedNode.length === 0)) {
            // 如果没有任何选中节点或搜索节点，则如需后续遍历
            return
        }

        treeInstance.getTreeData().each(node => {
            const id = Utils.safeId2id(node.data.id)
            if (searchedNodes.indexOf(id) !== -1
                || selfSelectedNodes.indexOf(id) !== -1) {
                node.data.isHighlight = true;
            }
            if (descendantSelectedNode.indexOf(id) !== -1) {
                // node.data.isHighlight = true;
                node.leaves().forEach(childNode => {
                    childNode.data.isHighlight = true;
                })
            }
        })
    }

    this.highlight = function (val) {
        checkTreeLoaded()
        let f

        val = val.trim()

        val = val.startsWith("/") ? val : "/" + val + "/"
        const r = eval(val)
        f = (it) => r.test(it)

        let listMatch = function (d) {
            for (const i of d) {
                if (f(i)) {
                    return true
                }
            }
            return false
        }

        let highlightCount = 0;

        let func_normal = function (d) {
            if (f(d.data.name) || listMatch(d.data.attr.mutation) || f(d.data.attr.accessionNumber)) {
                d.data.isHighlight = true;
                highlightCount++;
            } else {
                d.data.isHighlight = false;
            }
        }

        this.getCurrentTree().each(func_normal)

        return highlightCount
    }

    this.highlightByName = function (name) {
        checkTreeLoaded()
        let f
        if (name.startsWith("/")) {
            const r = eval(name)
            f = (it) => r.test(it)
        } else {
            f = (it) => name === it
        }

        let highlightCount = 0;

        let func_normal = function (d) {
            if (f(d.data.name)) {
                d.data.isHighlight = true;
                highlightCount++;
            } else {
                d.data.isHighlight = false;
            }
        }

        this.getCurrentTree().each(func_normal)

        return highlightCount;
    }

    this.highlightByMutation = function (mutation) {
        checkTreeLoaded()
        let f
        if (mutation.startsWith("/")) {
            const r = eval(mutation)
            f = (it) => r.test(it)
        } else {
            f = (it) => mutation === it
        }

        let highlightCount = 0

        let func_normal = function (d) {
            if (d.data && d.data.attr && d.data.attr.mutation && d.data.attr.mutation.map(it => f(it)).includes(true)) {
                d.data.isHighlight = true;
                highlightCount++;
            } else {
                d.data.isHighlight = false;
            }
        }

        this.getCurrentTree().each(func_normal)
        return highlightCount;
    }

    /**
     * 清除全部高亮效果
     */
    this.clearAllHighlight = function () {
        this.getCurrentTree().getTreeData().each(function (d) {
            if (d.data.hasOwnProperty("isHighlight")) {
                delete d.data.isHighlight
            }
        })
    }

    /**
     * 清除全部高亮效果，并且清除标记点
     */
    this.clearAllHighlightAndMarked = function () {
        this.clearAllHighlight()

        this.getCurrentSampleParam().getData().selfSelectedNodes = []
        this.getCurrentSampleParam().getData().descendantSelectedNode = []

        let sc = this.getCurrentSampleParam().getData().searchCriteria
        let scf = this.getCurrentSampleParam().getData().isSearchCriteriaFiltered
        while (scf.length > 0 && scf[scf.length - 1] === false) {
            sc.pop()
            scf.pop()
        }

        this.getCurrentTree().clearSearchedNodes()
    }

    /**
     * 将 Lineage Type 用 Annotation 功能标记出来
     * @param typeName
     * @param style
     * @param lm
     */
    this.annotationByLineageType = function (typeName, style, lm) {

        this.clearAnnotations()

        if (typeName === "None") {
            // nothing in here
        } else {
            let type = lineageTypeData.filter(d => d.name === typeName)
            if (type.length === 0) {
                throw new Error("Got a error type name")
            }
            type = type[0]

            let colors = d3.schemeCategory10

            // 如果是这两种注释的话，得加个透明度
            if (style === c.ANNOTATION_INTERNAL_NODE_IN_SITU || style === c.ANNOTATION_INTERNAL_NODE_TO_LEAF || c.ANNOTATION_LEAF_NAME) {
                colors = d3.schemeCategory10.map(function (c) {
                    const it = d3.color(c)
                    it.opacity = 0.2
                    return it.toString()
                })
            }

            for (const subType of type.subTypes) {
                if (!lineageTypesInTree.hasOwnProperty(subType.name)) {
                    console.warn("not found the subtype in tree")
                    continue
                }

                const color = colors.shift()

                for (const node of lineageTypesInTree[subType.name]) {
                    const args = {
                        annoText: subType.name, [c.ANNOTATION_SIDEWARD_CLADE]: {
                            lineWidth: 10,
                            lineColor: color,
                            lineStyle: "butt",
                            annoText: subType.name,
                            textColor: "#000000",
                            textStyle: "auto",
                            fontStyle: "normal",
                            fontSize: 15,
                        }, [c.ANNOTATION_INTERNAL_NODE_IN_SITU]: {
                            shapeStyle: "rectangle",
                            shapeSize: 30,
                            shapeColor: color,
                            annoText: subType.name,
                            textColor: "#000000",
                            fontStyle: "normal",
                            fontSize: 15,
                        }, [c.ANNOTATION_INTERNAL_NODE_TO_LEAF]: {
                            shapeColor: color,
                            annoText: subType.name,
                            textColor: "#000000",
                            fontStyle: "normal",
                            fontSize: 15,
                        }, [c.ANNOTATION_LEAF_NAME]: {
                            shapeColor: color, filterID: "f" + new Date().getTime()
                        }
                    }

                    // 添加颜色定义
                    if (style === c.ANNOTATION_LEAF_NAME) {
                        createSVGColor(args[style].filterID, args[style].shapeColor)
                    }

                    this.annotation(node.data.id, style, args[style])
                }
            }
        }
    }

    /**
     * 数据层面上标记 Annotation
     * @param id
     * @param annoType
     * @param args
     */
    this.annotation = function (id, annoType, args) {
        const branch = this.getCurrentTree().findById(id)
        branch.data.annotation = {
            type: annoType, args: args
        }

        if (branch.data.annotation.type === c.ANNOTATION_LEAF_NAME) {
            branch.leaves().forEach(function (it) {
                if (!it.data.custom) {
                    it.data.custom = {}
                }
                it.data.custom.tbc = args.filterID
            })
        }
    }

    /**
     * 数据层面上取消 Annotation 标记
     */
    this.clearAnnotations = function () {
        this.getCurrentTree().getTreeData().descendants()
            .filter(d => d.data.annotation)
            .forEach((d) => {
                if (d.data.annotation.type === c.ANNOTATION_LEAF_NAME) {
                    d.leaves().forEach(function (y) {
                        delete y.data.custom.tbc
                    })
                }
                delete d.data.annotation
            })
    }

    /**
     * 将节点标记为折叠或者展开
     *
     * @param id
     */
    this.toggleCollapse = function (id) {
        let param = this.getCurrentSampleParam().getData()
        let idx_collapsed = param.collapsedNodes.indexOf(id)
        if (idx_collapsed === -1) {
            param.collapsedNodes.push(id)
        } else {
            param.collapsedNodes.splice(idx_collapsed, 1)
        }
        cgb.refreshDmThenLm()
        return idx_collapsed === -1
    }

    /**
     * 对分支进行排序
     * @param id
     * @param type
     */
    this.sortBranches = function (id, type) {
        const branch = this.getCurrentTree().findById(id)
        let func
        switch (type) {
            case c.STR_SORT_ASC:
                // 升序排序
                func = (a, b) => a.value === b.value ? 0 : a.value < b.value ? -1 : 1
                break
            case c.STR_SORT_DESC:
                // 降序排序
                func = (a, b) => a.value === b.value ? 0 : a.value < b.value ? 1 : -1
                break
            default:
                // nothing in here
                break
        }
        branch.sort(func)
    }

    /**
     * 初始化子线程数据
     * @param data
     */
    this.initServiceData = function (data) {
        sendMsg(c.ACTION_INIT_TREE, data)
    }

    /**
     * 计算变异速率（发送命令给子线程，由子线程执行计算）
     * @param nodeId
     */
    this.calcMutationRate = function (nodeId) {
        sendMsg(c.ACTION_CALC_MUTATION_RATE, nodeId)
    }

    /**
     * 变异速率开始计算
     * @param result
     */
    function calcMutationRateBeginning(result) {
        cgb.event.emit(c.EB_CALC_MUTATION_RATE_BEGINNING, result)
    }

    /**
     * 变异速率计算结束
     * @param result
     */
    function calcMutationRateDone(result) {
        cgb.event.emit(c.EB_CALC_MUTATION_RATE_DONE, result)
    }

    /**
     * 计算单个位点随时间的变异（发送命令给子线程，由子线程执行计算）
     * @param position
     */
    this.calcSinglePositionMutationRate = function (position) {
        sendMsg(c.ACTION_CALC_SINGLE_POSITION_MUTATION_RATE, position)
    }

    /**
     * 计算单个位点随时间的变异开始计算
     * @param result
     */
    function calcSinglePositionMutationRateBeginning(result) {
        cgb.event.emit(c.EB_CALC_SINGLE_POSITION_MUTATION_RATE_BEGINNING, result)
    }

    /**
     * 计算单个位点随时间的变异结束
     * @param result
     */
    function calcSinglePositionMutationRateDone(result) {
        cgb.event.emit(c.EB_CALC_SINGLE_POSITION_MUTATION_RATE_DONE, result)
    }

    /**
     * 给数据上色
     * @param tree 上色的树 || 不传值（表示当前树）
     * @returns {null}
     */
    function applyColor(tree) {
        if (!tree) {
            checkTreeLoaded()
            tree = instance.getCurrentTree()
        }
        let currentColorSchemaName = tree.getColorSchemaName()
        if (currentColorSchemaName === c.COLOR_SCHEMA_NO_COLOR_RENDING) {
            // 如果选择了不着色
            tree.getTreeData().each(function (it) {
                // 删除着色方案
                if (it.data.hasOwnProperty("custom")) {
                    delete it.data.custom
                }
            })
        } else {
            // 如果选择了着色
            let schemer = colorSchema[currentColorSchemaName]
            tree.getTreeData().each(function (it) {

                // 删除原来的着色方案
                delete it.data.custom
                it.data.custom = {}

                // 着色
                switch (currentColorSchemaName) {
                    case c.COLOR_SCHEMA_COUNTRIES_AND_REGIONS:
                        if (it.data.attr.country && schemer.byCountries.hasOwnProperty(it.data.attr.country)) {
                            it.data.custom.nc = schemer.byCountries[it.data.attr.country].color
                            it.data.custom.lc = schemer.byCountries[it.data.attr.country].color
                        }
                        break
                    case c.COLOR_SCHEMA_GENDER:
                        if (it.data.attr.gender) {
                            it.data.custom.nc = schemer.getColor()[it.data.attr.gender]
                            it.data.custom.lc = schemer.getColor()[it.data.attr.gender]
                        }
                        break
                    case c.COLOR_SCHEMA_PATIENT_AGE:
                        if (it.data.attr.age) {
                            const c = schemer.getColorByAge(it.data.attr.age)
                            it.data.custom.nc = c
                            it.data.custom.lc = c
                        }
                        break
                    case c.COLOR_SCHEMA_COLLECTION_DATE:

                        if (it.data.attr.collectionDate) {
                            const c = schemer.getColorByDate(it.data.attr.collectionDate)
                            it.data.custom.nc = c
                            it.data.custom.lc = c
                        }
                        break
                    case c.COLOR_SCHEMA_CUSTOMIZATION:
                        // see function colorByCustomization
                        break
                    default:
                        // nothing in here
                        break
                }
            })
        }
    }

    /**
     * 根据国家&区域上色
     * @param colorMapping
     */
    this.colorByCountries = function (colorMapping) {
        colorSchema[c.COLOR_SCHEMA_COUNTRIES_AND_REGIONS].setColor(colorMapping)
        this.getCurrentTree().setColorSchemaName(c.COLOR_SCHEMA_COUNTRIES_AND_REGIONS)
        applyColor()
    }

    /**
     * 根据性别上色
     * @param colorMapping
     */
    this.colorByGender = function (colorMapping) {
        colorSchema[c.COLOR_SCHEMA_GENDER].setColor(colorMapping)
        this.getCurrentTree().setColorSchemaName(c.COLOR_SCHEMA_GENDER)
        applyColor()
    }

    /**
     * 根据年龄上色
     * @param colorMapping
     */
    this.colorByPatientAge = function (colorMapping) {
        colorSchema[c.COLOR_SCHEMA_PATIENT_AGE].setColor(colorMapping)
        this.getCurrentTree().setColorSchemaName(c.COLOR_SCHEMA_PATIENT_AGE)
        applyColor()
    }

    /**
     * 根据时间上色
     * @param colorPlanName
     */
    this.colorByCollectionDate = function (colorPlanName) {
        colorSchema[c.COLOR_SCHEMA_COLLECTION_DATE].setColorPlan(colorPlanName)
        this.getCurrentTree().setColorSchemaName(c.COLOR_SCHEMA_COLLECTION_DATE)
        applyColor()
    }

    /**
     * 根据自定义上色规则上色
     * @param ccs
     */
    this.colorByCustomization = function (ccs) {
        const name2it = {}
        ccs.colorItems.forEach(function (d) {
            name2it[d.name] = d
        })

        this.getCurrentTree().getTreeData().each(function (d) {
            if (name2it.hasOwnProperty(d.data.name)) {
                d.data.custom = {}
                d.data.custom.lc = d.data.custom.nc = name2it[d.data.name].color
                switch (name2it[d.data.name].type) {
                    case "self":
                        break
                    case "all":
                        d.each(function (x) {
                            x.data.custom.nc = x.data.custom.lc = d.data.custom.nc
                        })
                        break
                    default:
                        break
                }
            } else {
                delete d.data.custom
            }
        })
    }

    /**
     * 切换到指定的上色方案并上色
     * @param name
     */
    this.switchColorSchemer = function (name) {

        if (!colorSchema.hasOwnProperty(name)) {
            throw new Error(`不支持这种着色方案：${name}`)
        }
        instance.getCurrentTree().setColorSchemaName(name)
        applyColor()
    }

    /**
     * 检查树是否已经加载完成
     */
    function checkTreeLoaded() {
        if (instance.getCurrentTree() === null) {
            throw new Error("DataManager 中数据还未载入，你应该在载入后再执行操作！")
        }
    }

    /**
     * 检查自定义着色文件的格式
     * @param content
     */
    this.parseCCSFile = function (content) {
        const annotations = []
        const colorItems = []
        const lines = Utils.toLines(content)
        const a2 = ["self", "all"]
        while (lines.length) {
            let line = lines.shift().trim()
            if (line.startsWith("#")) {
                line = line.replace(/#+\s*/, '')
                annotations.push(line)
            } else {
                line = line.split(/\s+/)
                if (line.length !== 3) {
                    console.log("ccs 错误行：" + line)
                    continue
                }
                if (!a2.includes(line[1])) {
                    continue
                }
                colorItems.push({
                    name: line[0], action: line[1], color: line[2]
                })
            }
        }
        if (colorItems.length) {
            return {
                annotations: annotations, colorItems: colorItems,
            }
        } else {
            return null
        }
    }

    this.UncollapseAllNodes = function () {
        this.getCurrentSampleParam().getData().collapsedNodes = []
    }

    this.selectDescendants = function () {
        let param = this.getCurrentSampleParam().getData()
        param.descendantSelectedNode = param.descendantSelectedNode || []
        if (param.selfSelectedNodes && param.selfSelectedNodes.length > 0) {
            param.descendantSelectedNode.push(...param.selfSelectedNodes)
        }
        let searchedNodes = this.getCurrentTree().getSearchedNodes()
        if (searchedNodes && searchedNodes.length > 0) {
            param.descendantSelectedNode.push(...searchedNodes)
        }
    }

    this.getGenomeMutFreqByID = function (cgbid) {
        if (!cgbid) {
            cgbid = Utils.safeId2id(this.getCurrentTree().getTreeData().data.id)
        }
        cgb.event.emit(c.EB_GENOME_MUT_FREQ_LOADING)
        JSZipUtils.getBinaryContent(`${appInfo.apiHost}/tree/genomeMutFreq?CGBID=${cgbid}`)
            .then(JSZip.loadAsync)
            .then(zip => {
                return zip.file(Object.keys(zip.files)[0]).async("string")
            }).then(tsvContent => {
            let values = tsvContent.split("\t").map(x => parseFloat(x))
            cgb.event.emit(c.EB_GENOME_MUT_FREQ_LOADED, values)
        })
    }

    this.getColdchain = function (cgbid) {
        let param = Object.assign({}, instance.getCurrentSampleParam().getData())
        param["coldChainStartNode"] = cgbid
        cgb.contr.setDataLoadingHint("Calculating...", c.DATA_LOADING_REQUESTING)

        return new Promise((resolve, reject) => {

            let httpRequest = new XMLHttpRequest();
            let coldChainUrl = appInfo.apiHost + '/tree/coldchain';

            httpRequest.responseType = 'blob';
            httpRequest.open('POST', coldChainUrl, true);
            httpRequest.setRequestHeader("Content-type", "application/json");

            httpRequest.send(JSON.stringify(param));

            httpRequest.onreadystatechange = function () {
                instance.getCurrentTree().parseApiResult(httpRequest, function (data) {

                    log.debug("ColdChain response: ", data)

                    if (data["information"]) {
                        let inf = JSON.parse(data["information"])
                        if (inf["information"].toLowerCase() !== "success") {
                            reject(inf["information"])
                            cgb.contr.setDataLoadingHint("Done", c.DATA_LOADING_DONE)
                            return;
                        }
                    }

                    if (!data["coldChain"]) {
                        reject("miss coldChain response data")
                        cgb.contr.setDataLoadingHint("Done", c.DATA_LOADING_DONE)
                        return
                    }

                    let coldChainResultArray = JSON.parse(data["coldChain"])
                    log.debug("ColdChain: ", coldChainResultArray)

                    // 将 noMutatePathList 加入 selfSelect
                    let ssn = instance.getCurrentSampleParam().getData().selfSelectedNodes
                    coldChainResultArray.forEach(it => {
                        it["noMutatePathList"].forEach(c_cdbid => {
                            ssn.push(c_cdbid.replace("CGB", ""))
                        })
                    })

                    // 高亮 noMutatePathList
                    instance.highlightBySelectedNodes()

                    cgb.contr.setDataLoadingHint("Done", c.DATA_LOADING_DONE)
                    resolve()
                }, function (e) {
                    console.log(e)
                    reject(e)
                })
            };
        })
    }

    this.getMetaByID = function (cgbid, reqLineageMut) {
        let this_ = this;
        let is_leaf = !Object.hasOwn(instance.getCurrentTree().findById(Utils.id2safeId(cgbid)), "children")
        return new Promise((resolve, reject) => {
            $.ajax({
                url: appInfo.apiHost + "/tree/nodeinfo",
                data: {"CGBID": cgbid},
                cache: false,
                success: function (meta) {

                    // 只有叶子节点需要获取 Pango Lineage
                    let prom = null
                    if (is_leaf) {
                        prom = this_.getPangoLineage(meta.accessionNumber)
                    } else {
                        prom = Utils.emptyPromise()
                    }

                    prom.then(pangoLineage => {
                        meta.pangoLineage = pangoLineage

                        if (reqLineageMut) {
                            let node = instance.getCurrentTree().findById(Utils.id2safeId(cgbid))
                            let reqParentsNtMut = node.ancestors().reverse().map(p => {
                                return new Promise((resolve, reject) => {
                                    $.ajax({
                                        url: appInfo.apiHost + "/tree/nodeinfo",
                                        data: {"CGBID": Utils.safeId2id(p.data.id)},
                                        cache: false,
                                        success: function (meta) {
                                            resolve(meta["ntMut"])
                                        },
                                        error: reject
                                    })
                                })
                            })
                            Promise.all(reqParentsNtMut).then(ntMutSet => {
                                meta["parentsMut"] = []
                                for (const it of ntMutSet) {
                                    meta["parentsMut"].push(...it)
                                }
                                let f = formatMeta(meta, cgbid)
                                resolve({
                                    "raw": meta,
                                    "formatted": f.metaFormatted,
                                    "translated": f.metaTranslated,
                                })
                            })
                        } else {
                            let f = formatMeta(meta, cgbid)
                            resolve({
                                "raw": meta,
                                "formatted": f.metaFormatted,
                                "translated": f.metaTranslated,
                            })
                        }
                    })
                },
                error: reject
            })
        })
    }

    this.getPangoLineage = function (accessionNumber) {
        return new Promise((resolve, reject) => {
            $.ajax({
                url: appInfo.ncovHost + "/es/genome/query",
                data: {"q": accessionNumber},
                cache: false,
                success: function (res) {
                    let lineages = res.result.data.map(x => x.lineage).join(",")
                    resolve(lineages)
                }
            })
        })
    }

    function formatMeta(meta, cgbid) {
        let node = instance.getCurrentTree().findById(Utils.id2safeId(cgbid))
        let isInnerNode = Utils.isInnerNode(node)
        let metaFormatted = {}

        // inner and leaf common fields
        metaFormatted["CGBID"] = "CGB" + cgbid
        metaFormatted["ntMut"] = Utils.formatNTMutation(meta["ntMut"])
        metaFormatted["aaMut"] = Utils.formatAAMutation(meta["aaMut"])
        metaFormatted["parentsMut"] = meta["parentsMut"] || "-"

        if (!node.parent) {
            metaFormatted["branchLength"] = "-"
        } else {
            switch (instance.getCurrentSampleParam().getData().branchLengthType) {
                case c.BRANCH_LENGTH_TYPE_TIME:
                    metaFormatted["branchLength"] = (node.data.attr.len - node.parent.data.attr.len) + " days"
                    break
                case c.BRANCH_LENGTH_TYPE_MUTATION:
                    metaFormatted["branchLength"] = node.data.attr.len + (node.data.attr.len > 1 ? " mutations" : " mutation")
                    break
                case c.BRANCH_LENGTH_TYPE_DIVERGENCE:
                    metaFormatted["branchLength"] = (node.data.attr.len / (29800 - 100 + 1)).toFixed(6)
                    break
                default:
                    break
            }
        }

        if (isInnerNode) {
            metaFormatted["numOfChildren"] = node.data.attr.numOfChildren || "-"
            metaFormatted["numOfLeaves"] = node.data.attr.size || "-"

            metaFormatted["inferedDate"] = Utils.date2YMD(Utils.parseDate(meta["inferedDate"])) || "-"
            metaFormatted["confidence"] = meta["dateUpwardOffset"] || meta["dateDownwardOffset"]
                ? (Utils.date2YMD(Utils.parseDate(meta["inferedDate"] - meta["dateDownwardOffset"])) +
                    " - " + Utils.date2YMD(Utils.parseDate(meta["inferedDate"] + meta["dateUpwardOffset"])))
                : "-";
        } else {
            let country = countryCodeMapping[node.data.attr.country]
            let countryName = Utils.specialRegionNameWarp(country)
            metaFormatted["StrainName"] = meta["strainName"] || "-"
            metaFormatted["gender"] = Utils.formatGender(meta["gender"])
            metaFormatted["date"] = Utils.date2YMD(Utils.parseDate(meta["date"])) || "-"
            metaFormatted["age"] = Utils.formatAge(meta["age"])
            metaFormatted["countryName"] = countryName || "-"
            metaFormatted["province"] = meta["province"] || "-"
            metaFormatted["accessionNumber"] = meta["accessionNumber"] || "-"
            metaFormatted["pangoLineage"] = meta["pangoLineage"] || "-"
        }

        let translateMapping = {
            "CGBID": "CGB ID",
            "parentsMut": cgb.translator.str("parents_mut"),
            "branchLength": cgb.translator.str("branch_length"),
            "numOfChildren": cgb.translator.str("no_of_children"),
            "numOfLeaves": cgb.translator.str("no_of_leaves"),
            "gender": cgb.translator.str("gender"),
            "date": cgb.translator.str("collection_date"),
            "age": cgb.translator.str("patient_age"),
            "countryName": cgb.translator.str("S0019"),
            "province": cgb.translator.str("province"),
            "accessionNumber": cgb.translator.str("acc_num"),
            "inferedDate": cgb.translator.str("inf_date"),
            "confidence": cgb.translator.str("confidence_in"),
            "ntMut": cgb.translator.str("mutation_nt"),
            "aaMut": cgb.translator.str("mutation_aa"),
            "StrainName": cgb.translator.str("S0021"),
            "pangoLineage": cgb.translator.str("pango_lineage"),
        }

        let metaTranslated = Object.assign({}, metaFormatted)
        for (const key of Object.keys(metaTranslated)) {
            if (!translateMapping.hasOwnProperty(key)) continue
            let v = metaTranslated[key]
            delete metaTranslated[key]
            metaTranslated[translateMapping[key]] = v
        }

        // 按照顺序显示
        let fieldOrders = [
            "StrainName",
            "accessionNumber", "CGBID", "numOfChildren", "numOfLeaves",
            "branchLength", "ntMut", "aaMut",
            "inferedDate", "confidence", "date", "age",
            "gender", "countryName", "province",
            "parentsMut", "pangoLineage"
        ]
        let tmpMetaFormatted = {}
        let tmpMetaTranslated = {}
        for (let fieldName of fieldOrders) {
            if (fieldName in metaFormatted) {
                tmpMetaFormatted[fieldName] = metaFormatted[fieldName]
            }
            if (fieldName in metaTranslated) {
                tmpMetaTranslated[fieldName] = metaTranslated[fieldName]
            }
            if (fieldName in translateMapping
                && translateMapping[fieldName] in metaTranslated) {
                tmpMetaTranslated[translateMapping[fieldName]] = metaTranslated[translateMapping[fieldName]]
            }
        }
        metaFormatted = tmpMetaFormatted
        metaTranslated = tmpMetaTranslated

        return {
            metaFormatted: metaFormatted,
            metaTranslated: metaTranslated
        }
    }

    /**
     * 默认根据区域上色方案
     * @returns {{}}
     */
    function defaultRegionsColor() {
        const obj = {}

        obj.getDefaultColor = function () {
            return {
                "Asia": "#65c2a5",
                "Europe": "#fc8d62",
                "Africa": "#8d9fcb",
                "Oceania": "#e789c3",
                "North America": "#a6d854",
                "Antarctica": "#fed92f",
                "South America": "#e5c494",
            }
        }

        obj.update = function () {
            // 占位函数
        }

        return obj
    }

    /**
     * 默认根据国家上色方案
     * @returns {{byCountries: {}, byRegions: {}}}
     */
    function defaultCountriesColor() {
        const obj = {
            byCountries: {},
            byRegions: {},
        }
        for (const it of countries) {
            const a = {
                diallingCode: it.diallingCode,
                countryName: it.countryName,
                color: it.defaultColor
            }

            obj.byCountries[it.diallingCode] = a
            if (!obj.byRegions.hasOwnProperty(it.continentName)) {
                obj.byRegions[it.continentName] = []
            }
            obj.byRegions[it.continentName].push(a)
        }

        obj.update = function () {
            // 占位函数
        }

        obj.setColor = function (colorMapping) {
            for (const country of Object.keys(colorMapping)) {
                this.byCountries[country].color = colorMapping[country]
            }
        }
        obj.setDefault = function () {
            for (const it of countries) {
                obj.byCountries[it.diallingCode].color = it.defaultColor
            }
        }
        obj.getDefaultCountriesColor = function () {
            const cm = {}
            for (const it of countries) {
                cm[it.diallingCode] = it.defaultColor
            }
            return cm
        }
        obj.getSchemaByRegions = function () {
            return this.byRegions
        }
        return obj
    }

    /**
     * 默认根据性别上色方案
     * @returns {{}}
     */
    function defaultGenderColor() {
        const obj = {}

        const genderColors = {
            female: "#ffb6b9",
            male: "#8ac6d1",
            unknown: "#e3dede"
        }

        obj.getDefaultColor = function () {
            return {
                F: genderColors.female, M: genderColors.male, "-": genderColors.unknown
            }
        }

        obj.color = obj.getDefaultColor()

        obj.update = function () {
            // 占位函数
        }

        obj.getColor = function () {
            return this.color
        }

        obj.setColor = function (colorMapping) {
            for (const key of Object.keys(colorMapping)) {
                this.color[key] = colorMapping[key]
            }
        }

        return obj

    }

    /**
     * 默认根据年龄上色方案
     * @returns {{}}
     */
    function defaultPatientAgeColor() {
        const obj = {}
        obj.getDefaultColor = function () {
            return [{value: [0, 20], color: "#ccedd2"}, {value: [21, 40], color: "#94d3ac"}, {
                value: [41, 60],
                color: "#52de97"
            }, {value: [61, 80], color: "#32afa9"}, {value: [81, 200], color: "#018383"},]
        }

        obj.color = obj.getDefaultColor()

        obj.update = function () {
            // 占位函数
        }

        obj.getColor = function () {
            return this.color
        }

        obj.getColorByAge = function (age) {
            for (const item of this.color) {
                if (item.value[0] <= age && item.value[1] >= age) {
                    return item.color
                }
            }
            return "#000000"
        }

        obj.setColor = function (colorArray) {
            this.color = colorArray
        }

        return obj
    }

    function defaultNoColorRending() {
        const obj = {}

        obj.update = function () {
        }

        return obj
    }

    /**
     * 默认根据时间上色方案，渐变上色
     */
    function defaultCollectionDate() {
        const obj = {
            scale: d3.scaleTime().range([0, 1]),
            plans: {
                "RdYlBu": d3.interpolateRdYlBu,
                "RdYlGn": d3.interpolateRdYlGn,
                "Blues": d3.interpolateBlues,
                "Greens": d3.interpolateGreens,
                "Oranges": d3.interpolateOranges,
                "Purples": d3.interpolatePurples,
                "Reds": d3.interpolateReds,
                "Warm": d3.interpolateWarm,
                "Cool": d3.interpolateCool,
                "BuGn": d3.interpolateBuGn,
                "BuPu": d3.interpolateBuPu,
                "GnBu": d3.interpolateGnBu,
                "OrRd": d3.interpolateOrRd,
                "PuBuGn": d3.interpolatePuBuGn,
                "PuBu": d3.interpolatePuBu,
                "YlOrBr": d3.interpolateYlOrBr,
                "YlOrRd": d3.interpolateYlOrRd,
            }
        }

        obj.update = function (treeStat) {
            if (!treeStat) {
                treeStat = instance.getCurrentTree().getTreeStat()
            }
            this.scale.domain(treeStat.calc.collectionDateRange)
        }

        obj.getDefault = function () {
            return this.plans[this.getDefaultPlanName()]
        }

        obj.getDefaultPlanName = function () {
            return "Warm"
        }

        obj.getPlansName = function () {
            return Object.keys(this.plans)
        }

        obj.colorPlan = obj.getDefault()

        obj.setColorPlan = function (colorPlanName) {
            this.colorPlan = this.plans[colorPlanName]
        }

        obj.getColorByDate = function (date) {
            return this.colorPlan(this.scale(date))
        }
        return obj
    }

    /**
     * 初始化颜色着色器
     */
    this.initColorSchemer = function () {
        colorSchema = {
            [c.COLOR_SCHEMA_REGIONS]: defaultRegionsColor(),
            [c.COLOR_SCHEMA_COUNTRIES_AND_REGIONS]: defaultCountriesColor(),
            [c.COLOR_SCHEMA_GENDER]: defaultGenderColor(),
            [c.COLOR_SCHEMA_PATIENT_AGE]: defaultPatientAgeColor(),
            [c.COLOR_SCHEMA_COLLECTION_DATE]: defaultCollectionDate(),
            [c.COLOR_SCHEMA_NO_COLOR_RENDING]: defaultNoColorRending(),
        }
    }

    /**
     * 数据过滤
     * @returns {null}
     */
    function filter() {
        if (instance.getCurrentTree() === null) {
            console.error(" DataManager 中没有数据可以过滤，你应该在载入后再执行过滤操作！")
            return null
        }

        instance.getCurrentTree().getTreeData().each(function (it) {
            const result = Object.values(filterFunctions).map(filter => filter.func(it))
            it.data.isFiltered = result.includes(true)
        })

        // 如果叶子节点被过滤了，那么内节点也需要被过滤掉
        // 如果叶子节点没被过滤掉，那么对应的内节点也需要显示出来
        instance.getCurrentTree().getTreeData().leaves().filter((it) => !it.data.isFiltered).forEach(function (it) {
            it.ancestors().forEach(function (parent) {
                if (parent.data.isFiltered) {
                    delete parent.data.isFiltered
                }
            })
        })
    }

    /**
     * 根据国家过滤
     * 例如：countries = ["Chine", "USA"]
     * 将会把 country == "Chine" 或者 country == "USA" 的数据标记为 isFiltered = true
     * @param countries
     */
    this.addFilterByCountries = function (countries) {
        filterFunctions[c.DATA_FILTER_BY_COUNTRIES].setSelected(countries)
        filter()
    }

    /**
     * 根据性别过滤
     * 例如：genders = ["Female", "Male"]
     * 将会把 gender == "Female" 或者 gender == "Male" 的数据标记为 isFiltered = true
     * @param genders
     */
    this.addFilterByGenders = function (genders) {
        filterFunctions[c.DATA_FILTER_BY_GENDER].setSelected(genders)
        filter()
    }

    /**
     * 根据年龄过滤，左右闭区间
     * 例如：ageRange = [10, 20]
     * 将会把 10 <= x <= 20 的数据标记为 isFiltered = true
     * @param ageRange
     */
    this.addFilterByAgeRange = function (ageRange) {
        filterFunctions[c.DATA_FILTER_BY_AGE].setSelected(ageRange)
        filter()
    }

    /**
     * 设置过滤年龄是是否过滤掉缺失年龄的数据
     * @param doOrDont
     */
    this.setFilterByAgeRangeWithMissing = function (doOrDont) {
        filterFunctions[c.DATA_FILTER_BY_AGE].isShowUnknownAge = doOrDont
        filter()
    }

    /**
     * 根据采集时间过滤，左右闭区间
     * 例如：collectionDateRange = [Date(2020-03-20), Date(2020-04-01)]
     * 将会把 Date(2020-03-20) <= x <= Date(2020-04-01) 的数据标记为 isFiltered = true
     * @param collectionDateRange
     */
    this.addFilterByCollectionDateRange = function (collectionDateRange) {
        filterFunctions[c.DATA_FILTER_BY_DATE].setSelected(collectionDateRange)
        filter()
    }

    /**
     * 移除所有过滤条件
     * @returns {null}
     */
    this.clearAllFilter = function () {
        if (this.getCurrentTree() === null) {
            console.error(" DataManager 中没有数据可以过滤，你应该在载入后再执行清除过滤操作！")
            return null;
        }
        Object.values(filterFunctions).forEach(it => it.setDefault())
        filterFunctions[c.DATA_FILTER_BY_AGE].isShowUnknownAge = true
        filter()
    }

    /**
     * 国家过滤器
     * @returns {{}}
     */
    function createFilterWithCountries() {
        const obj = {}
        obj.selected = instance.getCurrentTree().getTreeStat().countries
        obj.byRegions = {}
        for (const it of Object.values(countryCodeMapping)) {
            if (!obj.byRegions.hasOwnProperty(it.continentName)) {
                obj.byRegions[it.continentName] = []
            }
            obj.byRegions[it.continentName].push({
                name: it.countryName, selected: false, stat: it.stat === undefined ? 0 : it.stat
            })
        }
        // 对国家进行排序
        Object.keys(obj.byRegions).forEach((continent) => {
            obj.byRegions[continent].sort((a, b) => {
                if (a.name < b.name) return -1
                if (a.name > b.name) return 1
                return 0
            })
        })
        obj.func = function (it) {
            // 该函数的返回 true 则会被标记为 “已过滤”，false 则不会被标记
            if (!it.data.attr.country) {
                return true
            } else {
                return !this.selected.includes(it.data.attr.country)
            }
        }
        obj.getSelectedByRegions = function () {
            for (const regionName in this.byRegions) {
                for (const country of this.byRegions[regionName]) {
                    country.selected = this.selected.includes(country.name)
                }
            }
            return obj.byRegions
        }
        obj.setSelected = function (selectedCountriesName) {
            this.selected = selectedCountriesName
        }
        obj.setDefault = function () {
            this.selected = instance.getCurrentTree().getTreeStat().countries
        }
        return obj
    }

    /**
     * 性别过滤器
     * @returns {{}}
     */
    function createFilterWithGender() {
        const obj = {}
        obj.selected = instance.getCurrentTree().getTreeStat().genders
        obj.getSelected = function () {
            return this.selected
        }
        obj.func = function (it) {
            // 该函数的返回 true 则会被标记为 “已过滤”，false 则不会被标记
            if (!it.data.attr.gender) {
                return true
            } else {
                return !this.selected.includes(it.data.attr.gender)
            }
        }
        obj.setSelected = function (selectedGendersName) {
            this.selected = selectedGendersName
        }
        obj.setDefault = function () {
            this.selected = instance.getCurrentTree().getTreeStat().genders
        }
        return obj
    }

    /**
     * 年龄过滤器
     * @returns {{}}
     */
    function createFilterWithAge() {
        const obj = {}
        obj.isShowUnknownAge = true
        obj.selected = instance.getCurrentTree().getTreeStat().ageRange
        obj.getSelected = function () {
            return this.selected
        }
        obj.func = function (it) {
            // 该函数的返回 true 则会被标记为 “已过滤”，false 则不会被标记
            if (!it.data.attr.age) {
                return !this.isShowUnknownAge
            } else {
                return it.data.attr.age < this.selected[0] || it.data.attr.age > this.selected[1]
            }
        }
        obj.setSelected = function (selectedRange) {
            this.selected = selectedRange
        }
        obj.setDefault = function () {
            this.selected = instance.getCurrentTree().getTreeStat().ageRange
        }
        return obj
    }

    /**
     * 时间过滤器
     * @returns {{}}
     */
    function createFilterWithDate() {
        const obj = {}
        obj.selected = instance.getCurrentTree().getTreeStat().collectionDateRange
        obj.getSelected = function () {
            return this.selected
        }
        obj.func = function (it) {
            // 该函数的返回 true 则会被标记为 “已过滤”，false 则不会被标记
            if (!it.data.attr.collectionDate) {
                return true
            } else {
                return it.data.attr.collectionDate < this.selected[0] || it.data.attr.collectionDate > this.selected[1]
            }
        }
        obj.setSelected = function (selectedRange) {
            this.selected = selectedRange
        }
        obj.setDefault = function () {
            this.selected = instance.getCurrentTree().getTreeStat().collectionDateRange
        }
        return obj
    }

    /**
     * 请大家一定要记住一句话：早饭一定要吃！当然，不是因为健康不健康，而是因为这是你一天当中最便宜的一顿饭！
     *
     * 什么！！！ 你发现这个注释不对劲了，实不相瞒，上面这句鸡汤是我百度的。好吧，那希望你今天快乐~
     *
     * 还有一个问题：钱德勒和乔伊养的鸡和鸭子最后去哪了？（有奖回答，领奖方式 badxiao@foxmail.com，这是谁的邮箱我也不知道哈）
     */
    function createFilters() {
        filterFunctions = {
            [c.DATA_FILTER_BY_COUNTRIES]: createFilterWithCountries(),
            [c.DATA_FILTER_BY_GENDER]: createFilterWithGender(),
            [c.DATA_FILTER_BY_AGE]: createFilterWithAge(),
            [c.DATA_FILTER_BY_DATE]: createFilterWithDate(),
        }
    }

    /**
     * 解析树 for CGB-2.0
     * @param standContent  树文件
     * @param appendOutGroup 追加外群信息
     * @param treeInstance 树实例
     * @returns {{lenRange: number[], tree: (*|{}), updatedOn: Date}|null}
     */
    function parseTreeData2(standContent, appendOutGroup, treeInstance) {
        const lines = Utils.toLines(standContent)
        if (!lines || lines.length < 5) {
            console.error("不符合 eGPS 格式要求（要求文件中内容不少于 4 行），值为：%d", lines.length)
            return null;
        }
        let totalSequence
        const format = lines.shift()
        let version = formatVersion(format)
        let supportedVersion = appInfo.dataSupportVersion

        // TODO 检查数据版本
        // if (version !== supportedVersion) {
        //     $("#data-version-current").text(version)
        //     $("#data-version-support").text(supportedVersion)
        //     $("#data-version-update-tip").css("display", "")
        //     throw "当前数据版本不支持！"
        // }

        version = null
        supportedVersion = null

        const updatedOn = formatUpdatedOn(lines.shift())

        const genomeSize = formatGenomeSize(lines.shift())
        const mutationRate = lines.shift()
        let treeString = lines.shift()
        let provinceMapping = null
        if (lines.length > 0) {
            provinceMapping = formatProvinceMapping(lines)
        }

        for (let it of countries) {
            countryCodeMapping[it.diallingCode] = it;

            if (!regionsCountryMapping.hasOwnProperty(it.continentName)) {
                regionsCountryMapping[it.continentName] = []
            }

            regionsCountryMapping[it.continentName].push(it)
        }

        let linkMapping = null;
        let accessionNumberMapping = null;

        ///////////////////////////////////////// 解析 inputFile 头部信息的方法 ///////////////////////////////////////////

        function formatGenomeSize(genomeSizeString) {
            const match = genomeSizeString.match(/Genome size (-?\d+)\s+\|\s+considered from (-?\d+) to (-?\d+)/)
            if (!match) {
                console.error("genomeSize 不符合格式要求，值为：%s", genomeSizeString);
                return null;
            }
            return {
                genomeSize: +match[1], considered: {
                    from: +match[2], to: +match[3],
                },
            }
        }

        function formatVersion(val) {
            let match = val.match(/.*(v.*)/)
            if (match) {
                return match[1]
            }
            return null
        }

        function formatUpdatedOn(updatedOnString) {
            /*if (!updatedOnString.match(/Updated on -?\d{6}/)) {
                console.error("UpdatedOn 不符合格式要求，值为：%s", updatedOnString);
                return null;
            }*/
            let dateString = updatedOnString.split(" ").pop();
            let updateDate = "";
            if (dateString.indexOf(":") > -1) {
                let idex = dateString.indexOf(":");
                updateDate = dateString.substring(0, idex);
                totalSequence = dateString.substring(idex + 1, dateString.length);
            }
            return formatCollectionDate(updateDate);
        }

        function formatProvinceMapping(lines) {
            let provinceMapping = {};
            for (const line of lines) {
                if (line === "") {
                    continue
                }
                let array = line.split("\t", 2);
                if (array.length !== 2) {
                    console.error("该行不符合格式要求（正确值应为 index + \\t + province），值为：%s", line);
                    continue;
                }
                provinceMapping[array[0]] = array[1];
            }
            return provinceMapping;
        }

        ///////////////////////////////////////// 解析 tree 信息的方法 ///////////////////////////////////////////

        /**
         * 格式化时间，时间字符串为 6 位数字符串，例如：031120，表示 2020 年 03 月 11 日
         * @param dateString
         *
         * @returns {Date}
         */
        function formatCollectionDate(dateString) {

            /*if (dateString.length !== 6) {
                // console.error("时间格式有误，本应该是长度为 6 的字符串（月日年），但是现在长度为 %d，值为：%s", dateString.length, dateString)
                return null;
            }*/


            return Utils.parseDate(dateString)
        }

        /**
         * 获取 attr 信息
         * @param labelInformationSet
         * @param tree
         */
        function getLabelInformation(labelInformationSet, tree) {
            let attr = null;
            let is_leaf = false;
            if (labelInformationSet.length === 7) {
                // 内节点
                attr = {
                    len: parseFloat(labelInformationSet[0]),
                    size: parseInt(labelInformationSet[2]),
                    numOfChildren: parseInt(labelInformationSet[4]),
                    CGBID: labelInformationSet[6],
                };
                is_leaf = false;
            } else if (labelInformationSet.length === 5) {
                // 叶子节点
                attr = {
                    CGBID: labelInformationSet[0],
                    len: parseFloat(labelInformationSet[2]),
                    country: parseInt(labelInformationSet[4]),
                    // countryName: countryCodeMapping[labelInformationSet[4]].countryName,
                };
                is_leaf = true;
            } else {
                console.error("数据有误，该节点既不符合叶子节点的特征(7、5)，值为：%s，长度为：%d", labelInformationSet, labelInformationSet.length)
                attr = {};
            }

            if (tree.hasOwnProperty("attr")) {
                attr = Object.assign(attr, tree.attr)
            }
            tree.attr = attr;
            // 将 CGBID 重命名为 id 兼容旧版本代码
            tree.id = Utils.id2safeId(tree.attr.CGBID)
            tree.is_leaf = is_leaf
            // tree.cgbid = tree.attr.CGBID
            delete tree.attr.CGBID
        }

        let ancestors = [];
        let tokens = treeString.split(/\s*(;|\(|\)|,|:)\s*/);
        let tree = {}

        let i = 0;
        while (i < tokens.length) {
            let token = tokens[i];
            let subtree;
            switch (token) {
                case '(': // new branchset
                    subtree = {};
                    tree.children = [subtree];
                    ancestors.push(tree);
                    tree = subtree;
                    break;
                case ',': // another branch
                    subtree = {};
                    ancestors[ancestors.length - 1].children.push(subtree);
                    tree = subtree;
                    break;
                case ')': // optional name next
                    tree = ancestors.pop();
                    break;
                default:
                    let miss
                    // 往右找出当前节点的所有描述信息的下标
                    let right = i
                    for (; right < tokens.length; right++) {
                        if (tokens[right] === ',' || tokens[right] === ')') {
                            break;
                        } else if (tokens[right] === '(') {
                            miss = true
                            break
                        }
                    }

                    if (miss) break

                    // 往左找出当前节点的所有描述信息的下标
                    let left = i
                    for (; left >= 0; left--) {
                        if (tokens[left] === ',' || tokens[left] === ')' || tokens[left] === '(') {
                            left++
                            break;
                        }
                    }

                    let subTokens = tokens.slice(left, right)
                    if (subTokens.length === 0) break

                    getLabelInformation(subTokens, tree)

                    tree.str = subTokens.join("")

                    i += subTokens.length - 1
                    subTokens = null;
            }
            if (subtree != null) {
                subtree.length = 0;
                subtree = null;
            }
            token = null;
            i++;
        }

        // 手动增加外群
        if (appendOutGroup) {
            tree.children.unshift({
                attr: {
                    len: 0,
                    size: 0,
                },
                isOutGroup: true,
                id: "iOutGroup",
                strainName: "RaTG13|GX-P1E"
            })
        }

        treeString = tokens = ancestors = linkMapping = accessionNumberMapping = null

        tree = d3.hierarchy(tree)

        if (!treeInstance) {
            treeInstance = instance.getCurrentTree()
        }

        let id2Node = {}
        let branchLengthType = treeInstance.getSampleParam().getData().branchLengthType
        let collapsedNodes = treeInstance.getSampleParam().getData().collapsedNodes || []
        // 预处理
        tree.eachBefore(node => {
            id2Node[node.data.id] = node
            // 判断当前枝长模式
            switch (branchLengthType) {
                case c.BRANCH_LENGTH_TYPE_TIME:
                    if (!node.data || !node.data.attr) break
                    node.data.attr.collectionDate = Utils.parseDate(node.data.attr.len)
                    break
                case c.BRANCH_LENGTH_TYPE_MUTATION:
                    if (!node.data || !node.data.attr) break
                    node.data.attr.mutationSizeSum = !node.parent ? 0 : ((node.parent.data.attr.mutationSizeSum || 0) + (node.data.attr.len || 0))
                    break
                case c.BRANCH_LENGTH_TYPE_DIVERGENCE:
                    if (!node.data || !node.data.attr) break
                    node.data.attr.divergence = !node.parent ? 0 : ((node.parent.data.attr.divergence || 0) + (node.data.attr.len || 0) / (29800 - 100 + 1))
                    break
            }

            // 标记折叠节点
            if (collapsedNodes.indexOf(Utils.safeId2id(node.data.id)) !== -1) {
                node.data.isCollapse = true
            }
        })

        let statData = statTree2(tree)

        return {
            tree: tree,
            id2Node: id2Node,
            totalSequence: totalSequence,
            updatedOn: updatedOn,
            collectionDateRange: statData.collectionDateRange,
            divergenceRange: statData.divergenceRange,
            mutationSizeRange: statData.mutationSizeRange,
            isThereAnOutgroup: statData.isThereAnOutgroup,
        }
    }

    /**
     * 为每一个节点生成可搜索的文本
     * @param node
     * @returns {string}
     */
    function genSearchableText(node) {
        let labels = []

        if (node.data.attr.accessionNumber) labels.push(node.data.attr.accessionNumber)
        if (node.data.attr.mutation) labels.push(...node.data.attr.mutation)
        if (node.data.attr.province) labels.push(node.data.attr.province)
        if (node.data.attr.country) labels.push(node.data.attr.country)

        return labels.join("")
    }

    /**
     * 生成每个节点的变异位点
     * @param node
     * @returns {*[]}
     */
    function genMutationPosition(node) {
        return node.data.attr.mutation.map((it) => parseInt(it.replace(/[^0-9]/g, "")))
    }

    /**
     * 统计树种的信息
     * @param tree
     */
    function statTree2(tree) {

        let collectionDateRange = null,              // 统计枝长
            divergenceRange = null,
            mutationSizeRange = null

        // 从树中统计一些数据
        tree.eachBefore(function (it) {
            let v;
            // 统计最值
            v = it.data ? it.data.attr ? it.data.attr.collectionDate ? it.data.attr.collectionDate : null : null : null
            if (v) {
                if (!collectionDateRange) {
                    collectionDateRange = [v, v]
                } else {
                    collectionDateRange[0] = Math.min(collectionDateRange[0], v)
                    collectionDateRange[1] = Math.max(collectionDateRange[1], v)
                }
            }

            v = it.data ? it.data.attr ? it.data.attr.divergence ? it.data.attr.divergence : null : null : null
            if (v) {
                if (!divergenceRange) {
                    divergenceRange = [0, v]
                } else {
                    divergenceRange[0] = Math.min(divergenceRange[0], v)
                    divergenceRange[1] = Math.max(divergenceRange[1], v)
                }
            }

            v = it.data ? it.data.attr ? it.data.attr.mutationSizeSum ? it.data.attr.mutationSizeSum : null : null : null
            if (v) {
                if (!mutationSizeRange) {
                    mutationSizeRange = [0, v]
                } else {
                    mutationSizeRange[0] = Math.min(mutationSizeRange[0], v)
                    mutationSizeRange[1] = Math.max(mutationSizeRange[1], v)
                }
            }

        });

        //
        if (collectionDateRange) {
            collectionDateRange[0] = new Date(collectionDateRange[0])
            collectionDateRange[1] = new Date(collectionDateRange[1])
        }

        let isThereAnOutgroup = false
        for (const branch of tree.children) {
            if (branch.data.isOutGroup) {
                isThereAnOutgroup = true
                break
            }
        }

        // 统计每个节点的子节点数量，用于 Ladderize up / Ladderize down
        tree.sum(d => d.children ? 0 : 1)

        // stat.leavesNum = tree.leaves().filter(d => !d.data.isOutGroup).length

        return {
            collectionDateRange: collectionDateRange,
            divergenceRange: divergenceRange,
            mutationSizeRange: mutationSizeRange,
            isThereAnOutgroup: isThereAnOutgroup,
        }
    }
}
