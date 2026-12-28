"""
Usage: python i18n_excel_helper.py --help
"""
import datetime
from collections import Counter
import time

import pandas
import click
import os

language_name_mapping = (
    ("strings", "缺省值", "utf-8"),
    # ("strings_de", "德语", "utf-8"),
    ("strings_en", "英语", "utf-8"),
    # ("strings_es", "西班牙语", "utf-8"),
    ("strings_fr", "法语", "utf-8"),
    # ("strings_it", "意大利语", "utf-8"),
    ("strings_jp", "日语", "utf-8"),
    # ("strings_pt", "葡萄牙语", "utf-8"),
    # ("strings_ru", "俄语", "utf-8"),
    ("strings_ma", "匈牙利语", "utf-8"),
    ("strings_zh", "中文", "utf-8"),
)


def properties2excel(properties_dir):
    languages = {}
    for (language_name, _, encoding) in language_name_mapping:
        print(language_name)
        terms = {}
        with open(os.path.join(properties_dir, language_name + ".properties"), encoding=encoding) as file:
            for line in file:
                line = line.strip()
                if not len(line) or line.startswith("#"):
                    continue

                kv = line.split("=", 1)
                terms[kv[0]] = kv[1]

        stat = list(filter(lambda x: x[1] > 1, Counter(terms.keys()).items()))
        if len(stat):
            raise Exception(f"该文件中存在重复词条，请检查，{stat}")
        languages[language_name] = terms

    en_cn_mapping = {it[0]: it[1] for it in language_name_mapping}
    language_names = list(languages.keys())

    all_terms = []
    for terms in languages.values():
        all_terms.extend(terms.keys())

    all_terms = sorted(set(all_terms))

    output_data = []
    for term in all_terms:
        it = []
        for language_name in language_names:
            it.append(languages[language_name].get(term, ""))
        output_data.append(it)

    df = pandas.DataFrame(data=output_data, index=all_terms,
                          columns=list(map(lambda x: en_cn_mapping[x], language_names)))
    df.to_excel("cgb_i18n.xlsx")


def excel2properties(excel_path):
    ts = datetime.datetime.now().strftime("%Y%m%d%H%M%S")
    dir_name = f"cgb_i18n_{ts}/"
    os.mkdir(dir_name)
    cn_en_mapping = {it[1]: it[0] for it in language_name_mapping}
    encoding_mapping = {it[1]: it[2] for it in language_name_mapping}
    df = pandas.read_excel(excel_path, sheet_name=0, index_col=0, header=0,
                           converters={k: str for k in cn_en_mapping.keys()})
    df = df.fillna("")
    for language_cn_name in cn_en_mapping.keys():
        series = df[language_cn_name]
        output_to = os.path.join(dir_name, cn_en_mapping[language_cn_name] + ".properties")
        print(output_to)
        with open(output_to, "w", encoding=encoding_mapping[language_cn_name]) as file:
            for key, value in series.items():
                key = key.strip()
                value = value.strip()
                if language_cn_name != "缺省值" and (not key or not value):
                    continue
                file.write(f"{key}={value}\n")


#excel2properties(r"G:\e\projects\cgb\code\Coronavirus-genome-browser\coronavirus.genome.browser.web.2.0\scripts\cgb_i18n.xlsx")
excel2properties(r"E:\eclipse_workspace\workspace\Coronavirus-genome-browser\coronavirus.genome.browser.web.2.0\scripts\cgb_i18n.xlsx")


# properties2excel(
#     r"E:\projects\cgb\code\Coronavirus-genome-browser\coronavirus.genome.browser.web.2.0\src\main\resources\static\assets\i18n")
