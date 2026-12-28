// 常量
const c = {

    LAYOUT_RECTANGULAR: "layout-rectangular",
    LAYOUT_CIRCULAR: "layout-circular",
    LAYOUT_SPIRAL: "layout-spiral",
    LAYOUT_SLANT: "layout-slant",
    LAYOUT_RADIAL: "layout-radial",

    SCALE_COLLECTION_DATE: "scale_collectionDate",
    SCALE_MUTATION: "scale_mutation",
    SCALE_DIVERGENCE: "scale_divergence",

    // Event 事件
    EB_GLOBAL_LOADING_MASK: "eb_global_loading_mask",
    EB_TREE_INIT_LOADED: "eb_tree_init_loaded",                       //
    EB_VIEWING_TREE_CHANGED: "eb_viewing_tree_changed",               // 当前正在展示的树被改变了
    EB_NODE_SELECT_CHANGED: "eb_node_select_changed",                 // 当前选中的节点被改变了
    EB_SAMPLE_PARAM_REFRESH: "listener_sample_param_refresh",
    EB_NODE_CLICK: "listener_node_click",
    EB_ZOOM: "listener_zoom",
    EB_UPDATE_MUTATION_FREQUENCY: "listener_update_mutation_frequency",
    EB_DRAWING: "LISTENER_DRAWING",
    EB_DRAWING_DONE: "LISTENER_DRAWING_DONE",
    EB_CALC_MUTATION_RATE_BEGINNING: "LISTENER_CALC_MUTATION_RATE_BEGINNING",
    EB_CALC_MUTATION_RATE_DONE: "LISTENER_CALC_MUTATION_RATE_DONE",
    EB_CALC_SINGLE_POSITION_MUTATION_RATE_BEGINNING: "LISTENER_CALC_SINGLE_POSITION_MUTATION_RATE_BEGINNING",
    EB_CALC_SINGLE_POSITION_MUTATION_RATE_DONE: "LISTENER_CALC_SINGLE_POSITION_MUTATION_RATE_DONE",
    EB_DISPLAY_MORE_INFORMATION: "eb_display_more_information",
    EB_DISPLAY_MORE_INFORMATION_DATA: "eb_display_more_information_data",
    EB_LOADING_LEAFS: "eb_loading_leafs",
    EB_LOADING_LEAFS_DONE: "eb_loading_leafs_done",
    EB_LANGUAGE_CHANGED: "eb_language_changed",
    EB_BASIC_DATA_LOADED: "eb_basic_data_loaded",
    EB_GENOME_MUT_FREQ_LOADING: "eb_genome_mut_freq_loading",
    EB_GENOME_MUT_FREQ_LOADED: "eb_genome_mut_freq_loaded",
    EB_RETURNED_EMPTY_TREE: "eb_returned_empty_tree",
    EB_REQ_OR_PARSE_ERROR: "eb_req_or_parse_error",
    EB_NO_ANY_SEARCHED: "eb_no_any_searched",

    DATA_LOADING_REQUESTING: "data_loading_requesting",
    DATA_LOADING_PARSING: "data_loading_parsing",
    DATA_LOADING_BUILDING: "data_loading_building",
    DATA_LOADING_DRAWING: "data_loading_drawing",
    DATA_LOADING_DONE: "data_loading_done",

    // 检查项
    CHECK_BRANCH_LENGTH_TYPE: "check_branch_length_type",
    CHECK_COLOR_SCHEMA: "check_color_schema",

    // sample API 参数：枝长类型
    BRANCH_LENGTH_TYPE_TIME: 0,
    BRANCH_LENGTH_TYPE_MUTATION: 1,
    BRANCH_LENGTH_TYPE_DIVERGENCE: 2,

    MODE_PHYLOGRAM: "mode_phylogram",
    MODE_CLADOGRAM_ALIGN_TO_TIP: "mode_cladogram-align-to-tip",
    MODE_CLADOGRAM_EQUAL_LENGTH: "mode_cladogram-equal-length",
    MODE_INNER_CLADOGRAM: "mode_inner-cladogram",

    CSS_CIRCULAR_BG_CIRCLE: "circular_bg_circle",
    CSS_CIRCULAR_BG_TEXT: "circular_bg_text",
    CSS_LABEL_TEXT: "label_text",
    CSS_FILTERED_LINK: "filtered_link",

    ID_LABEL_TEXT_BG_WHITE: "label-bg-white",
    ID_LABEL_LEAFS_NAME_ANNOTATION_COLOR: "id_label_leafs_name_annotation_color",

    STR_NAME: "name",
    STR_MUTATION: "mutation",
    STR_SORT_ASC: "asc",
    STR_SORT_DESC: "desc",

    COLOR_SCHEMA_NO_COLOR_RENDING: "no_color_rending",
    COLOR_SCHEMA_REGIONS: "regions",
    COLOR_SCHEMA_COUNTRIES_AND_REGIONS: "countries_and_regions",
    COLOR_SCHEMA_GENDER: "gender",
    COLOR_SCHEMA_PATIENT_AGE: "patient_age",
    COLOR_SCHEMA_COLLECTION_DATE: "collection_date",
    COLOR_SCHEMA_CUSTOMIZATION: "customization",

    DATA_FILTER_BY_COUNTRIES: "data_filter_by_countries",
    DATA_FILTER_BY_GENDER: "data_filter_by_gender",
    DATA_FILTER_BY_AGE: "data_filter_by_age",
    DATA_FILTER_BY_DATE: "data_filter_by_date",

    ANNOTATION_SIDEWARD_CLADE: "annotation_sideward_clade",
    ANNOTATION_INTERNAL_NODE_IN_SITU: "annotation_internal_node_in_situ",
    ANNOTATION_INTERNAL_NODE_TO_LEAF: "annotation_internal_node_to_leaf",
    ANNOTATION_LEAF_NAME: "annotation_leaf_name",

    // DATA_FORMATTER: "%b %d, %Y",
    DATA_FORMATTER: "%Y/%m/%d",

    ACTION_INIT_TREE: "ACTION_INIT_TREE",
    ACTION_CALC_MUTATION_RATE: "ACTION_CALC_MUTATION_RATE",
    ACTION_CALC_MUTATION_RATE_DONE: "ACTION_CALC_MUTATION_RATE_DONE",
    ACTION_CALC_MUTATION_RATE_BEGINNING: "ACTION_CALC_MUTATION_RATE_BEGINNING",
    ACTION_CALC_SINGLE_POSITION_MUTATION_RATE: "ACTION_CALC_SINGLE_POSITION_MUTATION_RATE",
    ACTION_CALC_SINGLE_POSITION_MUTATION_RATE_DONE: "ACTION_CALC_SINGLE_POSITION_MUTATION_RATE_DONE",
    ACTION_CALC_SINGLE_POSITION_MUTATION_RATE_BEGINNING: "ACTION_CALC_SINGLE_POSITION_MUTATION_RATE_BEGINNING",
}

