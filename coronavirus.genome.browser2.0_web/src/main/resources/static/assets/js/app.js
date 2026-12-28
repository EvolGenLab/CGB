/**
 * 新冠基因组浏览器网络版
 *
 * 基于 D3.js、JQuery、Bootstrap 等框架构建
 *
 * @author Tang B Xia、Duan G Ya、Yang Xiao  ...
 */
function App() {

    const instance = this
    this.event = new EventBus()                         // 事件总线
    this.translator = new Translator()                  // 翻译器
    this.contr = null                                   // UI管理
    this.dm = null                                      // tree data manager
    this.lm = null                                      // tree layout manager
    this.gb = null                                      // gen browser
    log.setLevel(env.log_level)

    const dataUrls = {
        // mainDataFile: env.static_file_host + "/subset/mainDataFile.sampled.zip",
        // accessionNumbers: env.static_file_host + "/subset/accessionNumbers.sampled.zip",
        finalLeafStates: env.static_file_host + "/mutationFreq.zip",
        // firstSubmitter: env.static_file_host + "/firstSubmitter.zip",
        countries: env.static_file_host + "/countries.zip",
        popularMutation: env.static_file_host + "/popularAAmutations.zip",

        refGenome: env.static_file_host + "/refGenomeInfor.zip",
        keyDomains: env.static_file_host + "/key_domains.zip",
        primers: env.static_file_host + "/primers.zip",
        similarity: env.static_file_host + "/similarity_window_20_100.zip",
        processAlignmentNN: env.static_file_host + "/processed_aligned.6.virus.refined.zip",
        processAlignmentAA: env.static_file_host + "/processed_protein.aligned.6.virus.zip"
    }

    function loadBasicData() {
        console.time("[耗时]加载数据")
        if (window.opener && Object.keys(window.opener).includes("openFromTree")) {
            return new Promise(((resolve, reject) => {
                resolve({})
            }))
        }

        const dataNames = Object.keys(dataUrls)
        const promiseSet = dataNames.map(x => JSZipUtils.getBinaryContent(dataUrls[x]))

        return Promise.all(promiseSet)
            .then(responses => {
                return Promise.all(responses.map(response => JSZip.loadAsync(response)))
            })
            .then(zips => {
                return Promise.all(zips.map(zip => zip.file(Object.keys(zip.files)[0]).async("string")))
            })
            .then(values => {
                return new Promise(resolve => {
                    let data = {}
                    for (let i = 0; i < dataNames.length; i++) {
                        data[dataNames[i]] = values[i].trim()
                    }
                    console.timeEnd("[耗时]加载数据")
                    instance.event.emit(c.EB_BASIC_DATA_LOADED)
                    resolve(data)
                })
            })
    }

    function initGenomeBrowser(data) {

        // 显示 Genome Browser
        instance.gb = new GenomeBrowser(".genome-div", data)

        instance.gb.setOnBrushListener(function (start, end) {
            $("#gb-start").val(parseInt(start))
            $("#gb-end").val(parseInt(end))
        })
        // .setOnAlleleFreqClickListener(function (position) {
        //     dm.highlightByPosition(position)
        //     lm.refresh()
        // })
        // .setOnMouseFloatToAlleleFreqListener(function (position) {
        //     // 当鼠标浮动到 AlleleFreq 上时触发计算
        //     dm.calcSinglePositionMutationRate(position)
        // })
    }

    this.refreshDmThenLm = function () {
        this.dm.refreshData().then(() => {
            this.lm.refresh()
        })
    }

    /**
     * 启动程序
     *
     * Hi~ 很高兴你能来查看源代码，我是 Yang Xiao
     *
     */
    this.start = function () {
        this.contr = new ControlUI()
        this.dm = new DataManager()
        this.lm = new LayoutManager("#tree-div", this.dm)
        new LineageTracing("#lineage-tracing-panel")
        const dm = this.dm, lm = this.lm, event = this.event

        UrlControl.setupLayoutManager(lm)

        loadBasicData().then((data) => {
            dm.setCountries(dm.parseCountries(data.countries))
            dm.setPopularMutation(dm.parsePopularMutation(data.popularMutation))
            dm.initColorSchemer()
            dm.initTreeData().then(() => {
                UrlControl.beforeLayoutManagerRefresh()
                lm.refresh()
                dm.getGenomeMutFreqByID()
            })

            try {
                console.time("[耗时]初始化基因组")
                initGenomeBrowser({
                    refGenome: dm.parseRefGenome(data.refGenome),
                    keyDomains: dm.parseKeyDomains(data.keyDomains),
                    primers: dm.parsePrimers(data.primers),
                    similarity: dm.parseSimilarity(data.similarity),
                    processAlignmentNN: dm.parseAlignment(data.processAlignmentNN),
                    processAlignmentAA: dm.parseAlignment(data.processAlignmentAA),
                    // firstSubmitter: dm.parseFirstSubmitter(data.firstSubmitter),
                    finalLeafStates: dm.parseFinalLeafStates(data.finalLeafStates)
                })
                console.timeEnd("[耗时]初始化基因组")
            } catch (err) {
                console.log(err)
            }
        })
    }
}
