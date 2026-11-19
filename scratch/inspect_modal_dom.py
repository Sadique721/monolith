import asyncio
import json
import websockets
import urllib.request

async def run():
    pages = json.loads(urllib.request.urlopen("http://localhost:9223/json").read().decode())
    active_page = [p for p in pages if p.get("type") == "page" and json.loads(p.get("description", "{}")).get("visible", False)][0]
    ws_url = active_page["webSocketDebuggerUrl"]
    
    async with websockets.connect(ws_url) as ws:
        cmd = {
            "id": 1,
            "method": "Runtime.evaluate",
            "params": {
                "expression": """
                (function() {
                    const backdrop = document.querySelector('.modal-backdrop');
                    const content = document.querySelector('.modal-content');
                    function getMatchingRules(element) {
                        const matched = [];
                        for (const sheet of document.styleSheets) {
                            try {
                                for (const rule of sheet.cssRules) {
                                    if (rule instanceof CSSMediaRule) {
                                        for (const subRule of rule.cssRules) {
                                            if (subRule.selectorText && element.matches(subRule.selectorText)) {
                                                matched.push({ media: rule.conditionText, selector: subRule.selectorText, css: subRule.cssText });
                                            }
                                        }
                                    } else if (rule.selectorText && element.matches(rule.selectorText)) {
                                        matched.push({ selector: rule.selectorText, css: rule.cssText });
                                    }
                                }
                            } catch(e) {}
                        }
                        return matched;
                    }
                    return {
                        backdropRules: getMatchingRules(backdrop),
                        contentRules: getMatchingRules(content)
                    };
                })()
                """,
                "returnByValue": True
            }
        }
        await ws.send(json.dumps(cmd))
        print("Matching Rules:", json.dumps(json.loads(await ws.recv()), indent=2))

asyncio.run(run())
