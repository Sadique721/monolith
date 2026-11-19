import sys
import os

if sys.stdout.encoding != 'utf-8':
    try:
        sys.stdout.reconfigure(encoding='utf-8')
    except Exception:
        pass

print("Writing complete SQL catalog generator script...")

# Template structure for each of the 70 subcategories
# Subcategory ID -> list of 8 (name, brand, price, mrp, desc)
ALL_PRODUCTS = {}

# Import previously defined Category 1 & 2
from build_complete_catalog import CATALOG_DATA
ALL_PRODUCTS.update(CATALOG_DATA)

# ── Category 3: Home & Kitchen (27-33) ──────────────────────────────────────────────────
ALL_PRODUCTS[27] = [ # Kitchen Appliances
    ("Pigeon by Stovekraft Handy Fruit & Vegetable Chopper with 3 Blades", "Pigeon", 199.0, 399.0, "High-grade stainless steel tri-blades with unbreakable plastic body and pull-cord mechanism for quick chopping."),
    ("Prestige Stainless Steel Kitchen Gas Lighter with Free Knife", "Prestige", 99.0, 199.0, "Durable piezo spark mechanism rated for 100,000 sparks with laser-cut sharp utility kitchen knife."),
    ("Cello Manual Rotary Hand Blender with Ergonomic Grip Handle", "Cello", 149.0, 299.0, "Heavy duty ABS plastic with stainless steel beaters for smooth batter mixing, lassi churning, and egg whisking."),
    ("Milton Spotless Scrub Sponge and Kitchen Wiper Combo Pack", "Milton", 79.0, 149.0, "Cellulose non-scratch scrub pads with flexible silicone blade glass wiper for streak-free countertop cleaning."),
    ("Hawkins Classic Hard Anodised Pressure Cooker Safety Valve (Pack of 3)", "Hawkins", 89.0, 150.0, "Original certified fusible alloy safety relief plugs guaranteeing authentic Hawkins pressure cooker safety."),
    ("Ganesh Quick Vegetable Slicer and Dry Fruit Cutter with Safety Holder", "Ganesh", 129.0, 249.0, "Multi-angle stainless steel razor blades slice almonds, cashews, chillies, and garlic safely without finger cuts."),
    ("Kuber Industries Food Grade Plastic Microwave Safe Egg Boiler Cup", "Kuber Industries", 69.0, 129.0, "BPA-free heat-resistant dual pod poaches fluffy eggs in microwave ovens in just 90 seconds."),
    ("Signoraware Stainless Steel Kitchen Cooking Tongs Chimta with Rubber Grip", "Signoraware", 89.0, 169.0, "Heavy-gauge stainless steel roti chimta with heat-insulated silicone finger pads for safe frying and grilling.")
]

ALL_PRODUCTS[28] = [ # Cookware
    ("Pigeon by Stovekraft Induction Base Aluminium Non-Stick Tadka Pan", "Pigeon", 199.0, 399.0, "Triple layer German non-stick coating with sturdy riveted bakelite handle for aromatic dal and curry tempering."),
    ("Prestige Omega Die-Cast Aluminium Mini Frying Pan with Glass Lid", "Prestige", 399.0, 499.0, "PFOA-free scratch-resistant granite coating delivers even heat distribution with heat-resistant tempered lid."),
    ("Hawkins Triply Stainless Steel Milk Pan with Dual Pouring Spouts 1L", "Hawkins", 449.0, 499.0, "Heavy 3-layer steel-aluminium-steel base prevents milk from scorching while dual spouts allow spill-free pouring."),
    ("Cello Infini Non-Stick Mini Dosa and Roti Tawa 22cm", "Cello", 299.0, 499.0, "Durable non-stick surface requires minimal oil for crispy dosas, parathas, and rotis with cool-touch handle."),
    ("Milton Aqua Stainless Steel Single Wall Water Bottle 750ml", "Milton", 249.0, 399.0, "Rust-free 304 food-grade stainless steel bottle with leak-proof screw cap for office, gym, and fridge storage."),
    ("Solimo Non-Stick Kadhai with Stainless Steel Lid 20cm", "Solimo", 429.0, 499.0, "Deep curved basin holds 1.5 litres of curries with abrasion-resistant coating compatible with gas stoves."),
    ("Signoraware Microwave Safe Glass Food Storage Bowl with Airtight Lid 500ml", "Signoraware", 179.0, 349.0, "100% borosilicate glass withstands extreme temperature shifts from -20°C freezer to 300°C oven heating."),
    ("Ganesh Heavy Cast Iron Mini Paniyaram Appam Maker Pan", "Ganesh", 349.0, 499.0, "Traditional pre-seasoned cast iron pan with 7 cavities enriches food with dietary iron for healthy snacks.")
]

