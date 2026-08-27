"""敏感词检测工具"""
from langchain_core.tools import tool
from app.utils.sensitive_words import detect_sensitive


@tool
def check_sensitive_words(text: str) -> str:
    """检测文本中是否包含敏感词（赌博、色情、毒品等）。参数：text-待检测文本"""
    has, words, filtered = detect_sensitive(text)
    if has:
        return f"检测到敏感词：{', '.join(words)}。过滤后文本：{filtered}"
    return "未检测到敏感词。"
