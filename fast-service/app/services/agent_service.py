"""ReAct Agent 服务"""
from langgraph.prebuilt import create_react_agent
from app.config import llm
from app.tools import all_tools
from app.prompts import AGENT_SYSTEM_PROMPT

# 创建 ReAct Agent
agent = create_react_agent(llm, all_tools, prompt=AGENT_SYSTEM_PROMPT)


def run_agent(message: str) -> tuple[str, list[str]]:
    """运行 Agent，返回 (最终回答, 使用的工具名列表)"""
    result = agent.invoke({"messages": [("user", message)]})
    tools_used: list[str] = []
    for msg in result["messages"]:
        if hasattr(msg, "tool_calls") and msg.tool_calls:
            for tc in msg.tool_calls:
                name = tc.get("name", tc.get("type", ""))
                if name and name not in tools_used:
                    tools_used.append(name)
    answer = result["messages"][-1].content if result["messages"] else ""
    return answer, tools_used