ALL_PRODUCTS[29] = [ # Furniture
    ("Kuber Industries Anti-Scratch Heavy Duty Furniture Felt Pads (Pack of 48)", "Kuber Industries", 99.0, 199.0, "Self-adhesive high-density wool felt glides prevent chair and table legs from scratching wooden and marble floors."),
    ("Solimo Solid Wood Wall Mounted Key Holder with Shelf Rack", "Solimo", 249.0, 449.0, "Engineered MDF wood with 5 sturdy metallic hooks and display ledge for mail, letters, and car keychains."),
    ("Cello Plastic Sturdy Folding Step Stool with Anti-Slip Dots", "Cello", 299.0, 499.0, "Lightweight space-saving foldable stool supports up to 100kg weight, ideal for kitchen cabinets and bathrooms."),
    ("Milton Self-Adhesive Silicone Wall Door Crash Stopper Buffer (Pack of 6)", "Milton", 79.0, 149.0, "Soft elastic silicone bumpers absorb shock and dampen door handle banging noise against bedroom walls."),
    ("Bombay Dyeing Anti-Slip Velvet Chair Seat Cushion Pad with Tie-Up Ropes", "Bombay Dyeing", 199.0, 399.0, "High-density polyfill foam padding restores soft seating comfort to hard dining and study chairs."),
    ("Signoraware Ergonomic Plastic Bed Table with Laptop & Cup Holder Slot", "Signoraware", 449.0, 499.0, "Foldable non-slip steel legs with tablet groove for comfortable work-from-home study and breakfast in bed."),
    ("Pigeon Heavy Cast Metal Vintage Drawer Knob Handles (Set of 4)", "Pigeon", 149.0, 299.0, "Matte black rustic hardware with mounting screws to revamp wardrobes, kitchen dressers, and bedside tables."),
    ("Prestige Multi-Tier Hanging Wardrobe Fabric Clothes Organizer", "Prestige", 279.0, 449.0, "Durable non-woven fabric with reinforced cardboard shelves maximizes closet vertical storage for shirts.")
]

