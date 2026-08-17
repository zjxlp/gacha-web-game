import os
import re
from dotenv import load_dotenv
from fastapi import FastAPI
from langchain_openai import ChatOpenAI
from langchain_core.prompts import ChatPromptTemplate
from langchain_core.tools import tool
from langgraph.prebuilt import create_react_agent
from pydantic import BaseModel

load_dotenv()

app = FastAPI(title="Fast-Service", version="1.0.0")

llm = ChatOpenAI(
    model="deepseek-chat",
    api_key=os.getenv("DEEPSEEK_API_KEY"),
    base_url="https://api.deepseek.com/v1",
    temperature=0.7,
)


# ==================== 数据模型 ====================

class ChatRequest(BaseModel):
    message: str = "你好"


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


# ==================== 敏感词检测（内置词库） ====================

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


# ==================== LangChain Tools ====================

@tool
def translate_text(text: str, target_lang: str) -> str:
    """将文本翻译成指定语言。参数：text-待翻译文本，target_lang-目标语言（如英文、日文、法文）"""
    prompt = ChatPromptTemplate.from_template(
        "请将以下文本翻译成{target_lang}，只返回翻译结果：\n\n{text}"
    )
    chain = prompt | llm
    resp = chain.invoke({"target_lang": target_lang, "text": text})
    return resp.content.strip()


@tool
def extract_keywords(text: str, top_n: int = 5) -> str:
    """从文本中提取关键词。参数：text-文本内容，top_n-提取关键词数量"""
    prompt = ChatPromptTemplate.from_template(
        "从以下文本中提取{top_n}个关键词，用逗号分隔：\n\n{text}"
    )
    chain = prompt | llm
    resp = chain.invoke({"top_n": top_n, "text": text})
    return resp.content.strip()


@tool
def summarize_text(text: str, max_words: int = 100) -> str:
    """总结文本内容。参数：text-文本内容，max_words-最大字数"""
    prompt = ChatPromptTemplate.from_template(
        "请用{max_words}字以内总结以下内容：\n\n{text}"
    )
    chain = prompt | llm
    resp = chain.invoke({"max_words": max_words, "text": text})
    return resp.content.strip()


@tool
def check_sensitive_words(text: str) -> str:
    """检测文本中是否包含敏感词（赌博、色情、毒品等）。参数：text-待检测文本"""
    has, words, filtered = detect_sensitive(text)
    if has:
        return f"检测到敏感词：{', '.join(words)}。过滤后文本：{filtered}"
    return "未检测到敏感词。"


all_tools = [translate_text, extract_keywords, summarize_text, check_sensitive_words]


# ==================== LangChain Prompt 模板（供直接接口使用） ====================

translate_prompt = ChatPromptTemplate.from_template(
    "请将以下文本翻译成{target_lang}，只返回翻译结果，不要加任何解释：\n\n{text}"
)
keywords_prompt = ChatPromptTemplate.from_template(
    "从以下文本中提取{top_n}个关键词，用逗号分隔，只返回关键词，不要加序号和解释：\n\n{text}"
)
summary_prompt = ChatPromptTemplate.from_template(
    "请用{max_words}字以内总结以下内容，只返回摘要，不要加任何解释：\n\n{text}"
)

translate_chain = translate_prompt | llm
keywords_chain = keywords_prompt | llm
summary_chain = summary_prompt | llm


# ==================== Agent ====================

agent_system_prompt = (
    "你是一个智能助手，可以根据用户需求自动选择并调用以下工具：\n"
    "1. translate_text - 翻译文本\n"
    "2. extract_keywords - 提取关键词\n"
    "3. summarize_text - 总结内容\n"
    "4. check_sensitive_words - 敏感词检测\n\n"
    "请根据用户的输入，判断需要调用哪些工具，并执行相应操作。"
    "如果用户的需求需要多个工具配合，请依次调用。"
)

agent = create_react_agent(llm, all_tools, prompt=agent_system_prompt)


# ==================== 直接接口（手动调用） ====================

@app.get("/health")
def health():
    return {"status": "ok"}


@app.post("/api/chat", response_model=ChatResponse)
def chat(req: ChatRequest):
    """对话问答：发送消息，获取 AI 回复"""
    resp = llm.invoke(req.message)
    return ChatResponse(reply=resp.content)


@app.get("/api/hello")
def hello_ai():
    """快捷接口：直接给 AI 发一句你好"""
    resp = llm.invoke("你好")
    return {"reply": resp.content}


@app.post("/api/translate", response_model=TranslateResponse)
def translate(req: TranslateRequest):
    """文本翻译：将文本翻译成指定语言"""
    resp = translate_chain.invoke({
        "target_lang": req.target_lang,
        "text": req.text,
    })
    return TranslateResponse(
        original=req.text,
        translated=resp.content.strip(),
        target_lang=req.target_lang,
    )


@app.post("/api/keywords", response_model=KeywordsResponse)
def extract_keywords_api(req: KeywordsRequest):
    """关键词提取：从文本中提取指定数量的关键词"""
    resp = keywords_chain.invoke({
        "top_n": req.top_n,
        "text": req.text,
    })
    raw = resp.content.strip()
    keywords = [k.strip() for k in re.split(r"[，,、\n]", raw) if k.strip()]
    return KeywordsResponse(keywords=keywords[:req.top_n])


@app.post("/api/summary", response_model=SummaryResponse)
def summarize(req: SummaryRequest):
    """内容摘要：用指定字数总结文本"""
    resp = summary_chain.invoke({
        "max_words": req.max_words,
        "text": req.text,
    })
    return SummaryResponse(summary=resp.content.strip())


@app.post("/api/check-sensitive", response_model=SensitiveResponse)
def check_sensitive(req: SensitiveRequest):
    """敏感词检测：检测文本中是否包含敏感词"""
    has, words, filtered = detect_sensitive(req.text)
    return SensitiveResponse(
        has_sensitive=has,
        words=words,
        filtered=filtered,
    )


# ==================== Agent 接口（自动决策） ====================

@app.post("/api/agent", response_model=AgentResponse)
def agent_endpoint(req: AgentRequest):
    """Agent 智能助手：LLM 自主判断需要调用哪些工具来完成任务"""
    result = agent.invoke({"messages": [("user", req.message)]})
    # 从 messages 中提取使用的工具名
    tools_used = []
    for msg in result["messages"]:
        if hasattr(msg, "tool_calls") and msg.tool_calls:
            for tc in msg.tool_calls:
                name = tc.get("name", tc.get("type", ""))
                if name and name not in tools_used:
                    tools_used.append(name)
    # 最后一条消息是最终回复
    answer = result["messages"][-1].content if result["messages"] else ""
    return AgentResponse(answer=answer, tools_used=tools_used)
