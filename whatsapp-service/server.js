const { default: makeWASocket, useMultiFileAuthState, DisconnectReason, fetchLatestBaileysVersion } = require('@whiskeysockets/baileys');
const pino = require('pino');
const express = require('express');
const QRCode = require('qrcode');
const qrcodeTerminal = require('qrcode-terminal');
const path = require('path');
const fs = require('fs');

const app = express();
app.use(express.json({ limit: '50mb' }));

const PORT = 3001;
const TARGET_PHONE = '919318302850'; // User's Jio phone number
let sock = null;
let currentQr = null;
let currentPairingCode = null;
let isConnected = false;
let isStarting = false;

async function startWhatsApp() {
    if (isStarting) return;
    isStarting = true;

    try {
        const authDir = path.join(__dirname, 'auth_session');
        if (!fs.existsSync(authDir)) {
            fs.mkdirSync(authDir, { recursive: true });
        }

        const { state, saveCreds } = await useMultiFileAuthState(authDir);
        let version = [2, 3000, 1043857760];
        try {
            const v = await fetchLatestBaileysVersion();
            version = v.version;
        } catch (e) {}

        sock = makeWASocket({
            version,
            logger: pino({ level: 'silent' }),
            auth: state,
            printQRInTerminal: false,
            browser: ['EntityKart Platform', 'Chrome', '124.0.0.0'],
            connectTimeoutMs: 60000,
            defaultQueryTimeoutMs: 60000,
            keepAliveIntervalMs: 25000
        });

        sock.ev.on('creds.update', saveCreds);

        sock.ev.on('connection.update', async (update) => {
            const { connection, lastDisconnect, qr } = update;

            if (qr) {
                currentQr = qr;
                console.log('\n======================================================');
                console.log('⚡ [WhatsApp Gateway] SCAN QR CODE OR OPEN:');
                console.log(`👉 http://localhost:${PORT}/qr`);
                console.log('======================================================\n');
                qrcodeTerminal.generate(qr, { small: true });
            }

            if (connection === 'close') {
                const statusCode = (lastDisconnect?.error)?.output?.statusCode;
                const shouldReconnect = statusCode !== DisconnectReason.loggedOut;
                console.log(`[WhatsApp Gateway] Connection closed: ${lastDisconnect?.error?.message} (code: ${statusCode}), reconnecting: ${shouldReconnect}`);
                isConnected = false;
                currentQr = null;
                currentPairingCode = null;

                if (statusCode === DisconnectReason.loggedOut) {
                    console.log('[WhatsApp Gateway] Logged out. Clearing session for fresh QR...');
                    try {
                        fs.rmSync(authDir, { recursive: true, force: true });
                    } catch (e) {}
                }

                isStarting = false;
                setTimeout(startWhatsApp, 4000);
            } else if (connection === 'open') {
                isConnected = true;
                currentQr = null;
                currentPairingCode = null;
                isStarting = false;
                console.log('\n======================================================');
                console.log('🎉 [WhatsApp Gateway] CONNECTED SUCCESSFULLY!');
                console.log(`📱 Logged in as: ${sock.user?.id || 'Connected User'}`);
                console.log(`🚀 Ready to send unlimited order notifications!`);
                console.log('======================================================\n');

                // Send self-test / greeting message
                try {
                    const selfJid = TARGET_PHONE + '@s.whatsapp.net';
                    await sock.sendMessage(selfJid, {
                        text: '🛍️ *EntityKart Monolith WhatsApp Gateway Connected!*\n\nAapka WhatsApp Gateway successfully link ho chuka hai! Ab orders, payments aur delivery updates direct WhatsApp par aayenge. 🚀'
                    });
                    console.log(`[WhatsApp Gateway] Sent welcome confirmation message to ${TARGET_PHONE}`);
                } catch (err) {
                    console.log('[WhatsApp Gateway] Welcome message note:', err.message);
                }
            }
        });

        // Request pairing code if not registered yet
        if (!state.creds.registered) {
            setTimeout(async () => {
                try {
                    if (!isConnected && sock && !state.creds.registered) {
                        console.log(`[WhatsApp Gateway] Requesting 8-digit Pairing Code for ${TARGET_PHONE}...`);
                        const code = await sock.requestPairingCode(TARGET_PHONE);
                        currentPairingCode = code;
                        console.log('\n******************************************************');
                        console.log(`🔑 [WHATSAPP PAIRING CODE]: ${code}`);
                        console.log(`👉 Enter this code in WhatsApp -> Linked Devices -> Link with phone number`);
                        console.log('******************************************************\n');
                    }
                } catch (err) {
                    console.log(`[WhatsApp Gateway] Pairing code note: ${err.message}. QR code is available at http://localhost:${PORT}/qr`);
                }
            }, 4000);
        } else {
            isStarting = false;
        }

    } catch (e) {
        console.error('[WhatsApp Gateway] Start error:', e.message);
        isStarting = false;
        setTimeout(startWhatsApp, 5000);
    }
}