ALL_PRODUCTS[30] = [ # Home Decor
    ("Solimo Handcrafted Ceramic Essential Oil Burner Aroma Diffuser", "Solimo", 249.0, 449.0, "Glazed white ceramic floral carving with deep top bowl, diffuses therapeutic lavender and lemongrass scents."),
    ("Bombay Dyeing Designer Digital Printed Cotton Cushion Covers 16x16 (Set of 5)", "Bombay Dyeing", 349.0, 499.0, "Vibrant ethnic mandala prints with concealed zipper seams, transforming living room sofas instantly."),
    ("Kuber Industries Synthetic Grass Artificial Turf Mat 2x1 Feet for Balconies", "Kuber Industries", 149.0, 299.0, "High-density 25mm lush green artificial grass with drain holes for balcony gardens and doorsteps."),
    ("Cello Floating Hexagonal Wooden Wall Shelves Set of 3", "Cello", 399.0, 499.0, "Geometric honeycomb wall display units to showcase mini succulent pots, crystal trophies, and books."),
    ("Milton Scented Soy Wax Smokeless Jar Candles with Lid (Vanilla & Rose)", "Milton", 199.0, 349.0, "Eco-friendly natural soy wax with cotton wick burns cleanly for 30 hours of relaxing aromatherapy."),
    ("Signoraware Modern Acrylic 3D DIY Roman Wall Clock with Adhesive Stickers", "Signoraware", 179.0, 349.0, "Mirror-shine frameless silent sweep quartz clock customized to 40cm diameter for modern drawing rooms."),
    ("Pigeon Decorative Moroccon Metal Tea Light Lantern with Hanging Ring", "Pigeon", 199.0, 399.0, "Ornate lattice filigree cutwork casts enchanting shadows during Diwali, parties, and candlelight dinners."),
    ("Prestige Anti-Skid Embossed Microfiber Velvet Bathroom Floor Mat", "Prestige", 149.0, 299.0, "Ultra-absorbent plush memory foam absorbs bathroom floor moisture instantly with grippy latex backing.")
]

ALL_PRODUCTS[31] = [ # Bedsheets
    ("Bombay Dyeing 100% Pure Cotton Single Flat Bedsheet with 1 Pillow Cover", "Bombay Dyeing", 399.0, 499.0, "Breathable 140 TC combed cotton weave with fade-resistant geometric blue print for peaceful sleep."),
    ("Solimo All-Season Microfibre Floral Printed Double Bedsheet with 2 Pillow Covers", "Solimo", 449.0, 499.0, "Featherlight brushed microfibre fabric resists shrinkage and wrinkling with vivid multi-color florals."),
    ("Kuber Industries Waterproof Elastic Fitted Mattress Protector Single Bed", "Kuber Industries", 349.0, 499.0, "Breathable TPU membrane shields mattresses against liquid spills, bedwetting, and dust mites."),
    ("Bombay Dyeing Traditional Jaipuri Sanganeri Print Pure Cotton Single Bedsheet", "Bombay Dyeing", 429.0, 499.0, "Authentic Rajasthani floral boota block print with skin-friendly azo-free reactive dyes."),
    ("Cello Hypoallergenic Standard Bed Pillow with Soft Microfibre Filling", "Cello", 249.0, 449.0, "Fluffy virgin polyester hollow fibre filling provides optimal neck and cervical spine support."),
    ("Milton Satin Stripe Hotel Luxury Pillow Covers 18x28 Inch (Pair)", "Milton", 149.0, 299.0, "Gleaming 300 TC satin damask weave brings 5-star executive hotel luxury to home bedrooms."),
    ("Signoraware Non-Woven Foldable Underbed Quilt & Blanket Storage Bag with Zipper", "Signoraware", 179.0, 329.0, "Moisture-proof dust-proof large capacity zipped organizer protects winter blankets and extra linen."),
    ("Pigeon Bed Sheet Gripper Fasteners Heavy Elastic Suspenders (Set of 4)", "Pigeon", 89.0, 169.0, "Heavy-duty nickel plated metal clamps with built-in plastic teeth hold bedsheets tightly without slipping.")
]

