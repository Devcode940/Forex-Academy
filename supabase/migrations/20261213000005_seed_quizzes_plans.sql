-- ============================================================================
-- FOREX ACADEMY - SEED QUIZ BANK AND SUBSCRIPTION PLANS
--
-- Quiz questions for the authored lessons plus the subscription plan
-- catalogue. Idempotent via deterministic UUIDs.
--
-- `correct_answer_index` is never exposed to clients: the only readable path
-- for students is the `quiz_questions_public` view, which omits that column.
-- Payment processing is not wired yet, so no subscription rows are created.
-- ============================================================================

insert into public.quizzes (id, lesson_id, question, options, correct_answer_index, explanation)
values
    ('41111111-1111-4111-8111-111111111101', '31111111-1111-4111-8111-111111111101', 'In EUR/USD, which currency is the base currency?', '["USD", "EUR", "GBP", "CHF"]'::jsonb, 1, 'The first currency in a pair is the base currency (EUR); USD is the quote currency.'),
    ('41111111-1111-4111-8111-111111111102', '31111111-1111-4111-8111-111111111102', 'An account with $10,000 risking 1% with a 20-pip stop should size the trade so that each pip is worth:', '["$0.50", "$1", "$5", "$10"]'::jsonb, 2, 'Risk is $100. With a 20-pip stop, $100 / 20 pips = $5 per pip, which is 0.05 standard lots.'),
    ('41111111-1111-4111-8111-111111111103', '31111111-1111-4111-8111-111111111104', 'A bullish engulfing candle is most meaningful when it forms:', '["In the middle of a range with no nearby level", "After a sweep of a marked support level", "On the lowest timeframe available", "Immediately after a high-impact news release"]'::jsonb, 1, 'The pattern gains meaning from location: a sweep of a pre-marked support level followed by an engulfing close is the higher-probability context.'),
    ('41111111-1111-4111-8111-111111111104', '31111111-1111-4111-8111-111111111105', 'What does CHoCH indicate?', '["Trend continuation", "The first structural break against the prevailing trend", "An increase in spread", "A completed risk-reward target"]'::jsonb, 1, 'CHoCH (Change of Character) is the first break of the prevailing swing sequence and marks a possible reversal.'),
    ('41111111-1111-4111-8111-111111111105', '31111111-1111-4111-8111-111111111107', 'Price trades above equal highs, immediately reverses and closes back inside the range. This is best described as:', '["A confirmed breakout", "A liquidity sweep", "A change of session", "An ascending triangle"]'::jsonb, 1, 'Trading through the level and failing to hold is a sweep: the move harvested resting liquidity rather than continuing.'),
    ('41111111-1111-4111-8111-111111111106', '31111111-1111-4111-8111-111111111108', 'With $5,000 equity and 1% risk, a 25-pip stop implies a position size of:', '["0.02 lots", "0.20 lots", "0.50 lots", "2.00 lots"]'::jsonb, 0, 'Risk is $50, so $50 / 25 pips = $2 per pip, which is 0.02 standard lots.'),
    ('41111111-1111-4111-8111-111111111107', '31111111-1111-4111-8111-111111111109', 'After a 50% drawdown, the gain required to return to the prior equity high is:', '["25%", "50%", "75%", "100%"]'::jsonb, 3, 'Losing half the account means the remaining capital must double, so a 100% gain is required.'),
    ('41111111-1111-4111-8111-111111111108', '31111111-1111-4111-8111-111111111111', 'The most valuable thing a trade journal records is:', '["Only profit and loss", "The decision and context behind each trade", "Screenshots of other traders", "Broker promotions"]'::jsonb, 1, 'Recording the decision, context and execution quality is what allows you to identify the conditions you execute well in.')
on conflict (id) do update set
    lesson_id = excluded.lesson_id, question = excluded.question, options = excluded.options,
    correct_answer_index = excluded.correct_answer_index, explanation = excluded.explanation;

insert into public.subscription_plans (id, name, price, interval, features, is_active)
values
    ('51111111-1111-4111-8111-111111111101', 'Monthly All-Access', 29.00, 'monthly', '["Full access to all core modules", "AI Forex Tutor queries", "Live chart practice and quiz centre", "Downloadable PDFs and trading guides"]'::jsonb, true),
    ('51111111-1111-4111-8111-111111111102', 'Annual VIP Membership', 249.00, 'annually', '["Save 30% compared to monthly", "All core modules plus advanced masterclasses", "Unlimited AI Tutor access", "Priority live webinar access"]'::jsonb, true)
on conflict (id) do update set
    name = excluded.name, price = excluded.price, interval = excluded.interval,
    features = excluded.features, is_active = excluded.is_active;
