CREATE EXTENSION IF NOT EXISTS pgcrypto;
CREATE TABLE IF NOT EXISTS users (
 id UUID PRIMARY KEY DEFAULT gen_random_uuid(), email TEXT UNIQUE NOT NULL, phone TEXT UNIQUE,
 password_hash TEXT NOT NULL, role TEXT NOT NULL CHECK(role IN ('client','worker','admin')),
 display_name TEXT NOT NULL, country_code CHAR(2), email_verified BOOLEAN NOT NULL DEFAULT FALSE,
 phone_verified BOOLEAN NOT NULL DEFAULT FALSE, stripe_account_id TEXT UNIQUE, kyc_status TEXT NOT NULL DEFAULT 'not_started' CHECK(kyc_status IN ('not_started','pending','verified','rejected')),
 created_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE TABLE IF NOT EXISTS otp_codes (id UUID PRIMARY KEY DEFAULT gen_random_uuid(), user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
 code_hash TEXT NOT NULL, expires_at TIMESTAMPTZ NOT NULL, consumed_at TIMESTAMPTZ, created_at TIMESTAMPTZ NOT NULL DEFAULT now());
CREATE TABLE IF NOT EXISTS worker_profiles (user_id UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
 headline TEXT NOT NULL DEFAULT '', skills TEXT[] NOT NULL DEFAULT '{}', languages TEXT[] NOT NULL DEFAULT '{}', hourly_rate NUMERIC(12,2), currency CHAR(3) DEFAULT 'EUR', timezone TEXT, portfolio_url TEXT, availability TEXT DEFAULT 'unknown');
CREATE TABLE IF NOT EXISTS client_profiles (user_id UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
 company_name TEXT NOT NULL DEFAULT '', website TEXT, industry TEXT, company_size TEXT, billing_country CHAR(2));
CREATE TABLE IF NOT EXISTS leads (id UUID PRIMARY KEY DEFAULT gen_random_uuid(), source TEXT NOT NULL, company_name TEXT,
 contact_name TEXT, domain TEXT, title TEXT NOT NULL, description TEXT, source_url TEXT NOT NULL UNIQUE,
 country_code CHAR(2), service_tags TEXT[] NOT NULL DEFAULT '{}', status TEXT NOT NULL DEFAULT 'new' CHECK(status IN ('new','qualified','contacted','replied','converted','rejected')),
 score NUMERIC(5,2) DEFAULT 0, created_at TIMESTAMPTZ NOT NULL DEFAULT now());
CREATE TABLE IF NOT EXISTS orders (id UUID PRIMARY KEY DEFAULT gen_random_uuid(), client_id UUID NOT NULL REFERENCES users(id), worker_id UUID REFERENCES users(id),
 title TEXT NOT NULL, description TEXT NOT NULL, service_category TEXT NOT NULL, budget NUMERIC(12,2) NOT NULL CHECK(budget>0), currency CHAR(3) NOT NULL DEFAULT 'EUR',
 commission_pct NUMERIC(5,2) NOT NULL DEFAULT 15 CHECK(commission_pct BETWEEN 5 AND 30), worker_quote NUMERIC(12,2), status TEXT NOT NULL DEFAULT 'draft'
 CHECK(status IN ('draft','open','matched','awaiting_approval','worker_confirmed','active','submitted','accepted','disputed','cancelled','closed')),
 due_at TIMESTAMPTZ, created_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_at TIMESTAMPTZ NOT NULL DEFAULT now());
CREATE TABLE IF NOT EXISTS order_applications (id UUID PRIMARY KEY DEFAULT gen_random_uuid(), order_id UUID NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
 worker_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE, quote NUMERIC(12,2) NOT NULL CHECK(quote>0), cover_note TEXT NOT NULL DEFAULT '',
 status TEXT NOT NULL DEFAULT 'pending' CHECK(status IN ('pending','shortlisted','accepted','rejected','withdrawn')),
 created_at TIMESTAMPTZ NOT NULL DEFAULT now(), UNIQUE(order_id,worker_id));
CREATE TABLE IF NOT EXISTS messages (id UUID PRIMARY KEY DEFAULT gen_random_uuid(), order_id UUID NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
 sender_id UUID NOT NULL REFERENCES users(id), body TEXT NOT NULL CHECK(length(body)<=10000), created_at TIMESTAMPTZ NOT NULL DEFAULT now());
CREATE INDEX IF NOT EXISTS messages_order_created_idx ON messages(order_id, created_at);
CREATE TABLE IF NOT EXISTS marketplace_payments (id UUID PRIMARY KEY DEFAULT gen_random_uuid(), order_id UUID NOT NULL REFERENCES orders(id), provider TEXT NOT NULL,
 provider_ref TEXT, amount NUMERIC(12,2) NOT NULL, currency CHAR(3) NOT NULL, status TEXT NOT NULL DEFAULT 'not_configured'
 CHECK(status IN ('not_configured','pending','funded','release_requested','released','refunded','disputed','failed')),
 created_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), UNIQUE(provider_ref));
CREATE TABLE IF NOT EXISTS audit_events (id UUID PRIMARY KEY DEFAULT gen_random_uuid(), actor_id UUID REFERENCES users(id), event_type TEXT NOT NULL,
 entity_type TEXT, entity_id UUID, metadata JSONB NOT NULL DEFAULT '{}', created_at TIMESTAMPTZ NOT NULL DEFAULT now());

CREATE TABLE IF NOT EXISTS marketplace_opportunities (
 id UUID PRIMARY KEY DEFAULT gen_random_uuid(), source TEXT NOT NULL, external_id TEXT NOT NULL,
 title TEXT NOT NULL, company_name TEXT, description TEXT NOT NULL DEFAULT '', source_url TEXT NOT NULL UNIQUE,
 location TEXT, employment_type TEXT, tags TEXT[] NOT NULL DEFAULT '{}', published_at TIMESTAMPTZ,
 relevance_score NUMERIC(5,2) NOT NULL DEFAULT 0, score_reason TEXT NOT NULL DEFAULT '', scoring_method TEXT NOT NULL DEFAULT 'baseline',
 first_seen_at TIMESTAMPTZ NOT NULL DEFAULT now(), last_seen_at TIMESTAMPTZ NOT NULL DEFAULT now(),
 UNIQUE(source, external_id)
);
CREATE INDEX IF NOT EXISTS marketplace_opportunities_score_idx ON marketplace_opportunities(relevance_score DESC, last_seen_at DESC);
CREATE INDEX IF NOT EXISTS marketplace_opportunities_source_idx ON marketplace_opportunities(source, last_seen_at DESC);

CREATE TABLE IF NOT EXISTS marketplace_provider_syncs (
 provider TEXT PRIMARY KEY, last_synced_at TIMESTAMPTZ NOT NULL DEFAULT now(), last_status TEXT NOT NULL DEFAULT 'ok'
);