let appInfo = {
    appVersion: 2.0,                            // 当前软件版本
    dataSupportVersion: "2.0",                  // 当前软件支持的数据版本
    lastVersionInServer: null,                  // 服务器上最新的版本
    apiHost: "https://ngdc.cncb.ac.cn/cgbrest",
    ncovHost: "https://ngdc.cncb.ac.cn/ncov/api"
}

let Utils = {}

Utils.scrollToBottom = function (selector) {
    let element = $(selector).get(0);
    element.scrollTop = element.scrollHeight;
}


Utils.isInnerNode = function (node) {
    return Utils.safeId2id(node.data.id).indexOf(".") !== -1
}

Utils.formatGender = function (genderString) {
    let gender;
    switch (genderString) {
        case "M":
        case "m":
        case "Male":
        case "male":
        case "MALE":
            gender = "Male";
            break

        case "F":
        case "f":
        case "Female":
        case "female":
        case "FEMALE":
            gender = "Female";
            break

        case "":
        case "-":
        case "unknown":
        case "Unknown":
        case "UNKNOWN":
            gender = "Unknown";
            break

        default:
            gender = "-";
            break
    }

    return gender;
}

Utils.formatAAMutation = function (value) {
    if (!value || value.length === 0) return "-"
    let mutStr = []
    for (const key of Object.keys(value)) {
        mutStr.push(`${key}:${value[key].join(",")}`)
    }
    return mutStr.join("<br>")
}

Utils.formatNTMutation = function (value) {
    if (!value || value.length === 0) {
        return "-"
    }
    return value.join(",")
}

