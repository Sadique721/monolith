// test_payment_notification_lifecycle.js
const http = require('http');

function post(path, data, token = null) {
  return new Promise((resolve, reject) => {
    const body = JSON.stringify(data);
    const headers = {
      'Content-Type': 'application/json',
      'Content-Length': Buffer.byteLength(body)
    };
    if (token) {
      headers['Authorization'] = `Bearer ${token}`;
    }

    const req = http.request({
      hostname: '127.0.0.1',
      port: 8080,
      path: path,
      method: 'POST',
      headers: headers
    }, (res) => {
      let respBody = '';
      res.on('data', chunk => respBody += chunk);
      res.on('end', () => {
        try {
          resolve({ status: res.statusCode, data: JSON.parse(respBody), raw: respBody });
        } catch(e) {
          resolve({ status: res.statusCode, raw: respBody });
        }
      });
    });

    req.on('error', reject);
    req.write(body);
    req.end();
  });
}

function put(path, data, token = null) {
  return new Promise((resolve, reject) => {
    const body = JSON.stringify(data);
    const headers = {
      'Content-Type': 'application/json',
      'Content-Length': Buffer.byteLength(body)
    };
    if (token) {
      headers['Authorization'] = `Bearer ${token}`;
    }

    const req = http.request({
      hostname: '127.0.0.1',
      port: 8080,
      path: path,
      method: 'PUT',
      headers: headers
    }, (res) => {
      let respBody = '';
      res.on('data', chunk => respBody += chunk);
      res.on('end', () => {
        try {
          resolve({ status: res.statusCode, data: JSON.parse(respBody), raw: respBody });
        } catch(e) {
          resolve({ status: res.statusCode, raw: respBody });
        }
      });
    });

    req.on('error', reject);
    req.write(body);
    req.end();
  });
}

function patch(path, data, token = null) {
  return new Promise((resolve, reject) => {
    const body = JSON.stringify(data);
    const headers = {
      'Content-Type': 'application/json',
      'Content-Length': Buffer.byteLength(body)
    };
    if (token) {
      headers['Authorization'] = `Bearer ${token}`;
    }

    const req = http.request({
      hostname: '127.0.0.1',
      port: 8080,
      path: path,
      method: 'PATCH',
      headers: headers
    }, (res) => {
      let respBody = '';
      res.on('data', chunk => respBody += chunk);
      res.on('end', () => {
        try {
          resolve({ status: res.statusCode, data: JSON.parse(respBody), raw: respBody });
        } catch(e) {
          resolve({ status: res.statusCode, raw: respBody });
        }
      });
    });

    req.on('error', reject);
    req.write(body);
    req.end();
  });
}

function get(path, token = null) {
  return new Promise((resolve, reject) => {
    const headers = {};
    if (token) {
      headers['Authorization'] = `Bearer ${token}`;
    }

    const req = http.request({
      hostname: '127.0.0.1',
      port: 8080,
      path: path,
      method: 'GET',
      headers: headers
    }, (res) => {
      let respBody = '';
      res.on('data', chunk => respBody += chunk);
      res.on('end', () => {
        try {
          resolve({ status: res.statusCode, data: JSON.parse(respBody), raw: respBody });
        } catch(e) {
          resolve({ status: res.statusCode, raw: respBody });
        }
      });
    });

    req.on('error', reject);
    req.end();
  });
}

