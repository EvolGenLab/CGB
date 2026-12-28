// 数据服务（该脚本运行在子线程中）
// 1. 计算突变频率
//
// @author: Yang Xiao

importScripts(
    "../dependency/d3-5.16.0/d3.min.js",
    "../util.js",
)

let tree = null,                    // 进化树
    id2Node = {},                   // ID > 节点的关系映射
    leafFinalStates = null,         // 叶节点最终状态
    lastUseNode = null              // 上一次使用的节点

/**
 * 初始化数据，当主线程请求到数据后，需要把数据复制一份到该子线程中，便于后续计算
 * @param data
 */
function initData(data) {
    tree = d3.hierarchy(data.tree)
    tree.each(node => {
        node.data = node.data.data
        id2Node[node.data.id] = node
    })
    leafFinalStates = data.leafFinalStates
}

/**
 * 计算突变频率
 * @param id
 */
function calcMutationRate(id) {
    console.time("[耗时]计算突变频率")
    sendMsg(c.ACTION_CALC_MUTATION_RATE_BEGINNING)

    let result, node = id2Node[id]

    lastUseNode = node

    // 如果是根节点
    if (node.parent === null) result = calcMutationRateByRootNode(node)
    else result = calcMutationRateByRegularNode(node)

    // 测试 241 位点的变异频率
    // calcSinglePositionMutationRate(241)

    console.timeEnd("[耗时]计算突变频率")
    sendMsg(c.ACTION_CALC_MUTATION_RATE_DONE, result)
}

/**
 * 计算突变频率，根据根节点计算
 * @param root
 */
function calcMutationRateByRootNode(root) {
    const result = {}, leavesNum = root.leaves().length
    for (const it of leafFinalStates.listOfOnePositionLeavesStates) {
        result[it.position] = it.mutatedLeafIndexes.length / leavesNum
    }
    return result
}

/**
 * 计算突变频率，根据普通节点计算
 * @param node
 */
function calcMutationRateByRegularNode(node) {
    const result = {}, leaves = node.leaves()
    const indexesOfLeaves = leaves.map(function (n) {
        return n.data.attr.index
    })
    for (const it of leafFinalStates.listOfOnePositionLeavesStates) {
        result[it.position] = Utils.intersect(indexesOfLeaves, it.mutatedLeafIndexes).length / leaves.length
    }
    return result
}

function getPositionLeavesStateFromFinalJson(position) {

    // 判断 leafFinalStates 中是否包含该位点
    let positionLeavesState = null
    for (const it of leafFinalStates.listOfOnePositionLeavesStates) {
        if (it.position === position) {
            positionLeavesState = it
            break
        }
    }

    if (positionLeavesState === null) {
        console.error("leafFinalStates 中并不存在这个位点：" + position)
        return null
    }
    return positionLeavesState
}

/**
 * 计算单个节点随时间的变异频率
 * @param position
 */
function calcSinglePositionMutationRate1(position) {

    // =============== 第一步

    // 有效样本
    let vilidSamples = lastUseNode.leaves().filter(function (n) {
        return !n.data.isOutGroup
    })

    let leafState = getPositionLeavesStateFromFinalJson(position)
    // 突变样本
    let mutatedSampleIndexes = leafState.mutatedLeafIndexes

    // =============== 第二步

    // 对有效样本排序并找出最早和最晚的日期
    vilidSamples.sort(function (a, b) {
        return a.data.attr.collectionDate - b.data.attr.collectionDate
    })
    const earliestDate = vilidSamples[0].data.attr.collectionDate,
        lastestDate = vilidSamples[vilidSamples.length - 1].data.attr.collectionDate,
        totalCountss = new Array(Utils.getDaysByTowDate(lastestDate, earliestDate) + 1)

    // =============== 第三步

    vilidSamples.forEach(function (n) {
        let days = Utils.getDaysByTowDate(n.data.attr.collectionDate, earliestDate)
        if (totalCountss[days] === undefined) totalCountss[days] = 1
        else totalCountss[days]++
    })

    // =============== 第四步

    let vilidSampleIndexes = vilidSamples.map(function (n) {
        return n.data.attr.index
    })
    // 有效样本在目标位点有突变的样本
    let vilidMutatedSampleIndexes = Utils.intersect(vilidSampleIndexes, mutatedSampleIndexes)
    let vilidMutatedSamples = vilidSamples.filter(function (n) {
        return vilidMutatedSampleIndexes.includes(n.data.attr.index)
    })

    // =============== 第五步

    let mutatedCountss = new Array(totalCountss.length)
    vilidMutatedSamples.forEach(function (n) {
        let days = Utils.getDaysByTowDate(n.data.attr.collectionDate, earliestDate)
        if (mutatedCountss[days] === undefined) mutatedCountss[days] = 1
        else mutatedCountss[days]++
    })

    // =============== 滑动计算

    const window = 5
    let mt = Utils.movingAverage(mutatedCountss, window)
    let tt = Utils.movingAverage(totalCountss, window)

    // 结果
    let frq = []
    for (let i = 0; i < mt.length; i++) {
        frq.push(mt[i] / tt[i])
    }

    let firstDate = new Date(earliestDate)
    firstDate.setDate(firstDate.getDate() + Math.floor(window / 2))

    let result = []
    frq.forEach(function (v, i) {
        let date = new Date(firstDate)
        date.setDate(date.getDate() + i)
        result.push({
            date: date,
            value: v
        })
    })

    // ============== 封装一下计算结果

    result = {
        mut: leafState.mutItems.length >= 1 ? leafState.mutItems[0] : null,
        freq: result
    }

    return result
}

