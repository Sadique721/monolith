import json
import sys

sys.stdout.reconfigure(encoding='utf-8')
path = r'C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain\6cf0ecc1-42c4-4d14-b9c3-6593e0b88b98\.system_generated\logs\transcript.jsonl'
lines = []
with open(path, 'r', encoding='utf-8') as f:
    for line in f:
        lines.append(json.loads(line))

print(f"Total lines in 6cf0ecc1: {len(lines)}")
for item in lines[-35:]:
    idx = item.get('step_index')
    stype = item.get('type')
    source = item.get('source')
    content = item.get('content', '')
    thinking = item.get('thinking', '')
    tool_calls = item.get('tool_calls', [])
    print(f"\n[{idx}] {source} - {stype}")
    if tool_calls:
        for tc in tool_calls:
            print(f"   TC: {tc.get('name')} | args: {tc.get('args')}")
    if content:
        print(f"   Content: {str(content)[:200]}...")
    if thinking:
        print(f"   Thinking: {str(thinking)[:200]}...")
