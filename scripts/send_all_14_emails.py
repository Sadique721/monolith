import smtplib
from email.mime.multipart import MIMEMultipart
from email.mime.text import MIMEText
import time
import sys

# Configure stdout for UTF-8
try:
    sys.stdout.reconfigure(encoding='utf-8')
except Exception:
    pass

SMTP_SERVER = "smtp.gmail.com"
SMTP_PORT = 587
SENDER_EMAIL = "mdsadiqueamin721786@gmail.com"
SENDER_PASSWORD = "zlduszpdhedzhuza"
TARGET_EMAIL = "entitykart@gmail.com"
TARGET_PHONE = "9318302850"

notifications = [
    {
        "id": 1,
        "name": "VIP Welcome & Elite Activation",
        "icon": "🌟",
        "badge": "VIP ELITE WELCOME",
        "subject": "🌟 Welcome to EntityKart VIP Elite - Account Activated!",
        "content": """
            <h2 style="color: #22d3ee; margin-top: 0;">🎉 Welcome to EntityKart VIP Elite!</h2>
            <p>Dear <strong>Md Sadique Amin</strong>,</p>
            <p>Your account has been officially registered and verified with VIP Elite privileges.</p>
            <div style="background: rgba(34, 211, 238, 0.1); border-left: 4px solid #22d3ee; padding: 12px; margin: 16px 0; border-radius: 4px;">
                <p style="margin: 4px 0;"><strong>Registered Phone:</strong> +91 9318302850</p>
                <p style="margin: 4px 0;"><strong>Registered Email:</strong> entitykart@gmail.com</p>
                <p style="margin: 4px 0;"><strong>Membership Tier:</strong> Diamond VIP Elite</p>
                <p style="margin: 4px 0;"><strong>Welcome Voucher:</strong> <code>WELCOME100</code> (Flat ₹100 OFF)</p>
            </div>
            <p>Enjoy free express delivery, 7-day hassle-free returns, and priority customer support.</p>
        """
    },
    {
        "id": 2,
        "name": "Order Placed & Confirmed",
        "icon": "🛍️",
        "badge": "ORDER PLACED",
        "subject": "🛍️ Order #EK-90482 Placed Successfully - EntityKart",
        "content": """
            <h2 style="color: #10b981; margin-top: 0;">🛍️ Order Placed & Confirmed!</h2>
            <p>Dear <strong>Md Sadique Amin</strong>,</p>
            <p>We have received your order <strong>#EK-90482</strong>. Your payment of <strong>₹4,499.00</strong> is verified.</p>
            <table style="width: 100%; border-collapse: collapse; margin: 16px 0;">
                <tr style="border-bottom: 1px solid #334155;">
                    <td style="padding: 8px 0;"><strong>Item:</strong> Aurora ANC Pro Wireless Headphones</td>
                    <td style="padding: 8px 0; text-align: right;">₹4,236.44</td>
                </tr>
                <tr style="border-bottom: 1px solid #334155;">
                    <td style="padding: 8px 0;"><strong>IGST (18%):</strong></td>
                    <td style="padding: 8px 0; text-align: right;">₹762.56</td>
                </tr>
                <tr style="border-bottom: 1px solid #334155;">
                    <td style="padding: 8px 0;"><strong>VIP Delivery:</strong></td>
                    <td style="padding: 8px 0; text-align: right; color: #10b981;">FREE</td>
                </tr>
                <tr>
                    <td style="padding: 8px 0;"><strong>Total Paid:</strong></td>
                    <td style="padding: 8px 0; text-align: right; font-weight: bold; color: #22d3ee;">₹4,499.00</td>
                </tr>
            </table>
            <p><strong>Delivery Address:</strong> Salt Lake Sector V, Kolkata, West Bengal - 700091</p>
        """
    },
    {
        "id": 3,
        "name": "Order Confirmed & Allocated",
        "icon": "✅",
        "badge": "INVENTORY ALLOCATED",
        "subject": "✅ Order #EK-90482 Confirmed & Inventory Allocated - EntityKart",
        "content": """
            <h2 style="color: #3b82f6; margin-top: 0;">✅ Order Confirmed & Allocated!</h2>
            <p>Dear <strong>Md Sadique Amin</strong>,</p>
            <p>Inventory for Order <strong>#EK-90482</strong> has been secured at our <strong>Bengaluru Central Fulfillment Hub (FC-BLR1)</strong>.</p>
            <p><strong>Scheduled Dispatch:</strong> Today by 11:30 PM IST via BlueDart Air Express.</p>
        """
    },
    {
        "id": 4,
        "name": "Warehouse Packing & Quality Check",
        "icon": "📦",
        "badge": "QA AUDIT PASSED",
        "subject": "📦 Order #EK-90482 Passed 3-Point QA Audit - EntityKart",
        "content": """
            <h2 style="color: #f59e0b; margin-top: 0;">📦 Warehouse Packing & Quality Audit</h2>
            <p>Dear <strong>Md Sadique Amin</strong>,</p>
            <p>Your item has cleared our 3-point automated QA check (Hardware, Seal, Serial) and is packed in Tamper-Evident Bubble Shield.</p>
            <p><strong>Batch ID:</strong> WH-B904 | <strong>Status:</strong> Ready for Air Cargo Dispatch</p>
        """
    },
    {
        "id": 5,
        "name": "Order Shipped (Shipment in Transit)",
        "icon": "✈️",
        "badge": "AIR CARGO DISPATCHED",
        "subject": "✈️ Order #EK-90482 Shipped via BlueDart Air Cargo - EntityKart",
        "content": """
            <h2 style="color: #8b5cf6; margin-top: 0;">✈️ Shipment in Transit — Air Cargo</h2>
            <p>Dear <strong>Md Sadique Amin</strong>,</p>
            <p>Your package has departed via BlueDart Express Air Cargo!</p>
            <p><strong>AWB / Tracking Number:</strong> <code>BD-AIR-902847291</code></p>
            <p><strong>Destination:</strong> Netaji Subhash Chandra Bose Int Airport (CCU) -> Kolkata</p>
            <p><strong>Estimated Delivery:</strong> Tomorrow by 02:00 PM IST</p>
        """
    },
    {
        "id": 6,
        "name": "Out for Delivery Today",
        "icon": "🚚",
        "badge": "OUT FOR DELIVERY",
        "subject": "🚚 Order #EK-90482 Out for Delivery Today - OTP: 6294 - EntityKart",
        "content": """
            <h2 style="color: #ec4899; margin-top: 0;">🚚 Out for Delivery Today!</h2>
            <p>Dear <strong>Md Sadique Amin</strong>,</p>
            <p>Our delivery executive is on the way with your package.</p>
            <div style="background: rgba(236, 72, 153, 0.1); border-left: 4px solid #ec4899; padding: 12px; margin: 16px 0; border-radius: 4px;">
                <p style="margin: 4px 0;"><strong>Delivery Associate:</strong> Rahul Verma (+91 98765 43210)</p>
                <p style="margin: 4px 0;"><strong>Delivery Slot:</strong> Today, 11:00 AM - 02:00 PM IST</p>
                <p style="margin: 4px 0; font-size: 16px;"><strong>👉 Handover OTP: <span style="color: #f43f5e; font-size: 20px; font-weight: bold;">6294</span> 👈</strong></p>
            </div>
            <p><em>Please share this OTP only after verifying the package seal.</em></p>
        """
    },
    {
        "id": 7,
        "name": "Order Delivered Successfully",
        "icon": "🎉",
        "badge": "DELIVERED & VERIFIED",
        "subject": "🎉 Order #EK-90482 Delivered Successfully - EntityKart",
        "content": """
            <h2 style="color: #10b981; margin-top: 0;">🎉 Package Delivered Successfully!</h2>
            <p>Dear <strong>Md Sadique Amin</strong>,</p>
            <p>Your package for Order <strong>#EK-90482</strong> was delivered and verified via OTP.</p>
            <p><strong>1-Year Manufacturer Warranty:</strong> ● ACTIVE & REGISTERED</p>
            <p><strong>7-Day Return Window:</strong> Open until 22 Sep 2026</p>
        """
    },
    {
        "id": 8,
        "name": "Order Cancellation Notice",
        "icon": "❌",
        "badge": "ORDER CANCELLED",
        "subject": "❌ Order #EK-90482 Cancellation Confirmation - EntityKart",
        "content": """
            <h2 style="color: #ef4444; margin-top: 0;">❌ Order Cancellation Notice</h2>
            <p>Dear <strong>Md Sadique Amin</strong>,</p>
            <p>Your order <strong>#EK-90482</strong> has been cancelled as per your request.</p>
            <p><strong>Refund Amount:</strong> ₹4,499.00 (100% Full Refund)</p>
            <p><strong>Reversal Mode:</strong> Original Payment Source (Razorpay UPI) within 2-4 hours.</p>
        """
    },
    {
        "id": 9,
        "name": "Return Pickup Scheduled",
        "icon": "🔄",
        "badge": "REVERSE LOGISTICS",
        "subject": "🔄 Return Pickup Scheduled for RMA-EK-84920 - EntityKart",
        "content": """
            <h2 style="color: #06b6d4; margin-top: 0;">🔄 Return Pickup Scheduled</h2>
            <p>Dear <strong>Md Sadique Amin</strong>,</p>
            <p>Your return request for RMA <strong>RMA-EK-84920</strong> has been approved.</p>
            <p><strong>Logistics Partner:</strong> Delhivery Reverse Logistics</p>
            <p><strong>Pickup Window:</strong> Tomorrow (10:00 AM - 02:00 PM IST)</p>
            <p>Please keep the original box, invoice, and accessories ready.</p>
        """
    },
    {
        "id": 10,
        "name": "Payment Confirmed & Verified",
        "icon": "💳",
        "badge": "PAYMENT SETTLED",
        "subject": "💳 Payment Receipt ₹4,499.00 Verified - EntityKart",
        "content": """
            <h2 style="color: #10b981; margin-top: 0;">💳 Payment Confirmed & Settled!</h2>
            <p>Dear <strong>Md Sadique Amin</strong>,</p>
            <p>Payment for Order <strong>#EK-90482</strong> has been processed securely.</p>
            <p><strong>Amount:</strong> ₹4,499.00 | <strong>Mode:</strong> Razorpay UPI</p>
            <p><strong>Bank RRN:</strong> 9028472910 | <strong>Status:</strong> ● SETTLED & VERIFIED</p>
        """
    },
    {
        "id": 11,
        "name": "Payment Transaction Pending / Retry",
        "icon": "⚠️",
        "badge": "CART RESERVED 60M",
        "subject": "⚠️ Payment Incomplete: Order #EK-90482 Reserved - EntityKart",
        "content": """
            <h2 style="color: #f59e0b; margin-top: 0;">⚠️ Payment Pending / Incomplete</h2>
            <p>Dear <strong>Md Sadique Amin</strong>,</p>
            <p>Your payment attempt for Order <strong>#EK-90482</strong> was not completed.</p>
            <p>We have reserved your cart inventory for <strong>60 minutes</strong> so you don't lose your items!</p>
            <p><a href="http://localhost:4200/checkout" style="display: inline-block; background: #6366f1; color: #fff; padding: 10px 20px; text-decoration: none; border-radius: 6px; font-weight: bold;">Retry Payment Now</a></p>
        """
    },
    {
        "id": 12,
        "name": "Refund Credited & Settled",
        "icon": "💰",
        "badge": "REFUND CREDITED",
        "subject": "💰 Refund ₹4,499.00 Credited Successfully - EntityKart",
        "content": """
            <h2 style="color: #10b981; margin-top: 0;">💰 Refund Credited & Settled</h2>
            <p>Dear <strong>Md Sadique Amin</strong>,</p>
            <p>Your refund of <strong>₹4,499.00</strong> for Order #EK-90482 has been successfully credited via instant IMPS.</p>
            <p><strong>Bank UTR:</strong> <code>UPI/9028472910/REF</code></p>
            <p><strong>Destination:</strong> UPI (Google Pay)</p>
        """
    },
    {
        "id": 13,
        "name": "Security Authentication OTP",
        "icon": "🔐",
        "badge": "SECURITY AUTH OTP",
        "subject": "🔐 Your Security Verification OTP: 849201 - EntityKart",
        "content": """
            <h2 style="color: #e11d48; margin-top: 0;">🔐 Security Verification OTP</h2>
            <p>Dear <strong>Md Sadique Amin</strong>,</p>
            <p>Your one-time authentication code is:</p>
            <div style="background: #1e1b4b; border: 2px dashed #6366f1; padding: 16px; text-align: center; margin: 16px 0; border-radius: 8px;">
                <span style="font-size: 32px; font-weight: bold; letter-spacing: 6px; color: #38bdf8;">849201</span>
            </div>
            <p><em>Valid for 15 minutes. Never share your OTP with anyone.</em></p>
        """
    },
    {
        "id": 14,
        "name": "Security Audit: New Login Detected",
        "icon": "🛡️",
        "badge": "SECURITY AUDIT",
        "subject": "🛡️ Security Alert: New Login Detected on Your Account - EntityKart",
        "content": """
            <h2 style="color: #f43f5e; margin-top: 0;">🛡️ New Sign-In Detected</h2>
            <p>Dear <strong>Md Sadique Amin</strong>,</p>
            <p>A new sign-in was detected on your account:</p>
            <ul>
                <li><strong>Device:</strong> Windows 11 PC (Chrome Browser)</li>
                <li><strong>Location:</strong> Kolkata, West Bengal, India</li>
                <li><strong>IP Address:</strong> 103.246.xx.xx (ISP Verified)</li>
                <li><strong>Time:</strong> Just now</li>
            </ul>
            <p>If this was you, you can safely ignore this alert. If not, please change your password immediately.</p>
        """
    }
]

