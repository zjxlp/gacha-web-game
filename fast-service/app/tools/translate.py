"""翻译工具"""
from langchain_core.prompts import ChatPromptTemplate
from langchain_core.tools import tool
from app.config import llm
from app.prompts import TRANSLATE_TEMPLATE

_prompt = ChatPromptTemplate.from_template(TRANSLATE_TEMPLATE)
_chain = _prompt | llm


@tool
def translate_text(text: str, target_lang: str) -> str:
    """将文本翻译成指定语言。参数：text-待翻译文本，target_lang-目标语言（如英文、日文、法文）"""
    resp = _chain.invoke({"target_lang": target_lang, "text": text})
    return resp.content.strip()