ALL_PRODUCTS[32] = [ # Curtains
    ("Bombay Dyeing Blackout Ring Eyelet Window Curtain 5 Feet (Pack of 1)", "Bombay Dyeing", 349.0, 499.0, "Triple-weave blackout fabric blocks 85% sunlight and reduces street noise for restful afternoon naps."),
    ("Solimo Elegant Sheer White Net Window Curtains with Eyelets 5 Feet (Pair)", "Solimo", 299.0, 499.0, "Airy translucent poly-voile filters daylight gently while maintaining indoor living room privacy."),
    ("Kuber Industries Self-Adhesive Magnetic Curtain Tiebacks with Pearl Ball (Pair)", "Kuber Industries", 129.0, 249.0, "Rare-earth strong magnetic buckle wraps around thick draperies without drilling holes in walls."),
    ("Cello Stainless Steel Curtain Rod Bracket Support Holders with Screws (Pack of 4)", "Cello", 99.0, 199.0, "Heavy cast iron alloy brackets with rust-free chrome plating fit standard 1-inch drapery pipes."),
    ("Milton Heavy Velvet Jacquard Room Darkening Door Curtain 7 Feet", "Milton", 449.0, 499.0, "Embossed damask pattern with 8 stainless steel rust-resistant grommets that glide smoothly on rods."),
    ("Signoraware Mosquito Net Mesh Screen for Windows with Self-Adhesive Tape", "Signoraware", 149.0, 299.0, "Fine washable fiberglass mesh keeps mosquitoes and insects out while allowing fresh cross-ventilation."),
    ("Pigeon Thermal Insulated Shower Curtain Waterproof PEVA 6x6 Feet with Rings", "Pigeon", 249.0, 399.0, "Mildew-resistant chlorine-free PEVA curtain with weighted bottom hem keeps bathroom spray contained."),
    ("Prestige Beaded String Fringe Room Divider Curtain with Glitter Lurex 6 Feet", "Prestige", 279.0, 449.0, "Glistening champagne lurex threads add dramatic ambient sparkle to doorway arches and festive mandaps.")
]

ALL_PRODUCTS[33] = [ # Lighting
    ("Syska 9W B22 LED Cool Day White Bulb (Pack of 2)", "Syska", 149.0, 299.0, "Energy-saving LED bulb delivers 900 lumens with 6500K bright daylight glow and 25,000 hours lifespan."),
    ("Solimo Warm White Copper Wire LED Fairy String Lights 10M with USB Plug", "Solimo", 199.0, 399.0, "Flexible waterproof copper wire with 100 glowing micro LEDs, ideal for bedrooms, bottles, and balconies."),
    ("Kuber Industries Automatic Smart Sensor Plug-in LED Night Lamp", "Kuber Industries", 99.0, 199.0, "Built-in photocell light sensor automatically turns on at dusk and off at dawn with soothing warm glow."),
    ("Syska 20W T5 Polycarbonate LED Tube Light Batten 4 Feet", "Syska", 249.0, 399.0, "Flicker-free surge-protected slim batten delivers 2000 lumens uniform lighting for kitchens and halls."),
    ("Cello Rechargeable Emergency LED Flashlight Torch with Long Beam", "Cello", 179.0, 349.0, "High-capacity lithium battery provides 6 hours continuous emergency lighting with 200-metre laser focus."),
    ("Milton Solar Powered Waterproof Outdoor LED Stake Garden Pathway Light", "Milton", 299.0, 499.0, "Charges under sunlight and auto-illuminates gardens, flowerbeds, and driveways with decorative shadows."),
    ("Signoraware Multi-Color RGB USB LED TV Backlight Strip with Remote 2M", "Signoraware", 349.0, 499.0, "16 dynamic colors with dimmable modes reduces eye fatigue while watching television in dark rooms."),
    ("Pigeon Clip-on Flexible Gooseneck USB LED Study Desk Reading Light", "Pigeon", 199.0, 399.0, "360-degree bendable metal arm with touch switch and 3 color temperature settings for late-night reading.")
]

