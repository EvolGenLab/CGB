/**
 * 基因组可视化
 * @author 唐碧霞
 * @containerSelector
 * @constructor
 */
function GenomeBrowser(containerSelector, gbData) {

    /**
     * 刷子监听器
     *
     * 当手动调整刷子后，当 brushListener 不为 null 时，需要将刷取的范围通过该函数回调
     *
     * 该回调函数接受两个参数：
     * start：数值类型
     * end：数值类型
     *
     * 例如：
     * brushListener(start, end)
     *
     * @type func
     */
    let brushListener = null
    let freqClickListener = null

    /**
     * 你需要在鼠标浮动到 AlleleFreq 上时主动调用 mouseFloatToAlleleFreqListener(position)
     * 当然你需要先判断一下 mouseFloatToAlleleFreqListener 不为空
     * @type func
     */
    let mouseFloatToAlleleFreqListener = null
    const instance = this
    //容器宽度
    var container_width = +$(containerSelector).width();

    //绘图页面留边
    let padding = {
        left: 110,
        right: 10,

        right_x: 10, //留边给X坐标轴上箭头显示
        top: 25,
        bottom: 20
    }

    //画布宽度
    var WIDTH = container_width - padding.left - padding.right;

    var track_text_pos = -padding.left + 2;

    //实际X轴绘图宽度
    var X_WIDTH = WIDTH - padding.right_x;

    //SVG绘图高度
    var HEIGHT = 700;

    //基因组总长
    var TOTALLEN = 29903;

    //绘图Y轴开始位置
    var y_start = 0;


    //track间上下间距
    let track_padding = {
        top: 20,
        bottom: 0
    }

    //gene lengend高度
    var g_lengend_height = 10;

    //每个svg track块的高度
    var svg_track_height = 50;

    //track1 gene element高度
    var gene_height = 20;

    //track1 gene track字体大小
    var g_font_size = 10;

    //track1 下沉高度比
    var s_height_rate = 0.3;

    //track2 高度
    var element_height = 15;

    var brush_height = 20;
    //记录brushbox的高度
    let brush_top;


    //track3 bar plot绘图高度
    var barheight = 20;
    var base_text_height = 10;
    var bar_tooltip_height = 20;
    var tooltip_top_line_height = 80;
    var brushBox = null;

    var seq_similarity_height = 40;


    //track4 单个alignment的高度
    var aligment_track_height = 10;

    //当前绘图总高度
    var current_y_height = 0;


    var track_genome_struct_height = 0;


    var lastStoredGenomeIndex_nn = [];
    var lastStoredGenomeIndex_aa = [];


    var is_draw_nn = true;

    var track_background_color = d3.rgb(204, 255, 204);

    var data = gbData.refGenome;
    var data_track2 = gbData.keyDomains;
    var seqsimilarity_dataset = gbData.similarity;

    var ss_xInteger = seqsimilarity_dataset.xAxisIntegers;

    var ss_groupY = seqsimilarity_dataset.comparedSequenceResults;

    var data_primerset = gbData.primers;

    //接收tooltip中的第一递交者信息
    let tipSubmitetr = null // gbData.firstSubmitter

    //track3 bar plot 数据和提示信息数组
    // var dataset = [];
    dataset = gbData.finalLeafStates.listOfLeafStates
    var dataset_tip = [];
    num = 29903;
    var dataset_tip = [];

    let fixedPo;
    var alignmentJson = [{
        "name": "Human-CoV-2019",
        "seq": gbData.processAlignmentNN["Human-CoV-2019"]
    }];
    var aa_alignmentJson = [{
        "name": "Human-CoV-2019",
        "seq": gbData.processAlignmentAA["Human-CoV-2019"]
    }];

    var alignmentJson1 = [{
        "name": "Bat-CoV-RaTG13",
        "seq": gbData.processAlignmentNN["Bat-CoV-RaTG13"]
    }];
    var aa_alignmentJson1 = [{
        "name": "Bat-CoV-RaTG13",
        "startPos": "266",
        "seq": gbData.processAlignmentAA["Bat-CoV-RaTG13"]
    }]


    var alignmentJson2 = [{
        "name": "Pangolin-CoV",
        "seq": gbData.processAlignmentNN["Pangolin-CoV"]
    }];

    var aa_alignmentJson2 = [{
        "name": "Pangolin-CoV",
        "startPos": "266",
        "seq": gbData.processAlignmentAA["Pangolin-CoV"]
    }];

    var alignmentJson3 = [{
        "name": "Human-SARS-CoV",
        "seq": gbData.processAlignmentNN["Human-SARS-CoV"]
    }];

    var aa_alignmentJson3 = [{
        "name": "Human-SARS-CoV",
        "startPos": "266",
        "seq": gbData.processAlignmentAA["Human-SARS-CoV"]
    }];

    var alignmentJson4 = [{
        "name": "Bat-SARS-CoV1",
        "seq": gbData.processAlignmentNN["Bat-SARS-CoV1"]
    }];

    var aa_alignmentJson4 = [{
        "name": "Bat-SARS-CoV1",
        "startPos": "266",
        "seq": gbData.processAlignmentAA["Bat-SARS-CoV1"]
    }];

    var alignmentJson5 = [{
        "name": "Bat-SARS-CoV2",
        "seq": gbData.processAlignmentNN["Bat-SARS-CoV2"]
    }];

    var aa_alignmentJson5 = [{
        "name": "Bat-SARS-CoV2",
        "startPos": "266",
        "seq": gbData.processAlignmentAA["Bat-SARS-CoV2"]
    }];

    var rid_gap_reference = [{
        "name": "Human-CoV-2019",
        "seq": gbData.processAlignmentNN["Human-CoV-2019"]
    }];
    let colorMapping = [{
        id: "A", color: "rgb(100, 247, 63)"
    },
        {id: "B", color: "rgb(186, 85, 211)"},
        {id: "C", color: "rgb(255, 179, 64)"},
        {id: "D", color: "rgb(247, 63, 143)"},
        {id: "E", color: "rgb(137, 245, 134, 255)"},
        {id: "F", color: "rgb(64, 224, 208, 255)"},
        {id: "G", color: "rgb(138, 43, 226)"},
        {id: "H", color: "rgb(165, 42, 42, 255)"},
        {id: "I", color: "rgb(222, 184, 135, 255)"},
        {id: "J", color: "rgb(95, 158, 160, 255)"},
        {id: "K", color: "rgb(127, 255, 0, 255)"},
        {id: "L", color: "rgb(210, 105, 30, 255)"},
        {id: "M", color: "rgb(255, 127, 80, 255)"},
        {id: "N", color: "rgb(100, 149, 237, 255)"},
        {id: "O", color: "rgb(224, 255, 255, 255)"},
        {id: "P", color: "rgb(220, 20, 60, 255)"},
        {id: "Q", color: "rgb(0, 255, 255, 255)"},
        {id: "R", color: "rgb(233, 150, 122, 255)"},
        {id: "S", color: "rgb(229, 247, 63, 97)"},
        {id: "T", color: "rgb(86, 128, 184)"},
        {id: "U", color: "rgb(60, 136, 238)"},
        {id: "V", color: "rgb(238, 130, 238, 255)"},
        {id: "W", color: "rgb(0, 139, 139, 255)"},
        {id: "X", color: "rgb(184, 134, 11, 255)"},
        {id: "Y", color: "rgb(143, 188, 143, 255)"},
        {id: "Z", color: "rgb(255, 215, 0, 255)"}
    ];

    let monthMapping = [
        {'Jan': '01'},
        {'Feb': '02'},
        {'Mar': '03'},
        {'Apr': '04'},
        {'May': '05'},
        {'Jun': '06'},
        {'Jul': '07'},
        {'Aug': '08'},
        {'Sep': '09'},
        {'Oct': '10'},
        {'Nov': '11'},
        {'Dec': '12'}
    ]
    let tiptopp = -1553.999625;

    var currentChooseKeyDomain = null;
    var genomeColorMap = new Map;
    var map = d3.map(colorMapping, function (d) {
        return d.id
    })

    _initProcessGenomeData(data);


    initPrimerData();

    var data_primerset_color = ["#f984e8", "#3b7a2d", "#d80299", "#11b4f3", "#f61860", "#588c07", "#ca8075", "#d315ed", "#9f05d7", "#8d6fe6", "#4f5708", "#dd179a", "#49c51c", "#8d6b73", "#c872b9", "#4d834a", "#3dafca", "#9a0766", "#a3a97c", "#067670", "#ab575a", "#7e8f35", "#9f0201", "#a4aa35", "#16a5ea", "#7fa99c", "#496268", "#845bf3", "#0a307f", "#fe4b07", "#29dbef", "#f48428", "#b3bdb2", "#bb3004", "#95dc4b", "#84f676", "#b11bf7", "#93736f", "#a31a8c", "#6f96f8"];

    var drawPixels = X_WIDTH;
    //每个像素可以绘制核苷酸的个数
    var current_align_json = alignmentJson[0];

    var firstSequence_nn = current_align_json.seq;

    var singlePixel_nn = firstSequence_nn.length / drawPixels;
    var singlePixel_aa = aa_alignmentJson[0].seq.length / drawPixels;


    var startPosOfWindow = 0; // 1-based to 0-based 

    //SVG画布外 元素的高度
    var svg_out_height = 0;


    //
    var xScale = null;
    var xBrush = null;
    var canvas_allele_y_height = null;
    var canvas_alignment_y_height = null;
    var primer_index_max = null;
    var canvas_primer_y_height = null;
    var track_key_domain_height = null;
    var track_allele_freq_height = null;
    var track_seqsimirity_height = null;

    var barx_height = null;
    var track3_y_height = null;
    var chart = null;
    var context = null;

    var dataContainer = null;

    var alignmentChart1 = null;

    //突变rate折线图的tooltip显示后纠正menu的高度位置
    let lcount = false;
    //primer的tooltip显示后纠正menu的高度位置
    let pcount = false;

    //声明tooltip绘制折线图时的echarts对象
    let mychart;
    //tooltip中用到的变异信息
    let mut_;
    let primerPo;
    // tooltip中的title
    let html_toltip;
    //tooltip中的递交者信息
    let sub_info = ``;
    let linePic;
    let mousein;
    let calcing = 0;
    //svg container
    var svgContainer = d3.select(containerSelector).append("svg").attr("width", WIDTH + padding.left).attr("height", HEIGHT).attr('id', 'svgcontainer');
    let _track_top = -950.109;

    //创建的svg track组，后面直接根据class名字进行选取。添加新的svg track时，在这里添加
    const group = svgContainer.append('g').attr('class', 'group').attr('transform', `translate(0,${padding.top})`);
    group.append('g').attr('class', 'slideleft');
    group.append('g').attr('class', 'slideright');
    group.append('g').attr('class', 'lengend');
    group.append('g').attr('class', 'brushBox');

    group.append('g').attr('class', 'track1');
    group.append('g').attr('class', 'track2');
    group.append('g').attr('class', 'track3');
    group.append('g').attr('class', 'seqsimilarity');
    group.append('g').attr('class', 'track4');
    group.append('g').attr('class', 'primeset');
    group.append('g').attr('class', 'connectline_left');
    group.append('g').attr('class', 'connectline_right');


    //add new  track group here
    xScale = d3.scaleLinear().domain([1, TOTALLEN]).range([0, X_WIDTH]);
    //绘制基因组axis
    var xAxis = d3.axisBottom().scale(xScale).tickValues([1, 2000, 4000, 6000, 8000, 10000, 12000, 14000, 16000, 18000, 20000, 22000, 24000, 26000, 28000]);

    var barAxis = d3.axisBottom(xScale).tickSize(5).tickSizeOuter(0);
    var bary = d3.scaleLinear().domain([0, 1]).nice().range([barheight, 0]);

    var seqsimilarity_yScale = d3.scaleLinear().domain([0, 1]).nice().range([seq_similarity_height, 0]);
    var seqsimilarity_colors = [d3.rgb(170, 189, 82), d3.rgb(223, 67, 39), d3.rgb(142, 188, 102), d3.rgb(196, 185, 69), d3.rgb(80, 151, 186)];

    _initCreateElement();

    draw();

    //设置selection矩形的高度和位置
    setRectHeight()
    _setBrushRange(0, TOTALLEN)
    //背景色 div
    trackBackground();
    hoverTipLine();

    /*
    *绘制
    */
    function draw() {

        _initDrawGenomeStruct();

        //初始绘制track2 key domains
        _initDrawKeyDomains();


        //绘制track3 SNP frequency的X轴和Y轴
        _initDrawAlleleFreq();

        //绘制sequnce similarity
        _initDrawSeqSimilarity();


        //track4 aligment view代表性索引
        _initAlignment();
        //绘制Primer
        _initPrimerset();
    }

    //处理基因组数据，拿到基因对应的颜色
    function _initProcessGenomeData(gdata) {
        if (gdata != null && gdata.length > 0) {
            for (const it of gdata) {
                genomeColorMap.set(it.geneNames, it.color);
            }
        }

        //空的位置，加进去。
        gdata.push({"geneNames": "", "startPoses": 1, "endPoses": 265, "color": "rgb(255,255,255)"});
        gdata.push({"geneNames": "", "startPoses": 21555, "endPoses": 21563, "color": "rgb(255,255,255)"});
        gdata.push({"geneNames": "", "startPoses": 25384, "endPoses": 25393, "color": "rgb(255,255,255)"});
        gdata.push({"geneNames": "", "startPoses": 26220, "endPoses": 26245, "color": "rgb(255,255,255)"});
        gdata.push({"geneNames": "", "startPoses": 26472, "endPoses": 26523, "color": "rgb(255,255,255)"});
        gdata.push({"geneNames": "", "startPoses": 27191, "endPoses": 27202, "color": "rgb(255,255,255)"});
        gdata.push({"geneNames": "", "startPoses": 27387, "endPoses": 27394, "color": "rgb(255,255,255)"});
        gdata.push({"geneNames": "", "startPoses": 27887, "endPoses": 27894, "color": "rgb(255,255,255)"});
        gdata.push({"geneNames": "", "startPoses": 28259, "endPoses": 28274, "color": "rgb(255,255,255)"});
        gdata.push({"geneNames": "", "startPoses": 29533, "endPoses": 29558, "color": "rgb(255,255,255)"});
        gdata.push({"geneNames": "", "startPoses": 29674, "endPoses": 29904, "color": "rgb(255,255,255)"});

        gdata.sort(sortGenePosition);

    }

    //排序基因位置
    function sortGenePosition(a, b) {
        return a.startPoses - b.startPoses;
    }

    //初始化创建SVG或者canvas元素
    function _initCreateElement() {
        //track3 bar plot创建的canvas
        var base = d3.select(containerSelector);
        chart = base.append("canvas").attr("width", WIDTH).attr("height", barheight).attr("id", "id_bar_canvas");
        svg_out_height += barheight;
        var bar_canvas = chart.node();
        context = bar_canvas.getContext("2d");


        /* bar_canvas.addEventListener('mousemove', function (evt) {
             var mousePos = getMousePos(bar_canvas, evt);
             extend_barplot_canvas_mouse_move(bar_canvas, mousePos);
         }, false);*/

        canvas_allele_y_height = barheight;

        //track3 barpot 创建的临时数据存储元素
        var detachedContainer = document.createElement("custom");
        dataContainer = d3.select(detachedContainer);

        //track4 创建的canvas,一条序列一个

        var base1 = d3.select(containerSelector);
        alignmentChart1 = base1.append("canvas").attr("width", WIDTH + padding.left).attr("height", aligment_track_height);
        alignmentContext1 = alignmentChart1.node().getContext("2d");
        alignmentChart2 = base1.append("canvas").attr("width", WIDTH + padding.left).attr("height", aligment_track_height);
        alignmentContext2 = alignmentChart2.node().getContext("2d");
        alignmentChart3 = base1.append("canvas").attr("width", WIDTH + padding.left).attr("height", aligment_track_height);
        alignmentContext3 = alignmentChart3.node().getContext("2d");
        alignmentChart4 = base1.append("canvas").attr("width", WIDTH + padding.left).attr("height", aligment_track_height);
        alignmentContext4 = alignmentChart4.node().getContext("2d");
        alignmentChart5 = base1.append("canvas").attr("width", WIDTH + padding.left).attr("height", aligment_track_height);
        alignmentContext5 = alignmentChart5.node().getContext("2d");
        alignmentChart6 = base1.append("canvas").attr("width", WIDTH + padding.left).attr("height", aligment_track_height);
        alignmentContext6 = alignmentChart6.node().getContext("2d");
        canvas_alignment_y_height = (aligment_track_height + 1) * 6;


        svg_out_height += canvas_alignment_y_height;

        //引物创建的canvas
        primer_index_max = d3.max(data_primerset, function (d) {
            return d.index;
        });

        for (var i = 0; i <= primer_index_max; i++) {
            var primer_canvas = base1.append("canvas").attr("width", WIDTH + padding.left).attr("height", gene_height).attr("id", "primer_set_" + i);
        }
        base1.append("canvas").attr("width", WIDTH + padding.left).attr("height", gene_height).attr("id", "primer_set_reseq");

        canvas_primer_y_height = gene_height * (primer_index_max + 2);
        svg_out_height += gene_height;

    }

    //初始化绘制基因组结构
    function _initDrawGenomeStruct() {
        //定义的滑动线上的箭头

        var defs = svgContainer.append("defs");
        defs.selectAll("marker").remove();
        var arrowMarker = defs.append("marker")
            .attr("id", "arrow")
            .attr("markerUnits", "strokeWidth")
            .attr("markerWidth", "20")
            .attr("markerHeight", "20")
            .attr("viewBox", "0 0 20 20")
            .attr("refX", "10")
            .attr("refY", "10")
            .attr("orient", "90deg");

        var arrow_path = "M2,2 L2,18 L20,10 L2,2";
        arrowMarker.append("path").attr("d", arrow_path).attr("fill", "#000");

        //滑动线Y轴起始高度
        var a_y = -5;

        //绘制左右滑动线
        var layer1 = group.select('.slideleft');
        layer1.selectAll("line").remove();
        layer1.append("line")
            .attr("x1", padding.left)
            .attr("y1", a_y)
            .attr("x2", padding.left)
            .attr("y2", a_y)
            .attr("id", "sleft")
            .style("stroke", "black")
            .style("stroke-width", 0.5)
            .style("stroke-dasharray", "5,5")
            .attr("marker-start", "url(#arrow)");


        var layer_right = group.select('.slideright');
        layer_right.selectAll("line").remove();
        layer_right.append("line")
            .attr("x1", X_WIDTH + padding.left)
            .attr("y1", a_y)
            .attr("x2", X_WIDTH + padding.left)
            .attr("y2", a_y)
            .attr("id", "sright")
            .style("stroke", "black")
            .style("stroke-width", 0.5)
            .style("stroke-dasharray", "5,5")
            .attr("marker-start", "url(#arrow)");


        //绘制基因组legend,起始坐标位置0,0
        var layer2 = group.select('.lengend');
        layer2.selectAll("rect").remove();
        layer2.selectAll("text").remove();

        var length_y = y_start;
        current_y_height = length_y;

        var legend_group = layer2.attr("transform", `translate(${padding.left},${length_y})`)
            .selectAll("rect")
            .data(data)
            .enter()
            .append("g");

        legend_group.append("rect")
            .attr("x", function (d, i) {
                // var idex = i+startbp;
                var idex = d.startPoses;
                var xval = xScale(idex);
                return xval;
            })
            .attr("y", function (d, i) {
                var i_y = 0;
                var startpos = d.startPoses;
                if (i == 0) {
                    previous = d.endPoses;
                } else if (i > 0) {
                    previous = data[i - 1].endPoses;
                }

                i_y = length_y;

                if (i > 0) {
                    if (startpos < previous) {
                        i_y = length_y + 0.3 * g_lengend_height;
                    }
                }

                d.ypos = i_y;
                return i_y;
            })
            .attr("width", function (d) {
                var rwidth = xScale(d.endPoses - d.startPoses);
                return rwidth;
            })
            .attr("height", g_lengend_height)
            .attr("fill", function (d) {
                return d.color;
            });

        //track1显示名字
        layer2
            .append("text")
            .attr("data-lang", "genome_struct")
            .text(cgb.translator.str('genome_struct'))
            .attr("x", track_text_pos)
            .attr("y", 0)
            .attr("font-size", g_font_size + 2)
            .attr("fill", "#000000");


        //获取lengend高度
        var lengend_rect_height = group.select('.lengend').node().getBoundingClientRect().height;
        current_y_height += lengend_rect_height - 10;

        //定义和绘制刷子
        brush = d3.brushX().extent([[0, -17], [X_WIDTH, 21]]).on("end", brushed);
        xBrush = d3.scaleLinear().range([0, X_WIDTH])
            .domain(xScale.domain());

        var x_height = current_y_height;
        brush_top = x_height
        brushBox = group.select('.brushBox')
            .attr("transform", `translate(${padding.left},${x_height})`)
        //.attr("class", "brushBox");
        brushBox.selectAll("g").remove();

        brushBox.append('g')
            .call(xAxis);

        brushBox.append("g")
            .attr("class", "brush")
            .call(brush)
            .call(brush.move, xScale.range())
            .selectAll("rect")
            .attr("width", X_WIDTH)
            .attr("height", brush_height);


        var lengend_rect_height = group.select('.brush').node().getBoundingClientRect().height;
        current_y_height += lengend_rect_height;

        //绘制左右连接线

        var connection_line_y_start = current_y_height - 5;
        var connection_line_y_end = current_y_height + track_padding.top;
        var layer_connect_left = group.select('.connectline_left');
        layer_connect_left.selectAll("line").remove();
        layer_connect_left.append("line")
            .attr("x1", padding.left)
            .attr("y1", y_start + connection_line_y_start)
            .attr("x2", padding.left)
            .attr("y2", y_start + connection_line_y_end)
            .style("stroke", "black")
            .style("stroke-width", 0.5)
            .style("stroke-dasharray", "5,5");

        var layer_connect_right = group.select('.connectline_right');
        layer_connect_right.selectAll("line").remove();
        layer_connect_right.append("line")
            .attr("x1", X_WIDTH + padding.left)
            .attr("y1", y_start + connection_line_y_start)
            .attr("x2", X_WIDTH + padding.left)
            .attr("y2", y_start + connection_line_y_end)
            .style("stroke", "black")
            .style("stroke-width", 0.5)
            .style("stroke-dasharray", "5,5");


        drawGeneTrack(1, TOTALLEN);
        current_y_height += track_padding.top;

        var rect_height = group.select('.track1').node().getBoundingClientRect().height;
        current_y_height += rect_height;

        track_genome_struct_height = group.select('.slideleft').node().getBoundingClientRect().height;
        track_genome_struct_height += group.select('.lengend').node().getBoundingClientRect().height;
        track_genome_struct_height += group.select('.brushBox').node().getBoundingClientRect().height;
        track_genome_struct_height += track_padding.top;
        track_genome_struct_height += group.select('.track1').node().getBoundingClientRect().height;

    }

    //初始化绘制KeyDomain
    function _initDrawKeyDomains() {

        track_key_domain_top = current_y_height;
        group.select('.track2').selectAll("text").remove();
        group.select('.track2')
            .append("text")
            .attr("data-lang", "key_domains")
            .text(cgb.translator.str('key_domains'))

            .attr("x", track_text_pos)
            .attr("y", 0)
            .attr("font-size", g_font_size + 2)
            .attr("fill", "#000000");

        drawElementTrack1(1, TOTALLEN);
        current_y_height += track_padding.top + 16;
        //b_keydomain_height  += track_padding.top + 16;

        var track_key_domain_height = group.select('.track2').node().getBoundingClientRect().height;

        current_y_height += track_key_domain_height;


    }

    //初始化绘制Allele freq
    function _initDrawAlleleFreq() {
        var x_height = current_y_height + track_padding.top;


        current_y_height += track_padding.top;
        track3_y_height = current_y_height;


        var layer = group.select('.track3').attr("transform", `translate(${padding.left},${x_height})`);

        var layer_group = group.select("#track3_group").node();
        if (layer_group == null || layer_group === undefined) {
            layer_group = layer.append("g").attr("id", "track3_group");
            layer_group.append("g").attr('class', 'axis baraxis--x').attr("transform", `translate(0,${barheight})`).call(barAxis);
            yAxis = d3.axisLeft(bary).ticks(1);
            layer_group.append("g").attr('class', 'baraxis--y').attr("transform", `translate(-1,0)`).call(yAxis);
            //绘制track3的文字
            layer_group
                .append("text")
                .attr("data-lang", "allele_freq")
                .text(cgb.translator.str('allele_freq'))
                .attr("x", track_text_pos)
                .attr("y", 0)
                .attr("font-size", g_font_size + 2)
                .attr("fill", "#000000");


        } else {
            // group.select("#track3_group").selectAll("g").remove();
            layer_group = group.select("#track3_group");
        }


        barx_height = layer_group.select('.baraxis--x').node().getBoundingClientRect().height;


        //track3 bar plot X 轴高度


        //绘制track3

        drawCustomBarPlot(1, TOTALLEN);
        track_allele_freq_height = group.select('.track3').node().getBoundingClientRect().height;
        current_y_height += track_allele_freq_height;

    }

    //初始化绘制Seq similarity
    function _initDrawSeqSimilarity() {
        x_height = current_y_height + track_padding.top;
        current_y_height += track_padding.top;

        layer = group.select('.seqsimilarity').attr("transform", `translate(${padding.left},${x_height})`);
        var layer_group = group.select("#trackseqsimilarity_group").node();
        var layer_legend = null;
        if (layer_group == null || layer_group === undefined) {
            layer_group = layer.append("g").attr("id", "trackseqsimilarity_group");

            layer_legend = layer_group.append("g").attr("class", "seqsimilarity_legend").attr("transform", `translate(0,-10)`);
            //layer_group.append("g").attr('class', 'axis seqsimilaritybaraxis--x').attr("transform", `translate(0,${barheight})`).call(barAxis);

            layer_group.append("g").attr('class', 'axis seqsimilaritybaraxis--x').attr("transform", `translate(0,${seq_similarity_height})`).call(barAxis);

            var yAxis = d3.axisLeft(seqsimilarity_yScale).ticks(1);
            layer_group.append("g").attr('class', 'seqsimilaritybaraxis--y').attr("transform", `translate(-1,0)`).call(yAxis);
            layer_group.append("g").attr("class", "seqsimilarity_data");
            layer_group
                .append("text")
                .attr("data-lang", "seq_similarity")
                .text(cgb.translator.str('seq_similarity'))
                .attr("x", track_text_pos)
                .attr("y", 0)
                .attr("font-size", g_font_size + 2)
                .attr("fill", "#000000");

            seqx_height = layer_group.select('.seqsimilaritybaraxis--x').node().getBoundingClientRect().height;


            layer_group
                .append("text")
                .attr("data-lang", "win_size")
                .text(cgb.translator.str('win_size'))
                .attr("x", track_text_pos)
                .attr("y", seq_similarity_height + seqx_height + 10)
                .attr("font-size", g_font_size)
                .attr("fill", "#000000");
        } else {
            layer_group = group.select("#trackseqsimilarity_group");
            layer_legend = layer_group.select(".seqsimilarity_legend");

        }


        var lineNames = [];
        if (ss_groupY != null && ss_groupY.length > 0) {
            for (var i = 0; i < ss_groupY.length; i++) {
                var name = ss_groupY[i].name;
                lineNames.push(name);
            }
        }

        var legendtextGroup = layer_legend.selectAll("text").data(lineNames);

        legendtextGroup.exit().remove();
        legendtextGroup
            .enter()
            .append("text")
            .text(function (d) {
                return d;
            })
            .attr("class", function (d, i) {
                return "legend_text_" + d;
            })
            .attr("x", function (d, i) {
                return 20 + i * 150;
            })
            .attr("y", 0)
            .attr("font-size", g_font_size)
            .attr("fill", function (d, i) {
                return seqsimilarity_colors[i];
            });

        layer_legend.selectAll("rect")
            .data(lineNames)
            .enter()
            .append("rect")
            .attr("class", function (d, i) {
                return "legend_rect_" + d;
            })
            .attr("x", function (d, i) {
                return 20 + i * 150 - 20;
            })
            .attr("y", -5)
            .attr("width", 20)
            .attr("height", 2)
            .attr("fill", function (d, i) {
                return seqsimilarity_colors[i];
            });


        drawSequenceSimilarity(1, TOTALLEN);

        track_seqsimirity_height = group.select('.seqsimilarity').node().getBoundingClientRect().height;
        current_y_height += track_seqsimirity_height;
    }

    //初始化 alignment
    function _initAlignment() {
        if (is_draw_nn) {
            drawNecleotideAlignmentPanelTrack();

        } else {
            drawAminoacidAlignmentPanelTrack();
        }

        // track_alignment_height = canvas_alignment_y_height + 4* 4;
        var p_current_y_height = current_y_height + track_padding.top + canvas_alignment_y_height;
        x_height = p_current_y_height + track_padding.top * 2;


    }

    //初始绘制primer set
    function _initPrimerset() {
        layer = group.select('.primeset').attr("transform", `translate(${padding.left},${x_height})`);

        layer_group = group.select("#primeset_group").node();

        if (layer_group == null || layer_group === undefined) {
            layer_group = layer.append("g").attr("id", "primeset_group");
            layer_group
                .append("text")
                .attr("data-lang", "primer_sets")
                .text(cgb.translator.str('primer_sets'))
                .attr("x", track_text_pos)
                .attr("y", 0)
                .attr("font-size", g_font_size + 2)
                .attr("fill", "#000000");
        } else {
            layer_group = group.select("#primeset_group");
        }

        drawPimerset_canvas(1, TOTALLEN);

    }

    //track 背景色
    function trackBackground() {
        var track_legend_top = d3.select('.lengend').node().getBoundingClientRect().top;
        var track_key_domain_top1 = d3.select('.track2').node().getBoundingClientRect().top - track_legend_top;
        var track_allele_freq_top = d3.select('.track3').node().getBoundingClientRect().top - track_legend_top;
        var track_seq_similarity_top = d3.select('.seqsimilarity').node().getBoundingClientRect().top - track_legend_top;
        var track_primer_top = d3.select('.primeset').node().getBoundingClientRect().top - track_legend_top;


        var div_background_keydomain = $("<div/>", {
            id: "id_background_keydomain"
        });

        var track_height_t = track_key_domain_height + track_padding.top + 16;
        var id_background_keydomain_height = track_height_t;
        var id_background_snpidentity_height = track_seqsimirity_height + track_padding.top;
        var id_background_primerset_height = canvas_primer_y_height + track_padding.top;

        let genome_struct_track_top = -canvas_primer_y_height - canvas_allele_y_height - canvas_alignment_y_height - HEIGHT - 5;

        var track_top = genome_struct_track_top + track_genome_struct_height + track_padding.top;
        div_background_keydomain.appendTo(containerSelector);
        div_background_keydomain.css({
            "background-color": "#cccccc",
            "width": WIDTH + padding.left,
            "height": track_height_t + "px",
            "z-index": "100",
            "position": "relative",
            "left": "0px",
            "opacity": "0.12",
            "top": +track_top - 10 + "px"
        });


        var div_background_snpidentity = $("<div/>", {
            id: "id_background_snpidentity"

        });


        track_top = genome_struct_track_top + track_seq_similarity_top - id_background_keydomain_height;
        div_background_snpidentity.appendTo(containerSelector);
        div_background_snpidentity.css({
            "background-color": "#cccccc",
            "width": WIDTH + padding.left,
            "height": id_background_snpidentity_height + "px",
            "z-index": "101",
            "position": "relative",
            "left": "0px",
            "opacity": "0.12",
            "top": track_top + "px"
        });


        //track_top = -canvas_primer_y_height -canvas_allele_y_height - canvas_alignment_y_height -track_alignment_height- 20*2 -padding.top/2 +(track_primer_top-HEIGHT);
        track_top = genome_struct_track_top + track_primer_top - id_background_keydomain_height - id_background_snpidentity_height;
        var div_background_primerset = $("<div/>", {
            id: "id_background_primerset"

        });
        div_background_primerset.appendTo(containerSelector);
        div_background_primerset.css({
            "background-color": "#cccccc",
            "width": WIDTH + padding.left,
            "height": id_background_primerset_height + "px",
            "z-index": "102",
            "position": "relative",
            "left": "0px",
            "opacity": "0.12",
            "top": track_top + "px"
        });


        var div_background_highlight = $("<div/>", {
            id: "id_background_highlight"

        });
        div_background_highlight.appendTo(containerSelector);
        div_background_highlight.css({
            "background-color": "#ffffff",
            "width": WIDTH + padding.left,
            "height": "120px",
            "z-index": "102",
            "position": "relative",
            "left": "0px",
            "display": "none",
            "opacity": "0.12"
        });


        $('div#id_background_gene').hover(function () {
            $(this).css({
                'background-color': '#ccffcc',
                'opacity': "0.4"
            });
        }, function () {
            $(this).css({
                'background-color': '#ffffff',
                "opacity": "0.12"
            });
        });


    }

    let tooltip = d3.select(containerSelector)
        .append("div")
        .attr("id", "tooptipdiv")
        .style("position", "relative")
        .style("display", "")
        .style("z-index", "403")

    let brief_tooltip = d3.select(containerSelector)
        .append("div")
        .attr("id", "brief_tooptipdiv")
        .style("position", "absolute")
        .style("display", "")
        .style("z-index", "406")

    //屏幕上的那根虚线指示线
    function hoverTipLine() {

        var track_legend_top = d3.select('.lengend').node().getBoundingClientRect().top;
        var track_key_domain_top1 = d3.select('.track2').node().getBoundingClientRect().top - track_legend_top;
        var track_allele_freq_top = d3.select('.track3').node().getBoundingClientRect().top - track_legend_top;
        var track_seq_similarity_top = d3.select('.seqsimilarity').node().getBoundingClientRect().top - track_legend_top;
        var track_primer_top = d3.select('.primeset').node().getBoundingClientRect().top - track_legend_top;

        var id_background_keydomain_height = $("#id_background_keydomain").height();
        var id_background_snpidentity_height = $("#id_background_snpidentity").height();
        var id_background_primerset_height = $("#id_background_primerset").height();

        let genome_struct_track_top = -canvas_primer_y_height - canvas_allele_y_height - canvas_alignment_y_height
            - id_background_keydomain_height - id_background_snpidentity_height - id_background_primerset_height
            - HEIGHT - 5;

        let tiplineHight = HEIGHT - track_genome_struct_height;
        let tipLine = d3.select(containerSelector)
            .append("div")
            .attr("class", "tip-line")
            .style("position", "relative")
            .style("display", "none")
            .style("width", "1px")
            .style("height", tiplineHight + "px")
            .style("z-index", "400")
            .style("border-right", "1px dashed black")


        $.contextMenu({
            selector: '#tooptipdiv',
            trigger: 'none',
            itemStyle: {
                fontFamily: ' -apple-system,BlinkMacSystemFont,"Segoe UI",Roboto,"Helvetica Neue",Arial,"Noto Sans",sans-serif,"Apple Color Emoji","Segoe UI Emoji","Segoe UI Symbol","Noto Color Emoji"',
                fontSize: '10px',


            },
            build: function ($triggerElement, e) {
                return {
                    items: {
                        copy: {
                            name: cgb.translator.str("caas"),
                            callback: copyAA,
                        },
                        link: {
                            name: cgb.translator.str("jtp"),
                            callback: webLinkOutSite
                        },
                        view: {
                            name: cgb.translator.str("vtd"),
                            callback: viewDomain
                        }
                    }
                }

            }
        }),

            $.contextMenu({
                selector: '.brushBox rect',
                build: function ($triggerElement, e) {
                    return {
                        items: {
                            viewPo: {
                                name: cgb.translator.str("view_thisp"),
                                callback: (itemKey, opt, e) => {
                                    viewThisPo(fixedPo)
                                }
                            }
                        }
                    }
                }
            })

        d3.select(containerSelector).on("contextmenu", function (event) {
            d3.event.preventDefault();
        })

        d3.select(containerSelector).on("mouseover", function () {
            tipLine.style("display", "block")

        })
            .on("mouseout", function () {
                tipLine.style("display", "none")

            })
            .on("mousemove", function () {

                var leftpx = d3.mouse(this)[0];
                var toppx = d3.mouse(this)[1];

                // var id_background_highlight_height = $("#id_background_highlight").height();
                let rect_track2_height = -canvas_primer_y_height - canvas_allele_y_height - canvas_alignment_y_height
                    - id_background_keydomain_height - id_background_snpidentity_height - id_background_primerset_height
                    - 20 - HEIGHT + track_key_domain_top1;
                // _track_top = rect_track2_height - tiplineHight - track_key_domain_top1 + track_allele_freq_top
                _track_top = genome_struct_track_top + track_allele_freq_top;

                //虚线指示
                if (leftpx >= padding.left && leftpx <= (container_width - padding.right - padding.right_x)) {
					var curlineposition =  xScale.invert( parseFloat(leftpx) - parseFloat(padding.left));
					//console.log(curlineposition+ ","+ leftpx +" , "+ xScale(1) );
					curlineposition = parseInt(curlineposition) ;
                    tipLine.style("display", "block");
                    tipLine.style("left", d3.mouse(this)[0] + "px")
                        .style("top", rect_track2_height + "px").text(" position:"+curlineposition);


                    //提示框

                    //Key domain提示
                    if (leftpx >= padding.left && (toppx >= (track_key_domain_top + track_padding.top + 16)
                        && toppx <= (track_key_domain_top + track_padding.top + 16 + id_background_keydomain_height))) {
                        let mouseleft = leftpx - padding.left;
                        let findnear = getNearestKeyDomain(mouseleft);
                        if (findnear != null) {
                            let {x, x_r} = findnear;
                            let tooltip_top = rect_track2_height - tiplineHight - track_key_domain_top1 + track_allele_freq_top;

                            tiptopp = tooltip_top;
                            if (mouseleft >= x && mouseleft <= x_r) {
                                let html = `${cgb.translator.str("name")}: ${findnear.name} <br/>
                                            ${cgb.translator.str("gene")}: ${findnear.gene} <br/>
                                            ${cgb.translator.str("a_position")}: ${findnear.aa_start} ... ${findnear.aa_end}<br/>
                                            ${cgb.translator.str("n_position")}: ${findnear.nt_start} ... ${findnear.nt_end}<br/>`;
                                let pfamid = findnear["Pfam_ID/CDD_ID"];
                                if (pfamid.startsWith("PF")) {
                                    html += `${cgb.translator.str("pfam_id")}: ${findnear["Pfam_ID/CDD_ID"]} <br/>`;
                                } else {
                                    html += "CDD_ID: " + findnear["Pfam_ID/CDD_ID"] + "<br/>";
                                }

                                html += `${cgb.translator.str("note")} ${findnear.note} <br/>`
                                if ((leftpx + 150) > WIDTH) {
                                    leftpx = leftpx - 150;
                                }
                                tooltip.style('height', '')
                                if ($('div#id_background_highlight>img').length !== 0) {
                                    tooltip_top -= track_allele_freq_height
                                }
                                tooltip.interrupt().style("left", leftpx + "px").style("display", "block")
                                    .style("top", tooltip_top + "px").html(html).style("border", "1px solid #000")
                                    .style("font-size", "12px").style("background-color", "rgb(255,255,225)")
                                    .style("width", "150px").style("line-height", "1.2");

                            } else {
                                tooltip.style("display", "none");
                                $('#tooptipdiv').contextMenu(false);
                            }

                        } else {
                            tooltip.style("display", "none");
                        }


                    }
                    //allele frequency 提示框
                    else if (leftpx >= padding.left && (toppx >= (track_allele_freq_top + 10)
                        && toppx <= (track_allele_freq_top + track_allele_freq_height + 10))) {
                        var mouseleft = leftpx - padding.left;
                        var findnear = getNearestAlleleFreq(mouseleft);
                        if (findnear) {
                            // let { x, x_r } = findnear;
                            let barhi = barheight - bary(findnear.rate);
                            let monsehi = -(toppx - (track_allele_freq_top + track_allele_freq_height - 7));

                            if (barhi > 1 || (monsehi < barhi + 3 && monsehi >= -5)) {

                                mousein = true;

                                //执行次数减少为1/3
                                // if (mouseFloatToAlleleFreqListener !== null && $('div#id_background_highlight>img').length === 0) {
                                // calcing += 1
                                // if (calcing == 1) {
                                // console.log("findnear:",toppx);
                                // mouseFloatToAlleleFreqListener(findnear.pos)
                                // drawAlleleFreqByMonth(findnear, tooltip, leftpx);
                                let tooltip_tops = toppx + HEIGHT - 10;
                                if ((leftpx + 280) > WIDTH) {
                                    leftpx = leftpx - 280;
                                }
                                let posi = findnear.pos

                                let offset = 10
                                briefTooltipShow(d3.event.y + offset, d3.event.x - 280 - offset, posi)  // add by yangxiao
                                // briefTooltipShow(tooltip_tops, leftpx, posi)
                                // console.log("briefTooltipShow");
                                // } else if (calcing == 3) {
                                //     calcing = 0
                                // }

                                // } else {
                                //     mousein = false;
                                // }
                            } else {
                                mousein = false;
                                brief_tooltip.style("display", "none");
                            }
                        }
                    } else {
                        mousein = false;
                        tooltip.style("display", "none");
                        brief_tooltip.style("display", "none");
                    }


                } else {
                    mousein = false;
                    tipLine.style("display", "none");
                    brief_tooltip.style("display", "none");
                }

                // key domain hover
                if (leftpx < padding.left && (toppx >= (track_key_domain_top + track_padding.top + 16) && toppx <= (track_key_domain_top + track_padding.top + 16 + id_background_keydomain_height))) {
                    $('div#id_background_keydomain').css({
                        'background-color': '#ccffcc',
                        'opacity': "0.4"
                    });
                } else {
                    $('div#id_background_keydomain').css({
                        'background-color': '#cccccc',
                        "opacity": "0.12"
                    });

                }

                //gene struct hover
                if ($('div#id_background_highlight>img').length === 0) {
                    if (leftpx < padding.left && (toppx >= 0 && toppx <= track_genome_struct_height)) { // highlight
                        $('div#id_background_highlight').css({
                            'background-color': '#ccffcc',
                            'opacity': "0.4",
                            "display": "",
                            "height": track_genome_struct_height + "px",
                            "top": genome_struct_track_top + "px"
                        });
                    } else if (leftpx < padding.left && (toppx >= track_allele_freq_top && toppx <= track_seq_similarity_top)) { // highlight
                        var track_top = genome_struct_track_top + track_allele_freq_top;
                        $('div#id_background_highlight').css({
                            'background-color': '#ccffcc',
                            'opacity': "0.4",
                            "display": "",
                            "height": track_allele_freq_height + "px",
                            "top": track_top + "px"
                        });
                    } else if (leftpx < padding.left && (toppx >= (track_seq_similarity_top + canvas_alignment_y_height + 80) && toppx <= track_primer_top)) { // highlight
                        var track_top = genome_struct_track_top + track_seq_similarity_top + track_seqsimirity_height + padding.top;
                        var track_height = canvas_alignment_y_height + track_padding.top;
                        $('div#id_background_highlight').css({
                            'background-color': '#ccffcc',
                            'opacity': "0.4",
                            "display": "",
                            "height": track_height + "px",
                            "top": track_top + "px"
                        });
                    } else {
                        if ($('div#id_background_highlight>img').length === 0) {
                            $('div#id_background_highlight').css({
                                'background-color': '#ffffff',
                                "display": "none"
                            });
                        }
                    }
                }


                //seq similarity hover
                if (leftpx < padding.left && (toppx >= track_seq_similarity_top && toppx <= (track_seq_similarity_top + track_seqsimirity_height + 40))) {

                    $('div#id_background_snpidentity').css({
                        'background-color': '#ccffcc',
                        'opacity': "0.4"
                    });
                } else {
                    $('div#id_background_snpidentity').css({
                        'background-color': '#cccccc',
                        "opacity": "0.12"
                    });

                }
                //显示primer提示信息
                if (leftpx > padding.left && (toppx >= track_primer_top && toppx <= (track_primer_top + id_background_primerset_height))) {
                    let findnear = getNearestPrimer(leftpx, toppx)
                    if (findnear.length !== 0) {
                        // let x = findnear[0].startx;
                        // let x_r = findnear[0].endx;

                        let tooltip_top = rect_track2_height - tiplineHight - track_key_domain_top1 + track_allele_freq_top;
                        let tiptopps = tooltip_top + toppx - 150;
                        let html = `${cgb.translator.str("institution")} ${findnear[0].institution}<br />
                                        ${cgb.translator.str("target_gene")} ${findnear[0].gene}<br />
                                        ${cgb.translator.str("forward_primer")} 5'-${findnear[0].seq_forward}-3'<br />
                                        ${cgb.translator.str("reverse_primer")} 5'-${findnear[0].seq_reverse}-3'<br />
                                        ${cgb.translator.str("pps")} ${findnear[0].productLength}<br />
                            `

                        if ((leftpx + 150) > WIDTH) {
                            leftpx = leftpx - 150;
                        }
                        lcount = false;
                        if ($('div#id_background_highlight>img').length !== 0) {
                            tiptopps -= track_allele_freq_height
                        }
                        tooltip.interrupt().style("left", leftpx + "px").style("display", "block")
                            .style("top", tiptopps + "px").html(html).style("border", "1px solid #000")
                            .style("font-size", "12px").style("background-color", "rgb(255,255,225)")
                            .style("width", "320px").style("line-height", "1.2").style("word-break", "break-all").style('height', '');

                    } else {
                        tooltip.style("display", "none");
                    }
                }
                //primer set hover
                if (leftpx < padding.left && (toppx >= track_primer_top && toppx <= (track_primer_top + id_background_primerset_height))) {
                    $('div#id_background_primerset').css({
                        'background-color': '#ccffcc',
                        'opacity': "0.4"
                    });

                } else {
                    $('div#id_background_primerset').css({
                        'background-color': '#cccccc',
                        "opacity": "0.12"
                    });

                }

            })
            .on("mousedown", function () {

                //	d3.event.preventDefault();
                var leftpx = d3.mouse(this)[0];
                var toppx = d3.mouse(this)[1];

                if (d3.event.which == 3) {//鼠标右键
                    if (leftpx >= padding.left && leftpx <= padding.left + X_WIDTH && toppx >= brush_top + 10 && toppx <= brush_top + 40) {
                        fixedPo = Math.floor(((leftpx - padding.left) / WIDTH) * TOTALLEN)
                        if (fixedPo > 11000) {
                            fixedPo = Math.floor(((leftpx - padding.left) / WIDTH + 0.01) * TOTALLEN)
                        }

                        $trigger = $('.brushBox');
                        $trigger.contextMenu()

                    }
                    if (leftpx >= padding.left && (toppx >= (track_key_domain_top + track_padding.top + 16)
                        && toppx <= (track_key_domain_top + track_padding.top + 16 + id_background_keydomain_height))) {

                        var mouseleft = leftpx - padding.left;
                        var findnear = getNearestKeyDomain(mouseleft);
                        if (findnear != null) {
                            let {x, x_r} = findnear;

                            if (mouseleft >= x && mouseleft <= x_r) {
                                $("#tooptipdiv").html("");
                                $('#tooptipdiv').css("border", "none");
                                currentChooseKeyDomain = findnear;
                                $trigger = $('#tooptipdiv');
                                let cb = $trigger.contextMenu()
                                cb[0].style.display = 'block';
                                //修改菜单弹出栏的位置
                                tooltip.style("display", "none");
                                let numtiptop = $('.context-menu-list')[0].style.top
                                let numt = numtiptop.match(/\d+(.\d+)?/g);
                                if (lcount) {
                                    $('.context-menu-list')[0].style.top = +numt[0] - 110 + 'px'
                                }
                            }
                        }
                    }
                    //点击某个bar的时候，触发树上的交互
                } else if (d3.event.which == 1) {
                    if (leftpx >= padding.left && (toppx >= (track_allele_freq_top + 10)
                        && toppx <= (track_allele_freq_top + track_allele_freq_height + 10))) {
                        let mouseleft = leftpx - padding.left;
                        let findnear = getNearestAlleleFreq(mouseleft)
                        if (findnear != null) {
                            // let { x, x_r } = findnear;
                            // if (mouseleft >= x && mouseleft <= x_r) {
                            // drawAlleleFreqByMonth(findnear,tooltip,leftpx)
                            if (freqClickListener) {
                                pos_ = findnear.pos;
                                freqClickListener(findnear.pos)
                            }
                            // }
                        }
                    }

                } else {
                    currentChooseKeyDomain = null;
                    $trigger = $('#tooptipdiv');
                    //$trigger.contextMenu(false);
                }
            })
    }

    function viewThisPo(fixedPo) {

        $('#gb-start')[0].value = fixedPo - 100;
        $('#gb-end')[0].value = fixedPo + 100;
        _setBrushRange(fixedPo - 100, fixedPo + 100);

    }

    //绘制每个突变位点每个月的变化曲线

    function drawAlleleFreqByMonth(findnear, tooltip, leftpx) {
        let div_alle_width = Math.max(container_width / 3, 450)
        let div_alle_height = div_alle_width * 0.8;
        let ratenum = parseFloat(findnear.rate).toFixed(6)

        html_toltip = `
        ${cgb.translator.str("mut_freq", findnear.pos, ratenum)}
        `
        //获取此位点递交者信息
        let sub = tipSubmitetr && tipSubmitetr.mutation2SubmitterInfMap ? tipSubmitetr.mutation2SubmitterInfMap : {}
        let posSunInfo = []
        for (let key in sub) {
            let pos = /(\d+)[A-Z]/.exec(key)
            if (pos && pos[1] === String(findnear.pos)) {
                let ds = sub[key]
                ds.pos = key
                if (posSunInfo.indexOf(ds) == -1) {
                    posSunInfo.push(ds)
                }
            }
        }

        sub_info = '';
        let count = 0;
        posSunInfo.forEach(d => {
            if (count === posSunInfo.length) {
                return
            }
            let info = `    <strong>${d.pos}</strong>: First discovered by ${d.submitter}. The high-quality genome (${d.accessionNum}) with ${d.pos} was submitted on ${d.submitDate}.</br> `
            sub_info += info;
            count += 1;
        })

        linePic = `<div id = 'subinfoDiv' style='background:"pink"'>
        <div id = 'linepic' style='width: ${div_alle_width}px;height:${div_alle_height - 90}px;'></div>
        <div id='txtbox' style='padding:0 5px 10px 10px'></div>
        </div>
        `
        let inner = linePic;
        //判断当前鼠标位置还在不在
        if (!mousein) {
            return
        }
        let posCheck = container_width - padding.left - padding.right;
        //在右侧的时候显示在左边
        if (leftpx - padding.left > posCheck / 2) {

            if (leftpx - div_alle_width < 0) {
                leftpx = 0
            } else {
                leftpx = leftpx - div_alle_width
            }
        } else {
            //鼠标在左侧，显示在右边
            if (leftpx + div_alle_width > container_width) {
                leftpx = container_width - div_alle_width
            }
        }
        tooltip.interrupt().style("left", leftpx + "px").style("display", "block")
            .style("top", tiptopp + 60 + "px").html(inner).style("border", "1px solid #000")
            .style("font-size", "12px").style("background-color", "white")
            .style("width", div_alle_width + "px");
    }

    //右键菜单，复制氨基酸
    function copyAA() {
        if (currentChooseKeyDomain != null) {
            var aa_start = currentChooseKeyDomain.aa_start;
            var aa_end = currentChooseKeyDomain.aa_end;
            var proseq = aa_alignmentJson[0].seq;
            proseq = proseq.substring(aa_start - 1, aa_end);
            if (document.execCommand) {

                var input = document.createElement("input");
                input.value = proseq;
                document.body.appendChild(input);
                input.select();
                input.setSelectionRange(0, input.value.length),
                    document.execCommand("Copy");
                document.body.removeChild(input);
                return true;
            }
            if (window.clipboardData) {
                window.clipboardData.setData("Text", proseq);
                return true;
            }

        }

        return false;

    }

    //右键菜单，网站链接
    function webLinkOutSite() {
        if (currentChooseKeyDomain != null) {
            //鼠标点击跳转
            var pfamid = currentChooseKeyDomain["Pfam_ID/CDD_ID"];
            if (pfamid.startsWith("PF")) {

                var a = document.getElementById("goto");
                ghrefurl = currentChooseKeyDomain.website;
                if (a == null) {
                    $('body').append('<a href="" id="goto" target="_blank"></a>');
                }
                $('#goto').attr('href', ghrefurl);
                $('#goto').get(0).click();
            }
        }
    }

    //右键菜单，查看这个domain位置范围内的数据
    function viewDomain() {
        if (currentChooseKeyDomain != null) {
            var nt_start = currentChooseKeyDomain.nt_start;
            var nt_end = currentChooseKeyDomain.nt_end;
            _setBrushRange(nt_start, nt_end);

        }

    }

    //获取离当前鼠标位置最近的key domain
    function getNearestKeyDomain(mouseleft) {
        var rectdata = group.select(".track2").select("#track2_group").selectAll("rect");
        var finddata = [];
        var resdata = null;
        rectdata.each(function (it) {
            var x = parseFloat(d3.select(this).attr("x"));
            var w = parseFloat(d3.select(this).attr("width"));
            var x_r = x + w;
            var name = d3.select(this).attr("name");


            if (mouseleft >= x && mouseleft <= x_r) {
                finddata.push(x);
                finddata.push(x_r);
                finddata.push(name);
                var rectnode = d3.select(this);
                finddata.push(rectnode);

                return;
            }
        });

        var cname = finddata[2];
        for (var i = 0; i < data_track2.length; i++) {
            var it = data_track2[i];
            if (it.name == cname) {
                resdata = it;
                resdata.x = parseFloat(finddata[0]);
                resdata.x_r = parseFloat(finddata[1]);
                resdata.node = finddata[3];
                break;
            }
        }

        return resdata;

    }

    //找到距离最近的primer数据
    function getNearestPrimer(mouseleft, mousetop) {

        var rectdata = primerPo;
        var finddata = [];
        var resdata = null;
        rectdata.forEach(function (it) {
            var x = it.startx
            var x_r = it.endx

            if (mouseleft >= x && mouseleft <= x_r && mousetop >= it.starty && mousetop <= it.endy) {
                finddata.push(it);
            }
        });

        // primerPo.length = 0 ;
        // primerPo = null ;
        // rectdata = null;
        return finddata;
    }


    //获取最近的allele freq
    function getNearestAlleleFreq(mouseleft) {
        var elements = dataContainer.selectAll("custom.rect");
        var finddata = [];
        var resdata = {val: "", x: 0, x_r: 0, pos: 0};
        elements.each(function (d) {
            var node = d3.select(this);
            var x = parseFloat(node.attr("x"));
            var height = node.attr("height")
            var w = parseFloat(node.attr("width"));
            var x_r = x + w;
            var pos = node.attr("position");
            let rate = node.attr("rate")
            if (height > 15 && (mouseleft >= x - 2 && mouseleft <= x_r + 2)) {
                let data = {x, x_r, pos, height, rate}
                finddata.push(data);
                return false;
            } else if (mouseleft >= x - 0.5 && mouseleft <= x_r + 0.5) {
                let data = {x, x_r, pos, height, rate}
                finddata.push(data);
                return false;
            }
        });

        if (finddata.length > 0) {
            var pos = parseInt(finddata.position);
            resdata = finddata[0]
            finddata.forEach(d => {
                if (+d.height > 15) {
                    pos = d.position
                    resdata = d
                }
            })
        }
        resdata.position = Number(resdata.position)
        resdata.rate = Number(resdata.rate)
        return resdata;
    }

    //初始化primer set 数据
    function initPrimerData() {

        if (data_primerset != null) {
            for (var i = 0; i < data_primerset.length; i++) {
                var fstart1 = data_primerset[i].F_Start;
                var rend1 = data_primerset[i].R_End;
                var useCount = 0;
                for (var j = i + 1; j < data_primerset.length; j++) {
                    var fstart2 = data_primerset[j].F_Start;
                    var rend2 = data_primerset[j].R_End;
                    if (Math.min(rend1, rend2) >= Math.max(fstart1, fstart2)) {
                        useCount += 1;
                    }

                }

                data_primerset[i].index = useCount;


            }
        }
    }


    //刷子移动时，执行的函数
    function brushed() {
        setRectHeight()
        if (d3.event.sourceEvent && d3.event.sourceEvent.type === "zoom") return; // ignore brush-by-zoom
        let s = d3.event.selection || xScale.range();
        xScale.domain(s.map(xBrush.invert, xBrush));

        if (brushListener) {
            brushListener(...xScale.domain())
        }

        var leftbp = xScale.domain()[0];
        var rightbp = xScale.domain()[1];

        var rangeleft = xBrush(leftbp) + padding.left;
        var rangeright = xBrush(rightbp) + padding.left;

        group.select('.slideleft').select("line").attr("x1", rangeleft).attr("x2", rangeleft);
        group.select('.slideright').select("line").attr("x1", rangeright).attr("x2", rangeright);
        group.select('.connectline_left').select("line").attr("x1", rangeleft);
        group.select('.connectline_right').select("line").attr("x1", rangeright);

        updateGeneTrack();
        updateElementTrack();
        drawCustomBarPlot(leftbp, rightbp);
        drawSequenceSimilarity(leftbp, rightbp);

        var drawwidth = rangeright - rangeleft;

        drawPixels = X_WIDTH;
        var startPosOfWindow = leftbp - 1; // 1-based to 0-based
        //每个像素可以绘制核苷酸的个数
        if (is_draw_nn) {
            drawNecleotideAlignmentPanelTrack();

        } else {

            drawAminoacidAlignmentPanelTrack();
        }

        drawPimerset_canvas(leftbp, rightbp);


    }


    //刷子移动时，更新gene track
    function updateGeneTrack() {

        var layer4_group = group.select('#track1_group');

        var layer_data = layer4_group.selectAll("rect").data(data);

        layer_data
            .attr("stroke", function (d, i) {
                if (d.geneNames.length == 0) {
                    return "#000000";
                } else {
                    return "";
                }
            })
            .attr("stroke-width", function (d, i) {
                if (d.geneNames.length == 0) {
                    return "0.5";
                } else {
                    return "0";
                }
            })
            .attr('x', function (d) {
                // 确保两侧不会超出边界
                let x = xScale(d.startPoses);
                let left = xScale.range()[0];
                let right = xScale.range()[1];
                let rx;
                if (x < left) {
                    rx = left;
                } else if (x > right) {
                    rx = right;
                } else {
                    rx = x;
                }
                d.rx = rx;
                return rx;
            })
            .attr('width', function (d) {
                let ex = xScale(d.endPoses);
                let right = xScale.range()[1];
                if (ex > right) {
                    ex = right;
                }
                d.dw = ex - d.rx < 0 ? 0 : ex - d.rx;
                return d.dw;
            })
            .attr("height", function (d, i) {
                if (d.geneNames.length == 0) {
                    return gene_height - 2;
                } else {
                    return gene_height;
                }
            })
        ;

        var enter = layer_data.enter();
        var exit = layer_data.exit();
        exit.remove();

        enter.append("rect")
            .attr("stroke", function (d, i) {
                if (d.geneNames.length == 0) {
                    return "#000000";
                } else {
                    return "";
                }
            })
            .attr("stroke-width", function (d, i) {
                if (d.geneNames.length == 0) {
                    return "1";
                } else {
                    return "0";
                }
            })
            .attr("x", function (d, i) {
                // var idex = i+startbp;
                var idex = d.startPoses;
                var xval = xScale(idex);
                return xval;
            })
            .attr("y", function (d, i) {
                var i_y = 0;
                var startpos = d.startPoses;
                if (i == 0) {
                    previous = d.endPoses;
                } else if (i > 0) {
                    previous = data[i - 1].endPoses;
                }

                i_y = length_y;

                if (i > 0) {
                    if (startpos < previous) {
                        i_y = length_y + 0.3 * gene_height;
                    }
                }

                d.ypos = i_y;
                return i_y;
            })
            .attr("width", function (d) {
                var rwidth = xScale(d.endPoses - d.startPoses);
                return rwidth;
            })
            .attr("height", function (d, i) {
                if (d.geneName.length == 0) {
                    return gene_height - 2;
                } else {
                    return gene_height;
                }
            })
            .attr("fill", function (d) {
                return d.color;
            });


        layer4_group.selectAll("text")
            .attr("x", function (d, i) {
                var textwidth = context.measureText(d.geneNames).width;
                var rec_middle = d.rx + d.dw / 2 - textwidth / 2;
                return rec_middle;
            })
            .text(function (d, i) { //添加文字描述
                return d.dw > 0 ? d.geneNames : "";
            })


    }

    //绘制基因track
    function drawGeneTrack(startbp, endbp) {

        var length_y = current_y_height + track_padding.top;

        var layer1 = group.select('.track1').attr("transform", `translate(${padding.left},${length_y})`);

        var layer1_group = group.select("#track1_group").node();
        if (layer1_group == null || layer1_group === undefined) {
            layer1_group = layer1.append("g").attr("id", "track1_group");
        } else {
            group.select("#track1_group").selectAll("rect").remove();
            group.select("#track1_group").selectAll("text").remove();
            layer1_group = group.select("#track1_group");
        }


        var gene_group = layer1_group.selectAll("rect")
            .data(data);
        var previous = 0;
        length_y = 0;

        gene_group.exit().remove();
        var t_gene_group = gene_group.enter()
            .append("g");

        t_gene_group.append("rect")
            .attr("stroke", function (d, i) {
                if (d.geneNames.length == 0) {
                    return "#000000";
                } else {
                    return "";
                }
            })
            .attr("stroke-width", function (d, i) {
                if (d.geneNames.length == 0) {
                    return "0.5";
                } else {
                    return "0";
                }
            })
            .attr("x", function (d, i) {
                // var idex = i+startbp;
                var idex = d.startPoses;
                var xval = xScale(idex);
                return xval;
            })
            .attr("y", function (d, i) {
                var i_y = 0;
                var startpos = d.startPoses;
                if (i == 0) {
                    previous = d.endPoses;
                } else if (i > 0) {
                    previous = data[i - 1].endPoses;
                }

                i_y = length_y;

                if (i > 0) {
                    if (startpos < previous) {
                        i_y = length_y + 0.3 * gene_height;
                    }
                }

                d.ypos = i_y;
                return i_y;
            })
            .attr("width", function (d) {
                var rwidth = xScale(d.endPoses - d.startPoses);
                return rwidth;
            })
            .attr("height", function (d, i) {
                if (d.geneNames.length == 0) {
                    return gene_height - 1;
                } else {
                    return gene_height;
                }
            })
            .attr("fill", function (d) {
                return d.color;
            });


        t_gene_group.append("text")
            .attr("x", function (d, i) {
                var textwidth = context.measureText(d.geneNames).width;
                var rec_middle = xScale(d.startPoses) + xScale(d.endPoses - d.startPoses) / 2 - textwidth / 2;
                return rec_middle;
            })
            .text(function (d, i) { //添加文字描述
                return d.geneNames;
            })
            .attr("dy", "1em")
            .attr("y", function (d) {
                return d.ypos + 2;
            })
            .attr("font-size", g_font_size)
            .attr("fill", "black")
            .attr("dx", "1em");

    }

    //绘制在这里
    //绘制以及更新bar plot(svg+canvas)
    function drawCustomBarPlot(leftbp, endbp) {
        var num = leftbp - endbp + 1;

        var filter_dataset = [];
        //filter_dataset = dataset.slice(leftbp - 1, endbp - 1);
        if (dataset.length === 0) return
        for (var i = 0; i < dataset.length; i++) {
            var tmpdata = dataset[i];
            if (tmpdata.position >= leftbp && tmpdata.position <= endbp) {
                filter_dataset.push(tmpdata);
            }
        }

        var layer_group = group.select('#track3_group');
        //更新X坐标轴
        layer_group.select('.baraxis--x').call(barAxis);
        //更新Y坐标轴
        //var max = d3.max(dataset);
        layer_group.select('.baraxis--y').remove();
        var data_max = d3.max(filter_dataset, (d, i) => d.freq)

        if (data_max === undefined) {
            data_max = 0;
        }

        if (data_max > 0) {
            bary = d3.scaleLinear().domain([0, data_max]).nice().range([barheight, 0]);
            yAxis = d3.axisLeft(bary).ticks(1).tickValues([0, data_max]);
            layer_group.append("g").attr('class', 'baraxis--y').attr("transform", `translate(-1,0)`).call(yAxis);

        }


        //删除临时数据
        dataContainer.selectAll("custom").remove();

        var dataBinding = dataContainer.selectAll("custom.rect")
            .data(filter_dataset, function (d) {
                return d;

            });

        //update部分的元素，直接更新
        dataBinding.attr("x", function (d, i) {
            //var idex = i + leftbp;
            var idex = d.position;
			idex = parseInt(idex);
			idex = idex +1;
            var xval = xScale(idex);
            return xval;
        })
            .attr("position", function (d, i) {
                //var idex = i + leftbp;
                var idex = d.position;
                return idex;
            })
            .attr("y", function (d) {
                // var   b_height = barheight - y(d);
                return bary(d.freq);
            })
            .attr("height", function (d) {
                var b_height = barheight - bary(d.freq);
                return b_height;
            })

            .attr("width", function (d) {
                var r_width = xScale(2) - xScale(1);
                return r_width;
            });

        //enter部分的元素，需要新绘制
        dataBinding.enter()
            .append("custom")
            .classed("rect", true)
            .attr("fill", "#000000")
            .attr("stroke", "#000000")
            .attr("stroke-width", "0.5")
            .attr("x", function (d, i) {
                // var idex = i + leftbp;
                var idex = d.position;
				idex = parseInt(idex);
				idex = idex +1;
                var xval = xScale(idex);
                return xval;
            })
            .attr("y", function (d) {
                // var   b_height = barheight - y(d);
                return bary(d.freq);
            })
            .attr("height", function (d) {
                var b_height = barheight - bary(d.freq);
                return b_height;
            })
            .attr("width", function (d) {
                var r_width = xScale(2) - xScale(1);
                return r_width;
            })
            .attr("position", function (d, i) {
                //var idex = i + leftbp;
                var idex = d.position;
                return idex;
            })
            .attr("rate", function (d) {
                return d.freq
            })
        //范围外的元素，直接删除
        dataBinding.exit().remove();

        var rect_height = group.select('.track3').node().getBoundingClientRect().height;

        var temp_h = track3_y_height + rect_height - barx_height - 2 - 6; // 6为Seq identity的高度

        var tt_height = -(HEIGHT - temp_h);
        var tt_left = padding.left;


        chart.style("position", "relative").style("left", tt_left + "px").style("top", tt_height + "px");

        context.fillStyle = "#fff";
        context.rect(0, 0, chart.attr("width"), chart.attr("height"));
        context.fill();

        var elements = dataContainer.selectAll("custom.rect");

        elements.each(function (d) {
            var node = d3.select(this);
            var nodeheight = node.attr("height");
            if (nodeheight > 0) {
                context.beginPath();
                context.fillStyle = node.attr("fill");
                context.strokeStyle = node.attr("fill");
                context.rect(node.attr("x"), node.attr("y"), node.attr("width"), node.attr("height"));
                context.fill();
                context.stroke();

                context.closePath();
            }


        });
        filter_dataset.length = 0;
        filter_dataset = null;

    }


    //绘制序列相似性折线图
    function drawSequenceSimilarity(leftbp, endbp) {
        var num = leftbp - endbp + 1;
        var x_xInteger = ss_xInteger;


        var seqsimilarity_linePath = d3.line()//创建一个直线生成器
            .x(function (d, i) {
                var xint = parseInt(x_xInteger[i]);
                return xScale(xint);
            })
            .y(function (d) {
                var yfloat = parseFloat(d);
                yfloat = seqsimilarity_yScale(yfloat);
                return yfloat;
            })
            .curve(d3.curveMonotoneX)
        ;


        var layer_groupss = group.select('#trackseqsimilarity_group');

        //更新X坐标轴
        layer_groupss.select('.seqsimilaritybaraxis--x').call(barAxis);
        layer_groupss.select('.seqsimilarity_data').remove();

        var layer_data = layer_groupss.append("g").attr("class", "seqsimilarity_data");
        //更新Y坐标轴
        /*	layer_group.select('.seqsimilaritybaraxis--y').remove();
        var data_max = d3.max(groupY.yAxis, function(d) { return d; });
        if(data_max === undefined){
            data_max = 0;
        }

        if(data_max >0 ){
            bary = d3.scaleLinear().domain([0, data_max]).nice().range([barheight, 0]);
            yAxis = d3.axisLeft(bary).ticks(1).tickValues([0,data_max]);
            layer_group.append("g").attr('class', 'baraxis--y').attr("transform", `translate(-1,0)`).call(yAxis);

        }
    */


        x_xInteger = [];
        x_xInteger_index = [];

        if (ss_groupY != null && ss_groupY.length > 0) {

            for (var j = 0; j < ss_xInteger.length; j++) {
                var x_a = ss_xInteger[j];
                if (x_a >= leftbp && x_a <= endbp) {
                    x_xInteger.push(x_a);
                    x_xInteger_index.push(j);
                }

            }
            for (var i = 0; i < ss_groupY.length; i++) {
                var seq_name = ss_groupY[i].name;
                layer_data.append("g").attr("class", seq_name);
            }


            for (var i = 0; i < ss_groupY.length; i++) {
                y_yarray = [];
                var yarray = ss_groupY[i].yAxis;
                var seq_name = ss_groupY[i].name;
                for (var j = 0; j < x_xInteger_index.length; j++) {
                    var x_index = x_xInteger_index[j];
                    y_yarray.push(yarray[x_index]);
                }


                var scolor = seqsimilarity_colors[i];
                var layer_seq = layer_data.select('.' + seq_name);
                layer_seq.append("path")
                    .attr('class', 'line')
                    .attr("d", () => {
                        //数据不全的时候改变初始和结束位置，补全线长
                        let stnum = 0.9783678683700087;
                        let lastnum = X_WIDTH - 2;
                        let seqlist = seqsimilarity_linePath(y_yarray).split(',')
                        let beginum = seqlist[0].split('M')[1]
                        let fininum = seqlist[seqlist.length - 2]
                        if (beginum != stnum || Math.abs(fininum - lastnum) > 5) {
                            seqlist[0] = 'M' + stnum;
                            seqlist[seqlist.length - 2] = lastnum;
                            return JSON.stringify(seqlist).replace(/"/g, '').replace('[', '').replace(']', '')
                        }
                        return seqsimilarity_linePath(y_yarray)
                    })
                    .attr("fill", "none")
                    .attr("stroke-width", 1)
                    .attr("stroke", scolor);

            }


        }
        x_xInteger.length = 0;
        x_xInteger_index.length = 0;
        x_xInteger = null;
        x_xInteger_index = null;

    }

    //绘制引物

    function drawPimerset_canvas(startbp, endbp) {
        //记录 primer 的开始 和 结束 位点
        primerPo = [];

        //当前1碱基对应的像素
        var barwith = xScale(2) - xScale(1);
        // var tt_left = 0;
        var aligment_padding = 4;
        var zIndex = 20;


        var top = -(HEIGHT - current_y_height - track_padding.top - 40);
        for (var i = 0; i <= primer_index_max; i++) {
            var primerchart = $("#primer_set_" + i)[0];
            var primerContext = primerchart.getContext("2d");
            primerContext.fillStyle = "#fff";

            primerContext.rect(0, 0, primerchart.width, primerchart.height);
            primerContext.fill();


            primerchart.style.position = "relative";
            primerchart.style.left = "0px";
            primerchart.style.top = top + "px";

            primerchart.style.display = "block";
            primerchart.style.marginBottom = aligment_padding + "px";
            primerchart.style.zIndex = zIndex;

        }

        $.each(data_primerset, function (index, value) {
            let startx;
            let starty;
            let endx;
            let endy;
            let primdata;
            zIndex++;
            var canvas_index = value.index;

            var primerchart = $("#primer_set_" + canvas_index)[0];
            /*	if(primerchart == null ){
            return;
        }*/

            var primerContext = primerchart.getContext("2d");

            var fstart = value.F_Start;
            var fend = value.F_End;
            var rend = value.R_End;
            var rstart = value.R_Start;
            var primer_seq_f = rid_gap_reference[0].seq.substring(fstart - 1, fend);
            var primer_seq_r = [];
            for (var j = 0; j < primer_seq_f.length; j++) {
                let base = primer_seq_f[j];
                let reverse_base = getReverseSeq(base);
                primer_seq_r.push(reverse_base)
            }
            primer_seq_r = primer_seq_r.join().replace(/,/g, '')

            if (rend < startbp) {
                return;
            }

            if (fstart > endbp) {
                return;
            }

            if (fstart < startbp) {
                fstart = startbp;
            }

            if (rend > endbp) {
                rend = endbp;
            }

            var primer_seq_forward = rid_gap_reference[0].seq.substring(fstart - 1, rend);

            var recty = gene_height + 6;

            var rectleft = padding.left;
            primerContext.save();

            //记录每个primer rect的开始和结束位
            let txl = xScale(fstart)
            startx = txl + padding.left;
            starty = canvas_index * gene_height + 485;

            //此为primer的rect结束位点
            txl = xScale(fstart + primer_seq_forward.length)
            endx = txl + barwith + padding.left;
            endy = (canvas_index + 1) * gene_height + 485;
            if (startx && endx) {
                primdata = {startx, endx, starty, endy}
            }

            primdata.gene = value.Gene
            primdata.institution = value.Institution
            primdata.seq_forward = primer_seq_f
            primdata.seq_reverse = primer_seq_r
            primdata.productLength = value.R_End - value.F_Start + 1
            primerPo.push(primdata)

            var char_width = primerContext.measureText("G").width;
            var char_height = 9;
            primerContext.translate(rectleft, -recty);
            if (barwith > char_width) {
                for (var j = 0; j < primer_seq_forward.length; j++) {
                    var base = primer_seq_forward[j];
                    var forward_base = u_base;
                    var reverse_base = getReverseSeq(base);
                    // primer_seq_reverse.push(reverse_base)
                    var u_base = base.toUpperCase();
                    ;

                    /*if (u_base == "-") {
                        u_base = "";
                    }*/
                    var r_base = reverse_base;
                    var base_pos = j + fstart;
                    let tx = xScale(fstart + j)
                    primerContext.beginPath();
                    var color = data_primerset_color[index]
                    primerContext.fillStyle = color;
                    primerContext.strokeStyle = color;

                    primerContext.rect(tx, recty, barwith, recty);
                    primerContext.fill();
                    primerContext.stroke();

                    primerContext.closePath();
                    if (base_pos > fend) {
                        forward_base = "*";
                    }

                    if (base_pos < rstart) {
                        r_base = "*"
                    }
                    primerContext.fillStyle = "#ffffff";
                    primerContext.fillText(forward_base, tx, recty + char_height);
                    primerContext.fillText(r_base, tx, recty + char_height + 10);
                }

            } else {
                var pchart = $("#primer_set_" + canvas_index)[0];
                var pContext = pchart.getContext("2d");
                let barwidth = endx - startx
                let starx = xScale(fstart)
                var color = data_primerset_color[index]
                pContext.fillStyle = color;
                drawRect(pContext, starx, recty, barwidth, recty, color);

            }

            primerContext.restore();


        });

        drawPrimerset_refseq_canvas(startbp, endbp);

    }

    //绘制 primer set 的 参考 序列 refseq
    function drawPrimerset_refseq_canvas(startbp, endbp) {

        var barwith = xScale(2) - xScale(1);

        var aligment_padding = 1;

        var top = -(HEIGHT - current_y_height - track_padding.top - 40);


        var primerchart = $("#primer_set_reseq")[0];
        var primerContext = primerchart.getContext("2d");
        primerContext.fillStyle = "#fff";

        primerContext.rect(0, 0, primerchart.width, primerchart.height);
        primerContext.fill();


        primerchart.style.position = "relative";
        primerchart.style.left = "0px";
        primerchart.style.top = top + "px";

        primerchart.style.display = "block";
        primerchart.style.marginBottom = aligment_padding + "px";
        primerchart.style.zIndex = 30;


        var refseq_legend_seq = rid_gap_reference[0].seq;


        refseq_legend_seq = refseq_legend_seq.substring(startbp - 1, endbp);

        var rectleft = padding.left;

        var color = "rgb(108, 108, 108)";

        var recty = gene_height + 6;

        primerContext.save();

        primerContext.translate(rectleft, -recty);
        var char_width = primerContext.measureText("G").width;
        if (barwith > char_width) {
            for (var j = 0; j < refseq_legend_seq.length; j++) {

                var base = refseq_legend_seq[j];
                var reverse_base = getReverseSeq(base);


                var tx = xScale(j + startbp);

                /*if (u_base == "-") {
                        u_base = "";
                    }*/

                drawRect(primerContext, tx, recty, barwith, recty, color)

                var char_height = 9
                primerContext.fillStyle = "#ffffff";
                primerContext.fillText(base, tx, recty + char_height);
                primerContext.fillText(reverse_base, tx, recty + char_height + 10);

            }
        } else {
            let starx = xScale(startbp)
            let endwidth = xScale(endbp) - starx
            drawRect(primerContext, starx, recty, endwidth, recty, color);
        }
        primerContext.restore();

    }

    //绘制矩形函数
    function drawRect(ctx, tx, ty, barwidth, recty, color) {
        ctx.save()
        ctx.beginPath();
        ctx.fillStyle = color;
        ctx.strokeStyle = color;
        ctx.rect(tx, ty, barwidth, recty);
        ctx.fill();
        ctx.stroke();
        ctx.closePath();
        ctx.restore()
    }

    //canvas绘制核苷酸alignment view
    function drawAlignmentView1(trackid, grouptrack, startbp, endbp, alignwidth, alignmentJson, index, alignmentChart, alignmentContext) {

        //当前1碱基对应的像素
        var barwith = xScale(2) - xScale(1);


        var name = alignmentJson[0].name;
        var seqdata = alignmentJson[0].seq;
        seqdata = seqdata.substring(startbp - 1, endbp - 1);

        var tt_left = 0;


        var aligment_padding = 1;
        var zIndex = index;

        var top = -(HEIGHT - current_y_height - track_padding.top)
        alignmentChart.style("position", "relative").style("left", tt_left + "px").style("top", top + "px")
            .style("display", "block").style("margin-bottom", aligment_padding + "px").style("z-index", zIndex);

        alignmentContext.fillStyle = "#fff";
        alignmentContext.rect(0, 0, alignmentChart.attr("width"), alignmentChart.attr("height"));
        alignmentContext.fill();


        var rectleft = padding.left;

        var recty = aligment_track_height;

        alignmentContext.save();

        alignmentContext.translate(rectleft, -recty);
        if (singlePixel_nn > 1) {
            for (var pixelIndex = 0; pixelIndex < drawPixels - 1; pixelIndex++) {

                let leftBoundNucleotideIndex = parseInt(singlePixel_nn * (pixelIndex));
                let rightBoundNextNucleotideIndex = parseInt(singlePixel_nn * (pixelIndex + 1));

                let nucleotideIndex = parseInt(singlePixel_nn * (pixelIndex + 0.5)); //绘制核苷酸的索引

                if (pixelIndex < lastStoredGenomeIndex_nn.length) {

                    let storedGenomeIndex = lastStoredGenomeIndex_nn[pixelIndex];

                    if (leftBoundNucleotideIndex + startPosOfWindow <= storedGenomeIndex && storedGenomeIndex < rightBoundNextNucleotideIndex + startPosOfWindow) {
                        // 继续使用原来的索引
                        nucleotideIndex = storedGenomeIndex - startPosOfWindow;
                    } else {
                        // 使用新的索引，并且更新原来存储的索引
                        lastStoredGenomeIndex_nn[pixelIndex] = parseInt(nucleotideIndex + startPosOfWindow);
                    }
                } else {
                    lastStoredGenomeIndex_nn.push(nucleotideIndex + startPosOfWindow);
                }

                //if(nucleotideIndex < TOTALLEN){
                var base = seqdata[nucleotideIndex];
                var u_base = base.toUpperCase();
                var color = "";

                if (map.has(u_base)) {
                    var tcolor = map.get(u_base);
                    color = tcolor.color;
                } else {
                    color = "#ffffff";
                }


                if (u_base == "-") {
                    color = "#ffffff";
                }

                var tx = xScale(nucleotideIndex + startbp);

                /*if (u_base == "-") {
                    u_base = "";
                }*/

                alignmentContext.beginPath();
                alignmentContext.fillStyle = color;
                alignmentContext.strokeStyle = color;
                alignmentContext.rect(tx, aligment_track_height, barwith, aligment_track_height);
                alignmentContext.fill();
                alignmentContext.stroke();

                alignmentContext.closePath();

                var char_width = alignmentContext.measureText("G").width;
                var char_height = 8;
                if (barwith > char_width) {
                    alignmentContext.fillStyle = "#000000";
                    alignmentContext.fillText(u_base, tx, aligment_track_height + char_height);
                }

            }


        } else {

            for (var j = 0; j < seqdata.length; j++) {

                var base = seqdata[j];
                var u_base = base.toUpperCase();
                var color = "";

                if (map.has(u_base)) {
                    var tcolor = map.get(u_base);
                    color = tcolor.color;
                } else {
                    color = "#ffffff";
                }


                if (u_base == "-") {
                    color = "#ffffff";
                }

                var tx = xScale(j + startbp);

                /*if (u_base == "-") {
                    u_base = "";
                }*/

                alignmentContext.beginPath();
                alignmentContext.fillStyle = color;
                alignmentContext.strokeStyle = color;
                alignmentContext.rect(tx, aligment_track_height, barwith, aligment_track_height);
                alignmentContext.fill();
                alignmentContext.stroke();

                alignmentContext.closePath();

                var char_width = alignmentContext.measureText("G").width;
                var char_height = 8;

                if (barwith > char_width) {
                    alignmentContext.fillStyle = "#000000";
                    alignmentContext.fillText(u_base, tx, aligment_track_height + char_height);
                }

            }

        }


        alignmentContext.restore();

        //draw text
        var seqname = name;
        var name_limit_length = 20;
        if (name.length > name_limit_length) {
            seqname = name.substring(0, name_limit_length);
            seqname += "...";
        }

        var namepixel = alignmentContext.measureText(seqname).width;


        var textx_pos = padding.left - namepixel - 4;
        alignmentContext.fillStyle = "#000000";
        alignmentContext.fillText(seqname, textx_pos, aligment_track_height);

        seqdata = null;

    }


    //canvas绘制氨基酸alignment view
    function drawAlignmentView_aa(trackid, grouptrack, startbp, endbp, alignwidth, alignmentJson, index, alignmentChart, alignmentContext) {

        //当前1碱基对应的像素
        var barwith = xScale(2) - xScale(1);


        var pstartPos = aa_alignmentJson1[0].startPos;

        pstartPos = parseInt(pstartPos);


        var name = alignmentJson[0].name;
        var seqdata = alignmentJson[0].seq;


        var aa_left_index = 0;
        var tmp_startbp = startbp;
        var aa_right_index = 0;
        aa_left_index = (startbp - pstartPos + 1) > 0 ? (startbp - pstartPos + 1) : 0;
        aa_right_index = (endbp - pstartPos + 1) > 0 ? (endbp - pstartPos + 1) : 0;

        var fenzi_aa_left = aa_left_index / 3;
        var yushu_aa_left = aa_left_index % 3;
        if (yushu_aa_left == 0) {
            aa_left_index = fenzi_aa_left - 1;
        } else {
            aa_left_index = fenzi_aa_left;
        }

        var fenzi_aa_right = aa_right_index / 3;
        var yushu_aa_right = aa_right_index % 3;
        if (yushu_aa_right == 0) {
            aa_right_index = fenzi_aa_right - 1 + 1;
        } else {
            aa_right_index = fenzi_aa_right + 1;
        }
		
		var tmp_aa_left_index = parseInt(aa_left_index);
		//console.log("====seqdata length==="+seqdata.length+",===before tmp_aa_left_index==="+tmp_aa_left_index);
		if(aa_left_index >=2){
			tmp_aa_left_index -= 2; 
		}
		//console.log("===after tmp_aa_left_index==="+tmp_aa_left_index);
        seqdata = seqdata.substring(tmp_aa_left_index, aa_right_index);
       // seqdata = seqdata.substring(aa_left_index, aa_right_index);


        var tt_left = 0;


        var aligment_padding = 1;
        var zIndex = index;

        var top = -(HEIGHT - current_y_height - track_padding.top)
        alignmentChart.style("position", "relative").style("left", tt_left + "px").style("top", top + "px")
            .style("display", "block").style("margin-bottom", aligment_padding + "px").style("z-index", zIndex);

        alignmentContext.fillStyle = "#fff";
        alignmentContext.rect(0, 0, alignmentChart.attr("width"), alignmentChart.attr("height"));
        alignmentContext.fill();


        var rectleft = padding.left;

        var recty = aligment_track_height;

        alignmentContext.save();

        alignmentContext.translate(rectleft, -recty);
        if (singlePixel_aa > 1) {
            for (var pixelIndex = 0; pixelIndex < drawPixels - 1; pixelIndex++) {

                let leftBoundNucleotideIndex = parseInt(singlePixel_aa * (pixelIndex));
                let rightBoundNextNucleotideIndex = parseInt(singlePixel_aa * (pixelIndex + 1));

                let nucleotideIndex = parseInt(singlePixel_aa * (pixelIndex + 0.5)); //绘制核苷酸的索引

                if (pixelIndex < lastStoredGenomeIndex_aa.length) {

                    let storedGenomeIndex = lastStoredGenomeIndex_aa[pixelIndex];

                    if (leftBoundNucleotideIndex + startPosOfWindow <= storedGenomeIndex && storedGenomeIndex < rightBoundNextNucleotideIndex + startPosOfWindow) {
                        // 继续使用原来的索引
                        nucleotideIndex = storedGenomeIndex - startPosOfWindow;
                    } else {
                        // 使用新的索引，并且更新原来存储的索引
                        lastStoredGenomeIndex_aa[pixelIndex] = parseInt(nucleotideIndex + startPosOfWindow);
                    }
                } else {
                    lastStoredGenomeIndex_aa.push(nucleotideIndex + startPosOfWindow);
                }

                //if(nucleotideIndex < TOTALLEN){
				var k = nucleotideIndex;
				
                var base = seqdata[k];					  
               // var base = seqdata[nucleotideIndex];
                var u_base = "";
                if (base !== undefined) {
                    u_base = base.toUpperCase();
                }

                var color = "";

                if (map.has(u_base)) {
                    var tcolor = map.get(u_base);
                    color = tcolor.color;
                } else {
                    color = "#ffffff";
                }


                if (u_base == "-") {
                    color = "#ffffff";
                }

                var aa_index = (nucleotideIndex * 3 + startbp);
                if (startbp < pstartPos) {
                    aa_index = aa_index + pstartPos;
                }


                var tx = xScale(aa_index);

                if (u_base == "-") {
                    u_base = "";
                }

                alignmentContext.beginPath();
                alignmentContext.fillStyle = color;
                alignmentContext.strokeStyle = color;


                alignmentContext.rect(tx, aligment_track_height, barwith * 3, aligment_track_height);
                alignmentContext.fill();
                alignmentContext.stroke();

                alignmentContext.closePath();

                var char_width = alignmentContext.measureText(u_base).width;
                var char_height = 8;
                if (barwith > char_width) {//大于碱基宽度
                    alignmentContext.fillStyle = "#000000";
                    alignmentContext.fillText(u_base, tx, aligment_track_height + char_height);
                }

            }


        } else {
			var k=0;
            for (var j = 0; j < seqdata.length; j++) {
				
				k = j;
				
                var base = seqdata[k];
				//console.log("==========after k="+k+","+base);
                var u_base = base.toUpperCase();
                var color = "";

                if (map.has(u_base)) {
                    var tcolor = map.get(u_base);
                    color = tcolor.color;
                } else {
                    color = "#ffffff";
                }


                if (u_base == "-") {
                    color = "#ffffff";
                }

                var aa_index = (j * 3 + tmp_startbp);

                if (startbp < pstartPos) {
                    aa_index = aa_index + pstartPos;
                }

                var tx = xScale(aa_index);

                if (u_base == "-") {
                    u_base = "";
                }


                var aa_width = barwith * 3;
                yushu_aa_left = parseInt(yushu_aa_left);
                yushu_aa_right = parseInt(yushu_aa_right);
                if (j == 0) {

                    if (yushu_aa_left == 0) {
                        aa_width = barwith;
                        tmp_startbp = tmp_startbp - 2;
                    } else if (yushu_aa_left == 1) {
                        aa_width = barwith * 3;

                    } else if (yushu_aa_left == 2) {
                        aa_width = barwith * 2;
                        tmp_startbp = tmp_startbp - 1;
                    }

                } else if (j == (seqdata.length - 1)) { //最后一个碱基
                    if (yushu_aa_right == 0) {
                        aa_width = barwith;
                    } else if (yushu_aa_right == 1) {
                        aa_width = barwith * 3;
                    } else if (yushu_aa_right == 2) {
                        aa_width = barwith * 2;
                    }

                }

                alignmentContext.beginPath();
                alignmentContext.fillStyle = color;
                alignmentContext.strokeStyle = color;
                alignmentContext.rect(tx, aligment_track_height, aa_width, aligment_track_height);
                alignmentContext.fill();
                alignmentContext.stroke();

                alignmentContext.closePath();

                var char_width = alignmentContext.measureText(u_base).width;
                var char_height = 8;

                if (barwith > char_width) {
                    alignmentContext.fillStyle = "#000000";
                    alignmentContext.fillText(u_base, tx, aligment_track_height + char_height);
                }

            }

        }


        alignmentContext.restore();


        //draw text
        var seqname = name;
        var name_limit_length = 20;
        if (name.length > name_limit_length) {
            seqname = name.substring(0, name_limit_length);
            seqname += "...";
        }

        var namepixel = alignmentContext.measureText(seqname).width;


        var textx_pos = padding.left - namepixel - 4;
        alignmentContext.fillStyle = "#000000";
        alignmentContext.fillText(seqname, textx_pos, aligment_track_height);

        seqdata = null;
    }


    //更新track2，刷子移动时，执行的事件
    function updateElementTrack() {

        var layer4_group = group.select('#track2_group');


        layer4_group.selectAll("rect")
            .attr('x', function (d) {
                // 确保两侧不会超出边界
                let x = xScale(d.startPos);
                let left = xScale.range()[0];
                let right = xScale.range()[1];
                let rx;
                if (x < left) {
                    rx = left;
                } else if (x > right) {
                    rx = right;
                } else {
                    rx = x;
                }
                d.rx = rx;
                return rx;
            })
            .attr('width', function (d) {
                let ex = xScale(d.endPos);
                let right = xScale.range()[1];
                if (ex > right) {
                    ex = right;
                }
                d.dw = ex - d.rx < 0 ? 0 : ex - d.rx;
                return d.dw;
            });
        layer4_group.selectAll("text")
            .attr("x", function (d, i) {
                var textname = d.name;

                var textwidth = context.measureText(textname).width;
                if (d.dw < textwidth) {


                    textname = textname.substring(0, 1).toUpperCase();
                    textwidth = context.measureText(textname).width;
                }
                var rec_middle = d.rx + d.dw / 2 - textwidth / 2;
                return rec_middle;
            })
            .text(function (d, i) { //添加文字描述
                var textname = d.name;
                var textwidth = context.measureText(textname).width;
                if (d.dw < textwidth) {
                    textname = textname.substring(0, 1).toUpperCase();
                    textwidth = context.measureText(textname).width;
                    if (d.dw < textwidth) {
                        textname = "";
                    }
                }

                return textname;
            })


    }

    //绘制track2 ，初始绘制
    function drawElementTrack1(startbp, endbp) {
        var length_y = track_key_domain_top + track_padding.top + 16;//往下偏移16，由于文本标注在横线上，使得间隔感觉变小。


        var layer4 = group.select('.track2').attr("transform", `translate(${padding.left},${length_y})`);

        layer4.select("#track2_group").remove();

        var layer4_group = layer4.append("g").attr("id", "track2_group");

        var track_heigth = 0; //100

        layer4_group
            .selectAll("rect")
            .data(data_track2).exit().remove();
        var line_group = layer4_group
            .selectAll("rect")
            .data(data_track2)
            .enter()
            .append("g");


        line_group.append("rect")
            .attr("stroke", "")
            .attr("stroke-width", "0")
            .attr("x", function (d, i) {
                // var idex = i+startbp;
                var idex = d.startPos;
                var xval = xScale(idex);
                return xval;
            })
            .attr("y", track_heigth)
            .attr("width", function (d) {
                if (d.endPos < d.startPos) {
                    // console.log(`数据${d.name}格式有误,结束位置${d.endPos}小于开始位置${d.startPos}`)
                    return 0;
                } else {
                    var rwidth = xScale(d.endPos - d.startPos);
                    return rwidth;
                }


            })
            .attr("height", element_height)
            .attr("fill", function (d, i) {
                if (genomeColorMap.has(d.gene)) {
                    color = genomeColorMap.get(d.gene);

                } else {
                    color = "#000";
                }

                if (d.endPos <= 13468) {
                    color = genomeColorMap.get("ORF1a");
                } else if (d.startPos > 13468 && d.endPos <= 21555) {
                    color = genomeColorMap.get("ORF1b");
                }

                return color;
            })
            .attr("rx", element_height / 2)
            .attr("ry", element_height / 2)
            .attr("name", function (d) {
                return d.name;
            });
        ;


        line_group.append("text")
            .attr("x", function (d, i) {
                var textname = d.name;
                textname = textname.substring(0, 1).toUpperCase();
                var textwidth = context.measureText(textname).width;
                var rec_middle = xScale(d.startPos) + xScale(d.endPos - d.startPos) / 2 - textwidth / 2;
                return rec_middle;
            })
            .text(function (d, i) { //添加文字描述
                var textname = d.name;
                textname = textname.substring(0, 1).toUpperCase();

                return textname;
            })

            .attr("y", track_heigth)
            .attr("dy", "1em")
            .attr("font-size", g_font_size)
            .attr("fill", "#000");

    }


    //获取碱基互补序列
    function getReverseSeq(forwardbase) {
        var reversebase = "";
        if (forwardbase != null) {
            if (forwardbase == "A") {
                reversebase = "T";
            } else if (forwardbase == "T") {
                reversebase = "A";
            } else if (forwardbase == "C") {
                reversebase = "G";
            } else if (forwardbase == "G") {
                reversebase = "C";
            }


        }

        return reversebase;

    }


    function getMousePos(tcanvas, evt) {
        var rect = tcanvas.getBoundingClientRect();
        return {
            x: evt.clientX - rect.left,
            y: evt.clientY - rect.top
        };
    }


    function extend_barplot_canvas_mouse_move(tcanvas, mousePos) {

        //转换成 genome position
        //var label_height = -()
        var m_mx = mousePos.x;
        var m_my = mousePos.y;

        var pos_x = xScale.invert(m_mx);
        var barwidth = xScale(2) - xScale(1);
        pos_x = parseInt(pos_x) - 1;
        var tooltip_top = $("#id_bar_canvas").css("top");
        tooltip_top = parseFloat(tooltip_top) - aligment_track_height * 5;

        var tooltip_top_line = tooltip_top - tooltip_top_line_height;
        var tooltip_left = m_mx + padding.left;

        if (pos_x > 0) {

            if (barwidth > 1) {


                if (typeof dataset_tip[pos_x] === undefined || dataset_tip[pos_x] == null) {
                    $("#id_bar_canvas_tooltip").html("");
                    $("#id_bar_canvas_tooltip").css("display", "none");
                    $("#id_bar_canvas_tooltip_line").css("display", "none");
                } else {
                    var text = "This position mutate " + dataset_tip[pos_x] + " from root node!";
                    var text_width = context.measureText(text).width + 30;

                    $("#id_bar_canvas_tooltip").css("position", "relative").css("left", tooltip_left + "px").css("top", tooltip_top + "px")
                        .css("width", text_width + "px").css("font-size", g_font_size + "px")
                        .css("border", "1px solid #cccccc")
                        .css("height", bar_tooltip_height + "px").css("z-index", "100");

                    $("#id_bar_canvas_tooltip_line").css("position", "relative").css("left", tooltip_left + "px").css("top", tooltip_top_line + "px")
                        .css("width", "1px")
                        .css("border", "1px dashed #cccccc")
                        .css("height", tooltip_top_line_height + "px").css("z-index", "101");

                    $("#id_bar_canvas_tooltip").css("display", "block");
                    $("#id_bar_canvas_tooltip_line").css("display", "block");

                    $("#id_bar_canvas_tooltip").html(text);
                }
            }


        }
    }


    function absolutePosition(obj) {
        var c = [0, 0];
        if (obj.offsetParent) {
            var o2 = obj;
            do {
                var b = parseInt(o2.style.borderLeftWidth);
                c[0] += o2.offsetLeft + (isNaN(b) ? 0 : b);
                b = parseInt(o2.style.borderTopWidth);
                c[1] += o2.offsetTop + (isNaN(b) ? 0 : b);
            } while (o2 = o2.offsetParent);
        }
        return c;
    }


    function get_page_left_top() {
        var pagepos = [0, 0];

        if (document.compatMode == "BackCompat") {
            pagepos[0] = document.body.scrollLeft;
            pagepos[1] = document.body.scrollTop;
        } else { //document.compatMode == \"CSS1Compat\"
            pagepos[0] = document.documentElement.scrollLeft == 0 ? document.body.scrollLeft : document.documentElement.scrollLeft;
            pagepos[1] = document.documentElement.scrollTop == 0 ? document.body.scrollTop : document.documentElement.scrollTop;
        }

        return pagepos;

    }


    function drawNecleotideAlignmentPanelTrack() {
        is_draw_nn = true;

        var leftbp = xScale.domain()[0];
        var rightbp = xScale.domain()[1];
        var rangeleft = xBrush(leftbp) + padding.left;
        var rangeright = xBrush(rightbp) + padding.left;

        var drawwidth = rangeright - rangeleft;

        drawPixels = X_WIDTH;
        var startPosOfWindow = leftbp - 1; // 1-based to 0-based
        //每个像素可以绘制核苷酸的个数
        if (is_draw_nn) {
            firstSequence = alignmentJson[0].seq.substring(leftbp - 1, rightbp - 1);

            singlePixel_nn = firstSequence.length / drawPixels;


            if (lastStoredGenomeIndex_nn.length == 0) {
                for (var pixelIndex = 0; pixelIndex < drawPixels - 1; pixelIndex++) {
                    var nucleotideIndex = parseInt(singlePixel_nn * (pixelIndex + 0.5)); //绘制核苷酸的索引
                    lastStoredGenomeIndex_nn.push(nucleotideIndex + startPosOfWindow);
                }

            }
            drawAlignmentView1("track4_group", "track4", leftbp, rightbp, drawwidth, alignmentJson, 0, alignmentChart1, alignmentContext1);

            drawAlignmentView1("track4_group", "track4", leftbp, rightbp, drawwidth, alignmentJson1, 1, alignmentChart2, alignmentContext2);
            drawAlignmentView1("track4_group", "track4", leftbp, rightbp, drawwidth, alignmentJson2, 2, alignmentChart3, alignmentContext3);
            drawAlignmentView1("track4_group", "track4", leftbp, rightbp, drawwidth, alignmentJson3, 3, alignmentChart4, alignmentContext4);
            drawAlignmentView1("track4_group", "track4", leftbp, rightbp, drawwidth, alignmentJson4, 4, alignmentChart5, alignmentContext5);
            drawAlignmentView1("track4_group", "track4", leftbp, rightbp, drawwidth, alignmentJson5, 5, alignmentChart6, alignmentContext6);

            firstSequence = null;
        }

    }


    function drawAminoacidAlignmentPanelTrack() {
        is_draw_nn = false;


        var leftbp = xScale.domain()[0];
        var rightbp = xScale.domain()[1];
        var rangeleft = xBrush(leftbp) + padding.left;
        var rangeright = xBrush(rightbp) + padding.left;


        var drawwidth = rangeright - rangeleft;
        drawPixels = X_WIDTH;
        var startPosOfWindow = leftbp - 1; // 1-based to 0-based


        var aa_left_index = 0;
        var aa_right_index = 0;
        var pstartPos = aa_alignmentJson[0].startPos;
        aa_left_index = (leftbp - pstartPos + 1) > 0 ? (leftbp - pstartPos + 1) : 0;
        aa_right_index = (rightbp - pstartPos + 1) > 0 ? (rightbp - pstartPos + 1) : 0;


        var fenzi_aa_left = aa_left_index / 3;
        var yushu_aa_left = aa_left_index % 3;
        if (yushu_aa_left == 0) {
            aa_left_index = fenzi_aa_left - 1;
        } else {
            aa_left_index = fenzi_aa_left;
        }

        fenzi_aa_left = aa_right_index / 3;
        yushu_aa_left = aa_right_index % 3;
        if (yushu_aa_left == 0) {
            aa_right_index = fenzi_aa_left - 1 + 1;
        } else {
            aa_right_index = fenzi_aa_left + 1;
        }

		var k= parseInt(aa_left_index);
		if(k> 7 ){
			k -= 7;
		}
        var firstSequence_aa = aa_alignmentJson[0].seq.substring(k, aa_right_index);
       // var firstSequence_aa = aa_alignmentJson[0].seq.substring(aa_left_index, aa_right_index);
        singlePixel_aa = firstSequence_aa.length / drawPixels;


        if (lastStoredGenomeIndex_aa.length == 0) {
            for (var pixelIndex = 0; pixelIndex < drawPixels - 1; pixelIndex++) {
                var nucleotideIndex = parseInt(singlePixel_aa * (pixelIndex + 0.5)); //绘制核苷酸的索引
                lastStoredGenomeIndex_aa.push(nucleotideIndex + startPosOfWindow);
            }
        }

        drawAlignmentView_aa("track4_group", "track4", leftbp, rightbp, drawwidth, aa_alignmentJson, 0, alignmentChart1, alignmentContext1);
        drawAlignmentView_aa("track4_group", "track4", leftbp, rightbp, drawwidth, aa_alignmentJson1, 1, alignmentChart2, alignmentContext2);
        drawAlignmentView_aa("track4_group", "track4", leftbp, rightbp, drawwidth, aa_alignmentJson2, 2, alignmentChart3, alignmentContext3);
        drawAlignmentView_aa("track4_group", "track4", leftbp, rightbp, drawwidth, aa_alignmentJson3, 3, alignmentChart4, alignmentContext4);
        drawAlignmentView_aa("track4_group", "track4", leftbp, rightbp, drawwidth, aa_alignmentJson4, 4, alignmentChart5, alignmentContext5);
        drawAlignmentView_aa("track4_group", "track4", leftbp, rightbp, drawwidth, aa_alignmentJson5, 5, alignmentChart6, alignmentContext6);

        firstSequence_aa = null;
    }


    //重新设置基因组位置区域

    function _setBrushRange(g_start, g_end) {

        //重新设置基因组位置区域
        xScale.domain([g_start, g_end]);
        let s = xScale.domain()
        //重新计算range
        let d = s.map(item => {
            return xBrush(item)
        })

        //调用事件
        brushBox.select('.brush').call(brush.move, d);
    }

    /**
     * 当进化树点击某个节点后，会结算新的变异率，需要刷新 track 3
     *
     */
    this.refreshMutationRateBar = function (redata) {
        if (!redata) return

        dataset = [];
        dataset_tip = [];
        for (let i in redata) {
            // dataset[i - 1] = redata[i].rate;
            dataset.push({
                freq: redata[i],
                position: i,
            });
            //dataset[i-1] = redata[i];
            //dataset[i-1].pos = i;
            //dataset_tip[i - 1] = redata[i].nodeNum;
        }
        drawCustomBarPlot(1, TOTALLEN);
    }

    /**
     * 当鼠标悬浮某个bar，会计算此处变异率
     * 计算结束根据结果绘tooltip图
     *
     * @param data
     */
    this.tooltipShow = function (result) {
        if (!mychart) {
            return
        }
        mut_ = result.mut
        result = result.freq
        let intext = html_toltip;
        let textlis = intext.split(')')

        //氨基酸突变
        let mutaa = '';
        mut_.derivedStates.forEach(d => {
            if (!(d.aa === mut_.ancestralState.aa)) {
                mutaa += d.aa + '/'
            }
        })
        mutaa = mutaa.split('/')[0]
        // if (mutaa !== '') { mutaa = ':' + mutaa }

        //核苷酸突变
        let mutnn = '';
        mut_.derivedStates.forEach(d => mutnn += d.nucl + ', ')
        //去掉mutnn最后的逗号
        intext = textlis[0] + mutnn.substr(0, mutnn.length - 2) + ')' + textlis[1]
        let genename = mut_.geneName
        if (String(genename).indexOf("_") != -1) {
            genename = genename.split('_')[1]
        }
        let inxt = intext + `${cgb.translator.str("ami_mut", genename, mut_.ancestralState.aa, mut_.aaPosInCDS, mutaa)}`;
        let data = [];
        let data_tim = [];
        result.forEach(d => {
            data_tim.push(d.date);
            data.push(d.value);
        })
        if (data.length !== 0) {
            tooltip.style("display", "block");
            option = {
                grid: {
                    x: 60,
                    y: 50,
                    x2: 30,
                    y2: 40,
                    show: true
                },
                xAxis: {
                    name: "Month/Year",
                    nameLocation: "middle",
                    nameTextStyle: {
                        fontWeight: "bold",
                        fontSize: 12,
                        padding: 7,
                    },
                    type: 'category',
                    position: 'bottom',
                    data: data_tim,
                    axisLabel: {
                        interval: function (index, value) {
                            let date = new Date(value);
                            return date.getDate() === 1
                        },
                        formatter: function (value, index) {
                            let date = new Date(value)
                            let month = (date.getMonth() + 1)
                            month = month < 10 ? "0" + month : month
                            let year = date.getFullYear().toString().slice(0, 2)
                            return month + "/" + year
                        },
                        textStyle: {fontSize: 9},
                        align: 'center',
                        show: true
                    },
                    axisTick: {
                        length: 8,
                        show: true
                    }
                },
                yAxis: {
                    name: "Frequency",
                    nameLocation: "middle",
                    nameTextStyle: {
                        fontWeight: "bold",
                        align: "center",
                        fontSize: 12,
                        padding: 25,
                    },

                    axisLabel: {
                        interval: 0,
                        textStyle: {fontSize: 10},
                        alig: 'center',
                        textStyle: {fontSize: 9},
                    }
                },
                series: [{
                    data: data,
                    xAxisIndex: 0,
                    type: 'line',
                    areaStyle: {}
                }],
                graphic: [{
                    type: 'group',
                    children: [

                        {
                            type: "text",
                            // left:"left",
                            top: 0,
                            style: {
                                text: inxt,
                                textAlign: "center",
                                fill: "#333",
                                fontSize: 13,
                                fontWeight: 700
                            }
                        }
                    ]
                }]
            };

            mychart.hideLoading();
            $('#txtbox').html(sub_info)
            mychart.clear()
            if (mousein) {
                mychart.setOption(option);
            } else {
                tooltip.style("display", "none");
            }
        }
    }

    /**
     * 简版tooltip
     * 鼠标悬浮在allele freq track上的时候显示
     *
     * @param data
     */

    function briefTooltipShow(toppx, leftpx, posi) {
        // let result;
        new Promise((resolve) => {
            dataset.find((obj) => {
                if (obj.position == Number(posi)) {
                    resolve(obj)
                }
            })
        })
            .then((result) => {
				var curpos = parseInt(result.position)+1
                let hetml = `
            <div style="padding:5px">
            <!-- 
            <strong>Ancestral state :</strong>&nbsp;${result.ancestralState}</br>
            <strong>Derived states :</strong>&nbsp;${result.derivedStates}</br>  
            -->
            <strong>Frequency :</strong>&nbsp;${result.freq}</br>
            <strong>Position :</strong>&nbsp;${curpos} </br> 
            </br>
            &nbsp;&nbsp;Please download Desktop version to see the in-</br>
            formation of amino acid, freq trajectory and the </br>
            first mutation discovers.
            </div>
            `
                brief_tooltip.interrupt().style("left", leftpx + "px").style("display", "block")
                    .style("position", "fixed")  // add by yangxiao
                    .style("top", toppx + "px").html(hetml).style("border", "1px solid #000")
                    .style("font-size", "12px").style("background-color", "rgb(255,255,225)")
                    .style("width", "280px").style("line-height", "1.2").style("word-break", "break-all").style('height', '');
            })

    }

    /**
     * tooltip加载中
     *
     * @param
     */
    this.tooltipOnloading = function () {
        let linepic = document.getElementById('linepic')
        if (linepic == null) {
            return
        }
        echarts.dispose(linepic)
        mychart = echarts.init(linepic);
        mychart.showLoading({
            text: 'loading...',
            color: '#c23531',
            textColor: '#000',
            maskColor: 'rgba(255, 255, 255, 0.2)',
            zlevel: 0,
        });

    }
    /**
     * 设置刷子刷取范围
     * @param start 0 ~ 29903

     */
    this.setBrushRange = function (start, end) {
        // log(`setBrushRange start:${start} end:${end}`)
        var g_start = start;
        var g_end = end;

        _setBrushRange(g_start, g_end);
    }

    /**
     *  设置刷取监听器
     * @param func
     */
    this.setOnBrushListener = function (func) {
        brushListener = func
        return this
    }

    /**
     * AlleleFreq 点击监听器
     * @param func
     * @returns {GenomeBrowser}
     */
    this.setOnAlleleFreqClickListener = function (func) {
        freqClickListener = func
        return this
    }

    /**
     * AlleleFreq 鼠标浮动监听
     * @param func
     * @returns {GenomeBrowser}
     */
    this.setOnMouseFloatToAlleleFreqListener = function (func) {
        mouseFloatToAlleleFreqListener = func
        return this
    }


    /**
     * 当窗口大小有变化时，需要重新获取容器大小，重画所有的
     */
    this.resize = function () {
        // TODO

        container_width = +$(containerSelector).width();

        var container_height = +$(containerSelector).height()
        let s = xScale.domain();

        WIDTH = container_width - padding.left - padding.right;
        //实际X轴绘图宽度
        X_WIDTH = WIDTH - padding.right_x;
        d3.select(containerSelector).attr("width", WIDTH + padding.left);

        //背景区块更新宽度
        refreshBgWidth();


        svgContainer.attr('width', WIDTH + padding.left)
        xScale.range([0, X_WIDTH]).domain([1, TOTALLEN]);

        xAxis.scale(xScale);
        barAxis = d3.axisBottom(xScale);

        refreshCanvasWidth();
        draw();
        let s_left = s[0];
        let s_right = s[1];
        // trackBackground()

        if (s_left != 1 || s_right != TOTALLEN) {
            _setBrushRange(s[0], s[1]);
        }
        setRectHeight()
    }

    /**
     * 点击按钮快速移动刷子
     * @param action
     */
    this.moveBrush = function (action) {
        // action in [toLeft、bigStepLeft、smallStepLeft、smallStepRight、bigStepRight、toRight]
        let range = xScale.domain()
        const left = range[0]
        const right = range[1]
        const brushSizelen = range[1] - range[0]
        let le, ri;

        switch (action) {
            case "toLeft":
                le = Math.max(left - brushSizelen * 0.95, 1)
                ri = Math.min(le + brushSizelen, TOTALLEN)
                break
            case "bigStepLeft":
                le = Math.max(left - brushSizelen * 0.5, 1)
                ri = Math.min(le + brushSizelen, TOTALLEN)
                break
            case "smallStepLeft":
                le = Math.max(left - brushSizelen * 0.2, 1)
                ri = Math.min(le + brushSizelen, TOTALLEN)
                break
            case "smallStepRight":
                ri = Math.min(right + brushSizelen * 0.2, TOTALLEN)
                le = Math.max(ri - brushSizelen, 1)
                break
            case "bigStepRight":
                ri = Math.min(right + brushSizelen * 0.5, TOTALLEN);
                le = Math.max(ri - brushSizelen, 1);
                break
            case "toRight":
                ri = Math.min(right + brushSizelen * 0.95, TOTALLEN)
                le = Math.max(ri - brushSizelen, 1)
                break
            default:
                break
        }
        range = [le, ri]
        this.setBrushRange(...range)
    }

    /**
     * 用户上传的自定义 Element
     * @param content
     */
    this.setUserUploadElement = function (content) {
        //var content ="Name6\t100\t400\nName8\t10000\t15000\n";
        var ele_data = d3.dsvFormat("\t").parseRows(content);
        data_track2 = [];
        if (ele_data != null) {
            //element
            for (var i = 0; i < ele_data.length; i++) {
                var ele_array = ele_data[i];
                var name = ele_array[0];
                var startpos = ele_array[1];
                var endpos = ele_array[2];

                var json_data = {"name": name, "startPos": startpos, "endPos": endpos};
                data_track2.push(json_data);

            }

            var leftbp = xScale.domain()[0];
            var rightbp = xScale.domain()[1];
            drawElementTrack1(leftbp, rightbp);
        }


    }

    /**
     * 设置序列相似度颜色
     * @param name
     * @param color
     */
    this.setSeqIdentityColor = function (name, color) {

        var layer_groupss = group.select('#trackseqsimilarity_group');
        var layer_data = layer_groupss.select('.seqsimilarity_data ');
        var layer_legend = layer_groupss.select('.seqsimilarity_legend ');
        layer_data.select('.' + name).selectAll('path').attr("stroke", color);

        layer_legend.select('.legend_text_' + name).attr("fill", color);
        layer_legend.select('.legend_rect_' + name).attr("fill", color);


    }

    // 显示核苷酸
    this.showNecleotide = function () {
        drawNecleotideAlignmentPanelTrack();
    }

    // 显示氨基酸
    this.showAminoacid = function () {
        drawAminoacidAlignmentPanelTrack();
    }

    //文字加上显示uptating
    this.textupdating = function () {
        $('div#id_background_highlight').css({
            'background-color': '#cccccc',
            'opacity': "0.6",
            "display": "",
            "height": track_allele_freq_height + "px",
            "top": _track_top + "px"
        });
        $('div#id_background_highlight').html(`<img style="margin-left:50%;margin-top:16px" src="assets/images/spinner.gif">`)
    }
    //计算结束恢复
    this.normaltext = function () {
        $('div#id_background_highlight>img').remove()
        $('div#id_background_highlight').css({
            'opacity': "1",
            "display": "none",
        });
    }

    function refreshCanvasWidth() {
        alignmentChart1.attr("width", WIDTH + padding.left);
        alignmentChart2.attr("width", WIDTH + padding.left);
        alignmentChart3.attr("width", WIDTH + padding.left);
        alignmentChart4.attr("width", WIDTH + padding.left);
        alignmentChart5.attr("width", WIDTH + padding.left);
        alignmentChart6.attr("width", WIDTH + padding.left);

        for (var i = 0; i <= primer_index_max; i++) {
            var primerchart = $("#primer_set_" + i)[0];
            primerchart.width = WIDTH + padding.left;
        }
        primerchart = $("#primer_set_reseq")[0];
        primerchart.width = WIDTH + padding.left;
        chart.attr("width", WIDTH + padding.left);
    }

    function refreshBgWidth() {
        $('#id_background_keydomain')[0].style.width = WIDTH + padding.left + 'px';
        $('#id_background_snpidentity')[0].style.width = WIDTH + padding.left + 'px';
        $('#id_background_primerset')[0].style.width = WIDTH + padding.left + 'px';
        $('#id_background_highlight')[0].style.width = WIDTH + padding.left + 'px';
    }

    //设置selection的宽度
    function setRectHeight() {
        $('.selection').attr('y', '-17')
        $('.selection').attr('height', '38')
    }

    // The following code was added by Yang.xiao to refresh allele freq

    function mutFreqLoading() {
    }

    function bindEvents() {
        cgb.event.on(c.EB_GENOME_MUT_FREQ_LOADING, mutFreqLoading)
        cgb.event.on(c.EB_GENOME_MUT_FREQ_LOADED, instance.refreshMutationRateBar)
    }

    bindEvents()
}

