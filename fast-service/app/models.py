"""Pydantic 请求/响应模型"""
from pydantic import BaseModel


class ChatRequest(BaseModel):
    message: str


class ChatResponse(BaseModel):
    reply: str


class TranslateRequest(BaseModel):
    text: str
    target_lang: str = "英文"


class TranslateResponse(BaseModel):
    original: str
    translated: str
    target_lang: str


class KeywordsRequest(BaseModel):
    text: str
    top_n: int = 5


class KeywordsResponse(BaseModel):
    keywords: list[str]


class SummaryRequest(BaseModel):
    text: str
    max_words: int = 100


class SummaryResponse(BaseModel):
    summary: str


class SensitiveRequest(BaseModel):
    text: str


class SensitiveResponse(BaseModel):
    has_sensitive: bool
    words: list[str]
    filtered: str


class AgentRequest(BaseModel):
    message: str


class AgentResponse(BaseModel):
    answer: str
    tools_used: list[str]
