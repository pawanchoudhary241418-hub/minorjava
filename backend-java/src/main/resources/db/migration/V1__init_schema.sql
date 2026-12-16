CREATE TABLE users (
    id CHAR(36) NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(320) NOT NULL,
    phone_number VARCHAR(16) NOT NULL,
    hashed_password VARCHAR(255) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    is_verified BOOLEAN NOT NULL DEFAULT FALSE,
    preferred_language VARCHAR(2) NOT NULL DEFAULT 'en',
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT uq_users_email UNIQUE (email),
    CONSTRAINT ck_users_preferred_language CHECK (preferred_language IN ('en', 'hi', 'ur', 'mr'))
);

CREATE INDEX ix_users_phone_number ON users (phone_number);

CREATE TABLE auth_sessions (
    id CHAR(36) NOT NULL,
    session_id CHAR(36) NOT NULL,
    user_id CHAR(36) NOT NULL,
    token_hash VARCHAR(64) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    expires_at TIMESTAMP(6) NOT NULL,
    consumed_at TIMESTAMP(6) NULL,
    replaced_by_id CHAR(36) NULL,
    revoked_at TIMESTAMP(6) NULL,
    revocation_reason VARCHAR(32) NULL,
    CONSTRAINT pk_auth_sessions PRIMARY KEY (id),
    CONSTRAINT uq_auth_sessions_token_hash UNIQUE (token_hash),
    CONSTRAINT fk_auth_sessions_user_id FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_auth_sessions_replaced_by_id FOREIGN KEY (replaced_by_id) REFERENCES auth_sessions (id) ON DELETE SET NULL
);

CREATE INDEX ix_auth_sessions_session_active ON auth_sessions (session_id, revoked_at, expires_at);
CREATE INDEX ix_auth_sessions_user_active ON auth_sessions (user_id, revoked_at);

CREATE TABLE business_categories (
    id CHAR(36) NOT NULL,
    slug VARCHAR(80) NOT NULL,
    name VARCHAR(120) NOT NULL,
    description VARCHAR(500) NOT NULL DEFAULT '',
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_business_categories PRIMARY KEY (id),
    CONSTRAINT uq_business_categories_slug UNIQUE (slug),
    CONSTRAINT uq_business_categories_name UNIQUE (name)
);

CREATE TABLE business_ideas (
    id CHAR(36) NOT NULL,
    slug VARCHAR(100) NOT NULL,
    name VARCHAR(160) NOT NULL,
    category_id CHAR(36) NOT NULL,
    description TEXT NOT NULL,
    target_customer VARCHAR(500) NOT NULL,
    required_skills JSON NOT NULL,
    difficulty_level VARCHAR(20) NOT NULL,
    rural_suitability BOOLEAN NOT NULL DEFAULT TRUE,
    urban_suitability BOOLEAN NOT NULL DEFAULT FALSE,
    minimum_investment DECIMAL(14, 2) NOT NULL,
    maximum_investment DECIMAL(14, 2) NOT NULL,
    equipment_requirements JSON NOT NULL,
    raw_material_requirements JSON NOT NULL,
    expected_monthly_revenue_min DECIMAL(14, 2) NOT NULL,
    expected_monthly_revenue_max DECIMAL(14, 2) NOT NULL,
    expected_monthly_expenses_min DECIMAL(14, 2) NOT NULL,
    expected_monthly_expenses_max DECIMAL(14, 2) NOT NULL,
    expected_monthly_profit_min DECIMAL(14, 2) NOT NULL,
    expected_monthly_profit_max DECIMAL(14, 2) NOT NULL,
    required_space_sqm DECIMAL(12, 2) NULL,
    workers_min INT NOT NULL DEFAULT 1,
    workers_max INT NOT NULL DEFAULT 1,
    risk_level VARCHAR(10) NOT NULL,
    scalability VARCHAR(20) NOT NULL,
    seasonal_dependency BOOLEAN NOT NULL DEFAULT FALSE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_business_ideas PRIMARY KEY (id),
    CONSTRAINT uq_business_ideas_slug UNIQUE (slug),
    CONSTRAINT fk_business_ideas_category_id FOREIGN KEY (category_id) REFERENCES business_categories (id) ON DELETE RESTRICT,
    CONSTRAINT ck_business_ideas_investment_range CHECK (minimum_investment >= 0 AND maximum_investment >= minimum_investment),
    CONSTRAINT ck_business_ideas_revenue_range CHECK (expected_monthly_revenue_min >= 0 AND expected_monthly_revenue_max >= expected_monthly_revenue_min),
    CONSTRAINT ck_business_ideas_expense_range CHECK (expected_monthly_expenses_min >= 0 AND expected_monthly_expenses_max >= expected_monthly_expenses_min),
    CONSTRAINT ck_business_ideas_profit_range CHECK (expected_monthly_profit_min <= expected_monthly_profit_max),
    CONSTRAINT ck_business_ideas_risk_level CHECK (risk_level IN ('low', 'medium', 'high')),
    CONSTRAINT ck_business_ideas_difficulty_level CHECK (difficulty_level IN ('beginner', 'intermediate', 'advanced')),
    CONSTRAINT ck_business_ideas_workers_range CHECK (workers_min >= 0 AND workers_max >= workers_min),
    CONSTRAINT ck_business_ideas_required_space CHECK (required_space_sqm IS NULL OR required_space_sqm >= 0)
);

