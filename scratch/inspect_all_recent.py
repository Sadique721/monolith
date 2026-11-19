import os
import json
import sys

sys.stdout.reconfigure(encoding='utf-8')
brain = r'C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain'
convs = ['ddf1664a-6a7c-4ab7-b4f9-8a685e68becc', '6cf0ecc1-42c4-4d14-b9c3-6593e0b88b98', '6c409ae6-ad1a-4fe2-a643-62612fb38b11']

for cid in convs:
    print(f"\n===================== CONVERSATION: {cid} =====================")
    w_path = os.path.join(brain, cid, 'walkthrough.md')
    p_path = os.path.join(brain, cid, 'implementation_plan.md')
    t_path = os.path.join(brain, cid, '.system_generated', 'logs', 'transcript.jsonl')
    
    if os.path.exists(w_path):
        print(f"--- walkthrough.md ---")
        with open(w_path, 'r', encoding='utf-8') as f:
            print(f.read())
    if os.path.exists(p_path):
        print(f"--- implementation_plan.md ---")
        with open(p_path, 'r', encoding='utf-8') as f:
            print(f.read())
            
    if os.path.exists(t_path):
        print("--- User requests ---")
        with open(t_path, 'r', encoding='utf-8') as f:
            for line in f:
                data = json.loads(line)
                if data.get('type') == 'USER_INPUT':
                    raw = data.get('content', '')
                    if '<USER_REQUEST>' in raw:
                        req = raw.split('<USER_REQUEST>')[1].split('</USER_REQUEST>')[0].strip()
                    else:
                        req = raw[:200]
                    print(f"[{data.get('step_index')}] {data.get('created_at')}:\n  {req}\n")