def build_html_wrapper(item):
    return f"""<!DOCTYPE html>
<html>
<head>
  <meta charset="utf-8">
  <style>
    body {{ margin: 0; padding: 0; background-color: #0b0f19; font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; color: #f8fafc; }}
    .container {{ max-width: 600px; margin: 20px auto; background: #111827; border-radius: 16px; border: 1px solid #374151; overflow: hidden; box-shadow: 0 10px 25px rgba(0,0,0,0.5); }}
    .header {{ background: linear-gradient(135deg, #1e1b4b 0%, #312e81 100%); padding: 24px; text-align: center; border-bottom: 2px solid #6366f1; }}
    .badge {{ display: inline-block; background: #4f46e5; color: #fff; font-size: 11px; font-weight: bold; padding: 4px 10px; border-radius: 20px; text-transform: uppercase; margin-bottom: 8px; }}
    .body {{ padding: 28px; line-height: 1.6; color: #cbd5e1; }}
    .footer {{ background: #070a12; padding: 16px; text-align: center; font-size: 12px; color: #64748b; border-top: 1px solid #1f2937; }}
  </style>
</head>
<body>
  <div class="container">
    <div class="header">
      <div class="badge">{item['badge']}</div>
      <h1 style="color: #fff; margin: 0; font-size: 22px;">🛍️ EntityKart Enterprise</h1>
      <p style="color: #94a3b8; margin: 4px 0 0 0; font-size: 13px;">Notification Event [{item['id']}/14]: {item['name']}</p>
    </div>
    <div class="body">
      {item['content']}
    </div>
    <div class="footer">
      EntityKart Monolith Enterprise • Sent to {TARGET_EMAIL} & Phone {TARGET_PHONE}<br>
      © 2026 EntityKart Technologies. All rights reserved.
    </div>
  </div>
</body>
</html>"""