/**
 * 将方法转换为 promise
 * @author Yang Xiao
 * @param func
 * @returns {Promise<unknown>}
 */
Utils.functionToPromise = function (func) {
    return new Promise(function (resolve) {
        func()
        resolve()
    })
}

Utils.emptyPromise = function (){
    return new Promise(function (resolve) {
        resolve()
    })
}

/**
 * 精简像素小数位数
 * @param pixel
 * @returns {number}
 */
Utils.fixPixel = function (pixel) {
    return parseFloat(pixel.toFixed(1))
}

Utils.downloadAsTextFile = function (filename, content) {
    let file = new File([content], filename, {
        type: "text/plain",
    });

    let tmpLink = document.createElement("a");
    let objectUrl = URL.createObjectURL(file);

    tmpLink.href = objectUrl;
    tmpLink.download = file.name;
    document.body.appendChild(tmpLink);
    tmpLink.click();

    document.body.removeChild(tmpLink);
    URL.revokeObjectURL(objectUrl);
    file = null
    objectUrl = null
    tmpLink = null
}

Utils.downloadArrayBufferAsFile = function (arrayBuffer, filename) {
    let blob = new Blob([arrayBuffer], {})

    let tmpLink = document.createElement("a");
    let objectUrl = URL.createObjectURL(blob);

    tmpLink.href = objectUrl;
    tmpLink.download = filename;
    document.body.appendChild(tmpLink);
    tmpLink.click();

    document.body.removeChild(tmpLink);
    URL.revokeObjectURL(objectUrl);
    blob = null
    objectUrl = null
    tmpLink = null
}

Utils.fpsMonitor = function () {
    //此代码运行于chrome版本 75.0.3770.100（正式版本）snap （64 位）

    //fps variales
    var frame = 0;
    var allFrameCount = 0;
    var lastTime = Date.now();
    var lastFameTime = Date.now();
    var preFps = 0;

    var loopToGetFps = function () {
        var now = Date.now();  //获取当前时间
        var fs = (now - lastFameTime);  //计算时间差
        var fps = Math.round(1000 / fs); //计算帧率

        lastFameTime = now;
        // not set 0， to get FPS by recording the difference in this value at the beginning and end of the animation
        allFrameCount++;
        frame++;

        if (now > 1000 + lastTime) {
            var fps = Math.round((frame * 1000) / (now - lastTime));

            if (preFps != fps) {
                console.log("fps:", fps);
                preFps = fps;
            }
            frame = 0;
            lastTime = now;
        }

        window.requestAnimationFrame(loopToGetFps);
    }
    loopToGetFps()
}

Utils.formatAge = function (value) {
    try {
        if (value < 0) {
            return "-"
        }
        return value
    } catch (e) {
        return "-"
    }
}

Utils.printDomStat = function () {
    console.log("页面：" + document.querySelectorAll('*').length)
    const groups = cgb.lm.getGroups()
    Object.keys(groups).forEach(k => {
        console.log("图层 " + k + "：" + groups[k].selectAll("*").size())
    })

}

/**
 * 拥挤过滤
 *
 * https://www.jianshu.com/p/389d1c58bc53
 *
 * 描述：
 * 给定的窗口大小，对于拥挤在同一个窗口中的节点，只允许显示一个节点，窗口内的其他节点将被标记为 invisible
 *
 * 大概逻辑：
 * 1. 根据输入数据以及窗口大小创建二维矩阵
 * 2. 清除掉上次过滤可能留下的标记
 * 3. 遍历输入数据，将每条数据映射到二维矩阵中，如果矩阵中该位置等于1，则标记当前这条数据；如果不等于1，则把该位置赋值为1并继续遍历下一条数据
 * 4. 标记结束后可能会出现一些“子节点全部被标记为隐藏的内节点”，需要递归将这种类型的内节点也标记为隐藏
 * 5. 在递归过程中，将已经递归访问过了的数据做标记，不重复访问已标记的数据可以大幅提高递归效率
 * 6. 返回数据
 *
 * @author Yang Xiao
 * @param root 进化树根节点
 * @param window_ [宽，高] 窗口大小，默认 5 x 5
 */
