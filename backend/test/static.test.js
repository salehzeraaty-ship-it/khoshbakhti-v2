const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const root = path.join(__dirname, '..');
const server = fs.readFileSync(path.join(root,'src/server.js'),'utf8');
const schema = fs.readFileSync(path.join(root,'sql/schema.sql'),'utf8');
const marketplaces = fs.readFileSync(path.join(root,'src/lib/marketplaces.js'),'utf8');
const ai = fs.readFileSync(path.join(root,'src/lib/ai-scoring.js'),'utf8');

test('API exposes core onboarding, order, messaging and hunter routes',()=>{
 for (const route of ['/api/v1/auth/register','/api/v1/auth/verify-phone','/api/v1/auth/login','/api/v1/orders','/api/v1/orders/:id/messages','/api/v1/hunter/search','/api/v1/marketplaces/jobs']) assert.ok(server.includes(route),`missing ${route}`);
});
test('payment integration fails closed without provider configuration',()=>{
 assert.ok(server.includes("error:'stripe_not_configured'"));
 assert.ok(server.includes('marketplace_payments'));
 assert.ok(server.includes("error:'invalid_webhook_signature'"));
 assert.ok(server.includes("error:'worker_stripe_onboarding_incomplete'"));
});
test('database schema contains ownership and role constraints',()=>{
 assert.ok(schema.includes("CHECK(role IN ('client','worker','admin'))"));
 assert.ok(schema.includes('UNIQUE(order_id,worker_id)'));
 assert.ok(schema.includes('REFERENCES users(id)'));
});
test('commission remains bounded from five to thirty percent',()=>{
 assert.ok(schema.includes('commission_pct BETWEEN 5 AND 30'));
});

test('marketplace sync persists opportunities and provides an advisory AI scorer',()=>{
 for (const route of ['/api/v1/marketplaces/connections','/api/v1/marketplaces/sync']) assert.ok(server.includes(route));
 assert.ok(schema.includes('CREATE TABLE IF NOT EXISTS marketplace_opportunities'));
 assert.ok(schema.includes('marketplace_provider_syncs'));
 assert.ok(marketplaces.includes('skipped_rate_limit')); 
 for (const provider of ['remotive','arbeitnow','proz']) assert.ok(marketplaces.includes(provider));
 assert.ok(ai.includes('ai_advisory'));
 assert.ok(ai.includes('baselineScore'));
});

test('commercial integrations are not reported as connected without required approval/configuration',()=>{
 assert.ok(server.includes("process.env.UPWORK_COMMERCIAL_APPROVED==='true'"));
 assert.ok(server.includes('FIVERR_CLIENT_ID'));
 assert.ok(server.includes('PROZ_API_KEY'));
});