def main():
    print("=" * 80)
    print("📧 ENTITYKART VIP EMAIL DISPATCH: ALL 14 NOTIFICATION EVENTS TEST")
    print(f"🎯 Target Email: {TARGET_EMAIL}")
    print(f"📱 Target Phone: {TARGET_PHONE}")
    print(f"🏢 SMTP Server: {SMTP_SERVER}:{SMTP_PORT} ({SENDER_EMAIL})")
    print("=" * 80)

    try:
        server = smtplib.SMTP(SMTP_SERVER, SMTP_PORT)
        server.starttls()
        server.login(SENDER_EMAIL, SENDER_PASSWORD)
        print("✅ Connected & Authenticated to Gmail SMTP Server!\n")
    except Exception as e:
        print(f"❌ Failed to connect to SMTP: {e}")
        return

    success_count = 0
    total = len(notifications)

    for item in notifications:
        n_id = item["id"]
        name = item["name"]
        subject = f"[{n_id}/14] {item['subject']}"
        html = build_html_wrapper(item)

        msg = MIMEMultipart("alternative")
        msg["Subject"] = subject
        msg["From"] = f"EntityKart VIP Alert <{SENDER_EMAIL}>"
        msg["To"] = TARGET_EMAIL
        msg.attach(MIMEText(html, "html", "utf-8"))

        try:
            start_t = time.time()
            server.sendmail(SENDER_EMAIL, [TARGET_EMAIL], msg.as_string())
            elapsed = round((time.time() - start_t) * 1000, 1)
            success_count += 1
            print(f"[{n_id:02d}/{total}] ✅ Sent: {name} (in {elapsed}ms)")
        except Exception as ex:
            print(f"[{n_id:02d}/{total}] ❌ Failed: {name} -> {ex}")

        time.sleep(0.8)

    server.quit()
    print("\n" + "=" * 80)
    print(f"🏁 EMAIL SUMMARY: {success_count}/{total} Emails Dispatched Successfully to {TARGET_EMAIL}!")
    print("=" * 80)

if __name__ == "__main__":
    main()
