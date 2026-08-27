"""敏感词检测——内置词库"""

SENSITIVE_WORDS = [
    "赌博", "色情", "毒品", "暴力", "恐怖", "诈骗",
    "枪支", "弹药", "爆炸物", "反动", "邪教",
    "传销", "走私", "贩毒", "洗钱", "行贿", "受贿",
    "卖淫", "嫖娼", "吸毒",
    "fuck", "shit", "bitch", "damn",
]


def detect_sensitive(text: str) -> tuple[bool, list[str], str]:
    """检测敏感词，返回 (是否含敏感词, 命中词列表, 过滤后文本)"""
    found = []
    filtered = text
    for word in SENSITIVE_WORDS:
        if word.lower() in text.lower():
            found.append(word)
            filtered = filtered.replace(word, "*" * len(word))
    return len(found) > 0, found, filtered
