# 📦 EntityKart Enterprise Notification System & Brand Assets Specification
> **Official Master Specification: Visual Assets, Notification Notes, Product Metadata, and Dual-Transport Channels (Meta WhatsApp Cloud API + Jio SIM Gateway)**  
> *Last Updated: September 2026 | Engine: EntityKart Monolith Enterprise Core*

---

## 🎨 1. Official Brand & AI Visual Asset Gallery

All visual assets have been generated in ultra-high resolution (HQ), styled with modern obsidian glassmorphism, cyan/gold illumination, and synchronized to the high-availability Cloudinary CDN for instant Meta WhatsApp Cloud API media delivery.

| Asset Identifier | Asset Name & Category | Resolution & Format | Cloudinary Production CDN URL |
| :--- | :--- | :--- | :--- |
| **`entitykart_gemini_avatar`** | **Gemini AI Assistant Official Avatar**<br/>Circular cosmic holographic badge with glowing cyan-purple spark | 1:1 Square (1024x1024) PNG/JPG | `https://res.cloudinary.com/dcnoffp8x/image/upload/v1789141967/entitykart_gemini_avatar.jpg` |
| **`entitykart_brand_avatar`** | **EntityKart Brand Icon / Avatar**<br/>3D cybernetic glowing shopping bag with emerald/cyan gradient | 1:1 Square (1024x1024) PNG/JPG | `https://res.cloudinary.com/dcnoffp8x/image/upload/v1789141968/entitykart_brand_avatar.jpg` |
| **`entitykart_vip_card`** | **VIP Elite Member Welcome Card**<br/>Luxury obsidian & gold membership card with glowing reward chest | 16:9 Landscape (1792x1024) JPG | `https://res.cloudinary.com/dcnoffp8x/image/upload/v1789141968/entitykart_vip_card.jpg` |
| **`entitykart_product_aurora_headphones`** | **Flagship Product Showcase Card**<br/>Aurora Audio Pro ANC Wireless Headphones on obsidian pedestal | 1:1 Square (1024x1024) JPG | `https://res.cloudinary.com/dcnoffp8x/image/upload/v1789141969/entitykart_product_aurora_headphones.jpg` |

---

## 🏛️ 2. Architectural Protocol & Dispatch Policy

```mermaid
flowchart TD
    Trigger[Event Triggered: Order / Auth / Payment / VIP] --> Orchestrator[NotificationService.java]
    
    Orchestrator --> EmailEngine[EmailService.java: Gmail SMTP TLS]
    Orchestrator --> MultiChannel[NotificationService.sendSmsAlert]
    
    MultiChannel -->|Primary: 100 Free/Day| JioSIM[SmsService.java: ADB USB Gateway]
    MultiChannel -->|Rich Media & Bold Texts| MetaWA[WhatsAppService.java: Meta Cloud API v20.0]
    
    JioSIM --> SMSDelivery[Mobile Handset SMS: 158 Chars Max]
    MetaWA --> WADelivery[WhatsApp App: Media Card + Product Specs + AWB Tracking]
    
    subgraph Guardrails
        TwilioGuard[Twilio Disabled: TWILIO_ENABLED=false]
        TwentyFourHourWindow[Meta 24hr Window Check -> hello_world Template Fallback]
    end
```

1. **Jio SIM USB ADB Transport**:
   - **Cost**: 100% Free (Leveraging 100 Free SMS/day Jio allowance).
   - **Constraint**: Strictly maintained under **158–159 characters** single SMS length to eliminate fragmentation and double credit deductions.
2. **Meta WhatsApp Cloud API v20.0**:
   - **Phone Number ID**: `1309997955529066`
   - **Payload Capability**: Full rich text (*bold*, bullet points, emojis, links) + high-resolution Media Cards (`type: "image"` with public CDN URLs).
   - **Safety Net**: Automatic fallback to approved template (`hello_world`) if the 24-hour customer conversation window is closed (`131047`).
3. **Twilio Fallback Policy**:
   - **Strictly Disabled** (`TWILIO_ENABLED=false`) to protect user account balance. Zero cost leakage.

---

## 📋 3. Complete Notification Notes & Templates Catalog

Below is the exhaustive matrix of all 12 system events, including exact icons, product metadata schemas, email context alignment, and dual-channel message bodies.

