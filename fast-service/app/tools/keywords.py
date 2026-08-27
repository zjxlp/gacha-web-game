"""关键词提取工具"""
import re
from langchain_core.prompts import ChatPromptTemplate
from langchain_core.tools import tool
from app.config import llm
from app.prompts import KEYWORDS_TEMPLATE

_prompt = ChatPromptTemplate.from_template(KEYWORDS_TEMPLATE)
_chain = _prompt | llm


@tool
def extract_keywords(text: str, top_n: int = 5) -> str:
    """从文本中提取关键词。参数：text-文本内容，top_n-提取关键词数量"""
    resp = _chain.invoke({"top_n": top_n, "text": text})
    raw = resp.content.strip()
    keywords = [k.strip() for k in re.split(r"[，,、\n]", raw) if k.strip()]
    return ", ".join(keywords[:top_n])
