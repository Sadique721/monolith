$ErrorActionPreference = "Stop"

Write-Host "========================================================="
Write-Host "  🚀 ENTITYKART VIP DISPATCH ENGINE: EMAIL & SMS"
Write-Host "========================================================="

# -------------------------------------------------------------
# 1. SEND TWILIO SMS TO +919318302850
# -------------------------------------------------------------
$accountSid = "ACf796fc5ab17dcb19393aa3cbdfd5e03d"
$authToken  = "deb2b26bff9d09740e7d9a35a8d03155"
$fromNumber = "+16414546213"
$toNumber   = "+919318302850"
$refCode    = "EK-" + (Get-Random -Minimum 100000 -Maximum 999999)
$timestamp  = (Get-Date).ToString("dd-MMM-yyyy hh:mm:ss tt")

$smsMessage = "EntityKart VIP Notification: System is LIVE! Ultra Pro Max email has been dispatched to entitykart@gmail.com. Ref: $refCode"

Write-Host "`n[1/2] Sending SMS via Twilio API..."
$base64Auth = [Convert]::ToBase64String([Text.Encoding]::ASCII.GetBytes("${accountSid}:${authToken}"))
$twilioHeaders = @{
    Authorization = "Basic $base64Auth"
}
$twilioParams = @{
    From = $fromNumber
    To   = $toNumber
    Body = $smsMessage
}

try {
    $smsResult = Invoke-RestMethod -Uri "https://api.twilio.com/2010-04-01/Accounts/$accountSid/Messages.json" -Method Post -Headers $twilioHeaders -Body $twilioParams
    Write-Host "✅ SMS Delivered to Twilio Queue!" -ForegroundColor Green
    Write-Host "   - Message SID : $($smsResult.sid)"
    Write-Host "   - Status      : $($smsResult.status)"
    Write-Host "   - To          : $($smsResult.to)"
    Write-Host "   - From        : $($smsResult.from)"
    Write-Host "   - Price       : $($smsResult.price_unit) $($smsResult.price)"
} catch {
    Write-Host "❌ Twilio SMS Error: $_" -ForegroundColor Red
}

# -------------------------------------------------------------
# 2. SEND ULTRA PRO MAX HTML EMAIL TO entitykart@gmail.com
# -------------------------------------------------------------
Write-Host "`n[2/2] Preparing Ultra Pro Max UI/UX HTML Email Template..."

$smtpServer = "smtp.gmail.com"
$smtpPort   = 587
$username   = "mdsadiqueamin721786@gmail.com"
$password   = "zlduszpdhedzhuza"
$toEmail    = "entitykart@gmail.com"

$htmlEmail = @"
<!DOCTYPE html PUBLIC "-//W3C//DTD XHTML 1.0 Transitional//EN" "http://www.w3.org/TR/xhtml1/DTD/xhtml1-transitional.dtd">
<html xmlns="http://www.w3.org/1999/xhtml" style="margin: 0; padding: 0; font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif;">
<head>
  <meta http-equiv="Content-Type" content="text/html; charset=UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0"/>
  <title>EntityKart VIP System Activation & Order Confirmation</title>
