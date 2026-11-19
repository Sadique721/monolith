import json
import urllib.request
import urllib.error
import time
import sys
import os

# Configure stdout for clean UTF-8 emojis on Windows
try:
    sys.stdout.reconfigure(encoding='utf-8')
except Exception:
    pass

PHONE_ID = "1309997955529066"
TOKEN = "EAANtBFZAhwRIBSaZBQqk4blwV8ladAO7pYiDZAcYXYTK7J98Nu2kZAvjrVRLnfpjm3r0Uh3WmLZCb71iP74vWCLy3iHHVLZB1bB1OoqGD60u7GTiX2EOdTsSyOzM1V4pGSNoPGUw8MSqSHZAF0yUlNMebX7qR2cDnwb2w9BeLmqP248fWLCOuZBKVJXXtIQwTZBMVywZDZD"
API_VERSION = "v20.0"
TARGET_PHONE = "919318302850"

VIP_CARD_IMG = "https://res.cloudinary.com/dcnoffp8x/image/upload/v1789141968/entitykart_vip_card.jpg"
PRODUCT_IMG = "https://res.cloudinary.com/dcnoffp8x/image/upload/v1789141968/entitykart_product_aurora_headphones.jpg"

notifications = [
    {
        "id": 1,
        "name": "VIP Welcome & Elite Activation",
        "category": "Image 2 VIP Welcome",
        "type": "image",
        "image": VIP_CARD_IMG,
        "text": """🌟 WELCOME TO ENTITYKART VIP ELITE 🌟
Official Welcome & Membership Activation

Dear Md Sadique Amin,

____________________
👤 VIP MEMBER DOSSIER
____________________
• Member Name: Md Sadique Amin
• Registered Email: mdsadiqueamin721@gmail.com
• Registered Phone: +91 9318302850
• Account ID: #EK-VIP-2026-9318
• Membership Tier: 👑 Diamond VIP Elite
• Account Status: ● ACTIVE & VERIFIED
• Security Level: 256-Bit SSL End-to-End Encrypted

🎁 EXCLUSIVE WELCOME PRIVILEGES:
• Flat ₹100 OFF on your first purchase with voucher: *WELCOME100*
• 100 Bonus EntityCoins credited to your loyalty wallet
• Complimentary BlueDart Air Priority shipping on all orders
• Dedicated 24/7 VIP Concierge & Personal Account Manager
• 7-Day Hassle-Free Instant Replacement Guarantee

🛍️ Start Shopping: https://entitykart.com/products

✨ Thank you for choosing 🛍️ Entitykart!"""
    },
    {
        "id": 2,
        "name": "Order Placed & Confirmed",
        "category": "Image 3 Order Summary",
        "type": "image",
        "image": PRODUCT_IMG,
        "text": """🛍️ ORDER PLACED & CONFIRMED 🛍️
Official GST Tax Invoice & Order Acknowledgement

Dear Md Sadique Amin,

Woohoo! We have received your order #EK-90482 and payment has been verified.

____________________
📋 ORDER SUMMARY & TAX BREAKDOWN
____________________
• Order Reference: #EK-90482
• Order Date: 11 Sep 2026, 09:42 PM IST
• Item: Aurora ANC Pro Wireless Headphones (Matte Black)
• Quantity: 1 Unit
• Warranty: 1-Year Official Manufacturer Warranty
• Payment Mode: Razorpay UPI (Google Pay)
• Item Total: ₹4,236.44
• IGST (18%): ₹762.56
• Delivery Surcharge: ₹0.00 (FREE VIP Delivery)
• Net Payable: ₹4,499.00 (PAID & VERIFIED)

📍 Delivery Address:
Md Sadique Amin, Salt Lake Sector V, Kolkata, West Bengal - 700091

📄 Download GST Tax Invoice:
https://entitykart.com/invoices/INV-2026-90482.pdf

📍 Track Order Live:
https://entitykart.com/orders/90482/track

✨ Thank you for choosing 🛍️ Entitykart!"""
    },
    {
        "id": 3,
        "name": "Order Confirmed & Allocated",
        "category": "Image 3 Variant",
        "type": "image",
        "image": PRODUCT_IMG,
        "text": """✅ ORDER CONFIRMED & ALLOCATED ✅
Inventory Reserved & FC Priority Routing

Dear Md Sadique Amin,

Great news! Your order #EK-90482 has passed security checks and inventory has been officially reserved.

____________________
📋 ALLOCATION & FULFILLMENT BREAKDOWN
____________________
• Order Reference: #EK-90482
• Fulfillment Center: FC-BLR1 (Bengaluru South)
• Allocation Status: ● INVENTORY SECURED & RESERVED
• Scheduled Dispatch: Today by 11:30 PM IST
• Courier Partner: BlueDart Air Express
• Priority Tier: VIP Fast-Track Fulfillment

📍 Track Order Live:
https://entitykart.com/orders/90482/track

✨ Thank you for choosing 🛍️ Entitykart!"""
    },
    {
        "id": 4,
        "name": "Warehouse Packing & Quality Check",
        "category": "Fulfillment Audit",
        "type": "image",
        "image": PRODUCT_IMG,
        "text": """📦 WAREHOUSE PACKING & QUALITY CHECK 📦
Fulfillment Center Quality Audit

Dear Md Sadique Amin,

Your item has cleared our 3-point automated QA check and is being sealed in tamper-evident packaging.

____________________
📋 STATUS CHECKLIST & QUALITY AUDIT
____________________
• Order Reference: #EK-90482
• Batch ID: WH-B904
• Inspection: ● 3-POINT AUDIT PASSED (Hardware, Seal, Serial)
• Packaging: Tamper-Evident Bubble Shield
• Facility: Bengaluru Central Fulfillment Hub (FC-BLR1)
• Handover Status: Ready for Air Cargo Dispatch

✨ Thank you for choosing 🛍️ Entitykart!"""
    },
    {
        "id": 5,
        "name": "Order Shipped (Shipment in Transit)",
        "category": "Logistics Dispatch",
        "type": "image",
        "image": PRODUCT_IMG,
        "text": """✈️ SHIPMENT IN TRANSIT — AIR CARGO ✈️
BlueDart Express Dispatch Notification

Dear Md Sadique Amin,

Your package has departed our central hub via BlueDart Air Cargo and is en route to Kolkata!

____________________
📋 LOGISTICS DISPATCH DOSSIER
____________________
• Order Reference: #EK-90482
• Logistics Partner: BlueDart Express Air Cargo
• AWB / Tracking No: BD-AIR-902847291
• Current Hub: Bengaluru Airport Sort Center
• Destination Hub: Netaji Subhash Chandra Bose Int Airport (CCU)
• Expected Delivery: Tomorrow by 02:00 PM IST

📍 Live GPS Tracking:
https://entitykart.com/orders/90482/track

✨ Thank you for choosing 🛍️ Entitykart!"""
    },
    {
        "id": 6,
        "name": "Out for Delivery Today",
        "category": "Courier Contact",
        "type": "image",
        "image": PRODUCT_IMG,
        "text": """🚚 OUT FOR DELIVERY TODAY 🚚
Arrival Scheduled — BlueDart Express

Dear Md Sadique Amin,

Your package is out with our delivery executive and will arrive today!

____________________
🛵 DELIVERY EXECUTIVE CONTACT
____________________
• Order Reference: #EK-90482
• Delivery Associate: Rahul Verma
• Contact Number: +91 98765 43210
• Vehicle: Electric Van (WB-02-EK-2026)
• Delivery Slot: Today, 11:00 AM - 02:00 PM IST

____________________
👉 Handover Verification OTP: 6294 👈
____________________
Please share this OTP with the associate only upon inspecting your package seal.

📍 Live Rider Tracking:
https://entitykart.com/orders/90482/track

✨ Thank you for choosing 🛍️ Entitykart!"""
    },
    {
        "id": 7,
        "name": "Order Delivered Successfully",
        "category": "Image 4 (Top) Delivery",
        "type": "image",
        "image": PRODUCT_IMG,
        "text": """🎉 ORDER DELIVERED SUCCESSFULLY 🎉
Handover Complete & Warranty Active — 🛍️ Entitykart

Dear Md Sadique Amin,

Your package for Order #EK-90482 has been successfully handed over to you!

____________________
📦 DELIVERY CONFIRMATION
____________________
• Order ID: #EK-90482
• Product: Aurora ANC Pro Wireless Headphones (Matte Black)
• Received By: Md Sadique Amin (Verified via OTP 6294)
• Delivery Agent: Rahul Verma (BlueDart Express)
• Timestamp: 11 Sep 2026, 09:44 PM IST

____________________
🛡️ WARRANTY & POST-PURCHASE
____________________
• Warranty Status: ● 1-YEAR COMPREHENSIVE WARRANTY ACTIVE
• 7-Day Return/Exchange Window: Open until 18 Sep 2026
• Rate & Review Bonus: Share your feedback & earn 50 Coins!

⭐ Review Your Purchase:
https://entitykart.com/reviews/EK-90482

✨ Thank you for choosing 🛍️ Entitykart!"""
    },
    {
        "id": 8,
        "name": "Order Cancellation Notice",
        "category": "Cancellation Dossier",
        "type": "image",
        "image": VIP_CARD_IMG,
        "text": """❌ ORDER CANCELLATION NOTICE ❌
Order Processing Halted — 🛍️ Entitykart

Dear Md Sadique Amin,

As requested, your order #EK-90482 has been successfully cancelled.

____________________
📋 CANCELLATION & REFUND BREAKDOWN
____________________
• Order ID: #EK-90482
• Cancellation Status: ● CONFIRMED & VERIFIED
• Refund Amount: ₹4,499.00 (100% Full Refund)
• Reversal Mode: Original Payment Source (Razorpay UPI)
• Settlement ETA: 2 - 4 Hours (Instant IMPS Reversal)

🛍️ Continue Exploring:
https://entitykart.com/products

✨ Thank you for choosing 🛍️ Entitykart!"""
    },
    {
        "id": 9,
        "name": "Return Pickup Scheduled",
        "category": "Reverse Logistics",
        "type": "image",
        "image": VIP_CARD_IMG,
        "text": """🔄 RETURN PICKUP SCHEDULED 🔄
Reverse Logistics Coordination — 🛍️ Entitykart

Dear Md Sadique Amin,

Your return request for Order #EK-90482 has been approved and pickup is scheduled.

____________________
🚚 REVERSE LOGISTICS DOSSIER
____________________
• RMA Reference: RMA-EK-84920
• Return Reason: Size/Fit Exchange
• Logistics Partner: Delhivery Reverse Logistics
• Pickup Window: Tomorrow (10:00 AM - 02:00 PM IST)
• Verification: Keep the original box, invoice, and accessories ready.

📍 Track Return Status:
https://entitykart.com/returns/RMA-EK-84920

✨ Thank you for choosing 🛍️ Entitykart!"""
    },
    {
        "id": 10,
        "name": "Payment Confirmed & Verified",
        "category": "Image 4 (Bottom) Payment",
        "type": "image",
        "image": VIP_CARD_IMG,
        "text": """💳 PAYMENT CONFIRMED & VERIFIED 💳
Razorpay UPI Transaction Receipt — 🛍️ Entitykart

Dear Md Sadique Amin,

We have successfully processed and settled your payment for Order #EK-90482.

____________________
🧾 TRANSACTION RECEIPT BREAKDOWN
____________________
• Total Paid: ₹4,499.00
• Payment Gateway: Razorpay Enterprise
• Payment Mode: UPI / Google Pay (VPA: mdsadique@okaxis)
• Bank Reference (RRN): 9028472910
• Razorpay Payment ID: pay_Pz928472910EK
• Security: 256-Bit SSL End-to-End Encrypted
• Status: ● SETTLED & VERIFIED

📄 Official Tax Invoice Available in Account:
https://entitykart.com/invoices/INV-2026-90482.pdf

✨ Thank you for choosing 🛍️ Entitykart!"""
    },
    {
        "id": 11,
        "name": "Payment Transaction Pending / Retry",
        "category": "Cart Reservation",
        "type": "image",
        "image": VIP_CARD_IMG,
        "text": """⚠️ PAYMENT TRANSACTION PENDING ⚠️
Order Reserved for 60 Minutes — 🛍️ Entitykart

Dear Md Sadique Amin,

We noticed your transaction for Order #EK-90482 was incomplete or timed out.

____________________
🛒 CART RESERVATION BREAKDOWN
____________________
• Order Reference: #EK-90482
• Amount: ₹4,499.00
• Reservation Status: ● ACTIVE FOR 60 MINUTES
• Inventory: Reserved specifically for you

💳 1-Click Payment Retry (UPI / Card / COD):
https://entitykart.com/checkout/retry/90482

✨ Thank you for choosing 🛍️ Entitykart!"""
    },
    {
        "id": 12,
        "name": "Refund Credited & Settled",
        "category": "Bank Settlement",
        "type": "image",
        "image": VIP_CARD_IMG,
        "text": """💰 REFUND CREDITED & SETTLED 💰
Instant Bank Settlement Confirmation — 🛍️ Entitykart

Dear Md Sadique Amin,

Your refund for Order #EK-90482 has been successfully transferred to your account!

____________________
🏦 BANK SETTLEMENT DOSSIER
____________________
• Order Reference: #EK-90482
• Net Refund: ₹4,499.00
• Settlement Mode: Instant IMPS Reversal
• Destination: Google Pay UPI (mdsadique@okaxis)
• Bank UTR Reference: UPI/9028472910/REF
• Settlement Status: ● CREDITED & VERIFIED

✨ Thank you for choosing 🛍️ Entitykart!"""
    },
    {
        "id": 13,
        "name": "Security Authentication OTP",
        "category": "Image 5 (Top) OTP",
        "type": "text",
        "image": None,
        "text": """🔐 SECURITY AUTHENTICATION OTP 🔐
One-Time Password Verification — 🛍️ Entitykart

Dear Md Sadique Amin,

Your one-time authentication code for *Password Reset & Account Verification* is:

____________________
👉  849201  👈
____________________

⏱️ Validity: Valid for 15 minutes only
🛡️ Security Advisory:
EntityKart staff will NEVER ask for your OTP, password, or UPI PIN over call, SMS, or WhatsApp. Do NOT share this code with anyone.

If you did not request this OTP, secure and lock your account immediately:
🔒 https://entitykart.com/security/lock

✨ Thank you for choosing 🛍️ Entitykart!"""
    },
    {
        "id": 14,
        "name": "Security Audit: New Login Detected",
        "category": "Image 5 (Bottom) Audit",
        "type": "text",
        "image": None,
        "text": """🛡️ SECURITY AUDIT: NEW LOGIN DETECTED 🛡️
Account Telemetry Alert — 🛍️ Entitykart

Dear Md Sadique Amin,

We noticed a new sign-in to your EntityKart account:

____________________
🔍 LOGIN AUDIT TELEMETRY
____________________
• Device: Windows 11 PC (Chrome 128.0)
• Location: Kolkata, West Bengal, India
• IP Address: 103.246.xx.xx (ISP Verified)
• Timestamp: 11 Sep 2026, 09:44 PM IST

If this was you, no action is required.
If you do NOT recognize this activity, protect your account and terminate all active sessions immediately:
🔒 https://entitykart.com/security/lock

✨ Thank you for choosing 🛍️ Entitykart!"""
    }
]

