"""工具调用提示词模板字符串（LangChain PromptTemplate 模板）"""

TRANSLATE_TEMPLATE = "请将以下文本翻译成{target_lang}，只返回翻译结果，不要加任何解释：\n\n{text}"

KEYWORDS_TEMPLATE = "从以下文本中提取{top_n}个关键词，用逗号分隔，只返回关键词，不要加序号和解释：\n\n{text}"

SUMMARY_TEMPLATE = "请用{max_words}字以内总结以下内容，只返回摘要，不要加任何解释：\n\n{text}"