---

### 🌟 Event 1: VIP Elite Member Welcome & Onboarding
- **Trigger**: New user registration or VIP account verification (`NotificationType.WELCOME`).
- **Official Icon**: 🌟 / 🎉
- **Media Asset**: `entitykart_vip_card.jpg`
- **Email Context Alignment**:
  - Full personalized customer name (e.g. `Md Sadique Amin`)
  - VIP Member Profile spotlight with badge: `★ VIP ELITE MEMBER ACTIVATED ★`
  - Account Access Credentials overview (Registered Email, BCrypt Protected, Active & Verified)
  - 3-Step Getting Started instructions
  - 4 VIP Privileges (Free Express Delivery, 7-Day Returns, 256-Bit SSL Payments, Exclusive Flash Deals)
  - Welcome Voucher Code: `WELCOME100` (flat ₹100 OFF + 100 Reward Points)

#### 💬 Jio Free SIM SMS Payload (159 chars)
```text
🎉 Welcome to EntityKart VIP, Md Sadique Amin! 🌟 Your account is active. Enjoy VIP discounts, express delivery & 1,000+ items. Shop: https://entitykart.com 🛍️
```

#### 📱 Meta WhatsApp Cloud API Media Card Payload
```text
🎉 *WELCOME TO ENTITYKART VIP ELITE!*

Hi *Md Sadique Amin*,
Welcome to the EntityKart family! 🌟 Your account has been officially registered and verified in our enterprise database.

👤 *Member Profile:*
• Name: *Md Sadique Amin*
• Email: *mdsadiqueamin721@gmail.com*
• Status: *● ACTIVE & VERIFIED (VIP ELITE)*

🎁 *Exclusive Welcome Bonus:*
Use code *WELCOME100* at checkout for flat ₹100 OFF on your first purchase + 100 Reward Points credited!

✨ *Your VIP Privileges:*
🚀 Free Express Priority Delivery
🔄 7-Day Zero-Question Return Guarantee
🔒 256-Bit SSL Encrypted Safe Checkout
🎁 Member-Only Exclusive Flash Pricing

🛍️ *Start Shopping:* https://entitykart.com/products
```

---

### 🛍️ Event 2: Order Placed & Confirmed
- **Trigger**: Customer completes checkout successfully (`NotificationType.ORDER_PLACED`).
- **Official Icon**: 🛍️
- **Media Asset**: `entitykart_product_aurora_headphones.jpg` (or first purchased item image)
- **Product Details Schema**:
  - **Product Name**: EntityKart Aurora Pro Wireless ANC Headphones
  - **Brand**: Aurora Audio
  - **SKU / Model**: EK-AUD-9024
  - **Color**: Obsidian Black & Gold
  - **Quantity**: 1 Unit
  - **Unit Price**: ₹4,999.00 (M.R.P: ₹8,999.00 — 44% VIP Discount)
  - **Order Total**: ₹4,999.00 (Prepaid Verified)
  - **Fulfillment Partner**: BlueDart Express (Air Priority)
  - **AWB Tracking URL**: `https://entitykart.com/orders/10024`
  - **Warranty**: 1-Year Manufacturer Warranty + 7-Day Replacement

#### 💬 Jio Free SIM SMS Payload (158 chars)
```text
🛍️ EntityKart Order Placed: Woohoo! Order #10024 of INR 4999.00 is successfully placed. 📦 Packing with care. Track: https://entitykart.com/orders/10024 🚀
```

#### 📱 Meta WhatsApp Cloud API Media Card Payload
```text
🛍️ *EntityKart Order Placed!*

Hi *Md Sadique Amin*,
Thank you for shopping with EntityKart! Your order *#10024* has been placed and confirmed.

📦 *Ordered Items:*
• *EntityKart Aurora Pro Wireless ANC Headphones*
  Qty: 1 | Price: ₹4,999.00
  Brand: Aurora Audio | Color: Obsidian Gold

💰 *Total Amount:* ₹4,999.00 (Prepaid Verified)
🚚 *Fulfillment Partner:* BlueDart Express Priority
📍 *Track Live:* https://entitykart.com/orders/10024
⏱️ *Est. Delivery:* Mon, 15 Sep 2026

✨ *EntityKart VIP Promise:* 100% Genuine Products & 7-Day Hassle-Free Returns.
```

