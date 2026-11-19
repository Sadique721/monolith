import json
import sys

sys.stdout.reconfigure(encoding='utf-8')
path = r'C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain\ddf1664a-6a7c-4ab7-b4f9-8a685e68becc\.system_generated\logs\transcript.jsonl'

lines = []
with open(path, 'r', encoding='utf-8') as f:
    for line in f:
        lines.append(json.loads(line))

print(f"Total lines in transcript: {len(lines)}")
for item in lines:
    if item.get('type') == 'USER_INPUT':
        idx = item.get('step_index')
        ts = item.get('created_at')
        content = item.get('content', '')
        # extract text inside USER_REQUEST
        if '<USER_REQUEST>' in content:
            req = content.split('<USER_REQUEST>')[1].split('</USER_REQUEST>')[0].strip()
        else:
            req = content[:200]
        print(f"\n[STEP {idx}] @ {ts}\nUSER: {req}")

# Inspect the last 40 items in detail
print("\n--- LAST 40 TRANSCRIPT STEPS ---")
for item in lines[-40:]:
    idx = item.get('step_index')
    stype = item.get('type')
    source = item.get('source')
    content = item.get('content', '')
    thinking = item.get('thinking', '')
    tool_calls = item.get('tool_calls', [])
    print(f"\n[STEP {idx}] source={source}, type={stype}")
    if tool_calls:
        for tc in tool_calls:
            print(f"  Tool Call: {tc.get('name')} -> args: {tc.get('args')}")
    if content:
        print(f"  Content: {content[:200]}...")
    if thinking:
        print(f"  Thinking: {thinking[:200]}...")

