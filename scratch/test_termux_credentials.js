const https = require('https');
const http = require('http');
const net = require('net');
const tls = require('tls');

async function main() {
  console.log('=== TERMUX CREDENTIAL VERIFICATION REPORT ===\n');

  // 1. Cloudinary Ping & Usage
  await new Promise(resolve => {
    const cloudAuth = Buffer.from('563865189212327:r4AUWImkWRkvcH3Fn9kDGYK6uEc').toString('base64');
    const req = https.request('https://api.cloudinary.com/v1_1/dcnoffp8x/ping', {
      method: 'GET',
      headers: { 'Authorization': 'Basic ' + cloudAuth }
    }, res => {
      let d = ''; res.on('data', c => d += c);
      res.on('end', () => {
        console.log(`[1] Cloudinary API: HTTP ${res.statusCode} -> ${d.trim()}`);
        resolve();
      });
    });
    req.on('error', e => { console.log(`[1] Cloudinary Error: ${e.message}`); resolve(); });
    req.end();
  });

  // 2. Razorpay Orders
  await new Promise(resolve => {
    const rzpAuth = Buffer.from('rzp_test_TZszxkeb5GY4IH:oiCJWvr3b8yegJhyW0o2s5ks').toString('base64');
    const req = https.request('https://api.razorpay.com/v1/orders?count=1', {
      method: 'GET',
      headers: { 'Authorization': 'Basic ' + rzpAuth }
    }, res => {
      let d = ''; res.on('data', c => d += c);
      res.on('end', () => {
        console.log(`[2] Razorpay API: HTTP ${res.statusCode} -> ${d.substring(0, 80)}...`);
        resolve();
      });
    });
    req.on('error', e => { console.log(`[2] Razorpay Error: ${e.message}`); resolve(); });
    req.end();
  });

  // 3. WhatsApp Meta Cloud API
  await new Promise(resolve => {
    const token = 'EAANtBFZAhwRIBSaZBQqk4blwV8ladAO7pYiDZAcYXYTK7J98Nu2kZAvjrVRLnfpjm3r0Uh3WmLZCb71iP74vWCLy3iHHVLZB1bB1OoqGD60u7GTiX2EOdTsSyOzM1V4pGSNoPGUw8MSqSHZAF0yUlNMebX7qR2cDnwb2w9BeLmqP248fWLCOuZBKVJXXtIQwTZBMVywZDZD';
    const req = https.request('https://graph.facebook.com/v20.0/1309997955529066', {
      method: 'GET',
      headers: { 'Authorization': 'Bearer ' + token }
    }, res => {
      let d = ''; res.on('data', c => d += c);
      res.on('end', () => {
        console.log(`[3] Meta WhatsApp Cloud API: HTTP ${res.statusCode} -> ${d.substring(0, 80)}...`);
        resolve();
      });
    });
    req.on('error', e => { console.log(`[3] Meta WhatsApp Error: ${e.message}`); resolve(); });
    req.end();
  });

  // 4. WhatsApp Local Service (port 3001)
  await new Promise(resolve => {
    const req = http.request('http://127.0.0.1:3001/status', {
      method: 'GET'
    }, res => {
      let d = ''; res.on('data', c => d += c);
      res.on('end', () => {
        console.log(`[4] Local WhatsApp Gateway (Port 3001): HTTP ${res.statusCode} -> ${d.substring(0, 100)}`);
        resolve();
      });
    });
    req.on('error', e => { console.log(`[4] Local WhatsApp Error: ${e.message}`); resolve(); });
    req.end();
  });

  // 5. MariaDB Local Database Port 3306
  await new Promise(resolve => {
    const socket = new net.Socket();
    socket.setTimeout(2000);
    socket.connect(3306, '127.0.0.1', () => {
      console.log(`[5] MariaDB (127.0.0.1:3306): Connected successfully!`);
      socket.destroy();
      resolve();
    });
    socket.on('error', e => { console.log(`[5] MariaDB Error: ${e.message}`); resolve(); });
    socket.on('timeout', () => { console.log(`[5] MariaDB Timeout`); socket.destroy(); resolve(); });
  });

  // 6. Gmail SMTP (smtp.gmail.com:465 SSL or 587 STARTTLS)
  await new Promise(resolve => {
    const socket = tls.connect(465, 'smtp.gmail.com', { rejectUnauthorized: false }, () => {
      socket.once('data', (d) => {
        console.log(`[6] Gmail SMTP SSL (465): ${d.toString().trim()}`);
        socket.destroy();
        resolve();
      });
    });
    socket.on('error', e => { console.log(`[6] Gmail SMTP Error: ${e.message}`); resolve(); });
    socket.setTimeout(3000, () => { console.log(`[6] Gmail SMTP Timeout`); socket.destroy(); resolve(); });
  });

  // 7. Authorize.Net Sandbox Ping
  await new Promise(resolve => {
    const postData = JSON.stringify({
      authenticateTestRequest: {
        merchantAuthentication: {
          name: "89g9AHbvJ",
          transactionKey: "3d7G3BsP98qjbJ6r"
        }
      }
    });
    const req = https.request('https://apitest.authorize.net/xml/v1/request.api', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Content-Length': Buffer.byteLength(postData)
      }
    }, res => {
      let d = ''; res.on('data', c => d += c);
      res.on('end', () => {
        console.log(`[7] Authorize.Net Sandbox: HTTP ${res.statusCode} -> ${d.substring(0, 100)}...`);
        resolve();
      });
    });
    req.on('error', e => { console.log(`[7] Authorize.Net Error: ${e.message}`); resolve(); });
    req.write(postData);
    req.end();
  });

  // 8. Spring Boot Backend Port 8080
  await new Promise(resolve => {
    const req = http.request('http://127.0.0.1:8080/actuator/health', {
      method: 'GET'
    }, res => {
      let d = ''; res.on('data', c => d += c);
      res.on('end', () => {
        console.log(`[8] Spring Boot Backend (Port 8080): HTTP ${res.statusCode} -> ${d.substring(0, 80)}`);
        resolve();
      });
    });
    req.on('error', e => { console.log(`[8] Spring Boot Error: ${e.message}`); resolve(); });
    req.end();
  });

  // 9. Mobile Gateway Port 5000
  await new Promise(resolve => {
    const req = http.request('http://127.0.0.1:5000/health', {
      method: 'GET'
    }, res => {
      let d = ''; res.on('data', c => d += c);
      res.on('end', () => {
        console.log(`[9] Gateway (Port 5000): HTTP ${res.statusCode} -> ${d.substring(0, 80)}`);
        resolve();
      });
    });
    req.on('error', e => { console.log(`[9] Gateway Error: ${e.message}`); resolve(); });
    req.end();
  });

  console.log('\n=== VERIFICATION FINISHED ===');
}

main();