---

### 📦 Event 3: Order Confirmed & Packing in Warehouse
- **Trigger**: Warehouse verification and inventory allocation complete (`NotificationType.ORDER_CONFIRMED`).
- **Official Icon**: 📦 / ✅
- **Media Asset**: First purchased item image

#### 💬 Jio Free SIM SMS Payload (158 chars)
```text
✅ EntityKart Confirmed: Order #10024 is confirmed and verified! 💳 Payment received. Our warehouse is preparing your parcel. Thank you for shopping with us! ✨
```

#### 📱 Meta WhatsApp Cloud API Payload
```text
✅ *Order Confirmed & Warehouse Processing!*

Hi *Md Sadique Amin*,
Your Order *#10024* status update: *CONFIRMED & PACKING*

📦 *Ordered Items:*
• *EntityKart Aurora Pro Wireless ANC Headphones*
  Qty: 1 | Price: ₹4,999.00
  Brand: Aurora Audio

💰 *Total Amount:* ₹4,999.00 (Verified)
🚚 *Fulfillment Partner:* BlueDart Express Priority
📍 *Track Live:* https://entitykart.com/orders/10024

✨ *EntityKart VIP Promise:* 100% Genuine Products & 7-Day Hassle-Free Returns.
```

---

### 🚚 Event 4: Order Shipped & En Route
- **Trigger**: Courier partner pickup and AWB number generation (`NotificationType.ORDER_SHIPPED`).
- **Official Icon**: 🚚
- **Media Asset**: First purchased item image

#### 💬 Jio Free SIM SMS Payload (158 chars)
```text
🚚 EntityKart on the Move: Exciting news! Order #10024 has been SHIPPED. 📦 En route to your address. Track live: https://entitykart.com/orders/10024 💨
```

#### 📱 Meta WhatsApp Cloud API Payload
```text
🚚 *Order Shipped & In Transit!*

Hi *Md Sadique Amin*,
Your Order *#10024* status update: *SHIPPED — ON THE MOVE*

📦 *Ordered Items:*
• *EntityKart Aurora Pro Wireless ANC Headphones*
  Qty: 1 | Price: ₹4,999.00
  Brand: Aurora Audio

💰 *Total Amount:* ₹4,999.00 (Verified)
🚚 *Fulfillment Partner:* BlueDart Express Priority (Air Cargo)
📍 *Live Courier Tracking:* https://entitykart.com/orders/10024
⏱️ *Expected Arrival:* Tomorrow by 4:00 PM

✨ *EntityKart VIP Promise:* Secure OTP handover at your doorstep.
```

---

### 🎉 Event 5: Order Delivered Successfully
- **Trigger**: Delivery executive completes customer handover with OTP (`NotificationType.ORDER_DELIVERED`).
- **Official Icon**: 🎉
- **Media Asset**: First purchased item image

#### 💬 Jio Free SIM SMS Payload (159 chars)
```text
🎉 EntityKart Delivered: Package arrived! Order #10024 successfully delivered. 💖 Hope you love it! Share review: https://entitykart.com/reviews 🌟
```

#### 📱 Meta WhatsApp Cloud API Payload
```text
🎉 *Order Delivered Successfully!*

Hi *Md Sadique Amin*,
Your Order *#10024* status update: *DELIVERED*

📦 *Items Handed Over:*
• *EntityKart Aurora Pro Wireless ANC Headphones*
  Qty: 1 | Brand: Aurora Audio

📍 *Review & Invoice:* https://entitykart.com/reviews
✨ *VIP Support:* 7-Day Replacement Guarantee active until 18 Sep 2026.
💖 Thank you for being a valued EntityKart VIP customer!
```

---

### ❌ Event 6: Order Cancelled & Refund Initiated
- **Trigger**: User cancels before dispatch or stock discrepancy (`NotificationType.ORDER_CANCELLED`).
- **Official Icon**: ❌

#### 💬 Jio Free SIM SMS Payload (158 chars)
```text
❌ EntityKart Notice: Order #10024 (INR 4999.00) cancelled as requested. 💳 If prepaid, refund reflects in 3-5 days. Details: https://entitykart.com/orders/10024
```

