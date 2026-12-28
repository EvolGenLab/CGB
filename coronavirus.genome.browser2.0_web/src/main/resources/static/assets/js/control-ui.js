function ControlUI() {
    'use strict';

    let loadingProgressIntervalId = null

    function disableSomeBtn(node) {
        if (node === null) {
            const title = "Please select any node before using this feature"
            $("#recolor-btn").addClass("disabled").parent().attr("title", title)
            $("#branchSize-plus").addClass("disabled").parent().attr("title", title)
            $("#branchSize-minus").addClass("disabled").parent().attr("title", title)
            $("#expand-btn").addClass("disabled").parent().attr("title", title)
        } else {
            $("#recolor-btn").removeClass("disabled").parent().attr("title", "Recolor")
            $("#branchSize-plus").removeClass("disabled").parent().attr("title", "Plus branch size")
            $("#branchSize-minus").removeClass("disabled").parent().attr("title", "Minus branch size")
            $("#expand-btn").removeClass("disabled").parent().attr("title", cgb.translator.str("t_recover"))
        }
    }

    function zoomChanged(num) {
        num = parseInt(num)
        $('#c-w-r').val(num)
        $('#c-w-i').val(num)
    }

    function showMoreInformationDialog(cgbid) {
        // $("#dialog-more-information-title").html(cgbid)
        $("#information-loading").css("display", "flex")
        $("#information-data").css("display", "none")
        $("#dialog-more-information").modal('show')
    }

    function setMoreInformation2Dialog(metaWarp) {
        let metaTranslated = metaWarp["translated"]
        const fields = Object.keys(metaTranslated)

        const tr_list = []

        for (const field of fields) {
            // let minFontSize = metaTranslated[field].toString().length > 30 ? "font-12" : ""
            tr_list.push(`
            <tr>
              <td>${field}</td>
              <td class="more-information-value">${metaTranslated[field]}</td>
            </tr>
            `)
        }

        const html = `
        <table class="table table-striped table-borderless table-sm">
          <tbody>
            ${tr_list.join("")}
          </tbody>
        </table>
        `

        $("#information-loading").css("display", "none")
        $("#information-data").css("display", "").html(html)
    }

    function showOrHideLeafsName() {
        const dm = cgb.dm, lm = cgb.lm
        if (dm.getCurrentTree().getTreeData().leaves().length > dm.getMaxLeaves()) {
            new SampleMsgDialog({
                title: cgb.translator.str("S0017"),
                msg: cgb.translator.str("too_many_leaves_l", dm.getMaxLeaves()),
                showPositiveBtn: false
            })
            return
        }

        if (dm.getCurrentTree().getIsLeafsLoaded()) {
            dm.getCurrentTree().setIsLeafsLoaded(false)
            cgb.event.emit(c.EB_VIEWING_TREE_CHANGED)
            lm.refresh()
        } else {
            dm.getCurrentTree().getLeavesName().then(() => {
                cgb.event.emit(c.EB_VIEWING_TREE_CHANGED)
                lm.refresh()
            })
        }
    }

    function viewingTreeChanged() {
        const dm = cgb.dm, lm = cgb.lm
        let sampleParam = dm.getCurrentSampleParam()
        log.debug("Reset param to ui:", sampleParam.getFirstReturnedState(), sampleParam.getData())

        let currentParam = sampleParam.getData()
        let firstReturnedState = sampleParam.getFirstReturnedState()

        // 重置性别选择
        let ss = sampleParam.getSexSelected()
        $("#df-g-m").prop('checked', ss["maleSelected"]);
        $("#df-g-f").prop('checked', ss["femaleSelected"]);
        $("#df-g-u").prop('checked', ss["unknownSelected"]);

        // 更新 Branch Length 控件
        $('input:radio[name=branch-length]').prop('checked', false);
        let targetRadio;
        switch (currentParam.branchLengthType) {
            case c.BRANCH_LENGTH_TYPE_TIME:
                targetRadio = $('input:radio[name=branch-length][value="0"]')
                break
            case c.BRANCH_LENGTH_TYPE_MUTATION:
                targetRadio = $('input:radio[name=branch-length][value="1"]')
                break
            case c.BRANCH_LENGTH_TYPE_DIVERGENCE:
                targetRadio = $('input:radio[name=branch-length][value="2"]')
                break
            default:
                // nothing in here
                break
        }
        targetRadio.prop("checked", true)

        // 更新年龄筛选控件
        $("#df-min-age-num").text(firstReturnedState.ageMin);
        $("#df-max-age-num").text(firstReturnedState.ageMax);

        let ageRange = $('#df-pa-range')
        let ageBounds = [firstReturnedState.ageMin, firstReturnedState.ageMax]
        let ageValues = null
        let tag = firstReturnedState.ageMin === 0 && firstReturnedState.ageMax === 0
        if (tag) {
            ageValues = [0, 0]
        } else {
            ageValues = [
                currentParam.ageStart || firstReturnedState.ageMin,
                currentParam.ageEnd || firstReturnedState.ageMax,
            ]
        }
        try {
            ageRange.rangeSlider("bounds", ageBounds[0], ageBounds[1])
            ageRange.rangeSlider("values", ageValues[0], ageValues[1])
        } catch (e) {
            ageRange.rangeSlider({
                bounds: {
                    min: ageBounds[0],
                    max: ageBounds[1],
                },
                defaultValues: {
                    min: ageValues[0],
                    max: ageValues[1],
                },
                step: 1,
            }).bind("userValuesChanged", function (e, data) {
                // 修改当前树的参数，然后刷新 DM and LM
                dm.getCurrentSampleParam().setAgeRange(data.values.min, data.values.max)
                cgb.refreshDmThenLm()
            });
        }
        // age 特殊情况下不可用
        ageRange.rangeSlider(tag ? "disable" : "enable")

        // 更新时间筛选控件
        $("#df-dr-min-num").text(firstReturnedState.collectionDateStart.format("yyyy-MM-dd"));
        $("#df-dr-max-num").text(firstReturnedState.collectionDateEnd.format("yyyy-MM-dd"));

        let dateRange = $('#df-dr-range')
        let dateBounds = [firstReturnedState.collectionDateStart, firstReturnedState.collectionDateEnd]
        let dateValues = [
            Utils.parseDateFromYMD(currentParam.dateStart) || firstReturnedState.collectionDateStart,
            Utils.parseDateFromYMD(currentParam.dateEnd) || firstReturnedState.collectionDateEnd,
        ]
        try {
            dateRange.dateRangeSlider("bounds", dateBounds[0], dateBounds[1])
            dateRange.dateRangeSlider("values", dateValues[0], dateValues[1])
        } catch (e) {
            dateRange.dateRangeSlider({
                arrows: false,
                bounds: {
                    min: dateBounds[0],
                    max: dateBounds[1],
                },
                defaultValues: {
                    min: dateValues[0],
                    max: dateValues[1],
                },
                step: {days: 1}
            }).bind("userValuesChanged", function (e, data) {
                // 修改当前树的参数，然后刷新 DM and LM
                dm.getCurrentSampleParam().setDateRange(data.values.min, data.values.max)
                cgb.refreshDmThenLm()
            });
        }

        // 更新 current state 区域
        let selectedNodes = ["$selfSelectedNodes"]
        selectedNodes.push(...(currentParam.selfSelectedNodes || [""]).map(x => "CGB" + x))
        selectedNodes.push("$descendantSelectedNode")
        selectedNodes.push(...(currentParam.descendantSelectedNode || [""]).map(x => "CGB" + x))
        $("#cs-selectedNodes").val(selectedNodes.join("\n"))

        let searchCriteriaStr = ["#searchTerms  isFiltered"]
        currentParam.searchCriteria.forEach((sc, i) => {
            searchCriteriaStr.push(sc + "  " + currentParam.isSearchCriteriaFiltered[i])
        })
        $("#cs-searchCriteria").val(searchCriteriaStr.join("\n"))

        $("#cs-collapsedNodes").val((currentParam.collapsedNodes || []).map(x => "CGB" + x).join("\n"))
        // 更新 current state 区域    --结束

        setTotalSequenceAndDateHint()

        // 更新【显示叶子标签】按钮
        if (dm.getCurrentTree().getIsLeafsLoaded()) {
            $("#showLeafs-btn").removeClass("btn-outline-secondary").addClass("btn-secondary")
        } else {
            $("#showLeafs-btn").removeClass("btn-secondary").addClass("btn-outline-secondary")
        }

        // 更新着色器单选中项
        let currentCS = dm.getCurrentTree().getColorSchemaName();
        $('input:radio[name=cs]').prop('checked', false);
        $(`input:radio[name=cs][value="${currentCS}"]`).prop('checked', true);
        $("#cs-c").prop("disabled", true)
        $(".color-adjust").addClass("disabled")
        $(`a[data-id=${$("input:radio[name=cs]:checked").attr('id')}]`).removeClass("disabled")

        // update color schema
        checkIsColorSupport()

        // 是否显示外群
        if (dm.getCurrentTree().isThereAnOutgroup()) {
            // 如果有外群
            $('#c-s-o').prop('disabled', false).prop('checked', true).change(function () {
                if (this.checked) {
                    lm.getCurrentLayout().showOutGroup();
                } else {
                    lm.getCurrentLayout().hideOutGroup();
                }
            });
        } else {
            $('#c-s-o').prop('checked', false).attr('disabled', true)
        }

        let ct = dm.getCurrentTree()
        console.log("CheckSelectedNodeExists: " + ct.getCurrentSelect() + "  FoundInNewTree: " + (ct.getCurrentSelect() && ct.findById(ct.getCurrentSelect().data.id)))
        if (ct.getCurrentSelect() && !ct.findById(ct.getCurrentSelect().data.id)) {
            ct.setCurrentSelect(null)  // 由于是抽样树，之前选中的节点可能会不在新的抽样树中
            console.log("CheckSelectedNodeExists: ClearSelectedNode")
        }
    }

    function setTotalSequenceAndDateHint() {
        const dm = cgb.dm, lm = cgb.lm

        const totalSequence = dm.getCurrentTree().getTotalSequence()
        const globalTotalSequence = dm.getGlobalTree().getTotalSequence()
        let totalSequenceQian = String(totalSequence).replace(/(\d{1,3})(?=(\d{3})+(?:$|\.))/g, '$1,');
        let globalTotalSequenceQian = String(globalTotalSequence).replace(/(\d{1,3})(?=(\d{3})+(?:$|\.))/g, '$1,');

        // 修改界面右侧中间的黄色提示条
        let fromDate = "N/A", toDate = "N/A"
        try {
            fromDate = Utils.date2YMD(dm.getCurrentSampleParam().getFirstReturnedState().collectionDateStart).replaceAll('-', '/')
            toDate = Utils.date2YMD(dm.getCurrentSampleParam().getFirstReturnedState().collectionDateEnd).replaceAll('-', '/')
        } catch (e) {

        }
        $('[data-lang="hqgsb"]').text(cgb.translator.str("hqgsb", totalSequenceQian, fromDate, toDate))
        $('[data-lang="updated-on"]').text(cgb.translator.str("update_on", formatDate(dm.getCurrentTree().getUpdatedOn())))
        $('[data-lang="download_data"]').text(cgb.translator.str("download_data", globalTotalSequenceQian))

        $("#data-hint").css("display", "")
    }

    function checkIsColorSupport() {
        const dm = cgb.dm, lm = cgb.lm
        let branchAllowColorS = {
            [c.BRANCH_LENGTH_TYPE_TIME]: [
                c.COLOR_SCHEMA_COLLECTION_DATE,
                c.COLOR_SCHEMA_COUNTRIES_AND_REGIONS,
                c.COLOR_SCHEMA_NO_COLOR_RENDING,
            ],
            // mutation 和 divergence 模式下没有时间信息，遂不支持时间染色器
            [c.BRANCH_LENGTH_TYPE_MUTATION]: [
                c.COLOR_SCHEMA_COUNTRIES_AND_REGIONS,
                c.COLOR_SCHEMA_NO_COLOR_RENDING,
            ],
            [c.BRANCH_LENGTH_TYPE_DIVERGENCE]: [
                c.COLOR_SCHEMA_COUNTRIES_AND_REGIONS,
                c.COLOR_SCHEMA_NO_COLOR_RENDING,
            ],
        }

        let bl = dm.getCurrentSampleParam().getData().branchLengthType
        let currentColorSchema = dm.getCurrentTree().getColorSchemaName()

        const allBranchLengthSupported = c.COLOR_SCHEMA_COUNTRIES_AND_REGIONS

        if (branchAllowColorS[bl].indexOf(currentColorSchema) === -1) {
            dm.getCurrentTree().setColorSchemaName(allBranchLengthSupported)
            log.debug("已切换到 COLOR_SCHEMA_COUNTRIES_AND_REGIONS")
        }

        $("input:radio[name=cs]").each(function () {
            let this_ele = $(this)
            let this_ele_un_support_hit = $(`#${this_ele.attr("id")}-un-support`)
            if (branchAllowColorS[bl].indexOf(this_ele.val()) === -1) {
                this_ele.prop("disabled", true)
                this_ele_un_support_hit ? this_ele_un_support_hit.css("display", "") : null
            } else {
                this_ele.prop("disabled", false)
                this_ele_un_support_hit ? this_ele_un_support_hit.css("display", "none") : null
            }
        })

    }

    function loadingTo(value) {
        $("#loadingProgress")
            .css("width", value + "%")
            .attr("aria-valuenow", value)
        if (value === 100) {
            $("#page-loader").css("display", "none")
        }
    }

    function openProgress() {

        let loadingProgress = 85
        loadingTo(loadingProgress)
        loadingProgressIntervalId = setInterval(() => {
            // 虚拟进度不会超过 99，进度到 100 只能手动设置，到 100 的话进度遮罩会消失的
            if (loadingProgress >= 99) {
                clearInterval(loadingProgressIntervalId)
                return
            }

            loadingTo(loadingProgress)
            loadingProgress += (12 * Math.random())     // 随机速度
        }, 100)
    }

    function clickedUnselect() {
        cgb.dm.clearAllHighlightAndMarked()
        cgb.lm.refresh()
        cgb.event.emit(c.EB_VIEWING_TREE_CHANGED)
    }

    /**
     * Keep marked nodes 实现流程
     */
    function clickedKeepMarkedNodes() {
        let searchValInputEle = $("#search-val")
        let searchVal = searchValInputEle.val().trim();
        let defaultSearchVal = searchValInputEle.attr("placeholder").trim()
        let param = cgb.dm.getCurrentSampleParam()
        let searchCriteria = param.getData().searchCriteria
        let isSearchCriteriaFiltered = param.getData().isSearchCriteriaFiltered
        let selfSelectedNodes = param.getData().selfSelectedNodes

        if (searchVal.length > 0) {
            if (searchCriteria.length > 0
                && searchCriteria[searchCriteria.length - 1] === searchVal) {
                if (isSearchCriteriaFiltered[isSearchCriteriaFiltered.length - 1] === true) {
                    // Show a dialog ask user should filter again
                    new SampleMsgDialog({
                        title: cgb.translator.str('S0001'),
                        msg: cgb.translator.str('S0005'),
                        negativeBtnText: cgb.translator.str('S0007'),
                        positiveBtnText: cgb.translator.str('S0006'),
                        negativeBtnFunc: () => {
                        },
                        positiveBtnFunc: () => {
                            // do filter again if click yes button
                            cgb.refreshDmThenLm()
                        }
                    })
                    return;
                }
                // set last search criteria filter to true if input value equal the last search criteria
                isSearchCriteriaFiltered[isSearchCriteriaFiltered.length - 1] = true
            } else {
                // add a search criteria and set filter to true
                searchCriteria.push(searchVal)
                isSearchCriteriaFiltered.push(true)
            }
        } else {
            if (!param.hasMarkedNodes()) {
                // Show a dialog ask user if input value is empty
                new SampleMsgDialog({
                    title: cgb.translator.str('S0001'),
                    msg: cgb.translator.str('S0002'),
                    negativeBtnText: cgb.translator.str('S0004'),
                    positiveBtnText: cgb.translator.str('S0003'),
                    negativeBtnFunc: () => {
                    },
                    positiveBtnFunc: () => {
                        // Use default value as search request if click yes button
                        searchValInputEle.val(defaultSearchVal)
                        searchCriteria.push(defaultSearchVal)
                        isSearchCriteriaFiltered.push(true)
                        cgb.refreshDmThenLm()
                    }
                })
                return;
            } else if (searchCriteria.length > 0 && isSearchCriteriaFiltered[isSearchCriteriaFiltered.length - 1] === false) {
                isSearchCriteriaFiltered[isSearchCriteriaFiltered.length - 1] = true
            } else if (param.hasMarkedNodes() && searchCriteria[searchCriteria.length - 1] !== "") {
                searchCriteria.push("")
                isSearchCriteriaFiltered.push(true)
            } else {
                // nothing
            }
        }
        cgb.refreshDmThenLm()

    }

    /**
     * 绑定页面中的各种事件
     */
    function initPage() {
        const dm = cgb.dm, lm = cgb.lm, gb = cgb.gb

        if (env.sensitiveMode) {
            $(".sensitive-obj").css("display", "none")
        }

        $(".download-desktop-a").attr("href", env.desktopDownloadUrl)

        setDrawingMaskSize()

        $("#progress-dialog").on("click", function () {
            return false
        })

        $(function () {
            $('[data-toggle="tooltip"]').tooltip()
        })

        // 滑动条和输入框互相绑定
        //取消滑动条，注释此处
        $('.custom-range').each(function () {
            let boundId = $(this).data('id');
            let id = $(this).attr('id');

            // 正向绑定
            $(this).on('input propertychange', function () {
                let val = $(this).val();
                $('#' + boundId).val(val).trigger('change');
            });

            // 反向绑定
            $('#' + boundId).on('input propertychange', function () {
                let val = $(this).val();
                $('#' + id).val(val).trigger('change');
            });
        });

        $('.alert-update [data-dismiss="alert"]').click(function () {
            $('.alert-update').remove()
        })

        $(".zoom-in").on("click", function () {
            lm.zoomIn()
        })

        $(".zoom-out").on("click", function () {
            lm.zoomOut()
        })

        $(".zoom-reset").on("click", function () {
            lm.zoomReset()
        })

        $(".export-svg").on("click", function () {
            d3_save_svg.save(lm.getSVG().node().cloneNode(true), {
                filename: 'genbrowser-' + dm.getCurrentTree().getName(),
            })
        })

        // --------------------------------- Tree operation -------------------------------------
        $("#do-showAllSamples").on("click", function () {
            dm.getCurrentSampleParam().resetAsDefault()
            cgb.refreshDmThenLm()
        })

        $("#do-setParamByTxt").on("click", function () {

        })

        // Search by 监听回车事件，触发检索
        $("#search-val").keyup(function (event) {
            if (event.keyCode === 13) {
                let searchVal = $(this).val().trim();
                if (searchVal.length === 0) {
                    searchVal = $(this).attr("placeholder").trim()
                    if (searchVal.length === 0) {
                        new SampleMsgDialog({
                            title: cgb.translator.str("yhnetsc"),
                            msg: cgb.translator.str("yhnetsc_l"),
                            showPositiveBtn: false,
                        })
                        return
                    }
                    $(this).val(searchVal)
                }

                let param = dm.getCurrentSampleParam().getData();

                if (param.searchCriteria && param.searchCriteria.length > 0 &&
                    param.searchCriteria[param.searchCriteria.length - 1] === searchVal) {
                    new SampleMsgDialog({
                        title: cgb.translator.str("yhas"),
                        msg: cgb.translator.str("yhas_l"),
                        showPositiveBtn: false,
                    })
                    return;
                }

                param.searchCriteria.push(searchVal)
                param.isSearchCriteriaFiltered.push(false)
                cgb.refreshDmThenLm()

            }
        });

        $("#search-btn").on("click", function () {
            $("#search-val").trigger($.Event('keyup', {keyCode: 13}))
        })

        $("#svm-clear-param").on("click", function () {
            $("#search-val").val("")
            dm.getCurrentSampleParam().releaseNodes()
            cgb.refreshDmThenLm()
        })

        $("#reFilter-yes").on("click", function () {
            cgb.refreshDmThenLm()
        })

        $("#svm-keep-marked-nodes").on("click", clickedKeepMarkedNodes)

        $("#svm-unselect,#cold-search-clear-btn").on("click", clickedUnselect)

        $("#recolor-btn").on("click", function () {
            let currentSelect = dm.getCurrentTree().getCurrentSelect()
            if (currentSelect) {
                const id = currentSelect.data.id
                $('#branch-recolor-id').val(id)
                $('.recolor').modal('show')
            }
        })

        $("#branchSize-plus, #branchSize-minus").on("click", function () {
            let currentSelect = dm.getCurrentTree().getCurrentSelect()
            if (currentSelect) {

                let num
                if ($(this).attr("id") === "branchSize-plus") {
                    num = .3
                } else {
                    num = -.3
                }

                currentSelect.each(function (it) {
                    if (!it.data.custom) {
                        it.data.custom = {}
                    }
                    if (!it.data.custom.hasOwnProperty("lf")) {
                        it.data.custom.lf = 1
                    }
                    if (!it.data.custom.hasOwnProperty("nf")) {
                        it.data.custom.nf = 1
                    }
                    it.data.custom.lf += num
                    it.data.custom.nf += num

                    if (it.data.custom.lf < 1) {
                        it.data.custom.lf = 1
                    }
                    if (it.data.custom.nf < 1) {
                        it.data.custom.nf = 1
                    }
                })
                lm.refresh()
            }
        })

        $("#zoom-in").on("click", function () {
            lm.zoomIn()
        })

        $("#zoom-out").on("click", function () {
            lm.zoomOut()
        })

        $("#expand-btn").on("click", function () {
            let currentSelect = dm.getCurrentTree().getCurrentSelect()
            if (currentSelect) {

                let collapsed = dm.toggleCollapse(Utils.safeId2id(currentSelect.data.id))

                if (collapsed) {
                    $(this).find("i").removeClass().addClass("fa fa-expand")
                } else {
                    $(this).find("i").removeClass().addClass("fa fa-compress")
                }
            }
        })

        $("#showLeafs-btn").on("click", showOrHideLeafsName)

        $("#show-source-from-tips").on("click", function () {
            const d = $(".source-from-tips")
            const this$ = $(this)
            if (this$.hasClass("btn-secondary")) {
                d.css("display", "none")
                this$.removeClass("btn-secondary").addClass("btn-outline-secondary")
            } else {
                d.css("display", "")
                this$.removeClass("btn-outline-secondary").addClass("btn-secondary")
            }
        })

        // --------------------------------- Branch display -------------------------------------

        // Branch length 监听选中事件
        $('input[type=radio][name=branch-length]').change(function () {
            let param = dm.getCurrentSampleParam().getData();
            switch (parseInt(this.value)) {
                case c.BRANCH_LENGTH_TYPE_TIME:
                    lm.switchBranchScaleTo(c.SCALE_COLLECTION_DATE)
                    param.branchLengthType = c.BRANCH_LENGTH_TYPE_TIME
                    checkIsColorSupport()
                    cgb.refreshDmThenLm()
                    break
                case c.BRANCH_LENGTH_TYPE_MUTATION:
                    lm.switchBranchScaleTo(c.SCALE_MUTATION)
                    param.branchLengthType = c.BRANCH_LENGTH_TYPE_MUTATION
                    checkIsColorSupport()
                    cgb.refreshDmThenLm()
                    break
                case c.BRANCH_LENGTH_TYPE_DIVERGENCE:
                    lm.switchBranchScaleTo(c.SCALE_DIVERGENCE)
                    param.branchLengthType = c.BRANCH_LENGTH_TYPE_DIVERGENCE
                    checkIsColorSupport()
                    cgb.refreshDmThenLm()
                    break
                default:
                    console.log("branchLengthType 参数有误，" + this.value)
                    break
            }
        })

        $('#branch4').change(function () {
            lm.toggleLabel()
        })

        // 设置 label 显示什么
        $('#label-type').change(function () {
            let labelType = $(this).children('option:selected').val();
            // label in [name, mutation]
            lm.setLabelType(labelType)
            // lm.getCurrentLayout().setLabelType(labelType);
        })

        // --------------------------------- Tree layout - Rectangular layout -------------------------------------

        $("#nav-rectangular-tab").on("click", function () {
            lm.switchLayout(c.LAYOUT_RECTANGULAR)
        })

        $("#nav-circular-tab").on("click", function () {
            lm.switchLayout(c.LAYOUT_CIRCULAR)
        })

        // 是否显示外群
        $('#r-s-o').change(function () {
            if (this.checked) {
                lm.getCurrentLayout().showOutGroup();
            } else {
                lm.getCurrentLayout().hideOutGroup();
            }
        });

        // 设置 Rotate
        $('#r-r-r').change(function () {
            let v = $(this).val();
            // 0 <= v <= 360
            lm.getCurrentLayout().setRotate(v);
        });

        // rectangular 模式切换 监听选中事件
        $('input[type=radio][name=rectangular-mode]').change(function () {
            let mode = this.value;
            let rectangularLayout = lm.getCurrentLayout();

            let disableAlignToTip = true;

            switch (mode) {
                case "phylogram":
                    disableAlignToTip = false;
                    rectangularLayout.switch2PhylogramMode();
                    break;
                case "cladogram-align-to-tip":
                    rectangularLayout.switch2CladogramAlignToTipMode();
                    break;
                case "cladogram-with-equal-length":
                    rectangularLayout.switch2EqualLengthMode();
                    break;
            }

            let c = $('#r-att');
            c.prop('disabled', disableAlignToTip);
            if (disableAlignToTip) {
                c.prop('checked', false).trigger("change");
            }
            let isChecked = $('#r-show-root').is(":checked");
            if (isChecked) {
                let v = $('#r-rl-r').val();
                lm.getCurrentLayout().setRootLength(v);
            }
        });

        // 是否启用 Align To Tip
        $('#r-att').change(function () {
            if (this.checked) {
                lm.getCurrentLayout().enableAlignToTip();
            } else {
                lm.getCurrentLayout().disableAlignToTip();
            }
        });

        // 是否显示根节点
        $('#r-show-root').change(function () {
            if (this.checked) {
                lm.getCurrentLayout().showRoot();
                $('#r-rl-r').prop('disabled', false)
                $('#r-rl-i').prop('disabled', false)
            } else {
                lm.getCurrentLayout().hideRoot();
                $('#r-rl-r').prop('disabled', true)
                $('#r-rl-i').prop('disabled', true)
            }
        });

        // 设置 根节点 长度
        $('#r-rl-r').change(function () {
            let v = $(this).val();
            var isChecked = $('#r-show-root').is(":checked");
            // 0 <= v <= 100
            if (isChecked) {
                lm.getCurrentLayout().setRootLength(v);
            }
        });

        // 设置连线的圆角程度
        $('#r-c-r').change(function () {
            let v = $(this).val();
            // 0 <= v <= 100
            lm.getCurrentLayout().setCurvature(v);
        });

        // --------------------------------- Tree layout - Circular layout -------------------------------------

        // 设置 Rotate
        $('#c-r-r').on('change', function () {
            let v = $(this).val();
            // 0 <= v <= 360
            lm.getCurrentLayout().setRotate(v);
        });

        // circular 模式切换 监听选中事件
        $('input[type=radio][name=c-mode]').change(function () {
            let mode = this.value;
            let circularLayout = lm.getCurrentLayout();

            let disableAlignToTip = true;

            switch (mode) {
                case "phylogram":
                    disableAlignToTip = false;
                    circularLayout.switch2PhylogramMode();
                    break;
                case "cladogram-align-to-tip":
                    circularLayout.switch2CladogramAlignToTipMode();
                    break;
                case "cladogram-with-equal-length":
                    circularLayout.switch2EqualLengthMode();
                    break;
                case "inner-cladogram":
                    circularLayout.switch2InnerCladogramMode();
                    break;
            }

            let c = $('#c-att');
            c.prop('disabled', disableAlignToTip);
            if (disableAlignToTip) {
                c.prop('checked', false).trigger("change");
            }
        });

        // 是否启用 Align To Tip
        $('#c-att').change(function () {
            if (this.checked) {
                lm.getCurrentLayout().enableAlignToTip();
            } else {
                lm.getCurrentLayout().disableAlignToTip();
            }
        });

        // 是否显示根节点
        $('#c-s-r').change(function () {
            if (this.checked) {
                lm.getCurrentLayout().showRoot();
                $('#c-rl-r').prop('disabled', false)
                $('#c-rl-i').prop('disabled', false)
            } else {
                lm.getCurrentLayout().hideRoot();
                $('#c-rl-r').prop('disabled', true)
                $('#c-rl-i').prop('disabled', true)
            }
        });

        // 设置 根节点 长度
        $('#c-rl-r').change(function () {
            let v = parseInt($(this).val());
            // 0 <= v <= 100
            lm.getCurrentLayout().setRootLength(v);
        });

        // 设置 Start degree
        $('#c-sd-r').change(function () {
            let v = parseInt($(this).val());
            // 0 <= v <= 360
            lm.getCurrentLayout().setStartDegree(v);
        });

        // 设置 Extent degree
        $('#c-ed-r').change(function () {
            let v = parseInt($(this).val());
            // 0 <= v <= 360
            lm.getCurrentLayout().setExtentDegree(v);
        });

        // --------------------------------- Tree layout - Slant layout -------------------------------------

        //zoom加减号按钮
        let num = 0
        $('#icon-jia').click(() => {
            num += 10
            lm.getCurrentLayout().setWholeZoom(num)
        })
        $('#icon-jian').click(() => {
            num -= 10
            lm.getCurrentLayout().setWholeZoom(num)
        })

        // 是否显示外群
        $('#s-so').change(function () {
            if (this.checked) {
                lm.getCurrentLayout().showOutGroup();
            } else {
                lm.getCurrentLayout().hideOutGroup();
            }
        });

        // 设置 Vertical
        $('#s-v-r').change(function () {
            let v = parseInt($(this).val());
            // -50 <= v <= 50
            lm.getCurrentLayout().setVerticalZoom(v)
        });

        // 设置 Horizontal
        $('#s-h-r').change(function () {
            let v = parseInt($(this).val());
            // -50 <= v <= 50
            lm.getCurrentLayout().setHorizontalZoom(v)
        });

        // 设置 Rotate
        $('#s-r-r').change(function () {
            let v = parseInt($(this).val());
            // 0 <= v <= 360
            lm.getCurrentLayout().setRotate(v);
        });


        // circular 模式切换 监听选中事件
        $('input[type=radio][name=r-mode]').change(function () {
            let mode = this.value;

            switch (mode) {
                case "phylogram":
                    lm.getCurrentLayout().switch2PhylogramMode();
                    break;
                case "cladogram":
                    lm.getCurrentLayout().switch2CladogramMode();
                    break;
            }
        });

        // --------------------------------- Tree layout - Spiral layout -------------------------------------


        // --------------------------------- Tree layout - Radial layout -------------------------------------

        // 是否显示外群
        $('#r-so').change(function () {
            if (this.checked) {
                lm.getCurrentLayout().showOutGroup();
            } else {
                lm.getCurrentLayout().hideOutGroup();
            }
        });

        // 设置 Whole
        $('#r-wr').change(function () {
            let v = parseInt($(this).val());
            // -50 <= v <= 50
            lm.getCurrentLayout().setWholeZoom(v)
        });

        // 设置 Rotate
        $('#r-rr').change(function () {
            let v = parseInt($(this).val());
            // 0 <= v <= 360
            lm.getCurrentLayout().setRotate(v);
        });
        $('#s-llr-r')[0].value = '100';
        $('#s-llr-i')[0].value = '100';
        $('#s-llr-r').change(function () {
            let v = parseInt($(this).val());
            lm.getCurrentLayout().setLeafLocationRatio(v);
        });

        // --------------------------------- Data filter -------------------------------------

        $(function () {
            let rcm = dm.getRegionsCountryMapping()
            let html = [];
            for (const region of Object.keys(rcm).sort()) {
                if (region === 'Antarctica') {
                    continue;
                }

                let regionHashCode = region.hashCode()

                const countries = []

                for (const country of rcm[region]) {

                    countries.push(`
<div class="custom-control custom-checkbox custom-control-inline">
    <input type="checkbox" class="custom-control-input df-country" 
    data-region="${regionHashCode}" id="c-${country.diallingCode}" value="${country.diallingCode}">
    <label class="custom-control-label" for="c-${country.diallingCode}" data-lang="DC_${country.diallingCode}">
    ${Utils.specialRegionNameWarp(country)}
    </label>
</div>
            `)
                }

                html.push(`
            <a href="#${regionHashCode}" data-toggle="collapse" class="form-title bg-light border-bottom collapsed" aria-expanded="false">
                <span class="font-14" data-lang="CN_${region.toLowerCase().replaceAll(' ', '_')}">${region}</span>
                <i class="fa fa-chevron-up"></i>
            </a>
            <div class="collapse border-bottom show" id="${regionHashCode}">
                    <div class="form-content bg-light">
                        <div class="form-group row align-items-center mb-1">
                            <div class="col-md-12 font-14">
                                <div class="custom-control custom-checkbox custom-control-inline">
                                    <input type="checkbox" class="custom-control-input countries-select-all" value="${regionHashCode}" id="selectAll_${regionHashCode}">
                                    <label class="custom-control-label" style="color: dodgerblue;font-weight: bold" for="selectAll_${regionHashCode}">Select All</label>
                                </div>
                                ${countries.join('')}
                            </div>
                        </div>
                    </div>
                </div>
        `)
            }

            $("#filter-countries").html(html.join(''));
            $(".countries-select-all").on("change", function () {
                $(`input[data-region=${$(this).val()}]`).prop("checked", this.checked)
            })
            //global选项点击全选
            $('#global-select').on("change", function () {
                $(`.countries-select-all`).prop("checked", this.checked)
                $(`input[class='custom-control-input df-country']`).prop("checked", this.checked)
            })
        })

        $("#df-rc-clear").click(function () {
            let param = dm.getCurrentSampleParam().getData()
            param.hasDoneCountryFilter = false
            param.countryCodes = []
            cgb.refreshDmThenLm()
        })

        // 点击国家过滤显示弹框
        $('.country-regions').on('show.bs.modal', function (e) {
            let countryCodes = dm.getCurrentSampleParam().getData().countryCodes
            // 如果 param 中有 code，则仅显示这些 code
            if (countryCodes && countryCodes.length > 0) {
                $(`.countries-select-all`).prop("checked", false)
                $(`input[class='custom-control-input df-country']`).prop("checked", false)
                let selector = countryCodes.map(x => "#c-" + x).join(",")
                $(selector).prop("checked", true)
            } else {
                $(`.countries-select-all`).prop("checked", true)
                $(`input[class='custom-control-input df-country']`).prop("checked", true)
            }
        });

        // 数据过滤 countries save changes 按钮
        $('#apply-countries-filter').click(function () {
            let selectedDiallingCode = [];
            $('input.df-country').each(function (d) {
                if (this.checked) {
                    selectedDiallingCode.push(parseInt($(this).val()))
                }
            })

            selectedDiallingCode = selectedDiallingCode.sort()
            let allDiallingCode = dm.getCountries().map(x => x.diallingCode).sort()

            let param = dm.getCurrentSampleParam().getData()

            if (selectedDiallingCode.toString() === allDiallingCode.toString()) {
                // 全选即未选
                if (param.countryCodes && param.countryCodes.length > 0) {
                    // 如果曾选择过一部分国家，则置空重获数据
                    param.hasDoneCountryFilter = false
                    param.countryCodes = []
                    cgb.refreshDmThenLm()
                } else {
                    // 如曾未选过国家，则无需操作
                }
            } else {
                // 非全选
                param.hasDoneCountryFilter = true
                param.countryCodes = selectedDiallingCode
                cgb.refreshDmThenLm()
            }
        });

        // Data filter Gender
        $('.df-g').change(function () {
            let maleSelected = $("#df-g-m").is(':checked');
            let femaleSelected = $("#df-g-f").is(':checked');
            let unknownSelected = $("#df-g-u").is(':checked');
            dm.getCurrentSampleParam().setSexSelected(maleSelected, femaleSelected, unknownSelected);
            cgb.refreshDmThenLm()
        })

        // Data filter Gender Clear
        $('#df-g-clear').click(function () {
            let checkboxSet = $('.df-g');
            checkboxSet.prop('checked', true);
            dm.getCurrentSampleParam().setSexSelected(true, true, true);
            cgb.refreshDmThenLm()
        })

        // $('#df-pa-range').rangeSlider().bind("valuesChanged", function (e, data) {
        //     // 修改当前树的参数，然后刷新 DM and LM
        //     dm.getCurrentSampleParam().setAgeRange(data.values.min, data.values.max)
        //     instance.refreshDmThenLm()
        // });

        // Data filter Patient Age
        $('#df-pa-clear').click(function () {
            let firstReturnedState = dm.getCurrentSampleParam().getFirstReturnedState()
            // 年龄范围全部选中
            $("#df-pa-range").rangeSlider("values", firstReturnedState.ageMin, firstReturnedState.ageMax);
            dm.getCurrentSampleParam().setAgeRange(firstReturnedState.ageMin, firstReturnedState.ageMax)
            cgb.refreshDmThenLm()
        })
        $('#r-fdftmaf').change(function () {
            dm.setFilterByAgeRangeWithMissing(this.checked)
            lm.refresh()
        })

        // Data filter Date range
        $('#df-dr-clear').click(function () {
            let firstReturnedState = dm.getCurrentSampleParam().getFirstReturnedState()
            // 时间范围全部选中
            $("#df-dr-range").dateRangeSlider("values", firstReturnedState.collectionDateStart, firstReturnedState.collectionDateEnd);
            dm.getCurrentSampleParam().setDateRange(firstReturnedState.collectionDateStart, firstReturnedState.collectionDateEnd);
            cgb.refreshDmThenLm()
        })

        // --------------------------------- Color schemer -------------------------------------

        $('input[type=radio][name=cs]').on("change", function () {
            $("#cs-c").prop("disabled", true)
            $(".color-adjust").addClass("disabled")
            $(`a[data-id=${$(this).attr('id')}]`).removeClass("disabled")
            dm.switchColorSchemer($(this).val())
            lm.refresh()
        })

        $(".color-adjust").addClass("disabled")

        // 默认选中 Collection Date 的选项，因为 data-manager 中默认使用的是 COLOR_SCHEMA_COLLECTION_DATE
        $("#cs-c-r").prop("checked", true)
        $("a[data-id='cs-c-r']").removeClass("disabled")

        // 点击国家 Adjust 显示弹框
        $('.color-country').on('show.bs.modal', function (e) {
            const regions = dm.getColorSchema()[c.COLOR_SCHEMA_COUNTRIES_AND_REGIONS].getSchemaByRegions()
            const root = $("#cs-countries")

            if (root.attr("data-init") !== "true") {
                const html = []

                for (const region of Object.keys(regions)) {

                    const region_id = "cs_r_" + html.length
                    const countries = []

                    for (const country of regions[region]) {
                        countries.push(`
            
                <div class="col-md-3">
                    <div class="input-group colorpicker-country colorpicker-element mb-2" data-toggle="tooltip" 
                        title="${country.countryName}" data-id="${country.diallingCode}" 
                        data-colorpicker-id="${country.diallingCode}" data-region-name="${region}">
                        <div class="input-group-prepend">
                            <span class="input-group-text colorpicker-input-addon" tabindex="0">
                                <i></i>
                            </span>
                        </div>
                        <div class="input-group-append flex-grow-1 flex-shrink-1 input-wd">
                            <span class="input-group-text input-minwd bg-white d-inline-block text-truncate font-12">${Utils.specialRegionNameWarp(country)}</span>
                        </div>
                    </div>
                </div>
            
                `)
                    }
                    html.push(`
        
            <a href="#${region_id}" data-toggle="collapse" class="form-title bg-light border-bottom">
                <span class="font-14">${region}</span>
                <i class="fa fa-chevron-up"></i>
            </a>
            
            <div class="collapse show border-bottom" id="${region_id}"">
                <div class="form-content bg-light">
                    <div class="form-group row mb-0">
                        ${countries.join('')}
                    </div>
                </div>
            </div>
            
            `)
                }

                root.html(html.join(''))
                root.attr("data-init", true)
                $('[data-toggle="tooltip"]').tooltip()

                for (const region of Object.keys(regions)) {
                    for (const country of regions[region]) {
                        $(`#cs-countries div[data-colorpicker-id=${country.diallingCode}]`).colorpicker({
                            format: 'hex',
                            color: country.color,
                        }).on('colorpickerChange colorpickerCreate', function (e) {
                            $(this).attr('data-color', e.value)
                        })
                    }
                }
            }
        })

        // 保存国家配色方案
        $('#cs-save-change').on('click', function () {
            const colorMapping = {}
            $("#cs-countries div.colorpicker-country").each(function () {
                colorMapping[$(this).attr("data-id")] = $(this).attr("data-color")
            })
            dm.colorByCountries(colorMapping)
            lm.refresh()
            //lm.reAssignColorDraw();
        })

        // 根据大洲重置颜色盘
        $("#cs-rbc1").on("click", function () {
            const schema = dm.getColorSchema()[c.COLOR_SCHEMA_REGIONS].getDefaultColor()
            for (const region of Object.keys(schema)) {
                const color = schema[region]
                $(`#cs-countries div[data-region-name='${region}']`).each(function () {
                    $(this).colorpicker("setValue", color)
                })
            }
        })

        // 根据大洲重置颜色盘
        $("#cs-rbc2").on("click", function () {
            const schema = dm.getColorSchema()[c.COLOR_SCHEMA_COUNTRIES_AND_REGIONS].getDefaultCountriesColor()
            for (const countryName of Object.keys(schema)) {
                const color = schema[countryName]
                $(`#cs-countries div[data-id='${countryName}']`).each(function () {
                    $(this).colorpicker("setValue", color)
                })
            }
        })

        // 点击性别 Adjust 显示弹框
        $('.color-gender').on('show.bs.modal', function (e) {
            const html = []
            const scheme = dm.getColorSchema()[c.COLOR_SCHEMA_GENDER].getColor()

            const nameMapping = {
                F: "Female",
                M: "Male",
                "-": "Unknown"
            }

            for (const key of Object.keys(scheme)) {

                const rk = nameMapping[key]

                html.push(`
        
        <div class="col-md-4">
            <div class="input-group colorpicker-gender colorpicker-element mb-2"
                 data-toggle="tooltip" title="${rk}" data-id="${key}">
                <div class="input-group-prepend">
                    <span class="input-group-text colorpicker-input-addon" tabindex="0">
                          <i></i>
                    </span>
                </div>
                <div class="input-group-append flex-grow-1 flex-shrink-1 input-wd">
                    <span class="input-group-text input-minwd bg-white d-inline-block text-truncate font-12">${rk}</span>
                </div>
            </div>
        </div>
        
        `)
            }

            $('#cs-gender').html(html.join(""))
            $('[data-toggle="tooltip"]').tooltip()

            for (const key of Object.keys(scheme)) {
                $(`#cs-gender div[data-id=${key}]`).colorpicker({
                    format: 'hex',
                    color: scheme[key],
                }).on('colorpickerChange colorpickerCreate', function (e) {
                    $(this).attr('data-color', e.value)
                })
            }
        })

        // 性别保存配色
        $("#cs-save-change-gender").on("click", function () {
            const colorMapping = {}
            $('#cs-gender div.colorpicker-gender').each(function () {
                colorMapping[$(this).attr("data-id")] = $(this).attr("data-color")
            })
            dm.colorByGender(colorMapping)
            lm.refresh()
            //lm.reAssignColorDraw();
        })

        // 性别重置配色
        $("#cs-r-gender").on("click", function () {
            const schema = dm.getColorSchema()[c.COLOR_SCHEMA_GENDER].getDefaultColor()
            for (const key of Object.keys(schema)) {
                const color = schema[key]
                $(`#cs-gender div[data-id=${key}]`).each(function () {
                    $(this).colorpicker("setValue", color)
                })
            }
        })

        function setVertical() {
            let v = $('#r-v-i').val()
            // -50 <= v <= 50
            lm.getCurrentLayout().setVerticalZoom(v)
            let isChecked = $('#r-show-root').is(":checked")
            if (isChecked) {
                let v = $('#r-rl-r').val()
                lm.getCurrentLayout().setRootLength(v)
            }
        }

        function setHorizon() {
            let v = $('#r-h-i').val()
            // -50 <= v <= 50
            lm.getCurrentLayout().setHorizontalZoom(v)
            let isChecked = $('#r-show-root').is(":checked")
            if (isChecked) {
                let v = $('#r-rl-r').val()
                lm.getCurrentLayout().setRootLength(v)
            }
        }

        function genColorSchemaAgeItem(item) {
            return `
        
        <div class="col-md-5 cs-age-item">
            <div class="input-group colorpicker-age colorpicker-element mb-2" 
            data-id="${item.value[0]}-${item.value[1]}">
                <div class="input-group-prepend">
                    <span class="input-group-text colorpicker-input-addon"><i></i></span>
                </div>
                <div class="input-group-append flex-grow-1 flex-shrink-1 input-wd">
                    <span class="input-group-text input-minwd bg-white d-inline-block text-truncate font-12 px-2">
                        ${item.value[0]} ~ ${item.value[1]}
                        <span class="pl-1"><a href="javascript:void(0);" class="text-danger"><i
                                class="fa fa-times-circle"></i></a></span>
                    </span>
                </div>
            </div>
        </div>
        `
        }

        // 点击年龄 Adjust 显示弹框
        $('.color-age').on('show.bs.modal', function (e) {

            if ($(this).attr("init") === "true") {
                return
            } else {
                $(this).attr("init", true)
            }

            const schema = dm.getColorSchema()[c.COLOR_SCHEMA_PATIENT_AGE].getColor()
            const html = []

            for (const item of schema) {
                html.push(genColorSchemaAgeItem(item))
            }

            $("#cs-age").html(html.join(""))

            $('.colorpicker-age-main').colorpicker({
                format: 'hex',
            }).on('colorpickerChange colorpickerCreate', function (e) {
                $(this).attr('data-color', e.value)
            })

            $("#cs-age .text-danger").on("click", function () {
                $(this).closest(".cs-age-item").remove()
            })

            $("#cs-age-add-item").on("click", function () {
                const color = $(".colorpicker-age-main").attr("data-color")
                const value = $(".cs-select-age").rangeSlider("values")
                const age = [value.min, value.max]
                const values = getValueAndColorItemFromPage().map(x => x.value)
                for (const v of values) {
                    if (((age[0] <= v[0] && v[0] <= age[1]) || (age[0] <= v[1] && v[1] <= age[1])) ||
                        ((v[0] <= age[0] && age[0] <= v[1]) || (v[0] <= age[1] && age[0] <= v[1]))) {
                        // 与现有区间重合
                        $("#cs-age-error-tips").css('display', 'block').addClass("animate__animated animate__shakeX")
                        setTimeout(function () {
                            $("#cs-age-error-tips").css('display', 'none').removeClass("animate__animated animate__shakeX")
                        }, 3000)
                        return
                    }
                }

                const item = genColorSchemaAgeItem({color: color, value: age})
                $("#cs-age").prepend(item)
                $(`#cs-age div[data-id='${age[0]}-${age[1]}']`).colorpicker({
                    format: 'hex',
                    color: color
                }).on('colorpickerChange colorpickerCreate', function (e) {
                    $(this).attr('data-color', e.value)
                })
                $("#cs-age .text-danger").on("click", function () {
                    $(this).closest(".cs-age-item").remove()
                })

            })

            for (const item of schema) {
                $(`#cs-age div[data-id='${item.value[0]}-${item.value[1]}']`).colorpicker({
                    format: 'hex',
                    color: item.color
                }).on('colorpickerChange colorpickerCreate', function (e) {
                    $(this).attr('data-color', e.value)
                })
            }

            // 延时初始化年龄选择拖动条，否则会出现进度条位置错乱
            setTimeout(function () {
                let stat = dm.getCurrentTree().getTreeStat()

                $(".cs-select-age").rangeSlider({
                    bounds: {min: stat.ageRange[0], max: stat.ageRange[1]},
                    defaultValues: {min: stat.ageRange[0], max: stat.ageRange[1]},
                    step: 1,
                })
            }, 500)
        })

        // 年龄配色重置
        $("#cs-r-a").on("click", function () {
            const schema = dm.getColorSchema()[c.COLOR_SCHEMA_PATIENT_AGE].getDefaultColor()
            const html = []

            for (const item of schema) {
                html.push(genColorSchemaAgeItem(item))
            }

            $("#cs-age").html(html.join(""))

            $("#cs-age .text-danger").on("click", function () {
                $(this).closest(".cs-age-item").remove()
            })

            for (const item of schema) {
                $(`#cs-age div[data-id='${item.value[0]}-${item.value[1]}']`).colorpicker({
                    format: 'hex',
                    color: item.color
                }).on('colorpickerChange colorpickerCreate', function (e) {
                    $(this).attr('data-color', e.value)
                })
            }
        })

        function getValueAndColorItemFromPage() {
            const items = []
            $(".colorpicker-age").each(function () {
                const this$ = $(this)
                const color = this$.attr("data-color")
                const value = this$.attr("data-id").split("-")
                items.push({value: value, color: color})
            })
            return items
        }

        // 年龄配色保存
        $("#cs-s-a").on("click", function () {
            const color = getValueAndColorItemFromPage()
            dm.colorByPatientAge(color)
            lm.refresh()
            //lm.reAssignColorDraw();
        })

        // 点击日期 Adjust 显示弹框
        $('.color-date').on('show.bs.modal', function (e) {
            if ($(this).attr("init") === "true") {
                return
            } else {
                $(this).attr("init", true)
            }

            let stat = dm.getCurrentTree().getTreeStat()

            $("#date-start").text(formatDate(stat.calc.collectionDateRange[0]))
            $("#date-end").text(formatDate(stat.calc.collectionDateRange[1]))

            const schema = dm.getColorSchema()[c.COLOR_SCHEMA_COLLECTION_DATE]
            const html = []

            for (const name of schema.getPlansName()) {
                html.push(`<option>${name}</option>`)
            }

            $("#cs-date-color-select").html(html.join("")).on("change", function () {
                const plan = $(this).children('option:selected').val()
                $("#cs-date-color-rect").attr("fill", `url(#${plan})`)
            })

            $(`#cs-date-color-select option:contains(${schema.getDefaultPlanName()})`).attr("selected", true).trigger('change')
        })

        $("#cs-date-save").on("click", function () {
            const plan = $("#cs-date-color-select").children('option:selected').val()
            dm.colorByCollectionDate(plan)
            lm.refresh()
            //lm.reAssignColorDraw();
        })

        // 自定义 User Operation
        $("#open-dialog-uo").on("click", function () {
            $("#user-operation-error-hint").html("")
            $("#user-operation-content").val(cgb.dm.getCurrentParamAsUserOperation())
            $('.set_user_operator').modal("show")
        })

        $("#suo-f-u").on("change", function (e) {
            const this$ = $(this)

            // 检查文件是否选择:
            if (!this$.val()) {
                console.log("没有选择文件")
                return
            }

            const file = this$.prop('files')[0]
            $("#user-operation-file-name").val(file.name)
            e.target.value = ""

            const reader = new FileReader()
            reader.onload = function (e) {
                $("#user-operation-content").val(e.target.result)
            }
            reader.readAsText(file)
        })

        $("#update-operation-by-txt").on("click", function () {
            let errorHintEle = $("#user-operation-error-hint")
            errorHintEle.html("")
            let result = cgb.dm.parseUserOperation($("#user-operation-content").val())
            console.log(result)
            if (result.error && result.error.length > 0) {
                errorHintEle.html(result.error.join("<br>"))
                Utils.scrollToBottom(".set_user_operator .modal-body")
                return
            }
            $('.set_user_operator').modal('hide')
            dm.setOperations(result.operations)
            checkIsColorSupport()
            cgb.refreshDmThenLm()
        })

        // 自定义着色选择文件的监听器
        $("#cs-c-f-u").on("change", function (e) {
            const this$ = $(this)

            // 检查文件是否选择:
            if (!this$.val()) {
                console.log("没有选择文件")
                return
            }

            const file = this$.prop('files')[0]

            e.target.value = ""

            const reader = new FileReader()
            reader.onload = function (e) {
                const ccs = dm.parseCCSFile(e.target.result)
                if (ccs === null) {
                    $("#error-read-ccs-tip").css("display", "block").addClass("animate__animated animate__shakeX")
                    setTimeout(function () {
                        $("#error-read-ccs-tip").css("display", "none").removeClass("animate__animated animate__shakeX")
                    }, 3000)
                    return
                }

                $(".color-adjust").addClass("disabled")
                $("#cs-c").prop("disabled", null).prop("checked", true)

                dm.colorByCustomization(ccs)
                lm.refresh()
            }
            reader.readAsText(file)
        })

        // --------------------------------- 鼠标右键弹框 -------------------------------------

        $('.recolor').on('show.bs.modal', function (e) {
            const nodeId = $('#branch-recolor-id').val()
            const branch = dm.getCurrentTree().findById(nodeId)

            let color
            if (branch.data.custom && branch.data.custom.nc) {
                color = branch.data.custom.nc
            } else {
                color = "#000000"
            }

            $(`.colorpicker-recolor`).colorpicker({
                format: 'hex',
                color: color
            }).on('colorpickerChange colorpickerCreate', function (e) {
                $(this).attr('data-color', e.value)
            })
        })

        $('#recolor-save').on("click", function () {
            const nodeId = $('#branch-recolor-id').val()
            const branch = dm.getCurrentTree().findById(nodeId)

            const color = $(`.colorpicker-recolor`).attr("data-color")

            if (!branch.data.custom) {
                branch.data.custom = {}
            }
            branch.data.custom.nc = branch.data.custom.lc = color

            if ($("#cbk-apply-to-descendant").prop('checked')) {
                branch.each(function (it) {
                    if (!it.data.custom) {
                        it.data.custom = {}
                    }
                    it.data.custom.nc = it.data.custom.lc = color
                })
            }

            lm.refresh()
        })

        $('.annotation .colorpicker-line-color').colorpicker({
            format: 'rgba',
            color: "#4daf4a",
            showAlphaBar: true,
            useAlpha: true
        })

        $('.annotation .colorpicker-shape-color').colorpicker({
            format: 'rgba',
            color: "#4daf4a33",
            showAlphaBar: true,
            useAlpha: true
        })

        $('.annotation .colorpicker-text-color').colorpicker({
            format: 'rgba',
            color: "#4daf4a",
            showAlphaBar: true,
            useAlpha: true
        })

        $('#annotation-save').on("click", function () {
            const p = $('.annotation .card-body .tab-content div.active')
            const annoType = p.attr('id')
            const branchIndex = $('#annotation-branch-id').val()
            let args = {}
            switch (annoType) {
                case c.ANNOTATION_SIDEWARD_CLADE:
                    args.lineWidth = +p.find(".line-width-select option:selected").text()
                    args.lineColor = p.find(".colorpicker-line-color").colorpicker("getValue")
                    args.lineStyle = p.find(".line-style-select option:selected").val()
                    args.annoText = p.find(".anno-text").val()
                    args.textColor = p.find(".colorpicker-text-color").colorpicker("getValue")
                    args.textStyle = p.find(".text-style-select option:selected").val()
                    args.fontStyle = p.find(".font-style-select option:selected").val()
                    args.fontSize = p.find(".font-size-select option:selected").text()
                    break
                case c.ANNOTATION_INTERNAL_NODE_IN_SITU:
                    args.shapeStyle = p.find(".shape-style-select option:selected").val()
                    args.shapeSize = +p.find(".shape-size-select option:selected").text()
                    args.shapeColor = p.find(".colorpicker-shape-color").colorpicker("getValue")
                    args.annoText = p.find(".anno-text").val()
                    args.textColor = p.find(".colorpicker-text-color").colorpicker("getValue")
                    args.fontStyle = p.find(".font-style-select option:selected").val()
                    args.fontSize = +p.find(".font-size-select option:selected").text()
                    break
                case c.ANNOTATION_INTERNAL_NODE_TO_LEAF:
                    args.shapeColor = p.find(".colorpicker-shape-color").colorpicker("getValue")
                    args.annoText = p.find(".anno-text").val()
                    args.textColor = p.find(".colorpicker-text-color").colorpicker("getValue")
                    args.fontStyle = p.find(".font-style-select option:selected").val()
                    args.fontSize = +p.find(".font-size-select option:selected").text()
                    break
                case c.ANNOTATION_LEAF_NAME:
                    args.shapeColor = p.find(".colorpicker-shape-color").colorpicker("getValue")
                    args.filterID = "f" + new Date().getTime()
                    createSVGColor(args.filterID, args.shapeColor)
                    break
                default:
                    break
            }

            dm.annotation(branchIndex, annoType, args)
            lm.refresh()
        })

        // --------------------------------- Identification of non-mutated path -------------------------------------

        // Search by 监听回车事件，触发检索
        $("#cold-search-val").keyup(function (event) {
            if (event.keyCode === 13) {
                let searchVal = $(this).val().trim();
                if (searchVal.length === 0) {
                    searchVal = $(this).attr("placeholder").trim()
                    if (searchVal.length === 0) {
                        return
                    }
                    $(this).val(searchVal)
                }

                cgb.dm.getColdchain(searchVal).then(() => {
                    cgb.event.emit(c.EB_VIEWING_TREE_CHANGED)
                    cgb.lm.refresh()
                }).catch((e) => {
                    new SampleMsgDialog({
                        msg: e.toString(),
                        showPositiveBtn: false,
                    })
                })
            }
        });

        $("#cold-search-btn").on("click", function () {
            $("#cold-search-val").trigger($.Event('keyup', {keyCode: 13}))
        })

        // --------------------------------- Genome browser -------------------------------------

        $("#gb-start,#gb-end").on("change", function () {
            const start = +$("#gb-start").val()
            const end = +$("#gb-end").val()

            gb.setBrushRange(start, end)
        })

        $('#gb-brush-to-left, #gb-brush-to-left-big-step, #gb-brush-to-left-small-step, #gb-brush-to-right-small-step, #gb-brush-to-right-big-step, #gb-brush-to-right').on("click", function () {
            let action = $(this).attr("data-id")
            // action in [toLeft、bigStepLeft、smallStepLeft、smallStepRight、bigStepRight、toRight]
            gb.moveBrush(action)
        })

        $("#element-file").on("change", function (e) {
            const this$ = $(this)

            // 检查文件是否选择:
            if (!this$.val()) {
                return
            }

            const file = this$.prop('files')[0]

            $("#element-file-name").val(file.name)

            e.target.value = ""

            const reader = new FileReader()
            reader.onload = function (e) {
                gb.setUserUploadElement(e.target.result)
            }
            reader.readAsText(file)
        })

        $("#coll-6 .colorpicker-element").each(function (it) {
            const c = {
                "Bat-CoV-RaTG13": "rgb(170, 189, 82)",
                "Pangolin-CoV": "rgb(223, 67, 39)",
                "Human-SARS-CoV": "rgb(142, 188, 102)",
                "Bat-SARS-CoV1": "rgb(196, 185, 69)",
                "Bat-SARS-CoV2": "rgb(80, 151, 186)",
            }
            const this$ = $(this)
            const name = this$.attr("id")

            this$.colorpicker({
                format: "hex",
                color: c[name],
            }).on('colorpickerChange', function (e) {
                if (gb && gb.hasOwnProperty("setSeqIdentityColor")) {
                    gb.setSeqIdentityColor(name, this$.colorpicker("getValue"))
                }
            })
        })

        $("input[type=radio][name=alignmentView]").on("change", function () {
            if (!gb) {
                return
            }
            switch ($(this).val()) {
                case "nucleotide":
                    gb.showNecleotide()
                    break
                case "amino_acid":
                    gb.showAminoacid()
                    break
                default:
                    break
            }
        })

        // --------------------------------- Lineage tracing -------------------------------------

        $("#pop_ana").on("click", function () {
            var docheight = $('.panel-bottom').height() - 20
            var docwidth = $('.panel-bottom').width()
            $("#lineage_tracing_loading").css({"display": "flex", "height": docheight, "width": docwidth})
        });

        // --------------------------------- Init -------------------------------------

        // 打开页面时，默认显示 rectangular 布局
        // $("#nav-rectangular-tab").click()

        // 高级设置
        $("#ad-apply").on("click", function () {
            let paramJsonStr = $("#ad-cur-param").val()
            let newParam;
            try {
                newParam = JSON.parse(paramJsonStr)
            } catch (e) {
                $("#ad-error-hint").text("Param json parse error")
                Utils.scrollToBottom("#dialog-advanced-setting .modal-body")
                return
            }
            cgb.dm.getCurrentSampleParam().setData(newParam)
            cgb.refreshDmThenLm()
            $("#dialog-advanced-setting").modal("hide")
        })

    }

    function setDrawingMaskSize() {
        let lm = cgb.lm
        $(".tabs-loader")
            .css("top", lm.getContainer().node().getBoundingClientRect().y)
            .css("width", lm.getContainer().node().getBoundingClientRect().width)
            .css("height", lm.getContainer().node().getBoundingClientRect().height)
    }

    function treeDrawingMask(show) {
        let style = show ? "" : "none"
        $(".tabs-loader").css("display", style)
    }

    function returnedEmptyTree(msg) {
        new SampleMsgDialog({
            msg: msg,
            showPositiveBtn: false,
        })
        cgb.contr.setDataLoadingHint("", c.DATA_LOADING_DONE)
    }

    function noAnySearched() {
        new SampleMsgDialog({
            msg: cgb.translator.str("no_any_searched"),
            showPositiveBtn: false,
        })
        cgb.contr.setDataLoadingHint("", c.DATA_LOADING_DONE)
    }

    function windowResized() {
        cgb.lm.resize()
        cgb.refreshDmThenLm()
        // 异步刷新 gb
        Utils.functionToPromise(cgb.gb.resize).then(() => null)
    }

    function catchAnError(e) {
        console.log(e)
        let msg = e.toString();
        if (msg.indexOf("no nodes left after all filter records") !== -1) {
            msg = cgb.translator.str("no_any_filtered");
        }
        new SampleMsgDialog({
            msg: msg,
            showPositiveBtn: false,
        })
        cgb.contr.setDataLoadingHint("", c.DATA_LOADING_DONE)
    }

    function quickAction(event) {

        // Ctrl + Alt + p
        if (event.ctrlKey && event.altKey && event.keyCode === 80) {
            $("#ad-error-hint").text("")
            $("#dialog-advanced-setting #ad-cur-param").val(JSON.stringify(cgb.dm.getCurrentSampleParam().getData(), null, 4))
            $("#dialog-advanced-setting").modal("show")
        }
    }

    /**
     * 处理所有事件
     */
    function bindEvents() {
        cgb.event.on(c.EB_VIEWING_TREE_CHANGED, viewingTreeChanged)
        cgb.event.on(c.EB_ZOOM, zoomChanged)
        cgb.event.on(c.EB_DRAWING, () => treeDrawingMask(true))
        cgb.event.on(c.EB_DRAWING_DONE, () => treeDrawingMask(false))
        cgb.event.on(c.EB_NODE_SELECT_CHANGED, disableSomeBtn)
        cgb.event.on(c.EB_DISPLAY_MORE_INFORMATION, showMoreInformationDialog)
        cgb.event.on(c.EB_DISPLAY_MORE_INFORMATION_DATA, setMoreInformation2Dialog)
        cgb.event.on(c.EB_TREE_INIT_LOADED, initPage)
        cgb.event.on(c.EB_BASIC_DATA_LOADED, () => loadingTo(100))
        cgb.event.on(c.EB_LANGUAGE_CHANGED, setTotalSequenceAndDateHint)
        cgb.event.on(c.EB_RETURNED_EMPTY_TREE, returnedEmptyTree)
        cgb.event.on(c.EB_NO_ANY_SEARCHED, noAnySearched)
        cgb.event.on(c.EB_REQ_OR_PARSE_ERROR, catchAnError)
        // instance.event.on(c.EB_LOADING_LEAFS, leafLoading)
        // instance.event.on(c.EB_LOADING_LEAFS_DONE, leafLoadingDone)

        // ------- emit events -------
        window.addEventListener("resize", debounce(windowResized, 500))
        window.onkeydown = quickAction
    }

    this.setDataLoadingHint = function (hintStr, tag) {
        $("#loading-hint").html(hintStr)
        let loadingDialog = $('#dialog-loading-hint')
        switch (tag) {
            case c.DATA_LOADING_REQUESTING:
                loadingDialog.modal('show')
                break
            case c.DATA_LOADING_DONE:
                loadingDialog.modal('hide')
        }
    }

    // Init something ---------------------------

    openProgress()
    disableSomeBtn(null)
    bindEvents()
}