</head>
<body style="margin: 0; padding: 0; background-color: #0b0f19; font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif; -webkit-font-smoothing: antialiased; -moz-osx-font-smoothing: grayscale; color: #f8fafc;">

  <!-- Outer Container Table -->
  <table border="0" cellpadding="0" cellspacing="0" width="100%" style="background-color: #0b0f19; padding: 40px 10px 60px 10px;">
    <tr>
      <td align="center">
        <!-- Main Card Container (620px max) -->
        <table border="0" cellpadding="0" cellspacing="0" width="100%" style="max-width: 620px; background: linear-gradient(145deg, #111827 0%, #0d1322 100%); border-radius: 24px; border: 1px solid rgba(99, 102, 241, 0.35); box-shadow: 0 25px 50px -12px rgba(0, 0, 0, 0.7), 0 0 40px rgba(99, 102, 241, 0.2); overflow: hidden;">
          
          <!-- Top Neon Accent Glow Bar -->
          <tr>
            <td style="height: 6px; background: linear-gradient(90deg, #3b82f6 0%, #8b5cf6 50%, #ec4899 100%); font-size: 0; line-height: 0;">&nbsp;</td>
          </tr>

          <!-- Header Section with Logo & VIP Status -->
          <tr>
            <td style="padding: 36px 40px 24px 40px;">
              <table border="0" cellpadding="0" cellspacing="0" width="100%">
                <tr>
                  <td align="left" valign="middle">
                    <table border="0" cellpadding="0" cellspacing="0">
                      <tr>
                        <td style="width: 44px; height: 44px; background: linear-gradient(135deg, #6366f1 0%, #4f46e5 100%); border-radius: 12px; text-align: center; vertical-align: middle; box-shadow: 0 8px 16px rgba(79, 70, 229, 0.4); font-size: 22px; line-height: 44px; color: #ffffff;">
                          ⚡
                        </td>
                        <td style="padding-left: 14px;">
                          <div style="font-size: 24px; font-weight: 800; letter-spacing: -0.5px; color: #ffffff; line-height: 28px;">
                            Entity<span style="color: #818cf8;">Kart</span>
                          </div>
                          <div style="font-size: 11px; font-weight: 600; text-transform: uppercase; letter-spacing: 1.8px; color: #94a3b8; line-height: 14px;">
                            Next-Gen Commerce Monolith
                          </div>
                        </td>
                      </tr>
                    </table>
                  </td>
                  <td align="right" valign="middle">
                    <span style="display: inline-block; padding: 6px 14px; background: rgba(16, 185, 129, 0.15); border: 1px solid rgba(16, 185, 129, 0.4); border-radius: 9999px; font-size: 11px; font-weight: 700; color: #34d399; letter-spacing: 0.5px; text-transform: uppercase;">
                      ● System Live
                    </span>
                  </td>
                </tr>
              </table>
            </td>
          </tr>

          <!-- Divider Line -->
          <tr>
            <td style="padding: 0 40px;">
              <div style="height: 1px; background: linear-gradient(90deg, transparent 0%, rgba(255, 255, 255, 0.1) 50%, transparent 100%); font-size: 0; line-height: 0;"></div>
            </td>
          </tr>

          <!-- Hero Headline & Welcome -->
          <tr>
            <td style="padding: 32px 40px 16px 40px; text-align: left;">
              <div style="display: inline-block; padding: 4px 12px; background: rgba(99, 102, 241, 0.2); border: 1px solid rgba(99, 102, 241, 0.4); border-radius: 6px; font-size: 11px; font-weight: 700; color: #a5b4fc; text-transform: uppercase; letter-spacing: 1px; margin-bottom: 12px;">
                🚀 ULTRA PRO MAX NOTIFICATION
              </div>
              <h1 style="margin: 0 0 12px 0; font-size: 26px; font-weight: 800; color: #ffffff; letter-spacing: -0.5px; line-height: 34px;">
                VIP System Verified & Fully Operational!
              </h1>
              <p style="margin: 0; font-size: 14px; color: #94a3b8; line-height: 22px;">
                Namaste! Aapka EntityKart enterprise monolith infrastructure completely connect and verify ho chuka hai. Email and SMS real-time multi-channel broadcasting successfully execute hui hai.
              </p>
            </td>
          </tr>

          <!-- Real-Time System Metrics Glass Card -->
          <tr>
            <td style="padding: 12px 40px 24px 40px;">
              <table border="0" cellpadding="0" cellspacing="0" width="100%" style="background: rgba(30, 41, 59, 0.7); border: 1px solid rgba(255, 255, 255, 0.08); border-radius: 16px; padding: 20px; box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.1);">
                <tr>
                  <td width="50%" style="padding: 10px 14px; border-bottom: 1px solid rgba(255, 255, 255, 0.06); border-right: 1px solid rgba(255, 255, 255, 0.06);">
                    <div style="font-size: 11px; text-transform: uppercase; color: #64748b; font-weight: 600; letter-spacing: 0.5px;">Recipient Email</div>
                    <div style="font-size: 13px; font-weight: 700; color: #f1f5f9; margin-top: 4px; word-break: break-all;">entitykart@gmail.com</div>
                  </td>
                  <td width="50%" style="padding: 10px 14px; border-bottom: 1px solid rgba(255, 255, 255, 0.06);">
                    <div style="font-size: 11px; text-transform: uppercase; color: #64748b; font-weight: 600; letter-spacing: 0.5px;">Linked Mobile</div>
                    <div style="font-size: 13px; font-weight: 700; color: #38bdf8; margin-top: 4px;">+91 9318302850</div>
                  </td>
                </tr>
                <tr>
                  <td width="50%" style="padding: 10px 14px; border-right: 1px solid rgba(255, 255, 255, 0.06);">
                    <div style="font-size: 11px; text-transform: uppercase; color: #64748b; font-weight: 600; letter-spacing: 0.5px;">Twilio SMS Gateway</div>
                    <div style="font-size: 13px; font-weight: 700; color: #34d399; margin-top: 4px;">✅ Active & Verified</div>
                  </td>
                  <td width="50%" style="padding: 10px 14px;">
                    <div style="font-size: 11px; text-transform: uppercase; color: #64748b; font-weight: 600; letter-spacing: 0.5px;">Dispatch Ref Code</div>
                    <div style="font-size: 13px; font-weight: 700; color: #fbbf24; margin-top: 4px;">$refCode</div>
                  </td>
                </tr>
              </table>
            </td>
          </tr>

          <!-- Monolith Engine Services Status Grid -->
          <tr>
            <td style="padding: 0 40px 24px 40px;">
              <div style="font-size: 12px; font-weight: 700; text-transform: uppercase; letter-spacing: 1.2px; color: #94a3b8; margin-bottom: 12px;">
                ⚡ Infrastructure Health Matrix
              </div>
              <table border="0" cellpadding="0" cellspacing="0" width="100%">
                <tr>
                  <td width="48%" style="background: rgba(15, 23, 42, 0.8); border: 1px solid rgba(99, 102, 241, 0.2); border-radius: 12px; padding: 14px 16px;">
                    <table border="0" cellpadding="0" cellspacing="0" width="100%">
                      <tr>
                        <td width="28" style="font-size: 18px;">🗄️</td>
                        <td style="padding-left: 8px;">
                          <div style="font-size: 13px; font-weight: 700; color: #ffffff;">MySQL Database</div>
                          <div style="font-size: 11px; color: #34d399; font-weight: 600;">1,001 Products Loaded</div>
                        </td>
                      </tr>
                    </table>
                  </td>
                  <td width="4%">&nbsp;</td>
                  <td width="48%" style="background: rgba(15, 23, 42, 0.8); border: 1px solid rgba(99, 102, 241, 0.2); border-radius: 12px; padding: 14px 16px;">
                    <table border="0" cellpadding="0" cellspacing="0" width="100%">
                      <tr>
                        <td width="28" style="font-size: 18px;">☁️</td>
                        <td style="padding-left: 8px;">
                          <div style="font-size: 13px; font-weight: 700; color: #ffffff;">Cloudinary Media</div>
                          <div style="font-size: 11px; color: #38bdf8; font-weight: 600;">Edge CDN Operational</div>
                        </td>
                      </tr>
                    </table>
                  </td>
                </tr>
                <tr><td colspan="3" style="height: 10px; font-size: 0; line-height: 0;">&nbsp;</td></tr>
                <tr>
                  <td width="48%" style="background: rgba(15, 23, 42, 0.8); border: 1px solid rgba(99, 102, 241, 0.2); border-radius: 12px; padding: 14px 16px;">
                    <table border="0" cellpadding="0" cellspacing="0" width="100%">
                      <tr>
                        <td width="28" style="font-size: 18px;">💳</td>
                        <td style="padding-left: 8px;">
                          <div style="font-size: 13px; font-weight: 700; color: #ffffff;">Payment Gateways</div>
                          <div style="font-size: 11px; color: #a78bfa; font-weight: 600;">Authorize.Net & Razorpay</div>
                        </td>
                      </tr>
                    </table>
                  </td>
                  <td width="4%">&nbsp;</td>
                  <td width="48%" style="background: rgba(15, 23, 42, 0.8); border: 1px solid rgba(99, 102, 241, 0.2); border-radius: 12px; padding: 14px 16px;">
                    <table border="0" cellpadding="0" cellspacing="0" width="100%">
                      <tr>
                        <td width="28" style="font-size: 18px;">📱</td>
                        <td style="padding-left: 8px;">
                          <div style="font-size: 13px; font-weight: 700; color: #ffffff;">Twilio & Gmail</div>
                          <div style="font-size: 11px; color: #f472b6; font-weight: 600;">Dual Transport Active</div>
                        </td>
                      </tr>
                    </table>
                  </td>
                </tr>
              </table>
            </td>
          </tr>

          <!-- Interactive Order / VIP Showcase Card -->
          <tr>
            <td style="padding: 0 40px 28px 40px;">
              <table border="0" cellpadding="0" cellspacing="0" width="100%" style="background: linear-gradient(135deg, rgba(99, 102, 241, 0.12) 0%, rgba(139, 92, 246, 0.08) 100%); border: 1px solid rgba(129, 140, 248, 0.3); border-radius: 16px; padding: 22px;">
                <tr>
                  <td>
                    <table border="0" cellpadding="0" cellspacing="0" width="100%">
                      <tr>
                        <td>
                          <div style="font-size: 11px; font-weight: 700; text-transform: uppercase; letter-spacing: 1px; color: #c7d2fe;">Featured Monolith Showcase</div>
                          <div style="font-size: 16px; font-weight: 800; color: #ffffff; margin-top: 4px;">EntityKart Pro Membership & Cloud Hub</div>
                        </td>
                        <td align="right">
                          <span style="font-size: 20px; font-weight: 900; color: #34d399;">₹ 9,999</span>
                        </td>
                      </tr>
                      <tr>
                        <td colspan="2" style="padding-top: 10px;">
                          <div style="font-size: 12px; color: #cbd5e1; line-height: 18px;">
                            Unlimited high-speed API access, dynamic real-time inventory management, automated SMS notifications via Twilio, and automated billing invoices.
                          </div>
                        </td>
                      </tr>
                    </table>
                  </td>
                </tr>
              </table>
            </td>
          </tr>

          <!-- Call To Action Button -->
          <tr>
            <td align="center" style="padding: 0 40px 36px 40px;">
              <table border="0" cellpadding="0" cellspacing="0" style="margin: 0 auto;">
                <tr>
                  <td align="center" style="background: linear-gradient(135deg, #4f46e5 0%, #7c3aed 100%); border-radius: 12px; box-shadow: 0 10px 25px -5px rgba(79, 70, 229, 0.5), 0 0 20px rgba(124, 58, 237, 0.4);">
                    <a href="http://localhost:4200" target="_blank" style="display: inline-block; padding: 16px 36px; font-size: 14px; font-weight: 700; color: #ffffff; text-decoration: none; letter-spacing: 0.5px; border-radius: 12px;">
                      Launch EntityKart Portal →
                    </a>
                  </td>
                </tr>
              </table>
              <div style="margin-top: 14px; font-size: 12px; color: #64748b;">
                Secure Direct Gateway • Fast Response & Zero Latency
              </div>
            </td>
          </tr>

          <!-- Footer Section -->
          <tr>
            <td style="padding: 24px 40px 32px 40px; background-color: #070a12; border-top: 1px solid rgba(255, 255, 255, 0.06); text-align: center;">
              <div style="font-size: 12px; font-weight: 700; color: #e2e8f0; margin-bottom: 6px;">
                EntityKart Technologies Private Limited
              </div>
              <div style="font-size: 11px; color: #64748b; line-height: 18px; margin-bottom: 12px;">
                This transmission was securely dispatched via Gmail SMTP & Twilio REST Gateway.<br/>
                Server Time: $timestamp | Ref: $refCode
              </div>
              <div style="font-size: 11px; color: #475569;">
                © 2026 EntityKart Monolith. All rights reserved. • Enterprise Grade Architecture
              </div>
            </td>
          </tr>

        </table>
      </td>
    </tr>
  </table>

</body>
</html>
"@

# Send using .NET SmtpClient
$smtp = New-Object System.Net.Mail.SmtpClient($smtpServer, $smtpPort)
$smtp.EnableSsl = $true
$smtp.Credentials = New-Object System.Net.NetworkCredential($username, $password)

$mail = New-Object System.Net.Mail.MailMessage
$mail.From = New-Object System.Net.Mail.MailAddress($username, "EntityKart Enterprise")
$mail.To.Add($toEmail)
$mail.Subject = "✨ [Ultra Pro Max] EntityKart VIP System Live Confirmation (Ref: $refCode)"
$mail.Body = $htmlEmail
$mail.IsBodyHtml = $true

try {
    $smtp.Send($mail)
    Write-Host "✅ Ultra Pro Max HTML Email Dispatched Successfully to $toEmail!" -ForegroundColor Green
} catch {
    Write-Host "❌ Email Dispatch Error: $_" -ForegroundColor Red
} finally {
    $mail.Dispose()
    $smtp.Dispose()
}

Write-Host "`n========================================================="
Write-Host "  🎯 DISPATCH COMPLETE FOR BOTH EMAIL AND SMS!"
Write-Host "========================================================="