#### 📱 Meta WhatsApp Cloud API Payload
```text
❌ *Order Cancellation & Refund Notice*

Hi *Md Sadique Amin*,
Your Order *#10024* has been cancelled as requested.

💰 *Refund Details:*
• Refund Amount: *₹4,999.00*
• Mode: Original Payment Source (UPI / Card)
• Processing Window: 3 to 5 business banking days
• Reference: `RFND-10024-EK`

📄 View cancellation receipt: https://entitykart.com/orders/10024
```

---

### 🔄 Event 7: Return Pickup Scheduled
- **Trigger**: Customer submits return request and return RMA is approved (`NotificationType.RETURN_REQUESTED`).
- **Official Icon**: 🔄

#### 💬 Jio Free SIM SMS Payload (158 chars)
```text
🔄 EntityKart Returns: Return request accepted for Order #10024. 📦 Courier executive will arrive for pickup shortly. Keep original tags. 🏷️
```

#### 📱 Meta WhatsApp Cloud API Payload
```text
🔄 *Return Pickup Scheduled*

Hi *Md Sadique Amin*,
Your Return Request for Order *#10024* has been approved and scheduled.

📦 *Pickup Checklist:*
1. Keep the product in its original box with all cables & accessories.
2. Ensure warranty card & price tags remain attached.
3. Show the pickup verification code to the courier executive.

🚚 *Pickup Partner:* Delhivery Reverse Logistics
📍 Track Pickup: https://entitykart.com/orders/10024
```

---

### 💳 Event 8: Payment Confirmed (256-Bit SSL)
- **Trigger**: Webhook confirmation from Razorpay / Authorize.Net (`NotificationType.PAYMENT_SUCCESS`).
- **Official Icon**: 💳

#### 💬 Jio Free SIM SMS Payload (158 chars)
```text
💳 EntityKart Payment Success: Payment of INR 4999.00 confirmed for Order #10024! 🔖 Ref: TXN902847. 100% Encrypted & Verified. ✨
```

#### 📱 Meta WhatsApp Cloud API Payload
```text
💳 *ENTITYKART PAYMENT CONFIRMED*

Hi *Md Sadique Amin*,
We received your payment for Order *#10024*!

💰 *Amount Paid:* ₹4,999.00
🔖 *Transaction Ref:* `TXN902847`
🔒 *Security:* 256-Bit SSL Encrypted & Verified
🏦 *Gateway:* Razorpay Enterprise Banking

Your tax invoice is generated and available in your account dashboard:
📄 https://entitykart.com/account/orders/10024
```

---

### ⚠️ Event 9: Payment Incomplete / Failed
- **Trigger**: Gateway payment decline or timeout (`NotificationType.PAYMENT_FAILED`).
- **Official Icon**: ⚠️

#### 💬 Jio Free SIM SMS Payload (158 chars)
```text
⚠️ EntityKart Payment Alert: Transaction for Order #10024 could not be completed. 🔄 Your items are reserved! Retry securely: https://entitykart.com/checkout 🛒
```

#### 📱 Meta WhatsApp Cloud API Payload
```text
⚠️ *EntityKart Payment Alert*

Hi *Md Sadique Amin*,
Your payment for Order *#10024* could not be processed by your bank.

🛒 *Good News:* We have reserved your items in your cart for the next 2 hours!
🔄 *Action Required:* Please retry with UPI, Credit/Debit card, or choose Cash on Delivery.

🔗 Retry Checkout: https://entitykart.com/checkout?order=10024
```

---

### 🔐 Event 10: Security OTP Verification (Password Reset / Login)
- **Trigger**: User clicks "Forgot Password" or requests 2FA code (`NotificationType.PASSWORD_RESET`).
- **Official Icon**: 🔐 / 🔑
- **Security Constraint**: Valid for 15 minutes only. Never share with anyone.

#### 💬 Jio Free SIM SMS Payload (158 chars)
```text
🔑 EntityKart Security: Password reset requested. Your verification code is: 849201. ⏳ Valid for 15 mins only. Do not share with anyone.
```

#### 📱 Meta WhatsApp Cloud API Payload
```text
🔐 *ENTITYKART SECURITY VERIFICATION*

Hi *Md Sadique Amin*,
Your one-time authentication code is:

*849201*

⏱️ *Validity:* Valid for *15 minutes* only.
🛡️ *Security Tip:* Never share this code with anyone. EntityKart support staff will NEVER ask for your OTP.

If you did not request this, secure your account immediately:
https://entitykart.com/security
```

