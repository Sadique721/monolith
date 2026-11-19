import json

transcript_path = r"C:\Users\MD SADIQUE AMIN\.gemini\antigravity\brain\2a2027b2-c86a-457b-bcb3-7970ff3eda97\.system_generated\logs\transcript_full.jsonl"
output_path = r"scratch\step4_prompt.txt"

with open(transcript_path, "r", encoding="utf-8") as f:
    for line in f:
        if '"step_index":2386' in line:
            obj = json.loads(line)
            with open(output_path, "w", encoding="utf-8") as out:
                out.write(obj.get("content", ""))
            print(f"Extracted prompt length: {len(obj.get('content', ''))} characters")
            break
