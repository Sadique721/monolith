// test_live_system.js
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

async function runTests() {
  console.log('====================================================');
  console.log('🧪 ENTITYKART LIVE VERIFICATION SUITE');
  console.log('====================================================\n');

  // Test 1: Non-existent email login
  console.log('👉 [Test 1] Login with non-existent email:');
  const res1 = await post('/api/auth/login', {
    email: 'nonexistent_account_99999@test.com',
    password: 'Password123!'
  });
  console.log(`Status: ${res1.status}`);
  console.log(`Response:`, res1.data || res1.raw);
  const expectedMsg1 = "No account found with this email address.";
  const match1 = (res1.data && (res1.data.message === expectedMsg1 || res1.data.error === expectedMsg1));
  console.log(`Verification: ${match1 ? '✅ PASS: Exactly matches requirement' : '❌ FAIL'}\n`);

  // Test 2: Existing email with wrong password
  console.log('👉 [Test 2] Login with existing email but wrong password:');
  const res2 = await post('/api/auth/login', {
    email: 'entitykart@gmail.com',
    password: 'WrongPassword999!'
  });
  console.log(`Status: ${res2.status}`);
  console.log(`Response:`, res2.data || res2.raw);
  const expectedMsg2 = "Incorrect password. Please verify your password.";
  const match2 = (res2.data && (res2.data.message === expectedMsg2 || res2.data.error === expectedMsg2));
  console.log(`Verification: ${match2 ? '✅ PASS: Exactly matches requirement' : '❌ FAIL'}\n`);

  // Test 3: Valid admin login
  console.log('👉 [Test 3] Login with correct admin credentials:');
  const res3 = await post('/api/auth/login', {
    email: 'entitykart@gmail.com',
    password: 'Amin@123'
  });
  console.log(`Status: ${res3.status}`);
  const token = res3.data ? (res3.data.token || res3.data.accessToken) : null;
  console.log(`Token acquired: ${token ? '✅ PASS (Token length: ' + token.length + ')' : '❌ FAIL'}\n`);

  // Test 4: Profile update (Name, gender, avatar) - Ensure no false positive phone collision
  if (token && res3.data.userId) {
    console.log('👉 [Test 4] Profile Update without phone number conflict:');
    const userId = res3.data.userId;
    const profileRes = await get(`/api/users/${userId}`, token);
    console.log(`Current profile status: ${profileRes.status}, email: ${profileRes.data ? profileRes.data.email : 'unknown'}`);
    
    if (profileRes.data) {
      const updateData = {
        name: 'MD SADIQUE AMIN',
        email: profileRes.data.email,
        gender: 'MALE',
        phoneNumber: profileRes.data.phoneNumber || '9318302850',
        profilePicURL: 'https://res.cloudinary.com/dcnoffp8x/image/upload/v1726488000/avatar_test.jpg'
      };
      const updateRes = await put(`/api/users/${userId}`, updateData, token);
      console.log(`Update status: ${updateRes.status}`);
      console.log(`Updated name: ${updateRes.data ? updateRes.data.name : 'N/A'}`);
      console.log(`Updated pic: ${updateRes.data ? updateRes.data.profilePicURL : 'N/A'}`);
      console.log(`Verification: ${updateRes.status === 200 ? '✅ PASS: Profile updated cleanly without collision' : '❌ FAIL'}\n`);
    }
  }

  // Test 5: Check catalog & categories
  console.log('👉 [Test 5] Public Catalog access via backend:');
  const catRes = await get('/api/categories');
  console.log(`Categories status: ${catRes.status}, count: ${Array.isArray(catRes.data) ? catRes.data.length : 'unknown'}`);
  console.log(`Verification: ${catRes.status === 200 ? '✅ PASS' : '❌ FAIL'}\n`);

  console.log('====================================================');
  console.log('🎉 ALL INTEGRATION SUITE TESTS FINISHED');
  console.log('====================================================');
}

runTests().catch(err => {
  console.error('Fatal error running tests:', err);
});