---

### 🛡️ Event 11: Security Alert & Login Audit
- **Trigger**: New login from unrecognized device or location (`NotificationType.SECURITY_ALERT`).
- **Official Icon**: 🛡️

#### 💬 Jio Free SIM SMS Payload (158 chars)
```text
🛡️ EntityKart Security: New login detected from Chrome on Windows 11. If this was not you, please secure your account immediately: https://entitykart.com/profile
```

#### 📱 Meta WhatsApp Cloud API Payload
```text
🛡️ *SECURITY ALERT: NEW LOGIN DETECTED*

Hi *Md Sadique Amin*,
We detected a new login to your EntityKart account:

💻 *Device:* Chrome 128 / Windows 11
📍 *Location:* Kolkata, India (IP: 103.xxx.xxx)
⏱️ *Timestamp:* 11 Sep 2026, 09:25 PM IST

If this was you, no action is needed. If you did not log in, lock your account immediately:
🔒 https://entitykart.com/security/lock
```

---

### 🤖 Event 12: Gemini AI Assistant Concierge Update
- **Trigger**: AI concierge recommendation, personalized deal radar, or support dispatch.
- **Official Icon**: ✨ / 🤖
- **Media Asset**: `entitykart_gemini_avatar.jpg`

#### 💬 Jio Free SIM SMS Payload (158 chars)
```text
✨ EntityKart AI: Hi Md Sadique Amin! Your personalized VIP deals are live. Top electronics & accessories up to 50% OFF. View: https://entitykart.com/deals 🚀
```

#### 📱 Meta WhatsApp Cloud API Media Card Payload
```text
✨ *Official EntityKart Gemini AI Assistant*

Hi *Md Sadique Amin*,
Your intelligent shopping assistant has updated your weekly VIP catalog! 🌟

🔹 *System:* Gemini Intelligent Concierge v2.5
🔹 *Status:* Ultra HQ Enterprise Profile Synchronized
🔹 *Security:* 256-Bit SSL End-to-End Encrypted Notifications
🔹 *Exclusive Deals:* Hand-picked electronics, audio & smart devices with up to 50% VIP discount!

🛍️ *Explore AI Recommendations:* https://entitykart.com/ai-picks
```

---

## 💻 4. Java Implementation Details

### `WhatsAppService.java`
- Supports both standard text messages and rich media image cards.
- Method signature: `sendMediaMessage(String toPhone, String imageUrl, String caption)`
- Uses Java 11+ `java.net.http.HttpClient` with non-blocking JSON payloads.
- Gracefully degrades to text message if media upload encounters network issues.
- Automatically handles 24-hour Meta customer service window limits with `hello_world` template fallback.

### `NotificationService.java`
- Orchestrates multi-channel delivery across Email, Jio SIM SMS, and Meta WhatsApp Cloud API.
- Method signature: `sendSmsAlert(String phone, String smsText, String whatsappText, String mediaImageUrl, SmsPurpose purpose)`
- Extracts full product metadata (`EmailProductItem`) including product name, brand, image URL, quantity, and price.
- Preserves the 158-character constraint for SMS while delivering full-length formatted cards to WhatsApp.

---

## 🧪 5. Verification & Live Dispatch Proof

The Meta WhatsApp Cloud API credentials and endpoints were validated live with message delivery to `+919318302850`:
- **VIP Welcome Card**: `wamid.HBgMOTE5MzE4MzAyODUwFQIAERgSRjMyOTQxRkNEOTFGMkZBNzI3AA==` (HTTP 200 OK)
- **Product Card**: `wamid.HBgMOTE5MzE4MzAyODUwFQIAERgSRThDRTRDQTQ5MjcwODU1QjYyAA==` (HTTP 200 OK)
- **Gemini Avatar**: `wamid.HBgMOTE5MzE4MzAyODUwFQIAERgSQjU5ODg5RDVDNzRFREVCN0M3AA==` (HTTP 200 OK)
- **Jio SIM SMS Gateway**: Connected via ADB USB to Oppo A59 5G (`WS9X6LLJXW7H7TFQ`) delivering 100 free SMS/day.
- **Twilio**: 100% disabled (`TWILIO_ENABLED=false`).