def send_meta_whatsapp(item):
    endpoint = f"https://graph.facebook.com/{API_VERSION}/{PHONE_ID}/messages"
    if item["type"] == "image" and item["image"]:
        payload = {
            "messaging_product": "whatsapp",
            "recipient_type": "individual",
            "to": TARGET_PHONE,
            "type": "image",
            "image": {
                "link": item["image"],
                "caption": item["text"]
            }
        }
    else:
        payload = {
            "messaging_product": "whatsapp",
            "recipient_type": "individual",
            "to": TARGET_PHONE,
            "type": "text",
            "text": {
                "preview_url": False,
                "body": item["text"]
            }
        }

    data = json.dumps(payload).encode('utf-8')
    req = urllib.request.Request(endpoint, data=data, headers={
        "Authorization": f"Bearer {TOKEN}",
        "Content-Type": "application/json"
    })

    try:
        with urllib.request.urlopen(req, timeout=10) as resp:
            body = json.loads(resp.read().decode())
            msg_id = body.get("messages", [{}])[0].get("id", "N/A")
            return resp.status, msg_id, None
    except urllib.error.HTTPError as he:
        err_body = he.read().decode()
        return he.code, None, err_body
    except Exception as e:
        return 500, None, str(e)

def main():
    print("=" * 80)
    print("🛍️ ENTITYKART VIP DISPATCH: ALL 14 WHATSAPP NOTIFICATIONS TEST SUITE")
    print(f"📱 Target Recipient: +{TARGET_PHONE}")
    print(f"🏢 Protocol: Meta WhatsApp Cloud API ({API_VERSION})")
    print(f"👑 Standard: Images 2, 3, 4, 5 Exact VIP Visual Anatomy")
    print("=" * 80)

    success_count = 0
    total_count = len(notifications)

    for item in notifications:
        n_id = item["id"]
        n_name = item["name"]
        n_cat = item["category"]
        n_type = item["type"].upper()
        
        print(f"\n[{n_id:02d}/{total_count}] Dispatching: {n_name} ({n_cat})")
        print(f"     Type: {n_type} {'(Banner Attached)' if n_type == 'IMAGE' else '(High-Speed Pure Text)'}")
        
        start_t = time.time()
        status, msg_id, err = send_meta_whatsapp(item)
        elapsed = round((time.time() - start_t) * 1000, 1)

        if status == 200:
            success_count += 1
            print(f"     ✅ STATUS: 200 OK (in {elapsed}ms)")
            print(f"     🆔 Message WAMID: {msg_id}")
        else:
            print(f"     ❌ STATUS: {status} (in {elapsed}ms)")
            print(f"     ⚠️ Error Detail: {err}")

        # Sleep briefly to ensure orderly chronological delivery on WhatsApp
        time.sleep(1.2)

    print("\n" + "=" * 80)
    print(f"🏁 DISPATCH SUMMARY: {success_count}/{total_count} WhatsApp Notifications Successfully Dispatched!")
    print("=" * 80)

if __name__ == "__main__":
    main()