Utils.crowdFilter = function (root, window_) {
    console.time("[耗时]crowdFilter")

    const window = window_ || [5, 5], // 定义窗口宽度和窗口高度 [width, height]
        leaves = root.leaves(),
        xs = leaves.map(n => n.x), ys = leaves.map(n => n.y),
        left = Math.floor(d3.min(xs)), right = Math.floor(d3.max(xs)),
        top = Math.floor(d3.min(ys)), bottom = Math.floor(d3.max(ys)),
        rows = Math.ceil((bottom - top) / window[1]),
        cols = Math.ceil((right - left) / window[0]),
        areas = new Array(rows)

    // console.log("leaves length "+leaves.length)
    for (let i = 0; i < areas.length; i++) areas[i] = new Array(cols)

    // console.time("[耗时]过滤")

    let visibleTotal = 0, invisibleTotal = 0,
        invisibleInnerNode = 0, tags = [],
        row, col, node

    for (let node of root.descendants()) delete node.invisible // 清除掉可能之前存在的 invisible 标记

    for (let i = 0; i < leaves.length; i++) {
        node = leaves[i]

        // 特殊节点不管
        if (node.data.isCollapse || node.data.isOutGroup) {
            visibleTotal++
            continue
        }

        if (node.data.isFiltered) continue

        row = Math.min(rows - 1, Math.ceil((node.y - top) / window[1]) - 1)
        col = Math.min(cols - 1, Math.ceil((node.x - left) / window[0]) - 1)

        try {
            let a = areas[row][col]
        } catch (e) {
            console.log(row, col, "===", rows, cols)
        }

        if (areas[row][col] === 1) {
            invisibleTotal++
            node.invisible = true
        } else {
            areas[row][col] = 1
            visibleTotal++
        }
    }

    // console.timeEnd("[耗时]过滤")

    // console.time("[耗时]递归隐藏内节点")

    for (let i = 0; i < leaves.length; i++) {
        let node = leaves[i], break_, children

        if (!node.invisible) continue // 不管可见的叶节点

        while (1) { // 对于不可见的叶节点，循环判断其父节点的子节点是否也都不可见
            node = node.parent
            if (node === null || node.recursiveTag) break // 已经递归到根节点了，或者已被递归访问过了的节点
            node.recursiveTag = true
            tags.push(node)

            // 如果当前节点下面存在可见的节点的话，停止递归；如果不存在，那么当前节点也标记为 invisible
            children = node.children
            break_ = false
            for (let j = 0; j < children.length; j++) {
                if (!children[j].invisible) {
                    break_ = true
                    break
                }
            }
            if (break_) break

            node.invisible = true
            invisibleInnerNode++
        }
    }

    // 清除递归访问标记，保持数据干净
    for (let i = 0; i < tags.length; i++) delete tags[i].recursiveTag
    tags = null

    areas.length = 0
    leaves.length = 0

    // console.timeEnd("[耗时]递归隐藏内节点")

    console.timeEnd("[耗时]crowdFilter")
    // console.log("总共叶节点：", leaves.length, "过滤后剩：", visibleTotal, "隐藏了：", invisibleTotal)
}

/**
 * 判断当前是否是 IE 浏览器
 * @returns {boolean}
 */
Utils.isIE = function () {
    return (!!window.ActiveXObject || "ActiveXObject" in window)
}

/**
 * 按照指定长度将大数组拆分成若干小数组
 * @param someArray 大数组
 * @param subArrayLength    小数组长度
 * @returns {[]}
 */
Utils.sliceBigArray = function (someArray, subArrayLength) {
    let i = 0, subArrays = []
    while (i < someArray.length) subArrays.push(someArray.slice(i, i += subArrayLength))
    return subArrays
}

/**
 * Transform 属性辅助
 * @param strOrd3Selector
 * @constructor
 */