# ── Category 4: Beauty & Personal Care (34-39) ──────────────────────────────────────────
ALL_PRODUCTS[34] = [ # Makeup
    ("Lakme Color Crush Nail Art Enamel Shimmer Shade 9ml", "Lakme", 99.0, 160.0, "Rich pigment with pearlescent mica chips delivers salon-grade high-gloss chip-resistant nails."),
    ("Himalaya Herbal Natural Kajal with Almond Oil & Damask Rose 2.7g", "Himalaya", 89.0, 145.0, "Ayurvedic triphala enriched kajal defines waterlines with intense smudge-proof matte black carbon."),
    ("Mamaearth Naturally Matte Liquid Lipstick with Avocado Oil 5ml", "Mamaearth", 349.0, 499.0, "Transfer-proof 12-hour matte wear enriched with vitamin E keeps lips deeply hydrated without cracks."),
    ("Pond's BB+ Cream Instant Natural Glow with SPF 30 PA++ 30g", "Pond's", 149.0, 249.0, "Dual-benefit lightweight formula evens skin tone and conceals dark spots with broad-spectrum UV defense."),
    ("Biotique Natural Stardust Compact Powder with SPF 15 9g", "Biotique", 129.0, 199.0, "Oil-control micronized powder absorbs facial shine for an even matte porcelain complexion all day."),
    ("Lakme Eyeconic Smudge-Proof Liquid Eyeliner Black 4.5ml", "Lakme", 199.0, 260.0, "Flexi-tip brush applicator creates sharp dramatic winged lines that resist humidity, tears, and sweat."),
    ("Nivea Lip Care Fruity Shine Cherry Tinted Lip Balm 4.8g", "Nivea", 149.0, 199.0, "Natural oils infused with sweet cherry aroma leaves lips irresistibly soft with a subtle berry tint."),
    ("Gillette Venus Glide Sensitive Women Razor with Aloe Vera Moisture Ribbon", "Gillette", 199.0, 299.0, "3 curve-hugging blades with skin-cushioning aloe vera lubricant bar for smooth nick-free body shaving.")
]

ALL_PRODUCTS[35] = [ # Skincare
    ("Himalaya Purifying Neem Face Wash for Acne-Prone Skin 150ml", "Himalaya", 149.0, 220.0, "Soap-free herbal formulation combines neem and turmeric to eliminate acne-causing bacteria naturally."),
    ("Mamaearth Vitamin C Daily Glow Sunscreen with SPF 50 & PA++++ 50g", "Mamaearth", 299.0, 449.0, "Ultra-lightweight non-sticky water-based sunscreen protects against UVA/UVB rays with glowing turmeric."),
    ("Nivea Soft Light Moisturizing Cream with Vitamin E & Jojoba Oil 200ml", "Nivea", 249.0, 399.0, "Fast-absorbing refreshing cream leaves face, body, and hands supple, nourished, and non-greasy."),
    ("Pond's Super Light Gel Oil-Free Face Moisturizer with Hyaluronic Acid 100g", "Pond's", 199.0, 299.0, "Water-fresh gel infused with vitamin E plumps skin with 48-hour continuous hydration without stickiness."),
    ("Biotique Bio Papaya Revitalizing Tan Removal Face Scrub 75g", "Biotique", 119.0, 175.0, "Papaya fruit enzymes gently dissolve dead epidermal cells to unclog pores and brighten dull tanned skin."),
    ("Vaseline Intensive Care Deep Moisture Body Lotion with Pure Oat Extract 200ml", "Vaseline", 179.0, 250.0, "Micro-droplets of Vaseline jelly heal dry itchy skin for 48 hours of soft touchable nourishment."),
    ("Dettol Skincare Anti-Bacterial Bathing Soap Bar with Glycerin (Pack of 4)", "Dettol", 149.0, 210.0, "Trusted germ protection enriched with moisturizing glycerin leaves skin hygienic, soft, and refreshed."),
    ("Denver Black Code Deodorant Body Spray for Long-Lasting Fragrance 150ml", "Denver", 169.0, 249.0, "Bold masculine woody oriental aroma with anti-bacterial formula prevents underarm body odor for 24 hours.")
]

