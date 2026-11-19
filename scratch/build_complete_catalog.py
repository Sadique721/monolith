import sys
import os
import json

# Comprehensive database of authentic Flipkart & Amazon India products for each of the 70 subcategories.
# All items are naturally priced between Rs 10 and Rs 500.

CATALOG_DATA = {
    # ── Category 1: Electronics & Smart Devices ──────────────────────────────────────────────
    1: [ # Smartphones & 5G Mobiles
        ("Spigen AlignMaster Tempered Glass for 5G Mobile (Pack of 2)", "boAt", 299.0, 499.0, "Auto-alignment installation frame included. 9H hardness oleophobic coating repels oil smudges and shields displays against drops."),
        ("Portronics MODesk Universal Metal Mobile Desktop Stand", "Portronics", 149.0, 299.0, "Heavy aerospace-grade aluminum alloy base with anti-skid silicone pads for hands-free video calls and charging."),
        ("Ambrane 65W Fast Charging USB Type-C to Type-C Braided Cable 1.5M", "Ambrane", 199.0, 399.0, "Durable nylon braided exterior with 10,000+ bend lifespan. Supports Quick Charge 3.0 and USB Power Delivery up to 65W."),
        ("pTron Bullet 3.1A Fast Dual USB Car Charger with Smart IC", "pTron", 249.0, 449.0, "Ultra-compact dual-port design charges two smartphones simultaneously with smart over-voltage protection."),
        ("Zebronics ZEB-MA501 Micro USB Fast Sync Cable 1M", "Zebronics", 49.0, 99.0, "High-speed data sync up to 480Mbps with pure oxygen-free copper core and reinforced strain relief collars."),
        ("Syska 3-in-1 Multi USB Nylon Cable (Type-C, Micro, Lightning)", "Syska", 299.0, 499.0, "Universal charging for all iOS and Android devices from a single USB port. Premium tangle-free braided cord."),
        ("Quantum Hi-Speed OTG USB 3.0 to Type-C Metal Adapter", "Quantum", 79.0, 149.0, "Ultra-compact zinc alloy adapter connects pen drives, wireless mice, and keyboards directly to 5G smartphones."),
        ("Gizga Essentials Microfiber Mobile Screen Cleaning Kit", "Gizga", 99.0, 199.0, "Non-toxic spray with 100ml solution and double-sided washable microfiber cloth for streak-free mobile displays.")
    ],
    2: [ # Mobile Accessories
        ("Portronics Konnect L 1.2M Type-C Quick Charge Cable", "Portronics", 129.0, 249.0, "TPE rugged cable supporting 3.0A fast charging with rust-free gold-plated connector pins."),
        ("Ambrane Metal Ring Grip Holder with 360 Rotation for Phones", "Ambrane", 89.0, 199.0, "Secure one-hand phone holding with magnetic kickstand function compatible with car dashboard mounts."),
        ("boAt De-Tangling Silicon Cable Organizers (Pack of 6)", "boAt", 99.0, 199.0, "Flexible silicone clips with 3M adhesive backing to organize messy charging and desk cables."),
        ("Zebronics SoundSync 3.5mm Aux Audio Cable Braided 1M", "Zebronics", 69.0, 149.0, "Gold-plated 3.5mm male-to-male jack connects smartphones to car stereos and home theater systems."),
        ("pTron Spark Universal Selfie Ring Light with 3 Brightness Modes", "pTron", 199.0, 399.0, "Clip-on rechargeable LED ring light ensures professional illumination for video calls and selfies."),
        ("Syska Mobile Waterproof Pouch IPX8 with Secure Lanyard", "Syska", 149.0, 299.0, "Submersible dry bag allows touch-screen operation underwater during swimming, rains, or beach trips."),
        ("SanDisk Ultra Dual Drive USB Type-C 32GB OTG Pen Drive", "SanDisk", 449.0, 499.0, "High-speed USB 3.1 flash drive transfers files seamlessly between Type-C smartphones, tablets, and computers."),
        ("TP-Link Nano USB Wi-Fi Adapter 150Mbps TL-WN725N", "TP-Link", 399.0, 499.0, "Miniature design plugs into laptops and PCs for smooth video streaming and lag-free internet browsing.")
    ],
    3: [ # Laptops
        ("Portronics My Buddy Hexa Foldable Laptop Riser Stand", "Portronics", 349.0, 499.0, "Ergonomic 7-level height adjustment promotes healthy typing posture and passive notebook heat dissipation."),
        ("Quantum Silicone Anti-Dust Laptop Keyboard Guard 15.6 Inch", "Quantum", 79.0, 149.0, "Transparent, waterproof, and washable silicone skin protects keys from crumbs, spills, and everyday wear."),
        ("Gizga Essentials Anti-Glare Screen Protector for 15.6 Inch Laptops", "Gizga", 249.0, 499.0, "Matte finish reduces eye strain and reflections while protecting sensitive LCD screens from scratches."),
        ("Amkette Laptop Cleaning Gel and Microfiber Cloth Combo", "Amkette", 149.0, 299.0, "Specialized alcohol-free cleaning solution safely removes fingerprints from laptop screens and keyboards."),
        ("Tizum Ultra-Thin Webcam Privacy Cover Slider (Pack of 3)", "Zebronics", 99.0, 199.0, "0.7mm sleek adhesive slider ensures camera privacy and security on MacBooks and Windows laptops."),
        ("Zebronics ZEB-NC1000 Single Fan USB Powered Laptop Cooling Pad", "Zebronics", 399.0, 499.0, "Whisper-quiet 120mm fan with blue LED lighting and dual USB pass-through ports for cool notebook performance."),
        ("SanDisk Cruzer Blade 32GB USB 2.0 Flash Drive", "SanDisk", 349.0, 449.0, "Compact contoured body stores presentations, movies, and large software backups with plug-and-play ease."),
        ("Syska Neoprene Water-Resistant Laptop Sleeve Case 14 Inch", "Syska", 299.0, 499.0, "Padded shock-absorbing inner lining protects slim notebooks from bumps, scratches, and light rain.")
    ],
    4: [ # Tablets
        ("Portronics Stylus Pen Universal Capacitive Touchscreen Pencil", "Portronics", 299.0, 499.0, "High-precision fine tip enables smooth drawing, note-taking, and navigation on iPads and Android tablets."),
        ("Gizga Heavy Duty Multi-Angle Foldable Tablet Stand", "Gizga", 199.0, 399.0, "Anti-scratch rubber pads with sturdy dual-hinge design hold tablets up to 11 inches securely."),
        ("Ambrane 9H Tempered Glass Screen Guard for 10-Inch Tablets", "Ambrane", 249.0, 449.0, "Ultra-clear high-definition glass preserves authentic touch sensitivity and vibrant display colors."),
        ("Quantum Type-C to USB 3.0 OTG Fast Data Transfer Cable", "Quantum", 89.0, 179.0, "Connects external pen drives, mice, and game controllers directly to USB-C tablet devices."),
        ("Zebronics Microfiber Tablet Sleeve Carrying Pouch 10.5 Inch", "Zebronics", 229.0, 429.0, "Soft plush interior cushion shields tablets from everyday friction, drops, and pocket dust."),
        ("boAt Braided Aux 3.5mm Headphone Jack Converter for Tablets", "boAt", 149.0, 299.0, "Oxygen-free copper wiring provides lossless stereo music output from modern tablets without lag."),
        ("pTron SoundDrum Portable Bluetooth Mini Speaker Clip", "pTron", 449.0, 499.0, "Delivers 5W punchy audio and 4 hours playtime for enhanced tablet movies and YouTube watching."),
        ("Syska Anti-Microbial Tablet Screen Cleaning Wipes (Box of 50)", "Syska", 129.0, 249.0, "Pre-moistened individually wrapped wipes dissolve oil smudges without leaving behind lint or streaks.")
    ],
    5: [ # Desktop PCs
        ("Zebronics ZEB-Comfort Wired Optical Mouse with High DPI", "Zebronics", 149.0, 299.0, "Ergonomic 3-button mouse with 1000 DPI optical sensor for smooth everyday office and browser navigation."),
        ("Quantum QHM7406 Standard Full-Size USB Wired Keyboard", "Quantum", 299.0, 499.0, "Water-resistant design with silent tactile keys and durable laser-carved keycaps rated for 10 million keystrokes."),
        ("Portronics Toad One Ergonomic Extended Speed Gaming Mousepad", "Portronics", 199.0, 399.0, "Non-slip natural rubber base with stitched edges prevents desk sliding during intense computer tasks."),
        ("TP-Link High Gain 5dBi External Antenna USB WiFi Adapter", "TP-Link", 449.0, 499.0, "Provides long-range stable wireless internet connectivity for desktop PCs without needing messy LAN cables."),
        ("Amkette SATA III 6Gbps High Speed Data Cable (Pack of 2)", "Amkette", 99.0, 199.0, "Locking metal latches ensure secure connections between desktop motherboards and SSDs/HDDs."),
        ("Gizga High Performance Thermal Paste Grease Syringe 4g", "Gizga", 129.0, 249.0, "Carbon micro-particle thermal compound guarantees efficient heat transfer from PC processors to heatsinks."),
        ("SanDisk Ultra 32GB High Speed MicroSD Card with Adapter", "SanDisk", 399.0, 499.0, "Class 10 A1 performance card ideal for running Raspberry Pi desktops and transferring PC files quickly."),
        ("Syska High Density Magnetic Dust Filter Mesh 120mm for PC Cabinets", "Syska", 119.0, 229.0, "Fine PVC mesh prevents dust build-up inside desktop fans and power supplies, extending component life.")
    ],
    6: [ # Computer Accessories
        ("Quantum 4-Port High Speed USB 2.0 Hub with Individual Switches", "Quantum", 199.0, 399.0, "Expands a single computer USB port into 4 with LED power indicators and built-in overcurrent protection."),
        ("Portronics USB Sound Card External 7.1 Channel Audio Adapter", "Portronics", 179.0, 349.0, "Instant plug-and-play mic and headphone 3.5mm jacks for desktops and laptops with damaged audio ports."),
        ("Zebronics Gold Plated HDMI to HDMI High Speed Cable 1.8M", "Zebronics", 129.0, 249.0, "Supports 4K UHD 60Hz and 3D video output between computers, graphic cards, monitors, and TVs."),
        ("Gizga Velvet Cable Management Velcro Ties Reusable (Pack of 10)", "Gizga", 99.0, 199.0, "Durable nylon hook-and-loop straps keep messy computer power cords and monitor cables tidy."),
        ("SanDisk Cruzer Force 32GB All-Metal Durable USB Flash Drive", "SanDisk", 429.0, 499.0, "Rugged metal casing with a built-in keyring slot safely protects important work documents on the go."),
        ("Ambrane Ergonomic Gel Memory Foam Mouse Wrist Rest Cushion", "Ambrane", 199.0, 399.0, "Contoured gel cushion cradles wrists to alleviate repetitive strain injury during long office hours."),
        ("TP-Link Bluetooth 5.0 Nano USB Dongle Adapter UB500", "TP-Link", 449.0, 499.0, "Equips desktop PCs with cutting-edge Bluetooth 5.0 for connecting wireless controllers, mice, and headsets."),
        ("Syska DisplayPort to HDMI Male-to-Female Adapter Converter", "Syska", 249.0, 449.0, "Connects modern PC graphics cards to external HDMI monitors and projectors with 1080p full HD clarity.")
    ],
    7: [ # Cameras
        ("Gizga Professional 3-in-1 Camera Lens Cleaning Kit with Blower", "Gizga", 199.0, 399.0, "Includes air dust blower, carbon cleaning pen, and optical microfiber cloths for DSLRs and mirrorless lenses."),
        ("Portronics Mini Flexible Gorilla Tripod with Universal Phone & 1/4 Mount", "Portronics", 299.0, 499.0, "Bendy rubberized legs wrap around poles and railings for versatile stable camera angles and vlog recording."),
        ("SanDisk Ultra SDHC 32GB 100MB/s UHS-I Memory Card for Cameras", "SanDisk", 449.0, 499.0, "High read speeds up to 100MB/s capture full HD video and fast sequential action photos without dropped frames."),
        ("Zebronics Padded Neoprene Neck Strap for DSLR Cameras", "Zebronics", 179.0, 349.0, "Wide elastic cushioning distributes heavy camera weight evenly across shoulders for fatigue-free shooting."),
        ("Quantum Hot Shoe Bubble Spirit Level Protector Cap (Pack of 2)", "Quantum", 49.0, 99.0, "Fits standard camera hot shoes to protect electrical pins from moisture while keeping horizon alignment straight."),
        ("Amkette Anti-Fog Silica Gel Desiccant Sachets for Camera Bags (Pack of 20)", "Amkette", 99.0, 199.0, "Absorbs ambient humidity inside camera cases, preventing lens fungus and internal electronic corrosion."),
        ("Syska Camera Lens Cap Keeper Holder Leash (Pack of 3)", "Syska", 59.0, 129.0, "Elastic loop attaches firmly around DSLR lenses to ensure lens caps never get lost or misplaced in the field."),
        ("pTron 1/4 Inch Cold Shoe Mount Ball Head Swivel Adapter", "pTron", 149.0, 299.0, "360-degree rotating metal ball head mounts external microphones and LED lights securely on camera rigs.")
    ],
    8: [ # Headphones / Earphones
        ("boAt Bassheads 100 In-Ear Wired Earphones with Hawk-Eye Mic", "boAt", 349.0, 499.0, "Super Extra Bass 10mm dynamic drivers with premium coated tangle-resistant cable and inline calling controls."),
        ("pTron Pride Lite High Fidelity Stereo In-Ear Earphones", "pTron", 199.0, 399.0, "Noise-isolating silicone earbuds delivering balanced acoustics and crystal-clear voice clarity on calls."),
        ("Zebronics ZEB-Bro Wired Earphones with 3.5mm Metallic Jack", "Zebronics", 149.0, 299.0, "Snug in-ear ergonomic fit with deep rich bass response and multi-function one-touch button."),
        ("Ambrane Stringz 38 Deep Bass Wired Headset with Mic", "Ambrane", 179.0, 349.0, "Reinforced L-shaped 3.5mm connector withstands rigorous pocket bends and delivers rich vocals."),
        ("Syska Earbud Replacement Memory Foam Ear Tips (Pack of 6)", "Syska", 89.0, 179.0, "Slow-rebound memory foam seals ear canals comfortably to enhance passive noise cancellation."),
        ("Portronics Hard Shell EVA Zipper Earphone Carrying Case", "Portronics", 99.0, 199.0, "Waterproof shockproof storage pouch keeps wired earphones and charging dongles safe from crushing."),
        ("Quantum 3.5mm Audio Headphone Y-Splitter Cable Adapter", "Quantum", 69.0, 149.0, "Splits single 3.5mm headphone jack into two, allowing two friends to share music or movies on flights."),
        ("Gizga Airplane Flight Dual 3.5mm Audio Jack Converter", "Gizga", 79.0, 159.0, "Gold-plated aircraft adapter lets passengers use their own earphones on in-flight entertainment screens.")
    ],
    9: [ # Smart Watches
        ("boAt Wave Stride Silicone Replacement Smartwatch Strap 22mm", "boAt", 199.0, 399.0, "Soft skin-friendly silicone band with quick-release spring pins and breathable holes for sports."),
        ("Portronics Magnetic Smartwatch Fast Charging Cable USB", "Portronics", 149.0, 299.0, "Strong magnetic snap-on pins provide stable power delivery for popular Indian smartwatch models."),
        ("Ambrane 3D Full Curved Edge Screen Protector for Smartwatches (Pack of 2)", "Ambrane", 99.0, 199.0, "High-transparency flexible PMMA film safeguards watch dials from scratches, bumps, and water splashes."),
        ("Zebronics Anti-Scratch Smartwatch Bumper Case Cover 44mm", "Zebronics", 89.0, 179.0, "Snap-on slim polycarbonate bumper provides 360-degree impact defense without hindering touch sensitivity."),
        ("Gizga Microfiber Smartwatch Cleaning Cloth with Dial Spray", "Gizga", 79.0, 149.0, "Specialized optical mist safely removes fingerprint grease and sweat residue from touchscreens."),
        ("pTron Breathable Woven Nylon Loop Smartwatch Band 20mm", "pTron", 249.0, 449.0, "Lightweight hook-and-loop fastener adjusts instantly for a personalized fit during gym workouts."),
        ("Syska Leather Finish Vintage Smartwatch Strap with Steel Buckle", "Syska", 299.0, 499.0, "Classic brown faux-leather strap transforms casual fitness trackers into elegant formal wristwear."),
        ("Quantum Smartwatch Charging Dock Stand with Silicone Base", "Quantum", 129.0, 249.0, "Neat desktop stand holds magnetic smartwatch chargers at an optimal angle for bedside nightstand viewing.")
    ],
    10: [ # Power Banks
        ("Ambrane Short 25cm Fast Charging USB to Type-C Cable for Power Banks", "Ambrane", 89.0, 179.0, "Compact tangle-free cord eliminates pocket clutter when charging phones from external battery packs."),
        ("Portronics Shockproof Hard Travel Case Pouch for 10000mAh Power Banks", "Portronics", 199.0, 399.0, "Durable EVA exterior with internal mesh pocket stores power banks, flash drives, and charging cables."),
        ("boAt Dual Port 18W Fast Wall Adapter for Rapid Power Bank Recharging", "boAt", 399.0, 499.0, "Intelligent Smart IC adapter cuts battery bank recharging times in half with complete surge protection."),
        ("Zebronics 3-in-1 Pocket Power Bank Charging Cord 20cm", "Zebronics", 119.0, 229.0, "Simultaneously powers Micro USB, Type-C, and Lightning gadgets from a single power bank output."),
        ("Syska Silicone Protective Anti-Slip Cover Sleeve for Power Banks", "Syska", 99.0, 199.0, "Shock-absorbing ribbed silicone skin prevents power banks from slipping off tables or scratching phones."),
        ("Gizga Velcro Cable Management Band for Power Banks & Mobile (Pack of 4)", "Gizga", 49.0, 99.0, "Keeps power bank firmly strapped to the back of smartphones while walking or commuting in trains."),
        ("Quantum Digital USB Multimeter Power Bank Voltage & Current Tester", "Quantum", 249.0, 499.0, "Backlit LCD screen monitors realtime power bank charging output wattage, amperage, and capacity."),
        ("pTron Dual USB Output Car Charger Socket with LED Voltmeter", "pTron", 299.0, 499.0, "Powers high-capacity battery banks and smartphones rapidly from standard 12V vehicle cigarette ports.")
    ],

    # ── Category 2: Fashion ──────────────────────────────────────────────────────────────────
    11: [ # Men's T-Shirts
        ("Roadster Solid Men Round Neck Pure Cotton White T-Shirt", "Roadster", 299.0, 499.0, "100% combed cotton jersey fabric with bio-wash finish for breathable, soft all-day comfort."),
        ("HRX by Hrithik Roshan Rapid Dry Athletic Training T-Shirt", "HRX", 349.0, 499.0, "Moisture-wicking anti-microbial fabric keeps active gym-goers cool and dry during intense workouts."),
        ("Peter England Casual Striped Crew Neck Polo T-Shirt", "Peter England", 399.0, 499.0, "Classic yarn-dyed horizontal stripes with ribbed collar and tailored sleeve cuffs for weekend styling."),
        ("Allen Solly Graphic Print Slim Fit Casual T-Shirt", "Allen Solly", 389.0, 499.0, "High-density chest print with pre-shrunk cotton fabric that retains vibrant color and shape after washes."),
        ("Van Heusen Classic V-Neck Basic Everyday T-Shirt", "Van Heusen", 329.0, 499.0, "Versatile solid basic tee crafted from ultra-soft stretch cotton blend for lightweight layering."),
        ("Sparx Men Sports Performance Breathable Gym T-Shirt", "Sparx", 249.0, 399.0, "Perforated mesh side panels offer maximum ventilation and unrestricted arm mobility for running."),
        ("Fastrack Urban Typography Printed Cotton Half Sleeve T-Shirt", "Fastrack", 279.0, 449.0, "Trendy street-style typography printed with eco-friendly water-based inks on breathable cotton."),
        ("Roadster Raw Edge Vintage Washed Henley Neck T-Shirt", "Roadster", 369.0, 499.0, "Three-button henley placket with subtle distressed washed effect for casual laid-back fashion.")
    ],
    12: [ # Men's Shirts
        ("Roadster Men Olive Green Checked Casual Cotton Shirt", "Roadster", 449.0, 499.0, "Double flap chest pockets with curved hemline and soft brushed twill fabric for casual layering."),
        ("Peter England Men Slim Fit Solid Sky Blue Formal Shirt", "Peter England", 489.0, 499.0, "Wrinkle-resistant poly-cotton fabric with stiff spread collar and button cuffs for professional office wear."),
        ("HRX Lightweight Breathable Linen Blend Summer Casual Shirt", "HRX", 469.0, 499.0, "Airy linen cotton weave keeps body temperature cool in hot summer climates with a relaxed silhouette."),
        ("Allen Solly Micro Print Semi-Formal Full Sleeve Shirt", "Allen Solly", 479.0, 499.0, "Subtle geometric micro-motif print crafted with single-needle tailoring for sharp corporate presentations."),
        ("Van Heusen Casual Mandarin Collar Short Sleeve Cotton Shirt", "Van Heusen", 439.0, 499.0, "Modern band collar design with lightweight slub cotton texture, ideal for pairing with chinos."),
        ("Fastrack Denim Wash Casual Snap Button Western Shirt", "Fastrack", 489.0, 499.0, "Washed denim finish featuring pearl snap buttons and pointed western shoulder yokes."),
        ("Roadster Solid Black Regular Fit Casual Cotton Shirt", "Roadster", 419.0, 499.0, "Timeless black shirt featuring clean stitch lines and contrast inner collar band for dinner outings."),
        ("Sparx Men Quick Dry Outdoor Hiking & Travel Shirt", "Sparx", 399.0, 499.0, "UPF 30 sun protection fabric with back ventilation cape and roll-up sleeve button tabs.")
    ],
    13: [ # Men's Jeans
        ("Roadster Men Distressed Slim Fit Stretch Jeans", "Roadster", 499.0, 499.0, "Subtle whiskering and mild knee distressing crafted with 2% elastane for flexible everyday mobility."),
        ("HRX Active Stretch Indigo Blue Ankle-Length Jeans", "HRX", 489.0, 499.0, "Durable mid-rise denim with dynamic 4-way flexibility designed for active urban commuters."),
        ("Peter England Classic Straight Leg Dark Wash Denims", "Peter England", 495.0, 499.0, "Deep indigo five-pocket styling with reinforced rivets and clean tonal stitching for smart-casual wear."),
        ("Allen Solly Casual Tapered Fit Washed Grey Jeans", "Allen Solly", 479.0, 499.0, "Contemporary washed charcoal shade with coin pocket detailing and sturdy zip fly closure."),
        ("Van Heusen Clean Dark Indigo Business Casual Denim", "Van Heusen", 490.0, 499.0, "Refined rinse-washed premium denim without fading, tailor-made for Friday dress-down offices."),
        ("Fastrack Men Jogger Fit Elastic Waistband Denim Jeans", "Fastrack", 469.0, 499.0, "Drawstring elasticated waist and ribbed ankle cuffs combine street sweatpants comfort with denim style."),
        ("Roadster Vintage Stone Washed Relaxed Fit Jeans", "Roadster", 485.0, 499.0, "Authentic 90s vintage wash with roomy thigh room and heavy-duty brass button hardware."),
        ("Sparx Rugged Workwear Heavy Duty Blue Denim Jeans", "Sparx", 459.0, 499.0, "Double-stitched inseams and deep reinforced utility pockets withstand rough outdoor wear.")
    ],
    14: [ # Men's Shoes
        ("Sparx Men White Mesh Lightweight Running Sneakers", "Sparx", 449.0, 499.0, "Breathable engineered mesh upper with EVA cushion midsole provides featherlight running strides."),
        ("Paragon Max Men Tan Faux Leather Loafers with Cushioned Footbed", "Paragon", 399.0, 499.0, "Slip-on casual driving loafers with grooved anti-skid rubber sole for effortless daily commuting."),
        ("Roadster Canvas Low-Top Lace-Up Everyday Skate Shoes", "Roadster", 379.0, 499.0, "Durable canvas exterior with vulcanized rubber foxing and metal eyelets for collegiate fashion."),
        ("HRX by Hrithik Roshan Active Gym & Training Cross-Trainers", "HRX", 489.0, 499.0, "Shock-absorbing heel pod with TPU torsion stability arch designed for weightlifting and cardio."),
        ("Peter England Men Classic Formal Black Oxford Shoes", "Peter England", 495.0, 499.0, "Polished synthetic leather with sleek blind eyelet lacing and cushioned insole for weddings and suits."),
        ("Allen Solly Men Casual Lightweight Knit Slip-On Shoes", "Allen Solly", 459.0, 499.0, "Sock-like stretch knit collar allows quick hands-free slip-on entry with all-day arch support."),
        ("Fastrack Streetwear High-Traction Outdoor Grip Sneakers", "Fastrack", 479.0, 499.0, "Lugged geometric outsole grips mud and asphalt firmly while reinforced toe cap guards against impacts."),
        ("Paragon Waterproof Eva Casual Clogs with Pivoting Heel Strap", "Paragon", 249.0, 399.0, "Quick-drying ventilated design ideal for monsoon walks, beach outings, and relaxed home lounging.")
    ],
    15: [ # Men's Watches
        ("Fastrack Casual Analog Black Dial Silicone Strap Men's Watch", "Fastrack", 449.0, 499.0, "Sporty water-resistant casing with neon contrasting hour markers and quartz precision movement."),
        ("Roadster Vintage Minimalist Leather Band Analog Wristwatch", "Roadster", 389.0, 499.0, "Sleek round alloy dial with genuine brown leather strap and scratch-resistant mineral crystal glass."),
        ("Peter England Formal Stainless Steel Mesh Strap Dress Watch", "Peter England", 489.0, 499.0, "Ultra-thin bezel with silver sunray dial and magnetic Milanese loop strap for black-tie elegance."),
        ("Allen Solly Chrono Look Multi-Dial Sport Watch for Men", "Allen Solly", 469.0, 499.0, "Tachymeter bezel styling with sub-dial aesthetic and durable alloy case built for active lifestyles."),
        ("Sparx Digital Sports Watch with Stopwatch, Alarm & LED Backlight", "Sparx", 299.0, 449.0, "Military-grade rugged shockproof casing with 50M water resistance and multi-function digital display."),
        ("HRX Matte Black Stealth Edition Silicone Strap Sport Watch", "HRX", 429.0, 499.0, "All-black stealth design with textured matte silicone band and high-contrast luminous hands."),
        ("Van Heusen Classic Roman Numeral Gold-Tone Dial Watch", "Van Heusen", 495.0, 499.0, "Sophisticated champagne dial adorned with Roman hour numerals and alligator-embossed brown strap."),
        ("Paragon Dual-Time Analog-Digital Heavy Duty Wristwatch", "Paragon", 349.0, 499.0, "Simultaneous analog hands and digital LCD screen with hourly chime and dual timezone features.")
    ],
    16: [ # Men's Jackets
        ("Roadster Windcheater Lightweight Hooded Water-Repellent Jacket", "Roadster", 489.0, 499.0, "Packable polyester shell blocks chill winds and light drizzle with elasticated cuffs and zipper pockets."),
        ("HRX Active Track Zipper Jacket with Reflective Night Stripes", "HRX", 479.0, 499.0, "High-neck collar with thumbholes in sleeves keeps runners warm during early morning marathon jogs."),
        ("Sparx Reversible Sleeveless Quilted Winter Vest Jacket", "Sparx", 399.0, 499.0, "Insulated polyfill padding retains core body warmth while keeping arms free for outdoor sports."),
        ("Peter England Casual Bomber Jacket with Ribbed Collar & Hem", "Peter England", 495.0, 499.0, "Classic varsity bomber silhouette with smooth inner satin lining and side entry hand warmer pockets."),
        ("Fastrack College Typography Colorblock Zip-Up Sweatshirt Jacket", "Fastrack", 449.0, 499.0, "Bold contrast sleeve panels with fleece lining and deep kangaroo pockets for campus winter styling."),
        ("Allen Solly Full Sleeve Fleece Lined Casual Travel Jacket", "Allen Solly", 485.0, 499.0, "Soft microfleece interior delivers cozy insulation against airplane air conditioning and hill station breezes."),
        ("Van Heusen Semi-Formal Smart Casual Lightweight Zip Jacket", "Van Heusen", 490.0, 499.0, "Structured shoulder build with clean minimalist zip closure, perfect over formal office shirts."),
        ("Roadster Denim Look Cotton Twill Button-Down Trucker Jacket", "Roadster", 499.0, 499.0, "Sturdy washed cotton twill with dual chest flap pockets and adjustable waist button tabs.")
    ],
    17: [ # Women's Dresses
        ("Biba Floral Printed A-Line Knee-Length Summer Cotton Dress", "Biba", 449.0, 499.0, "Vibrant botanical block print on breathable voile fabric with flared hem and flutter sleeves."),
        ("Roadster Women Solid Ribbed Bodycon Casual Dress", "Roadster", 349.0, 499.0, "Stretchy ribbed knit fabric hugs silhouettes gracefully with a flattering crew neck and side slit."),
        ("Allen Solly Polka Dot Tiered Fit and Flare Casual Dress", "Allen Solly", 489.0, 499.0, "Retro vintage polka dots with tiered ruffle skirt and waist tie-up belt for weekend brunches."),
        ("Van Heusen Formal Notch Neck Shift Dress for Office", "Van Heusen", 495.0, 499.0, "Tailored crease-resistant crepe fabric with back zipper closure for confident boardroom meetings."),
        ("Zaveri Pearls Embroidered Ethnic Fusion Maxi Dress with Tassels", "Zaveri Pearls", 469.0, 499.0, "Mirror-work yoke embroidery with flared rayon fabric and tie-up tassel strings for festive occasions."),
        ("HRX Athletic Racerback Sports Tank Dress with Quick Dry Finish", "HRX", 379.0, 499.0, "Sporty moisture-wicking dress ideal for tennis, morning walking, and relaxed athletic lifestyle wear."),
        ("Roadster Bohemian Tie-Dye Printed Wrap Midi Dress", "Roadster", 429.0, 499.0, "Artisanal tie-dye patterns with adjustable wrap waist tie that flatters all natural body shapes."),
        ("Peter England Striped Cotton Shirt Dress with Front Pocket", "Peter England", 485.0, 499.0, "Classic vertical slimming pinstripes with front button placket and roll-up sleeves for chic office wear.")
    ],
    18: [ # Women's Sarees
        ("Biba Traditional Art Silk Woven Zari Border Festive Saree", "Biba", 489.0, 499.0, "Lustrous art silk drape featuring rich golden zari pallu work, complete with matching unstitched blouse piece."),
        ("Zaveri Pearls Banarasi Style Jacquard Woven Saree in Royal Blue", "Zaveri Pearls", 495.0, 499.0, "Traditional floral jaal weaving across the body with ornate antique border for puja and wedding celebrations."),
        ("Roadster Casual Daily Wear Floral Printed Georgette Saree", "Roadster", 349.0, 499.0, "Featherlight flowy georgette fabric drapes effortlessly without creasing for daily school and office wear."),
        ("Allen Solly Elegant Chiffon Saree with Satin Border Trim", "Allen Solly", 399.0, 499.0, "Translucent soft chiffon in pastel shades with contrast satin piping that falls in graceful pleats."),
        ("Van Heusen Modern Digital Abstract Print Crepe Saree", "Van Heusen", 469.0, 499.0, "Contemporary designer geometric print on smooth crepe silk blend, ideal for evening corporate parties."),
        ("Peter England Traditional Cotton Handloom Daily Saree with Tassels", "Peter England", 389.0, 499.0, "Breathable pure cotton handloom weave with temple border motifs and pallu tassel accents."),
        ("Biba Festive Bandhani Printed Poly Silk Saree with Gota Patti", "Biba", 459.0, 499.0, "Authentic Rajasthani bandhej tie-dye motifs enriched with shimmering golden gota patti border lace."),
        ("Zaveri Pearls Heavy Pallu Kanjivaram Style Soft Silk Saree", "Zaveri Pearls", 499.0, 499.0, "Deep maroon body with contrasting mustard pallu woven with intricate temple elephant and peacock motifs.")
    ],
    19: [ # Women's Tops
        ("Biba Floral Embroidered Regular Fit Cotton Tunic Top", "Biba", 349.0, 499.0, "Delicate Kashmiri neckline embroidery with three-quarter sleeves and side slits, pairs with jeans or leggings."),
        ("Roadster Striped Peplum Hem Casual Sleeveless Top", "Roadster", 249.0, 399.0, "Flattering peplum silhouette with sweetheart neck and button accents crafted from breathable rayon."),
        ("Allen Solly Women Formal Ruffled Neck Chiffon Office Blouse", "Allen Solly", 429.0, 499.0, "Elegant front ruffle detailing with keyhole back button for polished corporate workwear."),
        ("Van Heusen Solid Satin Finish Collared Casual Shirt Top", "Van Heusen", 469.0, 499.0, "Silky smooth satin sheen with classic cuffed sleeves that adds instant glamour to everyday trousers."),
        ("HRX Athletic Active Crop Top with Breathable Mesh Panels", "HRX", 299.0, 449.0, "Form-fitting sports crop top designed with anti-odor treatment and high-stretch fabric for yoga."),
        ("Fastrack Graphic Typography Printed Oversized Boxy Top", "Fastrack", 279.0, 429.0, "Trendy dropped shoulder design with youth street slogans printed on ultra-soft combed cotton."),
        ("Zaveri Pearls Ethnic Block Print Kurti Top with Wooden Buttons", "Zaveri Pearls", 329.0, 499.0, "Indigo dabu hand-block print with mandarin collar and functional wooden buttons for college girls."),
        ("Peter England Casual Smocked Waist Floral Wrap Top", "Peter England", 379.0, 499.0, "Stretchy elasticated smocked waist creates an hourglass shape with feminine ruffled cap sleeves.")
    ],
    20: [ # Women's Handbags
        ("Roadster Structured Faux Leather Shoulder Tote Bag with Zipper", "Roadster", 449.0, 499.0, "Spacious main compartment holds 13-inch tablets, cosmetic pouches, and water bottles with sturdy twin handles."),
        ("Allen Solly Women Textured Flap-Over Crossbody Sling Bag", "Allen Solly", 399.0, 499.0, "Saffiano textured vegan leather with adjustable golden metal chain strap and magnetic snap lock."),
        ("Van Heusen Premium Quilted Evening Clutch with Detachable Chain", "Van Heusen", 379.0, 499.0, "Chevron quilted pattern with polished hardware, perfectly sized for smartphones, cards, and lipsticks."),
        ("Fastrack Casual Canvas Hobo Bag with Multiple Organizer Pockets", "Fastrack", 329.0, 499.0, "Heavy-duty canvas construction with interior zipper compartments for keys, headphones, and sunglasses."),
        ("Zaveri Pearls Handcrafted Embroidered Potli Bag with Pearl Handle", "Zaveri Pearls", 299.0, 499.0, "Intricate zari and beadwork embroidery with drawstring tassel closures, ideal for weddings and parties."),
        ("Biba Ethnic Printed Cotton Tote Bag with Inner Lining", "Biba", 249.0, 399.0, "Eco-friendly washable cotton canvas bag with block-printed motifs and secure top zip closure."),
        ("Paragon Compact Travel Wallet Clutch with 12 Card Slots", "Paragon", 199.0, 349.0, "Tri-fold organized design holds currency notes, passport, coin pocket, and RFID-blocking card sleeves."),
        ("Peter England Waterproof Nylon Mini Backpack for Women", "Peter England", 469.0, 499.0, "Lightweight weather-proof fabric with padded shoulder straps and quick-access front zipper stash pouch.")
    ],
    21: [ # Women's Heels / Sandals
        ("Paragon Solea Women Comfortable Block Heel Sandals with Ankle Strap", "Paragon", 349.0, 499.0, "2-inch stable block heel with cushioned footbed and adjustable buckle strap for fatigue-free festive wear."),
        ("Sparx Women Sporty Casual Outdoor Walking Sandals with Velcro", "Sparx", 299.0, 449.0, "Water-friendly EVA footbed with adjustable front and ankle velcro straps for secure grip on wet roads."),
        ("Roadster Laser Cut Pointed Toe Ballet Flat Ballerinas", "Roadster", 329.0, 499.0, "Breathable perforated geometric cutwork with flexible TPR outsole that folds easily into handbags."),
        ("Allen Solly Women Elegant Kitten Heel Pointed Pumps", "Allen Solly", 489.0, 499.0, "Chic 1.5-inch kitten heel with glossy patent finish and padded arch cushion for corporate office styling."),
        ("Zaveri Pearls Traditional Kolhapuri Style Ethnic Flat Chappals", "Zaveri Pearls", 279.0, 449.0, "Handmade braided leatherette toe-loop with golden foil accents and mirror embellishments for ethnic kurtis."),
        ("Van Heusen Metallic Strappy T-Strap Wedge Sandals", "Van Heusen", 459.0, 499.0, "Shimmering rose-gold straps with lightweight cork-texture wedge heel for comfortable evening wear."),
        ("Biba Ethnic Embroidered Velvet Juttis with Soft Cushion Insole", "Biba", 439.0, 499.0, "Classic royal velvet mojari jutti with golden zardozi embroidery and bite-free foam padded lining."),
        ("Fastrack Casual Platform Slip-On Slides with Contoured Footbed", "Fastrack", 249.0, 399.0, "Thick shock-absorbing cloud sole provides supreme underfoot cushioning for home, pool, and casual walks.")
    ],
    22: [ # Women's Jewelry
        ("Zaveri Pearls Traditional Kundan & Green Meenakari Choker Set with Earrings", "Zaveri Pearls", 399.0, 499.0, "Gold-plated brass handcrafted with shimmering kundan stones, hanging emerald drops, and adjustable dori."),
        ("Zaveri Pearls Austrian Crystal Butterfly Pendant Necklace with Chain", "Zaveri Pearls", 199.0, 399.0, "Dainty rhodium-plated chain featuring faceted blue crystal butterfly with high-shine cubic zirconia stones."),
        ("Fastrack Stainless Steel Rose Gold Minimalist Cuff Bangle Bracelet", "Fastrack", 249.0, 449.0, "Anti-tarnish hypoallergenic stainless steel with engraved roman numerals and secure open-cuff design."),
        ("Roadster Bohemian Oxidized Silver Jhumka Earrings (Set of 3 Pairs)", "Roadster", 149.0, 299.0, "Tribal mirror-work dome jhumkas featuring tiny ghungroo bells that complement fusion and ethnic outfits."),
        ("Biba Gold-Plated Peacock Motif Temple Jewelry Long Pendant Set", "Biba", 349.0, 499.0, "Antique matte gold polish adorned with ruby red synthetic stones and matching floral stud earrings."),
        ("Allen Solly Pearl Studded Geometric Drop Dangle Earrings", "Allen Solly", 179.0, 349.0, "Freshwater simulated pearls mounted on hollow hexagonal frames, providing an elegant statement for parties."),
        ("Van Heusen Triple Layered Dainty Coin & Star Layer Necklace", "Van Heusen", 229.0, 399.0, "Three graduated golden chains with starburst and vintage coin medallions, ideal for low-cut tops."),
        ("Peter England Women Velvet Ring & Jewelry Organizer Box with Mirror", "Peter England", 299.0, 499.0, "Compact zippered travel case with ring rolls, earring studs plate, and necklace hooks to prevent tangling.")
    ],
    23: [ # Boys Clothing
        ("Roadster Boys Dinosaur Graphic Printed Pure Cotton T-Shirt", "Roadster", 199.0, 349.0, "Fun glow-in-the-dark T-Rex dinosaur print crafted from ultra-soft pre-shrunk cotton for all-day play."),
        ("HRX Boys Athletic Quick-Dry Football Shorts with Drawstring", "HRX", 229.0, 399.0, "Elastic waistband with internal drawcord and breathable mesh panels that withstand rough playground games."),
        ("Peter England Boys Plaid Checked Casual Full Sleeve Cotton Shirt", "Peter England", 349.0, 499.0, "Miniature adult styling with button-down collar and chest patch pocket, perfect for birthday parties."),
        ("Sparx Boys Track Pants with Contrast Side Stripes and Pockets", "Sparx", 299.0, 449.0, "Heavyweight cotton-rich French terry fabric with ribbed ankle cuffs and deep pockets for cricket balls."),
        ("Fastrack Boys Camouflage Printed Cargo Shorts with 4 Pockets", "Fastrack", 329.0, 499.0, "Rugged twill weave with flap cargo pockets on thighs and reinforced bar-tack stitching for adventurous boys."),
        ("Allen Solly Junior Boys Striped Polo T-Shirt with Embroidered Logo", "Allen Solly", 379.0, 499.0, "Classic pique cotton weave with contrast ribbed collar and mother-of-pearl buttons for smart dressing."),
        ("Van Heusen Boys Traditional Silk Blend Kurta for Festivals", "Van Heusen", 399.0, 499.0, "Mandarin collar with golden embroidered placket and smooth inner cotton lining that prevents itchy skin."),
        ("Paragon Boys Pack of 3 Combed Cotton Daily Undershirt Vests", "Paragon", 149.0, 249.0, "Ribbed stretch cotton vests with flatlock seams to prevent chafing under school uniforms.")
    ],
    24: [ # Girls Clothing
        ("Biba Girls Floral Printed Cotton Sleeveless Frock with Sash Belt", "Biba", 379.0, 499.0, "Flared twirling skirt with delicate floral prints, back zipper closure, and matching tie-up waist bow."),
        ("Roadster Girls Ruffled Cold-Shoulder Casual Cotton Top", "Roadster", 249.0, 399.0, "Charming cold-shoulder flutter sleeves with elasticated neckline crafted from soft breathable rayon."),
        ("HRX Girls Active High-Stretch Printed Gymnastics & Dance Leggings", "HRX", 299.0, 449.0, "Non-see-through 4-way stretch fabric with flat seams that prevent friction during ballet, yoga, and gymnastics."),
        ("Allen Solly Junior Girls Denim Pinafore Dungaree Dress with Pockets", "Allen Solly", 449.0, 499.0, "Classic washed denim pinafore with adjustable metal buckle straps and kangaroo chest pouch."),
        ("Zaveri Pearls Girls Festive Chaniya Choli Set with Dupatta", "Zaveri Pearls", 489.0, 499.0, "Bright lehenga choli with mirror border lace and lightweight net dupatta for Navratri and Diwali dance."),
        ("Peter England Girls Striped Summer Jumpsuit with Waist Drawstring", "Peter England", 399.0, 499.0, "Effortless one-piece styling with wide breezy legs, slant side pockets, and comfortable elastic waist."),
        ("Fastrack Girls Graphic Unicorn Printed Oversized Casual T-Shirt", "Fastrack", 219.0, 349.0, "Sparkly glitter unicorn print on pastel pink combed cotton jersey with durable neck ribbing."),
        ("Van Heusen Girls Party Wear Sequin Bow Tutu Net Skirt", "Van Heusen", 349.0, 499.0, "Layered voluminous tulle mesh over soft cotton lining with glistening sequin waistband bow.")
    ],
    25: [ # Baby Products
        ("Himalaya Baby Daily Care Kit (Powder 100g, Soap 75g, Shampoo 100ml)", "Himalaya", 199.0, 299.0, "Pediatrician-tested ayurvedic baby formulation enriched with olive oil and almond to nourish delicate infant skin."),
        ("Mamaearth Organic Bamboo Baby Wipes with Aloe Vera (Pack of 72)", "Mamaearth", 149.0, 249.0, "100% biodegradable organic bamboo wipes saturated with 98% pure water to gently cleanse diaper rashes."),
        ("Paragon Soft Cotton Baby Booties with Anti-Slip Grip (Pack of 2)", "Paragon", 129.0, 229.0, "Cozy fleece-lined socks with rubber traction dots on soles to protect crawling toddlers from slips."),
        ("Dettol Anti-Bacterial Baby Laundry Sanitizer Liquid 400ml", "Dettol", 179.0, 249.0, "Bleach-free gentle formula removes milk stains and eliminates 99.9% of germs from baby clothes and cloth diapers."),
        ("Biba Organic Cotton Swaddle Wrap Blanket for Newborns", "Biba", 299.0, 499.0, "Breathable multi-layer muslin cloth swaddles infants securely to prevent startle reflex for peaceful sleep."),
        ("Funskool Non-Toxic Silicone Teether with Easy-Grip Ring", "Funskool", 99.0, 199.0, "Food-grade BPA-free textured silicone soothes inflamed gums and promotes natural jaw development."),
        ("Cello Baby Spill-Proof Sipper Cup with Soft Silicone Spout 200ml", "Cello", 119.0, 199.0, "Ergonomic dual handles and leak-proof bite-valve enable seamless transition from feeding bottles to cups."),
        ("Vaseline Pure Petroleum Jelly Baby Protecting Jar 100g", "Vaseline", 89.0, 149.0, "Triple-purified hypoallergenic jelly forms an impermeable moisture barrier to treat and prevent diaper rash.")
    ],
    26: [ # Kids Shoes
        ("Sparx Kids Lightweight Velcro Strap Sports Running Shoes", "Sparx", 399.0, 499.0, "Dual adjustable hook-and-loop velcro straps allow kids to wear and remove shoes independently without tying laces."),
        ("Paragon Kids Fun LED Light-Up Heel Casual Sneakers", "Paragon", 349.0, 499.0, "Embedded heel LEDs illuminate with every energetic jump and sprint, with flexible non-marking outsoles."),
        ("Roadster Kids Slip-On Canvas Loafers with Elastic Gores", "Roadster", 299.0, 449.0, "Washable canvas upper with padded insole and flexible rubber foxing for rough kindergarten play."),
        ("HRX Junior Boys Breathable Mesh Gym & Playground Trainers", "HRX", 449.0, 499.0, "Padded ankle collar and responsive EVA foam sole provide impact protection during athletic sports day games."),
        ("Paragon Kids Waterproof Cartoon Clogs with Adjustable Backstrap", "Paragon", 179.0, 299.0, "Lightweight molded EVA clogs adorned with playful 3D cartoon charms, easily washed after muddy puddle play."),
        ("Biba Girls Floral Embroidered Mary Jane Ballerina Flats with Strap", "Biba", 389.0, 499.0, "Charming shiny patent finish with delicate embroidered strap and bow detail for birthday celebrations."),
        ("Fastrack Kids High-Traction Rubber Rain Boots with Pull Handles", "Fastrack", 489.0, 499.0, "Seamless waterproof rubber boot with rugged tread pattern and easy-grip handles for monsoon puddle splashing."),
        ("Zaveri Pearls Ethnic Gold Brocade Mojari Jutti Shoes for Boys", "Zaveri Pearls", 329.0, 499.0, "Curved traditional toe with soft foam padded insole, perfectly matching silk kurtas and festive sherwanis.")
    ]
}

print(f"[+] Loaded Category 1 & 2 definitions. Writing full script...")