/**
 * 计算单个位点随时间变异频率
 * @param position
 * @returns {{}}
 */
function calcSinglePositionMutationRate(position) {
    console.time("[耗时]计算单个位点随时间变异频率")
    sendMsg(c.ACTION_CALC_SINGLE_POSITION_MUTATION_RATE_BEGINNING)

    let result = calcSinglePositionMutationRate1(position)

    console.timeEnd("[耗时]计算单个位点随时间变异频率")
    sendMsg(c.ACTION_CALC_SINGLE_POSITION_MUTATION_RATE_DONE, result)
    return result
}

/**
 * 发送消息到主线程
 * @param action
 * @param data
 */
function sendMsg(action, data) {
    const msg = {
        action: action
    }
    if (data) msg.data = data
    postMessage(msg)
}

onmessage = function (event) {
    const message = event.data,
        action = message.action,
        data = message.data

    const handlers = {
        [c.ACTION_INIT_TREE]: initData,
        [c.ACTION_CALC_MUTATION_RATE]: calcMutationRate,
        [c.ACTION_CALC_SINGLE_POSITION_MUTATION_RATE]: calcSinglePositionMutationRate,
    }

    if (!handlers.hasOwnProperty(action)) {
        console.error("Unknown action: " + action)
        return
    }
    if (data) handlers[action](data)
    else handlers[action]()
}


// /**
//  * 计算突变频率，耗时较长
//  * @param id 节点 ID
//  */
// function calcMutationRate(id) {
//     console.time("[耗时]计算突变频率")
//     sendMsg(c.ACTION_CALC_MUTATION_RATE_BEGINNING)
//
//     const result = {},
//         node = id2Node[id],
//         indexToPosition = {}
//
//     // 翻转一下
//     Object.keys(leafFinalStates).forEach(function (position) {
//         leafFinalStates[position].forEach(function (index) {
//             if (!indexToPosition.hasOwnProperty(index)) {
//                 indexToPosition[index] = []
//             }
//             indexToPosition[index].push(position)
//         })
//     })
//
//     const mutationOfMonth = {}
//     const leaves = node.leaves()
//
//     leaves.forEach(function (d) {
//         if (!indexToPosition.hasOwnProperty(d.data.attr.index)) {
//             return
//         }
//
//         // 位点变异次数
//         indexToPosition[d.data.attr.index].forEach(function (position) {
//             if (!result.hasOwnProperty(position)) {
//                 result[position] = {rate: 0, nodeNum: 1}
//             }
//             result[position].rate++
//         })
//
//         // 月份变异统计
//         let dateAndMonth = null
//         if (d.data.attr.collectionDate) {
//             dateAndMonth = new Date(d.data.attr.collectionDate)
//             dateAndMonth.setDate(1)
//
//             if (!mutationOfMonth.hasOwnProperty(dateAndMonth)) {
//                 mutationOfMonth[dateAndMonth] = []
//             }
//             mutationOfMonth[dateAndMonth].push(d.data.attr.index)
//         }
//     })
//
//     const positionCountMonth = {}
//
//     // 位点月份变异次数
//     Object.keys(indexToPosition).forEach(function (index) {
//         Object.keys(mutationOfMonth).forEach(function (month) {
//             if (mutationOfMonth[month].includes(index)) {
//                 indexToPosition[index].forEach(function (position) {
//                     if (!positionCountMonth.hasOwnProperty(position)) {
//                         positionCountMonth[position] = {}
//                     }
//                     if (!positionCountMonth[position].hasOwnProperty(month)) {
//                         positionCountMonth[position][month] = 0
//                     }
//                     positionCountMonth[position][month] += 1
//                 })
//             }
//         })
//     })
//
//     // 位点月份变异频率
//     Object.keys(positionCountMonth).forEach(function (position) {
//         Object.keys(positionCountMonth[position]).forEach(function (month) {
//             positionCountMonth[position][month] /= mutationOfMonth[month].length
//         })
//         Object.keys(mutationOfMonth).forEach(function (month) {
//             if (!positionCountMonth[position].hasOwnProperty(month)) {
//                 positionCountMonth[position][month] = 0
//             }
//         })
//     })
//
//     Object.keys(result).forEach(function (position) {
//         result[position].rate /= leaves.length
//         result[position].freqByMonth = positionCountMonth[position]
//     })
//
//     console.timeEnd("[耗时]计算突变频率")
//     sendMsg(c.ACTION_CALC_MUTATION_RATE_DONE, result)
// }