ALL_PRODUCTS[36] = [ # Hair Care
    ("Himalaya Anti-Dandruff Tea Tree Shampoo with Aloe Vera 400ml", "Himalaya", 249.0, 380.0, "Tea tree oil and rosemary combat scalp flaking and soothe persistent itching from the very first wash."),
    ("Mamaearth Onion Hair Oil for Hair Fall Control with Redensyl 150ml", "Mamaearth", 349.0, 499.0, "Rich in sulfur and potassium, red onion seed oil revitalizes follicles to boost thicker, stronger hair growth."),
    ("Biotique Bio Bhringraj Therapeutic Hair Growth Herbal Oil 120ml", "Biotique", 129.0, 199.0, "Ancient ayurvedic blend of bhringraj, amla, and goat milk conditions the scalp and curbs premature graying."),
    ("Nivea Men Deep Clean Anti-Pollution Carbon Shampoo 250ml", "Nivea", 179.0, 275.0, "Micro-fine activated carbon particles bind with hair oil, sweat, and urban grime for deep refreshed scalp."),
    ("Pond's Silk & Shine Hair Conditioning Serum with Walnut Oil 50ml", "Pond's", 149.0, 225.0, "Instantly detangles stubborn knots and tames frizzy flyaways with a glass-like glossy finish."),
    ("Lakme Salon Smooth Intense Hydration Hair Spa Cream Mask 100g", "Lakme", 299.0, 450.0, "Keratin and argan oil complex reconstructs chemically treated and heat-damaged cuticles with velvety softness."),
    ("Vaseline Herbal Hair Tonic & Scalp Conditioner with Natural Botanicals 100ml", "Vaseline", 99.0, 160.0, "Light non-sticky grooming tonic keeps hair neatly styled in place while combating dandruff dryness."),
    ("Denver Beer Thickening Shampoo with Natural Barley & Hops 200ml", "Denver", 199.0, 299.0, "Real beer proteins coat each strand to create noticeable volume, bouncy texture, and natural shine.")
]

ALL_PRODUCTS[37] = [ # Perfumes
    ("Denver Hamilton Imperial Long-Lasting Eau De Parfum 100ml", "Denver", 399.0, 499.0, "Aristocratic fragrance opening with vibrant citrus, leading into a rich heart of amber and spicy leather."),
    ("Biotique Royal Sensual Sandalwood Alcohol-Free Body Mist 200ml", "Biotique", 199.0, 299.0, "Pure botanical steam-distilled Mysore sandalwood essence creates a serene calming fragrance aura."),
    ("Mamaearth ME Floral & Fruity Eau De Parfum Pocket Edition 50ml", "Mamaearth", 299.0, 499.0, "Hypoallergenic phthalate-free perfume crafted with sweet jasmine petals and sparkling mandarin zest."),
    ("Nivea Men Fresh Active Deodorant Spray with Ocean Extracts 150ml", "Nivea", 169.0, 240.0, "Revitalizing marine extract formula ensures 48-hour reliable perspiration and body odor control."),
    ("Himalaya Gentle Floral Jasmine Body Mist with Pure Rose Water 100ml", "Himalaya", 149.0, 225.0, "Delicate alcohol-free body spritz hydrates skin while enveloping you in calming Indian night jasmine aroma."),
    ("Pond's Men Mediterranean Breeze Pocket Perfume Spray 18ml (250 Sprays)", "Pond's", 79.0, 120.0, "Slim credit-card size fits effortlessly into jeans pockets for an instant burst of cooling citrus freshness."),
    ("Lakme Absolute Midnight Glam Luxury Fragrance Rollerball 10ml", "Lakme", 199.0, 320.0, "Concentrated French perfume oil with roll-on applicator for pulse-point application during evening galas."),
    ("Vaseline Men Ice Cool Cologne Body Splash with Menthol 100ml", "Vaseline", 129.0, 199.0, "Icy menthol splash invigorates the senses and closes pores after workouts or hot tropical days.")
]