Utils.transformHelper = function (strOrd3Selector) {
    function TransformHelper(strOrd3Selector) {

        let _translate;
        let _scale;
        let _rotate;
        let _rotateCenter;
        let _skewX;
        let _skewY;

        const pattern = /[a-zA-Z]*\s*\(.*?\)/g
        const translatePattern = /translate\(\s*(.*)\s*,\s*(.*)\s*\)/
        const scalePattern = /scale\(\s*(.*)\s*\)/
        const scalePattern2 = /scale\(\s*(.*)\s*,\s*(.*)\s*\)/
        const rotatePattern = /rotate\(\s*(.*)\s*\)/
        let res = null

        let str = null
        let d3Selector = null

        if (typeof strOrd3Selector == "string") {
            str = strOrd3Selector
        } else {
            d3Selector = strOrd3Selector
            str = d3Selector.attr("transform")
        }

        if (str) {
            while ((res = pattern.exec(str)) != null) {
                if (translatePattern.test(res[0])) {
                    _translate = [parseFloat(RegExp.$1), parseFloat(RegExp.$2)]
                } else if (scalePattern.test(res[0])) {
                    _scale = [parseFloat(RegExp.$1), parseFloat(RegExp.$1)]
                } else if (scalePattern2.test(res[0])) {
                    _scale = [parseFloat(RegExp.$1), parseFloat(RegExp.$2)]
                } else if (rotatePattern.test(res[0])) {
                    const v = RegExp.$1
                    if (v.includes(" ")) {
                        _rotate = parseFloat(v.split(" ")[0])
                        _rotateCenter = [parseFloat(v.split(" ")[1]), v.split(" ")[2]]
                    }
                }
            }
        }

        this.setTranslate = function (x, y) {
            if (!_translate) {
                _translate = [x, y]
            } else {
                _translate[0] = x
                _translate[1] = y
            }
            return this
        }

        this.getTranslate = () => _translate

        this.setScale = function (x, y) {
            if (!_scale) {
                _scale = [x, y]
            } else {
                _scale[0] = x
                _scale[1] = y
            }
            return this
        }

        this.getScale = () => _scale

        this.setRotate = function (deg, rotateCenter) {
            _rotate = deg
            if (rotateCenter) {
                _rotateCenter = rotateCenter
            }
            return this
        }

        this.getRotate = () => _rotate

        this.apply = function () {
            if (d3Selector) {
                d3Selector.attr("transform", this.toString())
            }
        }
        this.toCenter = function () {
            if (d3Selector) {
                d3Selector.attr("transform", this.toString()).attr('transform-origin', 'center');
            }
        }

        this.toString = function () {
            const l = []
            if (_translate) {
                l.push(`translate(${_translate[0]},${_translate[1]})`)
            }
            if (_scale) {
                l.push(`scale(${_scale[0]},${_scale[1]})`)
            }
            if (_rotate) {
                l.push(`rotate(${_rotate} ${_rotateCenter ? _rotateCenter[0] + " " + _rotateCenter[1] : ""})`)
            }
            return l.join(" ")
        }
    }

    return new TransformHelper(strOrd3Selector)
}

/**
 * 将文件切分为一行一行，自动判断换行符 (\r\n 或者 \n)
 * @param anyText
 * @returns {*|string[]}
 */
Utils.toLines = function (anyText) {
    if (!anyText) return null
    let splitter
    if (anyText.indexOf('\r') !== -1) {
        splitter = /\r\n/
    } else {
        splitter = /\n/
    }
    return anyText.split(splitter)
}

/**
 * 解析时间
 * @param dateString 123019
 * @returns {Date}
 */
Utils.parseDate_ = function (dateString) {
    // 年份前缀
    const yearPrefix = "20";

    let month = dateString.slice(0, 2);
    let day = dateString.slice(2, 4);
    let year = yearPrefix + dateString.slice(4, 6);

    month = parseInt(month) - 1;
    day = parseInt(day);
    year = parseInt(year);

    return new Date(year, month, day);
}


/**
 * 解析时间
 * @param dateString yyyy-MM-dd
 * @returns {Date}
 */
Utils.parseDateFromYMD = function (dateString) {
    try {
        let year = dateString.slice(0, 4);
        let month = dateString.slice(5, 7);
        let day = dateString.slice(8, 10);

        month = parseInt(month) - 1;
        day = parseInt(day);
        year = parseInt(year);

        return new Date(year, month, day);
    } catch (e) {
        return null
    }
}

/**
 * 解析时间
 * 默认2019年12月1日为0。正整数表示比这个日期晚多少天；负整数表示早多少天
 * @param date 653
 * @returns {Date}
 */
