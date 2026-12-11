-- ============================================================================
-- FOREX ACADEMY - SEED COURSE CATALOGUE
--
-- Inserts the academy's authored courses and module structure with
-- deterministic UUIDs so the catalogue, admin CMS and native sync operate on
-- real rows. Idempotent: safe to re-run.
-- No engagement statistics are seeded; dashboard numbers come from real rows.
-- ============================================================================

insert into public.courses (id, title, description, level, category, duration_hours, is_published)
values
    ('11111111-1111-4111-8111-111111111101',
     'Forex Masterclass: From Beginner to Pro',
     'Comprehensive masterclass covering currency pairs, market structure, liquidity sweeps and advanced price action. Build the foundation, then layer on institutional execution models.',
     'Beginner', 'Core Curriculum', 24, true),
    ('11111111-1111-4111-8111-111111111102',
     'Institutional Liquidity & Order Blocks',
     'Learn how smart money moves the markets: identifying institutional order blocks, premium and discount arrays, and liquidity pools above equal highs and below equal lows.',
     'Advanced', 'Strategy', 12, true),
    ('11111111-1111-4111-8111-111111111103',
     'Advanced Risk Management & Trading Psychology',
     'Master position sizing, drawdown control, risk-to-reward ratios and the emotional discipline required to execute a repeatable process.',
     'Intermediate', 'Psychology & Risk', 8, true)
on conflict (id) do update set
    title = excluded.title,
    description = excluded.description,
    level = excluded.level,
    category = excluded.category,
    duration_hours = excluded.duration_hours,
    is_published = excluded.is_published;

-- ----------------------------------------------------------------------------
-- Modules
-- ----------------------------------------------------------------------------
insert into public.modules (id, course_id, title, order_index)
values
    ('21111111-1111-4111-8111-111111111101', '11111111-1111-4111-8111-111111111101', 'Module 1: Forex Fundamentals', 1),
    ('21111111-1111-4111-8111-111111111102', '11111111-1111-4111-8111-111111111101', 'Module 2: Candlestick Analysis', 2),
    ('21111111-1111-4111-8111-111111111103', '11111111-1111-4111-8111-111111111101', 'Module 3: Market Structure & Liquidity', 3),
    ('21111111-1111-4111-8111-111111111104', '11111111-1111-4111-8111-111111111102', 'Module 1: Order Block Anatomy', 1),
    ('21111111-1111-4111-8111-111111111105', '11111111-1111-4111-8111-111111111102', 'Module 2: Liquidity Engineering', 2),
    ('21111111-1111-4111-8111-111111111106', '11111111-1111-4111-8111-111111111103', 'Module 1: Position Sizing & Drawdown Control', 1),
    ('21111111-1111-4111-8111-111111111107', '11111111-1111-4111-8111-111111111103', 'Module 2: Trading Psychology & Journaling', 2)
on conflict (id) do update set
    course_id = excluded.course_id,
    title = excluded.title,
    order_index = excluded.order_index;
