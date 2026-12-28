const env = {
    dev: {
        log_level: "TRACE",                             //
        static_file_host: "mock-data",                  //
        xDensity: 15,                                    //
        yDensity: 15,                                    //
        sensitiveMode: false,                           // 敏感模式下会隐藏部分功能入口，敏感项 .sensitive-obj
        desktopDownloadUrl: "http://www.egps-software.net/egpscloud/eGPS_Desktop.html",
    },
    prod: {
        log_level: "INFO",
        static_file_host: "https://ngdc.cncb.ac.cn/ncov/apis/data-latest",
        xDensity: 26,
        yDensity: 26,
        sensitiveMode: false,
        desktopDownloadUrl: "http://www.egps-software.net/egpscloud/eGPS_Desktop.html",
    }
}['dev']