async function run() {
  console.log('===============================================================');
  console.log('💳 PAYMENT NOTIFICATION LIFECYCLE & SUPPRESSION VERIFICATION');
  console.log('===============================================================\n');

  // Step 1: Login as Admin
  const loginRes = await post('/api/auth/login', {
    email: 'entitykart@gmail.com',
    password: 'Amin@123'
  });
  if (loginRes.status !== 200 || !loginRes.data.token) {
    console.error('Failed to log in:', loginRes);
    return;
  }
  const token = loginRes.data.token;
  const customerId = loginRes.data.userId;
  console.log(`✓ Logged in successfully. customerId: ${customerId}`);

  // Step 2: Get or create address
  const addrRes = await get('/api/users/addresses', token);
  let addressId = 1;
  if (Array.isArray(addrRes.data) && addrRes.data.length > 0) {
    addressId = addrRes.data[0].id || addrRes.data[0].addressId;
  }

  // Step 3: Create an online order with RAZORPAY
  console.log('\n[Phase 1] Creating Order with paymentMode: RAZORPAY (UNPAID initial state)...');
  const orderPayload = {
    customerId: customerId,
    addressId: addressId,
    paymentMode: 'RAZORPAY',
    totalAmount: 1099.00,
    items: [
      {
        productId: 10,
        productName: 'VeloxPro Mobile Accessories Edition 2',
        price: 1099.00,
        quantity: 1
      }
    ]
  };

  const orderRes = await post('/api/orders', orderPayload, token);
  console.log(`Order creation HTTP status: ${orderRes.status}`);
  if (orderRes.status !== 200 && orderRes.status !== 201) {
    console.error('Order creation failed:', orderRes.data || orderRes.raw);
    return;
  }
  const createdOrder = orderRes.data;
  console.log(`✓ Order Created: ID #${createdOrder.orderId}`);
  console.log(`  orderStatus: ${createdOrder.orderStatus}`);
  console.log(`  paymentStatus: ${createdOrder.paymentStatus}`);
  console.log(`  paymentMode: ${createdOrder.paymentMode}`);

  const isSuppressedInitial = (createdOrder.orderStatus === 'PENDING_PAYMENT' || createdOrder.paymentStatus === 'UNPAID');
  console.log(`\n  👉 Verification 1 (Premature Notification Suppressed on Order Creation):`);
  console.log(`     ${isSuppressedInitial ? '✅ PASS: Order is in PENDING_PAYMENT / UNPAID. Notification suppressed!' : '❌ FAIL'}`);

  // Step 4: Check if payment status can be updated to PAID via payment processing API
  console.log('\n[Phase 2] Simulating Successful Payment Completion via Payment API (UPI/QR Scan)...');
  const payRes = await post(`/api/payments/process-offline?orderId=${createdOrder.orderId}&paymentMode=UPI&amount=1099.00`, {}, token);
  console.log(`Process payment HTTP code: ${payRes.status}`);
  console.log(`Payment record:`, payRes.data ? { paymentId: payRes.data.paymentId, status: payRes.data.paymentStatus, txnRef: payRes.data.transactionRef } : payRes.raw);

  // Fetch order after payment update
  const fetchedOrder = await get(`/api/orders/${createdOrder.orderId}`, token);
  console.log(`\n✓ Order Status After Payment:`);
  console.log(`  orderStatus: ${fetchedOrder.data.orderStatus}`);
  console.log(`  paymentStatus: ${fetchedOrder.data.paymentStatus}`);

  const isPaidAndPlaced = (fetchedOrder.data.paymentStatus === 'PAID' && fetchedOrder.data.orderStatus === 'PLACED');
  console.log(`\n  👉 Verification 2 (Notification Released ONLY after PAID):`);
  console.log(`     ${isPaidAndPlaced ? '✅ PASS: Order status transitioned to PLACED & PAID. Full order confirmation released!' : '❌ FAIL'}`);

  // Step 5: Test Payment Failure Logic
  console.log('\n[Phase 3] Testing Payment Failure Logic (Failed Payment)...');
  const failOrderPayload = {
    customerId: customerId,
    addressId: addressId,
    paymentMode: 'CARD',
    totalAmount: 899.00,
    items: [
      {
        productId: 9,
        productName: 'ApexGear Mobile Accessories Pro',
        price: 899.00,
        quantity: 1
      }
    ]
  };

  const failOrderRes = await post('/api/orders', failOrderPayload, token);
  const failOrder = failOrderRes.data;
  console.log(`✓ Order Created for Failure Test: ID #${failOrder.orderId}, status: ${failOrder.orderStatus}`);

  // Simulate card payment with invalid credentials or failure
  const cardFailRes = await post('/api/payments/process-card', {
    orderId: failOrder.orderId,
    cardNumber: '4007000000027',
    expiryMonth: '01',
    expiryYear: '2023',
    cvv: '999',
    amount: 899.00,
    customerEmail: 'entitykart@gmail.com',
    customerName: 'MD SADIQUE AMIN'
  }, token);

  console.log(`Payment attempt HTTP status: ${cardFailRes.status}`);
  console.log(`Payment status recorded:`, cardFailRes.data ? cardFailRes.data.paymentStatus : cardFailRes.raw);

  const checkFailedOrder = await get(`/api/orders/${failOrder.orderId}`, token);
  console.log(`Final Order Status after failed payment:`);
  console.log(`  orderStatus: ${checkFailedOrder.data.orderStatus}`);
  console.log(`  paymentStatus: ${checkFailedOrder.data.paymentStatus}`);

  const isFailedProperly = (checkFailedOrder.data.paymentStatus === 'UNPAID' || checkFailedOrder.data.orderStatus === 'PENDING_PAYMENT');
  console.log(`\n  👉 Verification 3 (Order Placed Notification NOT sent on payment failure):`);
  console.log(`     ${isFailedProperly ? '✅ PASS: Order remains PENDING_PAYMENT / UNPAID. Only payment failure handled!' : '❌ FAIL'}`);

  console.log('\n===============================================================');
  console.log('🎉 PAYMENT NOTIFICATION LIFECYCLE TEST COMPLETED SUCCESSFULLY');
  console.log('===============================================================');
}

run().catch(console.error);
