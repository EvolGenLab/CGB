/**
 * CGB i18n 翻译器
 *
 * @author Yang Xiao
 * @constructor
 */
function Translator() {
    'use strict';

    this.languages = {
        zh: "中文",
        en: "English",
        // de: "Deutsch",
        // es: "Español",
        // it: "Italiano",
        // pt: "Português",
        // ru: "Ру́сский язы́к",
        jp: "日本語",
        fr: "Français",
        ma: "Magyar"
    }
    this.currentLang = "en"

    /**
     * 初始化
     * @param defaultLang
     */
    this.init = function (defaultLang) {
        if (defaultLang) this.currentLang = defaultLang
        // const systemLang = $.i18n.normaliseLanguageCode()

        const selector = $("#langSelect")
        selector.html("")

        for (const lang of Object.keys(this.languages)) {
            $(`<option value="${lang}">${this.languages[lang]}</option>`).appendTo(selector)
        }

        let this_ = this
        selector.on("change", function () {
            let langName = $(this).children('option:selected').val()
            this_.switchToLang(langName)
        })

        selector.val(this.currentLang).trigger("change")
    }

    /**
     * 切换到某种语言
     * @param langName
     */
    this.switchToLang = function (langName) {
        this.currentLang = langName
        let this_ = this
        $.i18n.properties({
            name: 'strings',
            path: 'assets/i18n/',
            language: langName,
            mode: 'map',
            callback: function () {
                for (let i in $.i18n.map) {
                    let st = this_.str(i)
                    // _title_ 和 t_ 均为 title 标记
                    if (i.startsWith("_title_")) {
                        // 修改 title
                        $('[data-title-lang="' + i + '"]').attr("title", st)
                    } else if (i.startsWith("t_")) {
                        // 修改 title
                        let e = $('[data-lang="' + i + '"]')
                            .attr("data-original-title", st)
                        // if (e.attr("title")) e.attr("title", st)
                        e.attr("title", st)
                    } else {
                        // 修改文本
                        $('[data-lang="' + i + '"]').html(st)
                    }
                }

                $('[data-lang="version_ava"]').text(this_.str("version_ava", appInfo.lastVersionInServer))

                if (window.cgb) window.cgb.event.emit(c.EB_LANGUAGE_CHANGED)
            }
        })
    }

    /**
     * 根据当前语言获取对应的字符串
     * @param strID
     * @param args
     * @returns {string|string}
     */
    this.str = function (strID, ...args) {
        return $.i18n.prop(strID, ...args)
    }

    this.init(null)
}