import urllib.parse
import xml.etree.ElementTree as ET

avatars = [
    {
        "name": "Tech Founder",
        "bg": ("#3b82f6", "#1d4ed8"),
        "elements": """
          <!-- Shoulders / Tech Hoodie -->
          <path d="M25,120 C25,85 42,76 60,76 C78,76 95,85 95,120 Z" fill="#1e293b"/>
          <path d="M52,80 L60,94 L68,80 Z" fill="#3b82f6"/>
          <!-- Neck -->
          <rect x="52" y="65" width="16" height="15" rx="4" fill="#fcd34d"/>
          <!-- Head / Face -->
          <ellipse cx="60" cy="50" rx="20" ry="24" fill="#fde68a"/>
          <!-- Modern Styled Fade Hair -->
          <path d="M38,44 C37,28 48,22 60,22 C72,22 83,28 82,44 C76,34 68,32 60,32 C52,32 44,34 38,44 Z" fill="#1f2937"/>
          <path d="M38,36 C38,48 40,54 40,54 L44,48 Z" fill="#1f2937"/>
          <path d="M82,36 C82,48 80,54 80,54 L76,48 Z" fill="#1f2937"/>
          <!-- Ears -->
          <circle cx="39" cy="52" r="5" fill="#fcd34d"/>
          <circle cx="81" cy="52" r="5" fill="#fcd34d"/>
          <!-- Modern Black Glasses -->
          <rect x="44" y="44" width="13" height="10" rx="3" fill="none" stroke="#0f172a" stroke-width="2.5"/>
          <rect x="63" y="44" width="13" height="10" rx="3" fill="none" stroke="#0f172a" stroke-width="2.5"/>
          <line x1="57" y1="48" x2="63" y2="48" stroke="#0f172a" stroke-width="2.5"/>
          <!-- Eyes -->
          <circle cx="50.5" cy="49" r="2.2" fill="#0f172a"/>
          <circle cx="69.5" cy="49" r="2.2" fill="#0f172a"/>
          <circle cx="51.5" cy="48" r="0.8" fill="#ffffff"/>
          <circle cx="70.5" cy="48" r="0.8" fill="#ffffff"/>
          <!-- Smile -->
          <path d="M53,61 Q60,68 67,61" fill="none" stroke="#b45309" stroke-width="2" stroke-linecap="round"/>
        """
    },
    {
        "name": "CEO Executive",
        "bg": ("#ec4899", "#8b5cf6"),
        "elements": """
          <!-- Shoulders / Chic Blazer -->
          <path d="M22,120 C22,86 42,75 60,75 C78,75 98,86 98,120 Z" fill="#312e81"/>
          <!-- Inner Top -->
          <path d="M50,78 L60,96 L70,78 Z" fill="#ec4899"/>
          <!-- Neck -->
          <rect x="53" y="64" width="14" height="16" rx="4" fill="#fed7aa"/>
          <!-- Gold Necklace -->
          <path d="M52,74 Q60,82 68,74" fill="none" stroke="#fbbf24" stroke-width="2"/>
          <!-- Head / Face -->
          <ellipse cx="60" cy="48" rx="19" ry="23" fill="#ffedd5"/>
          <!-- Sleek Bob Hair -->
          <path d="M37,48 C36,25 46,20 60,20 C74,20 84,25 83,48 C83,62 80,68 78,68 C76,55 76,40 60,40 C44,40 44,55 42,68 C40,68 37,62 37,48 Z" fill="#18181b"/>
          <!-- Gold Hoop Earrings -->
          <circle cx="39" cy="52" r="3.5" fill="none" stroke="#fbbf24" stroke-width="1.8"/>
          <circle cx="81" cy="52" r="3.5" fill="none" stroke="#fbbf24" stroke-width="1.8"/>
          <!-- Eyes & Lashes -->
          <ellipse cx="51" cy="48" rx="2.5" ry="3" fill="#18181b"/>
          <ellipse cx="69" cy="48" rx="2.5" ry="3" fill="#18181b"/>
          <circle cx="52" cy="47" r="1" fill="#ffffff"/>
          <circle cx="70" cy="47" r="1" fill="#ffffff"/>
          <path d="M47,44 Q51,42 55,44" fill="none" stroke="#18181b" stroke-width="1.5"/>
          <path d="M65,44 Q69,42 73,44" fill="none" stroke="#18181b" stroke-width="1.5"/>
          <!-- Lipstick Smile -->
          <path d="M53,59 Q60,66 67,59" fill="#f43f5e"/>
        """
    },
    {
        "name": "Cyber Gamer",
        "bg": ("#090d16", "#1e1b4b"),
        "elements": """
          <!-- Tech Suit / Cyber Collar -->
          <path d="M22,120 C22,86 42,75 60,75 C78,75 98,86 98,120 Z" fill="#0f172a"/>
          <path d="M46,78 L60,94 L74,78 Z" fill="#06b6d4"/>
          <!-- Glowing Cyan Circuit Accents -->
          <line x1="30" y1="95" x2="48" y2="108" stroke="#00f0ff" stroke-width="2" stroke-linecap="round"/>
          <line x1="90" y1="95" x2="72" y2="108" stroke="#ff007f" stroke-width="2" stroke-linecap="round"/>
          <!-- Neck -->
          <rect x="52" y="65" width="16" height="14" rx="4" fill="#fde047"/>
          <!-- Face -->
          <ellipse cx="60" cy="49" rx="19" ry="22" fill="#fef08a"/>
          <!-- Spiky Cyber Hair -->
          <path d="M38,40 C34,22 46,16 60,18 C70,16 84,24 82,42 C74,32 66,28 60,30 C54,28 44,32 38,40 Z" fill="#00f0ff"/>
          <!-- Cyber Visor Glasses -->
          <path d="M41,43 L79,43 L76,53 L44,53 Z" fill="#ff007f" opacity="0.9"/>
          <line x1="43" y1="48" x2="77" y2="48" stroke="#ffffff" stroke-width="1.5" stroke-dasharray="3 2"/>
          <!-- Over-Ear RGB Headset -->
          <path d="M33,48 C33,26 44,20 60,20 C76,20 87,26 87,48" fill="none" stroke="#6366f1" stroke-width="5" stroke-linecap="round"/>
          <rect x="30" y="42" width="7" height="15" rx="3" fill="#00f0ff"/>
          <rect x="83" y="42" width="7" height="15" rx="3" fill="#ff007f"/>
          <!-- Boom Mic -->
          <path d="M34,55 Q42,66 52,63" fill="none" stroke="#94a3b8" stroke-width="2"/>
          <circle cx="52" cy="63" r="2.5" fill="#00f0ff"/>
          <!-- Confident Smirk -->
          <path d="M54,61 Q62,64 66,59" fill="none" stroke="#713f12" stroke-width="2" stroke-linecap="round"/>
        """
    },
    {
        "name": "Creative Artist",
        "bg": ("#f59e0b", "#d97706"),
        "elements": """
          <!-- Shoulders / Jacket -->
          <path d="M22,120 C22,86 42,75 60,75 C78,75 98,86 98,120 Z" fill="#475569"/>
          <path d="M50,80 L60,96 L70,80 Z" fill="#fbbf24"/>
          <!-- Neck -->
          <rect x="52" y="64" width="16" height="15" rx="4" fill="#fed7aa"/>
          <!-- Face -->
          <ellipse cx="60" cy="50" rx="19" ry="23" fill="#ffedd5"/>
          <!-- Stylish Mustard Beanie -->
          <path d="M36,40 C36,22 46,18 60,18 C74,18 84,22 84,40 Z" fill="#eab308"/>
          <rect x="34" y="38" width="52" height="7" rx="3" fill="#ca8a04"/>
          <!-- Round Glasses -->
          <circle cx="50" cy="49" r="7.5" fill="none" stroke="#1e293b" stroke-width="2"/>
          <circle cx="70" cy="49" r="7.5" fill="none" stroke="#1e293b" stroke-width="2"/>
          <line x1="57.5" y1="49" x2="62.5" y2="49" stroke="#1e293b" stroke-width="2"/>
          <!-- Eyes -->
          <circle cx="50" cy="49" r="2" fill="#1e293b"/>
          <circle cx="70" cy="49" r="2" fill="#1e293b"/>
          <!-- Mustache & Smile -->
          <path d="M52,60 Q60,65 68,60" fill="none" stroke="#ca8a04" stroke-width="2.2" stroke-linecap="round"/>
          <path d="M55,64 Q60,67 65,64" fill="none" stroke="#78350f" stroke-width="1.5" stroke-linecap="round"/>
        """
    },
    {
        "name": "Astronaut",
        "bg": ("#0f172a", "#0284c7"),
        "elements": """
          <!-- Space Suit Shoulders -->
          <path d="M20,120 C20,84 40,72 60,72 C80,72 100,84 100,120 Z" fill="#e2e8f0"/>
          <!-- Blue Mission Collar -->
          <path d="M42,75 L60,94 L78,75 Z" fill="#0284c7"/>
          <rect x="52" y="90" width="16" height="6" rx="2" fill="#ef4444"/>
          <!-- Outer Space Helmet Rim -->
          <circle cx="60" cy="46" r="30" fill="#f8fafc" stroke="#cbd5e1" stroke-width="3"/>
          <!-- Iridescent Gold Visor -->
          <ellipse cx="60" cy="47" rx="22" ry="18" fill="#f59e0b"/>
          <ellipse cx="60" cy="47" rx="21" ry="17" fill="#fbbf24"/>
          <!-- Visor Reflection Highlight -->
          <path d="M45,36 C52,32 68,32 75,36 C73,42 67,42 60,42 C53,42 47,42 45,36 Z" fill="#ffffff" opacity="0.8"/>
          <!-- Starry Nebula Glint in Visor -->
          <circle cx="50" cy="52" r="1.5" fill="#ffffff"/>
          <circle cx="68" cy="48" r="1.2" fill="#ffffff"/>
          <circle cx="62" cy="56" r="1" fill="#ffffff"/>
        """
    },
    {
        "name": "Royal Lion",
        "bg": ("#4a044e", "#701a75"),
        "elements": """
          <!-- Royal Cape Shoulders -->
          <path d="M22,120 C22,86 42,76 60,76 C78,76 98,86 98,120 Z" fill="#701a75"/>
          <path d="M48,80 L60,96 L72,80 Z" fill="#fbbf24"/>
          <!-- Majestic Lion Mane -->
          <circle cx="60" cy="54" r="28" fill="#d97706"/>
          <circle cx="60" cy="54" r="25" fill="#f59e0b"/>
          <!-- Lion Face -->
          <circle cx="60" cy="55" r="18" fill="#fde68a"/>
          <!-- Lion Ears -->
          <circle cx="42" cy="38" r="6" fill="#d97706"/>
          <circle cx="78" cy="38" r="6" fill="#d97706"/>
          <circle cx="42" cy="38" r="3" fill="#fde68a"/>
          <circle cx="78" cy="38" r="3" fill="#fde68a"/>
          <!-- Snout & Nose -->
          <ellipse cx="60" cy="60" rx="7" ry="5" fill="#ffffff"/>
          <polygon points="57,58 63,58 60,62" fill="#78350f"/>
          <!-- Whiskers & Mouth -->
          <path d="M57,63 Q60,65 63,63" fill="none" stroke="#78350f" stroke-width="1.5"/>
          <!-- Eyes -->
          <ellipse cx="53" cy="52" rx="2.5" ry="2" fill="#78350f"/>
          <ellipse cx="67" cy="52" rx="2.5" ry="2" fill="#78350f"/>
          <circle cx="53.5" cy="51.5" r="0.8" fill="#ffffff"/>
          <circle cx="67.5" cy="51.5" r="0.8" fill="#ffffff"/>
          <!-- 24K Gold Royal Crown with Gems -->
          <polygon points="42,32 46,20 54,27 60,16 66,27 74,20 78,32" fill="#facc15" stroke="#ca8a04" stroke-width="1.5"/>
          <circle cx="60" cy="22" r="2" fill="#ef4444"/>
          <circle cx="48" cy="24" r="1.5" fill="#3b82f6"/>
          <circle cx="72" cy="24" r="1.5" fill="#10b981"/>
        """
    },
    {
        "name": "Neon Maverick",
        "bg": ("#0f172a", "#334155"),
        "elements": """
          <!-- Black Biker Leather Jacket with Popped Collar -->
          <path d="M22,120 C22,85 40,74 60,74 C80,74 98,85 98,120 Z" fill="#0f172a"/>
          <polygon points="40,82 50,75 52,95 44,100" fill="#1e293b"/>
          <polygon points="80,82 70,75 68,95 76,100" fill="#1e293b"/>
          <!-- Neck -->
          <rect x="52" y="63" width="16" height="15" rx="4" fill="#fed7aa"/>
          <!-- Face -->
          <ellipse cx="60" cy="49" rx="19" ry="23" fill="#ffedd5"/>
          <!-- Slick Black Quiff Hair -->
          <path d="M38,40 C34,22 46,14 62,14 C76,14 84,22 82,40 C76,28 68,26 60,26 C52,26 44,30 38,40 Z" fill="#18181b"/>
          <!-- Dark Aviator Sunglasses with Neon Gradient Reflection -->
          <defs>
            <linearGradient id="av_grad" x1="0%" y1="0%" x2="100%" y2="100%">
              <stop offset="0%" stop-color="#ff007f"/>
              <stop offset="100%" stop-color="#00f0ff"/>
            </linearGradient>
          </defs>
          <path d="M42,43 Q51,41 57,45 Q55,57 44,55 Z" fill="url(#av_grad)"/>
          <path d="M78,43 Q69,41 63,45 Q65,57 76,55 Z" fill="url(#av_grad)"/>
          <line x1="56" y1="44" x2="64" y2="44" stroke="#e2e8f0" stroke-width="1.8"/>
          <!-- Confident Smirk -->
          <path d="M54,62 Q61,65 67,61" fill="none" stroke="#7c2d12" stroke-width="2" stroke-linecap="round"/>
        """
    },
    {
        "name": "Zen Mind",
        "bg": ("#065f46", "#047857"),
        "elements": """
          <!-- Pastel Linen Robe -->
          <path d="M22,120 C22,86 42,75 60,75 C78,75 98,86 98,120 Z" fill="#a7f3d0"/>
          <path d="M48,78 L60,94 L72,78 Z" fill="#047857"/>
          <!-- Neck -->
          <rect x="53" y="64" width="14" height="15" rx="4" fill="#fde68a"/>
          <!-- Face -->
          <ellipse cx="60" cy="49" rx="19" ry="23" fill="#fef08a"/>
          <!-- Hair with Top Knot / Bun -->
          <circle cx="60" cy="20" r="8" fill="#1f2937"/>
          <path d="M38,44 C36,26 48,22 60,22 C72,22 84,26 82,44 C76,34 68,32 60,32 C52,32 44,34 38,44 Z" fill="#1f2937"/>
          <!-- Peaceful Closed Eyes -->
          <path d="M47,48 Q51,52 55,48" fill="none" stroke="#713f12" stroke-width="2" stroke-linecap="round"/>
          <path d="M65,48 Q69,52 73,48" fill="none" stroke="#713f12" stroke-width="2" stroke-linecap="round"/>
          <!-- Serene Gentle Smile -->
          <path d="M54,61 Q60,65 66,61" fill="none" stroke="#713f12" stroke-width="2" stroke-linecap="round"/>
          <!-- Tiny Lotus Blossom in Bun -->
          <circle cx="60" cy="18" r="3" fill="#ec4899"/>
        """
    },
    {
        "name": "Apex Champion",
        "bg": ("#991b1b", "#dc2626"),
        "elements": """
          <!-- Athletic Suit / Cape -->
          <path d="M22,120 C22,84 42,74 60,74 C78,74 98,84 98,120 Z" fill="#1e1b4b"/>
          <path d="M48,78 L60,94 L72,78 Z" fill="#dc2626"/>
          <polygon points="60,84 63,90 69,90 64,94 66,100 60,96 54,100 56,94 51,90 57,90" fill="#facc15"/>
          <!-- Neck -->
          <rect x="52" y="63" width="16" height="15" rx="4" fill="#fcd34d"/>
          <!-- Face -->
          <ellipse cx="60" cy="49" rx="19" ry="23" fill="#fde68a"/>
          <!-- Dynamic Spiky Hair -->
          <path d="M36,38 C32,20 44,14 60,16 C74,12 86,22 84,40 C76,30 68,26 60,28 C52,26 44,30 36,38 Z" fill="#18181b"/>
          <!-- Red Champion Headband -->
          <rect x="38" y="38" width="44" height="6" rx="2" fill="#ef4444"/>
          <!-- Confident Eyes -->
          <ellipse cx="51" cy="49" rx="2.5" ry="3" fill="#18181b"/>
          <ellipse cx="69" cy="49" rx="2.5" ry="3" fill="#18181b"/>
          <circle cx="52" cy="48" r="1" fill="#ffffff"/>
          <circle cx="70" cy="48" r="1" fill="#ffffff"/>
          <!-- Confident Grin -->
          <path d="M53,60 Q60,67 67,60" fill="#ffffff" stroke="#78350f" stroke-width="1.5"/>
        """
    },
    {
        "name": "Anime Blossom",
        "bg": ("#f472b6", "#a855f7"),
        "elements": """
          <!-- Pastel Sailor Collar Top -->
          <path d="M22,120 C22,86 42,75 60,75 C78,75 98,86 98,120 Z" fill="#ffffff"/>
          <path d="M42,75 L60,98 L78,75 Z" fill="#ec4899"/>
          <circle cx="60" cy="90" r="3" fill="#facc15"/>
          <!-- Neck -->
          <rect x="54" y="64" width="12" height="15" rx="3" fill="#ffedd5"/>
          <!-- Face -->
          <ellipse cx="60" cy="49" rx="18" ry="22" fill="#fff7ed"/>
          <!-- Pastel Lavender Twin-Tails Hair -->
          <circle cx="34" cy="42" r="10" fill="#c084fc"/>
          <circle cx="86" cy="42" r="10" fill="#c084fc"/>
          <path d="M38,44 C34,22 46,18 60,18 C74,18 86,22 82,44 C76,34 68,30 60,32 C52,30 44,34 38,44 Z" fill="#c084fc"/>
          <path d="M44,32 L40,52 C46,45 52,45 52,34 Z" fill="#e9d5ff"/>
          <!-- Large Sparkly Anime Eyes -->
          <ellipse cx="50" cy="48" rx="4.5" ry="5.5" fill="#9333ea"/>
          <ellipse cx="70" cy="48" rx="4.5" ry="5.5" fill="#9333ea"/>
          <circle cx="49" cy="46" r="2" fill="#ffffff"/>
          <circle cx="69" cy="46" r="2" fill="#ffffff"/>
          <circle cx="52" cy="51" r="1" fill="#ffffff"/>
          <circle cx="72" cy="51" r="1" fill="#ffffff"/>
          <!-- Soft Pink Blush -->
          <ellipse cx="44" cy="54" rx="4" ry="2" fill="#f43f5e" opacity="0.4"/>
          <ellipse cx="76" cy="54" rx="4" ry="2" fill="#f43f5e" opacity="0.4"/>
          <!-- Cute Smile -->
          <path d="M57,58 Q60,61 63,58" fill="none" stroke="#db2777" stroke-width="1.8" stroke-linecap="round"/>
        """
    },
    {
        "name": "Cosmic Voyager",
        "bg": ("#1e1b4b", "#4338ca"),
        "elements": """
          <!-- Deep Space Exo-Armor -->
          <path d="M22,120 C22,84 42,72 60,72 C78,72 98,84 98,120 Z" fill="#18181b"/>
          <path d="M46,76 L60,94 L74,76 Z" fill="#6366f1"/>
          <!-- Neon Glowing Shoulder Bars -->
          <line x1="28" y1="90" x2="44" y2="90" stroke="#a855f7" stroke-width="3" stroke-linecap="round"/>
          <line x1="76" y1="90" x2="92" y2="90" stroke="#a855f7" stroke-width="3" stroke-linecap="round"/>
          <!-- High-Tech Helmet Shell -->
          <circle cx="60" cy="47" r="28" fill="#27272a" stroke="#6366f1" stroke-width="2.5"/>
          <!-- Glowing Purple Curved Visor -->
          <path d="M38,42 Q60,34 82,42 Q80,56 60,58 Q40,56 38,42 Z" fill="#8b5cf6" opacity="0.95"/>
          <!-- Glowing Star Constellation in Visor -->
          <line x1="48" y1="46" x2="56" y2="44" stroke="#ffffff" stroke-width="1.2"/>
          <line x1="56" y1="44" x2="68" y2="48" stroke="#ffffff" stroke-width="1.2"/>
          <circle cx="48" cy="46" r="1.8" fill="#ffffff"/>
          <circle cx="56" cy="44" r="1.8" fill="#ffffff"/>
          <circle cx="68" cy="48" r="1.8" fill="#ffffff"/>
        """
    },
    {
        "name": "Golden Panther",
        "bg": ("#0a0a0a", "#262626"),
        "elements": """
          <!-- Sleek Obsidian Collar -->
          <path d="M22,120 C22,86 42,75 60,75 C78,75 98,86 98,120 Z" fill="#171717"/>
          <path d="M48,78 L60,94 L72,78 Z" fill="#eab308"/>
          <!-- Gold Inlay Necklace -->
          <polygon points="60,86 64,94 60,98 56,94" fill="#facc15"/>
          <!-- Panther Head Shape -->
          <path d="M38,36 L44,22 L52,32 L68,32 L76,22 L82,36 Q86,60 60,68 Q34,60 38,36 Z" fill="#ca8a04"/>
          <path d="M42,38 L46,26 L52,34 L68,34 L74,26 L78,38 Q82,58 60,64 Q38,58 42,38 Z" fill="#eab308"/>
          <!-- Panther Ears Inner -->
          <polygon points="46,28 50,34 45,35" fill="#713f12"/>
          <polygon points="74,28 70,34 75,35" fill="#713f12"/>
          <!-- Glowing Emerald Eyes -->
          <polygon points="48,46 54,48 50,51" fill="#10b981"/>
          <polygon points="72,46 66,48 70,51" fill="#10b981"/>
          <circle cx="51" cy="48" r="1" fill="#ffffff"/>
          <circle cx="69" cy="48" r="1" fill="#ffffff"/>
          <!-- Nose & Whiskers -->
          <polygon points="58,54 62,54 60,57" fill="#78350f"/>
          <line x1="56" y1="58" x2="48" y2="59" stroke="#facc15" stroke-width="1.2"/>
          <line x1="64" y1="58" x2="72" y2="59" stroke="#facc15" stroke-width="1.2"/>
        """
    }
]