CREATE INDEX ix_business_ideas_category_id ON business_ideas (category_id);
CREATE INDEX ix_business_ideas_category_active ON business_ideas (category_id, is_active);

CREATE TABLE saved_businesses (
    user_id CHAR(36) NOT NULL,
    business_id CHAR(36) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_saved_businesses PRIMARY KEY (user_id, business_id),
    CONSTRAINT fk_saved_businesses_user_id FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_saved_businesses_business_id FOREIGN KEY (business_id) REFERENCES business_ideas (id) ON DELETE CASCADE
);

CREATE INDEX ix_saved_businesses_business_id ON saved_businesses (business_id);

CREATE TABLE financial_records (
    id CHAR(36) NOT NULL,
    user_id CHAR(36) NULL,
    business_idea_id CHAR(36) NULL,
    record_type VARCHAR(20) NOT NULL,
    inputs JSON NOT NULL,
    results JSON NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_financial_records PRIMARY KEY (id),
    CONSTRAINT fk_financial_records_user_id FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT fk_financial_records_business_idea_id FOREIGN KEY (business_idea_id) REFERENCES business_ideas (id) ON DELETE SET NULL,
    CONSTRAINT ck_financial_records_type CHECK (record_type IN ('investment', 'profit', 'emi', 'break_even'))
);

CREATE INDEX ix_financial_records_user_created ON financial_records (user_id, created_at);
CREATE INDEX ix_financial_records_business_idea ON financial_records (business_idea_id);

CREATE TABLE government_schemes (
    id CHAR(36) NOT NULL,
    slug VARCHAR(80) NOT NULL,
    name VARCHAR(180) NOT NULL,
    description TEXT NOT NULL,
    target_beneficiaries TEXT NOT NULL,
    eligibility_summary TEXT NOT NULL,
    financial_assistance TEXT NOT NULL,
    benefits JSON NOT NULL,
    required_documents JSON NOT NULL,
    document_checklist_status VARCHAR(240) NOT NULL,
    application_process TEXT NOT NULL,
    official_source_url VARCHAR(500) NOT NULL,
    verification_status VARCHAR(32) NOT NULL,
    status_note TEXT NOT NULL,
    last_verified_at DATE NOT NULL,
    business_tags JSON NOT NULL,
    beneficiary_tags JSON NOT NULL,
    states JSON NOT NULL,
    eligibility_rules JSON NOT NULL,
    eligibility_rules_complete BOOLEAN NOT NULL DEFAULT FALSE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_government_schemes PRIMARY KEY (id),
    CONSTRAINT uq_government_schemes_slug UNIQUE (slug),
    CONSTRAINT ck_government_schemes_verification_status CHECK (verification_status IN ('verified', 'requires_verification'))
);

CREATE INDEX ix_government_schemes_active_name ON government_schemes (is_active, name);

CREATE TABLE market_evidence (
    id CHAR(36) NOT NULL,
    geography_level VARCHAR(20) NOT NULL,
    geography_name VARCHAR(160) NOT NULL,
    state VARCHAR(100) NOT NULL,
    district VARCHAR(120) NULL,
    subdistrict VARCHAR(120) NULL,
    village VARCHAR(160) NULL,
    category_slug VARCHAR(80) NULL,
    evidence_type VARCHAR(32) NOT NULL,
    value DECIMAL(16, 2) NULL,
    unit VARCHAR(40) NOT NULL,
    source_name VARCHAR(180) NOT NULL,
    source_url VARCHAR(1000) NOT NULL,
    source_reference_date DATE NULL,
    collected_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    verified_at DATE NULL,
    verification_status VARCHAR(20) NOT NULL DEFAULT 'unverified',
    methodology TEXT NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_market_evidence PRIMARY KEY (id),
    CONSTRAINT ck_market_evidence_geography_level CHECK (geography_level IN ('state', 'district', 'subdistrict', 'village')),
    CONSTRAINT ck_market_evidence_type CHECK (evidence_type IN ('population', 'competitor_count', 'demand_indicator', 'price_observation')),
    CONSTRAINT ck_market_evidence_verification_status CHECK (verification_status IN ('verified', 'unverified')),
    CONSTRAINT ck_market_evidence_value_nonnegative CHECK (value IS NULL OR value >= 0)
);

