/**
 * 谱系追踪
 *
 * @author Yang Xiao
 * @constructor
 */
function LineageTracing(containerSelector_) {
    'use strict';

    const instance = this
    const container = $(containerSelector_)
    const config = {
        highlightAll: false,
        amNuStrategy: 1,
        bestMatchesShown: 1,
        fastaFileSizeLimit: 5 * 1024 * 1024,    // fasta文件大小限制
        defaultColors: d3.schemeCategory10
    }
    let fastaFile = null,
        traceResult = null,
        traceResultIdMapping = null

    /**
     * trace 单条记录点击高亮
     * 注：如需移除 trace 高亮效果，必须通过 lineageTrace.clearHighlight()
     * @param e
     */
    function traceItemClicked(e) {
        let traceId = $(this).attr("id")
        let trace = traceResultIdMapping[traceId]
        updateToParamAndLm([trace])
    }

    /**
     * 高亮全部 trace
     * 注：如需移除 trace 高亮效果，必须通过 lineageTrace.clearHighlight()
     */
    this.highlightAll = function () {
        updateToParamAndLm(Object.values(traceResultIdMapping))
    }

    /**
     * 将 trace 记录更新到 SampleParam 和 LayoutManager 中
     * @param newTraceSet
     */
    function updateToParamAndLm(newTraceSet) {

        let traceUpdateData = newTraceSet.map(trace => {
            return {
                id: trace.id,
                cgbid: trace.target.replace("CGB", ""),
                color: trace.color,
            }
        })

        let param = cgb.dm.getCurrentSampleParam().getData()
        traceUpdateData.forEach(trace => {
            if (param.selfSelectedNodes.indexOf(trace.cgbid) === -1) {
                param.selfSelectedNodes.push(trace.cgbid)
            }
        })
        cgb.event.emit(c.EB_VIEWING_TREE_CHANGED)

        cgb.lm.setLineages(traceUpdateData)
    }

    /**
     * 移出全部 trace 高亮效果
     */
    this.clearHighlight = function () {
        let currentTraceCgbid = Object.values(traceResultIdMapping).map(trace => trace.target.replace("CGB", ""))
        let param = cgb.dm.getCurrentSampleParam().getData()
        param.selfSelectedNodes = param.selfSelectedNodes.filter(cgbid => currentTraceCgbid.indexOf(cgbid) === -1)
        cgb.event.emit(c.EB_VIEWING_TREE_CHANGED)

        cgb.lm.clearAllLineage()
    }

    /**
     * 导出 trace 结果为 TSV 文件
     */
    this.exportTable = function () {
        const delimiter = "\t"
        const exportField = ["query", "target", "similarity", "mismatch", "differences"]
        const tsvContent = [exportField.join(delimiter)]
        for (const it of traceResult) {
            tsvContent.push(exportField.map(f => it[f] || "").join(delimiter))
        }
        Utils.downloadAsTextFile("TraceResult.tsv", tsvContent.join("\n"))
    }

    this.traceBeforeAsk = function () {
        if (!fastaFile) {
            new SampleMsgDialog({
                msg: cgb.translator.str("ynifff"),
                showPositiveBtn: false
            })
            return
        }
        new SampleMsgDialog({
            title: cgb.translator.str("lineage_tracing"),
            msg: cgb.translator.str("S0024"),
            negativeBtnText: cgb.translator.str("S0022"),
            positiveBtnText: cgb.translator.str("S0023"),
            positiveBtnFunc: instance.trace
        })
    }

    /**
     * 计算 trace
     */
	var intervalID;			
    this.trace = function () {

        $("#lt-trace-result-table tbody").html("")

        let anStrategy = parseInt($("#lt-an-strategy option:selected").val())
        let matchesShown = parseInt($("#lt-matches-shown").val())

        cgb.contr.setDataLoadingHint("Calculating...", c.DATA_LOADING_REQUESTING)

        let param = Object.assign({}, cgb.dm.getCurrentSampleParam().getData())
        param["ambiguousNucletideStrategy"] = anStrategy
        param["numberOfRecord2keep"] = matchesShown
        param["tracingMode"] = 0

        /*增加tracing模式参数*/
        let httpRequest = new XMLHttpRequest();
        let traceUrl = appInfo.apiHost + '/tree/tracing';

        let formData = new FormData();
        formData.append("fastaFile", fastaFile);
        formData.append("paramBean", new Blob([JSON.stringify(param)], {type: "application/json"}));
        httpRequest.responseType = 'text';
        httpRequest.open('POST', traceUrl, true);
        httpRequest.send(formData);
		var timestr;

        httpRequest.onreadystatechange = function () {
            if (httpRequest.readyState==4 && httpRequest.status==200){
					timestr = httpRequest.responseText;
					console.log("====timestr==="+timestr);
					//定时任务每1分钟刷一下
					intervalID = setInterval(showTraceingResult, 30000, timestr);
			}
        };
    }
	
	function stopInterval(){
		console.log("stopping the interval...")
		clearInterval(intervalID);
	}
	
	function showTraceingResult(timestr){
		let httpRequest1 = new XMLHttpRequest();
		let formData1 = new FormData();
        formData1.append("taskId", timestr);
        let traceUrl1 = appInfo.apiHost + '/tree/tracingResult';
		httpRequest1.responseType = 'blob';
        httpRequest1.open('POST', traceUrl1, true);
        httpRequest1.send(formData1);
		httpRequest1.onreadystatechange = function () {
			if (httpRequest1.readyState==4 && httpRequest1.status==200){
			
			if(httpRequest1.response != null && httpRequest1.response.size>0){
					console.log("=====httpRequest1.response==="+httpRequest1.response.size);
					
					cgb.dm.getCurrentTree().parseApiResult(httpRequest1, function (data) {
						if(data != null && data["tracingState"] && data["tracing"]){
						/*if (!data["tracingState"] || !data["tracing"]) {
								stopInterval();
							new SampleMsgDialog({
								msg: "Unable to obtain tracing or tracingState",
								showPositiveBtn: false,
							})
							return
						}*/
						let state = JSON.parse(data["tracingState"])
						console.log("====state==="+state);
						if (state.hasOwnProperty("information") && !state["information"].toLowerCase().includes("success")) {
							
							new SampleMsgDialog({
								msg: "trace error, " + state["information"],
								showPositiveBtn: false,
							})
							return
						}
						traceResultIdMapping = {}
						traceResult = JSON.parse(data["tracing"]).map((it, idx) => {
							it.id = "t" + idx
							it.color = config.defaultColors[idx % config.defaultColors.length]
							traceResultIdMapping[it.id] = it
							return it
						})
							
							instance.refreshTable()
							console.log("loading tracing result success");
							cgb.contr.setDataLoadingHint("Done", c.DATA_LOADING_DONE)
							
						}
					}, function (e) {
						console.log(e)
					})
			}
			}

			

        };
		
	}			   
    /**
     * 刷新 trace 表格
     */
    this.refreshTable = function () {
        drawTable()
        disableSomeBtn()
    }

    function mockData() {
        return [
            {
                "Query": "hCoV19/Finland/THL202122821/2021",
                "Target": "CGB5519603",
                "Similarity": 0.999764,
                "Mismatch": 2,
                "Differences": "C100T, C21301T",
            },
            {
                "Query": "hCoV19/Finland/THL202122821/2021",
                "Target": "CGB3092442.3503125",
                "Similarity": 0.999764,
                "Mismatch": 2,
                "Differences": "C100T, C21301T",
            },
            {
                "Query": "hCoV19/Finland/THL202122821/2021",
                "Target": "CGB2437061.3707527",
                "Similarity": 0.999764,
                "Mismatch": 2,
                "Differences": "C100T, C21301T",
            },
        ]
    }

    function drawTable() {
        let html = []
        for (const it of traceResult) {
            html.push(`
                <tr id="${it.id}">
                    <td>${it.query}</td>
                    <td>${it.target}</td>
                    <td>${it.similarity}</td>
                    <td>${it.mismatch}</td>
                    <td>${it.differences}</td>
                    <td>
                        <div class="colorpicker-default colorpicker-48 colorpicker-element d-flex align-items-center"  data-id="${it.id}">
                                <span class="colorpicker-input-addon" data-original-title="" title="" tabindex="0">
                                <i></i>
                                </span>
                        </div>
                    </td>
                </tr>
            `)
        }
        $("#lt-trace-result-table tbody").html(html.join(""))

        for (const it of traceResult) {
            $(`${containerSelector_} tr#${it.id}`).on("click", traceItemClicked)
            $(`${containerSelector_} div[data-id=${it.id}]`).colorpicker({
                format: 'hex',
                color: it.color,
            }).on('colorpickerChange colorpickerCreate', colorChanged)
        }
    }

    /**
     * 更新某条 trace 的颜色到 LayoutManager 中
     * @param e
     */
    function colorChanged(e) {
        let id = $(e.target).attr("data-id")
        traceResultIdMapping[id].color = e.value
        cgb.lm.setLineageColor(id, e.value)
    }

    function disableSomeBtn() {
        if (traceResult) {
            $("#lt-highlight-all").removeClass("disabled").prop('disabled', false);
            $("#lt-clear-highlight").removeClass("disabled").prop('disabled', false);
            $("#lt-export-table").removeClass("disabled").prop('disabled', false);
        } else {
            $("#lt-highlight-all").addClass("disabled").prop('disabled', true);
            $("#lt-clear-highlight").addClass("disabled").prop('disabled', true);
            $("#lt-export-table").addClass("disabled").prop('disabled', true);
        }
    }

    function chooseFile(e) {
        const this$ = $(this)

        // 检查文件是否选择:
        if (!this$.val()) {
            console.log("没有选择文件")
            return
        }

        let tmp = this$.prop('files')[0]
        if (tmp.size > config.fastaFileSizeLimit) {
            new SampleMsgDialog({
                msg: cgb.translator.str("file_to_large", (config.fastaFileSizeLimit / 1024 / 1024).toFixed(1) + "MB"),
                showPositiveBtn: false
            })
            return;
        }
        fastaFile = tmp
        $("#lt-fasta-file-name").val(fastaFile.name)
        e.target.value = ""
    }

    function initUI() {
        disableSomeBtn()
        $("#lt-fasta-file").on("change", chooseFile)
        $("#lt-highlight-all").on("click", instance.highlightAll)
        $("#lt-clear-highlight").on("click", instance.clearHighlight)
        $("#lt-export-table").on("click", instance.exportTable)
        $("#lt-trace").on("click", instance.traceBeforeAsk)
    }

    initUI()
}