# Generate and validate all 12 avatars
ts_output = "  presetAvatars: { name: string; url: string }[] = [\n"

for a in avatars:
    svg_content = f"""<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 120 120">
  <defs>
    <linearGradient id="bg_{a['name'].replace(' ', '_')}" x1="0%" y1="0%" x2="100%" y2="100%">
      <stop offset="0%" stop-color="{a['bg'][0]}"/>
      <stop offset="100%" stop-color="{a['bg'][1]}"/>
    </linearGradient>
  </defs>
  <circle cx="60" cy="60" r="60" fill="url(#bg_{a['name'].replace(' ', '_')})"/>
{a['elements']}
</svg>"""
    # Parse to ensure valid XML
    try:
        ET.fromstring(svg_content)
    except Exception as e:
        print(f"Error in {a['name']}: {e}")
        raise e
    
    encoded = "data:image/svg+xml," + urllib.parse.quote(svg_content)
    ts_output += f"    {{\n      name: '{a['name']}',\n      url: \"{encoded}\"\n    }},\n"

ts_output += "  ];\n"

with open(r"scratch\avatars_ts.txt", "w", encoding="utf-8") as f:
    f.write(ts_output)

print(f"Successfully generated and validated {len(avatars)} Ultra Pro Max SVG avatars!")