CREATE INDEX ix_market_evidence_geography ON market_evidence (state, district, subdistrict, village);
CREATE INDEX ix_market_evidence_category_type ON market_evidence (category_slug, evidence_type);

CREATE TABLE business_plans (
    id CHAR(36) NOT NULL,
    user_id CHAR(36) NOT NULL,
    business_idea_id CHAR(36) NULL,
    title VARCHAR(180) NOT NULL,
    language VARCHAR(2) NOT NULL,
    plan_data JSON NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_business_plans PRIMARY KEY (id),
    CONSTRAINT fk_business_plans_user_id FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_business_plans_business_idea_id FOREIGN KEY (business_idea_id) REFERENCES business_ideas (id) ON DELETE SET NULL,
    CONSTRAINT ck_business_plans_language CHECK (language IN ('en', 'hi', 'ur', 'mr'))
);

CREATE INDEX ix_business_plans_user_id ON business_plans (user_id);
CREATE INDEX ix_business_plans_user_updated ON business_plans (user_id, updated_at);
CREATE INDEX ix_business_plans_business_idea ON business_plans (business_idea_id);

CREATE TABLE support_tickets (
    sequence_number INT NOT NULL AUTO_INCREMENT,
    id CHAR(36) NOT NULL,
    reference_number VARCHAR(32) NOT NULL,
    user_id CHAR(36) NOT NULL,
    subject VARCHAR(160) NOT NULL,
    category VARCHAR(48) NOT NULL,
    description TEXT NOT NULL,
    priority VARCHAR(10) NOT NULL DEFAULT 'medium',
    status VARCHAR(24) NOT NULL DEFAULT 'open',
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_support_tickets PRIMARY KEY (sequence_number),
    CONSTRAINT uq_support_tickets_id UNIQUE (id),
    CONSTRAINT uq_support_tickets_reference_number UNIQUE (reference_number),
    CONSTRAINT fk_support_tickets_user_id_users FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT ck_support_ticket_priority CHECK (priority IN ('low', 'medium', 'high')),
    CONSTRAINT ck_support_ticket_status CHECK (status IN ('open', 'in_progress', 'waiting_for_user', 'resolved', 'closed')),
    CONSTRAINT ck_support_ticket_category CHECK (category IN ('account_login', 'business_recommendations', 'government_schemes', 'financial_planner', 'technical_problems', 'other'))
);

CREATE INDEX ix_support_tickets_user_created ON support_tickets (user_id, created_at);
CREATE INDEX ix_support_tickets_status_priority ON support_tickets (status, priority);

CREATE TABLE support_ticket_activities (
    activity_number INT NOT NULL AUTO_INCREMENT,
    id CHAR(36) NOT NULL,
    ticket_sequence_number INT NOT NULL,
    actor_user_id CHAR(36) NULL,
    actor_type VARCHAR(8) NOT NULL,
    event_type VARCHAR(24) NOT NULL,
    message TEXT NULL,
    from_status VARCHAR(24) NULL,
    to_status VARCHAR(24) NULL,
    from_priority VARCHAR(10) NULL,
    to_priority VARCHAR(10) NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_support_ticket_activities PRIMARY KEY (activity_number),
    CONSTRAINT uq_support_ticket_activities_id UNIQUE (id),
    CONSTRAINT fk_support_ticket_activity_ticket FOREIGN KEY (ticket_sequence_number) REFERENCES support_tickets (sequence_number) ON DELETE CASCADE,
    CONSTRAINT fk_support_ticket_activity_actor FOREIGN KEY (actor_user_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT ck_support_ticket_activity_actor_type CHECK (actor_type IN ('user', 'admin', 'system')),
    CONSTRAINT ck_support_ticket_activity_event_type CHECK (event_type IN ('created', 'response', 'status_changed', 'priority_changed'))
);

CREATE INDEX ix_support_ticket_activity_ticket_created ON support_ticket_activities (ticket_sequence_number, created_at);