// ─── REST ENDPOINTS ─────────────────────────────────────────────────────────

app.get('/status', (req, res) => {
    res.json({
        connected: isConnected,
        user: sock?.user || null,
        targetPhone: TARGET_PHONE,
        pairingCode: currentPairingCode,
        hasQr: !!currentQr,
        qrUrl: `http://localhost:${PORT}/qr`
    });
});

app.get('/qr', async (req, res) => {
    if (isConnected) {
        return res.send(`
            <!DOCTYPE html>
            <html>
            <head>
                <title>WhatsApp Connected - EntityKart</title>
                <meta name="viewport" content="width=device-width, initial-scale=1">
                <style>
                    body { background: #0b141a; color: #e9edef; font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif; text-align: center; padding: 40px 15px; margin: 0; }
                    .card { max-width: 480px; margin: 40px auto; background: #111b21; border-radius: 20px; padding: 35px 25px; border: 1px solid #222d34; box-shadow: 0 10px 30px rgba(0,0,0,0.6); }
                    .badge { display: inline-block; background: #25d36622; color: #25d366; padding: 8px 18px; border-radius: 99px; font-weight: bold; font-size: 14px; border: 1px solid #25d36644; }
                    h1 { margin: 20px 0 10px; font-size: 24px; color: #fff; }
                    p { color: #8696a0; font-size: 15px; line-height: 1.5; }
                </style>
            </head>
            <body>
                <div class="card">
                    <div class="badge">✅ ONLINE & LINKED</div>
                    <h1>WhatsApp Gateway Active!</h1>
                    <p>EntityKart Monolith successfully connected with <b>+${TARGET_PHONE}</b>.</p>
                    <p>All order updates and notification events will now dispatch directly to WhatsApp.</p>
                </div>
            </body>
            </html>
        `);
    }

    let qrImage = '';
    if (currentQr) {
        try {
            qrImage = await QRCode.toDataURL(currentQr, { width: 320, margin: 2 });
        } catch (e) {}
    }

    const pairingCodeHtml = currentPairingCode ? `
        <div style="margin-top:25px; background:#1f2c34; border-radius:14px; padding:16px; border:1px solid #00a884;">
            <div style="font-size:12px; color:#8696a0; text-transform:uppercase; letter-spacing:1px; font-weight:600;">Or Link Using 8-Digit Code</div>
            <div style="font-size:32px; font-weight:bold; letter-spacing:6px; color:#00a884; margin:10px 0; font-family:monospace;">${currentPairingCode}</div>
            <div style="font-size:13px; color:#aebac1;">WhatsApp ➔ 3 Dots ➔ Linked devices ➔ Link with phone number</div>
        </div>
    ` : '';

    res.send(`
        <!DOCTYPE html>
        <html>
        <head>
            <title>Link WhatsApp - EntityKart</title>
            <meta name="viewport" content="width=device-width, initial-scale=1">
            <meta http-equiv="refresh" content="12">
            <style>
                body { background: #0b141a; color: #e9edef; font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif; text-align: center; padding: 30px 15px; margin: 0; }
                .container { max-width: 440px; margin: 20px auto; background: #111b21; border-radius: 24px; padding: 30px 20px; border: 1px solid #222d34; box-shadow: 0 12px 40px rgba(0,0,0,0.7); }
                h1 { font-size: 22px; margin-bottom: 6px; color: #fff; }
                .subtitle { color: #8696a0; font-size: 14px; margin-bottom: 25px; }
                .qr-box { background: #fff; display: inline-block; padding: 16px; border-radius: 20px; box-shadow: 0 8px 24px rgba(0,0,0,0.5); }
                .qr-box img { display: block; width: 280px; height: 280px; }
                .spinner { display: inline-block; width: 40px; height: 40px; border: 4px solid #222d34; border-top-color: #25d366; border-radius: 50%; animation: spin 1s infinite linear; margin: 40px 0; }
                @keyframes spin { 0% { transform: rotate(0deg); } 100% { transform: rotate(360deg); } }
                .steps { text-align: left; background: #1f2c34; border-radius: 12px; padding: 15px; margin-top: 20px; font-size: 13px; color: #8696a0; }
                .steps ol { margin: 0; padding-left: 20px; }
                .steps li { margin-bottom: 6px; }
                .steps li b { color: #e9edef; }
            </style>
        </head>
        <body>
            <div class="container">
                <h1>📱 Link EntityKart WhatsApp</h1>
                <div class="subtitle">Phone: <b>+${TARGET_PHONE}</b></div>

                ${qrImage ? `
                    <div class="qr-box">
                        <img src="${qrImage}" alt="WhatsApp QR Code" />
                    </div>
                ` : `
                    <div class="spinner"></div>
                    <div style="color:#8696a0; font-size:14px;">Generating fresh QR code...</div>
                `}

                ${pairingCodeHtml}

                <div class="steps">
                    <ol>
                        <li>Open <b>WhatsApp</b> on your phone</li>
                        <li>Tap <b>Menu (3 dots)</b> ➔ <b>Linked devices</b></li>
                        <li>Tap <b>Link a device</b> and point camera here!</li>
                    </ol>
                </div>
            </div>
        </body>
        </html>
    `);
});

