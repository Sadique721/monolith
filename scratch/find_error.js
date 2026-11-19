const fs = require('fs');
const lines = fs.readFileSync('/data/data/com.termux/files/home/entitykart/logs/backend.log', 'utf8').split('\n');
const idx = lines.findIndex(l => l.includes('paymentController'));
if (idx !== -1) {
  console.log(lines.slice(idx, idx + 40).join('\n'));
} else {
  console.log('Not found');
}
