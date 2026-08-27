"""摘要工具"""
from langchain_core.prompts import ChatPromptTemplate
from langchain_core.tools import tool
from app.config import llm
from app.prompts import SUMMARY_TEMPLATE

_prompt = ChatPromptTemplate.from_template(SUMMARY_TEMPLATE)
_chain = _prompt | llm


@tool
def summarize_text(text: str, max_words: int = 100) -> str:
    """总结文本内容。参数：text-文本内容，max_words-最大字数"""
    resp = _chain.invoke({"max_words": max_words, "text": text})
    return resp.content.strip()