Utils.parseDate = function (date) {
    if (!date) return null
    // 年份前缀
    const year = "2019-12-01";

    let date_ = parseInt(date);

    let dd = new Date(year);
    dd.setDate(dd.getDate() + date_);
    let year1 = dd.getFullYear();
    let month = (dd.getMonth()) < 10 ? "0" + (dd.getMonth()) : (dd.getMonth());
    let day = dd.getDate() < 10 ? "0" + (dd.getDate()) : (dd.getDate());

    return new Date(year1, month, day);
}

Utils.date2YMD = function (date) {
    if (!date) return null
    return date.format('yyyy-MM-dd');
}


/**
 * 获取两个日期间的相差天数
 * @param date1
 * @param date2
 * @returns {number}
 */
Utils.getDaysByTowDate = function (date1, date2) {
    return Math.floor(Math.abs(date1 - date2) / (24 * 3600 * 1000))
}

/**
 * 两个数组取交集
 * @param array1
 * @param array2
 * @returns {*}
 */
Utils.intersect = function (array1, array2) {
    return array1.filter(function (v) {
        return array2.indexOf(v) > -1
    })
}

/**
 * 简单数组去重
 * @param array
 * @returns {any[]}
 */
Utils.sampleArrayUnique = function (array) {
    if (!array) return array
    return Array.from(new Set(array))
}

/**
 * 滑动平均
 * @param array 数组
 * @param window 窗口大小
 */
Utils.movingAverage = function (array, window) {
    if (window % 2 !== 1) throw new Error("window 必须是奇数")
    if (array.length < window) throw new Error("数组长度比 window 参数短")

    let result = []

    let j = Math.floor(window / 2)
    for (let i = j; i < array.length - j; i++) {
        result.push(Utils.avg(array.slice(i - j, i + j + 1)))
    }
    return result
}

/**
 * 求平均数
 * @param array
 * @returns {number}
 */
Utils.avg = function (array) {
    let s = 0
    array.forEach(function (i) {
        s += i
    })
    return s / array.length
}

Utils.id2safeId = function (idVal) {
    if (idVal) {
        return ("i" + idVal).replaceAll(".", "_")
    }
    return null
}

Utils.safeId2id = function (safeId) {
    if (safeId) {
        return safeId.slice(1).replaceAll("_", ".")
    }
    return null
}

Utils.specialRegionNameWarp = function (regionAndCountry) {
    if ([852, 853, 854].indexOf(regionAndCountry.diallingCode) === -1) {
        return regionAndCountry.countryName
    } else {
        return regionAndCountry.countryName + "*"
    }
}

Utils.isNullStr = function (value) {
    if (typeof (value) === "undefined" || value === null) {
        return true
    } else if (typeof (value) === "string") {
        value = value.trim()
        return value === "" || value.toLowerCase() === "null"
    }
    return false
}

/**
 * 防止函数频繁执行，仅执行最后一次
 * @param fn
 * @param delay
 * @returns {(function(): void)|*}
 */
function debounce(fn, delay) {
    let timer;
    return function () {
        if (timer) {
            clearTimeout(timer);
        }
        timer = setTimeout(() => {
            fn();
        }, delay);
    }
}

function wait(time) {
    return new Promise(function (func) {
        setTimeout(func, time)
    })
}

function createSVGColor(id, color) {
    const f = d3.select("defs").append("filter")
        .attr("x", 0)
        .attr("y", 0)
        .attr("width", 1)
        .attr("height", 1)
        .attr("id", id)

    f.append("feFlood").attr("flood-color", color)
    f.append("feComposite").attr("in", "SourceGraphic").attr("in2", "")
}

/**
 * 生成直线函数
 *
 * y = kx + b
 * @param p1
 * @param p2
 * @returns {function(*): number}
 */
function getLineFunction(p1, p2) {
    const b = (p2.y * p1.x - p1.y * p2.x) / (p1.x - p2.x)
    const k = (p2.y - b) / p2.x

    return function (x) {
        return k * x + b
    }
}

/**
 * 时间格式化
 * @param date
 * @param formatter
 * @returns string|null
 */
function formatDate(date, formatter) {
    if (!date) return null
    if (!formatter) {
        // formatter = "%Y-%m-%d"
        formatter = c.DATA_FORMATTER
    }
    return d3.timeFormat(formatter)(date)
}

function showProgressMask() {
    $("#tree-mask").css("display", "")
    $("div#progress-dialog")
        .css("display", "flex")
        .addClass("animate__animated animate__fadeIn")
}

