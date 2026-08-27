"""LangChain 自定义工具集合"""
from app.tools.translate import translate_text
from app.tools.keywords import extract_keywords
from app.tools.summarize import summarize_text
from app.tools.sensitive import check_sensitive_words
from app.tools.search_kb import search_game_kb

all_tools = [translate_text, extract_keywords, summarize_text, check_sensitive_words, search_game_kb]
