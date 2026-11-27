CREATE TABLE IF NOT EXISTS platform_phases (
  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  phase INTEGER NOT NULL,
  started_at TIMESTAMPTZ DEFAULT NOW(),
  active BOOLEAN DEFAULT true
);

INSERT INTO platform_phases (phase, active)
SELECT 1, true
WHERE NOT EXISTS (SELECT 1 FROM platform_phases WHERE active = true);

CREATE TABLE IF NOT EXISTS ia_actions (
  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  action_type TEXT NOT NULL,
  target_id UUID,
  details JSONB,
  created_at TIMESTAMPTZ DEFAULT NOW()
);