function hideProgressMask() {
    $("#tree-mask").css("display", "none")
    $("div#progress-dialog")
        .removeClass("animate__animated animate__fadeIn")
        .css("display", "none")
}

/**
 * 简单的提示框
 * @param attr
 * @constructor
 */
function SampleMsgAlert(attr) {
    "use strict";

    attr = attr || {}
    attr.msg = attr.msg || ""
    attr.alertId = "alert-" + new Date().getTime() + "-" + Math.round(Math.random() * 1000)
    attr.delayDestroy = attr.delayDestroy || 3000

    const alertContainerId = "alert-container"
    let alertContainer = $("#" + alertContainerId)

    if (alertContainer.length === 0) {
        $('body').append(`<div id="${alertContainerId}" class="alert-container-warp"></div>`)
        alertContainer = $("#" + alertContainerId)
    }

    alertContainer.append(`
        <div class="alert alert-success alert-dismissible fade show" role="alert" id="${attr.alertId}">
          <span class="alert-msg">${attr.msg}</span>
          <button type="button" class="close" data-dismiss="alert" aria-label="Close">
            <span aria-hidden="true">&times;</span>
          </button>
        </div>
    `)

    $('#' + attr.alertId).alert()

    if (attr.delayDestroy > 0) {
        setTimeout(function () {
            $('#' + attr.alertId).alert("close")
        }, attr.delayDestroy)
    }

    this.destroy = function () {
        $('#' + attr.alertId).alert("close")
    }

    this.updateMsg = function (msg) {
        $('#' + attr.alertId + " .alert-msg").text(msg)
    }
}

/**
 * 简单对话框提示（自动销毁）
 *
 * @param attr
 * @constructor
 */
function SampleMsgDialog(attr) {
    "use strict";

    attr = attr || {}
    attr.title = attr.title || cgb.translator.str("S0017")
    attr.msg = attr.msg || ""
    attr.showNegativeBtn = attr.hasOwnProperty("showNegativeBtn") ? attr.showNegativeBtn : true
    attr.negativeBtnText = attr.negativeBtnText || cgb.translator.str("close")
    attr.negativeBtnFunc = attr.negativeBtnFunc || (() => null)
    attr.showPositiveBtn = attr.hasOwnProperty("showPositiveBtn") ? attr.showPositiveBtn : true
    attr.positiveBtnText = attr.positiveBtnText || cgb.translator.str("S0018")
    attr.positiveBtnFunc = attr.positiveBtnFunc || (() => null)
    attr.dilogId = "dialog-" + new Date().getTime() + "-" + Math.round(Math.random() * 1000)
    attr.backdrop = attr.hasOwnProperty("backdrop") ? attr.backdrop : 'static'

    $("body").append(`
    
    <div class="modal fade" id="${attr.dilogId}" role="dialog"
     aria-labelledby="dialog-already-searched-title" aria-hidden="true" data-backdrop="${attr.backdrop}">
    <div class="modal-dialog modal-dialog-centered modal-lg" role="document">
        <div class="modal-content">
            <div class="modal-header">
                <h5 class="modal-title" id="dialog-advanced-setting-title">${attr.title}</h5>
                <button type="button" class="close" data-dismiss="modal" aria-label="Close">
                    <span aria-hidden="true">&times;</span>
                </button>
            </div>
            <div class="modal-body" style="word-break: break-all"></div>
            <div class="modal-footer">
                ${attr.showNegativeBtn ? '<button type="button" class="btn btn-secondary ng-btn" data-dismiss="modal">' + attr.negativeBtnText + '</button>' : ''}
                ${attr.showPositiveBtn ? '<button type="button" class="btn btn-primary ps-btn" data-dismiss="modal">' + attr.positiveBtnText + '</button>' : ''}
            </div>
        </div>
    </div>
</div>

    `)

    $(`#${attr.dilogId} .modal-body`).html(attr.msg)
    attr.showNegativeBtn ? $(`#${attr.dilogId} .ng-btn`).on("click", attr.negativeBtnFunc) : null
    attr.showPositiveBtn ? $(`#${attr.dilogId} .ps-btn`).on("click", attr.positiveBtnFunc) : null

    $(`#${attr.dilogId}`).modal("show").on('hidden.bs.modal', function (event) {
        $(this).remove()
    })
}