app.post('/send', async (req, res) => {
    const { to, message, imageUrl } = req.body;
    if (!to || !message) {
        return res.status(400).json({ success: false, error: 'Recipient "to" and "message" are required' });
    }

    if (!isConnected || !sock) {
        return res.status(503).json({
            success: false,
            error: 'WhatsApp is not connected yet. Please scan QR at http://localhost:3001/qr'
        });
    }

    try {
        let clean = to.replace(/[^0-9]/g, '');
        if (clean.length === 10) clean = '91' + clean;
        const jid = clean + '@s.whatsapp.net';

        let sentMsg;
        if (imageUrl) {
            sentMsg = await sock.sendMessage(jid, { image: { url: imageUrl }, caption: message });
        } else {
            sentMsg = await sock.sendMessage(jid, { text: message });
        }
        console.log(`[WhatsApp Gateway] Dispatched notification to ${jid}`);
        res.json({ success: true, messageId: sentMsg.key.id, to: clean });
    } catch (err) {
        console.error('[WhatsApp Gateway] Send error:', err.message);
        res.status(500).json({ success: false, error: err.message });
    }
});

app.post('/send-document', async (req, res) => {
    const { to, documentBase64, documentUrl, fileName, caption } = req.body;
    if (!to || (!documentBase64 && !documentUrl)) {
        return res.status(400).json({
            success: false,
            error: 'Recipient "to" and document content ("documentBase64" or "documentUrl") are required'
        });
    }

    if (!isConnected || !sock) {
        return res.status(503).json({
            success: false,
            error: 'WhatsApp is not connected yet. Please scan QR at http://localhost:3001/qr'
        });
    }

    try {
        let clean = to.replace(/[^0-9]/g, '');
        if (clean.length === 10) clean = '91' + clean;
        const jid = clean + '@s.whatsapp.net';

        let docPayload;
        if (documentBase64) {
            const buffer = Buffer.from(documentBase64, 'base64');
            docPayload = {
                document: buffer,
                mimetype: 'application/pdf',
                fileName: fileName || 'Invoice.pdf',
                caption: caption || ''
            };
        } else {
            docPayload = {
                document: { url: documentUrl },
                mimetype: 'application/pdf',
                fileName: fileName || 'Invoice.pdf',
                caption: caption || ''
            };
        }

        const sentMsg = await sock.sendMessage(jid, docPayload);
        console.log(`[WhatsApp Gateway] Dispatched PDF document to ${jid}: ${fileName || 'Invoice.pdf'}`);
        res.json({ success: true, messageId: sentMsg.key.id, to: clean, fileName: fileName || 'Invoice.pdf' });
    } catch (err) {
        console.error('[WhatsApp Gateway] Send document error:', err.message);
        res.status(500).json({ success: false, error: err.message });
    }
});

app.listen(PORT, () => {
    console.log(`🚀 [WhatsApp Gateway] HTTP Server running on http://localhost:${PORT}`);
    startWhatsApp();
});