ALL_PRODUCTS[38] = [ # Grooming Kits
    ("Gillette Mach3 Men Shaving Razor with 2 Replaceable Cartridges", "Gillette", 299.0, 449.0, "3 DuraComfort blades with front-pivot head and lubricating comfort gel strip for smooth zero-friction shaving."),
    ("Mamaearth Charcoal Nose Strips for Blackhead & Pore Removal (Pack of 5)", "Mamaearth", 99.0, 199.0, "Activated bamboo charcoal strips painlessly extract stubborn blackheads, whiteheads, and excess sebum."),
    ("Himalaya Complete Travel Grooming Kit in Pouch (5 Essential Miniatures)", "Himalaya", 199.0, 299.0, "Clear TSA-approved zipper pouch contains neem face wash, protein shampoo, moisturizing cream, and dental cream."),
    ("Nivea Men Sensitive All-in-1 Face Wash with 0% Alcohol 100ml", "Nivea", 179.0, 260.0, "Chamomile and vitamin E soothe razor irritation while washing away pollution without drying the skin."),
    ("Denver Beard & Moustache Growth Serum with Vitamin E & Argan Oil 30ml", "Denver", 249.0, 399.0, "Nourishes coarse facial hair, tames unruly beard patches, and eliminates itchy beard dandruff."),
    ("Biotique Stainless Steel Manicure & Pedicure Nail Care Kit (6 Tools)", "Biotique", 199.0, 349.0, "Precision nail clippers, cuticle scissors, tweezers, and nail file housed in an elegant faux leather case."),
    ("Dettol Instant Hand Sanitizer with Moisturizers 200ml (72% Alcohol)", "Dettol", 99.0, 150.0, "Hospital-grade antiseptic gel kills 99.99% of bacteria and viruses in 10 seconds without needing water."),
    ("Vaseline Men Fast Absorbing Anti-Pollution Face Scrub 100g", "Vaseline", 149.0, 220.0, "Micro-beads lift away dead skin cells and deep-seated grime to reveal energized refreshed complexion.")
]

ALL_PRODUCTS[39] = [ # Shaving Products
    ("Gillette Series Sensitive Shaving Foam with Aloe Vera 245g", "Gillette", 179.0, 260.0, "Rich lubricating lather cushions facial contours to protect against razor drag, nicks, and redness."),
    ("Gillette Classic Menthol Pre-Shave Gel for Cooling Smooth Glide 195g", "Gillette", 199.0, 280.0, "Hydrating polymers soften tough stubble instantly while cooling menthol refreshes morning skin."),
    ("Himalaya Herbal Post-Shave Soothing Balm with Almond Oil 100ml", "Himalaya", 99.0, 160.0, "Alcohol-free ayurvedic aftershave cream cools razor burns, seals micro-cuts, and hydrates skin."),
    ("Dettol Antiseptic Aftershave Lotion Fresh Scent 100ml", "Dettol", 149.0, 210.0, "Time-tested antiseptic formula disinfects shaving scrapes and leaves a crisp refreshing barbershop fragrance."),
    ("Denver Hamilton Post-Shave Splash Lotion with Cooling Menthol 100ml", "Denver", 189.0, 275.0, "Astringent lotion tightens pores and tones facial skin with an intoxicating masculine amber scent."),
    ("Nivea Men Protect & Care 2-Phase After Shave Splash 100ml", "Nivea", 249.0, 375.0, "Enriched with provitamin B5, the blue water phase cools while the clear phase moisturizes deeply."),
    ("Biotique Bio Wild Grass Soothing After Shave Gel with Aloe 120ml", "Biotique", 129.0, 180.0, "100% botanical extract gel calms facial inflammation, balances natural oils, and prevents ingrown hairs."),
    ("Gillette Blue 3 Simple Disposable Razors with Pivoting Head (Pack of 4)", "Gillette", 149.0, 220.0, "3 progressively aligned blades with non-slip rubberized handle and lubricating strip for smooth single-stroke shaves.")
]

print(f"[+] Loaded Category 3 & 4. Progress: {len(ALL_PRODUCTS)}/70 subcategories.")
